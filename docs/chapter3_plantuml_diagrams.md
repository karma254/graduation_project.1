# 第3章配图 PlantUML 代码索引

本目录根据第3章“系统需求分析”和当前项目代码结构整理了 10 张配图。当前版本为论文插图精简版，重点保留核心流程、核心模块和关键关系，避免图片缩放后文字过小。

| 章节 | 图名 | PlantUML 文件 |
|---|---|---|
| 3.1 系统总体需求 | 图3-1 系统总体需求与业务闭环图 | `docs/plantuml/chapter3/3_1_overall_requirement.puml` |
| 3.2 功能性需求 | 图3-2 系统功能模块结构图 | `docs/plantuml/chapter3/3_2_function_modules.puml` |
| 3.2.1 设备管理模块 | 图3-3 设备管理模块业务流程图 | `docs/plantuml/chapter3/3_2_1_device_management_activity.puml` |
| 3.2.2 实时数据采集模块 | 图3-4 实时数据采集与持久化时序图 | `docs/plantuml/chapter3/3_2_2_data_collection_sequence.puml` |
| 3.2.3 多模态异常检测模块 | 图3-5 多模态异常检测流程图 | `docs/plantuml/chapter3/3_2_3_anomaly_detection_activity.puml` |
| 3.2.4 实时告警管理模块 | 图3-6 实时告警管理状态流转图 | `docs/plantuml/chapter3/3_2_4_alert_management_state.puml` |
| 3.2.5 知识图谱智能诊断模块 | 图3-7 基于知识图谱的智能诊断关系与流程图 | `docs/plantuml/chapter3/3_2_5_knowledge_graph_diagnosis.puml` |
| 3.2.6 数据可视化与看板模块 | 图3-8 数据可视化与看板数据流图 | `docs/plantuml/chapter3/3_2_6_dashboard_visualization.puml` |
| 3.3 非功能性需求 | 图3-9 系统非功能性需求结构图 | `docs/plantuml/chapter3/3_3_nonfunctional_requirements.puml` |
| 3.4 系统用例分析 | 图3-10 系统用例图 | `docs/plantuml/chapter3/3_4_use_case.puml` |

## 渲染建议

如果本机已安装 PlantUML，可在项目根目录执行：

```powershell
plantuml -tpng docs/plantuml/chapter3/*.puml
```

如需生成 SVG：

```powershell
plantuml -tsvg docs/plantuml/chapter3/*.puml
```

## 与代码的对应关系

- 设备管理：`DeviceController`、`DeviceServiceImpl`、`DeviceMapper`、`Device`。
- 数据采集：`EnhancedDataSimulator`、`DeviceDataServiceImpl`、`DeviceDataRepositoryImpl`、`DeviceData`。
- 异常检测：`AnomalyDetectionService`、`AnomalyRecordMapper`、`AlarmServiceImpl`。
- 告警推送：`AlertController`、`AlarmController`、`DeviceWebSocketHandler`、`WebSocketConfig`。
- 知识图谱诊断：`DiagnosisController`、`DiagnosisKnowledgeGraphServiceImpl`、`DiagnosisReportServiceImpl`、Neo4j。
- 可视化看板：`dashboard.html`、`device.html`、ECharts、`ProductionMetricsController`、`WorkshopLayoutController`。

说明：图中仅保留论文展示所需的核心信息。时序异常检测在后端源码中已有明确实现；图像异常检测在章节内容和 `image-anomaly.html` 页面入口中体现。
