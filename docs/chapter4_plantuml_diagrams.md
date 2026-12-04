# 第4章配图 PlantUML 代码索引

本目录根据第4章“系统设计”和当前项目代码结构整理了 15 张配图。当前版本为论文插图精简版，压缩了节点数量、字段数量和接口细节，适合插入论文后按版面缩放展示。

| 章节 | 图名 | PlantUML 文件 |
|---|---|---|
| 4.1.1 设计目标与原则 | 图4-1 系统设计目标与原则图 | `docs/plantuml/chapter4/4_1_1_design_goals_principles.puml` |
| 4.1.2 系统总体架构设计 | 图4-2 系统总体架构设计图 | `docs/plantuml/chapter4/4_1_2_overall_architecture.puml` |
| 4.2 系统功能结构设计 | 图4-3 系统功能结构设计图 | `docs/plantuml/chapter4/4_2_function_structure.puml` |
| 4.3.1 设备管理模块详细设计 | 图4-4 设备管理模块详细设计图 | `docs/plantuml/chapter4/4_3_1_device_management_design.puml` |
| 4.3.2 数据采集模块设计 | 图4-5 数据采集模块详细设计图 | `docs/plantuml/chapter4/4_3_2_data_collection_design.puml` |
| 4.3.3 多模态异常检测模块设计 | 图4-6 多模态异常检测模块详细设计图 | `docs/plantuml/chapter4/4_3_3_multimodal_anomaly_design.puml` |
| 4.3.4 实时告警模块设计 | 图4-7 实时告警模块详细设计图 | `docs/plantuml/chapter4/4_3_4_realtime_alert_design.puml` |
| 4.3.5 知识图谱智能诊断模块设计 | 图4-8 知识图谱智能诊断模块详细设计图 | `docs/plantuml/chapter4/4_3_5_knowledge_graph_diagnosis_design.puml` |
| 4.3.6 数据可视化模块设计 | 图4-9 数据可视化模块详细设计图 | `docs/plantuml/chapter4/4_3_6_visualization_design.puml` |
| 4.4.1 MySQL业务数据库设计 | 图4-10 MySQL业务数据库ER设计图 | `docs/plantuml/chapter4/4_4_1_mysql_database_er.puml` |
| 4.4.2 Neo4j知识图谱设计 | 图4-11 Neo4j知识图谱设计示意图 | `docs/plantuml/chapter4/4_4_2_neo4j_knowledge_graph.puml` |
| 4.5.1 数据采集与异常检测流程 | 图4-12 数据采集与异常检测流程图 | `docs/plantuml/chapter4/4_5_1_collection_anomaly_flow.puml` |
| 4.5.2 告警处理流程 | 图4-13 告警处理流程图 | `docs/plantuml/chapter4/4_5_2_alarm_handling_flow.puml` |
| 4.5.3 智能诊断流程 | 图4-14 智能诊断流程图 | `docs/plantuml/chapter4/4_5_3_intelligent_diagnosis_flow.puml` |
| 4.6 接口设计 | 图4-15 系统接口设计图 | `docs/plantuml/chapter4/4_6_interface_design.puml` |

## 渲染建议

如果本机已安装 PlantUML，可在项目根目录执行：

```powershell
plantuml -tpng docs/plantuml/chapter4/*.puml
```

如需生成 SVG：

```powershell
plantuml -tsvg docs/plantuml/chapter4/*.puml
```

## 与代码的对应关系

- 总体架构：`SpringbootApplication`、`controller`、`service`、`mapper`、`repository`、`templates/home`。
- 设备管理：`DeviceController`、`DeviceServiceImpl`、`DeviceMapper`、`Device`。
- 数据采集：`EnhancedDataSimulator`、`DeviceDataServiceImpl`、`DeviceDataRepositoryImpl`、`DeviceData`。
- 异常检测：`AnomalyDetectionService`、`AnomalyRecordMapper`、`AlertThresholdMapper`。
- 实时告警：`AlertController`、`AlarmController`、`AlertServiceImpl`、`AlarmServiceImpl`、`DeviceWebSocketHandler`、`WebSocketConfig`。
- 知识图谱诊断：`DiagnosisController`、`DiagnosisKnowledgeGraphServiceImpl`、`DiagnosisReportServiceImpl`、`DeviceNode`、`FaultNode`、`CauseNode`、`SymptomNode`、`SolutionNode`、`MaintenanceNode`。
- 可视化：`dashboard.html`、`device.html`、ECharts、`ProductionMetricsController`、`AnomalyAnalysisController`、`WorkshopLayoutController`。
- 数据库：`db/sys_schema_complete.sql`、`application.yml` 中 MySQL 与 Neo4j 配置。

说明：图中仅保留论文展示所需的核心信息。第4章中“3σ滑动窗口”和“图像异常检测”属于章节设计方案；当前源码中时序静态阈值检测已由 `AnomalyDetectionService` 明确实现。
