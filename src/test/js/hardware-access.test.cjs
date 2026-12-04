const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const context = { window: {} };
vm.runInNewContext(fs.readFileSync('src/main/resources/static/js/hardware-access.js', 'utf8'), context);
const helper = context.window.HardwareAccessUtils;

test('stopped, stale, failing and disconnected data cannot display as live temperature', () => {
    const status = {running:true,connected:true,state:'online',currentTemperature:22,lastSavedAt:10000};
    assert.equal(helper.fresh(status, 11000, 8), true);
    assert.equal(helper.fresh(status, 18000, 8), false);
    for (const changes of [{running:false},{connected:false},{state:'sensor_error'},{currentTemperature:null},{currentTemperature:NaN}]) {
        assert.equal(helper.fresh({...status,...changes}, 11000, 8), false);
    }
});

test('chart preserves missing intervals rather than connecting gaps', () => {
    const rows = helper.chartPoints([{time:1000,temperature:20},{time:2800,temperature:21},{time:20000,temperature:22}],8);
    assert.equal(rows.length,4);
    assert.equal(rows[2][1],null);
    assert.equal(rows[3][1],22);
});

test('empty and invalid temperatures remain empty', () => {
    assert.equal(helper.temperature(null),'—');
    assert.equal(helper.temperature(NaN),'—');
    assert.equal(helper.temperature(0),'0.00');
    assert.equal(helper.chartPoints([],8).length,0);
});
