        const TaskForm = {
            toPayload(task) {
                return {
                    id: task.id,
                    taskName: task.title,
                    taskType: String(task.type || '1'),
                    userId: task.assigneeId ? Number(task.assigneeId) : null,
                    deviceId: task.deviceId ? Number(task.deviceId) : null,
                    alarmId: task.alarmId ? Number(task.alarmId) : null,
                    taskContent: task.description || '',
                    status: Number(task.status != null ? task.status : 0),
                    startTime: task.startTime || null,
                    endTime: task.deadline || null,
                    remark: task.remark || ''
                };
            },
            assigneeLabel(user) {
                if (!user) return '';
                const name = user.realName || user.username || ('用户' + user.id);
                const role = String(user.role) === RoleAccess.MAINTENANCE ? '运维' : '操作';
                return name + ' · ' + role;
            }
        };

        const Tasks = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main>
                            <div class="page-title">
                                <i class="el-icon-tickets"></i>
                                <span>任务管理</span>
                            </div>
                            
                            <!-- 任务筛选 -->
                            <el-form :inline="true" :model="filterForm" class="filter-form">
                                <el-form-item label="任务状态">
                                    <el-select v-model="filterForm.status" placeholder="全部">
                                        <el-option label="全部" value=""></el-option>
                                        <el-option label="待处理" value="0"></el-option>
                                        <el-option label="处理中" value="1"></el-option>
                                        <el-option label="已完成" value="2"></el-option>
                                        <el-option label="已取消" value="3"></el-option>
                                    </el-select>
                                </el-form-item>
                                <el-form-item label="任务类型">
                                    <el-select v-model="filterForm.type" placeholder="全部">
                                        <el-option label="全部" value=""></el-option>
                                        <el-option label="维修任务" value="1"></el-option>
                                        <el-option label="巡检任务" value="2"></el-option>
                                        <el-option label="维护任务" value="3"></el-option>
                                        <el-option label="其他任务" value="4"></el-option>
                                    </el-select>
                                </el-form-item>
                                <el-form-item label="创建时间">
                                    <el-date-picker
                                        v-model="filterForm.createTime"
                                        type="daterange"
                                        range-separator="至"
                                        start-placeholder="开始日期"
                                        end-placeholder="结束日期"
                                    ></el-date-picker>
                                </el-form-item>
                                <el-form-item>
                                    <el-button type="primary" @click="loadTasks">查询</el-button>
                                    <el-button @click="resetFilter">重置</el-button>
                                    <el-button v-if="canManageTasks" type="success" @click="openCreateTaskDialog">新建任务</el-button>
                                </el-form-item>
                            </el-form>
                            
                            <p class="workbench-empty">处理阶段由分派、执行和复核记录自动更新，列表每 30 秒刷新。</p>
                            <!-- 任务列表 -->
                            <el-table :data="tasks" style="width: 100%" border>
                                <el-table-column prop="id" label="任务ID" width="80"></el-table-column>
                                <el-table-column prop="title" label="任务标题"></el-table-column>
                                <el-table-column prop="type" label="任务类型" width="120">
                                    <template slot-scope="scope">
                                        <el-tag :type="getTaskTypeTag(scope.row.type)">{{ getTaskTypeText(scope.row.type) }}</el-tag>
                                    </template>
                                </el-table-column>
                                <el-table-column prop="status" label="任务状态" width="120">
                                    <template slot-scope="scope">
                                        <el-tag :type="getTaskStatusTag(scope.row.status)">{{ getTaskStatusText(scope.row.status) }}</el-tag>
                                    </template>
                                </el-table-column>
                                <el-table-column prop="assignee" label="负责人"></el-table-column>
                                <el-table-column prop="createTime" label="创建时间" width="180"></el-table-column>
                                <el-table-column prop="deadline" label="截止时间" width="180"></el-table-column>
                                <el-table-column prop="processStageLabel" label="处理阶段" width="160">
                                    <template slot-scope="scope">
                                        <el-tooltip :content="scope.row.processStageDetail" placement="top">
                                            <el-tag :type="getProcessStageTag(scope.row.processStage)">{{ scope.row.processStageLabel }}</el-tag>
                                        </el-tooltip>
                                    </template>
                                </el-table-column>
                                <el-table-column label="操作" width="150">
                                    <template slot-scope="scope">
                                        <el-button type="primary" size="small" @click="viewTask(scope.row)">查看</el-button>
                                        <el-button type="success" size="small" @click="editTask(scope.row)" v-if="canEditTask(scope.row) && scope.row.status !== 2 && scope.row.status !== 3">{{ canManageTasks && !scope.row.assigneeId ? '分派' : '编辑' }}</el-button>
                                        <el-button type="warning" size="small" @click="goToMaintenanceExecution(scope.row)" v-if="canOpenMaintenance && isMaintenanceTaskType(scope.row.type) && (scope.row.executionId || (!canManageTasks && scope.row.status === 0))">{{ canManageTasks && scope.row.processStage === 'PENDING_REVIEW' ? '复核维修' : (scope.row.executionId ? '维修记录' : '开始维修') }}</el-button>
                                        <el-button type="danger" size="small" @click="deleteTask(scope.row.id)" v-if="canManageTasks && scope.row.status === 0">删除</el-button>
                                    </template>
                                </el-table-column>
                            </el-table>
                            
                            <!-- 分页 -->
                            <div class="pagination">
                                <el-pagination
                                    @size-change="handleSizeChange"
                                    @current-change="handleCurrentChange"
                                    :current-page="pageNum"
                                    :page-sizes="[10, 20, 50, 100]"
                                    :page-size="pageSize"
                                    layout="total, sizes, prev, pager, next, jumper"
                                    :total="total"
                                ></el-pagination>
                            </div>
                            
                            <!-- 任务详情对话框 -->
                            <el-dialog :title="isEditMode ? (currentTask.id ? '编辑与分派任务' : '新建任务') : '任务详情'" :visible.sync="taskDialogVisible" width="800px" append-to-body destroy-on-close>
                                <el-form :model="currentTask" label-width="100px">
                                    <el-form-item label="任务标题">
                                        <el-input v-model="currentTask.title" :disabled="!isEditMode"></el-input>
                                    </el-form-item>
                                    <el-form-item label="任务类型">
                                        <el-select v-model="currentTask.type" :disabled="!isEditMode || !canManageTasks || (currentTask.id && isMaintenanceTaskType(currentTask.type) && Number(originalTaskStatus) !== 0)" @change="onTaskTypeChange" placeholder="选择任务类型">
                                            <el-option label="维修任务" value="1"></el-option>
                                            <el-option label="巡检任务" value="2"></el-option>
                                            <el-option label="维护任务" value="3"></el-option>
                                            <el-option label="其他任务" value="4"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="任务状态">
                                        <el-select v-model="currentTask.status" :disabled="!isEditMode || (isMaintenanceTaskType(currentTask.type) && (!canManageTasks || (currentTask.id && Number(originalTaskStatus) !== 0)))" placeholder="选择任务状态">
                                            <el-option label="待处理" :value="0"></el-option>
                                            <el-option label="处理中" :value="1" :disabled="isMaintenanceTaskType(currentTask.type)"></el-option>
                                            <el-option label="已完成" :value="2" :disabled="isMaintenanceTaskType(currentTask.type)"></el-option>
                                            <el-option label="已取消" :value="3" :disabled="isMaintenanceTaskType(currentTask.type) && (!canManageTasks || !currentTask.id)"></el-option>
                                        </el-select>
                                        <div v-if="isMaintenanceTaskType(currentTask.type)" class="workbench-empty">运维人员在“维修执行”填写维修结果并提交复核；班组长或管理员复核通过后，任务自动完成。</div>
                                    </el-form-item>
                                    <el-form-item label="负责人">
                                        <el-select
                                            v-if="canManageTasks"
                                            v-model="currentTask.assigneeId"
                                            :disabled="!isEditMode"
                                            clearable
                                            filterable
                                            placeholder="请选择负责人"
                                            no-data-text="暂无符合条件的启用人员"
                                            style="width: 100%;"
                                        >
                                            <el-option
                                                v-for="user in eligibleAssignees"
                                                :key="user.id"
                                                :label="formatAssignee(user)"
                                                :value="user.id"
                                            ></el-option>
                                        </el-select>
                                        <div v-if="canManageTasks && isEditMode" class="workbench-empty">
                                            <span v-if="isMaintenanceTaskType(currentTask.type)">维修、维护任务只能分派给启用的运维人员。</span>
                                            <span v-if="!eligibleAssignees.length">暂无可分派人员，请联系管理员在用户管理中设置人员角色和启用状态。</span>
                                        </div>
                                        <el-input v-else v-model="currentTask.assignee" disabled></el-input>
                                    </el-form-item>
                                    <el-form-item label="任务描述">
                                        <el-input type="textarea" v-model="currentTask.description" :disabled="!isEditMode" rows="4"></el-input>
                                    </el-form-item>
                                    <el-form-item label="截止时间">
                                        <el-date-picker v-model="currentTask.deadline" type="datetime" :disabled="!isEditMode"></el-date-picker>
                                    </el-form-item>
                                    <el-form-item label="处理阶段" v-if="currentTask.id">
                                        <el-tag :type="getProcessStageTag(currentTask.processStage)">{{ currentTask.processStageLabel }}</el-tag>
                                        <p class="workbench-empty">{{ currentTask.processStageDetail }}</p>
                                        <el-button v-if="canOpenMaintenance && isMaintenanceTaskType(currentTask.type) && (currentTask.executionId || (!canManageTasks && currentTask.status === 0))" type="text" @click="goToMaintenanceExecution(currentTask)">{{ currentTask.executionId ? '查看对应维修记录' : '开始维修' }}</el-button>
                                    </el-form-item>
                                    <el-form-item label="备注" v-if="isEditMode">
                                        <el-input type="textarea" v-model="currentTask.remark" rows="3"></el-input>
                                    </el-form-item>
                                    <el-form-item label="来源告警" v-if="currentTask.alarmId">
                                        <el-button type="text" @click="taskDialogVisible = false; $router.push({ path: '/alert', query: { alertId: String(currentTask.alarmId) } })">告警 #{{ currentTask.alarmId }}</el-button>
                                    </el-form-item>
                                </el-form>
                                <div v-if="currentTask.id && !isEditMode" class="workflow-history">
                                    <strong>处理时间线</strong>
                                    <div v-if="timelineLoading" class="workbench-empty">正在读取时间线…</div>
                                    <div v-else-if="!taskTimeline.length" class="workbench-empty">暂无流转记录</div>
                                    <div class="workflow-history-row" v-for="(event, index) in taskTimeline" :key="event && event.id ? 'event-' + event.id : 'snapshot-' + index" v-if="event">
                                        <span>{{ timelineAction(event.action) }}</span>
                                        <span>{{ $utils.formatDate(event.occurredAt) }}</span>
                                        <small v-if="event.actorId">操作人 #{{ event.actorId }}</small>
                                        <small v-if="event.oldStatus !== null && event.oldStatus !== undefined">{{ event.oldStatus }} → {{ event.newStatus }}</small>
                                        <p v-if="event.remark">{{ event.remark }}</p>
                                    </div>
                                </div>
                                <div slot="footer" class="dialog-footer">
                                    <el-button @click="taskDialogVisible = false">取消</el-button>
                                    <el-button type="primary" @click="saveTask" v-if="isEditMode">保存</el-button>
                                </div>
                            </el-dialog>
                        </el-main>
                    </el-container>
                </el-container>
            `,
            components: {
                Sidebar
            },
            data() {
                return {
                    filterForm: {
                        status: '',
                        type: '',
                        createTime: ''
                    },
                    tasks: [],
                    currentTask: {},
                    originalTaskStatus: null,
                    taskTimeline: [],
                    timelineLoading: false,
                    assignees: [],
                    taskDialogVisible: false,
                    isEditMode: false,
                    pageNum: 1,
                    pageSize: 10,
                    total: 0,
                    refreshTimer: null
                };
            },
            computed: {
                canManageTasks() {
                    return RoleAccess.hasAny([RoleAccess.ADMIN, RoleAccess.LEADER]);
                },
                canOpenMaintenance() {
                    return RoleAccess.hasAny([RoleAccess.ADMIN, RoleAccess.LEADER, RoleAccess.MAINTENANCE]);
                },
                currentUserId() {
                    return Number(sessionStorage.getItem('userId') || 0);
                },
                eligibleAssignees() {
                    return this.assignees.filter(user => this.isAssignableToCurrentTask(user));
                }
            },
            methods: {
                normalizeTask(task) {
                    if (!task) return null;
                    return {
                        id: task.id,
                        title: task.title || task.taskName || '',
                        type: String(task.type || task.taskType || '1'),
                        status: Number(task.status != null ? task.status : 0),
                        assignee: task.assignee || task.userName || this.getAssigneeLabel(task.userId),
                        assigneeId: task.userId || '',
                        deviceId: task.deviceId || '',
                        alarmId: task.alarmId || null,
                        description: task.description || task.taskContent || '',
                        deadline: task.deadline || task.endTime || '',
                        startTime: task.startTime || '',
                        createTime: task.createTime || '',
                        processStage: task.processStage || '',
                        processStageLabel: task.processStageLabel || '阶段未读取',
                        processStageDetail: task.processStageDetail || '请刷新列表读取最新处理阶段',
                        executionId: task.executionId || null,
                        remark: task.remark || ''
                    };
                },
                toTaskPayload: TaskForm.toPayload,
                loadAssignees() {
                    if (!this.canManageTasks) {
                        return Promise.resolve();
                    }
                    return this.$http.get('/api/task/assignees')
                        .then(response => {
                            const body = CodexApi.body(response);
                            this.assignees = Array.isArray(body) ? body : [];
                        })
                        .catch(error => {
                            console.error('加载任务负责人失败:', error);
                            this.$message.error('加载任务负责人失败');
                        });
                },
                formatAssignee: TaskForm.assigneeLabel,
                isMaintenanceTaskType(taskType) {
                    return ['1', '3'].indexOf(String(taskType)) !== -1;
                },
                isAssignableToCurrentTask(user) {
                    return !this.isMaintenanceTaskType(this.currentTask.type)
                        || String(user.role) === RoleAccess.MAINTENANCE;
                },
                getAssigneeLabel(userId) {
                    if (!userId) return '未分配';
                    if (!this.canManageTasks) {
                        return sessionStorage.getItem('username') || ('用户' + userId);
                    }
                    const user = this.assignees.find(item => String(item.id) === String(userId));
                    return user ? this.formatAssignee(user) : ('用户' + userId);
                },
                canEditTask(task) {
                    if (this.canManageTasks) return true;
                    if (!this.currentUserId) return false;
                    return String(task.assigneeId) === String(this.currentUserId);
                },
                loadTasks(options) {
                    return this.$http.get('/api/task/list', {
                        params: {
                            status: this.filterForm.status,
                            type: this.filterForm.type,
                            pageNum: this.pageNum,
                            pageSize: this.pageSize
                        }
                    })
                    .then(response => {
                        const body = typeof CodexApi !== 'undefined' && CodexApi.body
                            ? CodexApi.body(response)
                            : response.data;
                        const rows = Array.isArray(body)
                            ? body
                            : (body && Array.isArray(body.list) ? body.list : []);
                        let normalized = rows.map(item => this.normalizeTask(item)).filter(Boolean);

                        if (this.filterForm.status !== '') {
                            normalized = normalized.filter(item => Number(item.status) === Number(this.filterForm.status));
                        }
                        if (this.filterForm.type !== '') {
                            normalized = normalized.filter(item => String(item.type) === String(this.filterForm.type));
                        }

                        this.total = normalized.length;
                        const start = (this.pageNum - 1) * this.pageSize;
                        const end = start + this.pageSize;
                        this.tasks = normalized.slice(start, end);
                    })
                    .catch(error => {
                        console.error('加载任务列表失败:', error);
                        if (!(options && options.silent)) this.$message.error('加载任务列表失败');
                    });
                },
                resetFilter() {
                    this.filterForm = {
                        status: '',
                        type: '',
                        createTime: ''
                    };
                    this.loadTasks();
                },
                openCreateTaskDialog() {
                    this.currentTask = {
                        title: '',
                        type: '1',
                        status: 0,
                        assignee: '',
                        assigneeId: '',
                        description: '',
                        deadline: '',
                        remark: ''
                    };
                    this.isEditMode = true;
                    this.originalTaskStatus = 0;
                    this.taskDialogVisible = true;
                },
                viewTask(task) {
                    this.currentTask = { ...task };
                    this.isEditMode = false;
                    this.originalTaskStatus = task.status;
                    this.taskDialogVisible = true;
                    this.loadTaskTimeline(task.id);
                },
                openTaskFromRoute() {
                    const id = Number(this.$route.query.taskId);
                    if (!id) return;
                    this.$http.get('/api/task/get/' + id).then(response => {
                        this.viewTask(this.normalizeTask(CodexApi.body(response)));
                    }).catch(error => this.$message.error(error.message || '无法打开任务'));
                },
                loadTaskTimeline(id) {
                    this.taskTimeline = [];
                    this.timelineLoading = true;
                    this.$http.get('/api/task/timeline/' + id).then(response => {
                        const events = CodexApi.body(response);
                        this.taskTimeline = Array.isArray(events) ? events.filter(event => event && typeof event === 'object') : [];
                    }).catch(error => this.$message.error(error.message || '加载时间线失败'))
                        .finally(() => { this.timelineLoading = false; });
                },
                timelineAction(action) {
                    const labels = { ALARM_CREATED: '告警生成', ALARM_HANDLED: '告警关闭', ALARM_ARCHIVED: '告警归档', TASK_CREATED: '任务创建', TASK_UPDATED: '任务更新', TASK_STATUS_CHANGED: '任务状态变更', EXECUTION_STARTED: '开始维修', EXECUTION_SUBMITTED: '提交复核', REVIEW_APPROVED: '复核通过', REVIEW_RETURNED: '退回整改' };
                    return labels[action] || action;
                },
                editTask(task) {
                    this.currentTask = { ...task };
                    this.isEditMode = true;
                    this.originalTaskStatus = task.status;
                    this.taskDialogVisible = true;
                },
                onTaskTypeChange(type) {
                    if (this.isMaintenanceTaskType(type)) this.currentTask.status = 0;
                },
                goToMaintenanceExecution(task) {
                    this.taskDialogVisible = false;
                    this.$router.push({ path: '/maintenance-execution',
                        query: task.executionId ? { executionId: String(task.executionId) }
                            : Number(task.status) === 0 ? { taskId: String(task.id) } : {} });
                },
                saveTask() {
                    if (!this.currentTask.title) {
                        this.$message.error('任务标题不能为空');
                        return;
                    }

                    const payload = this.toTaskPayload(this.currentTask);
                    const request = this.currentTask.id
                        ? this.$http.put('/api/task/update', payload)
                        : this.$http.post('/api/task/add', payload);
                    request
                        .then(response => {
                            this.$message.success('保存成功');
                            this.taskDialogVisible = false;
                            this.loadTasks();
                        })
                        .catch(error => {
                            console.error('保存任务失败:', error);
                            this.$message.error(error.message || '保存任务失败');
                        });
                },
                deleteTask(id) {
                    this.$confirm('确定要删除这个任务吗？', '提示', {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    })
                    .then(() => {
                        this.$http.delete(`/api/task/delete/${id}`)
                            .then(response => {
                                this.$message.success('删除成功');
                                this.loadTasks();
                            })
                            .catch(error => {
                                console.error('删除任务失败:', error);
                                this.$message.error('删除任务失败');
                            });
                    })
                    .catch(() => {});
                },
                getTaskTypeText(type) {
                    const typeMap = {
                        '1': '维修任务',
                        '2': '巡检任务',
                        '3': '维护任务',
                        '4': '其他任务'
                    };
                    return typeMap[type] || '未知';
                },
                getTaskTypeTag(type) {
                    const tagMap = {
                        '1': 'danger',
                        '2': 'warning',
                        '3': 'success',
                        '4': 'info'
                    };
                    return tagMap[type] || 'info';
                },
                getTaskStatusText(status) {
                    const statusMap = {
                        '0': '待处理',
                        '1': '处理中',
                        '2': '已完成',
                        '3': '已取消'
                    };
                    return statusMap[status] || '未知';
                },
                getProcessStageTag(stage) {
                    if (stage === 'COMPLETED') return 'success';
                    if (['REWORK', 'RECORD_MISMATCH', 'EXECUTION_FAILED'].indexOf(stage) !== -1) return 'danger';
                    if (['IN_PROGRESS', 'PENDING_REVIEW', 'HISTORICAL_COMPLETED'].indexOf(stage) !== -1) return 'warning';
                    return 'info';
                },
                getTaskStatusTag(status) {
                    const tagMap = {
                        '0': 'info',
                        '1': 'warning',
                        '2': 'success',
                        '3': 'danger'
                    };
                    return tagMap[status] || 'info';
                },
                handleSizeChange(size) {
                    this.pageSize = size;
                    this.loadTasks();
                },
                handleCurrentChange(current) {
                    this.pageNum = current;
                    this.loadTasks();
                }
            },
            mounted() {
                this.loadAssignees().finally(() => this.loadTasks());
                this.openTaskFromRoute();
                this.refreshTimer = setInterval(() => {
                    if (!document.hidden && !this.taskDialogVisible) this.loadTasks({ silent: true });
                }, 30000);
            },
            beforeDestroy() {
                clearInterval(this.refreshTimer);
            }
        };

        // 故障诊断组件
        const FaultDiagnosis = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main>
                            <div class="page-title">
                                <i class="el-icon-warning"></i>
                                <span>故障诊断</span>
                            </div>

                            <div class="fault-diagnosis-shell">
                                <section class="fault-diagnosis-hero">
                                    <div class="fault-diagnosis-copy">
                                        <div class="fault-diagnosis-eyebrow">Fault Diagnosis Console</div>
                                        <div class="fault-diagnosis-title">知识图谱与 AI 协同诊断工作台</div>
                                        <div class="fault-diagnosis-subtitle">围绕设备症状、图谱候选故障和增强推理结果形成统一诊断视图，帮助你更快完成故障定位、风险判断和维修任务下发。</div>
                                        <div class="fault-diagnosis-meta">
                                            <div class="fault-diagnosis-meta-chip"><i class="el-icon-cpu"></i>{{ getSelectedDeviceLabel() }}</div>
                                            <div class="fault-diagnosis-meta-chip"><i class="el-icon-warning-outline"></i>{{ diagnosisForm.symptoms ? '已录入症状' : '等待症状输入' }}</div>
                                            <div class="fault-diagnosis-meta-chip"><i class="el-icon-connection"></i>{{ diagnosisResult ? '图谱诊断已生成' : '待触发图谱推理' }}</div>
                                        </div>
                                    </div>
                                    <div class="fault-diagnosis-summary">
                                        <div class="fault-diagnosis-summary-card">
                                            <div class="label">当前诊断状态</div>
                                            <div class="value">{{ diagnosisResult ? '已生成结果' : '待开始' }}</div>
                                            <div class="note">当前页面会同时承载知识图谱主诊断和 AI 辅助增强结论。</div>
                                        </div>
                                        <div class="fault-diagnosis-summary-card">
                                            <div class="label">严重程度</div>
                                            <div class="value">{{ getSeverityText(diagnosisForm.severity) }}</div>
                                            <div class="note">支持按轻微、一般、严重、紧急四档快速标注当前故障优先级。</div>
                                        </div>
                                        <div class="fault-diagnosis-summary-card">
                                            <div class="label">候选故障数</div>
                                            <div class="value">{{ getCandidateFaultCount() }}</div>
                                            <div class="note">根据图谱命中症状与设备类型生成候选结果，为后续增强推理提供基础。</div>
                                        </div>
                                        <div class="fault-diagnosis-summary-card">
                                            <div class="label">AI 状态</div>
                                            <div class="value">{{ diagnosisResult ? getAiStatusText(diagnosisResult.aiEnhancedDiagnosis) : '待触发' }}</div>
                                            <div class="note">大模型只做辅助增强，不替代知识图谱主链路与证据来源。</div>
                                        </div>
                                    </div>
                                </section>

                                <section class="fault-diagnosis-workbench">
                                    <el-card shadow="hover" class="fault-diagnosis-form-card">
                                        <template slot="header">
                                            <div style="font-weight: 700;">诊断输入区</div>
                                        </template>
                                        <el-form :model="diagnosisForm" label-position="top">
                                            <div class="fault-diagnosis-form-grid">
                                                <el-form-item label="设备编码">
                                                    <el-select v-model="diagnosisForm.deviceId" placeholder="选择设备" filterable :disabled="isDiagnosing">
                                                        <el-option
                                                            v-for="device in devices"
                                                            :key="device.deviceCode || device.id"
                                                            :label="formatDeviceOption(device)"
                                                            :value="device.deviceCode || device.id"
                                                        ></el-option>
                                                    </el-select>
                                                </el-form-item>
                                                <el-form-item label="严重程度">
                                                    <el-select v-model="diagnosisForm.severity" placeholder="选择严重程度" :disabled="isDiagnosing">
                                                        <el-option label="轻微" value="1"></el-option>
                                                        <el-option label="一般" value="2"></el-option>
                                                        <el-option label="严重" value="3"></el-option>
                                                        <el-option label="紧急" value="4"></el-option>
                                                    </el-select>
                                                </el-form-item>
                                                <el-form-item class="span-2" label="故障症状">
                                                    <el-input type="textarea" v-model="diagnosisForm.symptoms" placeholder="请尽量描述现象、异响、振动、温升、停机表现或现场观测结果" rows="4" :disabled="isDiagnosing"></el-input>
                                                </el-form-item>
                                                <el-form-item label="故障时间">
                                                    <el-date-picker v-model="diagnosisForm.faultTime" type="datetime" placeholder="选择故障时间" :disabled="isDiagnosing"></el-date-picker>
                                                </el-form-item>
                                                <el-form-item label="诊断模式">
                                                    <div class="fault-diagnosis-tag-group">
                                                        <el-tag size="small" type="info">知识图谱主诊断</el-tag>
                                                        <el-tag size="small" :type="getAiTagType(diagnosisResult && diagnosisResult.aiEnhancedDiagnosis)">{{ diagnosisResult ? getAiStatusText(diagnosisResult.aiEnhancedDiagnosis) : 'AI 待触发' }}</el-tag>
                                                    </div>
                                                </el-form-item>
                                            </div>
                                            <div class="fault-diagnosis-actions">
                                                <el-button type="primary" class="fault-diagnosis-primary-btn" @click="diagnose" :loading="isDiagnosing" :disabled="isDiagnosing">{{ isDiagnosing ? '诊断进行中...' : '开始诊断' }}</el-button>
                                                <div class="fault-diagnosis-action-note" :class="{ 'is-busy': isDiagnosing }">{{ isDiagnosing ? '系统正在执行知识图谱检索与 AI 增强推理，请勿重复提交。' : '建议优先输入更具体的现场症状，以提高知识图谱命中质量和 AI 增强解释质量。' }}</div>
                                            </div>
                                        </el-form>
                                    </el-card>

                                    <div class="fault-diagnosis-side-panel">
                                        <div class="fault-diagnosis-panel">
                                            <div class="fault-diagnosis-panel-eyebrow">Realtime Context</div>
                                            <div class="fault-diagnosis-panel-title">{{ getSelectedDeviceLabel() }}</div>
                                            <div class="fault-diagnosis-panel-text">当前诊断会优先参考设备类型、症状输入和知识图谱候选故障。若启用 AI 增强，还会对候选结果做重排序与解释补充。</div>
                                            <div class="fault-diagnosis-panel-grid">
                                                <div class="fault-diagnosis-panel-metric">
                                                    <div class="label">历史记录</div>
                                                    <div class="value">{{ total }}</div>
                                                </div>
                                                <div class="fault-diagnosis-panel-metric">
                                                    <div class="label">当前等级</div>
                                                    <div class="value">{{ getSeverityText(diagnosisForm.severity) }}</div>
                                                </div>
                                                <div class="fault-diagnosis-panel-metric">
                                                    <div class="label">结果来源</div>
                                                    <div class="value">{{ getKnowledgeSourceText() }}</div>
                                                </div>
                                                <div class="fault-diagnosis-panel-metric">
                                                    <div class="label">AI 状态</div>
                                                    <div class="value">{{ diagnosisResult ? getAiStatusText(diagnosisResult.aiEnhancedDiagnosis) : '待触发' }}</div>
                                                </div>
                                            </div>
                                        </div>

                                        <div class="fault-diagnosis-panel">
                                            <div class="fault-diagnosis-panel-eyebrow">Operator Guide</div>
                                            <div class="fault-diagnosis-panel-title">诊断录入建议</div>
                                            <div class="fault-diagnosis-panel-list">
                                                <div class="fault-diagnosis-panel-list-item">症状建议带上“异响、振动、温度、压力、泄漏、停机表现”等关键词。</div>
                                                <div class="fault-diagnosis-panel-list-item">优先使用系统内已有设备进行诊断，能提升图谱匹配的设备类型精度。</div>
                                                <div class="fault-diagnosis-panel-list-item">AI 增强更适合做解释和补充排查，不建议脱离图谱结果单独判断。</div>
                                            </div>
                                        </div>
                                    </div>
                                </section>

                                <el-card shadow="hover" v-if="diagnosisResult">
                                    <template slot="header">
                                        <div style="font-weight: 700;">诊断结果总览</div>
                                    </template>
                                    <div class="fault-diagnosis-results-grid">
                                        <div class="fault-diagnosis-result-card">
                                            <div class="label">故障类型</div>
                                            <div class="value">{{ diagnosisResult.faultType || '未识别' }}</div>
                                            <div class="note">图谱主链路给出的首选故障结论，用于维修任务生成与后续确认。</div>
                                        </div>
                                        <div class="fault-diagnosis-result-card">
                                            <div class="label">建议修复时间</div>
                                            <div class="value">{{ diagnosisResult.estimatedFixTime || '未知' }}</div>
                                            <div class="note">结合知识图谱维修方案估算的初步处理窗口，可用于排班。</div>
                                        </div>
                                        <div class="fault-diagnosis-result-card">
                                            <div class="label">AI 风险等级</div>
                                            <div class="value">{{ getAiRiskText(diagnosisResult.aiEnhancedDiagnosis) }}</div>
                                            <div class="note">若已启用增强模型，会结合图谱候选结果给出更细的风险提示。</div>
                                        </div>
                                    </div>

                                    <div class="fault-diagnosis-section-grid">
                                        <div class="fault-diagnosis-section-card">
                                            <div class="fault-diagnosis-section-title"><i class="el-icon-s-opportunity"></i>知识图谱主诊断</div>
                                            <div class="fault-diagnosis-result-list">
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">可能原因</span>
                                                    <span class="result-value">{{ diagnosisResult.possibleCauses || '未检测到' }}</span>
                                                </div>
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">严重程度</span>
                                                    <span class="result-value"><el-tag size="small" :type="getSeverityTagType(diagnosisResult.severity)">{{ getSeverityText(diagnosisResult.severity) }}</el-tag></span>
                                                </div>
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">建议操作</span>
                                                    <span class="result-value">{{ diagnosisResult.suggestedActions || '无' }}</span>
                                                </div>
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">修复难度</span>
                                                    <span class="result-value">{{ diagnosisResult.difficultyLevel || '未知' }}</span>
                                                </div>
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">参考案例</span>
                                                    <span class="result-value">{{ diagnosisResult.referenceCases || '无' }}</span>
                                                </div>
                                            </div>
                                        </div>

                                        <div class="fault-diagnosis-section-card" v-if="diagnosisResult.aiEnhancedDiagnosis">
                                            <div class="fault-diagnosis-section-title"><i class="el-icon-cpu"></i>AI 辅助增强诊断</div>
                                            <div class="fault-diagnosis-result-list">
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">综合结论</span>
                                                    <span class="result-value">{{ diagnosisResult.aiEnhancedDiagnosis.summary || '未返回' }}</span>
                                                </div>
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">建议故障</span>
                                                    <span class="result-value">{{ diagnosisResult.aiEnhancedDiagnosis.probableFault || diagnosisResult.faultType || '未返回' }}</span>
                                                </div>
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">诊断置信度</span>
                                                    <span class="result-value">{{ diagnosisResult.aiEnhancedDiagnosis.confidence || '0.00' }}</span>
                                                </div>
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">一致性</span>
                                                    <span class="result-value">{{ diagnosisResult.aiEnhancedDiagnosis.graphConsistency || '已参考知识图谱' }}</span>
                                                </div>
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">推理说明</span>
                                                    <span class="result-value">{{ diagnosisResult.aiEnhancedDiagnosis.reasoning || '未返回' }}</span>
                                                </div>
                                                <div class="fault-diagnosis-result-row" v-if="(diagnosisResult.aiEnhancedDiagnosis.recommendedActions || []).length">
                                                    <span class="result-label">增强建议</span>
                                                    <div class="result-value fault-diagnosis-tag-group">
                                                        <el-tag
                                                            v-for="(item, index) in diagnosisResult.aiEnhancedDiagnosis.recommendedActions"
                                                            :key="'action-' + index"
                                                            size="mini"
                                                        >{{ item }}</el-tag>
                                                    </div>
                                                </div>
                                                <div class="fault-diagnosis-result-row" v-if="(diagnosisResult.aiEnhancedDiagnosis.additionalChecks || []).length">
                                                    <span class="result-label">补充排查</span>
                                                    <div class="result-value fault-diagnosis-tag-group">
                                                        <el-tag
                                                            v-for="(item, index) in diagnosisResult.aiEnhancedDiagnosis.additionalChecks"
                                                            :key="'check-' + index"
                                                            type="info"
                                                            size="mini"
                                                        >{{ item }}</el-tag>
                                                    </div>
                                                </div>
                                            </div>
                                        </div>
                                    </div>

                                    <div class="fault-diagnosis-table-shell">
                                        <div class="fault-diagnosis-section-title"><i class="el-icon-tickets"></i>推荐维修方案</div>
                                        <el-table :data="diagnosisResult.maintenancePlan || []" style="width: 100%; margin-top: 16px;" border>
                                            <el-table-column prop="step" label="步骤" width="80"></el-table-column>
                                            <el-table-column prop="description" label="操作描述"></el-table-column>
                                            <el-table-column prop="tools" label="所需工具"></el-table-column>
                                            <el-table-column prop="time" label="预计时间"></el-table-column>
                                        </el-table>
                                        <div class="fault-diagnosis-action-bar">
                                            <el-button v-if="canManageTasks" type="primary" @click="createMaintenanceTask">生成维修任务</el-button>
                                            <el-button @click="exportResult">导出诊断结果</el-button>
                                        </div>
                                    </div>
                                </el-card>

                                <el-card shadow="hover">
                                    <template slot="header">
                                        <div class="fault-diagnosis-history-title">
                                            <div style="font-weight: 700;">历史诊断记录</div>
                                            <div class="fault-diagnosis-history-caption">快速回看既往诊断，可直接点击“查看”回填到当前工作台。</div>
                                        </div>
                                    </template>
                                    <el-table :data="diagnosisHistory" style="width: 100%" border>
                                        <el-table-column prop="id" label="诊断ID" width="80"></el-table-column>
                                        <el-table-column prop="deviceCode" label="设备编码" width="120"></el-table-column>
                                        <el-table-column prop="symptoms" label="故障症状" :show-overflow-tooltip="true"></el-table-column>
                                        <el-table-column prop="faultType" label="故障类型" width="180"></el-table-column>
                                        <el-table-column prop="diagnosisTime" label="诊断时间" width="180"></el-table-column>
                                        <el-table-column label="操作" width="120">
                                            <template slot-scope="scope">
                                                <el-button type="primary" size="small" @click="viewDiagnosisDetail(scope.row)">查看</el-button>
                                            </template>
                                        </el-table-column>
                                    </el-table>

                                    <div class="pagination" style="margin-top: 10px;">
                                        <el-pagination
                                            @size-change="handleSizeChange"
                                            @current-change="handleCurrentChange"
                                            :current-page="pageNum"
                                            :page-sizes="[10, 20, 50, 100]"
                                            :page-size="pageSize"
                                            layout="total, sizes, prev, pager, next, jumper"
                                            :total="total"
                                        ></el-pagination>
                                    </div>
                                </el-card>
                            </div>
                        </el-main>
                    </el-container>
                </el-container>
            `,
            components: {
                Sidebar
            },
            data() {
                return {
                    diagnosisForm: {
                        deviceId: '',
                        symptoms: '',
                        faultTime: '',
                        severity: '2'
                    },
                    isDiagnosing: false,
                    diagnosisResult: null,
                    diagnosisHistory: [],
                    devices: [],
                    pageNum: 1,
                    pageSize: 10,
                    total: 0
                };
            },
            computed: {
                canManageTasks() {
                    return RoleAccess.hasAny([RoleAccess.ADMIN, RoleAccess.LEADER]);
                }
            },
            methods: {
                loadDevices() {
                    this.$http.get('/api/device/list')
                        .then(response => {
                            const data = CodexApi.body(response);
                            this.devices = Array.isArray(data) ? data : (data && data.list) || [];
                            if (!this.devices.length) {
                                this.$message.warning('暂无可诊断设备，请先在设备管理中添加设备');
                            }
                        })
                        .catch(error => {
                            console.error('加载设备列表失败:', error);
                            this.$message.error('加载设备列表失败');
                        });
                },
                formatDeviceOption(device) {
                    if (!device) {
                        return '';
                    }
                    const code = device.deviceCode || device.code || device.id || '未编号';
                    const name = device.deviceName || device.name || device.deviceType || '未命名设备';
                    return code + ' - ' + name;
                },
                getSelectedDevice() {
                    return this.devices.find(device => String(device.deviceCode || device.id) === String(this.diagnosisForm.deviceId));
                },
                loadDiagnosisHistory() {
                    this.$http.get('/api/fault-diagnosis/history', {
                        params: {
                            pageNum: this.pageNum,
                            pageSize: this.pageSize
                        }
                    })
                    .then(response => {
                        const data = CodexApi.body(response) || {};
                        this.diagnosisHistory = data.list || [];
                        this.total = data.total || 0;
                    })
                    .catch(error => {
                        console.error('加载诊断历史失败:', error);
                        this.$message.error('加载诊断历史失败');
                    });
                },
                diagnose() {
                    if (this.isDiagnosing) {
                        return;
                    }
                    if (!this.diagnosisForm.deviceId) {
                        this.$message.error('请选择设备');
                        return;
                    }
                    if (!this.diagnosisForm.symptoms) {
                        this.$message.error('请描述故障症状');
                        return;
                    }
                    
                    const selectedDevice = this.getSelectedDevice();
                    if (!selectedDevice) {
                        this.$message.error('请选择设备管理中已存在的设备');
                        return;
                    }

                    const payload = Object.assign({}, this.diagnosisForm, {
                        deviceId: selectedDevice.deviceCode,
                        deviceCode: selectedDevice.deviceCode,
                        deviceName: selectedDevice.deviceName,
                        deviceType: selectedDevice.deviceType,
                        mysqlDeviceId: selectedDevice.id
                    });

                    this.isDiagnosing = true;
                    this.$message({
                        type: 'info',
                        message: '诊断已提交，系统正在执行知识图谱检索与 AI 增强分析',
                        duration: 1800
                    });

                    this.$http.post('/api/fault-diagnosis/diagnose', payload)
                        .then(response => {
                            this.diagnosisResult = CodexApi.body(response);
                            this.$message.success('诊断完成');
                            this.loadDiagnosisHistory();
                        })
                        .catch(error => {
                            console.error('故障诊断失败:', error);
                            this.$message.error('故障诊断失败');
                        })
                        .finally(() => {
                            this.isDiagnosing = false;
                        });
                },
                createMaintenanceTask() {
                    if (!this.diagnosisResult) {
                        this.$message.error('请先进行故障诊断');
                        return;
                    }

                    const taskData = {
                        taskName: `设备维修任务 - ${this.diagnosisResult.faultType || '故障诊断'}`,
                        taskType: '1',
                        userId: null,
                        deviceId: this.diagnosisForm.deviceId ? Number(this.diagnosisForm.deviceId) : null,
                        taskContent: `故障症状：${this.diagnosisForm.symptoms}\n可能原因：${this.diagnosisResult.possibleCauses}\n建议操作：${this.diagnosisResult.suggestedActions}`,
                        status: 0,
                        endTime: new Date().toISOString(),
                        remark: '来源：故障诊断模块'
                    };

                    this.$http.post('/api/task/add', taskData)
                        .then(response => {
                            this.$message.success('维修任务创建成功');
                        })
                        .catch(error => {
                            console.error('创建维修任务失败:', error);
                            this.$message.error('创建维修任务失败');
                        });
                },
                exportResult() {
                    if (!this.diagnosisResult) {
                        this.$message.error('请先进行故障诊断');
                        return;
                    }
                    
                    window.open('/api/fault-diagnosis/export?diagnosisId=' + this.diagnosisResult.id);
                },
                viewDiagnosisDetail(record) {
                    this.$http.get(`/api/fault-diagnosis/detail/${record.id}`)
                        .then(response => {
                            this.diagnosisResult = CodexApi.body(response);
                        })
                        .catch(error => {
                            console.error('加载诊断详情失败:', error);
                            this.$message.error('加载诊断详情失败');
                        });
                },
                getSeverityText(severity) {
                    const severityMap = {
                        '1': '轻微',
                        '2': '一般',
                        '3': '严重',
                        '4': '紧急'
                    };
                    return severityMap[severity] || '未知';
                },
                getSeverityTagType(severity) {
                    const tagMap = {
                        '1': 'info',
                        '2': 'warning',
                        '3': 'danger',
                        '4': 'danger'
                    };
                    return tagMap[severity] || 'info';
                },
                getSelectedDeviceLabel() {
                    const device = this.getSelectedDevice();
                    if (!device) {
                        return '未选择设备';
                    }
                    return this.formatDeviceOption(device);
                },
                getCandidateFaultCount() {
                    if (!this.diagnosisResult || !Array.isArray(this.diagnosisResult.matchedFaults)) {
                        return '0';
                    }
                    return String(this.diagnosisResult.matchedFaults.length);
                },
                getKnowledgeSourceText() {
                    if (!this.diagnosisResult || !this.diagnosisResult.knowledgeSource) {
                        return '待诊断';
                    }
                    return this.diagnosisResult.knowledgeSource === 'knowledge_graph' ? '知识图谱' : '设备兜底';
                },
                getAiStatusText(aiResult) {
                    if (!aiResult) {
                        return '未启用';
                    }
                    const statusMap = {
                        success: '增强成功',
                        fallback: '降级回退',
                        disabled: '未启用'
                    };
                    return statusMap[aiResult.status] || '已接入';
                },
                getAiTagType(aiResult) {
                    if (!aiResult) {
                        return 'info';
                    }
                    const tagMap = {
                        success: 'success',
                        fallback: 'warning',
                        disabled: 'info'
                    };
                    return tagMap[aiResult.status] || 'info';
                },
                getAiRiskText(aiResult) {
                    if (!aiResult || !aiResult.riskLevel) {
                        return '待评估';
                    }
                    return aiResult.riskLevel;
                },
                handleSizeChange(size) {
                    this.pageSize = size;
                    this.loadDiagnosisHistory();
                },
                handleCurrentChange(current) {
                    this.pageNum = current;
                    this.loadDiagnosisHistory();
                }
            },
            mounted() {
                this.loadDevices();
                this.loadDiagnosisHistory();
            }
        };

        // 维修执行组件
        const MaintenanceExecution = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main>
                            <div class="page-title">
                                <i class="el-icon-star-on"></i>
                                <span>维修执行</span>
                            </div>
                            
                            <!-- 维修任务筛选 -->
                            <el-form :inline="true" :model="filterForm" class="filter-form">
                                <el-form-item label="维修状态">
                                    <el-select v-model="filterForm.status" placeholder="全部">
                                        <el-option label="全部" value=""></el-option>
                                        <el-option label="待执行" value="0"></el-option>
                                        <el-option label="执行中" value="1"></el-option>
                                        <el-option label="待复核" value="2"></el-option>
                                        <el-option label="执行失败" value="3"></el-option>
                                        <el-option label="已关闭" value="4"></el-option>
                                        <el-option label="退回整改" value="5"></el-option>
                                    </el-select>
                                </el-form-item>
                                <el-form-item label="设备编码">
                                    <el-input v-model="filterForm.deviceCode" placeholder="设备编码"></el-input>
                                </el-form-item>
                                <el-form-item label="执行时间">
                                    <el-date-picker
                                        v-model="filterForm.executionTime"
                                        type="daterange"
                                        range-separator="至"
                                        start-placeholder="开始日期"
                                        end-placeholder="结束日期"
                                    ></el-date-picker>
                                </el-form-item>
                                <el-form-item>
                                    <el-button type="primary" @click="loadExecutions">查询</el-button>
                                    <el-button @click="resetFilter">重置</el-button>
                                    <el-button v-if="isMaintenanceWorker" type="success" @click="openCreateExecutionDialog">从任务开始维修</el-button>
                                </el-form-item>
                            </el-form>
                            
                            <!-- 维修执行列表 -->
                            <el-table :data="executions" style="width: 100%" border>
                                <el-table-column prop="id" label="执行ID" width="80"></el-table-column>
                                <el-table-column prop="taskName" label="关联任务" min-width="180"></el-table-column>
                                <el-table-column prop="deviceCode" label="设备编码"></el-table-column>
                                <el-table-column prop="deviceName" label="设备名称"></el-table-column>
                                <el-table-column prop="faultDescription" label="故障描述" :show-overflow-tooltip="true"></el-table-column>
                                <el-table-column prop="status" label="执行状态" width="100">
                                    <template slot-scope="scope">
                                        <el-tag :type="getStatusTag(scope.row.status)">{{ getStatusText(scope.row.status) }}</el-tag>
                                    </template>
                                </el-table-column>
                                <el-table-column prop="executor" label="执行人"></el-table-column>
                                <el-table-column prop="startTime" label="开始时间" width="180"></el-table-column>
                                <el-table-column prop="endTime" label="结束时间" width="180"></el-table-column>
                                <el-table-column label="操作" width="300">
                                    <template slot-scope="scope">
                                        <el-button type="primary" size="small" @click="viewExecution(scope.row)">查看</el-button>
                                        <el-button type="success" size="small" @click="editExecution(scope.row)" v-if="canEditExecution(scope.row)">编辑</el-button>
                                        <el-button type="warning" size="small" @click="startExecution(scope.row)" v-if="canStartExecution(scope.row)">开始</el-button>
                                        <el-button type="danger" size="small" @click="completeExecution(scope.row)" v-if="canCompleteExecution(scope.row)">提交复核</el-button>
                                        <el-button type="success" size="small" @click="reviewExecution(scope.row, true)" v-if="canReviewExecution(scope.row)">通过</el-button>
                                        <el-button type="warning" size="small" @click="reviewExecution(scope.row, false)" v-if="canReviewExecution(scope.row)">退回</el-button>
                                    </template>
                                </el-table-column>
                            </el-table>
                            
                            <!-- 分页 -->
                            <div class="pagination">
                                <el-pagination
                                    @size-change="handleSizeChange"
                                    @current-change="handleCurrentChange"
                                    :current-page="pageNum"
                                    :page-sizes="[10, 20, 50, 100]"
                                    :page-size="pageSize"
                                    layout="total, sizes, prev, pager, next, jumper"
                                    :total="total"
                                ></el-pagination>
                            </div>
                            
                            <!-- 维修执行详情对话框 -->
                            <el-dialog title="维修执行详情" :visible.sync="executionDialogVisible" width="800px"
                                top="24px" custom-class="maintenance-execution-dialog" append-to-body>
                                <el-form :model="currentExecution" label-width="100px">
                                    <el-form-item label="关联任务">
                                        <el-select
                                            v-if="isMaintenanceWorker"
                                            v-model="currentExecution.taskId"
                                            :disabled="!isEditMode || !!currentExecution.id"
                                            @change="onExecutionTaskChange"
                                            placeholder="选择分配给我的维修任务"
                                            style="width: 100%;"
                                        >
                                            <el-option
                                                v-for="task in tasks"
                                                :key="task.id"
                                                :label="(task.taskName || ('任务 ' + task.id)) + ' · #' + task.id"
                                                :value="task.id"
                                            ></el-option>
                                        </el-select>
                                        <el-input v-else :value="currentExecution.taskName" disabled></el-input>
                                    </el-form-item>
                                    <el-form-item label="设备编码">
                                        <el-select v-model="currentExecution.deviceId" :disabled="!isEditMode || !!currentExecution.id" placeholder="选择设备">
                                            <el-option 
                                                v-for="device in devices" 
                                                :key="device.id" 
                                                :label="(device.deviceCode || device.code || device.id) + ' - ' + (device.deviceName || device.name || '')" 
                                                :value="device.id"
                                            ></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="故障描述">
                                        <el-input type="textarea" v-model="currentExecution.faultDescription" :disabled="!isEditMode" rows="3"></el-input>
                                    </el-form-item>
                                    <el-form-item label="维修方案">
                                        <el-input type="textarea" v-model="currentExecution.maintenancePlan" :disabled="!isEditMode" rows="4"></el-input>
                                    </el-form-item>
                                    <el-form-item label="执行人">
                                        <el-input v-model="currentExecution.executor" disabled></el-input>
                                    </el-form-item>
                                    <el-form-item label="执行状态">
                                        <el-select v-model="currentExecution.status" disabled placeholder="由操作流程自动更新">
                                            <el-option label="待执行" :value="0"></el-option>
                                            <el-option label="执行中" :value="1"></el-option>
                                            <el-option label="待复核" :value="2"></el-option>
                                            <el-option label="执行失败" :value="3"></el-option>
                                            <el-option label="已关闭" :value="4"></el-option>
                                            <el-option label="退回整改" :value="5"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="开始时间">
                                        <el-date-picker v-model="currentExecution.startTime" type="datetime" :disabled="!isEditMode"></el-date-picker>
                                    </el-form-item>
                                    <el-form-item label="结束时间">
                                        <el-date-picker v-model="currentExecution.endTime" type="datetime" :disabled="!isEditMode"></el-date-picker>
                                    </el-form-item>
                                    <el-form-item label="维修结果" v-if="isEditMode">
                                        <el-input type="textarea" v-model="currentExecution.result" rows="3"></el-input>
                                    </el-form-item>
                                    <el-form-item label="备注" v-if="isEditMode">
                                        <el-input type="textarea" v-model="currentExecution.remark" rows="2"></el-input>
                                    </el-form-item>
                                    <el-form-item label="复核意见" v-if="!isEditMode && currentExecution.reviewRemark">
                                        <el-input type="textarea" :value="currentExecution.reviewRemark" disabled rows="2"></el-input>
                                    </el-form-item>
                                    <el-form-item label="复核人" v-if="!isEditMode && currentExecution.reviewer">
                                        <el-input :value="currentExecution.reviewer" disabled></el-input>
                                    </el-form-item>
                                    <el-form-item label="复核时间" v-if="!isEditMode && currentExecution.reviewTime">
                                        <el-input :value="currentExecution.reviewTime" disabled></el-input>
                                    </el-form-item>
                                </el-form>
                                <div v-if="currentExecution.id && !isEditMode" class="workflow-history">
                                    <strong>全部复核记录</strong>
                                    <div v-if="reviewHistoryLoading" class="workbench-empty">正在读取复核历史…</div>
                                    <div v-else-if="!reviewHistory.length" class="workbench-empty">暂无复核记录</div>
                                    <div class="workflow-history-row" v-for="review in reviewHistory" :key="review.id">
                                        <span>{{ review.approved ? '复核通过' : '退回整改' }}</span>
                                        <span>{{ $utils.formatDate(review.reviewedAt) }}</span>
                                        <small>复核人 #{{ review.reviewerId }}</small>
                                        <small>{{ review.oldStatus }} → {{ review.newStatus }}</small>
                                        <p v-if="review.remark">{{ review.remark }}</p>
                                    </div>
                                </div>
                                <div slot="footer" class="dialog-footer">
                                    <el-button @click="executionDialogVisible = false">取消</el-button>
                                    <el-button type="primary" @click="saveExecution" v-if="isEditMode">保存</el-button>
                                </div>
                            </el-dialog>
                        </el-main>
                    </el-container>
                </el-container>
            `,
            components: {
                Sidebar
            },
            data() {
                return {
                    filterForm: {
                        status: '',
                        deviceCode: '',
                        executionTime: ''
                    },
                    executions: [],
                    currentExecution: {},
                    reviewHistory: [],
                    reviewHistoryLoading: false,
                    executionDialogVisible: false,
                    isEditMode: false,
                    devices: [],
                    tasks: [],
                    pageNum: 1,
                    pageSize: 10,
                    total: 0
                };
            },
            computed: {
                isMaintenanceWorker() {
                    return RoleAccess.current() === RoleAccess.MAINTENANCE;
                },
                canReviewMaintenance() {
                    return RoleAccess.hasAny([RoleAccess.ADMIN, RoleAccess.LEADER]);
                },
                currentUserId() {
                    return Number(sessionStorage.getItem('userId') || 0);
                }
            },
            methods: {
                loadDevices() {
                    this.$http.get('/api/device/list')
                        .then(response => {
                            this.devices = response.data;
                        })
                        .catch(error => {
                            console.error('加载设备列表失败:', error);
                            this.$message.error('加载设备列表失败');
                        });
                },
                loadExecutions() {
                    this.$http.get('/api/maintenance-execution/list', {
                        params: {
                            status: this.filterForm.status,
                            deviceCode: this.filterForm.deviceCode,
                            pageNum: this.pageNum,
                            pageSize: this.pageSize
                        }
                    })
                    .then(response => {
                        this.executions = response.data.list;
                        this.total = response.data.total;
                    })
                    .catch(error => {
                        console.error('加载维修执行列表失败:', error);
                        this.$message.error('加载维修执行列表失败');
                    });
                },
                resetFilter() {
                    this.filterForm = {
                        status: '',
                        deviceCode: '',
                        executionTime: ''
                    };
                    this.loadExecutions();
                },
                openCreateExecutionDialog() {
                    this.currentExecution = {
                        taskId: '',
                        deviceId: '',
                        faultDescription: '',
                        maintenancePlan: '',
                        executor: sessionStorage.getItem('username') || '',
                        status: 1,
                        startTime: '',
                        endTime: '',
                        result: '',
                        remark: ''
                    };
                    this.isEditMode = true;
                    this.executionDialogVisible = true;
                },
                viewExecution(execution) {
                    this.currentExecution = { ...execution };
                    this.isEditMode = false;
                    this.executionDialogVisible = true;
                    this.loadReviewHistory(execution.id);
                },
                loadReviewHistory(id) {
                    this.reviewHistory = [];
                    this.reviewHistoryLoading = true;
                    this.$http.get('/api/maintenance-execution/' + id + '/reviews').then(response => {
                        this.reviewHistory = CodexApi.body(response) || [];
                    }).catch(error => this.$message.error(error.message || '加载复核历史失败'))
                        .finally(() => { this.reviewHistoryLoading = false; });
                },
                openExecutionFromRoute() {
                    const id = Number(this.$route.query.executionId);
                    if (!id) return;
                    this.$http.get('/api/maintenance-execution/get/' + id).then(response => {
                        const execution = CodexApi.body(response);
                        if (execution) this.viewExecution(execution);
                    }).catch(error => this.$message.error(error.message || '无法打开维修记录'));
                },
                editExecution(execution) {
                    this.currentExecution = { ...execution };
                    this.isEditMode = true;
                    this.executionDialogVisible = true;
                },
                getStatusText(status) {
                    const statusMap = {
                        '0': '待执行',
                        '1': '执行中',
                        '2': '待复核',
                        '3': '执行失败',
                        '4': '已关闭',
                        '5': '退回整改'
                    };
                    return statusMap[status] || '未知';
                },
                getStatusTag(status) {
                    const tagMap = {
                        '0': 'info',
                        '1': 'warning',
                        '2': 'primary',
                        '3': 'danger',
                        '4': 'success',
                        '5': 'warning'
                    };
                    return tagMap[status] || 'info';
                },
                handleSizeChange(size) {
                    this.pageSize = size;
                    this.loadExecutions();
                },
                handleCurrentChange(current) {
                    this.pageNum = current;
                    this.loadExecutions();
                }
            },
            mounted() {
                this.loadDevices();
                this.loadTasks().then(() => this.openTaskFromRoute());
                this.loadExecutions();
                this.openExecutionFromRoute();
            }
        };

        // 维修记录组件
        const MaintenanceRecords = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main>
                            <div class="page-title">
                                <i class="el-icon-document"></i>
                                <span>维修记录</span>
                            </div>
                            
                            <!-- 维修记录筛选 -->
                            <el-form :inline="true" :model="filterForm" class="filter-form">
                                <el-form-item label="设备编码">
                                    <el-input v-model="filterForm.deviceCode" placeholder="设备编码"></el-input>
                                </el-form-item>
                                <el-form-item label="故障类型">
                                    <el-input v-model="filterForm.faultType" placeholder="故障类型"></el-input>
                                </el-form-item>
                                <el-form-item label="维修时间">
                                    <el-date-picker
                                        v-model="filterForm.maintenanceTime"
                                        type="daterange"
                                        range-separator="至"
                                        start-placeholder="开始日期"
                                        end-placeholder="结束日期"
                                    ></el-date-picker>
                                </el-form-item>
                                <el-form-item label="维修人员">
                                    <el-input v-model="filterForm.maintenancePerson" placeholder="维修人员"></el-input>
                                </el-form-item>
                                <el-form-item>
                                    <el-button type="primary" @click="loadRecords">查询</el-button>
                                    <el-button @click="resetFilter">重置</el-button>
                                    <el-button type="success" @click="openCreateRecordDialog">新增记录</el-button>
                                </el-form-item>
                            </el-form>
                            
                            <!-- 维修记录列表 -->
                            <el-table :data="records" style="width: 100%" border>
                                <el-table-column prop="id" label="记录ID" width="80"></el-table-column>
                                <el-table-column prop="deviceCode" label="设备编码"></el-table-column>
                                <el-table-column prop="deviceName" label="设备名称"></el-table-column>
                                <el-table-column prop="faultType" label="故障类型"></el-table-column>
                                <el-table-column prop="faultDescription" label="故障描述" :show-overflow-tooltip="true"></el-table-column>
                                <el-table-column prop="maintenanceMethod" label="维修方法" :show-overflow-tooltip="true"></el-table-column>
                                <el-table-column prop="maintenancePerson" label="维修人员"></el-table-column>
                                <el-table-column prop="maintenanceTime" label="维修时间" width="180"></el-table-column>
                                <el-table-column prop="status" label="状态" width="100">
                                    <template slot-scope="scope">
                                        <el-tag :type="getStatusTag(scope.row.status)">{{ getStatusText(scope.row.status) }}</el-tag>
                                    </template>
                                </el-table-column>
                                <el-table-column label="操作" width="120">
                                    <template slot-scope="scope">
                                        <el-button type="primary" size="small" @click="viewRecord(scope.row)">查看</el-button>
                                        <el-button type="success" size="small" @click="editRecord(scope.row)">编辑</el-button>
                                        <el-button type="danger" size="small" @click="deleteRecord(scope.row.id)">删除</el-button>
                                    </template>
                                </el-table-column>
                            </el-table>
                            
                            <!-- 分页 -->
                            <div class="pagination">
                                <el-pagination
                                    @size-change="handleSizeChange"
                                    @current-change="handleCurrentChange"
                                    :current-page="pageNum"
                                    :page-sizes="[10, 20, 50, 100]"
                                    :page-size="pageSize"
                                    layout="total, sizes, prev, pager, next, jumper"
                                    :total="total"
                                ></el-pagination>
                            </div>
                            
                            <!-- 维修记录详情对话框 -->
                            <el-dialog title="维修记录详情" :visible.sync="recordDialogVisible" width="800px">
                                <el-form :model="currentRecord" label-width="100px">
                                    <el-form-item label="设备编码">
                                        <el-select v-model="currentRecord.deviceId" :disabled="!isEditMode" placeholder="选择设备">
                                            <el-option 
                                                v-for="device in devices" 
                                                :key="device.id" 
                                                :label="device.code + ' - ' + device.name" 
                                                :value="device.id"
                                            ></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="故障类型">
                                        <el-input v-model="currentRecord.faultType" :disabled="!isEditMode"></el-input>
                                    </el-form-item>
                                    <el-form-item label="故障描述">
                                        <el-input type="textarea" v-model="currentRecord.faultDescription" :disabled="!isEditMode" rows="3"></el-input>
                                    </el-form-item>
                                    <el-form-item label="维修方法">
                                        <el-input type="textarea" v-model="currentRecord.maintenanceMethod" :disabled="!isEditMode" rows="4"></el-input>
                                    </el-form-item>
                                    <el-form-item label="维修人员">
                                        <el-input v-model="currentRecord.maintenancePerson" :disabled="!isEditMode"></el-input>
                                    </el-form-item>
                                    <el-form-item label="维修时间">
                                        <el-date-picker v-model="currentRecord.maintenanceTime" type="datetime" :disabled="!isEditMode"></el-date-picker>
                                    </el-form-item>
                                    <el-form-item label="维修结果">
                                        <el-select v-model="currentRecord.status" :disabled="!isEditMode" placeholder="选择维修结果">
                                            <el-option label="成功" value="1"></el-option>
                                            <el-option label="失败" value="2"></el-option>
                                            <el-option label="部分成功" value="3"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="维修时长(小时)">
                                        <el-input type="number" v-model="currentRecord.maintenanceDuration" :disabled="!isEditMode" placeholder="请输入维修时长"></el-input>
                                    </el-form-item>
                                    <el-form-item label="备件消耗">
                                        <el-input type="textarea" v-model="currentRecord.spareParts" :disabled="!isEditMode" rows="2"></el-input>
                                    </el-form-item>
                                    <el-form-item label="备注">
                                        <el-input type="textarea" v-model="currentRecord.remark" :disabled="!isEditMode" rows="2"></el-input>
                                    </el-form-item>
                                </el-form>
                                <div slot="footer" class="dialog-footer">
                                    <el-button @click="recordDialogVisible = false">取消</el-button>
                                    <el-button type="primary" @click="saveRecord" v-if="isEditMode">保存</el-button>
                                </div>
                            </el-dialog>
                        </el-main>
                    </el-container>
                </el-container>
            `,
            components: {
                Sidebar
            },
            data() {
                return {
                    filterForm: {
                        deviceCode: '',
                        faultType: '',
                        maintenanceTime: '',
                        maintenancePerson: ''
                    },
                    records: [],
                    currentRecord: {},
                    recordDialogVisible: false,
                    isEditMode: false,
                    devices: [],
                    pageNum: 1,
                    pageSize: 10,
                    total: 0
                };
            },
            methods: {
                loadDevices() {
                    this.$http.get('/api/device/list')
                        .then(response => {
                            this.devices = response.data;
                        })
                        .catch(error => {
                            console.error('加载设备列表失败:', error);
                            this.$message.error('加载设备列表失败');
                        });
                },
                loadRecords() {
                    this.$http.get('/api/maintenance-record/list', {
                        params: {
                            deviceCode: this.filterForm.deviceCode,
                            faultType: this.filterForm.faultType,
                            maintenancePerson: this.filterForm.maintenancePerson,
                            pageNum: this.pageNum,
                            pageSize: this.pageSize
                        }
                    })
                    .then(response => {
                        this.records = response.data.list;
                        this.total = response.data.total;
                    })
                    .catch(error => {
                        console.error('加载维修记录列表失败:', error);
                        this.$message.error('加载维修记录列表失败');
                    });
                },
                resetFilter() {
                    this.filterForm = {
                        deviceCode: '',
                        faultType: '',
                        maintenanceTime: '',
                        maintenancePerson: ''
                    };
                    this.loadRecords();
                },
                openCreateRecordDialog() {
                    this.currentRecord = {
                        deviceId: '',
                        faultType: '',
                        faultDescription: '',
                        maintenanceMethod: '',
                        maintenancePerson: '',
                        maintenanceTime: new Date().toISOString(),
                        status: '1',
                        maintenanceDuration: 0,
                        spareParts: '',
                        remark: ''
                    };
                    this.isEditMode = true;
                    this.recordDialogVisible = true;
                },
                viewRecord(record) {
                    this.currentRecord = { ...record };
                    this.isEditMode = false;
                    this.recordDialogVisible = true;
                },
                editRecord(record) {
                    this.currentRecord = { ...record };
                    this.isEditMode = true;
                    this.recordDialogVisible = true;
                },
                saveRecord() {
                    if (!this.currentRecord.deviceId) {
                        this.$message.error('请选择设备');
                        return;
                    }
                    if (!this.currentRecord.faultType) {
                        this.$message.error('请填写故障类型');
                        return;
                    }
                    if (!this.currentRecord.faultDescription) {
                        this.$message.error('请描述故障');
                        return;
                    }
                    if (!this.currentRecord.maintenanceMethod) {
                        this.$message.error('请填写维修方法');
                        return;
                    }
                    if (!this.currentRecord.maintenancePerson) {
                        this.$message.error('请填写维修人员');
                        return;
                    }
                    
                    const url = this.currentRecord.id ? '/api/maintenance-record/update' : '/api/maintenance-record/create';
                    this.$http.post(url, this.currentRecord)
                        .then(response => {
                            this.$message.success('保存成功');
                            this.recordDialogVisible = false;
                            this.loadRecords();
                        })
                        .catch(error => {
                            console.error('保存维修记录失败:', error);
                            this.$message.error('保存维修记录失败');
                        });
                },
                deleteRecord(id) {
                    this.$confirm('确定要删除这个维修记录吗？', '提示', {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    })
                    .then(() => {
                        this.$http.delete(`/api/maintenance-record/delete/${id}`)
                            .then(response => {
                                this.$message.success('删除成功');
                                this.loadRecords();
                            })
                            .catch(error => {
                                console.error('删除维修记录失败:', error);
                                this.$message.error('删除维修记录失败');
                            });
                    })
                    .catch(() => {});
                },
                getStatusText(status) {
                    const statusMap = {
                        '1': '成功',
                        '2': '失败',
                        '3': '部分成功'
                    };
                    return statusMap[status] || '未知';
                },
                getStatusTag(status) {
                    const tagMap = {
                        '1': 'success',
                        '2': 'danger',
                        '3': 'warning'
                    };
                    return tagMap[status] || 'info';
                },
                handleSizeChange(size) {
                    this.pageSize = size;
                    this.loadRecords();
                },
                handleCurrentChange(current) {
                    this.pageNum = current;
                    this.loadRecords();
                }
            },
            mounted() {
                this.loadDevices();
                this.loadRecords();
            }
        };

        // 预警阈值组件
