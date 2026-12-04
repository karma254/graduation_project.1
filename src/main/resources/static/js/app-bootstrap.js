        const CodexApi = {
            body(response) {
                return response && (response.body || response.data) || response;
            },
            toQuery(params) {
                const search = new URLSearchParams();
                Object.keys(params || {}).forEach(key => {
                    const value = params[key];
                    if (value !== undefined && value !== null && value !== '') {
                        search.append(key, value);
                    }
                });
                return search.toString();
            }
        };

        const RoleAccess = {
            ADMIN: '1',
            LEADER: '2',
            MAINTENANCE: '3',
            OPERATOR: '4',
            normalize(role) {
                const normalized = role === undefined || role === null || role === '' ? this.OPERATOR : String(role);
                return ['1', '2', '3', '4'].indexOf(normalized) === -1 ? this.OPERATOR : normalized;
            },
            current() {
                return this.normalize(sessionStorage.getItem('role'));
            },
            hasAny(allowedRoles) {
                return !allowedRoles || allowedRoles.indexOf(this.current()) !== -1;
            },
            resolveUserRole(user, username) {
                if (user && user.role !== undefined && user.role !== null && user.role !== '') {
                    return this.normalize(user.role);
                }
                const name = String((user && user.username) || username || '').trim().toLowerCase();
                if (name === 'admin' || name === 'administrator') return this.ADMIN;
                if (name === 'leader') return this.LEADER;
                if (name === 'maintenance' || name === 'maintainer') return this.MAINTENANCE;
                return this.OPERATOR;
            },
            homeFor(role) {
                return '/workbench';
            }
        };

        Login.template = `
            <div class="login-container">
                <div class="login-form industrial-login-form">
                    <h2>工业数据异常检测系统</h2>
                    <el-tabs v-model="mode" stretch>
                        <el-tab-pane label="登录" name="login">
                            <el-form :model="loginForm" :rules="loginRules" ref="loginForm" label-width="80px">
                                <el-form-item label="用户名" prop="username">
                                    <el-input v-model="loginForm.username" placeholder="请输入用户名" prefix-icon="el-icon-service"></el-input>
                                </el-form-item>
                                <el-form-item label="密码" prop="password">
                                    <el-input type="password" v-model="loginForm.password" placeholder="请输入密码" prefix-icon="el-icon-view" @keyup.enter.native="login"></el-input>
                                </el-form-item>
                                <el-button type="primary" @click="login" style="width:100%;" :loading="loading">登录</el-button>
                            </el-form>
                        </el-tab-pane>
                        <el-tab-pane label="注册" name="register">
                            <el-form :model="registerForm" :rules="registerRules" ref="registerForm" label-width="80px">
                                <el-form-item label="用户名" prop="username">
                                    <el-input v-model="registerForm.username" placeholder="请输入用户名"></el-input>
                                </el-form-item>
                                <el-form-item label="密码" prop="password">
                                    <el-input type="password" v-model="registerForm.password" placeholder="至少 6 位"></el-input>
                                </el-form-item>
                                <el-form-item label="真实姓名">
                                    <el-input v-model="registerForm.realName" placeholder="便于管理员核实身份"></el-input>
                                </el-form-item>
                                <el-form-item label="部门">
                                    <el-input v-model="registerForm.department" placeholder="选填"></el-input>
                                </el-form-item>
                                <el-form-item label="联系电话">
                                    <el-input v-model="registerForm.phone" placeholder="选填"></el-input>
                                </el-form-item>
                                <el-form-item label="申请身份" prop="role">
                                    <el-select v-model="registerForm.role" placeholder="请选择身份" style="width:100%">
                                        <el-option label="生产班组长（需审核）" :value="2"></el-option>
                                        <el-option label="运维人员（需审核）" :value="3"></el-option>
                                        <el-option label="一线操作员（需审核）" :value="4"></el-option>
                                        <el-option label="管理员（需邀请码）" :value="1"></el-option>
                                    </el-select>
                                </el-form-item>
                                <el-form-item v-if="registerForm.role === 1" label="邀请码" prop="invitationCode">
                                    <el-input v-model="registerForm.invitationCode" placeholder="现任管理员提供的一次性邀请码"></el-input>
                                </el-form-item>
                                <p class="login-tip">班组长、运维和操作员由管理员审核后开通；管理员须使用一次性邀请码。</p>
                                <el-button type="success" @click="register" style="width:100%;" :loading="loading">注册</el-button>
                            </el-form>
                        </el-tab-pane>
                        <el-tab-pane label="修改密码" name="reset">
                            <el-form :model="resetForm" :rules="resetRules" ref="resetForm" label-width="80px">
                                <el-form-item label="用户名" prop="username">
                                    <el-input v-model="resetForm.username" placeholder="请输入用户名"></el-input>
                                </el-form-item>
                                <el-form-item label="原密码" prop="oldPassword">
                                    <el-input type="password" v-model="resetForm.oldPassword" placeholder="请输入原密码"></el-input>
                                </el-form-item>
                                <el-form-item label="新密码" prop="password">
                                    <el-input type="password" v-model="resetForm.password" placeholder="请输入新密码"></el-input>
                                </el-form-item>
                                <el-button type="warning" @click="resetPassword" style="width:100%;" :loading="loading">重置密码</el-button>
                            </el-form>
                        </el-tab-pane>
                    </el-tabs>
                </div>
            </div>
        `;
        Login.data = function() {
            const required = message => [{ required: true, message, trigger: 'blur' }];
            const passwordRules = [
                { required: true, message: '请输入密码', trigger: 'blur' },
                { min: 6, message: '密码至少 6 位', trigger: 'blur' }
            ];
            return {
                mode: 'login',
                loading: false,
                loginForm: { username: '', password: '' },
                registerForm: { username: '', password: '', realName: '', department: '', phone: '', role: null, invitationCode: '' },
                resetForm: { username: '', oldPassword: '', password: '' },
                loginRules: { username: required('请输入用户名'), password: required('请输入密码') },
                registerRules: {
                    username: required('请输入用户名'), password: passwordRules, role: required('请选择申请身份'),
                    invitationCode: [{ validator: (rule, value, callback) => {
                        if (this.registerForm.role === 1 && !String(value || '').trim()) callback(new Error('请输入管理员邀请码'));
                        else callback();
                    }, trigger: 'blur' }]
                },
                resetRules: { username: required('请输入用户名'), oldPassword: required('请输入原密码'), password: passwordRules }
            };
        };
        Login.methods = {
            submitAuth(url, form, successMessage) {
                this.loading = true;
                const formData = new FormData();
                Object.keys(form).forEach(key => formData.append(key, form[key]));
                this.$http.post(url, formData, { isFormData: true })
                    .then(response => {
                        const data = CodexApi.body(response);
                        if (data && data.success) {
                            this.$message.success(data.message || successMessage);
                            if (url.indexOf('/login') > -1) {
                                const user = data.data || {};
                                const role = RoleAccess.resolveUserRole(user, form.username);
                                sessionStorage.setItem('isLoggedIn', 'true');
                                sessionStorage.setItem('username', user.username || form.username);
                                sessionStorage.setItem('role', role);
                                sessionStorage.setItem('userId', user.id || '');
                                this.$router.push(RoleAccess.homeFor(role));
                            } else {
                                this.mode = 'login';
                            }
                        } else {
                            this.$message.error((data && (data.message || data.msg)) || '操作失败');
                        }
                    })
                    .catch(error => {
                        console.error('认证请求失败:', error);
                        this.$message.error('服务暂不可用，请检查后端是否启动');
                    })
                    .finally(() => { this.loading = false; });
            },
            login() {
                this.$refs.loginForm.validate(valid => {
                    if (valid) this.submitAuth('/api/auth/login', this.loginForm, '登录成功');
                });
            },
            register() {
                this.$refs.registerForm.validate(valid => {
                    if (valid) this.submitAuth('/api/auth/register', this.registerForm, '注册申请已提交');
                });
            },
            resetPassword() {
                this.$refs.resetForm.validate(valid => {
                    if (valid) this.submitAuth('/api/auth/reset-password', this.resetForm, '密码已修改，请重新登录');
                });
            }
        };

        Dashboard.data = function() {
            return {
                deviceCount: 0,
                normalCount: 0,
                abnormalCount: 0,
                unhandledAlerts: 0,
                oee: 0,
                uptimeRate: 0,
                passRate: 0,
                avgFixTime: 0,
                systemInfo: {},
                dashboardOverview: {},
                dashboardTrend: { times: [], values: [] },
                dashboardMinuteTrend: { times: [], values: [] },
                dashboardTypes: [],
                dashboardWorkshops: [],
                trendChart: null,
                alertChart: null,
                workshopChart: null,
                workshopStatusSummary: {
                    normal: 0,
                    minor: 0,
                    major: 0,
                    stop: 0
                }
            };
        };
        Dashboard.methods = Object.assign({}, Dashboard.methods, {
            loadProductionMetrics() {
                this.$http.get('/api/dashboard/overview')
                    .then(response => {
                        const overview = CodexApi.body(response) || {};
                        const summary = overview.summary || {};
                        this.dashboardOverview = overview;
                        this.dashboardTrend = overview.alertTrend || { times: [], values: [] };
                        this.dashboardMinuteTrend = overview.minuteTrend || { times: [], values: [] };
                        this.dashboardTypes = overview.deviceTypeDistribution || [];
                        this.dashboardWorkshops = overview.workshops || [];
                        this.deviceCount = Number(summary.totalDevices || 0);
                        this.normalCount = Number(summary.onlineDevices || 0);
                        this.abnormalCount = Number(summary.faultDevices || 0);
                        this.unhandledAlerts = Number(summary.unhandledAlerts || 0);
                        this.oee = Number(summary.oee || 0);
                        this.uptimeRate = Number(summary.uptimeRate || 0);
                        this.passRate = Number(summary.passRate || 0);
                        this.avgFixTime = Number(summary.avgFaultHandlingTime || 0);
                        this.systemInfo = overview.system || {};
                        this.$nextTick(() => {
                            this.initCharts();
                            this.initWorkshopMap();
                        });
                    })
                    .catch(error => console.error('加载生产指标失败:', error));
            },
            loadDeviceStatus() {
                this.$http.get('/api/device/list')
                    .then(response => {
                        const data = CodexApi.body(response);
                        const devices = Array.isArray(data) ? data : (data.list || []);
                        this.deviceCount = devices.length || this.deviceCount;
                        this.abnormalCount = devices.filter(d => Number(d.status) === 2).length;
                        this.normalCount = Math.max(this.deviceCount - this.abnormalCount, 0);
                    })
                    .catch(error => console.error('加载设备状态失败:', error));
            },
            initCharts() {
                if (typeof echarts === 'undefined') {
                    return;
                }
                const trendChartEl = document.getElementById('trendChart');
                const alertChartEl = document.getElementById('alertChart');
                if (!trendChartEl || !alertChartEl) {
                    return;
                }
                this.trendChart = this.trendChart || echarts.init(trendChartEl);
                this.alertChart = this.alertChart || echarts.init(alertChartEl);
                const realtimeTrend = (this.dashboardMinuteTrend && this.dashboardMinuteTrend.times && this.dashboardMinuteTrend.times.length)
                    ? this.dashboardMinuteTrend
                    : this.dashboardTrend;

                this.trendChart.setOption({
                    tooltip: { trigger: 'axis' },
                    legend: {
                        data: ['近60分钟告警'],
                        right: '8%'
                    },
                    grid: {
                        left: '3%',
                        right: '4%',
                        bottom: '3%',
                        containLabel: true
                    },
                    xAxis: {
                        type: 'category',
                        boundaryGap: false,
                        data: realtimeTrend.times || []
                    },
                    yAxis: {
                        type: 'value',
                        name: '告警数量'
                    },
                    series: [{
                        name: '近60分钟告警',
                        data: realtimeTrend.values || [],
                        type: 'line',
                        smooth: true,
                        itemStyle: { color: '#5B7CFF' },
                        areaStyle: {
                            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                                { offset: 0, color: 'rgba(91, 124, 255, 0.34)' },
                                { offset: 1, color: 'rgba(91, 124, 255, 0.04)' }
                            ])
                        }
                    }]
                });

                this.alertChart.setOption({
                    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
                    grid: {
                        left: '3%',
                        right: '4%',
                        bottom: '3%',
                        containLabel: true
                    },
                    xAxis: {
                        type: 'category',
                        data: (this.dashboardTypes || []).map(item => item.name)
                    },
                    yAxis: {
                        type: 'value',
                        name: '设备数量'
                    },
                    series: [{
                        data: (this.dashboardTypes || []).map(item => item.value),
                        type: 'bar',
                        barWidth: 18,
                        itemStyle: {
                            color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
                                { offset: 0, color: '#34C759' },
                                { offset: 1, color: '#5B7CFF' }
                            ]),
                            borderRadius: [6, 6, 0, 0]
                        }
                    }]
                });
            },
            initWorkshopMap() {
                const workshopMapEl = document.getElementById('workshopMap');
                if (!workshopMapEl) {
                    return;
                }
                const workshops = this.dashboardWorkshops || [];
                if (!workshops.length) {
                    workshopMapEl.innerHTML = '<div style="padding: 40px; text-align: center; color: #909399;">暂无车间设备数据</div>';
                    return;
                }
                const html = workshops.map(workshop => {
                    const devices = (workshop.devices || []).slice(0, 8).map(device => {
                        const statusText = Number(device.status) === 1 ? '在线' : (Number(device.status) === 2 ? '故障' : '离线');
                        const statusColor = Number(device.status) === 1 ? '#34C759' : (Number(device.status) === 2 ? '#FF7A70' : '#909399');
                        const temperature = device.temperature === null || device.temperature === undefined ? '--' : Number(device.temperature).toFixed(1) + '°C';
                        return `
                            <div style="display:flex;justify-content:space-between;align-items:center;padding:10px 12px;border-radius:12px;background:#f7f9fc;margin-bottom:8px;">
                                <div>
                                    <div style="font-weight:600;color:#1f2d3d;">${device.deviceName || '未命名设备'}</div>
                                    <div style="font-size:12px;color:#909399;margin-top:4px;">${device.deviceCode || '--'} · ${temperature}</div>
                                </div>
                                <span style="font-size:12px;color:${statusColor};font-weight:600;">${statusText}</span>
                            </div>
                        `;
                    }).join('');
                    return `
                        <div style="background:linear-gradient(180deg,#ffffff,#f7faff);border:1px solid #edf1f7;border-radius:18px;padding:16px;min-width:280px;flex:1;">
                            <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px;">
                                <div>
                                    <div style="font-size:16px;font-weight:700;color:#1f2d3d;">${workshop.name || '未分配车间'}</div>
                                    <div style="font-size:12px;color:#909399;margin-top:4px;">设备 ${workshop.count || 0} 台 · 在线 ${workshop.online || 0} · 故障 ${workshop.fault || 0}</div>
                                </div>
                                <span style="font-size:12px;color:#5B7CFF;background:rgba(91,124,255,0.08);padding:6px 10px;border-radius:999px;">实时</span>
                            </div>
                            ${devices || '<div style="color:#909399;font-size:12px;">暂无设备</div>'}
                        </div>
                    `;
                }).join('');
                workshopMapEl.innerHTML = '<div style="display:flex;gap:16px;flex-wrap:wrap;">' + html + '</div>';
            }
        });

        Alert.data = function() {
            return {
                totalAlerts: 0,
                unhandledAlerts: 0,
                processingAlerts: 0,
                handledAlerts: 0,
                todayAlerts: 0,
                filterForm: { deviceKeyword: '', level: '', status: '', dateRange: [] },
                appliedFilters: {},
                alerts: [],
                filteredAlerts: [],
                originalAlerts: [],
                loading: false,
                listError: false,
                statsLoaded: false,
                statsError: false,
                closingAllAlerts: false,
                diagnosingAlertId: null,
                diagnosisDialogVisible: false,
                currentDiagnosis: null,
                tracedAlert: null,
                relatedTasks: [],
                savedDiagnosis: null,
                savedDiagnosisState: 'hidden',
                alertActionPanel: '',
                submittingAlertAction: '',
                alertActionError: '',
                alertActionNeedsCheck: false,
                alertActionChecking: false,
                alertRepairDraft: null,
                alertAssignees: [],
                alertAssigneesState: 'idle',
                alertCloseRemark: '',
                traceDialogVisible: false,
                traceLoading: false,
                traceError: '',
                traceRetry: false,
                detailLoading: false,
                detailError: '',
                detailRetry: false,
                detailRequestVersion: 0,
                pageNum: 1,
                pageSize: 10,
                refreshVersion: 0,
                refreshPending: false,
                refreshTimer: null
            };
        };
        Alert.methods = Object.assign({}, Alert.methods, {
            viewAlertChain(row, event) {
                this.alertReturnFocus = event && event.currentTarget;
                return this.$router.replace({ query: { ...this.$route.query, alertId: String(row.id) } });
            },
            openAlertFromRoute() {
                const routeId = this.$route.query.alertId;
                const version = ++this.detailRequestVersion;
                this.tracedAlert = null;
                this.relatedTasks = [];
                this.savedDiagnosis = null;
                this.savedDiagnosisState = 'hidden';
                this.alertActionPanel = '';
                this.alertActionError = '';
                this.alertActionNeedsCheck = false;
                this.alertActionChecking = false;
                this.alertRepairDraft = null;
                this.alertAssignees = [];
                this.alertAssigneesState = 'idle';
                this.alertCloseRemark = '';
                this.traceLoading = false;
                this.traceError = '';
                this.traceRetry = false;
                this.detailError = '';
                this.detailRetry = false;
                this.detailLoading = false;
                this.traceDialogVisible = routeId != null;
                if (routeId == null) return;
                const id = Number(routeId);
                if (!/^[1-9]\d*$/.test(String(routeId)) || !Number.isSafeInteger(id)) {
                    this.detailError = '告警编号无效。';
                    return;
                }
                this.detailLoading = true;
                return this.$http.get('/api/alert/get/' + id).then(({ data }) => {
                    if (version !== this.detailRequestVersion) return;
                    if (data == null || data === '') {
                        this.detailError = '告警不存在或已清理。';
                        return;
                    }
                    if (String(data.id) !== String(id)) throw new Error('Invalid alert detail response');
                    this.tracedAlert = this.normalizeAlert(data);
                    this.detailLoading = false;
                    return Promise.all([
                        this.loadRelatedAlertTasks(id, version),
                        this.loadSavedAlertDiagnosis(id, version)
                    ]);
                }).catch(error => {
                    if (version !== this.detailRequestVersion) return;
                    this.detailRetry = !this.isAlertForbidden(error);
                    this.detailError = this.detailRetry ? '告警详情加载失败。' : '当前账号无权查看此告警。';
                }).finally(() => {
                    if (version === this.detailRequestVersion) this.detailLoading = false;
                });
            },
            loadRelatedAlertTasks(id, version) {
                this.traceError = '';
                this.traceRetry = false;
                this.traceLoading = true;
                return this.$http.get('/api/task/alarm/' + id).then(({ data }) => {
                    if (version !== this.detailRequestVersion) return;
                    if (!Array.isArray(data)) throw new Error('Invalid related task response');
                    this.relatedTasks = data;
                    return true;
                }).catch(error => {
                    if (version !== this.detailRequestVersion) return;
                    this.traceRetry = !this.isAlertForbidden(error);
                    this.traceError = this.traceRetry ? '关联工单加载失败。' : '当前账号无权查看关联工单。';
                    return false;
                }).finally(() => {
                    if (version === this.detailRequestVersion) this.traceLoading = false;
                });
            },
            loadSavedAlertDiagnosis(id, version) {
                if (!RoleAccess.hasAny([RoleAccess.ADMIN, RoleAccess.LEADER, RoleAccess.MAINTENANCE])) return;
                this.savedDiagnosis = null;
                this.savedDiagnosisState = 'loading';
                return this.$http.get('/api/diagnosis/report/alarm/' + id).then(({ data }) => {
                    if (version !== this.detailRequestVersion) return;
                    if (data == null || data === '') {
                        this.savedDiagnosisState = 'empty';
                        return;
                    }
                    if (String(data.alarmId) !== String(id)) throw new Error('Invalid saved diagnosis response');
                    this.savedDiagnosis = this.parseSavedAlertDiagnosis(data);
                    this.savedDiagnosisState = 'ready';
                }).catch(error => {
                    if (version === this.detailRequestVersion) {
                        this.savedDiagnosisState = this.isAlertForbidden(error) ? 'denied' : 'error';
                    }
                });
            },
            parseSavedAlertDiagnosis(report) {
                const parse = value => {
                    if (typeof value !== 'string') return value;
                    try {
                        return JSON.parse(value);
                    } catch (error) {
                        return undefined;
                    }
                };
                const knowledge = parse(report.possibleFaults);
                const solutions = parse(report.recommendedSolutions);
                const asList = value => Array.isArray(value) ? value : [];
                const hasText = value => typeof value === 'string' && value.trim().length > 0;
                const faults = asList(knowledge && knowledge.faults);
                const validFaults = faults.filter(item => item && hasText(item.faultName));
                const validSolutions = asList(solutions).filter(item => item && hasText(item.solutionName));
                return {
                    time: report.diagnosisTime,
                    faults: validFaults.map(fault => ({
                        name: fault.faultName,
                        symptoms: asList(fault.matchedSymptoms).filter(hasText).join('、')
                    })),
                    solutions: validSolutions.map(solution => ({
                        name: solution.solutionName,
                        description: [solution.steps, solution.description].find(hasText) || ''
                    })),
                    faultsUnreadable: !knowledge || !Array.isArray(knowledge.faults) || validFaults.length !== faults.length,
                    solutionsUnreadable: !Array.isArray(solutions) || validSolutions.length !== solutions.length
                };
            },
            isAlertForbidden(error) {
                return !!error.response && (error.response.status === 403 ||
                    Number(error.response.data && error.response.data.code) === 403);
            },
            isCurrentAlert(id, version) {
                return version === this.detailRequestVersion && this.tracedAlert &&
                    String(this.tracedAlert.id) === String(id);
            },
            openAlertAction(action) {
                if (!this.canChangeTracedAlert || this.submittingAlertAction || this.alertActionChecking) return;
                if (this.alertActionNeedsCheck && action !== this.alertActionPanel) return;
                const alert = this.tracedAlert;
                if (action === 'assign' && !this.alertRepairDraft) {
                    const description = [alert.deviceTitle + ' · 告警 #' + alert.id, alert.anomalyType,
                        '异常值 ' + this.formatAlertEvidenceValue(alert)];
                    if (alert.normalRange) description.push('告警触发时记录的范围 ' + alert.normalRange);
                    if (alert.alertContent) description.push(alert.alertContent);
                    this.alertRepairDraft = {
                        title: ('维修 ' + alert.deviceTitle + ' · ' + alert.anomalyType).slice(0, 200),
                        type: '1',
                        status: 0,
                        assigneeId: '',
                        description: description.join('\n'),
                        deadline: null
                    };
                }
                if (this.alertActionPanel !== action) this.alertActionError = '';
                this.alertActionPanel = action;
                this.$nextTick(() => {
                    const panel = this.$refs.alertActionForm;
                    if (panel) {
                        panel.scrollIntoView({ block: 'nearest' });
                        panel.focus();
                    }
                });
                if (action === 'assign' && this.alertAssigneesState === 'idle') return this.loadAlertAssignees();
            },
            dismissAlertAction() {
                if (this.alertActionNeedsCheck || this.submittingAlertAction || this.alertActionChecking) return;
                const button = { assign: 'alertAssignButton', close: 'alertCloseButton', more: 'alertMoreButton' }[this.alertActionPanel];
                this.alertActionPanel = '';
                this.alertActionError = '';
                this.$nextTick(() => {
                    const trigger = this.$refs[button];
                    if (trigger) trigger.$el.focus();
                });
            },
            loadAlertAssignees() {
                const version = this.detailRequestVersion;
                this.alertAssigneesState = 'loading';
                return this.$http.get('/api/task/assignees').then(({ data }) => {
                    if (this.detailRequestVersion !== version) return;
                    if (!Array.isArray(data)) throw new Error('Invalid assignee response');
                    this.alertAssignees = data.filter(user => String(user.role) === RoleAccess.MAINTENANCE &&
                        (user.status == null || Number(user.status) === 1));
                    this.alertAssigneesState = 'ready';
                }).catch(error => {
                    if (this.detailRequestVersion === version) {
                        this.alertAssigneesState = this.isAlertForbidden(error) ? 'denied' : 'error';
                    }
                });
            },
            formatAlertAssignee: TaskForm.assigneeLabel,
            relatedTaskAssignee(task) {
                const user = this.alertAssignees.find(item => String(item.id) === String(task.userId));
                return task.userName || task.assignee || (user && (user.realName || user.username)) || '';
            },
            showAlertWriteError(error, id, version, recheckLabel) {
                if (!this.isCurrentAlert(id, version)) return;
                const response = error.response;
                const status = Number(response && (response.status || (response.data && response.data.code)));
                if (status >= 400 && status < 500) {
                    this.alertActionError = error.message || '操作失败。';
                    return;
                }
                this.alertActionNeedsCheck = true;
                this.alertActionError = '提交结果待确认，请先' + recheckLabel + '。';
            },
            submitAlertRepair() {
                if (!this.canChangeTracedAlert || this.submittingAlertAction || this.alertActionNeedsCheck) return;
                const alert = this.tracedAlert;
                const draft = this.alertRepairDraft;
                const title = draft.title.trim();
                if (!title || !this.alertAssignees.some(user => String(user.id) === String(draft.assigneeId)) ||
                    !draft.deadline || !(new Date(draft.deadline).getTime() > Date.now())) {
                    this.alertActionError = '请填写任务标题、选择启用的运维人员，并设置晚于当前时间的截止时间。';
                    return;
                }
                const version = this.detailRequestVersion;
                const payload = TaskForm.toPayload({ ...draft, title, alarmId: alert.id, deviceId: alert.deviceId });
                this.alertActionError = '';
                this.submittingAlertAction = 'assign';
                return this.$http.post('/api/task/add', payload).then(({ data }) => {
                    if (!Number.isInteger(data) || data < 0) throw new Error('Invalid task creation response');
                    if (!this.isCurrentAlert(alert.id, version)) return;
                    if (data === 0) {
                        this.alertActionError = '工单未创建，请检查输入后重试。';
                        return;
                    }
                    this.alertActionPanel = '';
                    this.alertRepairDraft = null;
                    this.$message.success('维修工单已分派');
                    return this.loadRelatedAlertTasks(alert.id, version).then(() => {
                        if (!this.isCurrentAlert(alert.id, version)) return;
                        const section = this.$refs.alertRelatedTasks;
                        if (section) section.focus();
                    });
                }).catch(error => this.showAlertWriteError(error, alert.id, version, '回查关联工单'))
                    .finally(() => { this.submittingAlertAction = ''; });
            },
            submitAlertClose() {
                if (!this.canChangeTracedAlert || this.submittingAlertAction || this.alertActionNeedsCheck) return;
                const id = this.tracedAlert.id;
                const remark = this.alertCloseRemark.trim();
                if (!remark) {
                    this.alertActionError = '请填写处理备注。';
                    return;
                }
                const version = this.detailRequestVersion;
                this.alertActionError = '';
                this.submittingAlertAction = 'close';
                return this.$http.put('/api/alert/handle/' + id, null, { params: { handleRemark: remark } }).then(({ data }) => {
                    if (data !== 0 && data !== 1) throw new Error('Invalid alert closure response');
                    const refresh = this.refreshAlerts();
                    if (!this.isCurrentAlert(id, version)) return refresh;
                    if (data === 1) this.$message.success('告警已关闭');
                    else this.$message.warning('告警状态已变化或记录不可用，正在回读。');
                    return Promise.all([refresh, this.openAlertFromRoute()]);
                }).catch(error => this.showAlertWriteError(error, id, version, '回查告警状态'))
                    .finally(() => { this.submittingAlertAction = ''; });
            },
            recheckAlertAction() {
                if (!this.alertActionNeedsCheck || this.alertActionChecking) return;
                const id = this.tracedAlert.id;
                const version = this.detailRequestVersion;
                const assigning = this.alertActionPanel === 'assign';
                this.alertActionChecking = true;
                const check = assigning
                    ? this.loadRelatedAlertTasks(id, version).then(loaded => {
                        if (!loaded) throw new Error('Related tasks unavailable');
                    })
                    : this.$http.get('/api/alert/get/' + id).then(({ data }) => {
                        if (!this.isCurrentAlert(id, version)) return;
                        if (data == null || data === '' || Number(data.status) === 2) {
                            return Promise.all([this.refreshAlerts(), this.openAlertFromRoute()]);
                        }
                        if (String(data.id) !== String(id)) throw new Error('Invalid alert detail response');
                        this.tracedAlert = this.normalizeAlert(data);
                    });
                return check.then(() => {
                    if (!this.isCurrentAlert(id, version)) return;
                    this.alertActionNeedsCheck = false;
                    this.alertActionError = assigning ? '关联工单已刷新，请先核对列表。' : '';
                }).catch(() => {
                    if (this.isCurrentAlert(id, version)) this.alertActionError = '回查失败，暂无法确认提交结果。';
                }).finally(() => {
                    if (this.isCurrentAlert(id, version)) this.alertActionChecking = false;
                });
            },
            closeAlertDetail() {
                const { alertId, ...query } = this.$route.query;
                if (alertId == null) return;
                ++this.detailRequestVersion;
                return this.$router.replace({ query });
            },
            focusAlertDrawer() {
                this.$nextTick(() => {
                    const dialog = this.$refs.alertDetailDialog;
                    const closeButton = dialog && dialog.$el.querySelector('.el-dialog__headerbtn');
                    if (closeButton) closeButton.focus();
                });
            },
            restoreAlertFocus() {
                if (this.traceDialogVisible || this.diagnosisDialogVisible) return;
                const target = this.alertReturnFocus;
                this.alertReturnFocus = null;
                const focusTarget = target && document.contains(target) ? target : this.$refs.alertHeading;
                if (focusTarget) focusTarget.focus();
            },
            trapAlertDrawerFocus(event) {
                const controls = Array.from(event.currentTarget.querySelectorAll('button, a[href], input, textarea'))
                    .filter(control => !control.disabled && control.tabIndex >= 0 && control.getClientRects().length > 0);
                if (!controls.length) return;
                const atStart = event.target === controls[0];
                const atEnd = event.target === controls[controls.length - 1];
                if (event.shiftKey ? atStart : atEnd) {
                    event.preventDefault();
                    controls[event.shiftKey ? controls.length - 1 : 0].focus();
                }
            },
            formatAlertTime(value) {
                return value != null && value !== '' && Number.isFinite(new Date(value).getTime())
                    ? utils.formatDate(value)
                    : '未记录';
            },
            formatAlertEvidenceValue(alert) {
                if (!Number.isFinite(alert.anomalyValue)) return '未记录';
                const recordedUnit = (alert.normalRange || '').match(/(?:\d|\s)(°C|℃|kPa|MPa|bar|mm\/s|m\/s²|%|A|V)\s*$/);
                const unit = recordedUnit ? recordedUnit[1] : (alert.alertType === 'temperature' ? '°C' : '');
                return alert.anomalyValue + (unit ? ' ' + unit : '（单位未记录）');
            },
            formatMetricValue(value) {
                if (value === null || value === undefined || value === '') {
                    return '--';
                }
                const number = Number(value);
                return Number.isFinite(number) ? number.toFixed(2) : String(value);
            },
            normalizeAlert(alert) {
                const levelMap = { 1: '轻微', 2: '中等', 3: '严重' };
                const statusMap = { 0: '未处理', 1: '处理中', 2: '已处理' };
                const metricLabels = {
                    temperature: '温度异常', vibration: '振动异常', pressure: '压力异常',
                    humidity: '湿度异常', current: '电流异常', voltage: '电压异常'
                };
                const name = String(alert.deviceName || '').trim();
                const code = String(alert.deviceCode || '').trim();
                const deviceId = alert.deviceId || null;
                const deviceTitle = name && name.toLowerCase() !== 'unknown device' ? name : code || (deviceId ? '设备 #' + deviceId : '未知设备');
                const statusCode = alert.status == null || alert.status === '' ? -1 : Number(alert.status);
                const metric = alert.alertType || alert.alertMessage || '异常告警';
                return Object.assign({}, alert, {
                    deviceId,
                    deviceCode: code,
                    deviceTitle,
                    anomalyType: Object.prototype.hasOwnProperty.call(metricLabels, metric) ? metricLabels[metric] : metric,
                    level: levelMap[Number(alert.alertLevel)] || alert.level || '未分级',
                    statusCode,
                    status: statusMap[statusCode] || '状态未知',
                    createTime: alert.alertTime || alert.createTime || ''
                });
            },
            applyAlertStats(stats) {
                this.totalAlerts = Number(stats.total || 0);
                this.unhandledAlerts = Number(stats.unhandled || 0);
                this.processingAlerts = Number(stats.processing || 0);
                this.handledAlerts = Number(stats.handled || 0);
                this.todayAlerts = Number(stats.today || 0);
                this.statsLoaded = true;
                this.statsError = false;
            },
            applyPage() {
                const lastPage = Math.max(1, Math.ceil(this.filteredAlerts.length / this.pageSize));
                this.pageNum = Math.max(1, Math.min(this.pageNum, lastPage));
                const start = (this.pageNum - 1) * this.pageSize;
                this.alerts = this.filteredAlerts.slice(start, start + this.pageSize);
            },
            refreshAlerts(updatedStats) {
                const version = ++this.refreshVersion;
                this.refreshPending = true;
                this.loading = this.originalAlerts.length === 0;
                const listRequest = this.$http.get('/api/alert/list?limit=10')
                    .then(response => {
                        if (version !== this.refreshVersion) return;
                        const data = CodexApi.body(response);
                        if (!Array.isArray(data)) throw new Error('Invalid alert list response');
                        this.originalAlerts = data.map(this.normalizeAlert);
                        this.updateFilteredAlerts();
                        this.listError = false;
                    })
                    .catch(error => {
                        if (version !== this.refreshVersion) return;
                        console.error('加载告警数据失败:', error);
                        this.listError = true;
                    })
                    .finally(() => {
                        if (version === this.refreshVersion) this.loading = false;
                    });
                let statsRequest;
                if (updatedStats) {
                    this.applyAlertStats(updatedStats);
                } else {
                    statsRequest = this.$http.get('/api/alert/stats')
                        .then(response => {
                            if (version === this.refreshVersion) this.applyAlertStats(CodexApi.body(response) || {});
                        })
                        .catch(error => {
                            if (version !== this.refreshVersion) return;
                            this.statsError = true;
                            console.error('加载告警统计失败:', error);
                        });
                }
                return Promise.all([listRequest, statsRequest]).finally(() => {
                    if (version === this.refreshVersion) this.refreshPending = false;
                });
            },
            handleAlert(row) {
                const id = row && row.id;
                if (!id) {
                    return;
                }
                return this.$confirm('将执行智能诊断并以当前登录身份复核关闭该告警，是否继续？', '复核告警', {
                    confirmButtonText: '确定',
                    cancelButtonText: '取消',
                    type: 'warning'
                }).then(() => {
                    this.diagnosingAlertId = id;
                    return this.$http.put('/api/alert/diagnose-handle/' + id + '?handleRemark=' + encodeURIComponent('告警中心智能诊断并复核关闭'))
                        .then(response => {
                            this.currentDiagnosis = CodexApi.body(response) || null;
                            this.diagnosisDialogVisible = true;
                            this.$message.success('告警诊断处理完成');
                            const refresh = this.refreshAlerts();
                            if (this.traceDialogVisible && this.tracedAlert && this.tracedAlert.id === id) {
                                return Promise.all([refresh, this.openAlertFromRoute()]);
                            }
                            return refresh;
                        })
                        .catch(error => {
                            console.error('告警智能处理失败:', error);
                            this.$message.error('告警智能处理失败');
                        })
                        .finally(() => {
                            this.diagnosingAlertId = null;
                        });
                }, () => {});
            },
            handleAllAlerts() {
                return this.$confirm('将关闭全部未关闭告警（含未处理和处理中），范围不受当前列表筛选限制。', '批量关闭告警', {
                    confirmButtonText: '确定',
                    cancelButtonText: '取消',
                    type: 'warning'
                }).then(() => {
                    this.closingAllAlerts = true;
                    return this.$http.put('/api/alert/handleAll')
                        .then(response => {
                            const data = CodexApi.body(response) || {};
                            this.$message.success('已处理 ' + (data.updated || 0) + ' 条告警');
                            return this.refreshAlerts(data);
                        })
                        .catch(error => {
                            console.error('批量处理告警失败:', error);
                            this.$message.error('批量处理告警失败');
                        })
                        .finally(() => { this.closingAllAlerts = false; });
                }, () => {});
            },
            filterAlerts() {
                this.appliedFilters = Object.assign({}, this.filterForm, {
                    dateRange: (this.filterForm.dateRange || []).slice()
                });
                this.pageNum = 1;
                this.updateFilteredAlerts();
            },
            updateFilteredAlerts() {
                const filters = this.appliedFilters;
                let rows = this.originalAlerts.slice();
                const keyword = String(filters.deviceKeyword || '').trim().toLowerCase();
                if (keyword) {
                    rows = rows.filter(alert => String(alert.deviceId) === keyword
                        || [alert.deviceName, alert.deviceCode].some(value => value && String(value).toLowerCase().includes(keyword)));
                }
                if (filters.level) {
                    rows = rows.filter(alert => alert.level === filters.level);
                }
                if (filters.status) {
                    rows = rows.filter(alert => alert.status === filters.status);
                }
                if (filters.dateRange && filters.dateRange.length === 2) {
                    const startDate = new Date(filters.dateRange[0]);
                    const endDate = new Date(filters.dateRange[1]);
                    endDate.setHours(23, 59, 59, 999);
                    rows = rows.filter(alert => {
                        const alertDate = new Date(alert.createTime);
                        return alertDate >= startDate && alertDate <= endDate;
                    });
                }
                this.filteredAlerts = rows;
                this.applyPage();
            },
            createTaskFromAlertDiagnosis() {
                if (!this.currentDiagnosis || !this.currentDiagnosis.knowledgeDiagnosis) {
                    this.$message.error('暂无可用诊断结果');
                    return;
                }
                const device = this.currentDiagnosis.device || {};
                const anomaly = this.currentDiagnosis.anomaly || {};
                const knowledge = this.currentDiagnosis.knowledgeDiagnosis || {};
                const ai = this.currentDiagnosis.aiEnhancedDiagnosis || {};
                const payload = {
                    taskName: '告警维修任务 - ' + (knowledge.faultType || anomaly.anomalyType || '异常处理'),
                    taskType: '1',
                    userId: null,
                    deviceId: Number(device.deviceId || device.id || anomaly.deviceId || 0) || null,
                    alarmId: Number(this.currentDiagnosis.alertId) || null,
                    taskContent:
                        '设备：' + (device.deviceName || device.deviceCode || '未知设备')
                        + '\n异常类型：' + (anomaly.anomalyType || '未知')
                        + '\n异常说明：' + (anomaly.description || '无')
                        + '\n知识图谱诊断：' + (knowledge.faultType || '设备参数异常')
                        + '\n可能原因：' + (knowledge.possibleCauses || '需进一步确认')
                        + '\n建议操作：' + (knowledge.suggestedActions || '请结合维修方案执行')
                        + '\nAI增强结论：' + (ai.summary || '未返回'),
                    status: 0,
                    endTime: new Date(Date.now() + 72 * 60 * 60 * 1000).toISOString(),
                    remark: '来源：告警中心智能处理'
                };
                return this.$http.post('/api/task/add', payload)
                    .then(() => {
                        this.$message.success('维修任务创建成功');
                    })
                    .catch(error => {
                        console.error('创建维修任务失败:', error);
                        this.$message.error(error.message || '创建维修任务失败');
                    });
            },
            resetFilter() {
                this.filterForm = { deviceKeyword: '', level: '', status: '', dateRange: [] };
                this.filterAlerts();
            },
            handleSizeChange(size) {
                this.pageSize = size;
                this.pageNum = 1;
                this.applyPage();
            },
            handleCurrentChange(page) {
                this.pageNum = page;
                this.applyPage();
            }
        });
        Alert.created = function() {
            this.refreshAlerts();
            this.openAlertFromRoute();
            this.refreshTimer = setInterval(() => {
                if (!this.refreshPending) this.refreshAlerts();
            }, 30000);
        };

        MaintenanceExecution.methods = Object.assign({}, MaintenanceExecution.methods, {
            responseList(response) {
                const data = CodexApi.body(response) || {};
                if (Array.isArray(data)) {
                    return { list: data, total: data.length };
                }
                return data;
            },
            loadDevices() {
                this.$http.get('/api/device/list')
                    .then(response => {
                        const data = CodexApi.body(response);
                        this.devices = Array.isArray(data) ? data : (data.list || []);
                    })
                    .catch(error => {
                        console.error('加载设备列表失败:', error);
                        this.$message.error('加载设备列表失败');
                    });
            },
            loadTasks() {
                if (!this.isMaintenanceWorker) {
                    this.tasks = [];
                    return Promise.resolve();
                }
                return this.$http.get('/api/task/list')
                    .then(response => {
                        const data = CodexApi.body(response) || [];
                        const rows = Array.isArray(data) ? data : (data.list || []);
                        this.tasks = rows.filter(task =>
                            ['1', '3'].indexOf(String(task.taskType)) !== -1
                            && Number(task.status) === 0
                        );
                    })
                    .catch(error => {
                        console.error('加载待执行维修任务失败:', error);
                        this.$message.error('加载待执行维修任务失败');
                    });
            },
            onExecutionTaskChange(taskId) {
                const task = this.tasks.find(item => String(item.id) === String(taskId));
                if (!task) return;
                this.currentExecution.deviceId = task.deviceId || '';
                this.currentExecution.taskName = task.taskName || ('任务 ' + task.id);
                if (!this.currentExecution.faultDescription) {
                    this.currentExecution.faultDescription = task.taskContent || '';
                }
            },
            openTaskFromRoute() {
                const taskId = Number(this.$route.query.taskId);
                if (!this.isMaintenanceWorker || !taskId) return;
                const task = this.tasks.find(item => Number(item.id) === taskId);
                if (!task) {
                    this.$message.warning('该任务已开始或不在本人待执行任务中，请查看维修执行列表');
                    return;
                }
                this.openCreateExecutionDialog();
                this.currentExecution.taskId = taskId;
                this.onExecutionTaskChange(taskId);
            },
            ownsExecution(execution) {
                return this.isMaintenanceWorker
                    && this.currentUserId > 0
                    && String(execution.userId) === String(this.currentUserId);
            },
            canEditExecution(execution) {
                return this.ownsExecution(execution)
                    && [0, 1, 5].indexOf(Number(execution.status)) !== -1;
            },
            canStartExecution(execution) {
                return this.ownsExecution(execution) && Number(execution.status) === 0;
            },
            canCompleteExecution(execution) {
                return this.ownsExecution(execution)
                    && [1, 5].indexOf(Number(execution.status)) !== -1;
            },
            canReviewExecution(execution) {
                return this.canReviewMaintenance && Number(execution.status) === 2;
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
                        const data = this.responseList(response);
                        this.executions = data.list || [];
                        this.total = Number(data.total || this.executions.length);
                    })
                    .catch(error => {
                        console.error('加载维修执行列表失败:', error);
                        this.$message.error('加载维修执行列表失败，请确认后端服务已启动');
                    });
            },
            saveExecution() {
                if (!this.currentExecution.id && !this.currentExecution.taskId) {
                    this.$message.error('请选择分配给你的维修任务');
                    return;
                }
                if (!this.currentExecution.deviceId) {
                    this.$message.error('请选择设备');
                    return;
                }
                if (!this.currentExecution.maintenancePlan && !this.currentExecution.executionSteps) {
                    this.$message.error('请填写维修方案');
                    return;
                }
                const payload = {
                    id: this.currentExecution.id,
                    taskId: this.currentExecution.taskId,
                    deviceId: this.currentExecution.deviceId,
                    faultId: this.currentExecution.faultId,
                    solutionId: this.currentExecution.solutionId,
                    executionSteps: this.currentExecution.maintenancePlan || this.currentExecution.executionSteps,
                    remark: this.currentExecution.faultDescription || this.currentExecution.remark
                };
                const url = payload.id ? '/api/maintenance-execution/update' : '/api/maintenance-execution/create';
                this.$http.post(url, payload)
                    .then(() => {
                        this.$message.success(payload.id ? '维修记录已更新' : '维修任务已开始');
                        this.executionDialogVisible = false;
                        this.loadTasks();
                        this.loadExecutions();
                    })
                    .catch(error => {
                        console.error('保存维修执行失败:', error);
                        this.$message.error('保存维修执行失败');
                    });
            },
            startExecution(execution) {
                this.$http.put('/api/maintenance-execution/status/' + execution.id + '/1')
                    .then(() => {
                        this.$message.success('维修任务已开始');
                        this.loadExecutions();
                    })
                    .catch(error => {
                        console.error('开始维修执行失败:', error);
                        this.$message.error('开始维修执行失败');
                    });
            },
            completeExecution(execution) {
                this.$prompt('请输入维修结果', '完成维修', {
                    confirmButtonText: '确定',
                    cancelButtonText: '取消',
                    inputPlaceholder: '请描述维修结果',
                    inputValidator: value => !!String(value || '').trim() || '维修结果不能为空'
                }).then(({ value }) => {
                    const query = CodexApi.toQuery({ id: execution.id, executionResult: value, remark: value });
                    this.$http.put('/api/maintenance-execution/complete?' + query)
                        .then(() => {
                            this.$message.success('维修结果已提交，等待班组长复核');
                            this.loadExecutions();
                        })
                        .catch(error => {
                            console.error('完成维修执行失败:', error);
                            this.$message.error('完成维修执行失败');
                        });
                });
            },
            reviewExecution(execution, approved) {
                const decision = approved
                    ? this.$confirm('确认维修结果合格并关闭关联任务吗？', '复核通过', {
                        confirmButtonText: '确认通过',
                        cancelButtonText: '取消',
                        type: 'success'
                    }).then(() => ({ value: '复核通过' }))
                    : this.$prompt('请输入退回整改原因', '退回整改', {
                        confirmButtonText: '确认退回',
                        cancelButtonText: '取消',
                        inputPlaceholder: '请说明需要整改的内容',
                        inputValidator: value => !!String(value || '').trim() || '退回原因不能为空'
                    });
                decision.then(result => {
                    const query = CodexApi.toQuery({
                        approved: approved,
                        remark: result.value || (approved ? '复核通过' : '')
                    });
                    return this.$http.put('/api/maintenance-execution/review/' + execution.id + '?' + query);
                }).then(() => {
                    this.$message.success(approved ? '复核通过，任务已关闭' : '已退回负责人整改');
                    this.loadExecutions();
                }).catch(error => {
                    if (error === 'cancel' || error === 'close') return;
                    console.error('复核维修执行失败:', error);
                    this.$message.error('复核维修执行失败');
                });
            }
        });

        KnowledgeGraph.methods = Object.assign({}, KnowledgeGraph.methods, {
            initGraph() {
                const graphEl = document.getElementById('knowledgeGraph');
                if (!graphEl || typeof echarts === 'undefined') return;
                this.$http.get('/api/knowledge-graph/nodes?limit=300')
                    .then(response => {
                        const data = CodexApi.body(response) || {};
                        this.nodes = data.nodes || [];
                        this.links = data.links || [];
                        if (!this.nodes.length) {
                            this.$message.warning('Neo4j 暂无可展示节点');
                            return;
                        }
                        this.renderGraph(graphEl, this.nodes, this.links);
                        if (data.truncated) {
                            this.$message.warning('图谱节点较多，当前加载 ' + data.loadedNodes + '/' + data.totalNodes + ' 个节点');
                        }
                    })
                    .catch(error => {
                        console.error('加载 Neo4j 知识图谱失败:', error);
                        this.$message.error('加载 Neo4j 知识图谱失败，请检查连接配置');
                    });
            }
        });

        // 创建路由实例
        const router = new VueRouter({
            routes: [
                { path: '/', redirect: '/login' },
                { path: '/login', component: Login },
                { path: '/workbench', component: window.createRoleWorkbench(Sidebar), meta: { requiresAuth: true, roles: ['1', '2', '3', '4'] } },
                { path: '/dashboard', component: Dashboard, meta: { requiresAuth: true, roles: ['1', '2'] } },
                { path: '/time-series', component: TimeSeries, meta: { requiresAuth: true, roles: ['1', '2', '3', '4'] } },
                { path: '/image', component: Image, meta: { requiresAuth: true, roles: ['1', '2', '3', '4'] } },
                { path: '/device-status', component: window.createDigitalTwinMonitoring(Sidebar), meta: { requiresAuth: true, roles: ['1', '2', '3', '4'] } },
                { path: '/device-status-list', component: DeviceStatusMonitoring, meta: { requiresAuth: true, roles: ['1', '2', '3', '4'] } },
                { path: '/hardware-access', component: window.createHardwareAccess(Sidebar), meta: { requiresAuth: true, roles: ['1', '2', '3', '4'] } },
                { path: '/alert', component: Alert, meta: { requiresAuth: true, roles: ['1', '2', '3', '4'] } },
                { path: '/knowledge-graph', component: KnowledgeGraph, meta: { requiresAuth: true, roles: ['1', '2', '3'] } },
                { path: '/fault-diagnosis', component: FaultDiagnosis, meta: { requiresAuth: true, roles: ['1', '2', '3'] } },
                { path: '/maintenance-execution', component: MaintenanceExecution, meta: { requiresAuth: true, roles: ['1', '2', '3'] } },
                { path: '/maintenance-records', component: MaintenanceRecords, meta: { requiresAuth: true, roles: ['1', '2', '3'] } },
                { path: '/tasks', component: Tasks, meta: { requiresAuth: true, roles: ['1', '2', '3', '4'] } },
                { path: '/reports', component: Reports, meta: { requiresAuth: true, roles: ['1', '2'] } },
                { path: '/admin/users', component: UserManagement, meta: { requiresAuth: true, roles: ['1'] } },
                { path: '/admin/devices', component: DeviceManagement, meta: { requiresAuth: true, roles: ['1'] } },
                { path: '/admin/sensors', component: SensorManagement, meta: { requiresAuth: true, roles: ['1'] } },
                { path: '/admin/alert-threshold', component: AlertThreshold, meta: { requiresAuth: true, roles: ['1'] } },
                { path: '/admin/workshop-layout', component: WorkshopLayout, meta: { requiresAuth: true, roles: ['1'] } },
                { path: '/admin/system-config', component: SystemConfig, meta: { requiresAuth: true, roles: ['1'] } },
                { path: '/admin/system-maintenance', component: SystemMaintenance, meta: { requiresAuth: true, roles: ['1'] } }
            ]
        });

        function syncClientIdentity() {
            return http.get('/api/auth/me').then(response => {
                const result = CodexApi.body(response) || {};
                if (!result.success || !result.data) {
                    throw new Error(result.message || '登录状态已失效');
                }
                const user = result.data;
                const role = RoleAccess.resolveUserRole(user, user.username);
                sessionStorage.setItem('isLoggedIn', 'true');
                sessionStorage.setItem('username', user.username || '');
                sessionStorage.setItem('role', role);
                sessionStorage.setItem('userId', user.id || '');
                return role;
            });
        }

        // 路由守卫：每次进入受保护页面前同步服务端最新角色和账号状态。
        router.beforeEach((to, from, next) => {
            if (to.path === '/login' && sessionStorage.getItem('isLoggedIn')) {
                next(RoleAccess.homeFor(RoleAccess.current()));
                return;
            }
            if (to.matched.some(record => record.meta.requiresAuth)) {
                if (!sessionStorage.getItem('isLoggedIn')) {
                    next('/login');
                } else {
                    syncClientIdentity()
                        .then(() => {
                            if (to.matched.some(record => record.meta.roles && !RoleAccess.hasAny(record.meta.roles))) {
                                next(RoleAccess.homeFor(RoleAccess.current()));
                            } else {
                                next();
                            }
                        })
                        .catch(() => {
                            clearClientSession();
                            next('/login');
                        });
                }
            } else {
                next();
            }
        });

        function clearClientSession() {
            CodexCsrf.clear();
            sessionStorage.removeItem('isLoggedIn');
            sessionStorage.removeItem('username');
            sessionStorage.removeItem('role');
            sessionStorage.removeItem('userId');
        }

        function performGlobalLogout() {
            http.post('/api/auth/logout').catch(() => {}).finally(() => {
                clearClientSession();
                if (window.__appRouter) {
                    window.__appRouter.push('/login');
                } else {
                    window.location.hash = '#/login';
                }
            });
        }
        function enhanceAppHeaders() {
            const coreModules = [
                { path: '/time-series', title: '时序异常检测', subtitle: 'Time Series', icon: 'el-icon-date', roles: ['1', '2', '3', '4'] },
                { path: '/image', title: '图像异常检测', subtitle: 'Vision AI', icon: 'el-icon-picture', roles: ['1', '2', '3', '4'] },
                { path: '/knowledge-graph', title: '故障知识图谱', subtitle: 'Knowledge Graph', icon: 'el-icon-share', roles: ['1', '2', '3'] },
                { path: '/fault-diagnosis', title: '故障诊断', subtitle: 'Diagnosis', icon: 'el-icon-search', roles: ['1', '2', '3'] }
            ];
            const headers = document.querySelectorAll('.el-header');
            headers.forEach(header => {
                let nav = header.querySelector('.app-header-core-nav');
                if (!nav) {
                    nav = document.createElement('div');
                    nav.className = 'app-header-core-nav';
                    header.appendChild(nav);
                }
                nav.replaceChildren();
                coreModules.filter(module => RoleAccess.hasAny(module.roles)).forEach(module => {
                        const link = document.createElement('a');
                        link.href = `#${module.path}`;
                        link.className = 'app-header-core-link';
                        link.setAttribute('data-path', module.path);
                        link.innerHTML = `
                            <div class="app-header-core-icon"><i class="${module.icon}"></i></div>
                            <div class="app-header-core-copy">
                                <div class="app-header-core-title">${module.title}</div>
                                <div class="app-header-core-subtitle">${module.subtitle}</div>
                            </div>
                        `;
                    nav.appendChild(link);
                });
                if (header.querySelector('.app-header-logout')) {
                    const links = header.querySelectorAll('.app-header-core-link');
                    links.forEach(link => {
                        const isActive = window.location.hash === `#${link.getAttribute('data-path')}`;
                        link.classList.toggle('is-active', isActive);
                    });
                    return;
                }
                const button = document.createElement('button');
                button.type = 'button';
                button.className = 'app-header-logout';
                button.innerHTML = '<i class="el-icon-close"></i><span>退出登录</span>';
                button.addEventListener('click', function() {
                    const vm = window.__appVm;
                    if (vm && typeof vm.$confirm === 'function') {
                        vm.$confirm('确定要退出登录吗？', '退出登录', {
                            confirmButtonText: '确定',
                            cancelButtonText: '取消',
                            type: 'warning'
                        }).then(() => {
                            performGlobalLogout();
                        }).catch(() => {});
                    } else if (window.confirm('确定要退出登录吗？')) {
                        performGlobalLogout();
                    }
                });
                header.appendChild(button);

                const links = header.querySelectorAll('.app-header-core-link');
                links.forEach(link => {
                    const isActive = window.location.hash === `#${link.getAttribute('data-path')}`;
                    link.classList.toggle('is-active', isActive);
                });
            });
        }

        router.afterEach((to) => {
            if (to.path === '/login') {
                return;
            }
            setTimeout(enhanceAppHeaders, 0);
            setTimeout(enhanceAppHeaders, 150);
        });

        // 创建Vue实例
        window.__appRouter = router;
        const appVm = new Vue({
            el: '#app',
            router
        });
        window.__appVm = appVm;
        setTimeout(enhanceAppHeaders, 0);
