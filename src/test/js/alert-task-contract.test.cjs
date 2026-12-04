const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const test = require('node:test');

// Execute the production method with the diagnosis DTO returned by the server.
const source = fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/app-bootstrap.js'), 'utf8');
const start = source.indexOf('            createTaskFromAlertDiagnosis() {');
const end = source.indexOf('            resetFilter() {', start);
assert.ok(start >= 0 && end > start, 'The alert task action must exist');
const action = vm.runInNewContext('({' + source.slice(start, end) + '})', {
    console: { error() {} }
}).createTaskFromAlertDiagnosis;

function context(device, post) {
    const messages = [];
    return {
        currentDiagnosis: {
            alertId: 33,
            device,
            anomaly: { anomalyRecordId: 52, anomalyType: 'temperature' },
            knowledgeDiagnosis: { faultType: '温度异常' }
        },
        $http: { post },
        $message: {
            success(message) { messages.push(message); },
            error(message) { messages.push(message); }
        },
        messages
    };
}

test('alert diagnosis deviceId is sent when a leader generates a repair task', async () => {
    let submitted;
    const page = context({ deviceId: 13, deviceCode: 'DEV-013' }, (url, payload) => {
        assert.equal(url, '/api/task/add');
        submitted = payload;
        return Promise.resolve(1);
    });
    await action.call(page);
    assert.equal(submitted.deviceId, 13);
    assert.equal(submitted.alarmId, 33);
    assert.equal(submitted.taskType, '1');
    assert.deepEqual(page.messages, ['维修任务创建成功']);
});

test('legacy diagnosis id remains supported', async () => {
    const page = context({ id: 13 }, (url, payload) => {
        assert.equal(payload.deviceId, 13);
        return Promise.resolve(1);
    });
    await action.call(page);
});

test('task rejection displays the server reason', async () => {
    const page = context({ deviceId: 13 }, () => Promise.reject(
        new Error('任务设备与来源告警设备不一致')));
    await action.call(page);
    assert.deepEqual(page.messages, ['任务设备与来源告警设备不一致']);
});

const methodsStart = source.indexOf('            viewAlertChain(row, event) {');
const methodsEnd = source.indexOf('        });', source.indexOf('            handleCurrentChange(page) {', methodsStart));
assert.ok(methodsStart >= 0 && methodsEnd > methodsStart);
function alertPage(http, role = '4') {
    const taskSource = fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/app-workflow.js'), 'utf8');
    const context = vm.createContext({
        CodexApi: { body: response => response },
        RoleAccess: { ADMIN: '1', LEADER: '2', MAINTENANCE: '3', hasAny: roles => roles.includes(role) },
        console: { error() {} }
    });
    vm.runInContext(taskSource.slice(0, taskSource.indexOf('        const Tasks =')), context);
    const alertMethods = vm.runInContext('({' + source.slice(methodsStart, methodsEnd) + '})', context);
    return Object.assign({
        originalAlerts: [],
        appliedFilters: {},
        pageNum: 1,
        pageSize: 5,
        refreshVersion: 0,
        detailRequestVersion: 0,
        $route: { query: {} },
        $http: http,
        $confirm: () => Promise.resolve(),
        $message: { success() {}, warning() {}, error() {} },
        $refs: {}
    }, alertMethods);
}

test('refresh keeps the selected page and applied filter, then clamps a removed last page', async () => {
    let rows = Array.from({ length: 7 }, (_, i) => ({ id: i + 1, status: 1 }));
    const page = alertPage({
        get: async url => url.includes('/list') ? rows : { processing: rows.length }
    });
    page.filterForm = { status: '处理中' };
    page.filterAlerts(false);
    await page.refreshAlerts();
    page.handleCurrentChange(2);
    page.filterForm.status = '已处理';
    await page.refreshAlerts();
    assert.equal(page.pageNum, 2);
    assert.equal(page.alerts[0].id, 6);
    assert.equal(page.processingAlerts, 7);

    rows = rows.slice(0, 5);
    await page.refreshAlerts();
    assert.equal(page.pageNum, 1);
    assert.equal(page.alerts.length, 5);
});

