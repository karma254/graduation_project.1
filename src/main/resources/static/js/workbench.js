(function () {
    const roleDetails = {
        1: { title: '系统管理工作台', subtitle: '关注系统运行、账号与数据源。', icon: 'el-icon-setting' },
        2: { title: '班组调度工作台', subtitle: '集中处理告警、维修复核与逾期任务。', icon: 'el-icon-s-operation' },
        3: { title: '我的维修工作台', subtitle: '查看待执行任务、在修记录与退回整改。', icon: 'el-icon-s-tools' },
        4: { title: '设备运行工作台', subtitle: '查看设备异常和分配给我的一般任务。', icon: 'el-icon-monitor' }
    };
    const metricDetails = {
        ownOpenTasks: '我的待办', abnormalDevices: '异常设备', unhandledAlerts: '待处理告警',
        pending: '待执行任务', inProgress: '执行中维修', returned: '退回整改', dueSoon: '三天内到期',
        pendingReviews: '待复核维修', overdueTasks: '逾期任务', activeAssignees: '在岗负责人',
        totalUsers: '系统账号', disabledUsers: '停用账号', totalDevices: '设备总数', totalTasks: '任务总数'
    };
    const taskStates = { 0: '待处理', 1: '处理中', 2: '已完成', 3: '已取消' };
    const executionStates = { 0: '待执行', 1: '执行中', 2: '待复核', 3: '执行失败', 4: '已关闭', 5: '退回整改' };

    window.createRoleWorkbench = function (Sidebar) {
        return {
            components: { Sidebar },
            template: `
                <el-container class="workbench-shell">
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main class="workbench-main">
                            <div class="workbench-hero">
                                <div class="workbench-hero-icon"><i :class="details.icon"></i></div>
                                <div><div class="workbench-eyebrow">PERSONAL WORKSPACE</div>
                                    <h1>{{ details.title }}</h1><p>{{ details.subtitle }}</p></div>
                                <el-button size="small" icon="el-icon-refresh" :loading="loading" @click="reload">刷新</el-button>
                            </div>
                            <div v-if="error" class="workbench-error" role="alert">
                                <span>{{ error }}</span><el-button type="text" @click="reload">重试</el-button>
                            </div>
                            <div v-if="loading && !snapshot" class="workbench-loading" v-loading="loading">正在读取工作台数据…</div>
                            <template v-if="snapshot">
                                <div class="workbench-metrics">
                                    <div class="workbench-metric" v-for="card in metricCards" :key="card.key">
                                        <span>{{ card.label }}</span><strong>{{ card.value }}</strong>
                                    </div>
                                </div>
                                <div class="workbench-grid">
                                    <el-card v-if="role === 1" class="workbench-panel" shadow="never">
                                        <div slot="header" class="workbench-panel-head"><strong>系统与数据源</strong><router-link to="/admin/system-maintenance">系统维护 ›</router-link></div>
                                        <div class="workbench-system">
                                            <div><span>运行时长</span><strong>{{ uptime }}</strong></div>
                                            <div><span>内存使用</span><strong>{{ snapshot.system.memoryUsedMb || 0 }} / {{ snapshot.system.memoryMaxMb || 0 }} MB</strong></div>
                                            <div><span>启用传感器</span><strong>{{ snapshot.system.enabledSensors || 0 }} / {{ snapshot.system.totalSensors || 0 }}</strong></div>
                                            <div><span>最近采集</span><strong>{{ formatTime(snapshot.system.latestCollectTime) }}</strong></div>
                                        </div>
                                        <div class="workbench-shortcuts">
                                            <router-link to="/admin/users">管理账号</router-link><router-link to="/admin/sensors">查看数据源</router-link>
                                            <router-link to="/admin/system-config">权限与配置</router-link><router-link to="/dashboard">全局统计</router-link>
                                        </div>
                                    </el-card>
                                    <el-card v-if="showTasks" class="workbench-panel" shadow="never">
                                        <div slot="header" class="workbench-panel-head"><strong>{{ role === 2 ? '逾期任务' : '我的任务' }}</strong><router-link to="/tasks">查看全部 ›</router-link></div>
                                        <div class="workbench-empty" v-if="!snapshot.tasks.length">当前没有待处理任务</div>
                                        <button class="workbench-row" v-for="item in snapshot.tasks" :key="item.id" @click="openTask(item)">
                                            <span class="workbench-row-main"><strong>{{ item.taskName || '任务 #' + item.id }}</strong><small>任务 #{{ item.id }} · {{ taskStates[item.status] || '未知状态' }}</small></span>
                                            <span class="workbench-row-side">{{ formatTime(item.endTime) }} <i class="el-icon-arrow-right"></i></span>
                                        </button>
                                    </el-card>
                                    <el-card v-if="showExecutions" class="workbench-panel" shadow="never">
                                        <div slot="header" class="workbench-panel-head"><strong>{{ role === 2 ? '待复核维修' : '我的维修进度' }}</strong><router-link to="/maintenance-execution">查看全部 ›</router-link></div>
                                        <div class="workbench-empty" v-if="!snapshot.executions.length">当前没有相关维修记录</div>
                                        <button class="workbench-row" v-for="item in snapshot.executions" :key="item.id" @click="openExecution(item)">
                                            <span class="workbench-row-main"><strong>维修 #{{ item.id }}</strong><small>任务 #{{ item.taskId || '历史记录' }} · {{ executionStates[item.status] || '未知状态' }}</small></span>
                                            <span class="workbench-row-side">{{ formatTime(item.startTime) }} <i class="el-icon-arrow-right"></i></span>
                                        </button>
                                    </el-card>
                                    <el-card v-if="showAlerts" class="workbench-panel" shadow="never">
                                        <div slot="header" class="workbench-panel-head"><strong>待处理告警</strong><router-link to="/alert">告警中心 ›</router-link></div>
                                        <div class="workbench-empty" v-if="!snapshot.alerts.length">当前没有待处理告警</div>
                                        <button class="workbench-row" v-for="item in snapshot.alerts" :key="item.id" @click="openAlert(item)">
                                            <span class="workbench-row-main"><strong>告警 #{{ item.id }}</strong><small>设备 #{{ item.deviceId || '未知' }} · {{ item.alarmLevel || '待分级' }}</small></span>
                                            <span class="workbench-row-side">{{ formatTime(item.alarmTime) }} <i class="el-icon-arrow-right"></i></span>
                                        </button>
                                    </el-card>
                                    <el-card v-if="showDevices" class="workbench-panel" shadow="never">
                                        <div slot="header" class="workbench-panel-head"><strong>异常设备</strong><router-link to="/device-status">设备状态 ›</router-link></div>
                                        <div class="workbench-empty" v-if="!snapshot.devices.length">当前没有异常设备</div>
                                        <button class="workbench-row" v-for="item in snapshot.devices" :key="item.id" @click="openDevice(item)">
                                            <span class="workbench-row-main"><strong>{{ item.deviceName || item.deviceCode || '设备 #' + item.id }}</strong><small>{{ item.deviceCode || '设备 #' + item.id }}</small></span>
                                            <span class="workbench-row-side">{{ item.status === 2 ? '故障' : '离线' }} <i class="el-icon-arrow-right"></i></span>
                                        </button>
                                    </el-card>
                                    <el-card v-if="role === 2" class="workbench-panel" shadow="never">
                                        <div slot="header" class="workbench-panel-head"><strong>班组任务负载</strong><router-link to="/tasks">调度任务 ›</router-link></div>
                                        <div class="workbench-empty" v-if="!snapshot.workloads.length">当前没有在办任务</div>
                                        <div class="workbench-row" v-for="item in snapshot.workloads" :key="item.userId">
                                            <span class="workbench-row-main"><strong>{{ item.name }}</strong><small>负责人 #{{ item.userId }}</small></span>
                                            <span class="workbench-row-side">{{ item.openTasks }} 项在办</span>
                                        </div>
                                    </el-card>
                                </div>
                            </template>
                        </el-main>
                    </el-container>
                </el-container>`,
            data() { return { snapshot: null, loading: false, error: '', taskStates, executionStates }; },
            computed: {
                role() { return this.snapshot ? Number(this.snapshot.role) : Number(sessionStorage.getItem('role') || 4); },
                details() { return roleDetails[this.role] || roleDetails[4]; },
                metricCards() { return Object.keys(this.snapshot.metrics || {}).map(key => ({ key, label: metricDetails[key] || key, value: this.snapshot.metrics[key] })); },
                showTasks() { return this.role === 2 || this.role === 3 || this.role === 4; },
                showExecutions() { return this.role === 2 || this.role === 3; },
                showAlerts() { return this.role === 1 || this.role === 2 || this.role === 4; },
                showDevices() { return this.role === 1 || this.role === 4; },
                uptime() { const s = Number((this.snapshot.system || {}).uptimeSeconds || 0); return Math.floor(s / 3600) + ' 小时 ' + Math.floor(s % 3600 / 60) + ' 分钟'; }
            },
            methods: {
                reload() {
                    this.loading = true;
                    this.error = '';
                    return this.$http.get('/api/workbench').then(response => {
                        this.snapshot = response.data;
                        if (!this.snapshot || !this.snapshot.metrics) throw new Error('工作台数据格式异常');
                    }).catch(error => { this.error = error.message || '工作台加载失败'; }).finally(() => { this.loading = false; });
                },
                formatTime(value) { return value ? this.$utils.formatDate(value) : '未设置'; },
                openTask(item) { this.$router.push({ path: '/tasks', query: { taskId: String(item.id) } }); },
                openExecution(item) { this.$router.push({ path: '/maintenance-execution', query: { executionId: String(item.id) } }); },
                openAlert(item) { this.$router.push({ path: '/alert', query: { alertId: String(item.id) } }); },
                openDevice(item) { this.$router.push({ path: '/device-status', query: { deviceId: String(item.id) } }); }
            },
            created() { this.reload(); }
        };
    };
})();
