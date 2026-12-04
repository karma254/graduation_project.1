        const Alert = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main class="alert-center">
                            <header class="alert-center-heading">
                                <div>
                                    <h1 ref="alertHeading" tabindex="-1">告警中心</h1>
                                    <p>最近 10 条及全部未关闭告警</p>
                                </div>
                                <div class="alert-center-actions">
                                    <el-button size="small" icon="el-icon-refresh" @click="refreshAlerts()" :loading="refreshPending">刷新</el-button>
                                    <el-dropdown v-if="canManageTasks" trigger="click" placement="bottom-end" @command="handleAllAlerts">
                                        <el-button size="small" :disabled="closingAllAlerts || diagnosingAlertId !== null || !!submittingAlertAction" :loading="closingAllAlerts">更多操作 <i class="el-icon-arrow-down"></i></el-button>
                                        <el-dropdown-menu slot="dropdown">
                                            <el-dropdown-item command="close-all" :disabled="unhandledAlerts + processingAlerts === 0">批量关闭全部未关闭告警</el-dropdown-item>
                                        </el-dropdown-menu>
                                    </el-dropdown>
                                </div>
                            </header>

                            <section class="alert-center-stats" aria-label="全量告警统计">
                                <div class="alert-center-stat"><span>未处理</span><strong>{{ statsLoaded ? unhandledAlerts : '—' }}</strong></div>
                                <div class="alert-center-stat"><span>处理中</span><strong>{{ statsLoaded ? processingAlerts : '—' }}</strong></div>
                                <div class="alert-center-stat"><span>今日新增</span><strong>{{ statsLoaded ? todayAlerts : '—' }}</strong></div>
                                <p class="alert-center-stat-note" :class="{'has-error': statsError}">{{ statsError ? (statsLoaded ? '全量统计刷新失败，显示上次结果' : '全量统计暂不可用') : '全量统计 · 不受列表筛选影响' }}</p>
                            </section>

                            <section class="alert-center-panel" aria-label="告警列表">
                                <el-form class="alert-center-filters" :inline="true" :model="filterForm" size="small" @submit.native.prevent="filterAlerts()">
                                    <el-form-item label="设备" for="alert-device-filter">
                                        <el-input id="alert-device-filter" v-model="filterForm.deviceKeyword" placeholder="名称、编码或设备 ID" clearable @keydown.enter.native.prevent="filterAlerts()"></el-input>
                                    </el-form-item>
                                    <el-form-item label="级别">
                                        <el-select v-model="filterForm.level" placeholder="全部级别" aria-label="告警级别" clearable>
                                            <el-option label="严重" value="严重"></el-option>
                                            <el-option label="中等" value="中等"></el-option>
                                            <el-option label="轻微" value="轻微"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="状态">
                                        <el-select v-model="filterForm.status" placeholder="全部状态" aria-label="告警状态" clearable>
                                            <el-option label="未处理" value="未处理"></el-option>
                                            <el-option label="处理中" value="处理中"></el-option>
                                            <el-option label="已处理" value="已处理"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="时间范围" class="alert-center-date">
                                        <el-date-picker v-model="filterForm.dateRange" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期"></el-date-picker>
                                    </el-form-item>
                                    <el-form-item>
                                        <el-button type="primary" native-type="submit">筛选</el-button>
                                        <el-button @click="resetFilter">重置</el-button>
                                    </el-form-item>
                                </el-form>
                                <div v-if="listError" class="alert-center-notice" role="status">
                                    <span>{{ originalAlerts.length ? '刷新失败，列表暂显示上次结果。' : '告警列表加载失败。' }}</span>
                                    <el-button type="text" @click="refreshAlerts()" :disabled="refreshPending">重试</el-button>
                                </div>
                                <el-table :data="alerts" row-key="id" size="medium" style="width: 100%" v-loading="loading" :empty-text="alertEmptyText">
                                    <el-table-column prop="level" label="级别" width="92">
                                        <template slot-scope="{ row }"><span class="alert-level-label" :class="'alert-level-' + getLevelType(row.level)">{{ row.level }}</span></template>
                                    </el-table-column>
                                    <el-table-column label="设备" min-width="160">
                                        <template slot-scope="{ row }">
                                            <span class="alert-device-name">{{ row.deviceTitle }}</span>
                                            <small v-if="row.deviceCode && row.deviceCode !== row.deviceTitle" class="alert-device-code">{{ row.deviceCode }}</small>
                                        </template>
                                    </el-table-column>
                                    <el-table-column prop="anomalyType" label="异常指标" min-width="132" show-overflow-tooltip></el-table-column>
                                    <el-table-column label="状态" width="96">
                                        <template slot-scope="{ row }"><span class="alert-status-label" :class="'alert-status-' + row.statusCode">{{ row.status }}</span></template>
                                    </el-table-column>
                                    <el-table-column label="发生时间" width="174">
                                        <template slot-scope="{ row }"><span class="alert-time">{{ formatAlertTime(row.createTime) }}</span></template>
                                    </el-table-column>
                                    <el-table-column label="操作" width="104">
                                        <template slot-scope="{ row }"><el-button type="text" size="small" :aria-label="'查看详情，' + row.deviceTitle + '，告警 ' + row.id" @click="viewAlertChain(row, $event)">查看详情</el-button></template>
                                    </el-table-column>
                                </el-table>
                                <div v-if="filteredAlerts.length" class="alert-center-pagination">
                                    <el-pagination background layout="total, sizes, prev, pager, next" :total="filteredAlerts.length" :page-sizes="[5, 10, 20, 50]" :page-size="pageSize" :current-page="pageNum" @size-change="handleSizeChange" @current-change="handleCurrentChange"></el-pagination>
                                </div>
                            </section>

                            <el-dialog ref="alertDetailDialog" title="告警详情" :visible.sync="traceDialogVisible" custom-class="alert-detail-drawer" width="560px" append-to-body :close-on-click-modal="false" :close-on-press-escape="!submittingAlertAction" :show-close="!submittingAlertAction" @close="closeAlertDetail" @closed="restoreAlertFocus" @open="focusAlertDrawer" @keydown.tab.native="trapAlertDrawerFocus">
                                <div v-if="detailLoading" class="alert-detail-message" role="status">正在读取告警详情…</div>
                                <div v-else-if="detailError" class="alert-detail-message" role="status">
                                    <p>{{ detailError }}</p>
                                    <el-button v-if="detailRetry" size="small" @click="openAlertFromRoute()">重试</el-button>
                                </div>
                                <div v-else-if="tracedAlert" class="alert-detail-content">
                                    <div class="alert-detail-identity">
                                        <div class="alert-detail-tags"><span class="alert-level-label" :class="'alert-level-' + getLevelType(tracedAlert.level)">{{ tracedAlert.level }}</span><span class="alert-status-label" :class="'alert-status-' + tracedAlert.statusCode">{{ tracedAlert.status }}</span></div>
                                        <h2>{{ tracedAlert.anomalyType }}</h2>
                                        <p>{{ tracedAlert.deviceTitle }} <span v-if="tracedAlert.deviceCode && tracedAlert.deviceCode !== tracedAlert.deviceTitle">· {{ tracedAlert.deviceCode }}</span></p>
                                        <p class="alert-detail-meta">告警 #{{ tracedAlert.id }} <span v-if="tracedAlert.deviceId">· 设备 #{{ tracedAlert.deviceId }}</span> · {{ formatAlertTime(tracedAlert.createTime) }}</p>
                                    </div>
                                    <section class="alert-detail-section">
                                        <h3>异常证据</h3>
                                        <dl class="alert-detail-evidence">
                                            <div><dt>异常值</dt><dd>{{ formatAlertEvidenceValue(tracedAlert) }}</dd></div>
                                            <div><dt>告警触发时记录的范围</dt><dd>{{ tracedAlert.normalRange || '未记录' }}</dd></div>
                                            <div><dt>事件时间</dt><dd>{{ formatAlertTime(tracedAlert.anomalyTime) }}</dd></div>
                                        </dl>
                                        <p>{{ tracedAlert.alertContent || tracedAlert.alertMessage || '暂无异常说明' }}</p>
                                    </section>
                                    <section v-if="savedDiagnosisState !== 'hidden'" class="alert-detail-section">
                                        <h3>已存诊断</h3>
                                        <p v-if="savedDiagnosisState === 'loading'" class="alert-detail-muted" role="status">正在读取已存诊断…</p>
                                        <p v-else-if="savedDiagnosisState === 'empty'" class="alert-detail-muted" role="status">暂无已存诊断</p>
                                        <p v-else-if="savedDiagnosisState === 'denied'" class="alert-detail-muted" role="status">当前账号无权查看已存诊断。</p>
                                        <div v-else-if="savedDiagnosisState === 'error'" class="alert-detail-notice" role="status">
                                            <span>已存诊断加载失败。</span>
                                            <el-button type="text" @click="loadSavedAlertDiagnosis(tracedAlert.id, detailRequestVersion)">重试</el-button>
                                        </div>
                                        <div v-else-if="savedDiagnosis" class="alert-detail-diagnosis">
                                            <dl class="alert-detail-record">
                                                <dt>诊断时间</dt><dd>{{ formatAlertTime(savedDiagnosis.time) }}</dd>
                                            </dl>
                                            <h4>知识图谱候选故障</h4>
                                            <ul v-if="savedDiagnosis.faults.length">
                                                <li v-for="(fault, index) in savedDiagnosis.faults" :key="index">
                                                    <strong>{{ fault.name }}</strong>
                                                    <p v-if="fault.symptoms" class="alert-detail-muted">匹配症状 · {{ fault.symptoms }}</p>
                                                </li>
                                            </ul>
                                            <p v-if="savedDiagnosis.faultsUnreadable" class="alert-detail-muted">部分或全部候选故障记录无法读取。</p>
                                            <p v-else-if="!savedDiagnosis.faults.length" class="alert-detail-muted">未记录候选故障</p>
                                            <h4>维修建议</h4>
                                            <ul v-if="savedDiagnosis.solutions.length">
                                                <li v-for="(solution, index) in savedDiagnosis.solutions" :key="index">
                                                    <strong>{{ solution.name }}</strong>
                                                    <p v-if="solution.description" class="alert-detail-muted">{{ solution.description }}</p>
                                                </li>
                                            </ul>
                                            <p v-if="savedDiagnosis.solutionsUnreadable" class="alert-detail-muted">部分或全部维修建议记录无法读取。</p>
                                            <p v-else-if="!savedDiagnosis.solutions.length" class="alert-detail-muted">未记录维修建议</p>
                                        </div>
                                    </section>
                                    <section ref="alertRelatedTasks" class="alert-detail-section" tabindex="-1" aria-label="关联工单">
                                        <h3>关联工单</h3>
                                        <p v-if="traceLoading" class="alert-detail-muted" role="status">正在读取关联工单…</p>
                                        <div v-else-if="traceError" class="alert-detail-notice" role="status">
                                            <span>{{ traceError }}</span>
                                            <el-button v-if="traceRetry" type="text" @click="loadRelatedAlertTasks(tracedAlert.id, detailRequestVersion)">重试</el-button>
                                        </div>
                                        <p v-else-if="!relatedTasks.length" class="alert-detail-muted">暂无可查看的关联工单</p>
                                        <ul v-else class="alert-detail-tasks">
                                            <li v-for="task in relatedTasks" :key="task.id">
                                                <div>
                                                    <strong>{{ task.taskName || '工单 #' + task.id }}</strong>
                                                    <small v-if="task.processStageLabel">进度 · {{ task.processStageLabel }}</small>
                                                    <small v-if="relatedTaskAssignee(task)">负责人 · {{ relatedTaskAssignee(task) }}</small>
                                                </div>
                                                <router-link :to="{ path: '/tasks', query: { taskId: String(task.id) } }">查看时间线</router-link>
                                            </li>
                                        </ul>
                                    </section>
                                    <section class="alert-detail-section">
                                        <h3>处理记录</h3>
                                        <dl v-if="tracedAlert.handler || tracedAlert.handleTime || tracedAlert.handleRemark" class="alert-detail-record">
                                            <dt>处理人</dt><dd>{{ tracedAlert.handler || '未记录' }}</dd>
                                            <dt>处理时间</dt><dd>{{ formatAlertTime(tracedAlert.handleTime) }}</dd>
                                            <dt>备注</dt><dd>{{ tracedAlert.handleRemark || '未记录' }}</dd>
                                        </dl>
                                        <p v-else class="alert-detail-muted">暂无处理记录</p>
                                    </section>
                                    <section v-if="canChangeTracedAlert && alertActionPanel" id="alert-action-form" ref="alertActionForm" class="alert-detail-section alert-action-form" tabindex="-1" aria-labelledby="alert-action-heading">
                                        <template v-if="alertActionPanel === 'assign' && alertRepairDraft">
                                            <h3 id="alert-action-heading">分派维修</h3>
                                            <p class="alert-detail-muted">{{ tracedAlert.deviceTitle }} · 来源告警 #{{ tracedAlert.id }}</p>
                                            <div v-if="activeAlertRepairs.length" class="alert-action-warning">
                                                <p>已有未完成的维修工单，请先查看。</p>
                                                <ul>
                                                    <li v-for="task in activeAlertRepairs" :key="task.id">
                                                        <router-link :to="{ path: '/tasks', query: { taskId: String(task.id) } }">{{ task.taskName || '工单 #' + task.id }}</router-link>
                                                        <span v-if="task.processStageLabel"> · {{ task.processStageLabel }}</span>
                                                    </li>
                                                </ul>
                                            </div>
                                            <el-form :model="alertRepairDraft" label-position="top" size="small" @submit.native.prevent="submitAlertRepair">
                                                <el-form-item label="任务标题" for="alert-repair-title" required>
                                                    <el-input id="alert-repair-title" v-model="alertRepairDraft.title" maxlength="200" :disabled="!!submittingAlertAction"></el-input>
                                                </el-form-item>
                                                <el-form-item label="负责人" for="alert-repair-assignee" required>
                                                    <el-select id="alert-repair-assignee" v-model="alertRepairDraft.assigneeId" filterable placeholder="选择运维人员" :loading="alertAssigneesState === 'loading'" :disabled="alertAssigneesState !== 'ready' || !!submittingAlertAction">
                                                        <el-option v-for="user in alertAssignees" :key="user.id" :label="formatAlertAssignee(user)" :value="user.id"></el-option>
                                                    </el-select>
                                                    <div v-if="alertAssigneesState === 'error'" class="alert-detail-notice" role="status">
                                                        <span>负责人名单加载失败。</span><el-button type="text" @click="loadAlertAssignees">重试</el-button>
                                                    </div>
                                                    <p v-if="alertAssigneesState === 'denied'" class="alert-detail-muted" role="status">当前账号无权读取负责人名单。</p>
                                                    <p v-if="alertAssigneesState === 'ready' && !alertAssignees.length" class="alert-detail-muted" role="status">暂无启用的运维人员。</p>
                                                </el-form-item>
                                                <el-form-item label="截止时间" for="alert-repair-deadline" required>
                                                    <el-date-picker id="alert-repair-deadline" v-model="alertRepairDraft.deadline" type="datetime" placeholder="选择日期和时间" :disabled="!!submittingAlertAction"></el-date-picker>
                                                </el-form-item>
                                                <el-form-item label="维修说明" for="alert-repair-description">
                                                    <el-input id="alert-repair-description" v-model="alertRepairDraft.description" type="textarea" :rows="4" :disabled="!!submittingAlertAction"></el-input>
                                                </el-form-item>
                                                <p v-if="alertActionError" class="alert-detail-notice" role="status">{{ alertActionError }}</p>
                                                <div class="alert-detail-actions">
                                                    <el-button v-if="alertActionNeedsCheck" :loading="alertActionChecking" @click="recheckAlertAction">回查关联工单</el-button>
                                                    <el-button :disabled="!!submittingAlertAction || alertActionNeedsCheck" @click="dismissAlertAction">取消</el-button>
                                                    <el-button type="primary" native-type="submit" :disabled="traceLoading || !!traceError || alertActionNeedsCheck || !alertAssignees.length" :loading="submittingAlertAction === 'assign'">确认分派</el-button>
                                                </div>
                                            </el-form>
                                        </template>
                                        <template v-else-if="alertActionPanel === 'close'">
                                            <h3 id="alert-action-heading">确认关闭告警</h3>
                                            <p>{{ tracedAlert.deviceTitle }} · 告警 #{{ tracedAlert.id }} · {{ tracedAlert.anomalyType }}</p>
                                            <div v-if="unfinishedAlertTasks.length" class="alert-action-warning">
                                                <p>以下工单仍在处理。关闭告警后，工单可继续按原流程执行。</p>
                                                <ul>
                                                    <li v-for="task in unfinishedAlertTasks" :key="task.id">{{ task.taskName || '工单 #' + task.id }} · {{ task.processStageLabel || '待完成' }}</li>
                                                </ul>
                                            </div>
                                            <p v-else-if="traceLoading || traceError" class="alert-detail-muted">当前无法确认关联工单进度。</p>
                                            <el-form label-position="top" size="small" @submit.native.prevent="submitAlertClose">
                                                <el-form-item label="处理备注" for="alert-close-remark" required>
                                                    <el-input id="alert-close-remark" v-model="alertCloseRemark" type="textarea" :rows="3" maxlength="500" :disabled="!!submittingAlertAction"></el-input>
                                                </el-form-item>
                                                <p v-if="alertActionError" class="alert-detail-notice" role="status">{{ alertActionError }}</p>
                                                <div class="alert-detail-actions">
                                                    <el-button v-if="alertActionNeedsCheck" :loading="alertActionChecking" @click="recheckAlertAction">回查告警状态</el-button>
                                                    <el-button :disabled="!!submittingAlertAction || alertActionNeedsCheck" @click="dismissAlertAction">取消</el-button>
                                                    <el-button type="warning" native-type="submit" :disabled="alertActionNeedsCheck" :loading="submittingAlertAction === 'close'">确认关闭</el-button>
                                                </div>
                                            </el-form>
                                        </template>
                                        <template v-else>
                                            <h3 id="alert-action-heading">更多操作</h3>
                                            <el-button size="small" :loading="diagnosingAlertId === tracedAlert.id" @click="handleAlert(tracedAlert)">诊断并关闭告警</el-button>
                                            <el-button size="small" @click="dismissAlertAction">返回</el-button>
                                        </template>
                                    </section>
                                </div>
                                <div slot="footer" class="alert-detail-actions">
                                    <el-button :disabled="!!submittingAlertAction" @click="traceDialogVisible = false">关闭详情</el-button>
                                    <template v-if="canChangeTracedAlert">
                                        <el-button ref="alertMoreButton" :disabled="alertActionButtonsDisabled" :aria-expanded="alertActionPanel === 'more' ? 'true' : 'false'" @click="openAlertAction('more')">更多</el-button>
                                        <el-button ref="alertCloseButton" :disabled="alertActionButtonsDisabled" :aria-expanded="alertActionPanel === 'close' ? 'true' : 'false'" @click="openAlertAction('close')">关闭告警</el-button>
                                        <el-button ref="alertAssignButton" type="primary" :disabled="alertActionButtonsDisabled" :aria-expanded="alertActionPanel === 'assign' ? 'true' : 'false'" @click="openAlertAction('assign')">分派维修</el-button>
                                    </template>
                                </div>
                            </el-dialog>

                            <el-dialog title="告警智能处理结果" :visible.sync="diagnosisDialogVisible" width="960px" append-to-body destroy-on-close>
                                <div v-if="currentDiagnosis">
                                    <div class="fault-diagnosis-results-grid" style="margin-bottom: 16px;">
                                        <div class="fault-diagnosis-result-card">
                                            <div class="label">设备</div>
                                            <div class="value" style="font-size: 20px;">{{ (currentDiagnosis.device && currentDiagnosis.device.deviceName) || '未找到设备' }}</div>
                                            <div class="note">{{ (currentDiagnosis.device && currentDiagnosis.device.deviceCode) || '--' }} · {{ (currentDiagnosis.device && currentDiagnosis.device.deviceType) || '未识别类型' }}</div>
                                        </div>
                                        <div class="fault-diagnosis-result-card">
                                            <div class="label">异常类型</div>
                                            <div class="value" style="font-size: 20px;">{{ (currentDiagnosis.anomaly && currentDiagnosis.anomaly.anomalyType) || '未知异常' }}</div>
                                            <div class="note">异常值：{{ formatMetricValue(currentDiagnosis.anomaly && currentDiagnosis.anomaly.anomalyValue) }} · 范围：{{ (currentDiagnosis.anomaly && currentDiagnosis.anomaly.normalRange) || '--' }}</div>
                                        </div>
                                        <div class="fault-diagnosis-result-card">
                                            <div class="label">处理状态</div>
                                            <div class="value" style="font-size: 20px;">{{ (currentDiagnosis.handling && currentDiagnosis.handling.status) || '已处理' }}</div>
                                            <div class="note">处理人：{{ (currentDiagnosis.handling && currentDiagnosis.handling.handler) || 'system' }} · {{ (currentDiagnosis.handling && currentDiagnosis.handling.handleTime) || '' }}</div>
                                        </div>
                                    </div>

                                    <div class="fault-diagnosis-section-grid">
                                        <div class="fault-diagnosis-section-card">
                                            <div class="fault-diagnosis-section-title"><i class="el-icon-data-analysis"></i>实时告警诊断</div>
                                            <div class="fault-diagnosis-result-list">
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">时序提示</span>
                                                    <span class="result-value">{{ currentDiagnosis.timeSeriesInsight && currentDiagnosis.timeSeriesInsight.summary || '暂无时序诊断信息' }}</span>
                                                </div>
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">异常指标</span>
                                                    <div class="result-value fault-diagnosis-tag-group">
                                                        <el-tag v-for="(item, index) in ((currentDiagnosis.timeSeriesInsight && currentDiagnosis.timeSeriesInsight.abnormalMetrics) || [])" :key="'metric-' + index" type="warning" size="mini">{{ item }}</el-tag>
                                                    </div>
                                                </div>
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">最新数据</span>
                                                    <span class="result-value">温度 {{ formatMetricValue(currentDiagnosis.latestMetrics && currentDiagnosis.latestMetrics.temperature) }} · 振动 {{ formatMetricValue(currentDiagnosis.latestMetrics && currentDiagnosis.latestMetrics.vibration) }} · 压力 {{ formatMetricValue(currentDiagnosis.latestMetrics && currentDiagnosis.latestMetrics.pressure) }} · 湿度 {{ formatMetricValue(currentDiagnosis.latestMetrics && currentDiagnosis.latestMetrics.humidity) }}</span>
                                                </div>
                                            </div>
                                        </div>

                                        <div class="fault-diagnosis-section-card">
                                            <div class="fault-diagnosis-section-title"><i class="el-icon-s-opportunity"></i>知识图谱诊断</div>
                                            <div class="fault-diagnosis-result-list">
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">候选故障</span>
                                                    <span class="result-value">{{ currentDiagnosis.knowledgeDiagnosis && currentDiagnosis.knowledgeDiagnosis.faultType || '设备参数异常' }}</span>
                                                </div>
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">可能原因</span>
                                                    <span class="result-value">{{ currentDiagnosis.knowledgeDiagnosis && currentDiagnosis.knowledgeDiagnosis.possibleCauses || '需要结合现场工况进一步确认' }}</span>
                                                </div>
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">建议操作</span>
                                                    <span class="result-value">{{ currentDiagnosis.knowledgeDiagnosis && currentDiagnosis.knowledgeDiagnosis.suggestedActions || '建议进一步检查关键部件' }}</span>
                                                </div>
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">命中症状</span>
                                                    <div class="result-value fault-diagnosis-tag-group">
                                                        <el-tag v-for="(item, index) in ((currentDiagnosis.knowledgeDiagnosis && currentDiagnosis.knowledgeDiagnosis.symptoms) || [])" :key="'symptom-' + index" size="mini">{{ item }}</el-tag>
                                                    </div>
                                                </div>
                                            </div>
                                        </div>

                                        <div class="fault-diagnosis-section-card">
                                            <div class="fault-diagnosis-section-title"><i class="el-icon-cpu"></i>AI 辅助增强</div>
                                            <div class="fault-diagnosis-result-list">
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">综合结论</span>
                                                    <span class="result-value">{{ currentDiagnosis.aiEnhancedDiagnosis && currentDiagnosis.aiEnhancedDiagnosis.summary || '暂无增强结果' }}</span>
                                                </div>
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">风险等级</span>
                                                    <span class="result-value">{{ currentDiagnosis.aiEnhancedDiagnosis && currentDiagnosis.aiEnhancedDiagnosis.riskLevel || '中' }}</span>
                                                </div>
                                                <div class="fault-diagnosis-result-row">
                                                    <span class="result-label">补充排查</span>
                                                    <div class="result-value fault-diagnosis-tag-group">
                                                        <el-tag v-for="(item, index) in ((currentDiagnosis.aiEnhancedDiagnosis && currentDiagnosis.aiEnhancedDiagnosis.additionalChecks) || [])" :key="'check-' + index" type="info" size="mini">{{ item }}</el-tag>
                                                    </div>
                                                </div>
                                            </div>
                                        </div>

                                        <div class="fault-diagnosis-section-card">
                                            <div class="fault-diagnosis-section-title"><i class="el-icon-tickets"></i>维修处理建议</div>
                                            <el-table :data="(currentDiagnosis.knowledgeDiagnosis && currentDiagnosis.knowledgeDiagnosis.maintenancePlan) || []" size="mini" border style="margin-top: 16px;">
                                                <el-table-column prop="step" label="步骤" width="70"></el-table-column>
                                                <el-table-column prop="description" label="操作描述"></el-table-column>
                                                <el-table-column prop="tools" label="所需工具"></el-table-column>
                                                <el-table-column prop="time" label="预计时间" width="110"></el-table-column>
                                            </el-table>
                                        </div>
                                    </div>
                                </div>
                                <div slot="footer" class="dialog-footer">
                                    <el-button @click="diagnosisDialogVisible = false">关闭</el-button>
                                    <el-button v-if="canManageTasks" type="primary" @click="createTaskFromAlertDiagnosis" :disabled="!currentDiagnosis">生成维修任务</el-button>
                                </div>
                            </el-dialog>
                        </el-main>
                    </el-container>
                </el-container>
            `,
            components: {
                Sidebar
            },
            computed: {
                canManageTasks() {
                    return RoleAccess.hasAny([RoleAccess.ADMIN, RoleAccess.LEADER]);
                },
                canChangeTracedAlert() {
                    return this.canManageTasks && this.tracedAlert && [0, 1].includes(this.tracedAlert.statusCode);
                },
                alertActionButtonsDisabled() {
                    return this.closingAllAlerts || this.diagnosingAlertId !== null || !!this.submittingAlertAction || this.alertActionNeedsCheck;
                },
                unfinishedAlertTasks() {
                    return this.relatedTasks.filter(task => task.status != null && [0, 1].includes(Number(task.status)));
                },
                activeAlertRepairs() {
                    return this.unfinishedAlertTasks.filter(task => String(task.taskType) === '1');
                },
                alertEmptyText() {
                    if (this.loading) return '正在加载告警…';
                    if (this.listError && !this.originalAlerts.length) return '暂无可显示的告警';
                    if (this.originalAlerts.length) return '没有符合筛选条件的告警';
                    return '暂无告警记录';
                }
            },
            watch: {
                '$route.query.alertId'() {
                    this.openAlertFromRoute();
                }
            },
            mounted() {
                if (this.traceDialogVisible) this.focusAlertDrawer();
            },
            methods: {
                getLevelType(level) {
                    switch(level) {
                        case '严重': return 'danger';
                        case '中等': return 'warning';
                        case '轻微': return 'info';
                        default: return 'info';
                    }
                }
            },
            beforeDestroy() {
                this.refreshVersion++;
                this.detailRequestVersion++;
                if (this.refreshTimer) {
                    clearInterval(this.refreshTimer);
                }
            }
        };
        
        // 用户管理组件
        const UserManagement = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main>
                            <div class="page-title">
                                <i class="el-icon-service"></i>
                                <span>用户管理</span>
                            </div>
                            <el-card shadow="hover" style="margin-bottom:20px">
                                <template slot="header"><strong>注册审核</strong><el-button type="text" style="float:right" @click="loadRegistrationRequests">刷新</el-button></template>
                                <el-table :data="registrationRequests" border v-loading="reviewLoading">
                                    <el-table-column prop="username" label="用户名"></el-table-column>
                                    <el-table-column prop="realName" label="真实姓名"></el-table-column>
                                    <el-table-column prop="department" label="部门"></el-table-column>
                                    <el-table-column prop="phone" label="联系电话"></el-table-column>
                                    <el-table-column label="申请身份"><template slot-scope="scope">{{ getRoleName(scope.row.requestedRole) }}</template></el-table-column>
                                    <el-table-column label="申请时间" width="180"><template slot-scope="scope">{{ formatUserDate(scope.row.createdAt) }}</template></el-table-column>
                                    <el-table-column label="审核状态" width="110"><template slot-scope="scope">{{ reviewStateName(scope.row.state) }}</template></el-table-column>
                                    <el-table-column prop="reviewReason" label="审核意见"></el-table-column>
                                    <el-table-column label="操作" width="160"><template slot-scope="scope">
                                        <template v-if="scope.row.state === 'PENDING'">
                                            <el-button type="text" @click="reviewRegistration(scope.row, true)">通过</el-button>
                                            <el-button type="text" @click="reviewRegistration(scope.row, false)">驳回</el-button>
                                        </template>
                                    </template></el-table-column>
                                </el-table>
                            </el-card>
                            <el-card shadow="hover" style="margin-bottom:20px">
                                <template slot="header"><strong>管理员邀请码</strong></template>
                                <p>邀请码有效期 24 小时、仅可使用一次。请仅交给需要注册的管理员。</p>
                                <el-button type="primary" @click="createAdminInvitation" style="margin-bottom:16px">生成一次性邀请码</el-button>
                                <el-table :data="adminInvitations" border>
                                    <el-table-column prop="id" label="编号" width="80"></el-table-column>
                                    <el-table-column label="生成时间"><template slot-scope="scope">{{ formatUserDate(scope.row.createdAt) }}</template></el-table-column>
                                    <el-table-column label="过期时间"><template slot-scope="scope">{{ formatUserDate(scope.row.expiresAt) }}</template></el-table-column>
                                    <el-table-column label="状态"><template slot-scope="scope">{{ invitationStateName(scope.row) }}</template></el-table-column>
                                    <el-table-column label="操作" width="100"><template slot-scope="scope"><el-button v-if="isInvitationAvailable(scope.row)" type="text" @click="revokeAdminInvitation(scope.row)">撤销</el-button></template></el-table-column>
                                </el-table>
                            </el-card>
                            <el-dialog title="管理员邀请码（仅显示一次）" :visible.sync="invitationDialogVisible" @closed="generatedInvitationCode=''" width="520px">
                                <p>请复制并安全地交给新管理员，过期后需重新生成。</p>
                                <el-input :value="generatedInvitationCode" readonly></el-input>
                                <span slot="footer"><el-button type="primary" @click="invitationDialogVisible=false">我已保存</el-button></span>
                            </el-dialog>
                            
                            <el-card shadow="hover">
                                <template slot="header">
                                    <div style="font-weight: 600;">用户列表</div>
                                </template>
                                <el-alert
                                    title="注册用户按申请身份等待审核；管理员邀请码注册成功后直接启用。待审核账号请在上方处理。"
                                    type="info"
                                    :closable="false"
                                    show-icon
                                    style="margin-bottom: 16px;"
                                ></el-alert>
                                <el-button type="primary" @click="openCreateUserDialog" style="margin-bottom: 20px;">
                                    <i class="el-icon-plus"></i> 添加用户
                                </el-button>
                                <el-form :inline="true" :model="filters" style="margin-bottom: 8px;">
                                    <el-form-item label="用户搜索">
                                        <el-input v-model="filters.keyword" clearable placeholder="用户名、姓名或部门"></el-input>
                                    </el-form-item>
                                    <el-form-item label="角色分类">
                                        <el-select v-model="filters.role" clearable placeholder="全部角色">
                                            <el-option label="管理员" :value="1"></el-option>
                                            <el-option label="生产班组长" :value="2"></el-option>
                                            <el-option label="运维人员" :value="3"></el-option>
                                            <el-option label="一线操作员" :value="4"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="账号状态">
                                        <el-select v-model="filters.status" clearable placeholder="全部状态">
                                            <el-option label="启用" :value="1"></el-option>
                                            <el-option label="禁用" :value="0"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item>
                                        <el-button @click="resetUserFilters">重置</el-button>
                                    </el-form-item>
                                </el-form>
                                <el-table :data="filteredUsers" style="width: 100%" border v-loading="loading">
                                    <el-table-column prop="id" label="ID" width="80"></el-table-column>
                                    <el-table-column prop="username" label="用户名"></el-table-column>
                                    <el-table-column prop="realName" label="真实姓名"></el-table-column>
                                    <el-table-column prop="role" label="角色">
                                        <template slot-scope="scope">
                                            <el-tag :type="getRoleType(scope.row.role)">
                                                {{ getRoleName(scope.row.role) }}
                                            </el-tag>
                                        </template>
                                    </el-table-column>
                                    <el-table-column prop="department" label="部门"></el-table-column>
                                    <el-table-column prop="phone" label="联系电话"></el-table-column>
                                    <el-table-column prop="status" label="状态" width="90">
                                        <template slot-scope="scope">
                                            <el-tag :type="Number(scope.row.status) === 1 ? 'success' : 'info'">
                                                {{ unapprovedUserState(scope.row) || (Number(scope.row.status) === 1 ? '启用' : '禁用') }}
                                            </el-tag>
                                        </template>
                                    </el-table-column>
                                    <el-table-column label="操作" width="250">
                                        <template slot-scope="scope">
                                            <el-button size="small" :disabled="!!unapprovedUserState(scope.row)" @click="editUser(scope.row)">编辑</el-button>
                                            <el-button
                                                size="small"
                                                :type="Number(scope.row.status) === 1 ? 'warning' : 'success'"
                                                :disabled="isCurrentUser(scope.row) || !!unapprovedUserState(scope.row)"
                                                @click="toggleUserStatus(scope.row)"
                                            >{{ Number(scope.row.status) === 1 ? '禁用' : '启用' }}</el-button>
                                            <el-button size="small" type="danger" :disabled="isCurrentUser(scope.row) || !!unapprovedUserState(scope.row)" @click="deleteUser(scope.row.id)">删除</el-button>
                                        </template>
                                    </el-table-column>
                                </el-table>
                            </el-card>
                            
                            <!-- 用户编辑对话框 -->
                            <el-dialog :title="dialogTitle" :visible.sync="dialogVisible" width="500px">
                                <el-form :model="userForm" label-width="100px">
                                    <el-form-item label="用户名">
                                        <el-input v-model="userForm.username"></el-input>
                                    </el-form-item>
                                    <el-form-item label="密码" v-if="!userForm.id">
                                        <el-input type="password" v-model="userForm.password"></el-input>
                                    </el-form-item>
                                    <el-form-item label="重置密码" v-else>
                                        <el-input type="password" v-model="userForm.password" placeholder="不修改请留空，至少6位"></el-input>
                                    </el-form-item>
                                    <el-form-item label="真实姓名">
                                        <el-input v-model="userForm.realName"></el-input>
                                    </el-form-item>
                                    <el-form-item label="角色">
                                        <el-select v-model="userForm.role" :disabled="isEditingSelf" placeholder="请选择角色" style="width: 100%;">
                                            <el-option label="管理员" :value="1"></el-option>
                                            <el-option label="生产班组长" :value="2"></el-option>
                                            <el-option label="运维人员" :value="3"></el-option>
                                            <el-option label="一线操作员" :value="4"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="角色权限" v-if="userForm.role">
                                        <el-alert :title="getPermissionSummary(userForm.role)" type="success" :closable="false"></el-alert>
                                    </el-form-item>
                                    <el-form-item label="部门">
                                        <el-input v-model="userForm.department"></el-input>
                                    </el-form-item>
                                    <el-form-item label="联系电话">
                                        <el-input v-model="userForm.phone"></el-input>
                                    </el-form-item>
                                    <el-form-item label="账号状态">
                                        <el-radio-group v-model="userForm.status" :disabled="isEditingSelf">
                                            <el-radio :label="1">启用</el-radio>
                                            <el-radio :label="0">禁用</el-radio>
                                        </el-radio-group>
                                    </el-form-item>
                                </el-form>
                                <span slot="footer" class="dialog-footer">
                                    <el-button @click="dialogVisible = false">取消</el-button>
                                    <el-button type="primary" @click="saveUser">保存</el-button>
                                </span>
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
                    users: [],
                    loading: false,
                    registrationRequests: [],
                    reviewLoading: false,
                    adminInvitations: [],
                    invitationDialogVisible: false,
                    generatedInvitationCode: '',
                    filters: {
                        keyword: '',
                        role: '',
                        status: ''
                    },
                    dialogVisible: false,
                    dialogTitle: '添加用户',
                    userForm: {
                        id: null,
                        username: '',
                        password: '',
                        role: 4,
                        realName: '',
                        department: '',
                        phone: '',
                        status: 1
                    }
                };
            },
            computed: {
                currentUserId() {
                    return Number(sessionStorage.getItem('userId') || 0);
                },
                isEditingSelf() {
                    return this.userForm.id != null
                        && String(this.userForm.id) === String(this.currentUserId);
                },
                filteredUsers() {
                    const keyword = String(this.filters.keyword || '').trim().toLowerCase();
                    return this.users.filter(user => {
                        const matchesKeyword = !keyword || [user.username, user.realName, user.department]
                            .some(value => String(value || '').toLowerCase().indexOf(keyword) !== -1);
                        const matchesRole = this.filters.role === ''
                            || Number(user.role) === Number(this.filters.role);
                        const matchesStatus = this.filters.status === ''
                            || Number(user.status) === Number(this.filters.status);
                        return matchesKeyword && matchesRole && matchesStatus;
                    });
                }
            },
            methods: {
                formatUserDate(value) { return utils.formatDate(value); },
                reviewStateName(state) {
                    return { PENDING: '待审核', APPROVED: '已通过', REJECTED: '已驳回' }[state] || state;
                },
                unapprovedUserState(user) {
                    const latest = this.registrationRequests.find(item => Number(item.userId) === Number(user.id));
                    return latest && latest.state === 'PENDING' ? '待审核'
                        : latest && latest.state === 'REJECTED' ? '已驳回' : '';
                },
                loadRegistrationRequests() {
                    this.reviewLoading = true;
                    this.$http.get('/api/admin/registration/requests').then(response => {
                        const result = CodexApi.body(response) || {};
                        this.registrationRequests = Array.isArray(result.data) ? result.data : [];
                    }).catch(error => this.$message.error(error.message || '获取注册申请失败'))
                        .finally(() => { this.reviewLoading = false; });
                },
                reviewRegistration(item, approve) {
                    const confirmation = approve
                        ? this.$confirm(`确认通过“${item.username}”的${this.getRoleName(item.requestedRole)}申请？`, '审核注册', { type: 'warning' }).then(() => '')
                        : this.$prompt(`请输入驳回“${item.username}”的原因`, '驳回注册', { inputValidator: value => !!String(value || '').trim() || '请填写原因' }).then(result => result.value);
                    confirmation.then(reason => this.$http.post(`/api/admin/registration/requests/${item.id}/review`, { approve, reason }))
                        .then(response => {
                            const result = CodexApi.body(response) || {};
                            if (result.success === false) throw new Error(result.message || '审核失败');
                            this.$message.success(result.message || '审核完成');
                            this.loadRegistrationRequests();
                            this.getUsers();
                        }).catch(error => {
                            if (error === 'cancel' || error === 'close') return;
                            this.$message.error(error.message || '审核失败');
                        });
                },
                loadAdminInvitations() {
                    this.$http.get('/api/admin/registration/invitations').then(response => {
                        const result = CodexApi.body(response) || {};
                        this.adminInvitations = Array.isArray(result.data) ? result.data : [];
                    }).catch(error => this.$message.error(error.message || '获取邀请码记录失败'));
                },
                isInvitationAvailable(item) {
                    return !item.usedAt && !item.revokedAt && new Date(item.expiresAt).getTime() > Date.now();
                },
                invitationStateName(item) {
                    if (item.usedAt) return '已使用';
                    if (item.revokedAt) return '已撤销';
                    return this.isInvitationAvailable(item) ? '可使用' : '已过期';
                },
                createAdminInvitation() {
                    this.$http.post('/api/admin/registration/invitations', {}).then(response => {
                        const result = CodexApi.body(response) || {};
                        if (result.success === false) throw new Error(result.message || '生成失败');
                        this.generatedInvitationCode = result.data.code;
                        this.invitationDialogVisible = true;
                        this.loadAdminInvitations();
                    }).catch(error => this.$message.error(error.message || '生成邀请码失败'));
                },
                revokeAdminInvitation(item) {
                    this.$confirm('确定撤销这个邀请码吗？', '撤销邀请码', { type: 'warning' })
                        .then(() => this.$http.post(`/api/admin/registration/invitations/${item.id}/revoke`, {}))
                        .then(() => { this.$message.success('邀请码已撤销'); this.loadAdminInvitations(); })
                        .catch(error => {
                            if (error === 'cancel' || error === 'close') return;
                            this.$message.error(error.message || '撤销失败');
                        });
                },
                emptyUserForm() {
                    return {
                        id: null,
                        username: '',
                        password: '',
                        role: 4,
                        realName: '',
                        department: '',
                        phone: '',
                        status: 1
                    };
                },
                getUsers() {
                    this.loading = true;
                    this.$http.get('/api/admin/users/findAll')
                        .then(response => {
                            const result = CodexApi.body(response) || {};
                            this.users = (Array.isArray(result.data) ? result.data : []).map(user => Object.assign({}, user, {
                                role: Number(user.role),
                                status: user.status == null ? 1 : Number(user.status)
                            }));
                        })
                        .catch(error => {
                            this.$message.error('获取用户列表失败');
                            console.error('获取用户列表失败:', error);
                        })
                        .finally(() => { this.loading = false; });
                },
                getRoleName(role) {
                    switch(Number(role)) {
                        case 1: return '管理员';
                        case 2: return '生产班组长';
                        case 3: return '运维人员';
                        case 4: return '一线操作员';
                        default: return '未知';
                    }
                },
                getRoleType(role) {
                    switch(Number(role)) {
                        case 1: return 'danger';
                        case 2: return 'warning';
                        case 3: return 'success';
                        case 4: return 'info';
                        default: return 'info';
                    }
                },
                getPermissionSummary(role) {
                    const permissions = {
                        1: '全局管理：用户、系统配置、设备、任务分派、报表、告警关闭与维修复核',
                        2: '生产管理：看板、报表、任务分派、告警关闭与维修复核',
                        3: '运维执行：诊断、知识图谱、本人维修任务、提交复核与退回整改',
                        4: '现场操作：设备状态、基础监控与本人一般任务'
                    };
                    return permissions[Number(role)] || '请选择角色';
                },
                isCurrentUser(user) {
                    return user && String(user.id) === String(this.currentUserId);
                },
                resetUserFilters() {
                    this.filters = { keyword: '', role: '', status: '' };
                },
                editUser(user) {
                    this.userForm = Object.assign(this.emptyUserForm(), user, {
                        role: Number(user.role),
                        status: user.status == null ? 1 : Number(user.status),
                        password: ''
                    });
                    this.dialogTitle = '编辑用户';
                    this.dialogVisible = true;
                },
                openCreateUserDialog() {
                    this.dialogTitle = '添加用户';
                    this.userForm = this.emptyUserForm();
                    this.dialogVisible = true;
                },
                toggleUserStatus(user) {
                    if (this.isCurrentUser(user)) {
                        this.$message.warning('不能禁用当前登录账号');
                        return;
                    }
                    const nextStatus = Number(user.status) === 1 ? 0 : 1;
                    const action = nextStatus === 1 ? '启用' : '禁用';
                    this.$confirm(`确定要${action}用户“${user.username}”吗？`, `${action}账号`, {
                        confirmButtonText: action,
                        cancelButtonText: '取消',
                        type: nextStatus === 1 ? 'success' : 'warning'
                    }).then(() => {
                        const payload = Object.assign({}, user, { status: nextStatus, password: '' });
                        return this.$http.put('/api/admin/users/update', payload);
                    }).then(response => {
                        const result = CodexApi.body(response) || {};
                        if (result.success === false) {
                            this.$message.error(result.message || `${action}失败`);
                            return;
                        }
                        this.$message.success(`${action}成功`);
                        this.getUsers();
                    }).catch(error => {
                        if (error === 'cancel' || error === 'close') return;
                        this.$message.error(`${action}失败`);
                        console.error(`${action}用户失败:`, error);
                    });
                },
                deleteUser(id) {
                    if (String(id) === String(this.currentUserId)) {
                        this.$message.warning('不能删除当前登录账号');
                        return;
                    }
                    this.$confirm('确定要删除该用户吗？', '删除用户', {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }).then(() => {
                        return this.$http.delete(`/api/admin/users/delete/${id}`);
                    }).then(response => {
                        const result = CodexApi.body(response) || {};
                        if (result.success === false) {
                            this.$message.error(result.message || '删除失败');
                            return;
                        }
                        this.$message.success(result.message || '删除成功');
                        this.getUsers();
                    }).catch(error => {
                        if (error === 'cancel' || error === 'close') return;
                        this.$message.error('删除失败；存在业务数据时建议禁用账号');
                        console.error('删除用户失败:', error);
                    });
                },
                saveUser() {
                    const username = String(this.userForm.username || '').trim();
                    const password = String(this.userForm.password || '');
                    if (!username) {
                        this.$message.error('请输入用户名');
                        return;
                    }
                    if (!this.userForm.id && password.length < 6) {
                        this.$message.error('新用户密码至少需要6位');
                        return;
                    }
                    if (this.userForm.id && password && password.length < 6) {
                        this.$message.error('重置密码至少需要6位');
                        return;
                    }
                    if (!this.userForm.role) {
                        this.$message.error('请选择角色');
                        return;
                    }
                    if (this.userForm.status === undefined || this.userForm.status === null || this.userForm.status === '') {
                        this.userForm.status = 1;
                    }
                    const editing = !!this.userForm.id;
                    const payload = Object.assign({}, this.userForm, {
                        username: username,
                        role: Number(this.userForm.role),
                        status: Number(this.userForm.status),
                        password: password
                    });
                    const request = editing
                        ? this.$http.put('/api/admin/users/update', payload)
                        : this.$http.post('/api/admin/users/create', payload);
                    request.then(response => {
                        const result = CodexApi.body(response) || {};
                        if (result.success === false) {
                            this.$message.error(result.message || (editing ? '更新失败' : '添加失败'));
                            return;
                        }
                        this.$message.success(result.message || (editing ? '更新成功' : '添加成功'));
                        this.dialogVisible = false;
                        this.userForm = this.emptyUserForm();
                        this.getUsers();
                    }).catch(error => {
                        this.$message.error(editing ? '更新失败' : '添加失败');
                        console.error(editing ? '更新用户失败:' : '添加用户失败:', error);
                    });
                }
            },
            mounted() {
                this.getUsers();
                this.loadRegistrationRequests();
                this.loadAdminInvitations();
            }
        };

        // 设备管理组件
        const DeviceManagement = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main>
                            <div class="page-title">
                                <i class="el-icon-setting"></i>
                                <span>设备管理</span>
                            </div>
                            
                            <el-card shadow="hover">
                                <template slot="header">
                                    <div style="font-weight: 600;">设备列表</div>
                                </template>
                                <el-button type="primary" @click="dialogVisible = true" style="margin-bottom: 20px;">
                                    <i class="el-icon-plus"></i> 添加设备
                                </el-button>
                                <el-table :data="devices" style="width: 100%">
                                    <el-table-column prop="id" label="ID" width="80"></el-table-column>
                                    <el-table-column prop="deviceCode" label="设备编码"></el-table-column>
                                    <el-table-column prop="deviceName" label="设备名称"></el-table-column>
                                    <el-table-column prop="deviceType" label="设备类型"></el-table-column>
                                    <el-table-column prop="model" label="型号"></el-table-column>
                                    <el-table-column prop="workshop" label="车间"></el-table-column>
                                    <el-table-column prop="status" label="状态" width="100">
                                        <template slot-scope="scope">
                                            <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'">
                                                {{ scope.row.status === 1 ? '在线' : '离线' }}
                                            </el-tag>
                                        </template>
                                    </el-table-column>
                                    <el-table-column label="操作" width="200">
                                        <template slot-scope="scope">
                                            <el-button size="small" @click="editDevice(scope.row)">编辑</el-button>
                                            <el-button size="small" type="danger" @click="deleteDevice(scope.row.id)">删除</el-button>
                                            <el-button size="small" @click="viewSensors(scope.row.id)">传感器</el-button>
                                        </template>
                                    </el-table-column>
                                </el-table>
                            </el-card>
                            
                            <!-- 设备编辑对话框 -->
                            <el-dialog :title="dialogTitle" :visible.sync="dialogVisible" width="500px">
                                <el-form :model="deviceForm" label-width="100px">
                                    <el-form-item label="设备编码">
                                        <el-input v-model="deviceForm.deviceCode"></el-input>
                                    </el-form-item>
                                    <el-form-item label="设备名称">
                                        <el-input v-model="deviceForm.deviceName"></el-input>
                                    </el-form-item>
                                    <el-form-item label="设备类型">
                                        <el-input v-model="deviceForm.deviceType"></el-input>
                                    </el-form-item>
                                    <el-form-item label="型号">
                                        <el-input v-model="deviceForm.model"></el-input>
                                    </el-form-item>
                                    <el-form-item label="车间">
                                        <el-input v-model="deviceForm.workshop"></el-input>
                                    </el-form-item>
                                    <el-form-item label="状态">
                                        <el-radio-group v-model="deviceForm.status">
                                            <el-radio :label="1">在线</el-radio>
                                            <el-radio :label="0">离线</el-radio>
                                        </el-radio-group>
                                    </el-form-item>
                                    <el-form-item label="描述">
                                        <el-input type="textarea" v-model="deviceForm.description"></el-input>
                                    </el-form-item>
                                </el-form>
                                <span slot="footer" class="dialog-footer">
                                    <el-button @click="dialogVisible = false">取消</el-button>
                                    <el-button type="primary" @click="saveDevice">保存</el-button>
                                </span>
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
                    devices: [],
                    dialogVisible: false,
                    dialogTitle: '添加设备',
                    deviceForm: {
                        id: '',
                        deviceCode: '',
                        deviceName: '',
                        deviceType: '',
                        model: '',
                        workshop: '',
                        status: 1,
                        description: ''
                    }
                };
            },
            methods: {
                getDevices() {
                    this.$http.get('/api/device/list')
                        .then(response => {
                            this.devices = response.data;
                        })
                        .catch(error => {
                            this.$message.error('获取设备列表失败');
                            console.error('获取设备列表失败:', error);
                        });
                },
                editDevice(device) {
                    this.deviceForm = {...device};
                    this.dialogTitle = '编辑设备';
                    this.dialogVisible = true;
                },
                deleteDevice(id) {
                    this.$confirm('确定要删除该设备吗？', '删除设备', {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }).then(() => {
                        this.$http.delete(`/api/device/delete/${id}`)
                            .then(response => {
                                this.$message.success('删除成功');
                                this.getDevices();
                            })
                            .catch(error => {
                                this.$message.error('删除失败');
                                console.error('删除设备失败:', error);
                            });
                    });
                },
                saveDevice() {
                    if (this.deviceForm.id) {
                        // 更新设备
                        this.$http.put('/api/device/update', this.deviceForm)
                            .then(response => {
                                this.$message.success('更新成功');
                                this.dialogVisible = false;
                                this.getDevices();
                            })
                            .catch(error => {
                                this.$message.error('更新失败');
                                console.error('更新设备失败:', error);
                            });
                    } else {
                        // 添加设备
                        this.$http.post('/api/device/add', this.deviceForm)
                            .then(response => {
                                this.$message.success('添加成功');
                                this.dialogVisible = false;
                                this.getDevices();
                            })
                            .catch(error => {
                                this.$message.error('添加失败');
                                console.error('添加设备失败:', error);
                            });
                    }
                },
                viewSensors(deviceId) {
                    this.$router.push(`/admin/sensors?deviceId=${deviceId}`);
                }
            },
            mounted() {
                this.getDevices();
            }
        };

        // 传感器管理组件
        const SensorManagement = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main>
                            <div class="page-title">
                                <i class="el-icon-share"></i>
                                <span>传感器管理</span>
                            </div>
                            
                            <el-card shadow="hover">
                                <template slot="header">
                                    <div style="font-weight: 600;">传感器列表</div>
                                </template>
                                <el-button type="primary" @click="dialogVisible = true" style="margin-bottom: 20px;">
                                    <i class="el-icon-plus"></i> 添加传感器
                                </el-button>
                                <el-table :data="sensors" style="width: 100%">
                                    <el-table-column prop="id" label="ID" width="80"></el-table-column>
                                    <el-table-column prop="sensorCode" label="传感器编码"></el-table-column>
                                    <el-table-column prop="sensorName" label="传感器名称"></el-table-column>
                                    <el-table-column prop="sensorType" label="传感器类型"></el-table-column>
                                    <el-table-column prop="model" label="型号"></el-table-column>
                                    <el-table-column prop="unit" label="单位"></el-table-column>
                                    <el-table-column prop="minValue" label="最小值"></el-table-column>
                                    <el-table-column prop="maxValue" label="最大值"></el-table-column>
                                    <el-table-column prop="status" label="状态" width="100">
                                        <template slot-scope="scope">
                                            <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'">
                                                {{ scope.row.status === 1 ? '正常' : '异常' }}
                                            </el-tag>
                                        </template>
                                    </el-table-column>
                                    <el-table-column label="操作" width="150">
                                        <template slot-scope="scope">
                                            <el-button size="small" @click="editSensor(scope.row)">编辑</el-button>
                                            <el-button size="small" type="danger" @click="deleteSensor(scope.row.id)">删除</el-button>
                                        </template>
                                    </el-table-column>
                                </el-table>
                            </el-card>
                            
                            <!-- 传感器编辑对话框 -->
                            <el-dialog :title="dialogTitle" :visible.sync="dialogVisible" width="500px">
                                <el-form :model="sensorForm" label-width="100px">
                                    <el-form-item label="传感器编码">
                                        <el-input v-model="sensorForm.sensorCode"></el-input>
                                    </el-form-item>
                                    <el-form-item label="传感器名称">
                                        <el-input v-model="sensorForm.sensorName"></el-input>
                                    </el-form-item>
                                    <el-form-item label="传感器类型">
                                        <el-input v-model="sensorForm.sensorType"></el-input>
                                    </el-form-item>
                                    <el-form-item label="型号">
                                        <el-input v-model="sensorForm.model"></el-input>
                                    </el-form-item>
                                    <el-form-item label="设备ID">
                                        <el-input v-model="sensorForm.deviceId" :disabled="true"></el-input>
                                    </el-form-item>
                                    <el-form-item label="单位">
                                        <el-input v-model="sensorForm.unit"></el-input>
                                    </el-form-item>
                                    <el-form-item label="最小值">
                                        <el-input type="number" v-model.number="sensorForm.minValue"></el-input>
                                    </el-form-item>
                                    <el-form-item label="最大值">
                                        <el-input type="number" v-model.number="sensorForm.maxValue"></el-input>
                                    </el-form-item>
                                    <el-form-item label="状态">
                                        <el-radio-group v-model="sensorForm.status">
                                            <el-radio :label="1">正常</el-radio>
                                            <el-radio :label="0">异常</el-radio>
                                        </el-radio-group>
                                    </el-form-item>
                                    <el-form-item label="描述">
                                        <el-input type="textarea" v-model="sensorForm.description"></el-input>
                                    </el-form-item>
                                </el-form>
                                <span slot="footer" class="dialog-footer">
                                    <el-button @click="dialogVisible = false">取消</el-button>
                                    <el-button type="primary" @click="saveSensor">保存</el-button>
                                </span>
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
                    sensors: [],
                    dialogVisible: false,
                    dialogTitle: '添加传感器',
                    sensorForm: {
                        id: '',
                        sensorCode: '',
                        sensorName: '',
                        sensorType: '',
                        model: '',
                        deviceId: '',
                        unit: '',
                        minValue: 0,
                        maxValue: 0,
                        status: 1,
                        description: ''
                    }
                };
            },
            methods: {
                getSensors() {
                    const deviceId = this.$route.query.deviceId;
                    if (deviceId) {
                        this.sensorForm.deviceId = deviceId;
                        this.$http.get(`/api/sensor/byDevice/${deviceId}`)
                            .then(response => {
                                this.sensors = response.data;
                            })
                            .catch(error => {
                                this.$message.error('获取传感器列表失败');
                                console.error('获取传感器列表失败:', error);
                            });
                    } else {
                        this.$http.get('/api/sensor/list')
                            .then(response => {
                                this.sensors = response.data;
                            })
                            .catch(error => {
                                this.$message.error('获取传感器列表失败');
                                console.error('获取传感器列表失败:', error);
                            });
                    }
                },
                editSensor(sensor) {
                    this.sensorForm = {...sensor};
                    this.dialogTitle = '编辑传感器';
                    this.dialogVisible = true;
                },
                deleteSensor(id) {
                    this.$confirm('确定要删除该传感器吗？', '删除传感器', {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning'
                    }).then(() => {
                        this.$http.delete(`/api/sensor/delete/${id}`)
                            .then(response => {
                                this.$message.success('删除成功');
                                this.getSensors();
                            })
                            .catch(error => {
                                this.$message.error('删除失败');
                                console.error('删除传感器失败:', error);
                            });
                    });
                },
                saveSensor() {
                    if (this.sensorForm.id) {
                        // 更新传感器
                        this.$http.put('/api/sensor/update', this.sensorForm)
                            .then(response => {
                                this.$message.success('更新成功');
                                this.dialogVisible = false;
                                this.getSensors();
                            })
                            .catch(error => {
                                this.$message.error('更新失败');
                                console.error('更新传感器失败:', error);
                            });
                    } else {
                        // 添加传感器
                        this.$http.post('/api/sensor/add', this.sensorForm)
                            .then(response => {
                                this.$message.success('添加成功');
                                this.dialogVisible = false;
                                this.getSensors();
                            })
                            .catch(error => {
                                this.$message.error('添加失败');
                                console.error('添加传感器失败:', error);
                            });
                    }
                }
            },
            mounted() {
                this.getSensors();
            }
        };

        // 设备状态监控组件
        const DeviceStatusMonitoring = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main>
                            <div class="page-title">
                                <i class="el-icon-setting"></i>
                                <span>设备状态监控</span>
                            </div>

                            <div class="device-monitor-summary">
                                <div class="device-monitor-kpi">
                                    <div class="label">设备总数</div>
                                    <div class="value">{{ deviceStatusList.length }}</div>
                                    <div class="note">当前筛选范围内纳入可视化孪生画布的设备数量。</div>
                                </div>
                                <div class="device-monitor-kpi">
                                    <div class="label">在线设备</div>
                                    <div class="value">{{ onlineCount }}</div>
                                    <div class="note">运行稳定并持续上报状态的设备。</div>
                                </div>
                                <div class="device-monitor-kpi">
                                    <div class="label">故障设备</div>
                                    <div class="value">{{ faultCount }}</div>
                                    <div class="note">当前已识别异常或故障状态的设备。</div>
                                </div>
                                <div class="device-monitor-kpi">
                                    <div class="label">覆盖车间</div>
                                    <div class="value">{{ workshopGroups.length }}</div>
                                    <div class="note">数字孪生画布中已经映射的车间分区数量。</div>
                                </div>
                            </div>
                            
                            <!-- 设备筛选 -->
                            <el-card shadow="hover" style="margin-bottom: 20px;">
                                <el-form :inline="true" :model="filterForm">
                                    <el-form-item label="车间">
                                        <el-select v-model="filterForm.workshop" placeholder="请选择车间" clearable>
                                            <el-option label="全部车间" value=""></el-option>
                                            <el-option v-for="workshop in workshopOptions" :key="workshop" :label="workshop" :value="workshop"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="设备类型">
                                        <el-select v-model="filterForm.deviceType" placeholder="请选择设备类型" clearable>
                                            <el-option label="全部类型" value=""></el-option>
                                            <el-option v-for="deviceType in deviceTypeOptions" :key="deviceType" :label="deviceType" :value="deviceType"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item label="设备状态">
                                        <el-select v-model="filterForm.status" placeholder="请选择设备状态" clearable>
                                            <el-option label="全部状态" value=""></el-option>
                                            <el-option label="在线" value="1"></el-option>
                                            <el-option label="离线" value="0"></el-option>
                                            <el-option label="故障" value="2"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item>
                                        <el-button type="primary" @click="loadDeviceStatus">查询</el-button>
                                        <el-button @click="resetFilter">重置</el-button>
                                    </el-form-item>
                                </el-form>
                            </el-card>
                            
                            <!-- 数字孪生车间平面图 -->
                            <el-card shadow="hover" style="margin-bottom: 20px;">
                                <template slot="header">
                                    <div style="font-weight: 600;">车间数字孪生</div>
                                </template>
                                <div class="device-monitor-twin-layout">
                                    <div class="device-monitor-stage">
                                        <div class="device-monitor-stage-header">
                                            <div>
                                                <div class="device-monitor-stage-title">数字孪生总览画布</div>
                                                <div class="device-monitor-stage-note">按车间分区展示设备运行态势，点击任意设备可在右侧查看实时详情与诊断建议。</div>
                                            </div>
                                            <div class="device-monitor-stage-legend">
                                                <div class="device-monitor-stage-chip online">在线 {{ onlineCount }}</div>
                                                <div class="device-monitor-stage-chip fault">故障 {{ faultCount }}</div>
                                                <div class="device-monitor-stage-chip offline">离线 {{ offlineCount }}</div>
                                            </div>
                                        </div>

                                        <div class="device-monitor-workshop-grid" v-if="workshopGroups.length">
                                            <div class="device-workshop-zone" v-for="group in workshopGroups" :key="group.name">
                                                <div class="device-workshop-zone-header">
                                                    <div>
                                                        <div class="device-workshop-zone-title">{{ group.name }}</div>
                                                        <div class="device-workshop-zone-meta">设备 {{ group.devices.length }} 台 · 在线 {{ group.online }} · 故障 {{ group.fault }} · 离线 {{ group.offline }}</div>
                                                    </div>
                                                    <div class="device-workshop-zone-badge">Twin Zone</div>
                                                </div>
                                                <div class="device-workshop-device-grid">
                                                    <div
                                                        v-for="device in group.devices"
                                                        :key="device.id"
                                                        class="device-twin-card"
                                                        :class="[statusClassName(device.status), { active: isDeviceSelected(device) }]"
                                                        @click="selectDevice(device)">
                                                        <div class="device-twin-card-head">
                                                            <div class="device-twin-code">{{ device.deviceCode || ('DEV' + device.id) }}</div>
                                                            <div class="device-twin-status-dot"></div>
                                                        </div>
                                                        <div class="device-twin-name">{{ device.deviceName || '未命名设备' }}</div>
                                                        <div class="device-twin-type">{{ device.deviceType || '未分类设备' }}</div>
                                                        <div class="device-twin-meta">
                                                            <span>{{ getStatusText(device.status) }}</span>
                                                            <span class="device-twin-metric">{{ formatMetric(device.temperature, '°C') }}</span>
                                                        </div>
                                                    </div>
                                                </div>
                                            </div>
                                        </div>

                                        <div class="device-monitor-empty" v-else>
                                            <i class="el-icon-warning"></i>
                                            <div>当前筛选条件下暂无设备数据</div>
                                        </div>
                                    </div>

                                    <div class="device-monitor-detail-panel" v-if="selectedDevice">
                                        <div class="device-monitor-detail-top">
                                            <div>
                                                <div class="device-monitor-detail-eyebrow">Realtime Detail</div>
                                                <div class="device-monitor-detail-title">{{ selectedDevice.deviceName || '未命名设备' }}</div>
                                                <div class="device-monitor-detail-subtitle">{{ selectedDevice.deviceCode || '--' }} · {{ selectedDevice.workshop || '未分配车间' }}</div>
                                            </div>
                                            <div class="device-monitor-status-pill" :class="statusClassName(selectedDevice.status)">{{ getStatusText(selectedDevice.status) }}</div>
                                        </div>

                                        <div class="device-monitor-detail-grid">
                                            <div class="device-monitor-detail-card">
                                                <div class="label">设备类型</div>
                                                <div class="value">{{ selectedDevice.deviceType || '--' }}</div>
                                            </div>
                                            <div class="device-monitor-detail-card">
                                                <div class="label">最后更新时间</div>
                                                <div class="value">{{ selectedDevice.lastUpdateTime || '--' }}</div>
                                            </div>
                                            <div class="device-monitor-detail-card">
                                                <div class="label">温度</div>
                                                <div class="value">{{ formatMetric(selectedDevice.temperature, '°C') }}</div>
                                            </div>
                                            <div class="device-monitor-detail-card">
                                                <div class="label">振动</div>
                                                <div class="value">{{ formatMetric(selectedDevice.vibration, 'mm/s') }}</div>
                                            </div>
                                            <div class="device-monitor-detail-card">
                                                <div class="label">压力</div>
                                                <div class="value">{{ formatMetric(selectedDevice.pressure, 'bar') }}</div>
                                            </div>
                                            <div class="device-monitor-detail-card">
                                                <div class="label">电流 / 电压</div>
                                                <div class="value">{{ formatMetricPair(selectedDevice.current, 'A', selectedDevice.voltage, 'V') }}</div>
                                            </div>
                                        </div>

                                        <div class="device-monitor-detail-section">
                                            <div class="device-monitor-detail-section-title">诊断建议</div>
                                            <div class="device-monitor-detail-section-text">{{ getDeviceInsight(selectedDevice) }}</div>
                                        </div>

                                        <div class="device-monitor-detail-section">
                                            <div class="device-monitor-detail-section-title">监测提示</div>
                                            <div class="device-monitor-detail-section-text">点击左侧任意设备或下方列表“详情”按钮，右侧将立即切换为对应设备的实时数字孪生监控信息。</div>
                                        </div>
                                    </div>
                                </div>
                            </el-card>
                            
                            <!-- 设备状态列表 -->
                            <el-card shadow="hover">
                                <template slot="header">
                                    <div style="font-weight: 600;">设备状态列表</div>
                                </template>
                                <el-table :data="deviceStatusList" stripe style="width: 100%" @row-click="viewDeviceDetail">
                                    <el-table-column prop="deviceCode" label="设备编码" width="140"></el-table-column>
                                    <el-table-column prop="deviceName" label="设备名称" width="180"></el-table-column>
                                    <el-table-column prop="deviceType" label="设备类型" width="140"></el-table-column>
                                    <el-table-column prop="workshop" label="车间" width="140"></el-table-column>
                                    <el-table-column prop="status" label="状态" width="120">
                                        <template slot-scope="scope">
                                            <el-tag :type="getStatusType(scope.row.status)">
                                                {{ getStatusText(scope.row.status) }}
                                            </el-tag>
                                        </template>
                                    </el-table-column>
                                    <el-table-column prop="lastUpdateTime" label="最后更新时间"></el-table-column>
                                    <el-table-column label="操作" width="150">
                                        <template slot-scope="scope">
                                            <el-button size="small" type="primary" @click="viewDeviceDetail(scope.row)">详情</el-button>
                                        </template>
                                    </el-table-column>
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
                    filterForm: {
                        workshop: '',
                        deviceType: '',
                        status: ''
                    },
                    deviceStatusList: [],
                    allDeviceStatusList: [],
                    devices: [],
                    selectedDeviceId: null,
                    webSocket: null,
                    webSocketStatus: 'disconnected',
                    reconnectTimer: null,
                    pollingTimer: null,
                    shouldReconnect: true
                };
            },
            computed: {
                workshopOptions() {
                    return Array.from(new Set(this.allDeviceStatusList.map(device => device.workshop).filter(Boolean)));
                },
                deviceTypeOptions() {
                    return Array.from(new Set(this.allDeviceStatusList.map(device => device.deviceType).filter(Boolean)));
                },
                workshopGroups() {
                    const grouped = {};
                    this.deviceStatusList.forEach(device => {
                        const workshopName = device.workshop || '未分配车间';
                        if (!grouped[workshopName]) {
                            grouped[workshopName] = [];
                        }
                        grouped[workshopName].push(device);
                    });
                    return Object.keys(grouped).sort().map(name => {
                        const devices = grouped[name];
                        return {
                            name,
                            devices,
                            online: devices.filter(item => Number(item.status) === 1).length,
                            fault: devices.filter(item => Number(item.status) === 2).length,
                            offline: devices.filter(item => Number(item.status) === 0).length
                        };
                    });
                },
                onlineCount() {
                    return this.deviceStatusList.filter(device => Number(device.status) === 1).length;
                },
                faultCount() {
                    return this.deviceStatusList.filter(device => Number(device.status) === 2).length;
                },
                offlineCount() {
                    return this.deviceStatusList.filter(device => Number(device.status) === 0).length;
                },
                selectedDevice() {
                    return this.deviceStatusList.find(device => Number(device.id) === Number(this.selectedDeviceId))
                        || this.allDeviceStatusList.find(device => Number(device.id) === Number(this.selectedDeviceId))
                        || null;
                }
            },
            methods: {
                loadDeviceStatus() {
                    this.$http.get('/api/device/status/all')
                        .then(response => {
                            let data = response && (response.body || response.data) || [];
                            if (typeof data === 'string') {
                                data = JSON.parse(data);
                            }
                            this.allDeviceStatusList = Array.isArray(data) ? data : [];
                            this.devices = this.allDeviceStatusList;
                            this.applyDeviceFilter();
                        })
                        .catch(error => {
                            this.$message.error('加载失败');
                            console.error('加载设备状态失败:', error);
                        });
                },
                applyDeviceFilter() {
                    const workshop = this.filterForm.workshop;
                    const deviceType = this.filterForm.deviceType;
                    const status = this.filterForm.status;
                    this.deviceStatusList = this.allDeviceStatusList.filter(device => {
                        const matchWorkshop = !workshop || device.workshop === workshop;
                        const matchType = !deviceType || device.deviceType === deviceType;
                        const matchStatus = status === '' || String(device.status) === String(status);
                        return matchWorkshop && matchType && matchStatus;
                    });
                    this.syncSelectedDevice();
                },
                resetFilter() {
                    this.filterForm = {
                        workshop: '',
                        deviceType: '',
                        status: ''
                    };
                    this.loadDeviceStatus();
                },
                getStatusType(status) {
                    switch(status) {
                        case 0: return 'info';
                        case 1: return 'success';
                        case 2: return 'danger';
                        default: return 'info';
                    }
                },
                getStatusText(status) {
                    switch(status) {
                        case 0: return '离线';
                        case 1: return '在线';
                        case 2: return '故障';
                        default: return '未知';
                    }
                },
                viewDeviceDetail(row) {
                    this.selectDevice(row);
                },
                selectDevice(device) {
                    if (!device) return;
                    this.selectedDeviceId = device.id;
                },
                isDeviceSelected(device) {
                    return Number(this.selectedDeviceId) === Number(device.id);
                },
                syncSelectedDevice() {
                    if (!this.deviceStatusList.length) {
                        this.selectedDeviceId = null;
                        return;
                    }
                    const exists = this.deviceStatusList.some(device => Number(device.id) === Number(this.selectedDeviceId));
                    if (!exists) {
                        this.selectedDeviceId = this.deviceStatusList[0].id;
                    }
                },
                initDigitalTwinWorkshop() {
                    this.syncSelectedDevice();
                },
                renderDigitalTwinWorkshop() {
                    this.syncSelectedDevice();
                },
                escapeSvg(value) {
                    return String(value || '')
                        .replace(/&/g, '&amp;')
                        .replace(/</g, '&lt;')
                        .replace(/>/g, '&gt;')
                        .replace(/"/g, '&quot;');
                },
                initWebSocket() {
                    if ('WebSocket' in window) {
                        if (this.webSocket && this.webSocket.readyState === WebSocket.OPEN) {
                            return;
                        }
                        this.webSocketStatus = 'connecting';
                        const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
                        const host = window.location.host;
                        const wsUrl = `${protocol}//${host}/websocket/device`;
                        
                        this.webSocket = new WebSocket(wsUrl);
                        
                        this.webSocket.onopen = () => {
                            console.log('WebSocket连接已建立');
                            this.webSocketStatus = 'connected';
                            this.stopPolling();
                            this.$message.success('实时数据连接成功');
                        };
                        
                        this.webSocket.onmessage = (event) => {
                            try {
                                const data = JSON.parse(event.data);
                                console.log('收到实时数据:', data);
                                this.handleWebSocketData(data);
                            } catch (e) {
                                console.error('解析实时数据失败:', e);
                            }
                        };
                        
                        this.webSocket.onerror = (error) => {
                            console.error('WebSocket错误:', error);
                            this.webSocketStatus = 'error';
                            this.startPolling();
                            this.scheduleReconnect();
                        };
                        
                        this.webSocket.onclose = () => {
                            console.log('WebSocket连接已关闭');
                            this.webSocketStatus = 'closed';
                            this.startPolling();
                            this.scheduleReconnect();
                        };
                    } else {
                        this.webSocketStatus = 'unsupported';
                        this.startPolling();
                        this.$message.warning('您的浏览器不支持WebSocket，已切换为轮询刷新');
                    }
                },
                startPolling() {
                    if (this.pollingTimer) {
                        return;
                    }
                    this.pollingTimer = setInterval(() => {
                        if (this.webSocketStatus !== 'connected') {
                            this.loadDeviceStatus();
                        }
                    }, 5000);
                },
                stopPolling() {
                    if (this.pollingTimer) {
                        clearInterval(this.pollingTimer);
                        this.pollingTimer = null;
                    }
                },
                scheduleReconnect() {
                    if (!this.shouldReconnect || this.reconnectTimer) {
                        return;
                    }
                    this.reconnectTimer = setTimeout(() => {
                        this.reconnectTimer = null;
                        if (this.webSocketStatus !== 'connected') {
                            this.initWebSocket();
                        }
                    }, 5000);
                },
                closeWebSocket() {
                    this.shouldReconnect = false;
                    if (this.reconnectTimer) {
                        clearTimeout(this.reconnectTimer);
                        this.reconnectTimer = null;
                    }
                    this.stopPolling();
                    if (this.webSocket) {
                        this.webSocket.close();
                        this.webSocket = null;
                    }
                },
                applyStatusUpdate(deviceData) {
                    const deviceId = Number(deviceData.deviceId);
                    const nextStatus = this.resolveRealtimeStatus(deviceData);
                    const updateOne = device => {
                        if (Number(device.id) !== deviceId) return device;
                        return Object.assign({}, device, {
                            status: nextStatus,
                            statusText: this.getStatusText(nextStatus),
                            lastUpdateTime: this.formatNow(),
                            temperature: deviceData.temperature,
                            pressure: deviceData.pressure,
                            vibration: deviceData.vibration,
                            current: deviceData.current,
                            voltage: deviceData.voltage,
                            humidity: deviceData.humidity
                        });
                    };
                    this.allDeviceStatusList = this.allDeviceStatusList.map(updateOne);
                    this.applyDeviceFilter();
                    this.highlightDevice(deviceId);
                },
                resolveRealtimeStatus(deviceData) {
                    if ((deviceData.temperature && deviceData.temperature > 80)
                        || (deviceData.vibration && deviceData.vibration > 8)
                        || (deviceData.pressure && deviceData.pressure > 10)
                        || (deviceData.current && deviceData.current > 30)) {
                        return 2;
                    }
                    return 1;
                },
                formatNow() {
                    const pad = value => String(value).padStart(2, '0');
                    const now = new Date();
                    return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`;
                },
                handleWebSocketData(data) {
                    if (data.type === 'deviceStatus') {
                        if (data.data) {
                            this.applyStatusUpdate(data.data);
                        }
                    } else if (data.type === 'alert') {
                        this.$message.warning(`新告警: ${data.data.message}`);
                    } else if (data.type === 'system') {
                        console.log('系统消息:', data.data.message);
                    }
                },
                updateDigitalTwinWorkshop(deviceData) {
                    this.applyStatusUpdate(deviceData);
                },
                statusClassName(status) {
                    switch (Number(status)) {
                        case 1: return 'online';
                        case 2: return 'fault';
                        case 0: return 'offline';
                        default: return 'offline';
                    }
                },
                formatMetric(value, unit) {
                    if (value === null || value === undefined || value === '') {
                        return '--';
                    }
                    const num = Number(value);
                    const display = Number.isFinite(num) ? (Number.isInteger(num) ? num : num.toFixed(1)) : value;
                    return unit ? `${display} ${unit}` : String(display);
                },
                formatMetricPair(leftValue, leftUnit, rightValue, rightUnit) {
                    const left = this.formatMetric(leftValue, leftUnit);
                    const right = this.formatMetric(rightValue, rightUnit);
                    return `${left} / ${right}`;
                },
                getDeviceInsight(device) {
                    const status = Number(device.status);
                    if (status === 2) {
                        return '设备当前处于故障态，建议优先检查温度、振动与压力参数，并尽快安排运维或诊断流程介入。';
                    }
                    if (status === 0) {
                        return '设备当前离线，建议确认供电、网络连接以及采集链路是否正常，再恢复实时上报。';
                    }
                    return '设备运行状态稳定，建议持续观察关键参数波动，关注是否出现持续升温或振动异常。';
                },
                getStatusColor(status) {
                    switch(status) {
                        case 0: return { color: '#8C8C8C', borderColor: '#595959' }; // 离线
                        case 1: return { color: '#52C41A', borderColor: '#389e0d' }; // 在线
                        case 2: return { color: '#F5222D', borderColor: '#cf1322' }; // 故障
                        default: return { color: '#8C8C8C', borderColor: '#595959' }; // 未知
                    }
                },
                highlightDevice(deviceId) {
                    this.selectedDeviceId = deviceId;
                }
            },
            mounted() {
                this.loadDeviceStatus();
                this.initDigitalTwinWorkshop();
                this.initWebSocket();
            },
            beforeDestroy() {
                this.closeWebSocket();
            }
        };

        // 统计报表组件
        const Reports = {
            template: `
                <el-container>
                    <el-header>工业数据异常检测系统</el-header>
                    <el-container>
                        <Sidebar />
                        <el-main>
                            <div class="page-title">
                                <i class="el-icon-news"></i>
                                <span>统计报表</span>
                            </div>
                            
                            <!-- 报表类型选择 -->
                            <el-card shadow="hover" style="margin-bottom: 20px;">
                                <template slot="header">
                                    <div style="font-weight: 600;">报表类型</div>
                                </template>
                                <el-radio-group v-model="reportType" @change="loadReport">
                                    <el-radio-button label="deviceOperation">设备运行数据报表</el-radio-button>
                                    <el-radio-button label="alertStatistics">异常告警统计报表</el-radio-button>
                                    <el-radio-button label="faultHandling">故障处理统计报表</el-radio-button>
                                    <el-radio-button label="productPassRate">产品合格率统计报表</el-radio-button>
                                    <el-radio-button label="productionSummary">生产综合报表</el-radio-button>
                                </el-radio-group>
                            </el-card>
                            
                            <!-- 报表查询条件 -->
                            <el-card shadow="hover" style="margin-bottom: 20px;">
                                <el-form :inline="true" :model="queryForm">
                                    <el-form-item label="开始时间">
                                        <el-date-picker
                                            v-model="queryForm.startTime"
                                            type="datetime"
                                            placeholder="选择开始时间"
                                            value-format="yyyy-MM-dd HH:mm:ss">
                                        </el-date-picker>
                                    </el-form-item>
                                    <el-form-item label="结束时间">
                                        <el-date-picker
                                            v-model="queryForm.endTime"
                                            type="datetime"
                                            placeholder="选择结束时间"
                                            value-format="yyyy-MM-dd HH:mm:ss">
                                        </el-date-picker>
                                    </el-form-item>
                                    <el-form-item label="车间">
                                        <el-select v-model="queryForm.workshop" placeholder="请选择车间" clearable>
                                            <el-option label="全部车间" value=""></el-option>
                                            <el-option label="1号车间" value="1号车间"></el-option>
                                            <el-option label="2号车间" value="2号车间"></el-option>
                                            <el-option label="3号车间" value="3号车间"></el-option>
                                        </el-select>
                                    </el-form-item>
                                    <el-form-item>
                                        <el-button type="primary" @click="loadReport">查询</el-button>
                                        <el-button type="success" @click="exportReport('excel')">导出Excel</el-button>
                                        <el-button type="warning" @click="exportReport('pdf')">导出PDF</el-button>
                                    </el-form-item>
                                </el-form>
                            </el-card>
                            
                            <!-- 报表统计卡片 -->
                            <el-row :gutter="20" style="margin-bottom: 20px;" v-if="reportData">
                                <el-col :span="6" v-for="(stat, key) in reportData.statistics" :key="key">
                                    <div class="stat-card">
                                        <div class="stat-label">{{ getStatLabel(key) }}</div>
                                        <div class="stat-number">{{ stat }}</div>
                                    </div>
                                </el-col>
                            </el-row>
                            
                            <!-- 报表图表 -->
                            <el-card shadow="hover" v-if="reportData">
                                <template slot="header">
                                    <div style="font-weight: 600;">报表图表</div>
                                </template>
                                <div id="reportChart" class="chart-container"></div>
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
                    reportType: 'deviceOperation',
                    queryForm: {
                        startTime: '',
                        endTime: '',
                        workshop: ''
                    },
                    reportData: null,
                    reportChart: null
                };
            },
            methods: {
                getStatLabel(key) {
                    const labels = {
                        totalDevices: '设备总数',
                        onlineDevices: '在线设备',
                        offlineDevices: '离线设备',
                        faultDevices: '故障设备',
                        averageUptimeRate: '平均开机率',
                        totalAlerts: '告警总数',
                        handledAlerts: '已处理告警',
                        unhandledAlerts: '未处理告警',
                        highLevelAlerts: '高级告警',
                        mediumLevelAlerts: '中级告警',
                        lowLevelAlerts: '低级告警',
                        totalFaults: '故障总数',
                        resolvedFaults: '已解决故障',
                        unresolvedFaults: '未解决故障',
                        averageHandlingTime: '平均处理时间',
                        maxHandlingTime: '最长处理时间',
                        minHandlingTime: '最短处理时间',
                        totalProducts: '产品总数',
                        passProducts: '合格产品',
                        failProducts: '不合格产品',
                        passRate: '合格率',
                        oee: '设备综合效率(OEE)',
                        uptimeRate: '开机率',
                        alertCount: '告警数量',
                        avgFaultHandlingTime: '平均故障处理时间',
                        productPassRate: '产品合格率'
                    };
                    return labels[key] || key;
                },
                loadReport() {
                    let url = `/api/report/${this.reportType}?startTime=${this.queryForm.startTime || ''}&endTime=${this.queryForm.endTime || ''}`;
                    if (this.queryForm.workshop) {
                        url += `&workshop=${this.queryForm.workshop}`;
                    }
                    
                    this.$http.get(url)
                        .then(response => {
                            this.reportData = response.data;
                            this.$message.success('报表加载成功');
                            this.$nextTick(() => {
                                this.initReportChart();
                            });
                        })
                        .catch(error => {
                            this.$message.error('报表加载失败');
                            console.error('加载报表失败:', error);
                        });
                },
                exportReport(format) {
                    this.$message.info(`导出${format.toUpperCase()}报表功能待实现`);
                },
                initReportChart() {
                    if (typeof echarts === 'undefined') {
                        console.error('ECharts未加载，无法初始化图表');
                        return;
                    }
                    
                    const chartEl = document.getElementById('reportChart');
                    if (!chartEl) {
                        console.error('图表容器元素不存在，无法初始化图表');
                        return;
                    }
                    
                    if (this.reportChart) {
                        this.reportChart.dispose();
                    }
                    
                    this.reportChart = echarts.init(chartEl);
                    
                    // 生成模拟图表数据
                    const option = {
                        title: {
                            text: this.reportData.reportType || '报表图表',
                            left: 'center',
                            textStyle: {
                                fontSize: 14,
                                fontWeight: 'normal'
                            }
                        },
                        tooltip: {
                            trigger: 'axis',
                            axisPointer: {
                                type: 'shadow'
                            }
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
                                color: '#666'
                            }
                        },
                        yAxis: {
                            type: 'value',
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
                        series: [{
                            data: [12, 19, 15, 17, 14, 16],
                            type: 'bar',
                            itemStyle: {
                                color: '#1890FF'
                            }
                        }]
                    };
                    
                    this.reportChart.setOption(option);
                    
                    window.addEventListener('resize', this.handleResize);
                },
                handleResize() {
                    if (this.reportChart) {
                        this.reportChart.resize();
                    }
                }
            },
            mounted() {
                this.loadReport();
            },
            beforeDestroy() {
                window.removeEventListener('resize', this.handleResize);
                if (this.reportChart) {
                    this.reportChart.dispose();
                }
            }
        };

        // 任务管理组件