test('device search matches names and codes, and only real device IDs match as IDs', () => {
    const page = alertPage({});
    page.originalAlerts = [
        { id: 1, deviceId: 7, deviceName: '冷却水泵', deviceCode: 'PUMP-A' },
        { id: 2, deviceId: 17, deviceName: '备用设备', deviceCode: 'SPARE-B' },
        { id: 3, anomalyId: 7, deviceName: 'Unknown Device' }
    ].map(page.normalizeAlert);
    for (const keyword of [' 水泵 ', 'pump-a', '7']) {
        page.filterForm = { deviceKeyword: keyword };
        page.filterAlerts();
        assert.deepEqual(Array.from(page.alerts, row => row.id), [1]);
    }
    assert.equal(page.originalAlerts[2].deviceTitle, '未知设备');
    assert.equal(page.originalAlerts[2].deviceId, null);
});

test('an older work-order response cannot overwrite a newly opened alert', async () => {
    let finishOldTasks;
    const oldTasks = new Promise(resolve => { finishOldTasks = resolve; });
    const page = alertPage({
        get: url => {
            if (url.endsWith('/get/1')) return Promise.resolve({ data: { id: 1 } });
            if (url.endsWith('/get/2')) return Promise.resolve({ data: { id: 2 } });
            if (url.endsWith('/alarm/1')) return oldTasks;
            return Promise.resolve({ data: [{ id: 22 }] });
        }
    });
    page.$route.query.alertId = '1';
    const first = page.openAlertFromRoute();
    await Promise.resolve();
    assert.equal(page.tracedAlert.id, 1);

    page.$route.query.alertId = '2';
    await page.openAlertFromRoute();
    finishOldTasks({ data: [{ id: 11 }] });
    await first;
    assert.equal(page.tracedAlert.id, 2);
    assert.deepEqual(Array.from(page.relatedTasks, task => task.id), [22]);
    assert.equal(page.traceLoading, false);
});

test('an empty alert detail is distinguished from permission and network failures', async () => {
    const page = alertPage({ get: async () => ({ data: null }) });
    page.$route.query.alertId = '8';
    await page.openAlertFromRoute();
    assert.equal(page.detailError, '告警不存在或已清理。');
    assert.equal(page.detailRetry, false);

    page.$http.get = async () => { throw { response: { data: { code: 403 } } }; };
    await page.openAlertFromRoute();
    assert.equal(page.detailError, '当前账号无权查看此告警。');
    assert.equal(page.detailRetry, false);

    page.$http.get = async () => { throw new Error('offline'); };
    await page.openAlertFromRoute();
    assert.equal(page.detailError, '告警详情加载失败。');
    assert.equal(page.detailRetry, true);
    assert.equal(page.tracedAlert, null);
});

test('operators see recorded evidence without requesting the saved diagnosis', async () => {
    const requests = [];
    const page = alertPage({
        get: async url => {
            requests.push(url);
            return { data: url.includes('/get/') ? { id: 8, alertType: 'pressure', anomalyValue: 0 } : [] };
        }
    });
    page.$route.query.alertId = '8';
    await page.openAlertFromRoute();
    assert.equal(page.formatAlertEvidenceValue(page.tracedAlert), '0（单位未记录）');
    page.tracedAlert.normalRange = '1–10 bar';
    assert.equal(page.formatAlertEvidenceValue(page.tracedAlert), '0 bar');
    assert.equal(page.savedDiagnosisState, 'hidden');
    assert.deepEqual(requests, ['/api/alert/get/8', '/api/task/alarm/8']);
});

test('only the current alert can show a diagnosis, and a broken field keeps valid suggestions visible', async () => {
    let finishOldReport;
    const oldReport = new Promise(resolve => { finishOldReport = resolve; });
    const page = alertPage({
        get: async url => {
            if (url.includes('/get/')) return { data: { id: Number(url.split('/').pop()) } };
            if (url.startsWith('/api/task/')) return { data: [] };
            if (url.endsWith('/1')) return oldReport;
            return { data: {
                alarmId: 2,
                possibleFaults: '{legacy=value}',
                recommendedSolutions: '[{"solutionName":"复测压力","steps":"使用校准仪表"}]'
            } };
        }
    }, '3');
    page.$route.query.alertId = '1';
    const first = page.openAlertFromRoute();
    await Promise.resolve();
    assert.equal(page.savedDiagnosisState, 'loading');
    page.$route.query.alertId = '2';
    await page.openAlertFromRoute();
    finishOldReport({ data: '' });
    await first;
    assert.equal(page.savedDiagnosisState, 'ready');
    assert.equal(page.savedDiagnosis.faultsUnreadable, true);
    assert.equal(page.savedDiagnosis.solutionsUnreadable, false);
    assert.equal(page.savedDiagnosis.solutions[0].name, '复测压力');
});

