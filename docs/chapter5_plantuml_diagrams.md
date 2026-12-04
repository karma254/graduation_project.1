# 第5章配图 PlantUML 代码索引

本目录根据第5章“系统实现”和当前项目代码结构整理了 15 张配图。图中保留实现层面的关键类、接口、数据库和前端页面，但控制节点数量与文字长度，适合插入论文后缩放展示。

| 章节 | 图名 | PlantUML 文件 |
|---|---|---|
| 5.1 开发与运行环境 | 图5-1 系统开发与运行环境图 | `docs/plantuml/chapter5/5_1_environment_stack.puml` |
| 5.1.3 项目目录结构 | 图5-2 项目目录结构图 | `docs/plantuml/chapter5/5_1_3_project_structure.puml` |
| 5.2.1 项目启动与基础配置 | 图5-3 项目启动与基础配置实现图 | `docs/plantuml/chapter5/5_2_1_startup_config.puml` |
| 5.2.2 设备管理模块实现 | 图5-4 设备管理模块实现流程图 | `docs/plantuml/chapter5/5_2_2_device_management_impl.puml` |
| 5.2.3 数据采集模块实现 | 图5-5 数据采集模块实现流程图 | `docs/plantuml/chapter5/5_2_3_data_collection_impl.puml` |
| 5.2.4 多模态异常检测模块实现 | 图5-6 多模态异常检测实现图 | `docs/plantuml/chapter5/5_2_4_anomaly_detection_impl.puml` |
| 5.2.5 实时告警模块实现 | 图5-7 实时告警模块实现图 | `docs/plantuml/chapter5/5_2_5_realtime_alert_impl.puml` |
| 5.2.6 知识图谱智能诊断模块实现 | 图5-8 知识图谱智能诊断实现图 | `docs/plantuml/chapter5/5_2_6_knowledge_graph_impl.puml` |
| 5.2.7 全局异常处理与接口规范 | 图5-9 全局异常处理与接口规范图 | `docs/plantuml/chapter5/5_2_7_exception_api_impl.puml` |
| 5.3.1 前端框架与页面结构 | 图5-10 前端页面结构实现图 | `docs/plantuml/chapter5/5_3_1_frontend_structure.puml` |
| 5.3.2 设备管理页面实现 | 图5-11 设备管理页面实现图 | `docs/plantuml/chapter5/5_3_2_device_page_impl.puml` |
| 5.3.3 实时数据监控页面实现 | 图5-12 实时数据监控页面实现图 | `docs/plantuml/chapter5/5_3_3_realtime_monitor_page_impl.puml` |
| 5.3.4 告警中心与实时推送页面实现 | 图5-13 告警中心与实时推送页面实现图 | `docs/plantuml/chapter5/5_3_4_alert_page_impl.puml` |
| 5.3.5 智能诊断页面实现 | 图5-14 智能诊断页面实现图 | `docs/plantuml/chapter5/5_3_5_diagnosis_page_impl.puml` |
| 5.3.6 数据可视化看板页面实现 | 图5-15 数据可视化看板页面实现图 | `docs/plantuml/chapter5/5_3_6_dashboard_page_impl.puml` |

## 渲染建议

如果本机已安装 PlantUML，可在项目根目录执行：

```powershell
plantuml -tpng docs/plantuml/chapter5/*.puml
```

如需生成 SVG：

```powershell
plantuml -tsvg docs/plantuml/chapter5/*.puml
```

## 与代码的对应关系

- 启动与配置：`SpringbootApplication`、`application.yml`、`pom.xml`。
- 设备管理：`DeviceController`、`DeviceServiceImpl`、`DeviceMapper`、`device.html`。
- 数据采集：`EnhancedDataSimulator`、`DeviceDataServiceImpl`、`device_data`。
- 异常检测：`AnomalyDetectionService`、`AnomalyRecordMapper`、`AlarmServiceImpl`。
- 实时告警：`WebSocketConfig`、`DeviceWebSocketHandler`、`AlertServiceImpl`、`alert.html`。
- 智能诊断：`DiagnosisController`、`KnowledgeGraphServiceImpl`、`DiagnosisKnowledgeGraphServiceImpl`、`DiagnosisReportServiceImpl`。
- 前端实现：`device.html`、`alert.html`、`diagnosis.html`、`dashboard.html`、`image-anomaly.html`。

说明：当前源码中实际时序检测服务类为 `AnomalyDetectionService`；未检索到 `TimeSeriesAnomalyDetectionService` 和 `ImageAnomalyDetectionService` 这两个类名。图中按真实代码命名呈现，并将图像检测作为页面入口与设计功能体现。
