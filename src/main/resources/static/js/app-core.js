
        // 工具函数
        const utils = {
            // 格式化时间
            formatDate(date) {
                if (!date) return '';
                const d = new Date(date);
                return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')} ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}:${String(d.getSeconds()).padStart(2, '0')}`;
            },
            
            // 生成唯一ID
            generateId() {
                return Date.now().toString(36) + Math.random().toString(36).substr(2);
            }
        };
        
        // 网络请求封装
        const http = {
            request(method, url, data, options) {
                return new Promise((resolve, reject) => {
                    const opts = options || {};
                    const finalUrl = opts.params ? `${url}${url.indexOf('?') === -1 ? '?' : '&'}${CodexApi.toQuery(opts.params)}` : url;
                    const xhr = new XMLHttpRequest();
                    const parseResponse = function() {
                        const text = (xhr.responseText || '').trim();
                        const contentType = xhr.getResponseHeader('Content-Type') || '';
                        if (!text) {
                            return null;
                        }
                        if (contentType.indexOf('application/json') > -1) {
                            return JSON.parse(text);
                        }
                        try {
                            return JSON.parse(text);
                        } catch (e) {
                            if (text === 'success') {
                                return { success: true, code: xhr.status, message: '操作成功', data: null };
                            }
                            if (text === 'fail' || text === 'error') {
                                return { success: false, code: xhr.status, message: '操作失败', data: null };
                            }
                            return {
                                success: xhr.status >= 200 && xhr.status < 300,
                                code: xhr.status,
                                message: text,
                                data: null,
                                raw: text
                            };
                        }
                    };
                    xhr.onreadystatechange = function() {
                        if (xhr.readyState === 4) {
                            if (xhr.status === 401 && finalUrl.indexOf('/api/auth/') === -1) {
                                clearClientSession();
                                window.location.hash = '#/login';
                            }
                            if (xhr.status >= 200 && xhr.status < 300) {
                                try {
                                    resolve({ data: parseResponse() });
                                } catch (e) {
                                    reject(new Error('响应数据格式错误: ' + (xhr.responseText || 'empty response')));
                                }
                            } else {
                                try {
                                    const parsed = parseResponse();
                                    if (xhr.status === 403 && parsed && parsed.message
                                            && parsed.message.indexOf('安全令牌') !== -1) {
                                        CodexCsrf.clear();
                                    }
                                    const message = parsed && parsed.message ? parsed.message : `请求失败: ${xhr.status}`;
                                    const error = new Error(message);
                                    error.response = { data: parsed };
                                    reject(error);
                                } catch (e) {
                                    reject(new Error(`请求失败: ${xhr.status}`));
                                }
                            }
                        }
                    };
                    xhr.onerror = function() {
                        reject(new Error('网络异常或服务不可用'));
                    };
                    const sendRequest = token => {
                        xhr.open(method, finalUrl, true);
                        if (!opts.isFormData) xhr.setRequestHeader('Content-Type', 'application/json');
                        if (token) xhr.setRequestHeader('X-CSRF-Token', token);
                        xhr.send(data === undefined ? null : (opts.isFormData ? data : JSON.stringify(data)));
                    };
                    if (['GET', 'HEAD', 'OPTIONS'].indexOf(method.toUpperCase()) === -1) {
                        CodexCsrf.getToken().then(sendRequest).catch(reject);
                    } else {
                        sendRequest(null);
                    }
                });
            },

            post(url, data, options) {
                return this.request('POST', url, data, options);
            },
            
            get(url, options) {
                return this.request('GET', url, undefined, options);
            },

            put(url, data, options) {
                return this.request('PUT', url, data, options);
            },

            delete(url, options) {
                return this.request('DELETE', url, undefined, options);
            },
            
            // 上传文件
            upload(url, file, onProgress) {
                return new Promise((resolve, reject) => {
                    const formData = new FormData();
                    formData.append('image', file);
                    
                    const xhr = new XMLHttpRequest();
                    xhr.open('POST', url, true);
                    
                    if (onProgress) {
                        xhr.upload.addEventListener('progress', function(e) {
                            if (e.lengthComputable) {
                                const percent = Math.round((e.loaded / e.total) * 100);
                                onProgress(percent);
                            }
                        });
                    }
                    
                    xhr.onreadystatechange = function() {
                        if (xhr.readyState === 4) {
                            if (xhr.status === 200) {
                                try {
                                    resolve({ data: JSON.parse(xhr.responseText) });
                                } catch (e) {
                                    reject(new Error('响应数据格式错误'));
                                }
                            } else {
                                reject(new Error(`上传失败: ${xhr.status}`));
                            }
                        }
                    };
                    
                    CodexCsrf.getToken().then(token => {
                        xhr.setRequestHeader('X-CSRF-Token', token);
                        xhr.send(formData);
                    }).catch(reject);
                });
            }
        };
        
        // 扩展Vue原型
        Vue.prototype.$http = http;
        Vue.prototype.$utils = utils;
        
        // 登录组件
        const Login = {};

        // 侧边栏组件
        const Sidebar = {
            template: `
                <el-aside width="200px">
                    <div class="sidebar-shell">
                        <div class="sidebar-brand">
                            <div class="sidebar-brand-label">Industrial Insight</div>
                            <div class="sidebar-brand-title">工业数据异常检测系统</div>
                            <div class="sidebar-brand-subtitle">聚合监测、告警、维修与报表模块，帮助团队快速定位风险与处置优先级。</div>
                            <div class="sidebar-brand-status">系统在线</div>
                        </div>
                        <el-menu router :default-active="activeIndex" class="el-menu-vertical-demo sidebar-menu">
                            <el-menu-item index="/workbench">
                                <i class="el-icon-menu"></i>
                                <span slot="title">我的工作台</span>
                            </el-menu-item>
                            <el-menu-item index="/dashboard" v-if="isLeaderOrAdmin">
                                <i class="el-icon-data-analysis"></i>
                                <span slot="title">全局仪表盘</span>
                            </el-menu-item>
                            <el-submenu index="monitoring" v-if="isOperatorOrMaintenanceOrLeader">
                                <template slot="title">
                                    <i class="el-icon-view"></i>
                                    <span>监控中心</span>
                                </template>
                                <el-menu-item index="/time-series">
                                    <i class="el-icon-date"></i>
                                    <span>时序数据异常检测</span>
                                </el-menu-item>
                                <el-menu-item index="/image">
                                    <i class="el-icon-picture"></i>
                                    <span>图像异常检测</span>
                                </el-menu-item>
                                <el-menu-item index="/device-status">
                                    <i class="el-icon-setting"></i>
                                    <span>设备状态监控</span>
                                </el-menu-item>
                                <el-menu-item index="/hardware-access">
                                    <i class="el-icon-connection"></i>
                                    <span>真实设备接入</span>
                                </el-menu-item>
                            </el-submenu>
                            <el-menu-item index="/alert">
                                <i class="el-icon-warning"></i>
                                <span slot="title">告警中心</span>
                            </el-menu-item>
                            <el-submenu index="maintenance" v-if="isMaintenanceOrLeaderOrAdmin">
                                <template slot="title">
                                    <i class="el-icon-setting"></i>
                                    <span>维修管理</span>
                                </template>
                                <el-menu-item index="/knowledge-graph">
                                    <i class="el-icon-star-off"></i>
                                    <span>故障知识图谱</span>
                                </el-menu-item>
                                <el-menu-item index="/fault-diagnosis">
                                  <i class="el-icon-search"></i>
                                    <span>故障诊断</span>
                                </el-menu-item>
                                <el-menu-item index="/maintenance-execution">
                                    <i class="el-icon-setting"></i>
                                    <span>维修执行</span>
                                </el-menu-item>
                                <el-menu-item index="/maintenance-records">
                                    <i class="el-icon-document"></i>
                                    <span>维修记录</span>
                                </el-menu-item>
                            </el-submenu>
                            <el-menu-item index="/tasks" v-if="isOperatorOrMaintenanceOrLeader">
                                <i class="el-icon-tickets"></i>
                                <span slot="title">任务管理</span>
                            </el-menu-item>
                            <el-menu-item index="/reports" v-if="isLeaderOrAdmin">
                                <i class="el-icon-news"></i>
                                <span slot="title">统计报表</span>
                            </el-menu-item>
                            <el-submenu index="admin" v-if="isAdmin">
                                <template slot="title">
                                    <i class="el-icon-setting"></i>
                                    <span>系统管理</span>
                                </template>
                                <el-menu-item index="/admin/users">
                                  <i class="el-icon-service"></i>
                                    <span>用户管理</span>
                                </el-menu-item>
                                <el-menu-item index="/admin/devices">
                                    <i class="el-icon-setting"></i>
                                    <span>设备管理</span>
                                </el-menu-item>
                                <el-menu-item index="/admin/sensors">
                                    <i class="el-icon-share"></i>
                                    <span>传感器管理</span>
                                </el-menu-item>
                                <el-menu-item index="/admin/alert-threshold">
                                    <i class="el-icon-warning"></i>
                                    <span>预警阈值</span>
                                </el-menu-item>
                                <el-menu-item index="/admin/workshop-layout">
                                    <i class="el-icon-location"></i>
                                    <span>车间布局</span>
                                </el-menu-item>
                                <el-menu-item index="/admin/system-config">
                                    <i class="el-icon-setting"></i>
                                    <span>系统配置</span>
                                </el-menu-item>
                                <el-menu-item index="/admin/system-maintenance">
                                    <i class="el-icon-setting"></i>
                                    <span>系统维护</span>
                                </el-menu-item>
                            </el-submenu>
                        </el-menu>
                    </div>
                </el-aside>
            `,
            computed: {
                activeIndex() {
                    return this.$route.path;
                },
                isAdmin() {
                    return RoleAccess.current() === RoleAccess.ADMIN;
                },
                isMaintenanceOrLeaderOrAdmin() {
                    return RoleAccess.hasAny([RoleAccess.ADMIN, RoleAccess.LEADER, RoleAccess.MAINTENANCE]);
                },
                isOperatorOrMaintenanceOrLeader() {
                    return RoleAccess.hasAny([RoleAccess.ADMIN, RoleAccess.LEADER, RoleAccess.MAINTENANCE, RoleAccess.OPERATOR]);
                },
                isLeaderOrAdmin() {
                    return RoleAccess.hasAny([RoleAccess.ADMIN, RoleAccess.LEADER]);
                }
            }
        };
        
        // 仪表盘组件