test('repair assignment posts the current alert and device once, then reads the linked list', async () => {
    const requests = [];
    let finishPost;
    const page = alertPage({
        post(url, data) {
            requests.push({ url, data });
            return new Promise(resolve => { finishPost = resolve; });
        },
        get: async url => {
            requests.push({ url });
            return { data: [{ id: 91, taskName: '原工单' }, { id: 103, taskName: '复测轴承' }] };
        }
    }, '2');
    page.tracedAlert = { id: 33, deviceId: 13, statusCode: 0 };
    page.canChangeTracedAlert = true;
    page.alertAssignees = [{ id: 8, role: 3 }];
    page.alertRepairDraft = {
        title: '  复测轴承  ', type: '1', status: 0, assigneeId: 8, description: '检查温升',
        deadline: new Date(Date.now() + 3600_000)
    };
    const pending = page.submitAlertRepair();
    await page.submitAlertRepair();
    assert.equal(requests.length, 1);
    assert.equal(requests[0].url, '/api/task/add');
    const task = requests[0].data;
    assert.deepEqual([task.alarmId, task.deviceId, task.userId, task.taskType, task.status, task.taskName],
        [33, 13, 8, '1', 0, '复测轴承']);
    finishPost({ data: 1 });
    await pending;
    assert.equal(requests[1].url, '/api/task/alarm/33');
    assert.deepEqual(Array.from(page.relatedTasks, item => item.id), [91, 103]);
});

test('closing uses a separate write and reads back a conflict without losing the input on a network failure', async () => {
    const requests = [];
    let available = false;
    const page = alertPage({
        put: async (url, body, options) => {
            requests.push([url, options.params.handleRemark]);
            if (!available) throw new Error('offline');
            return { data: 0 };
        }
    }, '2');
    page.tracedAlert = { id: 33, statusCode: 1 };
    page.alertCloseRemark = '已复核冷却系统';
    page.canChangeTracedAlert = true;
    page.openAlertFromRoute = async () => { page.tracedAlert.statusCode = 2; };
    page.refreshAlerts = async () => {};
    await page.submitAlertClose();
    assert.equal(page.alertCloseRemark, '已复核冷却系统');
    assert.equal(page.alertActionNeedsCheck, true);
    await page.submitAlertClose();
    assert.equal(requests.length, 1);
    available = true;
    page.$http.get = async () => ({ data: { id: 33, status: 1 } });
    await page.recheckAlertAction();
    assert.equal(page.alertActionNeedsCheck, false);
    await page.submitAlertClose();
    assert.deepEqual(requests[1], ['/api/alert/handle/33', '已复核冷却系统']);
    assert.equal(page.tracedAlert.statusCode, 2);
});

test('a pending refresh cannot overwrite the result of closing alerts', async () => {
    let resolveOldList;
    let resolveOldStats;
    const oldList = new Promise(resolve => { resolveOldList = resolve; });
    const oldStats = new Promise(resolve => { resolveOldStats = resolve; });
    const page = alertPage({
        get: url => url.includes('/list') ? oldList : oldStats,
        put: async () => ({ total: 1, processing: 0, handled: 1, updated: 1 })
    });
    const pending = page.refreshAlerts();
    page.$http.get = async () => [{ id: 1, status: 2 }];
    await page.handleAllAlerts();
    resolveOldList([{ id: 1, status: 1 }]);
    resolveOldStats({ total: 1, processing: 1 });
    await pending;

    assert.equal(page.alerts[0].status, '已处理');
    assert.equal(page.handledAlerts, 1);
    assert.equal(page.processingAlerts, 0);
    assert.equal(page.refreshPending, false);
});
