const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const test = require('node:test');

const source = fs.readFileSync(path.join(__dirname, '../../main/resources/static/js/app-workflow.js'), 'utf8');
const end = source.indexOf('        const FaultDiagnosis =');
assert.ok(end > 0);
const Tasks = vm.runInNewContext(source.slice(0, end) + '\nTasks;', {
    Sidebar: {},
    RoleAccess: { MAINTENANCE: '3' }
});

test('repair assignment only offers maintenance staff while general tasks allow operators', () => {
    const page = {
        currentTask: { type: '1' },
        assignees: [{ id: 4, role: 3 }, { id: 6, role: 4 }],
        ...Tasks.methods
    };
    assert.deepEqual(Array.from(Tasks.computed.eligibleAssignees.call(page), user => user.id), [4]);
    page.currentTask.type = '2';
    assert.deepEqual(Array.from(Tasks.computed.eligibleAssignees.call(page), user => user.id), [4, 6]);
});

test('assigning an existing alarm task preserves its device and source alarm', () => {
    const page = { ...Tasks.methods, getAssigneeLabel() { return '未分配'; } };
    const task = page.normalizeTask({
        id: 2, taskName: '告警维修任务', taskType: '1', status: 0,
        userId: null, deviceId: 16, alarmId: 33
    });
    task.assigneeId = 4;
    const payload = page.toTaskPayload(task);
    assert.equal(payload.id, 2);
    assert.equal(payload.userId, 4);
    assert.equal(payload.deviceId, 16);
    assert.equal(payload.alarmId, 33);
    assert.equal(payload.status, 0);
});

test('worker opens assigned pending repair in the maintenance execution flow', () => {
    let destination;
    const page = {
        ...Tasks.methods,
        taskDialogVisible: true,
        $router: { push(route) { destination = route; } }
    };
    page.goToMaintenanceExecution({ id: 22, status: 0 });
    assert.equal(page.taskDialogVisible, false);
    assert.equal(destination.path, '/maintenance-execution');
    assert.equal(destination.query.taskId, '22');
    page.goToMaintenanceExecution({ id: 22, status: 1 });
    assert.equal(Object.keys(destination.query).length, 0);
    page.goToMaintenanceExecution({ id: 22, status: 1, executionId: 37 });
    assert.equal(destination.query.executionId, '37');
});

test('read-only stage survives normalization and is never submitted as task input', () => {
    const page = { ...Tasks.methods, getAssigneeLabel() { return 'worker'; } };
    const task = page.normalizeTask({ id: 22, taskType: '1', status: 1, userId: 9,
        executionId: 37, processStage: 'PENDING_REVIEW', processStageLabel: '待复核',
        processStageDetail: '维修结果已提交' });
    assert.equal(task.processStage, 'PENDING_REVIEW');
    assert.equal(task.executionId, 37);
    const payload = page.toTaskPayload(task);
    assert.equal('processStage' in payload, false);
    assert.equal('executionId' in payload, false);
    assert.equal('progress' in payload, false);
});
