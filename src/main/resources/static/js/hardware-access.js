(function () {
    const helpers = {
        temperature(value) {
            return typeof value === 'number' && Number.isFinite(value) ? value.toFixed(2) : '—';
        },
        fresh(status, now, staleSeconds) {
            return !!(status && status.running && status.connected && status.state === 'online'
                && typeof status.currentTemperature === 'number' && Number.isFinite(status.currentTemperature)
                && status.lastSavedAt && now - status.lastSavedAt < staleSeconds * 1000);
        },
        chartPoints(points, gapSeconds) {
            const result = [];
            let last = null;
            (points || []).forEach(point => {
                if (!Number.isFinite(point.time) || !Number.isFinite(point.temperature)) return;
                if (last !== null && point.time - last > gapSeconds * 1000) result.push([point.time - 1, null]);
                result.push([point.time, point.temperature]);
                last = point.time;
            });
            return result;
        }
    };
    window.HardwareAccessUtils = helpers;
    window.createHardwareAccess = function (Sidebar) {
        return {
            components: { Sidebar },
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main class="hardware-page">
                            <section class="hardware-heading">
                                <div>
                                    <div class="hardware-eyebrow">LIVE SENSOR CONNECTION</div>
                                    <h1>真实设备接入</h1>
                                    <p>连接 USB 温度探头，实时查看数据、趋势与超温记录。</p>
                                </div>
                                <div class="hardware-actions">
                                    <el-button v-if="canManage" icon="el-icon-setting" @click="openSettings">采集设置</el-button>
                                    <el-button v-if="canManage && !status.running" type="primary" icon="el-icon-video-play"
                                        :loading="actionBusy" :disabled="!loaded || !!connectionError" @click="setRunning(true)">开始采集</el-button>
                                    <el-button v-if="canManage && status.running" icon="el-icon-video-pause"
                                        :loading="actionBusy" :disabled="!!connectionError" @click="setRunning(false)">停止采集</el-button>
                                </div>
                            </section>

                            <el-alert v-if="connectionError" :title="connectionError" type="error" show-icon :closable="false" class="hardware-notice" />
                            <el-alert v-else-if="status.running && !isFresh" :title="status.message || '正在等待探头数据'"
                                type="warning" show-icon :closable="false" class="hardware-notice" />
                            <el-alert v-if="status.episodeActive" :title="isFresh ? '持续超温已生成网站告警；温度恢复后将记录恢复时间。' : '上一次超温尚未获得有效恢复读数，恢复采集后继续判断。'"
                                type="warning" show-icon :closable="false" class="hardware-notice" />

                            <div class="hardware-overview">
                                <section class="hardware-card hardware-temperature" :class="{ 'hardware-temperature-hot': isFresh && status.episodeActive }">
                                    <div class="hardware-card-top"><span>实时温度</span><span class="hardware-live" :class="statusTone"><i></i>{{ statusLabel }}</span></div>
                                    <div class="hardware-big-number">{{ isFresh ? metric(status.currentTemperature) : '—' }}<small>°C</small></div>
                                    <div class="hardware-device-name">{{ settings.deviceName || 'ESP32真实温度探头' }}</div>
                                    <div class="hardware-device-meta">DS18B20 <span>·</span> {{ settings.portName || '未设置串口' }} <span>·</span> 真实采集</div>
                                    <div class="hardware-update">{{ lastReadingLabel }}</div>
                                </section>
                                <div class="hardware-stat-grid">
                                    <section class="hardware-card hardware-stat"><span>最低温度</span><strong>{{ metric(history.minimum) }}<small>°C</small></strong><em>{{ periodLabel }}内的真实最低值</em></section>
                                    <section class="hardware-card hardware-stat"><span>最高温度</span><strong>{{ metric(history.maximum) }}<small>°C</small></strong><em>{{ periodLabel }}内的真实最高值</em></section>
                                    <section class="hardware-card hardware-stat"><span>有效采样</span><strong>{{ (history.count || 0).toLocaleString() }}<small>条</small></strong><em>{{ periodLabel }}内已保存的数据</em></section>
                                    <section class="hardware-card hardware-stat"><span>超温上限</span><strong>{{ metric(settings.temperatureLimit) }}<small>°C</small></strong><em>连续 {{ settings.triggerCount || 3 }} 次达到上限后告警</em></section>
                                </div>
                            </div>

                            <section class="hardware-card hardware-chart-card">
                                <div class="hardware-section-head">
                                    <div><h2>温度变化趋势</h2><p>曲线来自已保存的真实数据，采集中断处保留空白。</p></div>
                                    <div class="hardware-chart-actions">
                                        <el-radio-group v-model="minutes" size="small" @change="changePeriod">
                                            <el-radio-button :label="10">10分钟</el-radio-button>
                                            <el-radio-button :label="60">1小时</el-radio-button>
                                            <el-radio-button :label="1440">24小时</el-radio-button>
                                            <el-radio-button :label="10080">7天</el-radio-button>
                                        </el-radio-group>
                                        <el-button size="small" icon="el-icon-download" :disabled="!history.points.length" @click="exportHistory">导出数据</el-button>
                                    </div>
                                </div>
                                <div v-show="history.points.length" ref="chart" class="hardware-chart" role="img" aria-label="真实温度历史曲线"></div>
                                <div v-if="!history.points.length" class="hardware-empty">
                                    <i class="el-icon-data-line"></i><strong>{{ status.running ? '等待第一条真实温度' : '准备好探头，就可以开始采集' }}</strong>
                                    <p>保持开发板 USB 连接，关闭独立桌面温度窗口，然后点击“开始采集”。</p>
                                </div>
                                <div class="hardware-chart-foot">{{ chartFootnote }}</div>
                            </section>

                            <section class="hardware-card hardware-events">
                                <div class="hardware-section-head"><div><h2>超温事件</h2><p>持续超温合并为一次事件，恢复采集后继续判定；告警由网站原有流程处理。</p></div>
                                    <el-button size="small" @click="$router.push('/alert')" icon="el-icon-warning-outline">打开告警中心</el-button>
                                </div>
                                <el-table :data="episodes" empty-text="暂无真实设备超温事件" style="width:100%">
                                    <el-table-column label="触发时间" min-width="165"><template slot-scope="scope">{{ time(scope.row.startedAt) }}</template></el-table-column>
                                    <el-table-column label="当时上限" min-width="100"><template slot-scope="scope">{{ metric(scope.row.threshold) }} °C</template></el-table-column>
                                    <el-table-column label="峰值温度" min-width="100"><template slot-scope="scope">{{ metric(scope.row.peakTemperature) }} °C</template></el-table-column>
                                    <el-table-column label="温度状态" min-width="110"><template slot-scope="scope"><el-tag :type="scope.row.recoveredAt ? 'success' : 'warning'" size="small">{{ scope.row.recoveredAt ? '已恢复' : '待恢复' }}</el-tag></template></el-table-column>
                                    <el-table-column label="恢复时间" min-width="165"><template slot-scope="scope">{{ scope.row.recoveredAt ? time(scope.row.recoveredAt) : '等待有效恢复读数' }}</template></el-table-column>
                                    <el-table-column label="关联告警" min-width="125"><template slot-scope="scope"><el-button v-if="scope.row.alarmId && scope.row.alarmStatus" type="text" @click="$router.push({path:'/alert',query:{alertId:String(scope.row.alarmId)}})">#{{ scope.row.alarmId }}</el-button><span v-else>{{ scope.row.alarmId ? '#' + scope.row.alarmId : '—' }}</span><span class="hardware-alarm-status">{{ scope.row.alarmStatus || '历史告警已清理' }}</span></template></el-table-column>
                                </el-table>
                            </section>

                            <div class="hardware-bottom-note"><i class="el-icon-info"></i> 采集由网站后台持续运行，离开本页面不会停止。真实设备不参与模拟数据生成。<span v-if="!canManage">采集设置由管理员管理。</span></div>

                            <el-dialog title="真实设备采集设置" :visible.sync="settingsVisible" width="600px" :close-on-click-modal="false" :append-to-body="true" class="hardware-settings-dialog">
                                <el-alert v-if="formError" :title="formError" type="error" show-icon :closable="false" style="margin-bottom:15px" />
                                <el-form :model="form" label-position="top" v-if="settingsVisible">
                                    <el-form-item label="设备名称"><el-input v-model="form.deviceName" maxlength="80" /></el-form-item>
                                    <el-form-item label="设备串口"><div class="hardware-port-select"><el-select v-model="form.portName" filterable allow-create placeholder="选择串口，例如 COM3" style="flex:1"><el-option v-for="port in ports" :key="port.name" :label="port.name + ' · ' + port.description" :value="port.name" /></el-select><el-button icon="el-icon-refresh" @click="refreshPorts" :loading="portsBusy">刷新</el-button></div><div class="hardware-form-hint">连接开发板后刷新；同一串口只能由一个程序使用。</div></el-form-item>
                                    <el-row :gutter="20"><el-col :span="12"><el-form-item label="超温上限（°C）"><el-input-number v-model="form.temperatureLimit" :min="-55" :max="125" :step="0.5" :precision="2" style="width:100%" /></el-form-item></el-col><el-col :span="12"><el-form-item label="连续超限次数"><el-input-number v-model="form.triggerCount" :min="1" :max="10" style="width:100%" /></el-form-item></el-col></el-row>
                                    <el-collapse><el-collapse-item title="恢复判定与连接设置" name="advanced">
                                        <el-row :gutter="20"><el-col :span="12"><el-form-item label="恢复温差（°C）"><el-input-number v-model="form.hysteresis" :min="0" :max="10" :step="0.1" :precision="2" style="width:100%" /></el-form-item></el-col><el-col :span="12"><el-form-item label="连续恢复次数"><el-input-number v-model="form.recoveryCount" :min="1" :max="10" style="width:100%" /></el-form-item></el-col></el-row>
                                        <div class="hardware-form-hint hardware-recovery-hint">连续 {{ form.recoveryCount }} 次{{ form.hysteresis === 0 ? '低于' : '不高于' }} {{ metric(form.temperatureLimit - form.hysteresis) }} °C 时，记录温度恢复。告警处理状态仍由人工确认。</div>
                                        <el-form-item label="数据中断判定（秒）"><el-input-number v-model="form.staleSeconds" :min="5" :max="60" /></el-form-item>
                                        <el-form-item label="网站重启后恢复上次采集"><el-switch v-model="form.autoConnect" /><span class="hardware-switch-note">手动停止后不会自动开始</span></el-form-item>
                                        <div class="hardware-form-hint">当前探头：ESP32-C3 + DS18B20；串口速率 115200。</div>
                                    </el-collapse-item></el-collapse>
                                </el-form>
                                <span slot="footer"><el-button @click="settingsVisible=false">取消</el-button><el-button type="primary" @click="saveSettings" :loading="saving">保存并应用</el-button></span>
                            </el-dialog>
                        </el-main>
                    </el-container>
                </el-container>`,
            data() {
                return {
                    settings: {}, status: {}, history: { points: [], count: 0 }, episodes: [], ports: [], form: {},
                    minutes: 10, settingsVisible: false, portsBusy: false, saving: false, actionBusy: false,
                    loaded: false, connectionError: '', formError: '', now: Date.now(), clockOffset: 0, live: true,
                    timer: null, clockTimer: null, chart: null, pollCount: 0
                };
            },
            computed: {
                canManage() { return RoleAccess.current() === RoleAccess.ADMIN; },
                isFresh() { return !this.connectionError && helpers.fresh(this.status, this.now - this.clockOffset, this.settings.staleSeconds || 8); },
                periodLabel() { return ({10:'近10分钟',60:'近1小时',1440:'近24小时',10080:'近7天'})[this.minutes]; },
                statusLabel() {
                    if (this.connectionError) return '服务连接中断';
                    if (this.isFresh) return this.status.episodeActive ? '持续超温' : '实时采集中';
                    if (this.status.state === 'online') return '数据已中断';
                    return ({stopped:'已停止',connecting:'正在连接',waiting:'等待数据',port_error:'串口未连接',sensor_error:'探头异常',stale:'数据已中断',storage_error:'保存失败'})[this.status.state] || '正在加载';
                },
                statusTone() { return this.isFresh ? (this.status.episodeActive ? 'is-warning' : 'is-online') : 'is-muted'; },
                lastReadingLabel() {
                    if (!this.status.lastSavedAt) return '尚未收到有效温度';
                    return this.isFresh ? '最近更新 ' + this.time(this.status.lastSavedAt) : '上次有效值 ' + this.metric(this.status.lastTemperature) + ' °C · ' + this.time(this.status.lastSavedAt);
                },
                chartFootnote() { return this.history.points.length ? '每个点显示该时间段均值；可在提示中查看真实最低和最高值。采集时间使用服务器接收时间。' : '数据会保存到网站数据库，刷新或重启后可以继续查看。'; }
            },
            mounted() {
                this.resizeChart = () => { if (this.chart) this.chart.resize(); };
                window.addEventListener('resize', this.resizeChart);
                this.clockTimer = setInterval(() => { this.now = Date.now(); }, 1000);
                this.initialize();
            },
            beforeDestroy() {
                this.live = false; clearTimeout(this.timer); clearInterval(this.clockTimer);
                window.removeEventListener('resize', this.resizeChart);
                if (this.chart) this.chart.dispose();
            },
            methods: {
                metric: helpers.temperature,
                time(value) { return value ? this.$utils.formatDate(value) : '—'; },
                async api(method, path, data) {
                    const response = await this.$http[method]('/api/hardware/' + path, data);
                    const body = CodexApi.body(response) || {};
                    if (!body.success) throw new Error(body.message || '操作失败');
                    return body.data;
                },
                async initialize() {
                    try {
                        this.settings = await this.api('get', 'settings');
                        await Promise.all([this.loadStatus(), this.loadHistory(), this.loadEpisodes()]);
                        this.loaded = true;
                    } catch (error) { this.connectionError = error.message; }
                    if (this.live) this.timer = setTimeout(this.poll, 1500);
                },
                async poll() {
                    if (!this.live) return;
                    try {
                        if (!this.loaded) {
                            this.settings = await this.api('get', 'settings');
                            this.loaded = true;
                        }
                        await this.loadStatus();
                        if (++this.pollCount % 3 === 0) await Promise.all([this.loadHistory(), this.loadEpisodes()]);
                        this.connectionError = '';
                    } catch (error) { this.connectionError = error.message; }
                    if (this.live) this.timer = setTimeout(this.poll, 1500);
                },
                async loadStatus() {
                    this.status = await this.api('get', 'status');
                    this.clockOffset = Date.now() - this.status.serverTime;
                    this.now = Date.now();
                },
                async loadHistory() {
                    const requested = this.minutes;
                    const result = await this.api('get', 'history?minutes=' + requested);
                    if (requested !== this.minutes || !this.live) return;
                    this.history = result;
                    this.$nextTick(this.drawChart);
                },
                async changePeriod() {
                    this.history = { points: [], count: 0 };
                    try { await this.loadHistory(); }
                    catch (error) { this.$message.error(error.message); }
                },
                async loadEpisodes() { this.episodes = await this.api('get', 'episodes'); },
                async refreshPorts() {
                    this.portsBusy = true;
                    try { this.ports = await this.api('get', 'ports'); }
                    catch (error) { this.$message.error(error.message); }
                    finally { this.portsBusy = false; }
                },
                openSettings() {
                    this.form = Object.assign({}, this.settings);
                    this.formError = '';
                    this.settingsVisible = true;
                    this.refreshPorts();
                },
                async saveSettings() {
                    this.saving = true;
                    this.formError = '';
                    try {
                        this.settings = await this.api('put', 'settings', this.form);
                        this.settingsVisible = false;
                        this.$message.success('采集设置已保存并应用');
                        await this.loadStatus(); this.drawChart();
                    } catch (error) { this.formError = error.message; }
                    finally { this.saving = false; }
                },
                async setRunning(enabled) {
                    this.actionBusy = true;
                    try {
                        this.status = await this.api('post', enabled ? 'start' : 'stop', {});
                        this.$message.success(enabled ? '采集已启动，正在连接探头' : '采集已停止，历史数据已保留');
                    } catch (error) { this.$message.error(error.message); }
                    finally { this.actionBusy = false; }
                },
                drawChart() {
                    if (!this.live || !this.$refs.chart || !this.history.points.length || !window.echarts) return;
                    if (!this.chart) this.chart = echarts.init(this.$refs.chart);
                    const points = helpers.chartPoints(this.history.points, Math.max(this.settings.staleSeconds || 8, (this.history.bucketSeconds || 1) * 2.5));
                    const pointMap = new Map(this.history.points.map(point => [point.time, point]));
                    this.chart.setOption({
                        animation: false, aria: { enabled: true }, grid: { left: 58, right: 35, top: 30, bottom: 35 },
                        tooltip: { trigger: 'axis', formatter: params => {
                            const item = params.find(param => param.value && param.value[1] !== null);
                            if (!item) return '';
                            const point = pointMap.get(item.value[0]);
                            return this.time(item.value[0]) + '<br>温度均值：' + this.metric(item.value[1]) + ' °C'
                                + (point ? '<br>最低 / 最高：' + this.metric(point.minimum) + ' / ' + this.metric(point.maximum) + ' °C<br>采样数：' + point.samples : '');
                        } },
                        xAxis: { type: 'time', boundaryGap: false, axisLine: { lineStyle: { color: '#d7e1e6' } }, axisLabel: { color: '#738393' }, splitLine: { show: false } },
                        yAxis: { type: 'value', name: '°C', scale: true,
                            min: range => range.min - Math.max(0.5, (range.max - range.min) * 0.12),
                            max: range => range.max + Math.max(0.5, (range.max - range.min) * 0.12),
                            axisLabel: { color: '#738393' }, splitLine: { lineStyle: { color: '#edf2f4' } } },
                        series: [{ name: '真实温度', type: 'line', data: points, showSymbol: false, connectNulls: false,
                            lineStyle: { color: '#078c85', width: 3 }, itemStyle: { color: '#078c85' },
                            areaStyle: { color: 'rgba(7,140,133,0.09)' },
                            markLine: { symbol: ['none','none'], lineStyle: { color: '#d58a3c', type: 'dashed' },
                                label: { formatter: '上限 {c} °C', position: 'insideEndTop' }, data: [{ yAxis: this.settings.temperatureLimit }] }
                        }]
                    }, true);
                    this.chart.resize();
                },
                exportHistory() {
                    const rows = [['采集时间','平均温度°C','最低温度°C','最高温度°C','采样数']];
                    this.history.points.forEach(point => rows.push([this.time(point.time), point.temperature, point.minimum, point.maximum, point.samples]));
                    const blob = new Blob(['\uFEFF' + rows.map(row => row.join(',')).join('\r\n')], { type: 'text/csv;charset=utf-8' });
                    const url = URL.createObjectURL(blob); const link = document.createElement('a');
                    link.href = url; link.download = '真实温度-' + this.minutes + '分钟.csv'; link.click();
                    setTimeout(() => URL.revokeObjectURL(url), 1000);
                }
            }
        };
    };
})();
