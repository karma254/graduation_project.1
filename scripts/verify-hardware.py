"""Verify the local website against the real probe; optional alarm exercise changes settings temporarily."""
import argparse
import http.cookiejar
import json
import os
import time
import urllib.parse
import urllib.request

BASE = 'http://127.0.0.1:9636'


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--exercise-alarm', action='store_true')
    parser.add_argument('--login-only', action='store_true')
    args = parser.parse_args()
    password = os.environ.get('TEST_PASSWORD') or os.environ.get('INITIAL_ADMIN_PASSWORD')
    if not password:
        raise RuntimeError('Provide TEST_PASSWORD or INITIAL_ADMIN_PASSWORD in the process environment.')
    opener = urllib.request.build_opener(urllib.request.ProxyHandler({}),
        urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
    token = None

    def request(method, path, body=None, form=False):
        headers = {}
        payload = None
        if body is not None:
            payload = (urllib.parse.urlencode(body) if form else json.dumps(body)).encode()
            headers['Content-Type'] = 'application/x-www-form-urlencoded' if form else 'application/json'
        if method != 'GET' and token:
            headers['X-CSRF-Token'] = token
        req = urllib.request.Request(BASE + path, data=payload, headers=headers, method=method)
        with opener.open(req, timeout=15) as response:
            result = json.load(response)
        if isinstance(result, dict) and 'success' in result:
            if not result['success']:
                raise RuntimeError(result.get('message', 'request failed'))
            return result.get('data')
        return result

    def hardware(method, path, body=None):
        return request(method, '/api/hardware/' + path, body)

    def wait_for(predicate, seconds=25):
        deadline = time.monotonic() + seconds
        while time.monotonic() < deadline:
            state = hardware('GET', 'status')
            if predicate(state):
                return state
            time.sleep(1)
        raise RuntimeError('Timed out: ' + json.dumps(state, ensure_ascii=False))

    token = request('GET', '/api/auth/csrf')
    user = request('POST', '/api/auth/login', {'username': os.environ.get('TEST_USERNAME', 'admin'), 'password': password}, form=True)
    if int(user['role']) != 1:
        raise RuntimeError('Hardware configuration verification requires an existing admin account.')
    token = request('GET', '/api/auth/csrf')
    print(json.dumps({'login': 'ok', 'role': user['role']}), flush=True)
    if args.login_only:
        return
    original = hardware('GET', 'settings')
    print(json.dumps({'ports': hardware('GET', 'ports'), 'deviceId': original['deviceId']}, ensure_ascii=False), flush=True)
    hardware('POST', 'start', {})
    first = wait_for(lambda state: state['state'] == 'online' and state['currentTemperature'] is not None)
    print(json.dumps({'live': first}, ensure_ascii=False), flush=True)
    history = hardware('GET', 'history?minutes=10')
    assert history['count'] > 0 and history['points']
    if args.exercise_alarm:
        before = hardware('GET', 'episodes')
        episode = None
        try:
            lowered = dict(original, temperatureLimit=max(-54.5, first['currentTemperature'] - 2), triggerCount=2, recoveryCount=2)
            hardware('PUT', 'settings', lowered)
            high = wait_for(lambda state: state['episodeActive'])
            episode = hardware('GET', 'episodes')[0]
            assert episode['alarmId'] is not None
            time.sleep(5)
            repeated = hardware('GET', 'episodes')
            assert len(repeated) == len(before) + 1, 'Continuous heat created duplicate episodes'
            assert episode['id'] == repeated[0]['id']
            print(json.dumps({'triggered': repeated[0], 'temperature': high['currentTemperature']}, ensure_ascii=False), flush=True)
            recovery = dict(original, temperatureLimit=min(125, max(original['temperatureLimit'], high['currentTemperature'] + 5)), recoveryCount=2)
            hardware('PUT', 'settings', recovery)
            wait_for(lambda state: not state['episodeActive'])
            recovered = next(row for row in hardware('GET', 'episodes') if row['id'] == episode['id'])
            assert recovered['recoveredAt'] is not None
            alert = request('GET', '/api/alert/get/' + str(episode['alarmId']))
            assert alert and str(alert.get('deviceId')) == str(original['deviceId'])
            print(json.dumps({'recovered': recovered, 'alarmCenterId': alert['id']}, ensure_ascii=False), flush=True)
        finally:
            hardware('PUT', 'settings', original)
    stopped = hardware('POST', 'stop', {})
    assert not stopped['running'] and stopped['currentTemperature'] is None
    kept = hardware('GET', 'history?minutes=10')
    assert kept['count'] >= history['count']
    hardware('POST', 'start', {})
    final = wait_for(lambda state: state['state'] == 'online' and state['currentTemperature'] is not None)
    saved = hardware('GET', 'settings')
    assert saved['temperatureLimit'] == original['temperatureLimit']
    print(json.dumps({'verified': True, 'temperature': final['currentTemperature'], 'persistedSamples': kept['count'],
                      'restoredThreshold': saved['temperatureLimit'], 'running': final['running']}, ensure_ascii=False), flush=True)


if __name__ == '__main__':
    main()
