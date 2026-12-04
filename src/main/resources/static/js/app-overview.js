        const Dashboard = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main>
                            <div class="dashboard-shell">
                                <section class="dashboard-hero">
                                    <div class="dashboard-hero-copy">
                                        <div class="dashboard-eyebrow">Factory Overview</div>
                                        <div class="page-title dashboard-title">
                                            <i class="el-icon-menu"></i>
                                            <span>系统仪表盘</span>
                                        </div>
                                        <div class="dashboard-subtitle">
                                            聚合设备运行、异常告警与处理效率等核心信息，帮助值班人员在一个页面里快速完成判断、筛查与跟进。
                                        </div>
                                        <div class="dashboard-meta">
                                            <div class="dashboard-meta-chip">
                                                <i class="el-icon-service"></i>
                                                <span>{{ currentUserName }} / {{ currentRoleLabel }}</span>
                                            </div>
                                            <div class="dashboard-meta-chip">
                                                <i class="el-icon-success"></i>
                                                <span>正常率 {{ deviceHealthRate }}%</span>
                                            </div>
                                            <div class="dashboard-meta-chip">
                                                <i class="el-icon-warning"></i>
                                                <span>待处理告警 {{ unhandledAlerts }} 条</span>
                                            </div>
                                        </div>
                                    </div>
                                    <div class="dashboard-summary">
                                        <div class="dashboard-summary-card" v-for="item in dashboardSummaryCards" :key="item.label">
                                            <div class="dashboard-summary-label">{{ item.label }}</div>
                                            <div class="dashboard-summary-value">{{ item.value }}</div>
                                            <div class="dashboard-summary-note">{{ item.note }}</div>
                                        </div>
                                    </div>
                                </section>

                                <section class="dashboard-kpi-grid">
                                    <div class="stat-card dashboard-kpi-card" v-for="item in dashboardStats" :key="item.label">
                                        <div class="dashboard-kpi-top">
                                            <div class="dashboard-kpi-icon">
                                                <i :class="item.icon"></i>
                                            </div>
                                            <div class="dashboard-kpi-badge">{{ item.badge }}</div>
                                        </div>
                                        <div class="stat-label">{{ item.label }}</div>
                                        <div class="stat-number">
                                            <span>{{ item.value }}</span>
                                            <span class="dashboard-kpi-unit" v-if="item.unit">{{ item.unit }}</span>
                                        </div>
                                        <div class="dashboard-kpi-note">{{ item.note }}</div>
                                    </div>
                                </section>

                                <section class="dashboard-section-grid">
                                    <el-card shadow="hover" class="dashboard-panel">
                                        <template slot="header">
                                            <div class="dashboard-panel-title">
                                                <div>
                                                    <div class="dashboard-panel-heading">近期异常趋势</div>
                                                    <div class="dashboard-panel-subtitle">观察异常波动与处理数量的变化，快速识别异常抬头时段。</div>
                                                </div>
                                                <div class="dashboard-panel-tag">Trend</div>
                                            </div>
                                        </template>
                                        <div id="trendChart" class="chart-container"></div>
                                    </el-card>
                                    <el-card shadow="hover" class="dashboard-panel">
                                        <template slot="header">
                                            <div class="dashboard-panel-title">
                                                <div>
                                                    <div class="dashboard-panel-heading">告警类型统计</div>
                                                    <div class="dashboard-panel-subtitle">按异常来源查看构成占比，方便聚焦重点风险类别。</div>
                                                </div>
                                                <div class="dashboard-panel-tag">Alert Mix</div>
                                            </div>
                                        </template>
                                        <div id="alertChart" class="chart-container"></div>
                                    </el-card>
                                </section>

                                <section>
                                    <el-card shadow="hover" class="dashboard-panel dashboard-map-panel">
                                        <template slot="header">
                                            <div class="dashboard-panel-title">
                                                <div>
                                                    <div class="dashboard-panel-heading">车间设备状态</div>
                                                    <div class="dashboard-panel-subtitle">结合设备状态分布与空间位置，快速锁定异常区域与停机点位。</div>
                                                </div>
                                                <div class="dashboard-panel-actions">
                                                    <button type="button" class="dashboard-panel-link" @click="navigateToDeviceStatus">
                                                        <i class="el-icon-monitor"></i>
                                                        <span>进入设备监控</span>
                                                    </button>
                                                    <div class="dashboard-panel-tag">Workshop Map</div>
                                                </div>
                                            </div>
                                        </template>
                                        <div class="dashboard-status-row">
                                            <div class="dashboard-status-chip normal">
                                                <span>正常运行</span>
                                                <strong>{{ workshopNormalCount }}</strong>
                                            </div>
                                            <div class="dashboard-status-chip minor">
                                                <span>轻微异常</span>
                                                <strong>{{ minorDeviceCount }}</strong>
                                            </div>
                                            <div class="dashboard-status-chip major">
                                                <span>严重异常</span>
                                                <strong>{{ majorDeviceCount }}</strong>
                                            </div>
                                            <div class="dashboard-status-chip stop">
                                                <span>停机设备</span>
                                                <strong>{{ stopDeviceCount }}</strong>
                                            </div>
                                        </div>
                                        <div id="workshopMap" class="workshop-map"></div>
                                    </el-card>
                                </section>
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
                        deviceCount: 100,
                        normalCount: 85,
                        abnormalCount: 15,
                        unhandledAlerts: 8,
                        oee: 85.5,
                        uptimeRate: 92.3,
                        passRate: 96.8,
                        avgFixTime: 25,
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
                },
            computed: {
                currentUserName() {
                    return sessionStorage.getItem('username') || '当前用户';
                },
                currentRoleLabel() {
                    const roleMap = {
                        '1': '系统管理员',
                        '2': '生产班组长',
                        '3': '运维人员',
                        '4': '一线操作工',
                        admin: '系统管理员',
                        ADMIN: '系统管理员',
                        leader: '生产班组长',
                        LEADER: '生产班组长',
                        maintenance: '运维人员',
                        MAINTENANCE: '运维人员',
                        operator: '一线操作工',
                        OPERATOR: '一线操作工'
                    };
                    return roleMap[sessionStorage.getItem('role')] || '平台用户';
                },
                deviceHealthRate() {
                    if (!this.deviceCount) {
                        return '0.0';
                    }
                    return ((this.normalCount / this.deviceCount) * 100).toFixed(1);
                },
                workshopNormalCount() {
                    return this.workshopStatusSummary.normal;
                },
                minorDeviceCount() {
                    return this.workshopStatusSummary.minor;
                },
                majorDeviceCount() {
                    return this.workshopStatusSummary.major;
                },
                stopDeviceCount() {
                    return this.workshopStatusSummary.stop;
                },
                dashboardSummaryCards() {
                    return [
                        {
                            label: '设备健康率',
                            value: this.deviceHealthRate + '%',
                            note: '当前在线设备中，保持正常运行的设备占比。'
                        },
                        {
                            label: '设备综合效率',
                            value: this.oee + '%',
                            note: '综合可用率、性能与质量指标的整体表现。'
                        },
                        {
                            label: '平均处置时长',
                            value: this.avgFixTime + ' 分钟',
                            note: '从发现异常到完成处置的平均响应时间。'
                        }
                    ];
                },
                dashboardStats() {
                    return [
                        {
                            label: '设备总数',
                            value: this.deviceCount,
                            unit: '台',
                            badge: 'Assets',
                            icon: 'el-icon-goods',
                            note: '纳入监测范围的设备资产总量。'
                        },
                        {
                            label: '正常设备',
                            value: this.normalCount,
                            unit: '台',
                            badge: 'Stable',
                            icon: 'el-icon-success',
                            note: '当前运行状态稳定、无明显风险提示。'
                        },
                        {
                            label: '异常设备',
                            value: this.abnormalCount,
                            unit: '台',
                            badge: 'Risk',
                            icon: 'el-icon-warning',
                            note: '需要进一步核查或安排处理的设备数量。'
                        },
                        {
                            label: '未处理告警',
                            value: this.unhandledAlerts,
                            unit: '条',
                            badge: 'Pending',
                            icon: 'el-icon-bell',
                            note: '仍待确认、派发或闭环的异常告警。'
                        },
                        {
                            label: '设备综合效率',
                            value: this.oee,
                            unit: '%',
                            badge: 'OEE',
                            icon: 'el-icon-star-on',
                            note: '从生产效率角度衡量设备综合表现。'
                        },
                        {
                            label: '设备开机率',
                            value: this.uptimeRate,
                            unit: '%',
                            badge: 'Uptime',
                            icon: 'el-icon-view',
                            note: '设备处于开机可用状态的时间占比。'
                        },
                        {
                            label: '产品合格率',
                            value: this.passRate,
                            unit: '%',
                            badge: 'Quality',
                            icon: 'el-icon-document',
                            note: '当前统计周期内产出质量水平。'
                        },
                        {
                            label: '故障处理时长',
                            value: this.avgFixTime,
                            unit: '分钟',
                            badge: 'Response',
                            icon: 'el-icon-time',
                            note: '故障闭环所需平均时间，越低越好。'
                        }
                    ];
                }
            },
            methods: {
                navigateToDeviceStatus() {
                    this.$router.push('/device-status');
                },
                loadProductionMetrics() {
                    this.$http.get('/api/production/metrics/all')
                        .then(response => {
                            const metrics = response.data;
                            if (metrics.oee) this.oee = metrics.oee;
                            if (metrics.uptimeRate) this.uptimeRate = metrics.uptimeRate;
                            if (metrics.passRate) this.passRate = metrics.passRate;
                            if (metrics.avgFaultHandlingTime) this.avgFixTime = metrics.avgFaultHandlingTime;
                            if (metrics.alertCount) this.unhandledAlerts = metrics.alertCount;
                        })
                        .catch(error => {
                            console.error('加载生产指标失败:', error);
                        });
                },
                loadDeviceStatus() {
                    this.$http.get('/api/device/list')
                        .then(response => {
                            const devices = response.data;
                            this.deviceCount = devices.length;
                            this.normalCount = devices.filter(d => d.status === 1).length;
                            this.abnormalCount = devices.filter(d => d.status === 2).length;
                        })
                        .catch(error => {
                            console.error('加载设备状态失败:', error);
                        });
                },
                initCharts() {
                    if (typeof echarts === 'undefined') {
                        console.error('ECharts未加载，无法初始化图表');
                        return;
                    }
                    
                    // 检查图表容器元素是否存在
                    const trendChartEl = document.getElementById('trendChart');
                    const alertChartEl = document.getElementById('alertChart');
                    
                    if (!trendChartEl || !alertChartEl) {
                        console.error('图表容器元素不存在，无法初始化图表');
                        return;
                    }
                    
                    // 近期异常趋势图表
                    this.trendChart = echarts.init(trendChartEl);
                    const trendOption = {
                        tooltip: {
                            trigger: 'axis',
                            axisPointer: {
                                type: 'cross',
                                lineStyle: {
                                    color: '#999'
                                }
                            },
                            formatter: function(params) {
                                const month = params[0].name;
                                const anomalyCount = params[0].value;
                                const handledCount = params[1].value;
                                const yoyChange = ((anomalyCount - 10) / 10 * 100).toFixed(1);
                                return `
                                    <div style="padding: 8px;">
                                        <div style="font-weight: bold; margin-bottom: 4px;">2025年${month}</div>
                                        <div style="margin: 4px 0;">异常数量: <span style="color: #5B7CFF;">${anomalyCount} 次</span></div>
                                        <div style="margin: 4px 0;">已处理数量: <span style="color: #34C759;">${handledCount} 次</span></div>
                                        <div style="margin: 4px 0;">同比变化: <span style="color: ${yoyChange >= 0 ? '#FF7A70' : '#34C759'};">${yoyChange}%</span></div>
                                    </div>
                                `;
                            }
                        },
                        legend: {
                            data: ['异常数量', '已处理异常数'],
                            right: '10%',
                            top: '0%',
                            textStyle: {
                                color: '#666'
                            }
                        },
                        grid: {
                            left: '3%',
                            right: '4%',
                            bottom: '3%',
                            containLabel: true
                        },
                        xAxis: {
                            type: 'category',
                            data: ['1月', '2月', '3月', '4月', '5月', '6月'],
                            axisLine: {
                                lineStyle: {
                                    color: '#e8e8e8'
                                }
                            },
                            axisLabel: {
                                color: '#666',
                                formatter: '{value}'
                            },
                            axisTick: {
                                show: false
                            }
                        },
                        yAxis: {
                            type: 'value',
                            name: '异常数量/次',
                            nameTextStyle: {
                                color: '#666',
                                fontSize: 12
                            },
                            axisLine: {
                                show: false
                            },
                            axisLabel: {
                                color: '#666',
                                formatter: '{value}'
                            },
                            splitLine: {
                                lineStyle: {
                                    color: '#f0f0f0',
                                    type: 'dashed'
                                }
                            },
                            min: 0,
                            max: 20,
                            interval: 5
                        },
                        series: [
                            {
                                name: '异常数量',
                                data: [12, 19, 15, 17, 14, 16],
                                type: 'line',
                                smooth: true,
                                symbol: 'circle',
                                symbolSize: 8,
                                itemStyle: {
                                    color: '#5B7CFF',
                                    shadowColor: 'rgba(91, 124, 255, 0.35)',
                                    shadowBlur: 14
                                },
                                areaStyle: {
                                    color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                                        {
                                            offset: 0,
                                            color: 'rgba(91, 124, 255, 0.34)'
                                        },
                                        {
                                            offset: 1,
                                            color: 'rgba(91, 124, 255, 0.04)'
                                        }
                                    ])
                                },
                                lineStyle: {
                                    width: 3,
                                    color: '#5B7CFF'
                                },
                                emphasis: {
                                    itemStyle: {
                                        symbolSize: 12,
                                        color: '#5B7CFF',
                                        shadowColor: 'rgba(91, 124, 255, 0.5)',
                                        shadowBlur: 18
                                    }
                                },
                                label: {
                                    show: true,
                                    position: 'top',
                                    color: '#5B7CFF',
                                    fontSize: 12
                                }
                            },
                            {
                                name: '已处理异常数',
                                data: [10, 16, 12, 14, 11, 13],
                                type: 'line',
                                smooth: true,
                                symbol: 'circle',
                                symbolSize: 6,
                                itemStyle: {
                                    color: '#7AD9A0'
                                },
                                lineStyle: {
                                    width: 2,
                                    color: '#7AD9A0',
                                    type: 'dashed'
                                },
                                emphasis: {
                                    itemStyle: {
                                        symbolSize: 10,
                                        color: '#7AD9A0'
                                    }
                                }
                            }
                        ]
                    };
                    this.trendChart.setOption(trendOption);

                    // 告警类型统计图表
                    this.alertChart = echarts.init(alertChartEl);
                    const alertOption = {
                        title: {
                            text: '告警类型统计',
                            left: 'center',
                            textStyle: {
                                fontSize: 14,
                                fontWeight: 'normal'
                            }
                        },
                        tooltip: {
                            trigger: 'item',
                            formatter: '{b}: {c} ({d}%)'
                        },
                        legend: {
                            orient: 'vertical',
                            left: 'left',
                            bottom: 10,
                            textStyle: {
                                color: '#666'
                            }
                        },
                        series: [{
                            type: 'pie',
                            radius: ['40%', '70%'],
                            avoidLabelOverlap: false,
                            itemStyle: {
                                borderRadius: 8,
                                borderColor: '#fff',
                                borderWidth: 2
                            },
                            label: {
                                show: false,
                                position: 'center'
                            },
                            emphasis: {
                                label: {
                                    show: true,
                                    fontSize: '16',
                                    fontWeight: 'bold'
                                },
                                itemStyle: {
                                    shadowBlur: 10,
                                    shadowOffsetX: 0,
                                    shadowColor: 'rgba(0, 0, 0, 0.5)'
                                }
                            },
                            labelLine: {
                                show: false
                            },
                            data: [
                                {value: 30, name: '温度异常', itemStyle: {color: '#FF8A80'}},
                                {value: 25, name: '振动异常', itemStyle: {color: '#FFC46B'}},
                                {value: 20, name: '压力异常', itemStyle: {color: '#6FA5FF'}},
                                {value: 15, name: '湿度异常', itemStyle: {color: '#7AD9A0'}},
                                {value: 10, name: '其他异常', itemStyle: {color: '#B084FF'}}
                            ]
                        }]
                    };
                    this.alertChart.setOption(alertOption);

                    // 响应式调整
                    window.addEventListener('resize', this.handleResize);
                },
                initWorkshopMap() {
                    const workshopMapEl = document.getElementById('workshopMap');
                    if (!workshopMapEl) {
                        console.error('车间地图容器元素不存在');
                        return;
                    }
                    
                    if (typeof echarts === 'undefined') {
                        console.error('ECharts未加载，无法初始化车间设备状态图表');
                        return;
                    }
                    
                    // 设备数据
                    const devices = [
                        { id: 1, name: '设备1', status: 'normal', x: 140, y: 135, runtime: '120小时', temperature: '35°C', vibration: '0.5mm/s' },
                        { id: 2, name: '设备2', status: 'normal', x: 260, y: 135, runtime: '98小时', temperature: '32°C', vibration: '0.4mm/s' },
                        { id: 3, name: '设备3', status: 'minor', x: 380, y: 135, runtime: '75小时', temperature: '45°C', vibration: '1.2mm/s' },
                        { id: 4, name: '设备4', status: 'major', x: 500, y: 135, runtime: '45小时', temperature: '60°C', vibration: '2.5mm/s' },
                        { id: 5, name: '设备5', status: 'stop', x: 620, y: 135, runtime: '0小时', temperature: '25°C', vibration: '0mm/s' },
                        { id: 6, name: '设备6', status: 'normal', x: 140, y: 255, runtime: '110小时', temperature: '33°C', vibration: '0.6mm/s' },
                        { id: 7, name: '设备7', status: 'normal', x: 260, y: 255, runtime: '85小时', temperature: '34°C', vibration: '0.5mm/s' },
                        { id: 8, name: '设备8', status: 'normal', x: 380, y: 255, runtime: '92小时', temperature: '36°C', vibration: '0.4mm/s' },
                        { id: 9, name: '设备9', status: 'minor', x: 500, y: 255, runtime: '68小时', temperature: '42°C', vibration: '1.0mm/s' },
                        { id: 10, name: '设备10', status: 'normal', x: 620, y: 255, runtime: '105小时', temperature: '31°C', vibration: '0.3mm/s' }
                    ];

                    this.workshopStatusSummary = devices.reduce((summary, device) => {
                        if (summary[device.status] !== undefined) {
                            summary[device.status] += 1;
                        }
                        return summary;
                    }, {
                        normal: 0,
                        minor: 0,
                        major: 0,
                        stop: 0
                    });
                    
                    // 状态配置
                    const statusConfig = {
                        normal: { color: '#7AD9A0', borderColor: '#34C759', name: '正常运行' },
                        minor: { color: '#FFC46B', borderColor: '#FF9F0A', name: '轻微异常' },
                        major: { color: '#FF8A80', borderColor: '#FF5F57', name: '严重异常' },
                        stop: { color: '#B6BED1', borderColor: '#8C96AA', name: '停机' }
                    };
                    
                    // 准备ECharts数据
                    const seriesData = devices.map(device => {
                        const config = statusConfig[device.status];
                        return {
                            value: [device.x, device.y],
                            name: device.name,
                            itemStyle: {
                                color: config.color,
                                borderColor: config.borderColor,
                                borderWidth: 2
                            },
                            symbolSize: 60,
                            deviceInfo: {
                                id: device.id,
                                name: device.name,
                                status: config.name,
                                runtime: device.runtime,
                                temperature: device.temperature,
                                vibration: device.vibration
                            }
                        };
                    });
                    
                    // 初始化ECharts实例
                    const workshopChart = echarts.init(workshopMapEl);
                    
                    // 配置选项
                    const option = {
                        tooltip: {
                            trigger: 'item',
                            formatter: function(params) {
                                const deviceInfo = params.data.deviceInfo;
                                return `
                                    <div style="padding: 10px;">
                                        <div style="font-weight: bold; margin-bottom: 5px;">${deviceInfo.name}</div>
                                        <div>状态: ${deviceInfo.status}</div>
                                        <div>运行时长: ${deviceInfo.runtime}</div>
                                        <div>温度: ${deviceInfo.temperature}</div>
                                        <div>振动: ${deviceInfo.vibration}</div>
                                    </div>
                                `;
                            }
                        },
                        legend: {
                            data: ['正常运行', '轻微异常', '严重异常', '停机'],
                            bottom: 20,
                            left: 'center',
                            selectedMode: 'multiple',
                            formatter: function(name) {
                                return name;
                            }
                        },
                        grid: {
                            left: '5%',
                            right: '5%',
                            top: '5%',
                            bottom: '15%',
                            containLabel: true
                        },
                        xAxis: {
                            type: 'value',
                            min: 0,
                            max: 800,
                            show: false
                        },
                        yAxis: {
                            type: 'value',
                            min: 0,
                            max: 400,
                            show: false
                        },
                        series: [
                            {
                                name: '正常运行',
                                type: 'scatter',
                                data: seriesData.filter(item => item.itemStyle.color === '#7AD9A0'),
                                symbol: 'rect',
                                symbolSize: 60,
                                itemStyle: {
                                    color: '#7AD9A0',
                                    borderColor: '#34C759',
                                    borderWidth: 2,
                                    borderRadius: 14,
                                    shadowBlur: 12,
                                    shadowColor: 'rgba(52, 199, 89, 0.22)'
                                },
                                label: {
                                    show: true,
                                    position: 'inside',
                                    color: 'white',
                                    fontWeight: 'bold',
                                    formatter: function(params) {
                                        return params.data.name;
                                    }
                                }
                            },
                            {
                                name: '轻微异常',
                                type: 'scatter',
                                data: seriesData.filter(item => item.itemStyle.color === '#FFC46B'),
                                symbol: 'rect',
                                symbolSize: 60,
                                itemStyle: {
                                    color: '#FFC46B',
                                    borderColor: '#FF9F0A',
                                    borderWidth: 2,
                                    borderRadius: 14,
                                    shadowBlur: 12,
                                    shadowColor: 'rgba(255, 159, 10, 0.22)'
                                },
                                label: {
                                    show: true,
                                    position: 'inside',
                                    color: 'white',
                                    fontWeight: 'bold',
                                    formatter: function(params) {
                                        return params.data.name;
                                    }
                                }
                            },
                            {
                                name: '严重异常',
                                type: 'scatter',
                                data: seriesData.filter(item => item.itemStyle.color === '#FF8A80'),
                                symbol: 'rect',
                                symbolSize: 60,
                                itemStyle: {
                                    color: '#FF8A80',
                                    borderColor: '#FF5F57',
                                    borderWidth: 2,
                                    borderRadius: 14,
                                    shadowBlur: 12,
                                    shadowColor: 'rgba(255, 95, 87, 0.22)'
                                },
                                label: {
                                    show: true,
                                    position: 'inside',
                                    color: 'white',
                                    fontWeight: 'bold',
                                    formatter: function(params) {
                                        return params.data.name;
                                    }
                                }
                            },
                            {
                                name: '停机',
                                type: 'scatter',
                                data: seriesData.filter(item => item.itemStyle.color === '#B6BED1'),
                                symbol: 'rect',
                                symbolSize: 60,
                                itemStyle: {
                                    color: '#B6BED1',
                                    borderColor: '#8C96AA',
                                    borderWidth: 2,
                                    borderRadius: 14,
                                    shadowBlur: 12,
                                    shadowColor: 'rgba(140, 150, 170, 0.22)'
                                },
                                label: {
                                    show: true,
                                    position: 'inside',
                                    color: 'white',
                                    fontWeight: 'bold',
                                    formatter: function(params) {
                                        return params.data.name;
                                    }
                                }
                            }
                        ],
                        dataZoom: [
                            {
                                type: 'inside',
                                start: 0,
                                end: 100
                            },
                            {
                                type: 'slider',
                                bottom: 50,
                                start: 0,
                                end: 100
                            }
                        ],
                        toolbox: {
                            feature: {
                                dataZoom: {
                                    yAxisIndex: 'none'
                                },
                                restore: {}
                            }
                        }
                    };
                    
                    // 设置配置
                    workshopChart.setOption(option);
                    
                    // 点击事件 - 显示设备详情
                    workshopChart.on('click', (params) => {
                        const deviceInfo = params.data.deviceInfo;
                        this.$alert(`
                            <div style="padding: 10px;">
                                <h3 style="margin-bottom: 15px;">设备详情</h3>
                                <p><strong>设备编号:</strong> ${deviceInfo.id}</p>
                                <p><strong>设备名称:</strong> ${deviceInfo.name}</p>
                                <p><strong>设备状态:</strong> ${deviceInfo.status}</p>
                                <p><strong>运行时长:</strong> ${deviceInfo.runtime}</p>
                                <p><strong>当前温度:</strong> ${deviceInfo.temperature}</p>
                                <p><strong>振动值:</strong> ${deviceInfo.vibration}</p>
                            </div>
                        `, deviceInfo.name, {
                            dangerouslyUseHTMLString: true,
                            confirmButtonText: '确定'
                        });
                    });
                    
                    // 响应式调整
                    window.addEventListener('resize', () => {
                        workshopChart.resize();
                    });
                    
                    // 保存图表实例
                    this.workshopChart = workshopChart;
                },
                handleResize() {
                    if (this.trendChart) {
                        this.trendChart.resize();
                    }
                    if (this.alertChart) {
                        this.alertChart.resize();
                    }
                    if (this.workshopChart) {
                        this.workshopChart.resize();
                    }
                }
            },
            mounted() {
                this.loadProductionMetrics();
                this.loadDeviceStatus();
                this.initCharts();
                this.initWorkshopMap();
            },
            beforeDestroy() {
                window.removeEventListener('resize', this.handleResize);
                if (this.trendChart) {
                    this.trendChart.dispose();
                }
                if (this.alertChart) {
                    this.alertChart.dispose();
                }
                if (this.workshopChart) {
                    this.workshopChart.dispose();
                }
            }
        };
        
        // 时序数据异常检测组件
        const TimeSeries = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main>
                            <div class="page-title">
                                <i class="el-icon-date"></i>
                                <span>时序数据异常检测</span>
                            </div>

                            <el-alert
                                title="这个页面现在同时承担两件事：上半区做当前样本检测，下半区直接查看该设备的历史异常，不再把“检测”和“查询”拆成两张皮。"
                                type="success"
                                :closable="false"
                                show-icon
                                style="margin-bottom: 20px;">
                            </el-alert>
                            
                            <el-card shadow="hover" style="margin-bottom: 20px;">
                                <template slot="header">
                                    <div style="font-weight: 600;">检测输入</div>
                                </template>
                                <el-alert
                                    title="这里不是模糊检索，而是对一条设备实时样本做异常检测。先选择设备，再点击“带入最近数据”或“填入演示异常值”，就能直接使用。"
                                    type="info"
                                    :closable="false"
                                    show-icon
                                    style="margin-bottom: 16px;">
                                </el-alert>
                                <el-form :model="formData" label-width="120px" :rules="formRules" ref="formData">
                                    <el-form-item label="设备ID" prop="deviceId">
                                        <el-select
                                            v-model="formData.deviceId"
                                            filterable
                                            placeholder="请选择设备"
                                            style="width: 100%;"
                                            @change="handleDeviceChange">
                                            <el-option
                                                v-for="device in devices"
                                                :key="device.id"
                                                :label="device.deviceCode + ' - ' + device.deviceName"
                                                :value="device.id">
                                            </el-option>
                                        </el-select>
                                        <div v-if="selectedDevice" style="margin-top: 8px; color: #606266; line-height: 1.8;">
                                            当前设备: {{ selectedDevice.deviceCode }} / {{ selectedDevice.deviceName }} / {{ selectedDevice.deviceType || '未设置类型' }}
                                        </div>
                                        <div v-else-if="!deviceLoading && !devices.length" style="margin-top: 8px;">
                                            <el-alert
                                                title="暂未加载到设备列表，请点击右侧按钮重试。"
                                                type="warning"
                                                :closable="false"
                                                show-icon>
                                            </el-alert>
                                            <el-button size="mini" style="margin-top: 8px;" @click="loadDevices(true)">重新加载设备</el-button>
                                        </div>
                                    </el-form-item>
                                    <el-form-item label="温度" prop="temperature">
                                        <el-input-number v-model="formData.temperature" :precision="1" :step="0.5" :min="-50" :max="200" controls-position="right" style="width: 100%;"></el-input-number>
                                    </el-form-item>
                                    <el-form-item label="振动" prop="vibration">
                                        <el-input-number v-model="formData.vibration" :precision="1" :step="0.1" :min="0" :max="50" controls-position="right" style="width: 100%;"></el-input-number>
                                    </el-form-item>
                                    <el-form-item label="压力" prop="pressure">
                                        <el-input-number v-model="formData.pressure" :precision="1" :step="0.1" :min="0" :max="50" controls-position="right" style="width: 100%;"></el-input-number>
                                    </el-form-item>
                                    <el-form-item label="湿度" prop="humidity">
                                        <el-input-number v-model="formData.humidity" :precision="1" :step="1" :min="0" :max="100" controls-position="right" style="width: 100%;"></el-input-number>
                                    </el-form-item>
                                    <el-form-item label="推荐范围">
                                        <el-row :gutter="12">
                                            <el-col :span="6" v-for="item in thresholdHints" :key="item.label">
                                                <div style="padding: 12px 14px; border-radius: 10px; background: #f7fbff; border: 1px solid #e1ecff; color: #303133;">
                                                    <div style="font-size: 13px; color: #909399; margin-bottom: 6px;">{{ item.label }}</div>
                                                    <div style="font-weight: 600;">{{ item.range }}</div>
                                                </div>
                                            </el-col>
                                        </el-row>
                                    </el-form-item>
                                    <el-form-item label="快捷操作">
                                        <el-button size="medium" @click="fillLatestData" :disabled="!formData.deviceId" :loading="prefillLoading">带入最近数据</el-button>
                                        <el-button size="medium" @click="fillDemoNormal" :disabled="!formData.deviceId">填入演示正常值</el-button>
                                        <el-button size="medium" type="warning" plain @click="fillDemoAnomaly" :disabled="!formData.deviceId">填入演示异常值</el-button>
                                    </el-form-item>
                                    <el-form-item>
                                        <el-button type="primary" size="medium" @click="detectAnomaly" :loading="loading">检测异常</el-button>
                                        <el-button type="success" size="medium" @click="dynamicThresholdDetection" :loading="loading">动态阈值检测</el-button>
                                        <el-button size="medium" @click="resetForm">重置</el-button>
                                    </el-form-item>
                                </el-form>
                            </el-card>
                            
                            <el-card shadow="hover" v-if="result">
                                <template slot="header">
                                    <div style="font-weight: 600;">检测结果</div>
                                </template>
                                <el-descriptions :column="2" border>
                                    <el-descriptions-item label="检测状态">
                                        <el-tag :type="result.code === 1 ? 'danger' : 'success'" size="large">
                                            {{ result.msg }}
                                        </el-tag>
                                    </el-descriptions-item>
                                    <el-descriptions-item label="检测模式">
                                        <span style="font-weight: 500;">{{ resultModeText }}</span>
                                    </el-descriptions-item>
                                    <el-descriptions-item label="设备">
                                        <span style="font-weight: 500;">{{ resultData.deviceCode }} / {{ resultData.deviceName }}</span>
                                    </el-descriptions-item>
                                    <el-descriptions-item label="采样时间">
                                        <span style="font-weight: 500;">{{ resultData.collectTime || '-' }}</span>
                                    </el-descriptions-item>
                                    <el-descriptions-item label="历史参考">
                                        <span style="font-weight: 500;">{{ historyHint }}</span>
                                    </el-descriptions-item>
                                    <el-descriptions-item label="异常指标">
                                        <span style="font-weight: 500;">{{ abnormalMetricText }}</span>
                                    </el-descriptions-item>
                                </el-descriptions>
                                <el-alert
                                    :title="resultData.suggestion || '检测完成'"
                                    :type="result.code === 1 ? 'warning' : 'success'"
                                    :closable="false"
                                    show-icon
                                    style="margin-top: 16px;">
                                </el-alert>
                                <el-table :data="resultMetrics" style="width: 100%; margin-top: 16px;">
                                    <el-table-column prop="label" label="指标" width="100"></el-table-column>
                                    <el-table-column prop="value" label="当前值" width="120"></el-table-column>
                                    <el-table-column prop="thresholdText" label="判定范围" min-width="180"></el-table-column>
                                    <el-table-column label="结果" width="120">
                                        <template slot-scope="scope">
                                            <el-tag :type="scope.row.abnormal ? 'danger' : 'success'">
                                                {{ scope.row.abnormal ? '异常' : '正常' }}
                                            </el-tag>
                                        </template>
                                    </el-table-column>
                                    <el-table-column prop="reason" label="说明" min-width="240"></el-table-column>
                                </el-table>
                            </el-card>
                            
                            <el-card shadow="hover" v-if="showChart">
                                <template slot="header">
                                    <div style="font-weight: 600;">数据趋势</div>
                                </template>
                                <div id="dataChart" style="width: 100%; height: 400px;"></div>
                            </el-card>

                            <el-card shadow="hover" style="margin-top: 20px;">
                                <template slot="header">
                                    <div style="font-weight: 600;">历史异常查询</div>
                                </template>

                                <el-form :inline="true" label-width="90px" style="margin-bottom: 12px;">
                                    <el-form-item label="时间范围">
                                        <el-date-picker
                                            v-model="historyFilters.range"
                                            type="datetimerange"
                                            range-separator="至"
                                            start-placeholder="开始时间"
                                            end-placeholder="结束时间"
                                            value-format="yyyy-MM-dd HH:mm:ss"
                                            style="width: 420px;">
                                        </el-date-picker>
                                    </el-form-item>
                                    <el-form-item>
                                        <el-button type="primary" @click="loadHistoryAnomalies(true)" :loading="historyLoading" :disabled="!formData.deviceId">查询历史异常</el-button>
                                        <el-button @click="useRecent24Hours" :disabled="!formData.deviceId">最近24小时</el-button>
                                        <el-button @click="useRecent7Days" :disabled="!formData.deviceId">最近7天</el-button>
                                    </el-form-item>
                                </el-form>

                                <el-row :gutter="12" style="margin-bottom: 16px;">
                                    <el-col :span="6">
                                        <div style="padding: 14px 16px; border-radius: 12px; background: #f8fbff; border: 1px solid #e6efff;">
                                            <div style="font-size: 13px; color: #909399;">异常总数</div>
                                            <div style="margin-top: 8px; font-size: 28px; font-weight: 700; color: #165DFF;">{{ historySummary.total }}</div>
                                        </div>
                                    </el-col>
                                    <el-col :span="6">
                                        <div style="padding: 14px 16px; border-radius: 12px; background: #fffaf0; border: 1px solid #ffe7ba;">
                                            <div style="font-size: 13px; color: #909399;">最近一次异常</div>
                                            <div style="margin-top: 8px; font-size: 15px; font-weight: 600; color: #d46b08;">{{ historySummary.latestTime }}</div>
                                        </div>
                                    </el-col>
                                    <el-col :span="6">
                                        <div style="padding: 14px 16px; border-radius: 12px; background: #fff7f7; border: 1px solid #ffd6d6;">
                                            <div style="font-size: 13px; color: #909399;">最高频异常</div>
                                            <div style="margin-top: 8px; font-size: 15px; font-weight: 600; color: #cf1322;">{{ historySummary.topType }}</div>
                                        </div>
                                    </el-col>
                                    <el-col :span="6">
                                        <div style="padding: 14px 16px; border-radius: 12px; background: #f6ffed; border: 1px solid #d9f7be;">
                                            <div style="font-size: 13px; color: #909399;">状态概览</div>
                                            <div style="margin-top: 8px; font-size: 15px; font-weight: 600; color: #389e0d;">未处理 {{ historySummary.pending }} / 已处理 {{ historySummary.handled }}</div>
                                        </div>
                                    </el-col>
                                </el-row>

                                <el-table :data="historyRows" style="width: 100%;" v-loading="historyLoading" empty-text="当前时间范围内没有查到异常记录">
                                    <el-table-column prop="anomalyTime" label="异常时间" min-width="170"></el-table-column>
                                    <el-table-column prop="anomalyType" label="异常类型" width="120">
                                        <template slot-scope="scope">
                                            <el-tag type="danger">{{ anomalyTypeText(scope.row.anomalyType) }}</el-tag>
                                        </template>
                                    </el-table-column>
                                    <el-table-column prop="anomalyValue" label="异常值" width="100"></el-table-column>
                                    <el-table-column prop="normalRange" label="正常范围" width="120"></el-table-column>
                                    <el-table-column prop="status" label="处理状态" width="120">
                                        <template slot-scope="scope">
                                            <el-tag :type="anomalyStatusTag(scope.row.status)">{{ anomalyStatusText(scope.row.status) }}</el-tag>
                                        </template>
                                    </el-table-column>
                                    <el-table-column prop="description" label="说明" min-width="260"></el-table-column>
                                </el-table>
                            </el-card>
                        </el-main>
                    </el-container>
                </el-container>
            `,
            components: {
                Sidebar
            },
            data() {
                return {
                    devices: [],
                    selectedDevice: null,
                    formData: {
                        deviceId: '',
                        temperature: null,
                        vibration: null,
                        pressure: null,
                        humidity: null
                    },
                    formRules: {
                        deviceId: [
                            { required: true, message: '请选择设备', trigger: 'change' }
                        ],
                        temperature: [
                            { required: true, message: '请输入温度值', trigger: 'change' },
                            { type: 'number', message: '请输入有效数字', trigger: 'change' }
                        ],
                        vibration: [
                            { required: true, message: '请输入振动值', trigger: 'change' },
                            { type: 'number', message: '请输入有效数字', trigger: 'change' }
                        ],
                        pressure: [
                            { required: true, message: '请输入压力值', trigger: 'change' },
                            { type: 'number', message: '请输入有效数字', trigger: 'change' }
                        ],
                        humidity: [
                            { required: true, message: '请输入湿度值', trigger: 'change' },
                            { type: 'number', message: '请输入有效数字', trigger: 'change' }
                        ]
                    },
                    thresholdHints: [
                        { label: '温度', range: '20 ~ 80' },
                        { label: '振动', range: '0 ~ 5' },
                        { label: '压力', range: '1 ~ 10' },
                        { label: '湿度', range: '20 ~ 80' }
                    ],
                    result: null,
                    showChart: false,
                    loading: false,
                    deviceLoading: false,
                    prefillLoading: false,
                    historyLoading: false,
                    dataChart: null,
                    trendRows: [],
                    deviceLoadAttempts: 0,
                    historyFilters: {
                        range: []
                    },
                    historyRows: []
                };
            },
            computed: {
                resultData() {
                    return this.result && this.result.data ? this.result.data : {};
                },
                resultMetrics() {
                    return this.resultData.metricResults || [];
                },
                abnormalMetricText() {
                    const metrics = this.resultData.abnormalMetrics || [];
                    return metrics.length ? metrics.join('、') : '无';
                },
                resultModeText() {
                    return this.resultData.mode === 'dynamic' ? '动态阈值检测' : '静态阈值检测';
                },
                historyHint() {
                    if (this.resultData.mode !== 'dynamic') {
                        return '静态阈值';
                    }
                    const count = this.resultData.historyCount || 0;
                    return count ? '最近 ' + count + ' 条历史数据' : '暂无历史数据，已用静态阈值兜底';
                },
                historySummary() {
                    const rows = this.historyRows || [];
                    const latest = rows.length ? rows[0].anomalyTime : '-';
                    const pending = rows.filter(item => Number(item.status) === 0).length;
                    const handled = rows.filter(item => Number(item.status) === 1 || Number(item.status) === 2).length;
                    const typeCounter = {};
                    rows.forEach(item => {
                        const key = this.anomalyTypeText(item.anomalyType);
                        typeCounter[key] = (typeCounter[key] || 0) + 1;
                    });
                    let topType = '无';
                    let topCount = 0;
                    Object.keys(typeCounter).forEach(key => {
                        if (typeCounter[key] > topCount) {
                            topType = key + '（' + typeCounter[key] + '次）';
                            topCount = typeCounter[key];
                        }
                    });
                    return {
                        total: rows.length,
                        latestTime: latest || '-',
                        topType: topType,
                        pending: pending,
                        handled: handled
                    };
                }
            },
            methods: {
                normalizeDeviceRows(response) {
                    const data = typeof CodexApi !== 'undefined' && CodexApi.body
                        ? CodexApi.body(response)
                        : (response && (response.body || response.data));
                    if (Array.isArray(data)) {
                        return data;
                    }
                    if (data && Array.isArray(data.list)) {
                        return data.list;
                    }
                    return [];
                },
                loadDevices(showMessage) {
                    this.deviceLoading = true;
                    this.$http.get('/api/device/list')
                        .then(response => {
                            this.devices = this.normalizeDeviceRows(response);
                            if (!this.devices.length && this.deviceLoadAttempts < 2) {
                                this.deviceLoadAttempts += 1;
                                setTimeout(() => this.loadDevices(false), 400);
                                return;
                            }
                            if (showMessage) {
                                this.$message[this.devices.length ? 'success' : 'warning'](this.devices.length ? '设备列表已刷新' : '当前没有可用设备');
                            }
                        })
                        .catch(error => {
                            console.error('加载设备失败:', error);
                            if (showMessage !== false) {
                                this.$message.error('设备列表加载失败');
                            }
                        })
                        .finally(() => {
                            this.deviceLoading = false;
                        });
                },
                handleDeviceChange(value) {
                    let selected = null;
                    for (let i = 0; i < this.devices.length; i++) {
                        if (this.devices[i].id === value) {
                            selected = this.devices[i];
                            break;
                        }
                    }
                    this.selectedDevice = selected;
                    this.result = null;
                    this.showChart = false;
                    this.trendRows = [];
                    this.historyRows = [];
                    if (value) {
                        this.useRecent24Hours();
                        this.fetchTrendData();
                        this.loadHistoryAnomalies(false);
                    }
                },
                fillLatestData() {
                    if (!this.formData.deviceId) {
                        this.$message.warning('请先选择设备');
                        return;
                    }
                    this.prefillLoading = true;
                    this.$http.get('/api/device/data/latest/' + this.formData.deviceId)
                        .then(response => {
                            const row = typeof CodexApi !== 'undefined' && CodexApi.body
                                ? CodexApi.body(response)
                                : (response && (response.body || response.data));
                            if (!row) {
                                this.fillDemoNormal();
                                this.$message.info('该设备暂无历史数据，已带入一组演示正常值');
                                return;
                            }
                            this.formData.temperature = this.safeNumber(row.temperature);
                            this.formData.vibration = this.safeNumber(row.vibration);
                            this.formData.pressure = this.safeNumber(row.pressure);
                            this.formData.humidity = this.safeNumber(row.humidity);
                            this.$message.success('已带入最近一条设备数据');
                        })
                        .catch(error => {
                            console.error('带入最近数据失败:', error);
                            this.$message.error('带入最近数据失败');
                        })
                        .finally(() => {
                            this.prefillLoading = false;
                        });
                },
                fillDemoNormal() {
                    this.formData.temperature = 55;
                    this.formData.vibration = 2.2;
                    this.formData.pressure = 5.6;
                    this.formData.humidity = 46;
                },
                fillDemoAnomaly() {
                    this.formData.temperature = 92;
                    this.formData.vibration = 6.4;
                    this.formData.pressure = 12.5;
                    this.formData.humidity = 88;
                },
                detectAnomaly() {
                    this.submitDetection('/api/time-series-anomaly/detect', '静态阈值检测完成');
                },
                dynamicThresholdDetection() {
                    this.submitDetection('/api/time-series-anomaly/dynamic-threshold', '动态阈值检测完成');
                },
                submitDetection(url, successMessage) {
                    this.$refs.formData.validate((valid) => {
                        if (valid) {
                            this.loading = true;
                            const payload = {
                                deviceId: this.formData.deviceId,
                                temperature: this.formData.temperature,
                                vibration: this.formData.vibration,
                                pressure: this.formData.pressure,
                                humidity: this.formData.humidity
                            };
                            this.$http.post(url, payload)
                                .then(response => {
                                    this.result = typeof CodexApi !== 'undefined' && CodexApi.body
                                        ? CodexApi.body(response)
                                        : (response && (response.body || response.data));
                                    if (!this.result || typeof this.result.code === 'undefined') {
                                        throw new Error('检测接口返回了空结果');
                                    }
                                    this.$message.success(successMessage);
                                    this.fetchTrendData();
                                    this.loadHistoryAnomalies(false);
                                    if (this.result.code === 1) {
                                        this.addToAlertCenter(this.resultData.mode === 'dynamic' ? '动态阈值异常' : '时序数据异常', this.formData.deviceId);
                                    }
                                })
                                .catch(error => {
                                    const data = typeof CodexApi !== 'undefined' && CodexApi.body
                                        ? CodexApi.body(error)
                                        : ((error && (error.body || error.data)) || {});
                                    this.$message.error(data.message || data.msg || error.message || '检测失败，请重试');
                                    console.error('检测失败:', error);
                                })
                                .finally(() => {
                                    this.loading = false;
                                });
                        }
                    });
                },
                addToAlertCenter(anomalyType, deviceId) {
                    this.$message.info('异常已写入告警中心');
                },
                fetchTrendData() {
                    this.$http.get('/api/device/data/' + this.formData.deviceId)
                        .then(response => {
                            const rows = typeof CodexApi !== 'undefined' && CodexApi.body
                                ? (CodexApi.body(response) || [])
                                : ((response && (response.body || response.data)) || []);
                            this.trendRows = rows.slice(0, 10).reverse();
                            this.updateChart();
                        })
                        .catch(error => {
                            console.error('加载趋势数据失败:', error);
                            this.trendRows = [];
                            this.updateChart();
                        });
                },
                useRecent24Hours() {
                    this.historyFilters.range = this.buildRecentRange(1);
                },
                useRecent7Days() {
                    this.historyFilters.range = this.buildRecentRange(7);
                },
                buildRecentRange(days) {
                    const end = new Date();
                    const start = new Date(end.getTime() - days * 24 * 60 * 60 * 1000);
                    return [this.formatDateTime(start), this.formatDateTime(end)];
                },
                loadHistoryAnomalies(showMessage) {
                    if (!this.formData.deviceId) {
                        if (showMessage) this.$message.warning('请先选择设备');
                        return;
                    }
                    if (!this.historyFilters.range || this.historyFilters.range.length !== 2) {
                        this.useRecent24Hours();
                    }
                    this.historyLoading = true;
                    this.$http.get('/api/anomaly/analysis/device/timeRange', {
                        params: {
                            deviceId: this.formData.deviceId,
                            startTime: this.historyFilters.range[0],
                            endTime: this.historyFilters.range[1]
                        }
                    })
                        .then(response => {
                            const data = typeof CodexApi !== 'undefined' && CodexApi.body
                                ? CodexApi.body(response)
                                : (response.body || response.data || []);
                            this.historyRows = Array.isArray(data) ? data : [];
                            if (showMessage) {
                                this.$message.success('已查询到 ' + this.historyRows.length + ' 条异常记录');
                            }
                        })
                        .catch(error => {
                            console.error('加载历史异常失败:', error);
                            if (showMessage !== false) {
                                this.$message.error('历史异常查询失败');
                            }
                        })
                        .finally(() => {
                            this.historyLoading = false;
                        });
                },
                resetForm() {
                    this.$refs.formData.resetFields();
                    this.selectedDevice = null;
                    this.result = null;
                    this.showChart = false;
                    this.trendRows = [];
                    this.historyRows = [];
                    this.useRecent24Hours();
                    if (this.dataChart) {
                        this.dataChart.dispose();
                        this.dataChart = null;
                    }
                },
                updateChart() {
                    this.showChart = true;
                    this.$nextTick(() => {
                        this.initChart();
                    });
                },
                initChart() {
                    if (typeof echarts === 'undefined') {
                        console.error('ECharts未加载，无法初始化图表');
                        return;
                    }
                    
                    const chartEl = document.getElementById('dataChart');
                    if (!chartEl) {
                        console.error('图表容器元素不存在，无法初始化图表');
                        return;
                    }
                    
                    if (this.dataChart) {
                        this.dataChart.dispose();
                    }
                    
                    this.dataChart = echarts.init(chartEl);
                    const rows = this.trendRows && this.trendRows.length ? this.trendRows : [{
                        collectTime: '当前',
                        temperature: this.formData.temperature,
                        vibration: this.formData.vibration,
                        pressure: this.formData.pressure,
                        humidity: this.formData.humidity
                    }];
                    const timeData = rows.map(item => this.formatTrendLabel(item.collectTime));
                    const temperatureData = rows.map(item => this.safeNumber(item.temperature));
                    const vibrationData = rows.map(item => this.safeNumber(item.vibration));
                    const pressureData = rows.map(item => this.safeNumber(item.pressure));
                    const humidityData = rows.map(item => this.safeNumber(item.humidity));
                    
                    const option = {
                        title: {
                            text: '设备数据趋势',
                            left: 'center',
                            textStyle: {
                                fontSize: 14,
                                fontWeight: 'normal'
                            }
                        },
                        tooltip: {
                            trigger: 'axis',
                            axisPointer: {
                                type: 'cross'
                            }
                        },
                        legend: {
                            data: ['温度', '振动', '压力', '湿度'],
                            bottom: 0,
                            textStyle: {
                                color: '#666'
                            }
                        },
                        grid: {
                            left: '3%',
                            right: '4%',
                            bottom: '15%',
                            containLabel: true
                        },
                        xAxis: {
                            type: 'category',
                            data: timeData,
                            axisLine: {
                                lineStyle: {
                                    color: '#e8e8e8'
                                }
                            },
                            axisLabel: {
                                color: '#666'
                            }
                        },
                        yAxis: {
                            type: 'value',
                            name: '数值',
                            axisLine: {
                                show: false
                            },
                            axisLabel: {
                                color: '#666'
                            },
                            splitLine: {
                                lineStyle: {
                                    color: '#f0f0f0'
                                }
                            }
                        },
                        series: [
                            {
                                name: '温度',
                                type: 'line',
                                data: temperatureData,
                                smooth: true,
                                symbol: 'circle',
                                symbolSize: 6,
                                itemStyle: {
                                    color: '#165DFF'
                                },
                                lineStyle: {
                                    width: 2
                                }
                            },
                            {
                                name: '振动',
                                type: 'line',
                                data: vibrationData,
                                smooth: true,
                                symbol: 'circle',
                                symbolSize: 6,
                                itemStyle: {
                                    color: '#52C41A'
                                },
                                lineStyle: {
                                    width: 2
                                }
                            },
                            {
                                name: '压力',
                                type: 'line',
                                data: pressureData,
                                smooth: true,
                                itemStyle: {
                                    color: '#FAAD14'
                                },
                                lineStyle: {
                                    width: 2
                                }
                            },
                            {
                                name: '湿度',
                                type: 'line',
                                data: humidityData,
                                smooth: true,
                                itemStyle: {
                                    color: '#722ED1'
                                },
                                lineStyle: {
                                    width: 2
                                }
                            }
                        ]
                    };
                    
                    this.dataChart.setOption(option);
                    
                    // 响应式调整
                    window.addEventListener('resize', this.handleResize);
                },
                handleResize() {
                    if (this.dataChart) {
                        this.dataChart.resize();
                    }
                },
                safeNumber(value) {
                    return typeof value === 'number' ? value : Number(value || 0);
                },
                formatTrendLabel(value) {
                    if (!value) {
                        return '当前';
                    }
                    const text = String(value);
                    return text.length > 16 ? text.slice(11, 16) : text;
                },
                formatDateTime(date) {
                    const year = date.getFullYear();
                    const month = String(date.getMonth() + 1).padStart(2, '0');
                    const day = String(date.getDate()).padStart(2, '0');
                    const hour = String(date.getHours()).padStart(2, '0');
                    const minute = String(date.getMinutes()).padStart(2, '0');
                    const second = String(date.getSeconds()).padStart(2, '0');
                    return year + '-' + month + '-' + day + ' ' + hour + ':' + minute + ':' + second;
                },
                anomalyTypeText(type) {
                    const map = {
                        temperature: '温度',
                        vibration: '振动',
                        pressure: '压力',
                        humidity: '湿度',
                        current: '电流',
                        voltage: '电压'
                    };
                    return map[type] || type || '未知';
                },
                anomalyStatusText(status) {
                    const code = Number(status);
                    if (code === 1) return '处理中';
                    if (code === 2) return '已处理';
                    return '未处理';
                },
                anomalyStatusTag(status) {
                    const code = Number(status);
                    if (code === 1) return 'warning';
                    if (code === 2) return 'success';
                    return 'danger';
                }
            },
            created() {
                this.useRecent24Hours();
                this.loadDevices(false);
            },
            mounted() {
                if (!this.devices.length) {
                    this.loadDevices(false);
                }
            },
            beforeDestroy() {
                window.removeEventListener('resize', this.handleResize);
                if (this.dataChart) {
                    this.dataChart.dispose();
                }
            }
        };
        
        // 图像异常检测组件
        const Image = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main>
                            <div class="page-title">
                                <i class="el-icon-picture"></i>
                                <span>图像异常检测</span>
                            </div>
                            
                            <el-card shadow="hover" class="image-panel-card image-upload-card">
                                <template slot="header">
                                    <div class="image-panel-header">
                                        <div>
                                            <div class="title">Image Upload Console</div>
                                            <div class="subtitle">上传现场图像并绑定设备，让知识图谱进入图像诊断主链</div>
                                        </div>
                                        <div class="image-panel-badge">上传与预处理</div>
                                    </div>
                                </template>
                                <el-form label-width="120px" class="image-panel-form">
                                    <el-form-item label="关联设备">
                                        <el-select v-model="uploadForm.deviceCode" filterable placeholder="请选择设备" style="width: 360px;" :disabled="uploading">
                                            <el-option
                                                v-for="device in devices"
                                                :key="device.deviceCode"
                                                :label="device.deviceCode + ' - ' + device.deviceName"
                                                :value="device.deviceCode">
                                            </el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="现场备注">
                                        <el-input v-model="uploadForm.remark" placeholder="可选，如：泵体表面疑似裂纹，伴随轻微渗漏" :disabled="uploading"></el-input>
                                    </el-form-item>
                                </el-form>
                                <el-upload
                                    class="upload-demo"
                                    :action="uploadUrl"
                                    name="file"
                                    :data="uploadForm"
                                    :on-success="handleSuccess"
                                    :on-error="handleError"
                                    :before-upload="beforeUpload"
                                    :auto-upload="true"
                                    :show-file-list="false"
                                    :on-progress="handleProgress"
                                    :disabled="uploading"
                                >
                                    <el-button size="large" type="primary" class="image-panel-button" :loading="uploading" :disabled="uploading">
                                        <i class="el-icon-upload" v-if="!uploading"></i>
                                        {{ uploading ? '图像上传中，请稍候...' : '点击上传图像' }}
                                    </el-button>
                                    <div slot="tip" class="el-upload__tip">
                                        请上传JPG或PNG格式的图像文件，大小不超过10MB
                                    </div>
                                </el-upload>
                                <div v-if="uploading || uploadStatusText" class="image-upload-status">
                                    <div><strong>上传状态：</strong>{{ uploadStatusText || '图片已接收，正在进行异常检测，请勿重复上传。' }}</div>
                                    <div v-if="currentUploadName" style="margin-top: 4px;"><strong>当前文件：</strong>{{ currentUploadName }}</div>
                                </div>
                                <el-progress v-if="uploadProgress > 0 && uploadProgress < 100" :percentage="uploadProgress" style="margin-top: 20px;"></el-progress>
                            </el-card>

                            <el-card shadow="hover" class="image-panel-card image-model-card">
                                <template slot="header">
                                    <div class="image-panel-header">
                                        <div>
                                            <div class="title">PatchCore 零件外观质检</div>
                                            <div class="subtitle">MVTec AD metal_nut · 正常样本建库 · 异常判断与热力图</div>
                                        </div>
                                        <div class="image-panel-badge">独立模型实验</div>
                                    </div>
                                </template>
                                <el-alert title="此模型仅评估金属螺母表面外观，不诊断关联设备运行故障；异常分数不是概率。" type="info" :closable="false" show-icon></el-alert>
                                <el-upload
                                    style="margin-top: 18px;"
                                    action="/api/patchcore-demo/detect"
                                    name="file"
                                    accept=".jpg,.jpeg,.png"
                                    :before-upload="beforePatchcoreUpload"
                                    :on-success="handlePatchcoreSuccess"
                                    :on-error="handlePatchcoreError"
                                    :show-file-list="false"
                                    :disabled="patchcoreUploading">
                                    <el-button type="primary" class="image-panel-button" :loading="patchcoreUploading">{{ patchcoreUploading ? '模型检测中...' : '上传螺母图片并检测' }}</el-button>
                                    <div slot="tip" class="el-upload__tip">支持 JPG / PNG，最大 10 MB；无需选择设备。</div>
                                </el-upload>
                                <div v-if="patchcoreResult && patchcoreResult.data" style="margin-top: 20px;">
                                    <el-alert :title="patchcoreResult.msg" :type="patchcoreResult.data.isAnomaly ? 'warning' : 'success'" :closable="false" show-icon></el-alert>
                                    <div class="image-result-summary" style="margin-top: 18px;">
                                        <div class="image-summary-card"><div class="label">原始异常分数</div><div class="value">{{ Number(patchcoreResult.data.anomalyScore).toFixed(4) }}</div></div>
                                        <div class="image-summary-card"><div class="label">正常样本校准阈值</div><div class="value">{{ Number(patchcoreResult.data.threshold).toFixed(4) }}</div></div>
                                        <div class="image-summary-card wide"><div class="label">模型运行记录</div><div class="note">{{ patchcoreResult.data.runId }}</div></div>
                                    </div>
                                    <div class="image-model-compare">
                                        <div class="image-model-compare-item" v-if="patchcoreImageUrl"><div class="image-section-title">原图</div><img :src="patchcoreImageUrl" alt="上传的螺母图片" class="image-preview-image"></div>
                                        <div class="image-model-compare-item"><div class="image-section-title">异常热力图</div><img :src="'data:image/png;base64,' + patchcoreResult.data.overlayPngBase64" alt="PatchCore 异常热力图" class="image-preview-image"></div>
                                    </div>
                                    <div class="image-upload-status">热力图按单张图缩放，仅作位置提示；比较不同图片应看原始异常分数。</div>
                                </div>
                            </el-card>
                            
                            <el-card shadow="hover" class="image-panel-card image-preview-card" v-if="imageUrl">
                                <template slot="header">
                                    <div class="image-panel-header">
                                        <div>
                                            <div class="title">Visual Evidence Frame</div>
                                            <div class="subtitle">当前上传的设备照片；规则检测不提供缺陷定位框</div>
                                        </div>
                                        <div class="image-panel-badge">图像证据</div>
                                    </div>
                                </template>
                                <div style="text-align: center; margin-bottom: 20px; position: relative; display: inline-block;">
                                    <div class="image-preview-frame">
                                        <img :src="imageUrl" ref="imageRef" class="image-preview-image">
                                    </div>
                                </div>
                            </el-card>
                            
                            <el-card shadow="hover" class="image-panel-card image-result-card" v-if="result">
                                <template slot="header">
                                    <div class="image-panel-header">
                                        <div>
                                            <div class="title">Detection Result Matrix</div>
                                            <div class="subtitle">融合传统 CV、知识图谱与增强诊断的图像异常检测结果</div>
                                        </div>
                                        <div class="image-panel-badge">诊断输出</div>
                                    </div>
                                </template>
                                <div class="image-result-summary">
                                    <div class="image-summary-card">
                                        <div class="label">Detection Status</div>
                                        <div class="note" style="margin-top: 12px;">
                                            <el-tag :type="result.code === 1 ? 'danger' : 'success'" size="large">
                                                {{ result.msg }}
                                            </el-tag>
                                        </div>
                                    </div>
                                    <div class="image-summary-card" v-if="result.data && result.data.anomalyType">
                                        <div class="label">Anomaly Type</div>
                                        <div class="value" style="font-size: 22px;">{{ result.data.anomalyType }}</div>
                                    </div>
                                    <div class="image-summary-card" v-if="result.data && result.data.confidence">
                                        <div class="label">Confidence</div>
                                        <div class="value">{{ (result.data.confidence * 100).toFixed(2) }}%</div>
                                    </div>
                                    <div class="image-summary-card" v-if="result.data && result.data.alertLevel">
                                        <div class="label">Alert Level</div>
                                        <div class="note" style="margin-top: 12px;">
                                            <el-tag :type="alertLevelType(result.data.alertLevel)">
                                                {{ result.data.alertLevel }}
                                            </el-tag>
                                        </div>
                                    </div>
                                    <div class="image-summary-card wide" v-if="result.data && result.data.deviceCode">
                                        <div class="label">Bound Device</div>
                                        <div class="value" style="font-size: 24px;">{{ result.data.deviceCode }}</div>
                                        <div class="note">{{ result.data.deviceName }}</div>
                                    </div>
                                </div>

                                <div v-if="result.data && result.data.metrics" style="margin-top: 20px;">
                                    <div class="image-section-title">图像指标</div>
                                    <el-row :gutter="12">
                                        <el-col :span="8" v-for="(value, key) in result.data.metrics" :key="key" style="margin-bottom: 12px;">
                                            <div class="image-metric-card">
                                                <div class="metric-label">{{ key }}</div>
                                                <div class="metric-value">{{ value }}</div>
                                            </div>
                                        </el-col>
                                    </el-row>
                                </div>

                                <div v-if="result.data && result.data.diagnosis" style="margin-top: 20px;">
                                    <div class="kg-panel">
                                        <div class="kg-header">
                                            <div>
                                                <div class="kg-title">Knowledge Graph Decision Engine</div>
                                                <div class="kg-subtitle">基于症状映射、故障节点关联和维护知识的智能诊断建议</div>
                                            </div>
                                            <div class="kg-strength">
                                                图谱命中：{{ graphStrengthText(result.data.diagnosis) }}
                                            </div>
                                        </div>

                                        <div class="kg-summary">
                                            <div class="kg-hero">
                                                <div class="kg-hero-label">PRIMARY FAULT NODE</div>
                                                <div class="kg-hero-value">{{ result.data.diagnosis.faultType || '未识别故障' }}</div>
                                                <div class="kg-hero-text">
                                                    <div><strong>可能原因：</strong>{{ result.data.diagnosis.possibleCauses || '暂无' }}</div>
                                                    <div style="margin-top: 8px;"><strong>建议操作：</strong>{{ result.data.diagnosis.suggestedActions || '暂无' }}</div>
                                                </div>
                                            </div>

                                            <div class="kg-side">
                                                <div class="kg-mini-card">
                                                    <div class="name">映射症状</div>
                                                    <div class="value">{{ result.data.diagnosis.matchedSymptomCount || (result.data.diagnosis.symptoms ? result.data.diagnosis.symptoms.length : 0) }} 项</div>
                                                </div>
                                                <div class="kg-mini-card">
                                                    <div class="name">重点核查</div>
                                                    <div class="value">{{ (result.data.diagnosis.inspectionItems && result.data.diagnosis.inspectionItems.length) ? result.data.diagnosis.inspectionItems.slice(0, 2).join(' / ') : '结合现场复核' }}</div>
                                                </div>
                                                <div class="kg-mini-card">
                                                    <div class="name">知识来源</div>
                                                    <div class="value">{{ result.data.diagnosis.knowledgeSource || '知识图谱推理引擎' }}</div>
                                                </div>
                                            </div>
                                        </div>

                                        <div class="kg-graph-block">
                                            <div class="kg-block-title">图谱关系网</div>
                                            <div class="kg-graph-shell">
                                                <div ref="diagnosisGraph" class="kg-graph-canvas"></div>
                                            </div>
                                            <div class="kg-legend-row">
                                                <div class="kg-legend-chip">
                                                    <span class="kg-legend-dot" style="background:#60a5fa;"></span>故障节点
                                                </div>
                                                <div class="kg-legend-chip">
                                                    <span class="kg-legend-dot" style="background:#34d399;"></span>设备节点
                                                </div>
                                                <div class="kg-legend-chip">
                                                    <span class="kg-legend-dot" style="background:#c084fc;"></span>症状节点
                                                </div>
                                                <div class="kg-legend-chip">
                                                    <span class="kg-legend-dot" style="background:#fbbf24;"></span>原因节点
                                                </div>
                                                <div class="kg-legend-chip">
                                                    <span class="kg-legend-dot" style="background:#fb7185;"></span>处置节点
                                                </div>
                                                <div class="kg-legend-chip">
                                                    <span class="kg-legend-dot" style="background:#22d3ee;"></span>检查节点
                                                </div>
                                            </div>
                                            <div class="kg-graph-caption">
                                                该关系网将当前图像证据映射到维修管理模块中的故障知识图谱，用网状结构展示症状、故障、原因与维修动作之间的关联。
                                            </div>
                                        </div>

                                        <div class="kg-grid">
                                            <div class="kg-block">
                                                <div class="kg-block-title">推理路径</div>
                                                <div class="kg-path" v-if="result.data.diagnosis.reasoningPath && result.data.diagnosis.reasoningPath.length">
                                                    <div class="kg-path-item" v-for="(item, index) in result.data.diagnosis.reasoningPath" :key="'path-' + index">
                                                        <div class="kg-path-stage">{{ item.stage }}</div>
                                                        <div class="kg-path-node">{{ item.node }}</div>
                                                        <div class="kg-path-note">{{ item.explanation }}</div>
                                                    </div>
                                                </div>
                                                <div v-else style="color: rgba(239, 246, 255, 0.76); line-height: 1.8;">
                                                    当前结果由异常类型和知识图谱规则联合生成，暂未返回完整推理链路。
                                                </div>
                                            </div>

                                            <div class="kg-block">
                                                <div class="kg-block-title">图谱证据</div>
                                                <div class="kg-chip-list" v-if="result.data.diagnosis.knowledgeEvidence && result.data.diagnosis.knowledgeEvidence.length">
                                                    <div class="kg-chip" v-for="(item, index) in result.data.diagnosis.knowledgeEvidence" :key="'evidence-' + index">{{ item }}</div>
                                                </div>
                                                <div v-else class="kg-chip-list">
                                                    <div class="kg-chip" v-for="(item, index) in (result.data.diagnosis.symptoms || [])" :key="'symptom-' + index">{{ item }}</div>
                                                    <div class="kg-chip" v-if="!result.data.diagnosis.symptoms || !result.data.diagnosis.symptoms.length">暂无症状映射</div>
                                                </div>
                                            </div>

                                            <div class="kg-block">
                                                <div class="kg-block-title">建议操作</div>
                                                <ul class="kg-action-list">
                                                    <li v-for="(item, index) in (result.data.diagnosis.suggestedActions ? result.data.diagnosis.suggestedActions.split('；') : [])" :key="'action-' + index">{{ item }}</li>
                                                    <li v-if="!result.data.diagnosis.suggestedActions">暂无建议</li>
                                                </ul>
                                            </div>

                                            <div class="kg-block">
                                                <div class="kg-block-title">重点检查项</div>
                                                <ul class="kg-check-list">
                                                    <li v-for="(item, index) in (result.data.diagnosis.inspectionItems || [])" :key="'inspection-' + index">{{ item }}</li>
                                                    <li v-if="!result.data.diagnosis.inspectionItems || !result.data.diagnosis.inspectionItems.length">建议结合振动、温升和润滑状态进行复核</li>
                                                </ul>
                                            </div>
                                        </div>
                                    </div>
                                </div>

                                <div v-if="result.data && result.data.enhancedDiagnosis" class="image-llm-panel">
                                    <div class="image-llm-header">
                                        <div>
                                            <div class="image-llm-title">大模型增强诊断</div>
                                        </div>
                                        <div class="image-llm-status">
                                            状态：
                                            <el-tag size="mini" :type="enhancedTagType(result.data.enhancedDiagnosis.status)">
                                                {{ enhancedStatusText(result.data.enhancedDiagnosis.status) }}
                                            </el-tag>
                                        </div>
                                    </div>

                                    <div class="image-result-summary" v-if="result.data.enhancedDiagnosis.sourceConfidences" style="margin-bottom: 18px;">
                                        <div class="image-summary-card" :class="confidenceCardClass(result.data.enhancedDiagnosis.sourceConfidences.cvConfidence)">
                                            <div class="label">传统CV置信度</div>
                                            <div class="value" style="font-size: 22px;">{{ formatConfidence(result.data.enhancedDiagnosis.sourceConfidences.cvConfidence) }}</div>
                                        </div>
                                        <div class="image-summary-card" :class="confidenceCardClass(result.data.enhancedDiagnosis.sourceConfidences.knowledgeGraphConfidence)">
                                            <div class="label">知识图谱置信度</div>
                                            <div class="value" style="font-size: 22px;">{{ formatConfidence(result.data.enhancedDiagnosis.sourceConfidences.knowledgeGraphConfidence) }}</div>
                                        </div>
                                    </div>

                                    <div class="image-llm-summary">
                                        <div class="image-llm-hero">
                                            <div class="image-llm-hero-label">Enhanced Conclusion</div>
                                            <div class="image-llm-hero-value">增强诊断结论</div>
                                            <div class="image-llm-hero-note">{{ result.data.enhancedDiagnosis.summary || '暂无增强结论' }}</div>
                                        </div>
                                        <div class="image-llm-brief">
                                            <div class="image-llm-brief-line">
                                                <div class="image-llm-brief-label">Validation</div>
                                                <div class="image-llm-brief-text">{{ result.data.enhancedDiagnosis.verification || '暂无验证信息' }}</div>
                                            </div>
                                            <div class="image-llm-brief-line" v-if="result.data.enhancedDiagnosis.partsTools && result.data.enhancedDiagnosis.partsTools.length">
                                                <div class="image-llm-brief-label">Quick Parts Snapshot</div>
                                                <div class="image-llm-brief-text">{{ result.data.enhancedDiagnosis.partsTools.slice(0, 2).join(' / ') }}</div>
                                            </div>
                                        </div>
                                    </div>

                                    <div class="image-llm-grid">
                                        <div class="image-llm-block">
                                            <div class="image-llm-block-title">详细维修步骤</div>
                                            <ul class="image-llm-list">
                                                <li v-for="(item, index) in result.data.enhancedDiagnosis.repairSteps" :key="'repair-' + index">{{ item }}</li>
                                                <li v-if="!result.data.enhancedDiagnosis.repairSteps || !result.data.enhancedDiagnosis.repairSteps.length">暂无</li>
                                            </ul>
                                        </div>
                                        <div class="image-llm-block">
                                            <div class="image-llm-block-title">安全注意事项</div>
                                            <ul class="image-llm-list">
                                                <li v-for="(item, index) in result.data.enhancedDiagnosis.safetyNotes" :key="'safe-' + index">{{ item }}</li>
                                                <li v-if="!result.data.enhancedDiagnosis.safetyNotes || !result.data.enhancedDiagnosis.safetyNotes.length">暂无</li>
                                            </ul>
                                        </div>
                                        <div class="image-llm-block">
                                            <div class="image-llm-block-title">补充检查项</div>
                                            <ul class="image-llm-list">
                                                <li v-for="(item, index) in result.data.enhancedDiagnosis.extraChecks" :key="'check-' + index">{{ item }}</li>
                                                <li v-if="!result.data.enhancedDiagnosis.extraChecks || !result.data.enhancedDiagnosis.extraChecks.length">暂无</li>
                                            </ul>
                                        </div>
                                        <div class="image-llm-block">
                                            <div class="image-llm-block-title">建议备件与工具</div>
                                            <ul class="image-llm-list">
                                                <li v-for="(item, index) in result.data.enhancedDiagnosis.partsTools" :key="'tool-' + index">{{ item }}</li>
                                                <li v-if="!result.data.enhancedDiagnosis.partsTools || !result.data.enhancedDiagnosis.partsTools.length">暂无</li>
                                            </ul>
                                        </div>
                                    </div>
                                </div>
                            </el-card>
                        </el-main>
                    </el-container>
                </el-container>
            `,
            components: {
                Sidebar
            },
            data() {
                return {
                    uploadUrl: '/api/image-anomaly/detect',
                    devices: [],
                    uploadForm: {
                        deviceCode: '',
                        remark: ''
                    },
                    imageUrl: '',
                    result: null,
                    uploading: false,
                    uploadStatusText: '',
                    currentUploadName: '',
                    uploadProgress: 0,
                    patchcoreResult: null,
                    patchcoreImageUrl: '',
                    patchcoreUploading: false
                };
            },
            methods: {
                loadDevices() {
                    this.$http.get('/api/device/list').then(response => {
                        const data = CodexApi.body(response);
                        this.devices = Array.isArray(data) ? data : ((data && data.list) || []);
                        if (!this.devices.length) {
                            console.warn('图像检测页设备列表为空，原始响应:', response);
                        }
                    }).catch(error => {
                        console.error('加载设备失败:', error);
                        this.$message.error('加载设备列表失败');
                    });
                },
                handleSuccess(response, file, fileList) {
                    this.result = response;
                    if (this.imageUrl) URL.revokeObjectURL(this.imageUrl);
                    this.imageUrl = URL.createObjectURL(file.raw);
                    this.uploading = false;
                    this.uploadProgress = 0;
                    this.uploadStatusText = '图像检测完成，结果已更新。';
                    this.currentUploadName = file && file.name ? file.name : this.currentUploadName;
                    this.$message.success('检测完成');
                    this.$nextTick(() => {
                        this.renderDiagnosisGraph();
                    });
                },
                beforePatchcoreUpload(file) {
                    if (this.patchcoreUploading) return false;
                    if ((file.type !== 'image/jpeg' && file.type !== 'image/png') || file.size > 10 * 1024 * 1024) {
                        this.$message.error('请选择不超过 10 MB 的 JPG/PNG 螺母图片');
                        return false;
                    }
                    this.patchcoreUploading = true;
                    this.patchcoreResult = null;
                    if (this.patchcoreImageUrl) URL.revokeObjectURL(this.patchcoreImageUrl);
                    this.patchcoreImageUrl = '';
                    return true;
                },
                handlePatchcoreSuccess(response, file) {
                    this.patchcoreUploading = false;
                    if (!response || !response.success || !response.data || !response.data.overlayPngBase64) {
                        this.$message.error((response && response.msg) || '模型未返回有效检测结果');
                        return;
                    }
                    this.patchcoreResult = response;
                    this.patchcoreImageUrl = URL.createObjectURL(file.raw);
                    this.$message.success(response.msg || '模型检测完成');
                },
                handlePatchcoreError(error) {
                    this.patchcoreUploading = false;
                    let message = '本地模型服务不可用，请检查 Python 推理服务';
                    if (error && error.message) {
                        try {
                            const parsed = JSON.parse(error.message);
                            message = parsed.msg || parsed.message || message;
                        } catch (ignored) {}
                    }
                    this.$message.error(message);
                },
                handleError(err, file, fileList) {
                    this.uploading = false;
                    this.uploadStatusText = '图像检测失败，请检查网络或稍后重试。';
                    this.currentUploadName = file && file.name ? file.name : this.currentUploadName;
                    this.$message.error('检测失败，请重试');
                    this.uploadProgress = 0;
                    console.error('检测失败:', err);
                },
                handleProgress(event, file, fileList) {
                    this.uploadProgress = Math.round((event.loaded / event.total) * 100);
                    this.uploadStatusText = this.uploadProgress >= 100
                        ? '图像上传完成，正在等待后端检测结果，请勿重复上传。'
                        : ('图像正在上传，当前进度 ' + this.uploadProgress + '%');
                    this.currentUploadName = file && file.name ? file.name : this.currentUploadName;
                },
                beforeUpload(file) {
                    if (this.uploading) {
                        this.$message.warning('当前图片仍在检测中，请等待结果返回后再上传。');
                        return false;
                    }
                    if (!this.uploadForm.deviceCode) {
                        this.$message.error('请先选择关联设备!');
                        return false;
                    }
                    const isJPG = file.type === 'image/jpeg' || file.type === 'image/png';
                    const isLt10M = file.size / 1024 / 1024 < 10;
                    
                    if (!isJPG) {
                        this.$message.error('只能上传JPG或PNG格式的图像!');
                        return false;
                    }
                    if (!isLt10M) {
                        this.$message.error('图像大小不能超过10MB!');
                        return false;
                    }
                    this.uploading = true;
                    this.disposeDiagnosisGraph();
                    this.result = null;
                    this.uploadProgress = 0;
                    this.currentUploadName = file && file.name ? file.name : '';
                    this.uploadStatusText = '图片已选择并开始上传，系统正在进行异常检测，请勿重复上传。';
                    this.$message.info('图片上传成功提交，正在检测，请稍候。');
                    return true;
                },
                alertLevelType(level) {
                    if (level === '高') return 'danger';
                    if (level === '中') return 'warning';
                    return 'info';
                },
                formatSymptoms(rows) {
                    if (!rows || !rows.length) return '暂无';
                    return rows.join('、');
                },
                graphStrengthText(diagnosis) {
                    if (!diagnosis) return '待生成';
                    const count = diagnosis.matchedSymptomCount || (diagnosis.symptoms ? diagnosis.symptoms.length : 0);
                    const source = diagnosis.knowledgeSource || '规则图谱';
                    return count + ' 症状节点 / ' + source;
                },
                splitKnowledgeText(value) {
                    if (!value) return [];
                    return String(value)
                        .split(/[；;。！？!?、,\n]+/)
                        .map(item => item.trim())
                        .filter(Boolean);
                },
                buildDiagnosisGraphData() {
                    const result = this.result && this.result.data;
                    const diagnosis = result && result.diagnosis;
                    if (!diagnosis) {
                        return { nodes: [], links: [] };
                    }

                    if (diagnosis.graphView && Array.isArray(diagnosis.graphView.nodes) && diagnosis.graphView.nodes.length) {
                        const graphNodes = diagnosis.graphView.nodes.map((node, index) => ({
                            id: node.id || ('graph-node-' + index),
                            name: node.name || '未命名节点',
                            category: Number.isFinite(Number(node.category)) ? Number(node.category) : 6,
                            symbolSize: Number(node.symbolSize) || (Number(node.category) === 0 ? 56 : 34),
                            description: node.description || ''
                        }));
                        const graphLinks = Array.isArray(diagnosis.graphView.links) ? diagnosis.graphView.links.map(link => ({
                            source: link.source,
                            target: link.target,
                            name: link.name || '关联'
                        })) : [];

                        const faultNode = graphNodes.find(node => node.category === 0);
                        const inspectionNodes = (diagnosis.inspectionItems || []).slice(0, 4).map((item, index) => ({
                            id: 'inspection:' + index + ':' + item,
                            name: item,
                            category: 5,
                            symbolSize: 30,
                            description: '图片诊断建议优先检查的部位或项目'
                        }));
                        const inspectionLinks = faultNode ? inspectionNodes.map(node => ({
                            source: faultNode.id,
                            target: node.id,
                            name: '重点检查'
                        })) : [];

                        return {
                            nodes: graphNodes.concat(inspectionNodes),
                            links: graphLinks.concat(inspectionLinks)
                        };
                    }

                    const nodeMap = new Map();
                    const links = [];
                    const addNode = (id, name, category, size, description) => {
                        if (!id || !name) return;
                        if (!nodeMap.has(id)) {
                            nodeMap.set(id, {
                                id: id,
                                name: name,
                                category: category,
                                symbolSize: size,
                                description: description || ''
                            });
                        }
                    };
                    const addLink = (source, target, name) => {
                        if (!source || !target) return;
                        links.push({ source: source, target: target, name: name || '关联' });
                    };

                    const deviceName = result.deviceName || result.deviceCode || '当前设备';
                    const deviceId = 'device:' + deviceName;
                    const faultName = diagnosis.faultType || '待识别故障';
                    const faultId = 'fault:' + faultName;

                    addNode(deviceId, deviceName, 1, 42, '当前上传图像绑定的设备');
                    addNode(faultId, faultName, 0, 56, diagnosis.possibleCauses || '知识图谱推理得到的主故障节点');
                    addLink(deviceId, faultId, '诊断对象');

                    (diagnosis.symptoms || []).slice(0, 6).forEach((symptom, index) => {
                        const nodeId = 'symptom:' + symptom + ':' + index;
                        addNode(nodeId, symptom, 4, 34, '图像与知识图谱共同命中的症状节点');
                        addLink(nodeId, faultId, '症状支撑');
                    });

                    this.splitKnowledgeText(diagnosis.possibleCauses).slice(0, 4).forEach((cause, index) => {
                        const nodeId = 'cause:' + cause + ':' + index;
                        addNode(nodeId, cause, 2, 32, '图谱推理出的可能根因');
                        addLink(nodeId, faultId, '导致');
                    });

                    this.splitKnowledgeText(diagnosis.suggestedActions).slice(0, 4).forEach((action, index) => {
                        const nodeId = 'action:' + action + ':' + index;
                        addNode(nodeId, action, 3, 32, '建议执行的维修或处置动作');
                        addLink(faultId, nodeId, '建议处置');
                    });

                    (diagnosis.inspectionItems || []).slice(0, 4).forEach((item, index) => {
                        const nodeId = 'inspection:' + item + ':' + index;
                        addNode(nodeId, item, 5, 30, '建议优先检查的部位或项目');
                        addLink(faultId, nodeId, '重点检查');
                    });

                    return {
                        nodes: Array.from(nodeMap.values()),
                        links: links
                    };
                },
                renderDiagnosisGraph() {
                    const graphEl = this.$refs.diagnosisGraph;
                    if (!graphEl || typeof echarts === 'undefined') return;
                    const graphData = this.buildDiagnosisGraphData();
                    if (!graphData.nodes.length) {
                        this.disposeDiagnosisGraph();
                        return;
                    }

                    this.disposeDiagnosisGraph();
                    this.diagnosisGraph = echarts.init(graphEl);

                    const colors = ['#60a5fa', '#34d399', '#fbbf24', '#fb7185', '#c084fc', '#22d3ee', '#94a3b8'];
                    const nodeNameMap = graphData.nodes.reduce((map, node) => {
                        map[node.id] = node.name;
                        return map;
                    }, {});

                    const nodes = graphData.nodes.map(node => ({
                        ...node,
                        draggable: true,
                        itemStyle: {
                            color: colors[node.category] || '#94a3b8',
                            borderColor: 'rgba(255,255,255,0.88)',
                            borderWidth: node.category === 0 ? 2 : 1,
                            shadowBlur: 18,
                            shadowColor: 'rgba(15, 23, 42, 0.35)'
                        },
                        label: {
                            show: true,
                            color: '#edf6ff',
                            fontSize: node.category === 0 ? 15 : 12,
                            fontWeight: node.category === 0 ? 700 : 500,
                            formatter: '{b}'
                        }
                    }));

                    const links = graphData.links.map(link => ({
                        ...link,
                        lineStyle: {
                            color: 'rgba(148, 163, 184, 0.62)',
                            width: 1.6,
                            curveness: 0.18
                        },
                        symbol: ['none', 'arrow'],
                        symbolSize: [0, 7],
                        label: {
                            show: true,
                            color: 'rgba(226, 232, 240, 0.72)',
                            fontSize: 11,
                            formatter: link.name
                        }
                    }));

                    this.diagnosisGraph.setOption({
                        backgroundColor: 'transparent',
                        animationDuration: 1200,
                        tooltip: {
                            trigger: 'item',
                            backgroundColor: 'rgba(15, 23, 42, 0.94)',
                            borderColor: 'rgba(125, 211, 252, 0.18)',
                            textStyle: {
                                color: '#e2e8f0'
                            },
                            formatter: function(params) {
                                if (params.dataType === 'node') {
                                    const typeName = ['故障节点', '设备节点', '原因节点', '处置节点', '症状节点', '检查节点', '其他'][params.data.category] || '节点';
                                    return typeName + '<br/>' + params.data.name + '<br/>' + (params.data.description || '');
                                }
                                const sourceName = nodeNameMap[params.data.source] || params.data.source;
                                const targetName = nodeNameMap[params.data.target] || params.data.target;
                                return sourceName + ' → ' + targetName + '<br/>关系: ' + params.data.name;
                            }
                        },
                        series: [{
                            type: 'graph',
                            layout: 'force',
                            roam: true,
                            draggable: true,
                            data: nodes,
                            links: links,
                            emphasis: {
                                focus: 'adjacency',
                                itemStyle: {
                                    shadowBlur: 26,
                                    shadowColor: 'rgba(96, 165, 250, 0.38)'
                                },
                                lineStyle: {
                                    width: 3
                                }
                            },
                            force: {
                                repulsion: 950,
                                edgeLength: [90, 150],
                                gravity: 0.08,
                                friction: 0.08
                            },
                            scaleLimit: {
                                min: 0.5,
                                max: 2.2
                            },
                            labelLayout: {
                                hideOverlap: true
                            }
                        }]
                    });

                    if (!this.handleDiagnosisGraphResize) {
                        this.handleDiagnosisGraphResize = () => {
                            if (this.diagnosisGraph) {
                                this.diagnosisGraph.resize();
                            }
                        };
                        window.addEventListener('resize', this.handleDiagnosisGraphResize);
                    }
                },
                disposeDiagnosisGraph() {
                    if (this.diagnosisGraph) {
                        this.diagnosisGraph.dispose();
                        this.diagnosisGraph = null;
                    }
                },
                formatConfidence(value) {
                    const num = Number(value);
                    if (!Number.isFinite(num) || num <= 0) return '暂无';
                    return (num * 100).toFixed(2) + '%';
                },
                confidenceCardClass(value) {
                    const num = Number(value);
                    if (!Number.isFinite(num) || num <= 0) return 'confidence-low';
                    if (num < 0.5) return 'confidence-low';
                    if (num < 0.7) return 'confidence-medium';
                    return 'confidence-high';
                },
                enhancedStatusText(status) {
                    if (status === 'success') return '增强成功';
                    if (status === 'fallback') return '增强降级';
                    if (status === 'disabled') return '未启用';
                    return status || '未知';
                },
                enhancedTagType(status) {
                    if (status === 'success') return 'success';
                    if (status === 'fallback') return 'warning';
                    return 'info';
                }
            },
            mounted() {
                this.loadDevices();
            },
            beforeDestroy() {
                this.disposeDiagnosisGraph();
                if (this.imageUrl) URL.revokeObjectURL(this.imageUrl);
                if (this.patchcoreImageUrl) URL.revokeObjectURL(this.patchcoreImageUrl);
                if (this.handleDiagnosisGraphResize) {
                    window.removeEventListener('resize', this.handleDiagnosisGraphResize);
                    this.handleDiagnosisGraphResize = null;
                }
            }
        };
        
        // 告警中心组件
