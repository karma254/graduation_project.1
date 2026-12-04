        const AlertThreshold = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main>
                            <div class="page-title">
                                <i class="el-icon-warning"></i>
                                <span>预警阈值管理</span>
                            </div>

                            <el-card shadow="hover" style="margin-bottom: 20px;">
                                <el-form :inline="true" :model="filterForm">
                                    <el-form-item label="设备编码">
                                        <el-input v-model.trim="filterForm.deviceCode" placeholder="支持模糊匹配"></el-input>
                                    </el-form-item>
                                    <el-form-item label="设备类型">
                                        <el-input v-model.trim="filterForm.deviceType" placeholder="如：数控机床"></el-input>
                                    </el-form-item>
                                    <el-form-item label="监测参数">
                                        <el-input v-model.trim="filterForm.parameterName" placeholder="如：temperature"></el-input>
                                    </el-form-item>
                                    <el-form-item label="状态">
                                        <el-select v-model="filterForm.status" placeholder="全部">
                                            <el-option label="全部" value=""></el-option>
                                            <el-option label="启用" :value="1"></el-option>
                                            <el-option label="停用" :value="0"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item>
                                        <el-button type="primary" @click="applyFilters">查询</el-button>
                                        <el-button @click="resetFilter">重置</el-button>
                                        <el-button type="success" @click="openCreateThresholdDialog">新增阈值</el-button>
                                        <el-button @click="loadThresholds">刷新</el-button>
                                    </el-form-item>
                                </el-form>
                            </el-card>

                            <el-table :data="pagedThresholds" style="width: 100%" border v-loading="loading">
                                <el-table-column prop="id" label="ID" width="80"></el-table-column>
                                <el-table-column prop="deviceCode" label="设备编码" min-width="120"></el-table-column>
                                <el-table-column prop="deviceType" label="设备类型" min-width="120"></el-table-column>
                                <el-table-column prop="parameterName" label="监测参数" min-width="120"></el-table-column>
                                <el-table-column label="正常范围" min-width="170">
                                    <template slot-scope="scope">
                                        {{ formatRange(scope.row.minValue, scope.row.maxValue, scope.row.unit) }}
                                    </template>
                                </el-table-column>
                                <el-table-column label="预警范围" min-width="170">
                                    <template slot-scope="scope">
                                        {{ formatRange(scope.row.warningMinValue, scope.row.warningMaxValue, scope.row.unit) }}
                                    </template>
                                </el-table-column>
                                <el-table-column label="状态" width="90">
                                    <template slot-scope="scope">
                                        <el-tag :type="scope.row.status === 1 ? 'success' : 'info'">
                                            {{ scope.row.status === 1 ? '启用' : '停用' }}
                                        </el-tag>
                                    </template>
                                </el-table-column>
                                <el-table-column prop="description" label="描述" min-width="180" :show-overflow-tooltip="true"></el-table-column>
                                <el-table-column label="操作" width="300" fixed="right">
                                    <template slot-scope="scope">
                                        <el-button type="primary" size="small" @click="viewThreshold(scope.row)">查看</el-button>
                                        <el-button type="success" size="small" @click="editThreshold(scope.row)">编辑</el-button>
                                        <el-button size="small" @click="toggleThresholdStatus(scope.row)">
                                            {{ scope.row.status === 1 ? '停用' : '启用' }}
                                        </el-button>
                                        <el-button type="danger" size="small" @click="deleteThreshold(scope.row.id)">删除</el-button>
                                    </template>
                                </el-table-column>
                            </el-table>

                            <div class="pagination">
                                <el-pagination
                                    @size-change="handleSizeChange"
                                    @current-change="handleCurrentChange"
                                    :current-page="pageNum"
                                    :page-sizes="[10, 20, 50, 100]"
                                    :page-size="pageSize"
                                    layout="total, sizes, prev, pager, next, jumper"
                                    :total="filteredThresholds.length"
                                ></el-pagination>
                            </div>

                            <el-dialog :title="isEditMode ? (currentThreshold.id ? '编辑阈值' : '新增阈值') : '阈值详情'" :visible.sync="thresholdDialogVisible" width="680px">
                                <el-form :model="currentThreshold" label-width="120px">
                                    <el-form-item label="设备编码">
                                        <el-input v-model.trim="currentThreshold.deviceCode" :disabled="!isEditMode" placeholder="可为空，表示类型级规则"></el-input>
                                    </el-form-item>
                                    <el-form-item label="设备类型">
                                        <el-input v-model.trim="currentThreshold.deviceType" :disabled="!isEditMode"></el-input>
                                    </el-form-item>
                                    <el-form-item label="监测参数">
                                        <el-input v-model.trim="currentThreshold.parameterName" :disabled="!isEditMode" placeholder="如 temperature / vibration"></el-input>
                                    </el-form-item>
                                    <el-form-item label="正常最小值">
                                        <el-input type="number" v-model.number="currentThreshold.minValue" :disabled="!isEditMode"></el-input>
                                    </el-form-item>
                                    <el-form-item label="正常最大值">
                                        <el-input type="number" v-model.number="currentThreshold.maxValue" :disabled="!isEditMode"></el-input>
                                    </el-form-item>
                                    <el-form-item label="预警最小值">
                                        <el-input type="number" v-model.number="currentThreshold.warningMinValue" :disabled="!isEditMode"></el-input>
                                    </el-form-item>
                                    <el-form-item label="预警最大值">
                                        <el-input type="number" v-model.number="currentThreshold.warningMaxValue" :disabled="!isEditMode"></el-input>
                                    </el-form-item>
                                    <el-form-item label="单位">
                                        <el-input v-model.trim="currentThreshold.unit" :disabled="!isEditMode" placeholder="如 ℃ / mm/s / bar"></el-input>
                                    </el-form-item>
                                    <el-form-item label="状态" v-if="isEditMode">
                                        <el-switch v-model="currentThreshold.status" :active-value="1" :inactive-value="0"></el-switch>
                                    </el-form-item>
                                    <el-form-item label="描述">
                                        <el-input type="textarea" v-model="currentThreshold.description" :disabled="!isEditMode" rows="3"></el-input>
                                    </el-form-item>
                                </el-form>
                                <div slot="footer" class="dialog-footer">
                                    <el-button @click="thresholdDialogVisible = false">关闭</el-button>
                                    <el-button type="primary" @click="saveThreshold" v-if="isEditMode">保存</el-button>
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
                    loading: false,
                    filterForm: {
                        deviceCode: '',
                        deviceType: '',
                        parameterName: '',
                        status: ''
                    },
                    thresholds: [],
                    filteredThresholds: [],
                    pagedThresholds: [],
                    currentThreshold: {},
                    thresholdDialogVisible: false,
                    isEditMode: false,
                    pageNum: 1,
                    pageSize: 10
                };
            },
            methods: {
                emptyThreshold() {
                    return {
                        id: null,
                        deviceCode: '',
                        deviceType: '',
                        parameterName: '',
                        minValue: null,
                        maxValue: null,
                        warningMinValue: null,
                        warningMaxValue: null,
                        unit: '',
                        description: '',
                        status: 1
                    };
                },
                loadThresholds() {
                    this.loading = true;
                    this.$http.get('/api/alert/threshold/list')
                        .then(response => {
                            const data = CodexApi.body(response) || [];
                            this.thresholds = Array.isArray(data) ? data : [];
                            this.applyFilters();
                        })
                        .catch(error => {
                            console.error('加载阈值列表失败:', error);
                            this.$message.error('加载阈值列表失败');
                        })
                        .finally(() => {
                            this.loading = false;
                        });
                },
                applyFilters() {
                    const filters = this.filterForm;
                    this.filteredThresholds = (this.thresholds || []).filter(item => {
                        const deviceCodeMatch = !filters.deviceCode || String(item.deviceCode || '').toLowerCase().indexOf(filters.deviceCode.toLowerCase()) > -1;
                        const deviceTypeMatch = !filters.deviceType || String(item.deviceType || '').toLowerCase().indexOf(filters.deviceType.toLowerCase()) > -1;
                        const parameterMatch = !filters.parameterName || String(item.parameterName || '').toLowerCase().indexOf(filters.parameterName.toLowerCase()) > -1;
                        const statusMatch = filters.status === '' || Number(item.status) === Number(filters.status);
                        return deviceCodeMatch && deviceTypeMatch && parameterMatch && statusMatch;
                    });
                    this.pageNum = 1;
                    this.updatePage();
                },
                updatePage() {
                    const start = (this.pageNum - 1) * this.pageSize;
                    this.pagedThresholds = this.filteredThresholds.slice(start, start + this.pageSize);
                },
                resetFilter() {
                    this.filterForm = {
                        deviceCode: '',
                        deviceType: '',
                        parameterName: '',
                        status: ''
                    };
                    this.applyFilters();
                },
                openCreateThresholdDialog() {
                    this.currentThreshold = this.emptyThreshold();
                    this.isEditMode = true;
                    this.thresholdDialogVisible = true;
                },
                viewThreshold(threshold) {
                    this.currentThreshold = Object.assign(this.emptyThreshold(), threshold || {});
                    this.isEditMode = false;
                    this.thresholdDialogVisible = true;
                },
                editThreshold(threshold) {
                    this.currentThreshold = Object.assign(this.emptyThreshold(), threshold || {});
                    this.isEditMode = true;
                    this.thresholdDialogVisible = true;
                },
                validateThreshold() {
                    const row = this.currentThreshold;
                    if (!row.deviceType) {
                        this.$message.error('请输入设备类型');
                        return false;
                    }
                    if (!row.parameterName) {
                        this.$message.error('请输入监测参数');
                        return false;
                    }
                    if (row.minValue === null || row.maxValue === null) {
                        this.$message.error('请输入正常范围上下限');
                        return false;
                    }
                    if (Number(row.minValue) >= Number(row.maxValue)) {
                        this.$message.error('正常最小值必须小于正常最大值');
                        return false;
                    }
                    if (row.warningMinValue !== null && row.warningMaxValue !== null && Number(row.warningMinValue) >= Number(row.warningMaxValue)) {
                        this.$message.error('预警最小值必须小于预警最大值');
                        return false;
                    }
                    return true;
                },
                saveThreshold() {
                    if (!this.validateThreshold()) return;
                    const payload = Object.assign({}, this.currentThreshold);
                    const request = payload.id
                        ? this.$http.put('/api/alert/threshold/update', payload)
                        : this.$http.post('/api/alert/threshold/add', payload);
                    request.then(() => {
                        this.$message.success(payload.id ? '阈值更新成功' : '阈值新增成功');
                        this.thresholdDialogVisible = false;
                        this.loadThresholds();
                    }).catch(error => {
                        console.error('保存阈值失败:', error);
                        this.$message.error('保存阈值失败，可能存在重复的设备编码和监测参数组合');
                    });
                },
                toggleThresholdStatus(row) {
                    const nextStatus = Number(row.status) === 1 ? 0 : 1;
                    this.$http.put('/api/alert/threshold/status/' + row.id + '/' + nextStatus)
                        .then(() => {
                            this.$message.success(nextStatus === 1 ? '已启用' : '已停用');
                            this.loadThresholds();
                        })
                        .catch(error => {
                            console.error('切换阈值状态失败:', error);
                            this.$message.error('切换阈值状态失败');
                        });
                },
                deleteThreshold(id) {
                    this.$confirm('确定要删除这个阈值吗？删除后不可恢复。', '提示', {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }).then(() => {
                        this.$http.delete('/api/alert/threshold/delete/' + id)
                            .then(() => {
                                this.$message.success('删除成功');
                                this.loadThresholds();
                            })
                            .catch(error => {
                                console.error('删除阈值失败:', error);
                                this.$message.error('删除阈值失败');
                            });
                    }).catch(() => {});
                },
                formatRange(min, max, unit) {
                    const suffix = unit ? ' ' + unit : '';
                    const left = min === null || min === undefined || min === '' ? '--' : min;
                    const right = max === null || max === undefined || max === '' ? '--' : max;
                    return left + ' ~ ' + right + suffix;
                },
                handleSizeChange(size) {
                    this.pageSize = size;
                    this.pageNum = 1;
                    this.updatePage();
                },
                handleCurrentChange(current) {
                    this.pageNum = current;
                    this.updatePage();
                }
            },
            mounted() {
                this.loadThresholds();
            }
        };

        // 车间布局组件
        const WorkshopLayout = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main>
                            <div class="page-title">
                                <i class="el-icon-menu"></i>
                                <span>车间布局管理</span>
                            </div>
                            
                            <!-- 布局管理 -->
                            <el-row :gutter="20">
                                <el-col :span="8">
                                    <el-card shadow="hover">
                                        <template slot="header">
                                            <div style="font-weight: 600;">布局列表</div>
                                        </template>
                                        <el-button type="primary" @click="openCreateLayoutDialog" style="margin-bottom: 20px;">
                                            <i class="el-icon-plus"></i> 新建布局
                                        </el-button>
                                        <el-tree
                                            :data="layouts"
                                            :props="treeProps"
                                            @node-click="selectLayout"
                                            node-key="id"
                                            default-expand-all
                                        ></el-tree>
                                    </el-card>
                                </el-col>
                                <el-col :span="16">
                                    <el-card shadow="hover">
                                        <template slot="header">
                                            <div style="font-weight: 600;">布局编辑</div>
                                        </template>
                                        <div class="layout-editor">
                                            <div class="editor-toolbar">
                                                <el-button size="small" @click="addDevice">添加设备</el-button>
                                                <el-button size="small" @click="deleteSelected">删除选中</el-button>
                                                <el-button size="small" @click="clearLayout">清空布局</el-button>
                                                <el-button size="small" @click="zoomIn">放大</el-button>
                                                <el-button size="small" @click="zoomOut">缩小</el-button>
                                                <el-button size="small" @click="resetView">重置视图</el-button>
                                            </div>
                                            <div class="canvas-container">
                                                <div id="workshopCanvas" class="workshop-canvas" ref="workshopCanvas"></div>
                                            </div>
                                        </div>
                                        <div class="layout-actions" style="margin-top: 20px;">
                                            <el-button type="primary" @click="saveLayout">保存布局</el-button>
                                            <el-button @click="previewLayout">预览布局</el-button>
                                            <el-button type="danger" @click="deleteLayout" v-if="currentLayout.id">删除布局</el-button>
                                        </div>
                                    </el-card>
                                </el-col>
                            </el-row>
                            
                            <!-- 设备属性编辑 -->
                            <el-card shadow="hover" v-if="selectedDevice" style="margin-top: 20px;">
                                <template slot="header">
                                    <div style="font-weight: 600;">设备属性</div>
                                </template>
                                <el-form :model="selectedDevice" label-width="100px">
                                    <el-form-item label="设备名称">
                                        <el-input v-model="selectedDevice.name"></el-input>
                                    </el-form-item>
                                    <el-form-item label="设备类型">
                                        <el-select v-model="selectedDevice.type" placeholder="选择设备类型">
                                            <el-option label="数控机床" value="数控机床"></el-option>
                                            <el-option label="传感器" value="传感器"></el-option>
                                            <el-option label="流水线设备" value="流水线设备"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="设备编码">
                                        <el-input v-model="selectedDevice.code"></el-input>
                                    </el-form-item>
                                    <el-form-item label="位置">
                                        <el-row :gutter="10">
                                            <el-col :span="12">
                                                <el-input type="number" v-model.number="selectedDevice.x" placeholder="X坐标"></el-input>
                                            </el-col>
                                            <el-col :span="12">
                                                <el-input type="number" v-model.number="selectedDevice.y" placeholder="Y坐标"></el-input>
                                            </el-col>
                                        </el-row>
                                    </el-form-item>
                                    <el-form-item label="状态">
                                        <el-select v-model="selectedDevice.status" placeholder="选择状态">
                                            <el-option label="在线" value="1"></el-option>
                                            <el-option label="离线" value="0"></el-option>
                                            <el-option label="故障" value="2"></el-option>
                                        </el-select>
                                    </el-form-item>
                                </el-form>
                            </el-card>
                            
                            <!-- 新建布局对话框 -->
                            <el-dialog title="新建布局" :visible.sync="createDialogVisible" width="500px">
                                <el-form :model="newLayout" label-width="100px">
                                    <el-form-item label="布局名称">
                                        <el-input v-model="newLayout.name" placeholder="请输入布局名称"></el-input>
                                    </el-form-item>
                                    <el-form-item label="车间名称">
                                        <el-input v-model="newLayout.workshop" placeholder="请输入车间名称"></el-input>
                                    </el-form-item>
                                    <el-form-item label="描述">
                                        <el-input type="textarea" v-model="newLayout.description" rows="3"></el-input>
                                    </el-form-item>
                                </el-form>
                                <div slot="footer" class="dialog-footer">
                                    <el-button @click="createDialogVisible = false">取消</el-button>
                                    <el-button type="primary" @click="createLayout">创建</el-button>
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
                    layouts: [],
                    currentLayout: {
                        id: '',
                        name: '',
                        workshop: '',
                        description: '',
                        devices: []
                    },
                    selectedDevice: null,
                    createDialogVisible: false,
                    newLayout: {
                        name: '',
                        workshop: '',
                        description: ''
                    },
                    treeProps: {
                        children: 'children',
                        label: 'name'
                    },
                    zoom: 1,
                    isDragging: false,
                    startX: 0,
                    startY: 0
                };
            },
            methods: {
                loadLayouts() {
                    this.$http.get('/api/workshop-layout/list')
                        .then(response => {
                            this.layouts = response.data;
                        })
                        .catch(error => {
                            console.error('加载布局列表失败:', error);
                            this.$message.error('加载布局列表失败');
                        });
                },
                selectLayout(layout) {
                    this.$http.get(`/api/workshop-layout/detail/${layout.id}`)
                        .then(response => {
                            this.currentLayout = response.data;
                            this.renderLayout();
                        })
                        .catch(error => {
                            console.error('加载布局详情失败:', error);
                            this.$message.error('加载布局详情失败');
                        });
                },
                openCreateLayoutDialog() {
                    this.newLayout = {
                        name: '',
                        workshop: '',
                        description: ''
                    };
                    this.createDialogVisible = true;
                },
                createLayout() {
                    if (!this.newLayout.name) {
                        this.$message.error('请输入布局名称');
                        return;
                    }
                    if (!this.newLayout.workshop) {
                        this.$message.error('请输入车间名称');
                        return;
                    }
                    
                    this.$http.post('/api/workshop-layout/create', this.newLayout)
                        .then(response => {
                            this.$message.success('布局创建成功');
                            this.createDialogVisible = false;
                            this.loadLayouts();
                        })
                        .catch(error => {
                            console.error('创建布局失败:', error);
                            this.$message.error('创建布局失败');
                        });
                },
                saveLayout() {
                    if (!this.currentLayout.id) {
                        this.$message.error('请先选择或创建布局');
                        return;
                    }
                    
                    this.$http.post('/api/workshop-layout/update', this.currentLayout)
                        .then(response => {
                            this.$message.success('布局保存成功');
                        })
                        .catch(error => {
                            console.error('保存布局失败:', error);
                            this.$message.error('保存布局失败');
                        });
                },
                deleteLayout() {
                    this.$confirm('确定要删除这个布局吗？', '提示', {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    })
                    .then(() => {
                        this.$http.delete(`/api/workshop-layout/delete/${this.currentLayout.id}`)
                            .then(response => {
                                this.$message.success('删除成功');
                                this.currentLayout = {
                                    id: '',
                                    name: '',
                                    workshop: '',
                                    description: '',
                                    devices: []
                                };
                                this.selectedDevice = null;
                                this.loadLayouts();
                            })
                            .catch(error => {
                                console.error('删除布局失败:', error);
                                this.$message.error('删除布局失败');
                            });
                    })
                    .catch(() => {});
                },
                renderLayout() {
                    const canvasEl = document.getElementById('workshopCanvas');
                    if (!canvasEl) return;
                    
                    // 清空画布
                    canvasEl.innerHTML = '';
                    
                    // 绘制车间背景
                    const svgContent = `
                        <svg width="100%" height="500" viewBox="0 0 800 500" xmlns="http://www.w3.org/2000/svg">
                            <!-- 车间背景 -->
                            <rect x="20" y="20" width="760" height="460" fill="#f0f0f0" stroke="#ccc" stroke-width="2"/>
                            <text x="400" y="40" text-anchor="middle" fill="#666" font-size="16" font-weight="bold">${this.currentLayout.name || '未命名布局'}</text>
                            
                            <!-- 绘制设备 -->
                            ${this.currentLayout.devices.map((device, index) => {
                                const statusColor = this.getStatusColor(device.status);
                                return `
                                    <g class="device" data-device-id="${device.id || index}" style="cursor: move;">
                                        <rect x="${device.x || 100 + index * 120}" y="${device.y || 100}" width="80" height="60" fill="${statusColor.color}" stroke="${statusColor.borderColor}" stroke-width="2" rx="5"/>
                                        <text x="${device.x || 100 + index * 120 + 40}" y="${device.y || 100 + 35}" text-anchor="middle" fill="white" font-weight="bold">${device.name || `设备${index + 1}`}</text>
                                    </g>
                                `;
                            }).join('')}
                        </svg>
                    `;
                    
                    canvasEl.innerHTML = svgContent;
                    
                    // 添加拖拽功能
                    this.initDragAndDrop();
                },
                initDragAndDrop() {
                    const devices = document.querySelectorAll('.device');
                    devices.forEach(device => {
                        device.addEventListener('mousedown', (e) => {
                            this.isDragging = true;
                            this.startX = e.clientX;
                            this.startY = e.clientY;
                            this.selectedDevice = this.currentLayout.devices.find(d => d.id == device.getAttribute('data-device-id'));
                        });
                    });
                    
                    document.addEventListener('mousemove', (e) => {
                        if (this.isDragging) {
                            const deltaX = e.clientX - this.startX;
                            const deltaY = e.clientY - this.startY;
                            // 更新设备位置逻辑
                            this.startX = e.clientX;
                            this.startY = e.clientY;
                        }
                    });
                    
                    document.addEventListener('mouseup', () => {
                        this.isDragging = false;
                    });
                },
                addDevice() {
                    const newDevice = {
                        id: Date.now(),
                        name: `新设备${this.currentLayout.devices.length + 1}`,
                        type: '数控机床',
                        code: '',
                        x: 100 + this.currentLayout.devices.length * 120,
                        y: 100,
                        status: 1
                    };
                    this.currentLayout.devices.push(newDevice);
                    this.renderLayout();
                },
                deleteSelected() {
                    if (this.selectedDevice) {
                        const index = this.currentLayout.devices.findIndex(d => d.id == this.selectedDevice.id);
                        if (index !== -1) {
                            this.currentLayout.devices.splice(index, 1);
                            this.selectedDevice = null;
                            this.renderLayout();
                        }
                    } else {
                        this.$message.warning('请先选择设备');
                    }
                },
                clearLayout() {
                    this.$confirm('确定要清空当前布局吗？', '提示', {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    })
                    .then(() => {
                        this.currentLayout.devices = [];
                        this.selectedDevice = null;
                        this.renderLayout();
                    })
                    .catch(() => {});
                },
                zoomIn() {
                    this.zoom += 0.1;
                    this.updateZoom();
                },
                zoomOut() {
                    if (this.zoom > 0.5) {
                        this.zoom -= 0.1;
                        this.updateZoom();
                    }
                },
                resetView() {
                    this.zoom = 1;
                    this.updateZoom();
                },
                updateZoom() {
                    const canvasEl = document.getElementById('workshopCanvas');
                    if (canvasEl) {
                        canvasEl.style.transform = `scale(${this.zoom})`;
                        canvasEl.style.transformOrigin = 'top left';
                    }
                },
                previewLayout() {
                    this.$message.info('预览功能待实现');
                },
                getStatusColor(status) {
                    switch(status) {
                        case 0: return { color: '#8C8C8C', borderColor: '#595959' }; // 离线
                        case 1: return { color: '#52C41A', borderColor: '#389e0d' }; // 在线
                        case 2: return { color: '#F5222D', borderColor: '#cf1322' }; // 故障
                        default: return { color: '#8C8C8C', borderColor: '#595959' }; // 未知
                    }
                }
            },
            mounted() {
                this.loadLayouts();
            }
        };

        // 系统配置组件
        const SystemConfig = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main>
                            <div class="page-title">
                                <i class="el-icon-setting"></i>
                                <span>系统配置</span>
                            </div>

                            <el-card shadow="hover" style="margin-bottom: 20px;">
                                <el-form :inline="true" :model="filterForm">
                                    <el-form-item label="配置分类">
                                        <el-select v-model="filterForm.configType" placeholder="全部">
                                            <el-option label="全部" value=""></el-option>
                                            <el-option v-for="type in configTypeOptions" :key="type.value" :label="type.label" :value="type.value"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="状态">
                                        <el-select v-model="filterForm.status" placeholder="全部">
                                            <el-option label="全部" value=""></el-option>
                                            <el-option label="启用" :value="1"></el-option>
                                            <el-option label="停用" :value="0"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="关键词">
                                        <el-input v-model.trim="filterForm.keyword" placeholder="配置键 / 名称 / 描述"></el-input>
                                    </el-form-item>
                                    <el-form-item>
                                        <el-button type="primary" @click="applyFilters">查询</el-button>
                                        <el-button @click="resetFilter">重置</el-button>
                                        <el-button type="success" @click="openCreateDialog">新增配置</el-button>
                                        <el-button type="warning" @click="initDefaultConfigs">初始化默认配置</el-button>
                                        <el-button @click="loadConfigs">刷新</el-button>
                                    </el-form-item>
                                </el-form>
                            </el-card>

                            <el-row :gutter="16" style="margin-bottom: 20px;">
                                <el-col :span="8">
                                    <div class="stat-card">
                                        <div class="stat-label">配置总数</div>
                                        <div class="stat-number">{{ configs.length }}</div>
                                    </div>
                                </el-col>
                                <el-col :span="8">
                                    <div class="stat-card">
                                        <div class="stat-label">启用中</div>
                                        <div class="stat-number">{{ enabledCount }}</div>
                                    </div>
                                </el-col>
                                <el-col :span="8">
                                    <div class="stat-card">
                                        <div class="stat-label">当前筛选结果</div>
                                        <div class="stat-number">{{ filteredConfigs.length }}</div>
                                    </div>
                                </el-col>
                            </el-row>

                            <el-table :data="pagedConfigs" border v-loading="loading">
                                <el-table-column prop="id" label="ID" width="80"></el-table-column>
                                <el-table-column prop="configKey" label="配置键" min-width="220"></el-table-column>
                                <el-table-column prop="configName" label="配置名称" min-width="150"></el-table-column>
                                <el-table-column label="分类" width="140">
                                    <template slot-scope="scope">
                                        <el-tag>{{ formatConfigType(scope.row.configType) }}</el-tag>
                                    </template>
                                </el-table-column>
                                <el-table-column prop="configValue" label="配置值" min-width="180" :show-overflow-tooltip="true"></el-table-column>
                                <el-table-column prop="description" label="描述" min-width="220" :show-overflow-tooltip="true"></el-table-column>
                                <el-table-column label="状态" width="90">
                                    <template slot-scope="scope">
                                        <el-tag :type="scope.row.status === 1 ? 'success' : 'info'">
                                            {{ scope.row.status === 1 ? '启用' : '停用' }}
                                        </el-tag>
                                    </template>
                                </el-table-column>
                                <el-table-column label="操作" width="290" fixed="right">
                                    <template slot-scope="scope">
                                        <el-button type="primary" size="small" @click="viewConfig(scope.row)">查看</el-button>
                                        <el-button type="success" size="small" @click="editConfig(scope.row)">编辑</el-button>
                                        <el-button size="small" @click="toggleConfigStatus(scope.row)">
                                            {{ scope.row.status === 1 ? '停用' : '启用' }}
                                        </el-button>
                                        <el-button type="danger" size="small" @click="deleteConfig(scope.row.id)">删除</el-button>
                                    </template>
                                </el-table-column>
                            </el-table>

                            <div class="pagination">
                                <el-pagination
                                    @size-change="handleSizeChange"
                                    @current-change="handleCurrentChange"
                                    :current-page="pageNum"
                                    :page-sizes="[10, 20, 50, 100]"
                                    :page-size="pageSize"
                                    layout="total, sizes, prev, pager, next, jumper"
                                    :total="filteredConfigs.length"
                                ></el-pagination>
                            </div>

                            <el-dialog :title="isEditMode ? (currentConfig.id ? '编辑配置' : '新增配置') : '配置详情'" :visible.sync="configDialogVisible" width="700px">
                                <el-form :model="currentConfig" label-width="110px">
                                    <el-form-item label="配置键">
                                        <el-input v-model.trim="currentConfig.configKey" :disabled="!isEditMode" placeholder="如 system.session.timeout"></el-input>
                                    </el-form-item>
                                    <el-form-item label="配置名称">
                                        <el-input v-model.trim="currentConfig.configName" :disabled="!isEditMode"></el-input>
                                    </el-form-item>
                                    <el-form-item label="配置分类">
                                        <el-select v-model="currentConfig.configType" :disabled="!isEditMode" placeholder="请选择">
                                            <el-option v-for="type in configTypeOptions" :key="type.value" :label="type.label" :value="type.value"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="配置值">
                                        <el-input type="textarea" v-model="currentConfig.configValue" :disabled="!isEditMode" rows="4"></el-input>
                                    </el-form-item>
                                    <el-form-item label="状态" v-if="isEditMode">
                                        <el-switch v-model="currentConfig.status" :active-value="1" :inactive-value="0"></el-switch>
                                    </el-form-item>
                                    <el-form-item label="描述">
                                        <el-input type="textarea" v-model.trim="currentConfig.description" :disabled="!isEditMode" rows="3"></el-input>
                                    </el-form-item>
                                </el-form>
                                <div slot="footer" class="dialog-footer">
                                    <el-button @click="configDialogVisible = false">关闭</el-button>
                                    <el-button type="primary" @click="saveConfig" v-if="isEditMode">保存</el-button>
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
                    loading: false,
                    configTypeOptions: [
                        { label: '系统配置', value: 'SYSTEM' },
                        { label: '告警配置', value: 'ALERT' },
                        { label: '数据采集', value: 'DATA_COLLECTION' }
                    ],
                    filterForm: {
                        configType: '',
                        status: '',
                        keyword: ''
                    },
                    configs: [],
                    filteredConfigs: [],
                    pagedConfigs: [],
                    currentConfig: {},
                    configDialogVisible: false,
                    isEditMode: false,
                    pageNum: 1,
                    pageSize: 10
                };
            },
            computed: {
                enabledCount() {
                    return (this.configs || []).filter(item => Number(item.status) === 1).length;
                }
            },
            methods: {
                emptyConfig() {
                    return {
                        id: null,
                        configKey: '',
                        configName: '',
                        configType: 'SYSTEM',
                        configValue: '',
                        description: '',
                        status: 1
                    };
                },
                loadConfigs() {
                    this.loading = true;
                    this.$http.get('/api/system/config/list')
                        .then(response => {
                            const data = CodexApi.body(response) || [];
                            this.configs = Array.isArray(data) ? data : [];
                            this.applyFilters();
                        })
                        .catch(error => {
                            console.error('加载系统配置失败:', error);
                            this.$message.error('加载系统配置失败');
                        })
                        .finally(() => {
                            this.loading = false;
                        });
                },
                applyFilters() {
                    const filters = this.filterForm;
                    const keyword = String(filters.keyword || '').toLowerCase();
                    this.filteredConfigs = (this.configs || []).filter(item => {
                        const typeMatch = !filters.configType || String(item.configType || '') === filters.configType;
                        const statusMatch = filters.status === '' || Number(item.status) === Number(filters.status);
                        const keywordMatch = !keyword || [item.configKey, item.configName, item.description, item.configValue]
                            .some(value => String(value || '').toLowerCase().indexOf(keyword) > -1);
                        return typeMatch && statusMatch && keywordMatch;
                    });
                    this.pageNum = 1;
                    this.updatePage();
                },
                updatePage() {
                    const start = (this.pageNum - 1) * this.pageSize;
                    this.pagedConfigs = this.filteredConfigs.slice(start, start + this.pageSize);
                },
                resetFilter() {
                    this.filterForm = {
                        configType: '',
                        status: '',
                        keyword: ''
                    };
                    this.applyFilters();
                },
                openCreateDialog() {
                    this.currentConfig = this.emptyConfig();
                    this.isEditMode = true;
                    this.configDialogVisible = true;
                },
                viewConfig(config) {
                    this.currentConfig = Object.assign(this.emptyConfig(), config || {});
                    this.isEditMode = false;
                    this.configDialogVisible = true;
                },
                editConfig(config) {
                    this.currentConfig = Object.assign(this.emptyConfig(), config || {});
                    this.isEditMode = true;
                    this.configDialogVisible = true;
                },
                validateConfig() {
                    const row = this.currentConfig;
                    if (!row.configKey) {
                        this.$message.error('请输入配置键');
                        return false;
                    }
                    if (!row.configName) {
                        this.$message.error('请输入配置名称');
                        return false;
                    }
                    if (!row.configType) {
                        this.$message.error('请选择配置分类');
                        return false;
                    }
                    return true;
                },
                saveConfig() {
                    if (!this.validateConfig()) return;
                    const payload = Object.assign({}, this.currentConfig);
                    const request = payload.id
                        ? this.$http.put('/api/system/config/update', payload)
                        : this.$http.post('/api/system/config/add', payload);
                    request.then(() => {
                        this.$message.success(payload.id ? '配置更新成功' : '配置新增成功');
                        this.configDialogVisible = false;
                        this.loadConfigs();
                    }).catch(error => {
                        console.error('保存系统配置失败:', error);
                        this.$message.error('保存系统配置失败，可能存在重复的配置键');
                    });
                },
                toggleConfigStatus(row) {
                    const nextStatus = Number(row.status) === 1 ? 0 : 1;
                    this.$http.put('/api/system/config/status/' + row.id + '/' + nextStatus)
                        .then(() => {
                            this.$message.success(nextStatus === 1 ? '配置已启用' : '配置已停用');
                            this.loadConfigs();
                        })
                        .catch(error => {
                            console.error('切换配置状态失败:', error);
                            this.$message.error('切换配置状态失败');
                        });
                },
                deleteConfig(id) {
                    this.$confirm('确定要删除这条配置吗？删除后不可恢复。', '提示', {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }).then(() => {
                        this.$http.delete('/api/system/config/delete/' + id)
                            .then(() => {
                                this.$message.success('删除成功');
                                this.loadConfigs();
                            })
                            .catch(error => {
                                console.error('删除配置失败:', error);
                                this.$message.error('删除配置失败');
                            });
                    }).catch(() => {});
                },
                initDefaultConfigs() {
                    this.$confirm('将初始化默认系统配置，仅补充缺失项，不会覆盖已有配置。是否继续？', '初始化默认配置', {
                        confirmButtonText: '继续',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }).then(() => {
                        this.$http.post('/api/system/config/init')
                            .then(response => {
                                const data = CodexApi.body(response) || {};
                                this.$message.success(data.message || '默认配置初始化完成');
                                this.loadConfigs();
                            })
                            .catch(error => {
                                console.error('初始化默认配置失败:', error);
                                this.$message.error('初始化默认配置失败');
                            });
                    }).catch(() => {});
                },
                formatConfigType(type) {
                    const found = this.configTypeOptions.find(item => item.value === type);
                    return found ? found.label : (type || '未分类');
                },
                handleSizeChange(size) {
                    this.pageSize = size;
                    this.pageNum = 1;
                    this.updatePage();
                },
                handleCurrentChange(page) {
                    this.pageNum = page;
                    this.updatePage();
                }
            },
            mounted() {
                this.loadConfigs();
            }
        };

        // 知识图谱组件
        const KnowledgeGraph = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main class="knowledge-graph-container">
                            <div class="page-title">
                                <img src="https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=industrial%20knowledge%20graph%20logo%20with%20gear%20and%20network%20connections%2C%20professional%20blue%20color%2C%20minimalist%20design&image_size=square" alt="故障知识图谱" class="logo-img">
                                <span>故障知识图谱</span>
                            </div>
                            
                            <el-card shadow="hover" class="graph-card">
                                <template slot="header">
                                    <div class="graph-header">
                                        <div class="graph-title">知识图谱可视化</div>
                                        <div class="graph-actions">
                                            <el-button size="small" type="primary" @click="exportGraph">
                                                <i class="el-icon-download"></i> 导出
                                            </el-button>
                                            <el-button size="small" @click="resetLayout">
                                                <i class="el-icon-refresh"></i> 重置布局
                                            </el-button>
                                        </div>
                                    </div>
                                </template>
                                <div class="graph-container">
                                    <div class="graph-search">
                                        <el-input
                                            v-model="searchKeyword"
                                            placeholder="搜索节点..."
                                            prefix-icon="el-icon-search"
                                            @keyup.enter="searchNode"
                                        >
                                            <template slot="append">
                                                <el-button @click="searchNode"><i class="el-icon-search"></i></el-button>
                                            </template>
                                        </el-input>
                                    </div>
                                    <div id="knowledgeGraph" class="graph-canvas"></div>
                                </div>
                            </el-card>
                            
                            <!-- 节点详情对话框 -->
                            <el-dialog
                                :title="selectedNode?.name || '节点详情'"
                                :visible.sync="nodeDialogVisible"
                                width="500px"
                            >
                                <div v-if="selectedNode" class="node-detail">
                                    <el-descriptions :column="1" border>
                                        <el-descriptions-item label="节点类型">
                                            {{ getCategoryName(selectedNode.category) }}
                                        </el-descriptions-item>
                                        <el-descriptions-item label="描述">
                                            {{ selectedNode.description }}
                                        </el-descriptions-item>
                                        <el-descriptions-item label="关联关系">
                                            <div v-for="(link, index) in getRelatedLinks(selectedNode.id)" :key="index" class="related-link">
                                                {{ link.name }}: {{ getNodeName(link.source) }} → {{ getNodeName(link.target) }}
                                            </div>
                                        </el-descriptions-item>
                                    </el-descriptions>
                                </div>
                                <div slot="footer" class="dialog-footer">
                                    <el-button @click="nodeDialogVisible = false">关闭</el-button>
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
                    graph: null,
                    nodes: [],
                    links: [],
                    searchKeyword: '',
                    selectedNode: null,
                    nodeDialogVisible: false,
                    isDarkMode: false,
                    fixedNodes: new Set() // 存储固定位置的节点ID
                };
            },
            methods: {
                initGraph() {
                    const graphEl = document.getElementById('knowledgeGraph');
                    if (!graphEl) {
                        console.error('知识图谱容器元素不存在');
                        return;
                    }
                    
                    if (typeof echarts === 'undefined') {
                        console.error('ECharts未加载，无法初始化知识图谱');
                        return;
                    }
                    
                    // 模拟数据 - 保持业务数据不变
                    const mockData = {
                        nodes: [
                            { id: 1, name: '设备故障', category: 0, description: '设备运行异常' },
                            { id: 2, name: '电机', category: 1, description: '主要动力设备' },
                            { id: 3, name: '传感器', category: 1, description: '数据采集设备' },
                            { id: 4, name: '轴承磨损', category: 2, description: '机械故障' },
                            { id: 5, name: '电压不稳', category: 2, description: '电气故障' },
                            { id: 6, name: '更换轴承', category: 3, description: '维修方案' },
                            { id: 7, name: '稳定电压', category: 3, description: '维修方案' }
                        ],
                        links: [
                            { source: 1, target: 2, name: '关联设备' },
                            { source: 1, target: 3, name: '关联设备' },
                            { source: 2, target: 4, name: '可能原因' },
                            { source: 3, target: 5, name: '可能原因' },
                            { source: 4, target: 6, name: '处理方案' },
                            { source: 5, target: 7, name: '处理方案' }
                        ]
                    };
                    
                    this.$http.get('/api/knowledge-graph/nodes')
                        .then(response => {
                            this.nodes = response.data.nodes;
                            this.links = response.data.links;
                            this.renderGraph(graphEl, this.nodes, this.links);
                        })
                        .catch(error => {
                            console.warn('加载知识图谱数据失败，使用模拟数据:', error);
                            this.$message.warning('使用模拟数据展示知识图谱');
                            this.nodes = mockData.nodes;
                            this.links = mockData.links;
                            this.renderGraph(graphEl, this.nodes, this.links);
                        });
                },
                renderGraph(graphEl, nodes, links) {
                    // 处理节点数据，添加样式和大小 - Neo4j风格
                    const processedNodes = nodes.map(node => {
                        const baseSize = node.category === 0 ? 40 : 30; // 核心节点更大
                        let color = '#165DFF';
                        
                        switch(node.category) {
                            case 0: // 故障 - 蓝色
                                color = '#165DFF';
                                break;
                            case 1: // 设备 - 绿色
                                color = '#00C48C';
                                break;
                            case 2: // 原因 - 黄色
                                color = '#FFB800';
                                break;
                            case 3: // 解决方案 - 红色
                                color = '#FF4D4F';
                                break;
                            case 4: // 症状 - 紫色
                                color = '#8B5CF6';
                                break;
                            case 5: // 维护项 - 青色
                                color = '#06B6D4';
                                break;
                            default: // 其他 - 灰色
                                color = '#8A8F98';
                        }
                        
                        return {
                            ...node,
                            symbolSize: baseSize,
                            itemStyle: {
                                color: color,
                                borderColor: '#fff',
                                borderWidth: 1,
                                shadowBlur: 5,
                                shadowColor: 'rgba(0, 0, 0, 0.2)'
                            },
                            label: {
                                show: true,
                                position: 'right', // 标签放在右侧
                                color: '#333',
                                fontSize: 12,
                                fontWeight: 'normal',
                                formatter: '{b}'
                            },
                            // 固定状态
                            fixed: this.fixedNodes.has(node.id)
                        };
                    });
                    
                    // 处理连线数据 - Neo4j风格
                    const processedLinks = links.map(link => {
                        return {
                            ...link,
                            lineStyle: {
                                color: '#999', // 浅灰色线条
                                width: 1.5, // 细线条
                                curveness: 0.3,
                                type: 'solid'
                            },
                            emphasis: {
                                lineStyle: {
                                    width: 3,
                                    color: '#666'
                                }
                            },
                            symbol: ['none', 'arrow'], // 箭头
                            symbolSize: [0, 6],
                            label: {
                                show: false
                            }
                        };
                    });
                    const nodeNameMap = processedNodes.reduce((map, node) => {
                        map[node.id] = node.name;
                        return map;
                    }, {});
                    
                    if (this.graph) {
                        window.removeEventListener('resize', this.handleResize);
                        this.graph.dispose();
                    }
                    this.graph = echarts.init(graphEl);
                    
                    const option = {
                        backgroundColor: '#f8f9fa', // Neo4j原生背景色
                        textStyle: {
                            fontSize: 12
                        },
                        title: {
                            text: '故障知识图谱',
                            subtext: '基于Neo4j构建',
                            top: 'top',
                            left: 'center',
                            textStyle: {
                                color: '#333',
                                fontSize: 20,
                                fontWeight: 'bold'
                            },
                            subtextStyle: {
                                color: '#666',
                                fontSize: 14
                            }
                        },
                        tooltip: {
                            trigger: 'item',
                            backgroundColor: 'rgba(255, 255, 255, 0.9)',
                            borderColor: '#ddd',
                            borderWidth: 1,
                            textStyle: {
                                color: '#333'
                            },
                            formatter: function(params) {
                                if (params.dataType === 'node') {
                                    return params.name + '<br/>类型: ' + (params.data.categoryName || '其他') + '<br/>描述: ' + (params.data.description || '无');
                                } else {
                                    const sourceName = nodeNameMap[params.data.source] || params.data.source;
                                    const targetName = nodeNameMap[params.data.target] || params.data.target;
                                    return sourceName + ' → ' + targetName + '<br/>关系: ' + params.data.name;
                                }
                            }
                        },
                        legend: {
                            data: ['故障', '设备', '原因', '解决方案', '症状', '维护项', '其他'],
                            top: 60,
                            left: 'center',
                            textStyle: {
                                color: '#666'
                            },
                            itemWidth: 16,
                            itemHeight: 16,
                            itemStyle: {
                                borderRadius: 4
                            },
                            selectedMode: 'multiple'
                        },
                        animationDuration: 1500,
                        animationEasingUpdate: 'quinticInOut',
                        series: [
                            {
                                type: 'graph',
                                layout: 'force',
                                data: processedNodes,
                                links: processedLinks,
                                categories: [
                                    { name: '故障', itemStyle: { color: '#165DFF' } },
                                    { name: '设备', itemStyle: { color: '#00C48C' } },
                                    { name: '原因', itemStyle: { color: '#FFB800' } },
                                    { name: '解决方案', itemStyle: { color: '#FF4D4F' } },
                                    { name: '症状', itemStyle: { color: '#8B5CF6' } },
                                    { name: '维护项', itemStyle: { color: '#06B6D4' } },
                                    { name: '其他', itemStyle: { color: '#8A8F98' } }
                                ],
                                roam: true, // 支持缩放和平移
                                labelLayout: {
                                    hideOverlap: true
                                },
                                scaleLimit: {
                                    min: 0.1,
                                    max: 3
                                },
                                emphasis: {
                                    focus: 'adjacency',
                                    lineStyle: {
                                        width: 3
                                    },
                                    itemStyle: {
                                        shadowBlur: 10,
                                        shadowColor: 'rgba(0, 0, 0, 0.3)'
                                    }
                                },
                                // 物理引擎配置 - 增强物理感
                                force: {
                                    repulsion: 2000, // 节点间斥力
                                    edgeLength: [80, 150], // 连线长度范围
                                    gravity: 0.1, //  gravity
                                    friction: 0.1, // 摩擦力
                                    theta: 0.5, // 角度
                                    alpha: 0.3, // 迭代因子
                                    steps: 30 // 迭代次数
                                },
                                // 拖拽配置
                                draggable: true,
                                // 鼠标样式
                                cursor: 'grab'
                            }
                        ]
                    };
                    
                    this.graph.setOption(option);
                    
                    // 绑定事件
                    this.bindEvents();
                    
                    // 响应式调整
                    window.addEventListener('resize', this.handleResize);
                },
                bindEvents() {
                    if (!this.graph) return;
                    
                    // 点击事件
                    this.graph.on('click', (params) => {
                        if (params.dataType === 'node') {
                            this.selectedNode = params.data;
                            this.nodeDialogVisible = true;
                        }
                    });
                    
                    // 鼠标悬停事件 - 聚焦效果
                    this.graph.on('mouseover', (params) => {
                        if (params.dataType === 'node') {
                            this.graph.dispatchAction({
                                type: 'highlight',
                                seriesIndex: 0,
                                dataIndex: params.dataIndex
                            });
                        }
                    });
                    
                    this.graph.on('mouseout', () => {
                        this.graph.dispatchAction({
                            type: 'downplay',
                            seriesIndex: 0
                        });
                    });
                    
                    // 双击事件 - 固定/解锁节点
                    this.graph.on('dblclick', (params) => {
                        if (params.dataType === 'node') {
                            const nodeId = params.data.id;
                            const isFixed = this.fixedNodes.has(nodeId);
                            
                            if (isFixed) {
                                this.fixedNodes.delete(nodeId);
                                this.$message.info('节点已解锁');
                            } else {
                                this.fixedNodes.add(nodeId);
                                this.$message.info('节点已固定');
                            }
                            
                            // 重新渲染以更新固定状态
                            this.renderGraph(document.getElementById('knowledgeGraph'), this.nodes, this.links);
                        }
                    });
                    
                    // 图例点击事件 - 筛选
                    this.graph.on('legendselectchanged', () => {
                        // 筛选后自动重新布局
                        this.graph.dispatchAction({
                            type: 'force',
                            effect: 'force',
                            animationDuration: 1000
                        });
                    });
                },
                handleResize() {
                    if (this.graph) {
                        this.graph.resize();
                    }
                },
                exportGraph() {
                    if (!this.graph) return;
                    
                    const image = this.graph.getDataURL({ 
                        pixelRatio: 2, 
                        backgroundColor: '#f8f9fa' 
                    });
                    
                    const link = document.createElement('a');
                    link.download = '故障知识图谱.png';
                    link.href = image;
                    link.click();
                },
                resetLayout() {
                    if (!this.graph) return;
                    
                    // 清空固定节点
                    this.fixedNodes.clear();
                    
                    // 重新布局
                    this.graph.dispatchAction({
                        type: 'force',
                        effect: 'force',
                        animationDuration: 1000
                    });
                    
                    this.$message.info('布局已重置');
                },
                searchNode() {
                    if (!this.graph || !this.searchKeyword) return;
                    
                    const node = this.nodes.find(n => n.name.includes(this.searchKeyword));
                    if (node) {
                        this.graph.dispatchAction({
                            type: 'focusNodeAdjacency',
                            dataIndex: this.nodes.indexOf(node)
                        });
                        
                        this.$message.success(`找到节点: ${node.name}`);
                    } else {
                        this.$message.warning('未找到匹配的节点');
                    }
                },
                getCategoryName(category) {
                    const categories = ['故障', '设备', '原因', '解决方案', '症状', '维护项', '其他'];
                    return categories[category] || '未知';
                },
                getRelatedLinks(nodeId) {
                    return this.links.filter(link => link.source === nodeId || link.target === nodeId);
                },
                getNodeName(nodeId) {
                    const node = this.nodes.find(n => n.id === nodeId);
                    return node ? node.name : nodeId;
                }
            },
            mounted() {
                this.initGraph();
            },
            beforeDestroy() {
                window.removeEventListener('resize', this.handleResize);
                if (this.graph) {
                    this.graph.dispose();
                }
            }
        };

        // 系统维护组件
        const SystemMaintenance = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main>
                            <div class="page-title">
                                <i class="el-icon-star-on"></i>
                                <span>系统维护</span>
                            </div>
                            
                            <!-- 系统状态 -->
                            <el-card shadow="hover" style="margin-bottom: 20px;">
                                <template slot="header">
                                    <div style="font-weight: 600;">系统状态</div>
                                </template>
                                <el-row :gutter="20">
                                    <el-col :span="6">
                                        <el-card class="status-card" body-style="padding: 15px;">
                                            <div class="status-item">
                                                <div class="status-label">系统状态</div>
                                                <div class="status-value" :class="systemStatusClass">
                                                    {{ systemStatusText }}
                                                </div>
                                            </div>
                                        </el-card>
                                    </el-col>
                                    <el-col :span="6">
                                        <el-card class="status-card" body-style="padding: 15px;">
                                            <div class="status-item">
                                                <div class="status-label">CPU使用率</div>
                                                <div class="status-value">{{ systemInfo.cpuUsage }}%</div>
                                            </div>
                                        </el-card>
                                    </el-col>
                                    <el-col :span="6">
                                        <el-card class="status-card" body-style="padding: 15px;">
                                            <div class="status-item">
                                                <div class="status-label">内存使用率</div>
                                                <div class="status-value">{{ systemInfo.memoryUsage }}%</div>
                                            </div>
                                        </el-card>
                                    </el-col>
                                    <el-col :span="6">
                                        <el-card class="status-card" body-style="padding: 15px;">
                                            <div class="status-item">
                                                <div class="status-label">磁盘使用率</div>
                                                <div class="status-value">{{ systemInfo.diskUsage }}%</div>
                                            </div>
                                        </el-card>
                                    </el-col>
                                </el-row>
                            </el-card>
                            
                            <!-- 数据库维护 -->
                            <el-card shadow="hover" style="margin-bottom: 20px;">
                                <template slot="header">
                                    <div style="font-weight: 600;">数据库维护</div>
                                </template>
                                <el-form :inline="true" class="database-form">
                                    <el-form-item label="备份类型">
                                        <el-select v-model="backupType" placeholder="选择备份类型">
                                            <el-option label="全量备份" value="full"></el-option>
                                            <el-option label="增量备份" value="incremental"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="备份文件名">
                                        <el-input v-model="backupFileName" placeholder="输入备份文件名"></el-input>
                                    </el-form-item>
                                    <el-form-item>
                                        <el-button type="primary" @click="backupDatabase">备份数据库</el-button>
                                        <el-button type="warning" @click="openRestoreDialog">恢复数据库</el-button>
                                        <el-button @click="optimizeDatabase">优化数据库</el-button>
                                    </el-form-item>
                                </el-form>
                                <div class="backup-list" style="margin-top: 20px;">
                                    <el-table :data="backupFiles" style="width: 100%" border>
                                        <el-table-column prop="fileName" label="文件名"></el-table-column>
                                        <el-table-column prop="size" label="大小"></el-table-column>
                                        <el-table-column prop="createTime" label="创建时间" width="180"></el-table-column>
                                        <el-table-column label="操作" width="150">
                                            <template slot-scope="scope">
                                                <el-button size="small" @click="downloadBackup(scope.row.fileName)">下载</el-button>
                                                <el-button type="danger" size="small" @click="deleteBackup(scope.row.fileName)">删除</el-button>
                                            </template>
                                        </el-table-column>
                                    </el-table>
                                </div>
                            </el-card>
                            
                            <!-- 系统日志 -->
                            <el-card shadow="hover" style="margin-bottom: 20px;">
                                <template slot="header">
                                    <div style="font-weight: 600;">系统日志</div>
                                </template>
                                <el-form :inline="true" class="log-form">
                                    <el-form-item label="日志级别">
                                        <el-select v-model="logLevel" placeholder="选择日志级别">
                                            <el-option label="全部" value=""></el-option>
                                            <el-option label="DEBUG" value="debug"></el-option>
                                            <el-option label="INFO" value="info"></el-option>
                                            <el-option label="WARN" value="warn"></el-option>
                                            <el-option label="ERROR" value="error"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="时间范围">
                                        <el-date-picker
                                            v-model="logTimeRange"
                                            type="daterange"
                                            range-separator="至"
                                            start-placeholder="开始日期"
                                            end-placeholder="结束日期"
                                        ></el-date-picker>
                                    </el-form-item>
                                    <el-form-item>
                                        <el-button type="primary" @click="loadLogs">查询</el-button>
                                        <el-button @click="clearLogs">清空日志</el-button>
                                        <el-button @click="exportLogs">导出日志</el-button>
                                    </el-form-item>
                                </el-form>
                                <div class="log-content" style="margin-top: 20px;">
                                    <el-table :data="logs" style="width: 100%" border>
                                        <el-table-column prop="time" label="时间" width="180"></el-table-column>
                                        <el-table-column prop="level" label="级别" width="100">
                                            <template slot-scope="scope">
                                                <el-tag :type="getLogLevelTag(scope.row.level)">{{ scope.row.level }}</el-tag>
                                            </template>
                                        </el-table-column>
                                        <el-table-column prop="message" label="内容"></el-table-column>
                                    </el-table>
                                    <div class="pagination" style="margin-top: 10px;">
                                        <el-pagination
                                            @size-change="handleLogSizeChange"
                                            @current-change="handleLogCurrentChange"
                                            :current-page="logPageNum"
                                            :page-sizes="[10, 20, 50, 100]"
                                            :page-size="logPageSize"
                                            layout="total, sizes, prev, pager, next, jumper"
                                            :total="logTotal"
                                        ></el-pagination>
                                    </div>
                                </div>
                            </el-card>
                            
                            <!-- 系统操作 -->
                            <el-card shadow="hover">
                                <template slot="header">
                                    <div style="font-weight: 600;">系统操作</div>
                                </template>
                                <el-row :gutter="20">
                                    <el-col :span="6">
                                        <el-button type="primary" @click="restartSystem" style="width: 100%;">
                                            <i class="el-icon-refresh"></i> 重启系统
                                        </el-button>
                                    </el-col>
                                    <el-col :span="6">
                                        <el-button type="warning" @click="clearCache" style="width: 100%;">
                                            <i class="el-icon-delete"></i> 清除缓存
                                        </el-button>
                                    </el-col>
                                    <el-col :span="6">
                                        <el-button type="info" @click="syncData" style="width: 100%;">
                                            <i class="el-icon-refresh"></i> 同步数据
                                        </el-button>
                                    </el-col>
                                    <el-col :span="6">
                                        <el-button type="danger" @click="shutdownSystem" style="width: 100%;">
                                            <i class="el-icon-close"></i> 关闭系统
                                        </el-button>
                                    </el-col>
                                </el-row>
                            </el-card>
                            
                            <!-- 数据库恢复对话框 -->
                            <el-dialog title="恢复数据库" :visible.sync="restoreDialogVisible" width="500px">
                                <el-form :model="restoreForm" label-width="100px">
                                    <el-form-item label="备份文件">
                                        <el-select v-model="restoreForm.backupFile" placeholder="选择备份文件">
                                            <el-option v-for="file in backupFiles" :key="file.fileName" :label="file.fileName" :value="file.fileName"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="恢复方式">
                                        <el-radio-group v-model="restoreForm.restoreMode">
                                            <el-radio label="覆盖">覆盖现有数据</el-radio>
                                            <el-radio label="增量">增量恢复</el-radio>
                                        </el-radio-group>
                                    </el-form-item>
                                </el-form>
                                <div slot="footer" class="dialog-footer">
                                    <el-button @click="restoreDialogVisible = false">取消</el-button>
                                    <el-button type="primary" @click="restoreDatabase">恢复</el-button>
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
                    // 系统状态
                    systemStatus: 'running',
                    systemInfo: {
                        cpuUsage: 35,
                        memoryUsage: 60,
                        diskUsage: 45
                    },
                    
                    // 数据库备份
                    backupType: 'full',
                    backupFileName: '',
                    backupFiles: [],
                    
                    // 系统日志
                    logLevel: '',
                    logTimeRange: '',
                    logs: [],
                    logPageNum: 1,
                    logPageSize: 20,
                    logTotal: 0,
                    
                    // 数据库恢复
                    restoreDialogVisible: false,
                    restoreForm: {
                        backupFile: '',
                        restoreMode: '覆盖'
                    }
                };
            },
            computed: {
                systemStatusText() {
                    const statusMap = {
                        'running': '运行中',
                        'stopped': '已停止',
                        'error': '错误',
                        'starting': '启动中',
                        'stopping': '停止中'
                    };
                    return statusMap[this.systemStatus] || '未知';
                },
                systemStatusClass() {
                    const classMap = {
                        'running': 'status-running',
                        'stopped': 'status-stopped',
                        'error': 'status-error',
                        'starting': 'status-starting',
                        'stopping': 'status-stopping'
                    };
                    return classMap[this.systemStatus] || 'status-unknown';
                }
            },
            methods: {
                // 加载系统状态
                loadSystemStatus() {
                    this.$http.get('/api/system-maintenance/status')
                        .then(response => {
                            this.systemStatus = response.data.status;
                            this.systemInfo = response.data.systemInfo;
                        })
                        .catch(error => {
                            console.error('加载系统状态失败:', error);
                            this.$message.error('加载系统状态失败');
                        });
                },
                
                // 数据库备份
                backupDatabase() {
                    if (!this.backupFileName) {
                        this.$message.error('请输入备份文件名');
                        return;
                    }
                    
                    this.$http.post('/api/system-maintenance/backup', {
                        type: this.backupType,
                        fileName: this.backupFileName
                    })
                    .then(response => {
                        this.$message.success('数据库备份成功');
                        this.loadBackupFiles();
                    })
                    .catch(error => {
                        console.error('数据库备份失败:', error);
                        this.$message.error('数据库备份失败');
                    });
                },
                
                // 加载备份文件列表
                loadBackupFiles() {
                    this.$http.get('/api/system-maintenance/backup-files')
                        .then(response => {
                            this.backupFiles = response.data;
                        })
                        .catch(error => {
                            console.error('加载备份文件失败:', error);
                            this.$message.error('加载备份文件失败');
                        });
                },
                
                // 下载备份文件
                downloadBackup(fileName) {
                    window.open(`/api/system-maintenance/download-backup?fileName=${fileName}`);
                },
                
                // 删除备份文件
                deleteBackup(fileName) {
                    this.$confirm('确定要删除这个备份文件吗？', '提示', {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    })
                    .then(() => {
                        this.$http.delete(`/api/system-maintenance/delete-backup?fileName=${fileName}`)
                            .then(response => {
                                this.$message.success('删除成功');
                                this.loadBackupFiles();
                            })
                            .catch(error => {
                                console.error('删除备份文件失败:', error);
                                this.$message.error('删除备份文件失败');
                            });
                    })
                    .catch(() => {});
                },
                
                // 打开恢复对话框
                openRestoreDialog() {
                    this.loadBackupFiles();
                    this.restoreForm = {
                        backupFile: '',
                        restoreMode: '覆盖'
                    };
                    this.restoreDialogVisible = true;
                },
                
                // 恢复数据库
                restoreDatabase() {
                    if (!this.restoreForm.backupFile) {
                        this.$message.error('请选择备份文件');
                        return;
                    }
                    
                    this.$confirm('恢复数据库将覆盖现有数据，确定继续吗？', '警告', {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'danger'
                    })
                    .then(() => {
                        this.$http.post('/api/system-maintenance/restore', {
                            backupFile: this.restoreForm.backupFile,
                            restoreMode: this.restoreForm.restoreMode
                        })
                        .then(response => {
                            this.$message.success('数据库恢复成功');
                            this.restoreDialogVisible = false;
                        })
                        .catch(error => {
                            console.error('数据库恢复失败:', error);
                            this.$message.error('数据库恢复失败');
                        });
                    })
                    .catch(() => {});
                },
                
                // 优化数据库
                optimizeDatabase() {
                    this.$http.post('/api/system-maintenance/optimize')
                        .then(response => {
                            this.$message.success('数据库优化成功');
                        })
                        .catch(error => {
                            console.error('数据库优化失败:', error);
                            this.$message.error('数据库优化失败');
                        });
                },
                
                // 加载系统日志
                loadLogs() {
                    this.$http.get('/api/system-maintenance/logs', {
                        params: {
                            level: this.logLevel,
                            startTime: this.logTimeRange ? this.logTimeRange[0] : '',
                            endTime: this.logTimeRange ? this.logTimeRange[1] : '',
                            pageNum: this.logPageNum,
                            pageSize: this.logPageSize
                        }
                    })
                    .then(response => {
                        this.logs = response.data.list;
                        this.logTotal = response.data.total;
                    })
                    .catch(error => {
                        console.error('加载系统日志失败:', error);
                        this.$message.error('加载系统日志失败');
                    });
                },
                
                // 清空日志
                clearLogs() {
                    this.$confirm('确定要清空所有系统日志吗？', '提示', {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    })
                    .then(() => {
                        this.$http.post('/api/system-maintenance/clear-logs')
                            .then(response => {
                                this.$message.success('日志清空成功');
                                this.loadLogs();
                            })
                            .catch(error => {
                                console.error('清空日志失败:', error);
                                this.$message.error('清空日志失败');
                            });
                    })
                    .catch(() => {});
                },
                
                // 导出日志
                exportLogs() {
                    window.open('/api/system-maintenance/export-logs');
                },
                
                // 系统操作
                restartSystem() {
                    this.$confirm('确定要重启系统吗？', '警告', {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    })
                    .then(() => {
                        this.$http.post('/api/system-maintenance/restart')
                            .then(response => {
                                this.$message.success('系统重启指令已发送');
                            })
                            .catch(error => {
                                console.error('系统重启失败:', error);
                                this.$message.error('系统重启失败');
                            });
                    })
                    .catch(() => {});
                },
                
                clearCache() {
                    this.$http.post('/api/system-maintenance/clear-cache')
                        .then(response => {
                            this.$message.success('缓存清除成功');
                        })
                        .catch(error => {
                            console.error('清除缓存失败:', error);
                            this.$message.error('清除缓存失败');
                        });
                },
                
                syncData() {
                    this.$http.post('/api/system-maintenance/sync-data')
                        .then(response => {
                            this.$message.success('数据同步成功');
                        })
                        .catch(error => {
                            console.error('数据同步失败:', error);
                            this.$message.error('数据同步失败');
                        });
                },
                
                shutdownSystem() {
                    this.$confirm('确定要关闭系统吗？', '危险', {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'danger'
                    })
                    .then(() => {
                        this.$http.post('/api/system-maintenance/shutdown')
                            .then(response => {
                                this.$message.success('系统关闭指令已发送');
                            })
                            .catch(error => {
                                console.error('系统关闭失败:', error);
                                this.$message.error('系统关闭失败');
                            });
                    })
                    .catch(() => {});
                },
                
                // 日志分页
                handleLogSizeChange(size) {
                    this.logPageSize = size;
                    this.loadLogs();
                },
                
                handleLogCurrentChange(current) {
                    this.logPageNum = current;
                    this.loadLogs();
                },
                
                // 获取日志级别标签
                getLogLevelTag(level) {
                    const tagMap = {
                        'DEBUG': 'info',
                        'INFO': 'success',
                        'WARN': 'warning',
                        'ERROR': 'danger'
                    };
                    return tagMap[level] || 'info';
                }
            },
            mounted() {
                this.loadSystemStatus();
                this.loadBackupFiles();
                this.loadLogs();
            }
        };

        // Codex fix: bind legacy Vue pages to real REST data and keep dashboard/list state synchronized.
