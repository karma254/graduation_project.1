(function () {
    const parts = [
        { id: 'pump', name: '泵体', code: 'P-01', metrics: ['pressure'], note: '流体输送 / 压力关联' },
        { id: 'bearing', name: '轴承座', code: 'B-01', metrics: ['vibration', 'temperature'], note: '支承部件 / 振动与温度关联' },
        { id: 'coupling', name: '联轴器', code: 'C-01', metrics: ['vibration'], note: '传动部件 / 振动关联' },
        { id: 'motor', name: '驱动电机', code: 'M-01', metrics: ['current', 'voltage', 'temperature'], note: '动力部件 / 电气与温度关联' },
        { id: 'pipe', name: '进出口管路', code: 'L-01', metrics: ['pressure'], note: '流体管路 / 压力关联' },
        { id: 'base', name: '安装底座', code: 'F-01', metrics: [], note: '结构部件 / 暂无独立测点' }
    ];
    const metrics = {
        vibration: { name: '振动', unit: 'mm/s', min: 0, max: 5 },
        temperature: { name: '温度', unit: '°C', min: 20, max: 80 },
        pressure: { name: '压力', unit: 'MPa', min: 1, max: 10 },
        current: { name: '电流', unit: 'A', min: 5, max: 20 },
        voltage: { name: '电压', unit: 'V', min: 210, max: 245 }
    };
    const millis = value => value ? new Date(value).getTime() : NaN;
    const numeric = value => value !== null && value !== undefined && value !== '' && Number.isFinite(Number(value));
    const sqlTime = date => new Date(date - new Date().getTimezoneOffset() * 60000).toISOString().slice(0, 19).replace('T', ' ');

    window.createDigitalTwinMonitoring = function (Sidebar) {
        return {
            name: 'DigitalTwinMonitoring', components: { Sidebar },
            template: `
            <el-container class="dt-page">
                <Sidebar />
                <main class="dt-main">
                    <header class="dt-header">
                        <div><div class="dt-eyebrow">设备监控 / DIGITAL TWIN</div><h1>三维设备监控</h1></div>
                        <div class="dt-header-actions"><span class="dt-source">模拟采集</span><router-link to="/dashboard" class="dt-mobile-home">总览</router-link><router-link to="/device-status-list" class="dt-list-link"><i class="el-icon-menu"></i> 列表监控</router-link></div>
                    </header>
                    <div v-if="error" class="dt-error" role="alert"><i class="el-icon-warning"></i> {{ error }} <button @click="refresh">重试</button></div>
                    <section class="dt-device-bar">
                        <div class="dt-device-title"><span class="dt-device-icon"><i class="el-icon-setting"></i></span><div><h2>{{ device ? device.deviceName : '离心泵' }}</h2><span>{{ device ? device.deviceCode + ' / ' + device.workshop : '正在加载设备' }}</span></div></div>
                        <div class="dt-live-status"><span :class="['dt-dot', stale ? 'muted' : warning ? 'warning' : 'normal']"></span><strong>{{ statusText }}</strong><span>{{ live ? '最近采集' : '历史采集' }} {{ formatTime(snapshot && snapshot.collectTime) }}</span></div>
                        <select class="dt-mobile-device" :value="deviceId" @change="selectDevice(Number($event.target.value))" aria-label="选择离心泵"><option v-for="item in devices" :key="item.id" :value="item.id">{{ item.deviceName }}</option></select>
                    </section>
                    <div class="dt-workspace">
                        <aside class="dt-tree">
                            <div class="dt-section-title">离心泵设备 <span>{{ devices.length }}</span></div>
                            <div class="dt-device-list"><button v-for="item in devices" :key="item.id" :class="['dt-device-row', {active: item.id === deviceId}]" @click="selectDevice(item.id)"><i class="el-icon-setting"></i><span>{{ item.deviceName }}<small>{{ item.deviceCode }}</small></span><i v-if="item.id === deviceId" class="el-icon-arrow-right"></i></button></div>
                            <div v-if="!loading && !devices.length" class="dt-empty">暂无离心泵设备</div>
                            <div class="dt-section-title dt-parts-heading">设备结构 <span>06</span></div>
                            <button v-for="part in parts" :key="part.id" :class="['dt-part-row', {active: part.id === partId}]" @click="selectPart(part.id)"><span :class="['dt-dot', partState(part.id)]"></span><span>{{ part.name }}</span><small>{{ part.code }}</small></button>
                            <div class="dt-model-meta"><span>模型资产</span><strong>离心泵 / 结构示意</strong><span>非实测几何 · 部件关联示意</span></div>
                        </aside>
                        <div class="dt-center">
                            <section class="dt-scene-section" aria-label="三维设备视图">
                                <div class="dt-scene-top"><div class="dt-view-switch" role="group" aria-label="模型视角"><button v-for="v in views" :key="v.id" :class="{active: viewId === v.id}" @click="setView(v.id)">{{ v.name }}</button></div><span class="dt-scene-caption">PUMP ASSEMBLY</span></div>
                                <div ref="scene" class="dt-scene"></div>
                                <div v-if="sceneError || !sceneReady" class="dt-scene-message" role="status">{{ sceneError || '三维模型加载中…' }}</div>
                                <div class="dt-scene-tag"><span :class="['dt-dot', partState(partId)]"></span>{{ selectedPart.code }} · {{ selectedPart.name }}</div>
                                <div class="dt-tools">
                                    <button title="复位视角" aria-label="复位视角" @click="resetView"><i class="el-icon-refresh"></i></button>
                                    <button title="放大" aria-label="放大" @click="zoom(0.85)"><i class="el-icon-zoom-in"></i></button>
                                    <button title="缩小" aria-label="缩小" @click="zoom(1.18)"><i class="el-icon-zoom-out"></i></button>
                                    <button title="自动环绕视角" aria-label="自动环绕视角" :aria-pressed="options.rotate" :class="{active: options.rotate}" @click="options.rotate = !options.rotate; updateSceneOptions()"><i :class="options.rotate ? 'el-icon-close' : 'el-icon-caret-right'"></i></button>
                                </div>
                                <div class="dt-scene-footer"><span><i class="el-icon-location-outline"></i> {{ device ? device.workshop : '—' }}</span><span>结构示意 · 非实测几何</span></div>
                            </section>
                            <div class="dt-model-controls"><select class="dt-mobile-part" :value="partId" @change="selectPart($event.target.value)" aria-label="选择部件"><option v-for="part in parts" :value="part.id" :key="part.id">{{ part.name }}</option></select><label><input type="checkbox" v-model="options.transparent" @change="updateSceneOptions">透明外壳</label><label><input type="checkbox" v-model="options.isolated" @change="updateSceneOptions">隔离部件</label><label class="dt-explode">拆解<input type="range" min="0" max="100" v-model="options.exploded" @input="updateSceneOptions" aria-label="拆解程度"><span>{{ options.exploded }}%</span></label></div>
                            <section class="dt-trend">
                                <div class="dt-trend-header"><h3>{{ metric.name }}趋势 <small>{{ metric.unit }}</small></h3><div class="dt-mode" role="group" aria-label="数据模式"><button :class="{active: live}" @click="goLive">实时</button><button :class="{active: !live}" :disabled="!history.length" @click="enterHistory">历史</button></div></div>
                                <div ref="chart" class="dt-chart" role="img" :aria-label="metric.name + '最近一小时趋势'"></div>
                                <div v-if="!history.length" class="dt-chart-empty">{{ loading ? '正在读取采集记录…' : '最近一小时暂无记录' }}</div>
                                <div class="dt-timeline"><span>{{ live ? '最近 1 小时' : '历史回放' }}</span><input type="range" min="0" :max="Math.max(history.length - 1, 0)" :value="live ? history.length - 1 : historyIndex" :disabled="!history.length" @input="scrub(Number($event.target.value))" aria-label="历史采集时间"><span>{{ formatTime(snapshot && snapshot.collectTime) }}</span></div>
                            </section>
                        </div>
                        <aside class="dt-inspector">
                            <div class="dt-section-title">部件详情 <span>{{ selectedPart.code }}</span></div>
                            <div class="dt-part-title"><h2>{{ selectedPart.name }}</h2><span :class="['dt-state', partState(partId)]">{{ partState(partId) === 'alert' ? '关联指标超限' : partState(partId) === 'normal' ? '关联指标正常' : '待确认' }}</span></div>
                            <p class="dt-part-note">{{ selectedPart.note }}</p>
                            <div class="dt-data-provenance">设备级数据 · 未绑定独立部件测点</div>
                            <button v-for="key in selectedPart.metrics" :key="key" :class="['dt-metric', {active: metricKey === key, exceeded: isExceeded(key)}]" @click="selectMetric(key)"><div><span>{{ metrics[key].name }}</span><i class="el-icon-time"></i></div><strong>{{ valueFor(key) }} <small>{{ metrics[key].unit }}</small></strong><div class="dt-metric-track"><span :style="{width: metricPercent(key) + '%'}"></span></div><small>当前规则范围 {{ metrics[key].min }}–{{ metrics[key].max }} {{ metrics[key].unit }}</small></button>
                            <div v-if="!selectedPart.metrics.length" class="dt-empty">暂无绑定监测指标</div>
                            <div class="dt-section-title dt-alert-heading">近期关联告警 <span>{{ relatedAlerts.length }}</span></div>
                            <div v-if="alertError" class="dt-empty dt-error-text">告警读取失败</div>
                            <div v-else-if="!relatedAlerts.length" class="dt-empty">当前窗口暂无关联告警</div>
                            <button v-for="alert in relatedAlerts.slice(0, 3)" :key="alert.id" class="dt-alert" @click="locateAlert(alert)"><i class="el-icon-warning"></i><span><strong>{{ alertLabel(alert) }}</strong><small>{{ formatTime(alert.alertTime) }} · {{ alert.status === 2 ? '已处理' : '待处理' }}</small></span><i class="el-icon-location"></i></button>
                            <router-link class="dt-alert-link" to="/alert">告警中心 <i class="el-icon-arrow-right"></i></router-link>
                            <p v-if="locatedAlert" class="dt-located" role="status">已定位告警 #{{ locatedAlert }} 的关联部件</p>
                        </aside>
                    </div>
                    <footer class="dt-bottom"><span><i class="el-icon-refresh"></i> {{ error ? '连接异常' : '每 10 秒同步' }} · {{ live ? '实时监控' : '历史记录' }}</span><span>模型与指标关联待现场标定</span></footer>
                </main>
            </el-container>`,
            data() {
                return { parts, metrics, devices: [], deviceId: null, history: [], alerts: [], historyIndex: 0,
                    partId: 'bearing', metricKey: 'vibration', live: true, loading: true, error: '', alertError: false,
                    sceneReady: false, sceneError: '', viewId: 'iso', now: Date.now(), locatedAlert: null,
                    options: { transparent: false, isolated: false, rotate: false, exploded: 0 },
                    views: [{ id: 'iso', name: '透视' }, { id: 'front', name: '正视' }, { id: 'side', name: '侧视' }, { id: 'top', name: '俯视' }] };
            },
            computed: {
                device() { return this.devices.find(row => row.id === this.deviceId); },
                selectedPart() { return parts.find(part => part.id === this.partId); },
                metric() { return metrics[this.metricKey]; },
                snapshot() { return this.history.length ? this.history[this.live ? this.history.length - 1 : Math.min(this.historyIndex, this.history.length - 1)] : null; },
                stale() { return !this.snapshot || (this.live && this.now - millis(this.snapshot.collectTime) > 90000); },
                warning() { return Object.keys(metrics).some(key => this.isExceeded(key)); },
                statusText() { return this.stale ? '数据已过期 / 无数据' : !this.live ? '历史快照' : this.warning ? '指标超限' : '指标正常'; },
                relatedAlerts() {
                    const keys = this.selectedPart.metrics;
                    return this.alerts.filter(row => Number(row.deviceId) === Number(this.deviceId) && keys.some(key => String(row.alertType).toLowerCase().includes(key)))
                        .sort((a, b) => millis(b.alertTime) - millis(a.alertTime));
                }
            },
            methods: {
                async request(url, signal) {
                    const response = await fetch(url, { signal, credentials: 'same-origin' });
                    if (!response.ok) throw new Error('HTTP ' + response.status);
                    return response.json();
                },
                async refresh() {
                    if (this._busy || this._disposed) return;
                    this._busy = true;
                    this._controller = new AbortController();
                    const timeout = setTimeout(() => this._controller && this._controller.abort(), 10000);
                    try {
                        const rows = await this.request('/api/device/list', this._controller.signal);
                        if (!Array.isArray(rows)) throw new Error('Invalid devices');
                        this.devices = rows.filter(row => /离心泵|centrifugal pump/i.test(row.deviceType || ''));
                        if (!this.device || !this.deviceId) {
                            this.deviceId = this.devices.length ? this.devices[0].id : null;
                            this.history = [];
                        }
                        this.error = '';
                        if (this.deviceId && this.live) await this.loadHistory();
                        try {
                            const alarms = await this.request('/api/alert/list?limit=10', this._controller.signal);
                            if (!Array.isArray(alarms)) throw new Error('Invalid alerts');
                            this.alerts = alarms; this.alertError = false;
                        } catch (error) { if (!this._disposed) this.alertError = true; }
                    } catch (error) { if (!this._disposed) this.error = '设备数据同步失败，保留最近记录'; }
                    finally { clearTimeout(timeout); this._busy = false; this.loading = false; this.syncVisuals(); }
                },
                async loadHistory() {
                    const id = this.deviceId, epoch = (this._epoch || 0) + 1;
                    this._epoch = epoch;
                    const end = Date.now();
                    const params = new URLSearchParams({ deviceId: id, startTime: sqlTime(end - 3600000), endTime: sqlTime(end + 1000) });
                    const rows = await this.request('/api/device/data/range?' + params, this._controller && this._controller.signal);
                    if (this._disposed || id !== this.deviceId || epoch !== this._epoch) return;
                    if (!Array.isArray(rows)) throw new Error('Invalid telemetry');
                    this.history = rows.filter(row => Number(row.deviceId) === Number(id) && Number.isFinite(millis(row.collectTime)))
                        .sort((a, b) => millis(a.collectTime) - millis(b.collectTime));
                    this.historyIndex = this.history.length - 1;
                    this.now = Date.now(); this.error = ''; this.syncVisuals();
                },
                async selectDevice(id) {
                    if (id === this.deviceId) return;
                    this.deviceId = id; this.history = []; this.live = true; this.locatedAlert = null;
                    this.loading = true; this.syncVisuals();
                    try { await this.loadHistory(); } catch (error) { if (!this._disposed) this.error = '采集记录读取失败'; }
                    finally { this.loading = false; }
                },
                selectPart(id) {
                    this.partId = id;
                    if (this.selectedPart.metrics.length && !this.selectedPart.metrics.includes(this.metricKey)) this.metricKey = this.selectedPart.metrics[0];
                    if (this._scene) this._scene.select(id);
                    this.updateChart();
                },
                selectMetric(key) { this.metricKey = key; this.updateChart(); },
                valueFor(key) { const value = this.snapshot && this.snapshot[key]; return numeric(value) ? Number(value).toFixed(1) : '—'; },
                isExceeded(key) { const value = this.snapshot && this.snapshot[key]; return numeric(value) && (Number(value) < metrics[key].min || Number(value) > metrics[key].max); },
                metricPercent(key) { const value = this.snapshot && this.snapshot[key]; return numeric(value) ? Math.max(0, Math.min(100, Number(value) / (metrics[key].max * 1.2) * 100)) : 0; },
                partState(id) {
                    const keys = parts.find(part => part.id === id).metrics;
                    if (this.stale || !keys.length) return 'muted';
                    if (keys.some(key => this.isExceeded(key))) return 'alert';
                    return keys.every(key => numeric(this.snapshot[key])) ? 'normal' : 'muted';
                },
                formatTime(value) { return value && Number.isFinite(millis(value)) ? new Date(value).toLocaleTimeString('zh-CN', { hour12: false }) : '—'; },
                setView(id) { this.viewId = id; if (this._scene) this._scene.view(id); },
                zoom(factor) { if (this._scene) this._scene.zoom(factor); },
                resetView() { this.options = { transparent: false, isolated: false, rotate: false, exploded: 0 }; this.setView('iso'); this.updateSceneOptions(); },
                updateSceneOptions() { if (this._scene) this._scene.setOptions(this.options); },
                syncVisuals() {
                    if (this._disposed) return;
                    if (this._scene) this._scene.setStatus(Object.fromEntries(parts.map(part => [part.id, this.partState(part.id)])));
                    this.updateChart();
                },
                updateChart() {
                    if (!this._chart || this._disposed) return;
                    const key = this.metricKey, metric = metrics[key];
                    this._chart.setOption({ animation: false, grid: { left: 44, right: 22, top: 18, bottom: 25 },
                        tooltip: { trigger: 'axis', confine: true },
                        xAxis: { type: 'time', axisLine: { lineStyle: { color: '#cbd5d9' } }, axisLabel: { color: '#7d8c94', fontSize: 10, formatter: value => this.formatTime(value).slice(0, 5) }, splitLine: { show: false } },
                        yAxis: { type: 'value', min: Math.min(0, metric.min), axisLabel: { color: '#7d8c94', fontSize: 10 }, splitLine: { lineStyle: { color: '#edf0f2' } } },
                        series: [{ type: 'line', name: metric.name + ' (' + metric.unit + ')', symbolSize: 4, showSymbol: false, connectNulls: false,
                            data: this.history.map(row => [millis(row.collectTime), numeric(row[key]) ? Number(row[key]) : null]),
                            lineStyle: { color: '#147e85', width: 2 }, itemStyle: { color: '#147e85' }, areaStyle: { color: 'rgba(20,126,133,0.07)' },
                            markLine: { symbol: 'none', silent: true, label: { show: false }, lineStyle: { color: '#d6a655', type: 'dashed' }, data: [{ yAxis: metric.max }, ...(!this.live && this.snapshot ? [{ xAxis: millis(this.snapshot.collectTime), lineStyle: { color: '#b34e3d', type: 'solid' } }] : [])] } }]
                    }, true);
                },
                enterHistory() { if (!this.history.length) return; this.live = false; this.historyIndex = this.history.length - 1; this.syncVisuals(); },
                scrub(index) { this.live = false; this.historyIndex = index; this.syncVisuals(); },
                async goLive() { this.live = true; this.now = Date.now(); await this.refresh(); this.syncVisuals(); },
                alertLabel(alert) { const key = Object.keys(metrics).find(key => String(alert.alertType).includes(key)); return (key ? metrics[key].name : alert.alertType) + '异常'; },
                locateAlert(alert) {
                    const key = Object.keys(metrics).find(key => String(alert.alertType).includes(key));
                    const match = parts.find(part => part.metrics.includes(key));
                    if (match) { this.selectPart(match.id); this.selectMetric(key); }
                    this.locatedAlert = alert.id;
                    const time = millis(alert.alertTime);
                    if (this.history.length && time >= millis(this.history[0].collectTime) && time <= millis(this.history[this.history.length - 1].collectTime)) {
                        let best = 0;
                        this.history.forEach((row, index) => { if (Math.abs(millis(row.collectTime) - time) < Math.abs(millis(this.history[best].collectTime) - time)) best = index; });
                        this.scrub(best);
                    }
                }
            },
            async mounted() {
                this._disposed = false;
                this.refresh();
                this._poll = setInterval(() => this.refresh(), 10000);
                this._clock = setInterval(() => { this.now = Date.now(); if (this._scene) this._scene.setStatus(Object.fromEntries(parts.map(part => [part.id, this.partState(part.id)]))); }, 1000);
                this._chart = window.echarts.init(this.$refs.chart);
                this._resize = new ResizeObserver(() => this._chart && this._chart.resize());
                this._resize.observe(this.$refs.chart);
                this.updateChart();
                try {
                    const module = await import('/js/twin-scene.js');
                    if (this._disposed) return;
                    this._scene = module.createPumpScene(this.$refs.scene, id => this.selectPart(id), message => { this.sceneError = message; });
                    this.sceneReady = true; this.syncVisuals();
                } catch (error) { if (!this._disposed) this.sceneError = '三维视图不可用，监测数据仍可查看。请检查浏览器 WebGL 支持。'; }
            },
            beforeDestroy() {
                this._disposed = true; this._epoch = (this._epoch || 0) + 1;
                clearInterval(this._poll); clearInterval(this._clock);
                if (this._controller) this._controller.abort();
                if (this._scene) this._scene.dispose();
                if (this._resize) this._resize.disconnect();
                if (this._chart) this._chart.dispose();
            }
        };
    };
})();
