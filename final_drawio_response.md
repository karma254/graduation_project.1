### 图2-1 系统整体技术栈架构图
**生成依据**：基于对应PlantUML代码转换
**说明**：与原PlantUML图内容完全一致，仅优化视觉风格
**Draw.io XML代码**：
```xml
<?xml version="1.0" encoding="UTF-8"?>
<mxfile host="app.diagrams.net" version="22.1.16" type="device">
  <diagram id="diagram-21" name="图2-1 系统整体技术栈架构图">
    <mxGraphModel dx="1500" dy="1100" grid="1" gridSize="10" guides="1" tooltips="1" connect="1" arrows="1" fold="1" page="1" pageScale="1" pageWidth="850" pageHeight="1100" math="0" shadow="0">
      <root>
        <mxCell id="0"/>
        <mxCell id="1" parent="0"/>
<mxCell id="2" value="图2-1 系统整体技术栈架构图" style="text;html=1;align=center;verticalAlign=middle;whiteSpace=wrap;strokeColor=none;fillColor=none;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="270" y="20" width="520" height="30" as="geometry"/></mxCell>
<mxCell id="3" value="前端展示层
Vue.js / Element UI / Thymeleaf / ECharts / SVG" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="220" y="80" width="420" height="72" as="geometry"/></mxCell>
<mxCell id="4" value="接口控制层
@RestController / RESTful API / WebSocket / DTO" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="220" y="180" width="420" height="72" as="geometry"/></mxCell>
<mxCell id="5" value="业务服务层
DeviceService / AnomalyDetectionService / AlertService / DiagnosisService / ReportService" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="220" y="280" width="420" height="84" as="geometry"/></mxCell>
<mxCell id="6" value="数据访问层
MyBatis Mapper / Neo4jClient / Repository / Druid" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="220" y="396" width="420" height="84" as="geometry"/></mxCell>
<mxCell id="7" value="数据存储层
MySQL 8.0 / Neo4j 4.4 / 本地静态资源" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="220" y="512" width="420" height="72" as="geometry"/></mxCell>
<mxCell id="8" value="横切关注点
AOP / 参数校验 / 全局异常处理 / 日志 / 定时任务" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#F0F7FF;strokeColor=#69B1FF;strokeWidth=1.5;dashed=1;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="690" y="160" width="240" height="180" as="geometry"/></mxCell>
<mxCell id="9" value="代码依据说明
Spring Boot + Vue.js + MyBatis + Neo4jClient + WebSocket + ECharts" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#F0F7FF;strokeColor=#69B1FF;strokeWidth=1.5;dashed=1;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="690" y="390" width="240" height="150" as="geometry"/></mxCell>
<mxCell id="10" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="3" target="4"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="11" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="4" target="5"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="12" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="5" target="6"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="13" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="6" target="7"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="14" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="8" target="4"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="15" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="8" target="5"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="16" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="8" target="6"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="17" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="8" target="7"><mxGeometry relative="1" as="geometry"/></mxCell>
      </root>
    </mxGraphModel>
  </diagram>
</mxfile>
```
### 图3-1 系统用例图
**生成依据**：基于对应PlantUML代码转换
**说明**：与原PlantUML图内容完全一致，仅优化视觉风格
**Draw.io XML代码**：
```xml
<?xml version="1.0" encoding="UTF-8"?>
<mxfile host="app.diagrams.net" version="22.1.16" type="device">
  <diagram id="diagram-31" name="图3-1 系统用例图">
    <mxGraphModel dx="1500" dy="1100" grid="1" gridSize="10" guides="1" tooltips="1" connect="1" arrows="1" fold="1" page="1" pageScale="1" pageWidth="850" pageHeight="1100" math="0" shadow="0">
      <root>
        <mxCell id="0"/>
        <mxCell id="1" parent="0"/>
<mxCell id="2" value="图3-1 系统用例图" style="text;html=1;align=center;verticalAlign=middle;whiteSpace=wrap;strokeColor=none;fillColor=none;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="300" y="20" width="380" height="30" as="geometry"/></mxCell>
<mxCell id="3" value="管理员" style="shape=umlActor;verticalLabelPosition=bottom;verticalAlign=top;html=1;outlineConnect=0;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="70" y="220" width="60" height="80" as="geometry"/></mxCell>
<mxCell id="4" value="运维人员" style="shape=umlActor;verticalLabelPosition=bottom;verticalAlign=top;html=1;outlineConnect=0;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="70" y="420" width="60" height="80" as="geometry"/></mxCell>
<mxCell id="5" value="工业智能决策系统" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#F0F7FF;strokeColor=#4080FF;strokeWidth=2;fontSize=12;fontStyle=1;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="230" y="110" width="560" height="520" as="geometry"/></mxCell>
<mxCell id="6" value="设备管理" style="ellipse;whiteSpace=wrap;html=1;aspect=fixed;fillColor=#FFFFFF;strokeColor=#4080FF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="320" y="160" width="120" height="48" as="geometry"/></mxCell>
<mxCell id="7" value="用户管理" style="ellipse;whiteSpace=wrap;html=1;aspect=fixed;fillColor=#FFFFFF;strokeColor=#4080FF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="500" y="160" width="120" height="48" as="geometry"/></mxCell>
<mxCell id="8" value="阈值配置" style="ellipse;whiteSpace=wrap;html=1;aspect=fixed;fillColor=#FFFFFF;strokeColor=#4080FF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="500" y="230" width="120" height="48" as="geometry"/></mxCell>
<mxCell id="9" value="任务管理" style="ellipse;whiteSpace=wrap;html=1;aspect=fixed;fillColor=#FFFFFF;strokeColor=#4080FF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="320" y="230" width="120" height="48" as="geometry"/></mxCell>
<mxCell id="10" value="数据采集查看" style="ellipse;whiteSpace=wrap;html=1;aspect=fixed;fillColor=#FFFFFF;strokeColor=#4080FF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="320" y="320" width="120" height="48" as="geometry"/></mxCell>
<mxCell id="11" value="异常检测" style="ellipse;whiteSpace=wrap;html=1;aspect=fixed;fillColor=#FFFFFF;strokeColor=#4080FF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="500" y="320" width="120" height="48" as="geometry"/></mxCell>
<mxCell id="12" value="告警查看 / 处理" style="ellipse;whiteSpace=wrap;html=1;aspect=fixed;fillColor=#FFFFFF;strokeColor=#4080FF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="320" y="390" width="120" height="56" as="geometry"/></mxCell>
<mxCell id="13" value="故障诊断" style="ellipse;whiteSpace=wrap;html=1;aspect=fixed;fillColor=#FFFFFF;strokeColor=#4080FF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="500" y="390" width="120" height="48" as="geometry"/></mxCell>
<mxCell id="14" value="数据看板" style="ellipse;whiteSpace=wrap;html=1;aspect=fixed;fillColor=#FFFFFF;strokeColor=#4080FF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="320" y="470" width="120" height="48" as="geometry"/></mxCell>
<mxCell id="15" value="图像异常检测（预留）" style="ellipse;whiteSpace=wrap;html=1;aspect=fixed;fillColor=#FFFFFF;strokeColor=#808080;strokeWidth=1.5;dashed=1;fontSize=12;fontColor=#6B7280;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="500" y="470" width="150" height="52" as="geometry"/></mxCell>
<mxCell id="16" value="维护管理" style="ellipse;whiteSpace=wrap;html=1;aspect=fixed;fillColor=#FFFFFF;strokeColor=#4080FF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="410" y="550" width="120" height="48" as="geometry"/></mxCell>
<mxCell id="17" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="3" target="6"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="18" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="3" target="7"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="19" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="3" target="8"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="20" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="3" target="9"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="21" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="3" target="16"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="22" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="4" target="10"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="23" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="4" target="11"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="24" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="4" target="12"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="25" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="4" target="13"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="26" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="4" target="14"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="27" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="4" target="15"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="28" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="6" target="5"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="29" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="7" target="5"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="30" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="8" target="5"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="31" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="9" target="5"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="32" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="10" target="5"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="33" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="11" target="5"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="34" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="12" target="5"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="35" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="13" target="5"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="36" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="14" target="5"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="37" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="15" target="5"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="38" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="16" target="5"><mxGeometry relative="1" as="geometry"/></mxCell>
      </root>
    </mxGraphModel>
  </diagram>
</mxfile>
```
### 图4-1 系统总体分层架构图
**生成依据**：基于对应PlantUML代码转换
**说明**：与原PlantUML图内容完全一致，仅优化视觉风格
**Draw.io XML代码**：
```xml
<?xml version="1.0" encoding="UTF-8"?>
<mxfile host="app.diagrams.net" version="22.1.16" type="device">
  <diagram id="diagram-41" name="图4-1 系统总体分层架构图">
    <mxGraphModel dx="1500" dy="1100" grid="1" gridSize="10" guides="1" tooltips="1" connect="1" arrows="1" fold="1" page="1" pageScale="1" pageWidth="850" pageHeight="1100" math="0" shadow="0">
      <root>
        <mxCell id="0"/>
        <mxCell id="1" parent="0"/>
<mxCell id="2" value="图4-1 系统总体分层架构图" style="text;html=1;align=center;verticalAlign=middle;whiteSpace=wrap;strokeColor=none;fillColor=none;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="280" y="20" width="520" height="30" as="geometry"/></mxCell>
<mxCell id="3" value="表现层
登录页 / 设备页 / 告警页 / 诊断页 / 看板页" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="220" y="80" width="420" height="72" as="geometry"/></mxCell>
<mxCell id="4" value="Web/API层
DeviceController / AlarmController / DiagnosisController / ReportController / WebSocketConfig" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="220" y="180" width="420" height="84" as="geometry"/></mxCell>
<mxCell id="5" value="应用服务层
DeviceServiceImpl / EnhancedDataSimulator / AnomalyDetectionService / AlertServiceImpl / DiagnosisKnowledgeGraphServiceImpl" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="220" y="296" width="420" height="96" as="geometry"/></mxCell>
<mxCell id="6" value="持久层
DeviceMapper / AlertMapper / AnomalyRecordMapper / TaskMapper / MaintenanceRecordMapper" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="220" y="424" width="420" height="84" as="geometry"/></mxCell>
<mxCell id="7" value="数据层
MySQL 业务表 + Neo4j 图数据库" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="220" y="540" width="420" height="72" as="geometry"/></mxCell>
<mxCell id="8" value="横切层
异常处理 / 参数校验 / 日志 / 调度 / 事务 / 统一返回" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#F0F7FF;strokeColor=#69B1FF;strokeWidth=1.5;dashed=1;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="690" y="170" width="250" height="170" as="geometry"/></mxCell>
<mxCell id="9" value="分层说明
前后端分离、控制层-服务层-持久层-数据层清晰解耦" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#F0F7FF;strokeColor=#69B1FF;strokeWidth=1.5;dashed=1;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="690" y="385" width="250" height="140" as="geometry"/></mxCell>
<mxCell id="10" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="3" target="4"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="11" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="4" target="5"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="12" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="5" target="6"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="13" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="6" target="7"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="14" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="8" target="4"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="15" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="8" target="5"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="16" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="8" target="6"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="17" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="8" target="7"><mxGeometry relative="1" as="geometry"/></mxCell>
      </root>
    </mxGraphModel>
  </diagram>
</mxfile>
```
### 图4-2 核心功能模块图
**生成依据**：基于对应PlantUML代码转换
**说明**：与原PlantUML图内容完全一致，仅优化视觉风格
**Draw.io XML代码**：
```xml
<?xml version="1.0" encoding="UTF-8"?>
<mxfile host="app.diagrams.net" version="22.1.16" type="device">
  <diagram id="diagram-42" name="图4-2 核心功能模块图">
    <mxGraphModel dx="1500" dy="1100" grid="1" gridSize="10" guides="1" tooltips="1" connect="1" arrows="1" fold="1" page="1" pageScale="1" pageWidth="850" pageHeight="1100" math="0" shadow="0">
      <root>
        <mxCell id="0"/>
        <mxCell id="1" parent="0"/>
<mxCell id="2" value="图4-2 核心功能模块图" style="text;html=1;align=center;verticalAlign=middle;whiteSpace=wrap;strokeColor=none;fillColor=none;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="290" y="20" width="440" height="30" as="geometry"/></mxCell>
<mxCell id="3" value="核心功能模块" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="340" y="70" width="150" height="52" as="geometry"/></mxCell>
<mxCell id="4" value="设备管理模块" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="110" y="170" width="130" height="52" as="geometry"/></mxCell>
<mxCell id="5" value="数据采集模块" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="250" y="170" width="130" height="52" as="geometry"/></mxCell>
<mxCell id="6" value="时序数据异常检测模块" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="390" y="170" width="160" height="52" as="geometry"/></mxCell>
<mxCell id="7" value="告警管理模块" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="560" y="170" width="130" height="52" as="geometry"/></mxCell>
<mxCell id="8" value="知识图谱诊断模块" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="700" y="170" width="150" height="52" as="geometry"/></mxCell>
<mxCell id="9" value="数据可视化模块" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="860" y="170" width="130" height="52" as="geometry"/></mxCell>
<mxCell id="10" value="图像异常检测模块（预留）" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FAFAFA;strokeColor=#9CA3AF;strokeWidth=1.5;dashed=1;fontSize=12;fontColor=#6B7280;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="1020" y="170" width="180" height="52" as="geometry"/></mxCell>
<mxCell id="11" value="查询 / 编辑 / 删除 / 状态切换" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="95" y="260" width="160" height="52" as="geometry"/></mxCell>
<mxCell id="12" value="模拟生成 / 历史查询" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="245" y="260" width="150" height="52" as="geometry"/></mxCell>
<mxCell id="13" value="静态阈值 / 异常联动" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="395" y="260" width="160" height="52" as="geometry"/></mxCell>
<mxCell id="14" value="列表查询 / 状态处理" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="560" y="260" width="150" height="52" as="geometry"/></mxCell>
<mxCell id="15" value="症状匹配 / 原因方案推荐" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="700" y="260" width="170" height="52" as="geometry"/></mxCell>
<mxCell id="16" value="KPI 看板 / 趋势图与布局图" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="850" y="260" width="180" height="52" as="geometry"/></mxCell>
<mxCell id="17" value="上传入口 / 预览区域 / 结果卡片框架" style="rounded=1;whiteSpace=wrap;html=1;align=center;verticalAlign=middle;fillColor=#FAFAFA;strokeColor=#9CA3AF;strokeWidth=1.5;dashed=1;fontSize=12;fontColor=#6B7280;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="1010" y="260" width="200" height="60" as="geometry"/></mxCell>
<mxCell id="18" value="已实现功能" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#F0F7FF;strokeColor=#69B1FF;strokeWidth=1.5;dashed=1;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="110" y="360" width="110" height="40" as="geometry"/></mxCell>
<mxCell id="19" value="预留功能" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#F0F7FF;strokeColor=#69B1FF;strokeWidth=1.5;dashed=1;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="240" y="360" width="110" height="40" as="geometry"/></mxCell>
<mxCell id="20" value="图例：蓝色实线=已实现；灰色虚线=预留" style="text;html=1;align=center;verticalAlign=middle;whiteSpace=wrap;strokeColor=none;fillColor=none;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="380" y="368" width="320" height="24" as="geometry"/></mxCell>
<mxCell id="21" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="3" target="4"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="22" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="3" target="5"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="23" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="3" target="6"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="24" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="3" target="7"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="25" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="3" target="8"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="26" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="3" target="9"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="27" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="3" target="10"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="28" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="4" target="11"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="29" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="5" target="12"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="30" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="6" target="13"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="31" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="7" target="14"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="32" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="8" target="15"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="33" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="9" target="16"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="34" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="10" target="17"><mxGeometry relative="1" as="geometry"/></mxCell>
      </root>
    </mxGraphModel>
  </diagram>
</mxfile>
```
### 图4-3 MySQL业务数据库ER图
**生成依据**：基于对应PlantUML代码转换
**说明**：与原PlantUML图内容完全一致，仅优化视觉风格
**Draw.io XML代码**：
```xml
<?xml version="1.0" encoding="UTF-8"?>
<mxfile host="app.diagrams.net" version="22.1.16" type="device">
  <diagram id="diagram-43" name="图4-3 MySQL业务数据库ER图">
    <mxGraphModel dx="1600" dy="950" grid="1" gridSize="10" guides="1" tooltips="1" connect="1" arrows="1" fold="1" page="1" pageScale="1" pageWidth="850" pageHeight="1100" math="0" shadow="0">
      <root>
        <mxCell id="0"/>
        <mxCell id="1" parent="0"/>
<mxCell id="2" value="图4-3 MySQL业务数据库ER图" style="text;html=1;align=center;verticalAlign=middle;whiteSpace=wrap;strokeColor=none;fillColor=none;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="300" y="20" width="420" height="30" as="geometry"/></mxCell>
<mxCell id="3" value="账号与任务" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#F0F7FF;strokeColor=#4080FF;strokeWidth=2;fontSize=12;fontStyle=1;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="40" y="70" width="330" height="500" as="geometry"/></mxCell>
<mxCell id="4" value="设备与采集" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#F0F7FF;strokeColor=#4080FF;strokeWidth=2;fontSize=12;fontStyle=1;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="390" y="70" width="280" height="500" as="geometry"/></mxCell>
<mxCell id="5" value="异常与告警" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#F0F7FF;strokeColor=#4080FF;strokeWidth=2;fontSize=12;fontStyle=1;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="690" y="70" width="300" height="500" as="geometry"/></mxCell>
<mxCell id="6" value="维护管理" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#F0F7FF;strokeColor=#4080FF;strokeWidth=2;fontSize=12;fontStyle=1;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="1010" y="70" width="400" height="500" as="geometry"/></mxCell>
<mxCell id="7" value="tb_user
PK id
username
password" style="rounded=0;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=1.5;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="60" y="120" width="130" height="100" as="geometry"/></mxCell>
<mxCell id="8" value="task
PK id
task_name
task_type
user_id FK
device_id FK
status
start_time
end_time" style="rounded=0;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=1.5;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="60" y="250" width="130" height="140" as="geometry"/></mxCell>
<mxCell id="9" value="device_modify_request
PK id
device_id FK
user_id FK
request_type
request_content
status
handle_result" style="rounded=0;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=1.5;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="200" y="250" width="150" height="150" as="geometry"/></mxCell>
<mxCell id="10" value="device
PK id
device_code
device_name
device_type
model
workshop
location
status" style="rounded=0;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=1.5;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="410" y="120" width="120" height="180" as="geometry"/></mxCell>
<mxCell id="11" value="device_data
PK id
device_id FK
collect_time
temperature
pressure
vibration
humidity
current
voltage" style="rounded=0;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=1.5;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="540" y="120" width="130" height="190" as="geometry"/></mxCell>
<mxCell id="12" value="anomaly_record
PK id
device_id FK
anomaly_time
anomaly_type
anomaly_value
normal_range
status" style="rounded=0;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=1.5;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="710" y="120" width="140" height="180" as="geometry"/></mxCell>
<mxCell id="13" value="alert
PK id
anomaly_id FK
alert_level
alert_time
status
handler
handle_time
handle_remark" style="rounded=0;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=1.5;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="710" y="330" width="150" height="180" as="geometry"/></mxCell>
<mxCell id="14" value="anomaly_verification
PK id
alert_id FK
anomaly_id FK
user_id FK
verification_result
handling_result
status" style="rounded=0;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=1.5;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="860" y="330" width="150" height="180" as="geometry"/></mxCell>
<mxCell id="15" value="maintenance_execution
PK id
solution_id
fault_id
device_id FK
user_id FK
execution_steps
execution_result
status" style="rounded=0;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=1.5;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="1030" y="120" width="150" height="190" as="geometry"/></mxCell>
<mxCell id="16" value="maintenance_record
PK id
device_id FK
device_code
fault_name
maintenance_steps
maintenance_result
maintenance_person
status" style="rounded=0;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=1.5;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="1190" y="120" width="170" height="190" as="geometry"/></mxCell>
<mxCell id="17" value="workshop_layout
PK id
workshop_name
layout_data
status" style="rounded=0;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=1.5;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="1030" y="330" width="150" height="120" as="geometry"/></mxCell>
<mxCell id="18" value="alert_threshold
PK id
device_code
device_type
parameter_name
min_value
max_value
status" style="rounded=0;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=1.5;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="1190" y="330" width="170" height="150" as="geometry"/></mxCell>
<mxCell id="19" value="system_config
PK id
config_key
config_value
config_name
config_type
status" style="rounded=0;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=1.5;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="1380" y="330" width="160" height="150" as="geometry"/></mxCell>
<mxCell id="20" value="Neo4j 关联说明
故障、症状、原因、解决方案与维护建议由图数据库维护；MySQL 负责业务表与事务记录。" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#F0F7FF;strokeColor=#69B1FF;strokeWidth=1.5;dashed=1;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="1030" y="560" width="320" height="90" as="geometry"/></mxCell>
<mxCell id="21" value="user_id FK" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="7" target="8"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="22" value="user_id FK" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="7" target="9"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="23" value="device_id FK" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="8" target="10"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="24" value="user_id FK" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="8" target="7"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="25" value="device_id FK" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="9" target="10"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="26" value="user_id FK" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="9" target="7"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="27" value="id -&gt; device_id" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="10" target="11"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="28" value="id -&gt; device_id" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="10" target="12"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="29" value="id -&gt; anomaly_id" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="12" target="13"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="30" value="id -&gt; alert_id" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="13" target="14"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="31" value="id -&gt; anomaly_id" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="12" target="14"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="32" value="user_id FK" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="7" target="14"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="33" value="device_id FK" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="15" target="10"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="34" value="user_id FK" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="15" target="7"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="35" value="device_id FK" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="16" target="10"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="36" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="17" target="3"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="37" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="18" target="6"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="38" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="19" target="6"><mxGeometry relative="1" as="geometry"/></mxCell>
      </root>
    </mxGraphModel>
  </diagram>
</mxfile>
```
### 图5-1 数据采集与异常检测核心业务流程图
**生成依据**：基于对应PlantUML代码转换
**说明**：与原PlantUML图内容完全一致，仅优化视觉风格
**Draw.io XML代码**：
```xml
<?xml version="1.0" encoding="UTF-8"?>
<mxfile host="app.diagrams.net" version="22.1.16" type="device">
  <diagram id="diagram-51" name="图5-1 数据采集与异常检测核心业务流程图">
    <mxGraphModel dx="1500" dy="1100" grid="1" gridSize="10" guides="1" tooltips="1" connect="1" arrows="1" fold="1" page="1" pageScale="1" pageWidth="850" pageHeight="1100" math="0" shadow="0">
      <root>
        <mxCell id="0"/>
        <mxCell id="1" parent="0"/>
<mxCell id="2" value="图5-1 数据采集与异常检测核心业务流程图" style="text;html=1;align=center;verticalAlign=middle;whiteSpace=wrap;strokeColor=none;fillColor=none;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="250" y="20" width="560" height="30" as="geometry"/></mxCell>
<mxCell id="3" value="开始" style="shape=mxgraph.flowchart.terminator;whiteSpace=wrap;html=1;fillColor=#F0F7FF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="360" y="80" width="110" height="46" as="geometry"/></mxCell>
<mxCell id="4" value="定时触发采集任务" style="shape=mxgraph.flowchart.process;whiteSpace=wrap;html=1;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="330" y="150" width="170" height="52" as="geometry"/></mxCell>
<mxCell id="5" value="获取设备时序数据" style="shape=mxgraph.flowchart.process;whiteSpace=wrap;html=1;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="325" y="230" width="180" height="52" as="geometry"/></mxCell>
<mxCell id="6" value="数据校验与标准化" style="shape=mxgraph.flowchart.process;whiteSpace=wrap;html=1;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="320" y="310" width="190" height="52" as="geometry"/></mxCell>
<mxCell id="7" value="是否越界?" style="shape=mxgraph.flowchart.decision;whiteSpace=wrap;html=1;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="350" y="390" width="130" height="70" as="geometry"/></mxCell>
<mxCell id="8" value="写入 device_data" style="shape=mxgraph.flowchart.process;whiteSpace=wrap;html=1;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="120" y="500" width="170" height="52" as="geometry"/></mxCell>
<mxCell id="9" value="写入 anomaly_record" style="shape=mxgraph.flowchart.process;whiteSpace=wrap;html=1;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="330" y="500" width="180" height="52" as="geometry"/></mxCell>
<mxCell id="10" value="创建 alarm" style="shape=mxgraph.flowchart.process;whiteSpace=wrap;html=1;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="530" y="500" width="140" height="52" as="geometry"/></mxCell>
<mxCell id="11" value="生成诊断报告" style="shape=mxgraph.flowchart.process;whiteSpace=wrap;html=1;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="700" y="500" width="170" height="52" as="geometry"/></mxCell>
<mxCell id="12" value="WebSocket 推送告警" style="shape=mxgraph.flowchart.process;whiteSpace=wrap;html=1;fillColor=#FFFFFF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="500" y="580" width="200" height="52" as="geometry"/></mxCell>
<mxCell id="13" value="结束" style="shape=mxgraph.flowchart.terminator;whiteSpace=wrap;html=1;fillColor=#F0F7FF;strokeColor=#165DFF;strokeWidth=2;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="360" y="670" width="110" height="46" as="geometry"/></mxCell>
<mxCell id="14" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="3" target="4"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="15" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="4" target="5"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="16" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="5" target="6"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="17" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="6" target="7"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="18" value="否" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;dashed=1;endArrow=block;endFill=0;strokeColor=#808080;strokeWidth=1.5;" edge="1" parent="1" source="7" target="8"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="19" value="是" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="7" target="9"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="20" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="8" target="13"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="21" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="9" target="10"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="22" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="10" target="11"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="23" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="11" target="12"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="24" value="" style="edgeStyle=orthogonalEdgeStyle;rounded=0;orthogonalLoop=1;jettySize=auto;html=1;endArrow=block;endFill=1;strokeColor=#165DFF;strokeWidth=2;" edge="1" parent="1" source="12" target="13"><mxGeometry relative="1" as="geometry"/></mxCell>
      </root>
    </mxGraphModel>
  </diagram>
</mxfile>
```
### 图6-1 核心接口平均响应时间对比图
**生成依据**：基于对应PlantUML代码转换
**说明**：与原PlantUML图内容完全一致，仅优化视觉风格
**Draw.io XML代码**：
```xml
<?xml version="1.0" encoding="UTF-8"?>
<mxfile host="app.diagrams.net" version="22.1.16" type="device">
  <diagram id="diagram-61" name="图6-1 核心接口平均响应时间对比图">
    <mxGraphModel dx="1100" dy="760" grid="1" gridSize="10" guides="1" tooltips="1" connect="1" arrows="1" fold="1" page="1" pageScale="1" pageWidth="850" pageHeight="1100" math="0" shadow="0">
      <root>
        <mxCell id="0"/>
        <mxCell id="1" parent="0"/>
<mxCell id="2" value="图6-1 核心接口平均响应时间对比图" style="text;html=1;align=center;verticalAlign=middle;whiteSpace=wrap;strokeColor=none;fillColor=none;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="240" y="20" width="560" height="30" as="geometry"/></mxCell>
<mxCell id="3" value="数据来源：论文第6章性能测试，五次平均值" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#F0F7FF;strokeColor=#69B1FF;strokeWidth=1.5;dashed=1;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="720" y="40" width="260" height="46" as="geometry"/></mxCell>
<mxCell id="4" value="0" style="rounded=0;whiteSpace=wrap;html=1;align=right;verticalAlign=middle;fillColor=none;strokeColor=none;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="80" y="120" width="30" height="20" as="geometry"/></mxCell>
<mxCell id="5" value="20" style="rounded=0;whiteSpace=wrap;html=1;align=right;verticalAlign=middle;fillColor=none;strokeColor=none;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="80" y="240" width="30" height="20" as="geometry"/></mxCell>
<mxCell id="6" value="40" style="rounded=0;whiteSpace=wrap;html=1;align=right;verticalAlign=middle;fillColor=none;strokeColor=none;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="80" y="360" width="30" height="20" as="geometry"/></mxCell>
<mxCell id="7" value="60" style="rounded=0;whiteSpace=wrap;html=1;align=right;verticalAlign=middle;fillColor=none;strokeColor=none;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="80" y="480" width="30" height="20" as="geometry"/></mxCell>
<mxCell id="8" value="80" style="rounded=0;whiteSpace=wrap;html=1;align=right;verticalAlign=middle;fillColor=none;strokeColor=none;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="80" y="600" width="30" height="20" as="geometry"/></mxCell>
<mxCell id="9" value="/api/knowledge-graph/nodes
12.04 ms" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=middle;fillColor=#165DFF;strokeColor=#165DFF;strokeWidth=1;fontSize=11;fontColor=#FFFFFF;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="130" y="100" width="24" height="34" as="geometry"/></mxCell>
<mxCell id="10" value="/api/device/list?page=1&amp;size=10
13.39 ms" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=middle;fillColor=#165DFF;strokeColor=#165DFF;strokeWidth=1;fontSize=11;fontColor=#FFFFFF;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="130" y="180" width="27" height="34" as="geometry"/></mxCell>
<mxCell id="11" value="/api/alarm/stats/unprocessed
31.47 ms" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=middle;fillColor=#165DFF;strokeColor=#165DFF;strokeWidth=1;fontSize=11;fontColor=#FFFFFF;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="130" y="260" width="63" height="34" as="geometry"/></mxCell>
<mxCell id="12" value="/api/alarm/stats/today
32.29 ms" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=middle;fillColor=#165DFF;strokeColor=#165DFF;strokeWidth=1;fontSize=11;fontColor=#FFFFFF;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="130" y="340" width="65" height="34" as="geometry"/></mxCell>
<mxCell id="13" value="/api/alert/list
110.69 ms" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=middle;fillColor=#165DFF;strokeColor=#165DFF;strokeWidth=1;fontSize=11;fontColor=#FFFFFF;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="130" y="420" width="221" height="34" as="geometry"/></mxCell>
<mxCell id="14" value="接口名称 / 方法名 / 响应时间" style="text;html=1;align=center;verticalAlign=middle;whiteSpace=wrap;strokeColor=none;fillColor=none;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="130" y="70" width="280" height="24" as="geometry"/></mxCell>
<mxCell id="15" value="ms" style="text;html=1;align=center;verticalAlign=middle;whiteSpace=wrap;strokeColor=none;fillColor=none;fontSize=12;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="620" y="630" width="20" height="20" as="geometry"/></mxCell>
<mxCell id="16" value="纵轴：接口；横向柱长：平均响应时间" style="rounded=1;whiteSpace=wrap;html=1;align=left;verticalAlign=top;fillColor=#F0F7FF;strokeColor=#69B1FF;strokeWidth=1.5;dashed=1;fontSize=11;fontColor=#1F2937;fontFamily=Inter,Microsoft YaHei;" vertex="1" parent="1"><mxGeometry x="720" y="520" width="250" height="70" as="geometry"/></mxCell>
<mxCell id="17" value="" style="shape=line;html=1;strokeColor=#94A3B8;strokeWidth=2;" edge="1" parent="1" source="4" target="9"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="18" value="" style="shape=line;html=1;strokeColor=#94A3B8;strokeWidth=2;" edge="1" parent="1" source="4" target="10"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="19" value="" style="shape=line;html=1;strokeColor=#94A3B8;strokeWidth=2;" edge="1" parent="1" source="4" target="11"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="20" value="" style="shape=line;html=1;strokeColor=#94A3B8;strokeWidth=2;" edge="1" parent="1" source="4" target="12"><mxGeometry relative="1" as="geometry"/></mxCell>
<mxCell id="21" value="" style="shape=line;html=1;strokeColor=#94A3B8;strokeWidth=2;" edge="1" parent="1" source="4" target="13"><mxGeometry relative="1" as="geometry"/></mxCell>
      </root>
    </mxGraphModel>
  </diagram>
</mxfile>
```
