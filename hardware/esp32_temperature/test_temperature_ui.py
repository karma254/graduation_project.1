import unittest
from temperature_ui import parse_sample


class SampleValidationTest(unittest.TestCase):
    def test_real_sample_is_accepted(self):
        self.assertEqual(parse_sample('{"status":"ok","temperature_c":23.88}'),
                         {'status': 'ok', 'temperature_c': 23.88})

    def test_boot_messages_and_nonobjects_are_ignored(self):
        for raw in ['MicroPython v1.29.0', '>>>', '[1,2]', 'null', '{']:
            with self.subTest(raw=raw):
                self.assertIsNone(parse_sample(raw))

    def test_invalid_temperatures_never_become_live_values(self):
        for value in ['null', 'true', '"24.0"', 'NaN', 'Infinity', '-127', '126']:
            with self.subTest(value=value):
                self.assertIsNone(parse_sample('{"status":"ok","temperature_c":' + value + '}'))

    def test_missing_and_unknown_status_are_ignored(self):
        self.assertIsNone(parse_sample('{"temperature_c":22}'))
        self.assertIsNone(parse_sample('{"status":"unknown"}'))

    def test_sensor_failures_are_preserved(self):
        for status in ['sensor_not_found', 'read_failed', 'multiple_sensors']:
            with self.subTest(status=status):
                self.assertEqual(parse_sample('{"status":"' + status + '"}'), {'status': status})


if __name__ == '__main__':
    unittest.main()
