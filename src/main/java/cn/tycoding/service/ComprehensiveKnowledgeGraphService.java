package cn.tycoding.service;

import cn.tycoding.entity.*;
import cn.tycoding.mapper.DeviceNodeRepository;
import cn.tycoding.mapper.FaultNodeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ComprehensiveKnowledgeGraphService {

    @Autowired
    private DeviceNodeRepository deviceNodeRepository;
    
    @Autowired
    private FaultNodeRepository faultNodeRepository;

    // 完整的工业设备故障知识图谱数据
    public void initComprehensiveKnowledgeGraph() {
        System.out.println("开始构建完整的工业异常检测知识图谱...");
        
        try {
            // 1. 创建设备节点
            List<DeviceNode> devices = createAllDeviceNodes();
            
            // 2. 创建故障节点
            List<FaultNode> faults = createAllFaultNodes();
            
            // 3. 创建症状节点
            List<SymptomNode> symptoms = createAllSymptomNodes();
            
            // 4. 创建原因节点
            List<CauseNode> causes = createAllCauseNodes();
            
            // 5. 创建解决方案节点
            List<SolutionNode> solutions = createAllSolutionNodes();
            
            // 6. 创建维护节点
            List<MaintenanceNode> maintenances = createAllMaintenanceNodes();
            
            // 7. 建立节点间的关系
            buildRelationships(devices, faults, symptoms, causes, solutions, maintenances);
            
            // 8. 保存到Neo4j
            saveToNeo4j(devices);
            
            System.out.println("完整的工业异常检测知识图谱构建完成！");
            System.out.println("共创建: " + devices.size() + " 个设备节点");
            System.out.println("共创建: " + faults.size() + " 个故障节点");
            System.out.println("共创建: " + symptoms.size() + " 个症状节点");
            System.out.println("共创建: " + causes.size() + " 个原因节点");
            System.out.println("共创建: " + solutions.size() + " 个解决方案节点");
            System.out.println("共创建: " + maintenances.size() + " 个维护节点");
            
        } catch (Exception e) {
            System.err.println("知识图谱构建失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private List<DeviceNode> createAllDeviceNodes() {
        List<DeviceNode> devices = new ArrayList<>();
        
        // 数控机床
        DeviceNode cnc1 = createDeviceNode("CNC001", "立式加工中心", "数控机床", "VMC-850", "一号车间", "用于精密零件加工");
        DeviceNode cnc2 = createDeviceNode("CNC002", "数控车床", "数控机床", "CK-6150", "一号车间", "用于轴类零件加工");
        DeviceNode cnc3 = createDeviceNode("CNC003", "龙门铣床", "数控机床", "GM-2016", "二号车间", "用于大型零件加工");
        
        // 注塑机
        DeviceNode im1 = createDeviceNode("IM001", "注塑机A", "注塑机", "IM-1200", "三号车间", "用于生产塑料外壳");
        DeviceNode im2 = createDeviceNode("IM002", "注塑机B", "注塑机", "IM-1500", "三号车间", "用于生产塑料零件");
        DeviceNode im3 = createDeviceNode("IM003", "注塑机C", "注塑机", "IM-2000", "三号车间", "用于大型注塑件");
        
        // 冲压机
        DeviceNode pm1 = createDeviceNode("PM001", "机械压力机", "冲压机", "J23-80", "四号车间", "用于金属冲压");
        DeviceNode pm2 = createDeviceNode("PM002", "液压机", "冲压机", "Y32-100", "四号车间", "用于深冲成型");
        DeviceNode pm3 = createDeviceNode("PM003", "高速冲床", "冲压机", "HSP-60", "四号车间", "用于大批量生产");
        
        // 流水线设备
        DeviceNode pl1 = createDeviceNode("PL001", "装配流水线", "流水线设备", "APL-200", "五号车间", "产品装配线");
        DeviceNode pl2 = createDeviceNode("PL002", "检测流水线", "流水线设备", "ITL-100", "五号车间", "质量检测线");
        DeviceNode pl3 = createDeviceNode("PL003", "包装流水线", "流水线设备", "PKL-150", "五号车间", "产品包装线");
        
        // 工业机器人
        DeviceNode robot1 = createDeviceNode("RB001", "焊接机器人", "机器人", "IRB-1600", "六号车间", "用于焊接作业");
        DeviceNode robot2 = createDeviceNode("RB002", "搬运机器人", "机器人", "IRB-460", "六号车间", "用于物料搬运");
        DeviceNode robot3 = createDeviceNode("RB003", "装配机器人", "机器人", "IRB-1200", "六号车间", "用于精密装配");
        
        // 流体设备
        DeviceNode pump1 = createDeviceNode("PP001", "离心泵", "离心泵", "CR100-20", "动力车间", "用于输送液体");
        DeviceNode pump2 = createDeviceNode("PP002", "螺杆泵", "离心泵", "PCM-100", "动力车间", "用于高粘度液体");
        
        // 压缩设备
        DeviceNode comp1 = createDeviceNode("CP001", "螺杆空压机", "空压机", "GA75", "动力车间", "提供压缩空气");
        DeviceNode comp2 = createDeviceNode("CP002", "活塞空压机", "空压机", "VHP-100", "动力车间", "高压空气供应");
        
        devices.addAll(Arrays.asList(cnc1, cnc2, cnc3, im1, im2, im3, pm1, pm2, pm3, 
                                     pl1, pl2, pl3, robot1, robot2, robot3, pump1, pump2, comp1, comp2));
        
        return devices;
    }

    private DeviceNode createDeviceNode(String id, String name, String type, String model, String workshop, String desc) {
        DeviceNode device = new DeviceNode();
        device.setDeviceId(id);
        device.setDeviceName(name);
        device.setDeviceType(type);
        device.setModel(model);
        device.setWorkshop(workshop);
        device.setStatus(1);
        device.setDescription(desc);
        return device;
    }

    private List<FaultNode> createAllFaultNodes() {
        List<FaultNode> faults = new ArrayList<>();
        
        // 数控机床故障
        faults.add(createFaultNode("F_CNC_001", "主轴过热", "高", "数控机床主轴温度超过正常范围"));
        faults.add(createFaultNode("F_CNC_002", "主轴振动异常", "高", "主轴运行时振动超出标准"));
        faults.add(createFaultNode("F_CNC_003", "刀具磨损", "中", "刀具磨损导致加工精度下降"));
        faults.add(createFaultNode("F_CNC_004", "伺服电机故障", "高", "伺服电机无法正常工作"));
        faults.add(createFaultNode("F_CNC_005", "丝杠异响", "中", "滚珠丝杠运行时有异常噪音"));
        faults.add(createFaultNode("F_CNC_006", "液压系统漏油", "中", "液压系统出现泄漏"));
        faults.add(createFaultNode("F_CNC_007", "冷却系统故障", "中", "冷却系统无法正常工作"));
        faults.add(createFaultNode("F_CNC_008", "电气系统短路", "高", "电气系统出现短路故障"));
        
        // 注塑机故障
        faults.add(createFaultNode("F_IM_001", "料筒温度异常", "高", "料筒温度超出设定范围"));
        faults.add(createFaultNode("F_IM_002", "注射压力不足", "中", "注射压力达不到要求"));
        faults.add(createFaultNode("F_IM_003", "锁模力异常", "高", "锁模力不稳定"));
        faults.add(createFaultNode("F_IM_004", "螺杆打滑", "中", "螺杆在料筒内打滑"));
        faults.add(createFaultNode("F_IM_005", "喷嘴堵塞", "中", "注射喷嘴被物料堵塞"));
        faults.add(createFaultNode("F_IM_006", "模具温度异常", "中", "模具温度控制失效"));
        faults.add(createFaultNode("F_IM_007", "液压泵噪音大", "低", "液压泵运行噪音异常"));
        faults.add(createFaultNode("F_IM_008", "脱模困难", "低", "产品脱模不畅"));
        
        // 冲压机故障
        faults.add(createFaultNode("F_PM_001", "滑块振动大", "高", "滑块运行振动过大"));
        faults.add(createFaultNode("F_PM_002", "离合器故障", "高", "离合器无法正常接合/分离"));
        faults.add(createFaultNode("F_PM_003", "制动器失灵", "高", "制动器无法正常制动"));
        faults.add(createFaultNode("F_PM_004", "液压系统压力低", "中", "液压系统压力不足"));
        faults.add(createFaultNode("F_PM_005", "齿轮箱异响", "中", "齿轮箱运行有异常声音"));
        faults.add(createFaultNode("F_PM_006", "气垫压力异常", "中", "气垫压力不稳定"));
        faults.add(createFaultNode("F_PM_007", "安全装置故障", "高", "安全保护装置失效"));
        faults.add(createFaultNode("F_PM_008", "润滑系统故障", "中", "润滑系统供油不足"));
        
        // 流水线故障
        faults.add(createFaultNode("F_PL_001", "传送带打滑", "中", "传送带与滚筒间打滑"));
        faults.add(createFaultNode("F_PL_002", "电机过热", "高", "驱动电机温度过高"));
        faults.add(createFaultNode("F_PL_003", "传感器失灵", "中", "位置/检测传感器失效"));
        faults.add(createFaultNode("F_PL_004", "链条异响", "低", "传动链条有异常噪音"));
        faults.add(createFaultNode("F_PL_005", "滚筒轴承损坏", "中", "支撑滚筒轴承磨损"));
        faults.add(createFaultNode("F_PL_006", "气动元件漏气", "低", "气动系统有泄漏"));
        faults.add(createFaultNode("F_PL_007", "PLC通讯故障", "高", "可编程控制器通讯中断"));
        faults.add(createFaultNode("F_PL_008", "调速器故障", "中", "速度控制器失效"));
        
        // 机器人故障
        faults.add(createFaultNode("F_RB_001", "关节过热", "高", "机器人关节电机过热"));
        faults.add(createFaultNode("F_RB_002", "定位精度下降", "高", "机器人定位精度超出误差范围"));
        faults.add(createFaultNode("F_RB_003", "减速器异响", "中", "关节减速器有异常噪音"));
        faults.add(createFaultNode("F_RB_004", "伺服驱动器故障", "高", "伺服驱动器报警"));
        faults.add(createFaultNode("F_RB_005", "示教器故障", "中", "示教器无法正常操作"));
        faults.add(createFaultNode("F_RB_006", "电缆损坏", "中", "动力/信号电缆破损"));
        faults.add(createFaultNode("F_RB_007", "气源压力低", "低", "气动工具气源不足"));
        faults.add(createFaultNode("F_RB_008", "安全栅栏故障", "高", "安全保护系统失效"));
        
        // 离心泵故障
        faults.add(createFaultNode("F_PP_001", "轴承损坏", "高", "泵轴承磨损或损坏"));
        faults.add(createFaultNode("F_PP_002", "密封泄漏", "中", "机械密封出现泄漏"));
        faults.add(createFaultNode("F_PP_003", "叶轮磨损", "中", "叶轮腐蚀或磨损"));
        faults.add(createFaultNode("F_PP_004", "泵体振动大", "高", "泵运行时振动过大"));
        faults.add(createFaultNode("F_PP_005", "流量不足", "中", "泵输出流量达不到要求"));
        faults.add(createFaultNode("F_PP_006", "电机过载", "高", "驱动电机电流过大"));
        faults.add(createFaultNode("F_PP_007", "联轴器异响", "低", "联轴器有异常噪音"));
        faults.add(createFaultNode("F_PP_008", "吸入管路堵塞", "中", "吸入管路被杂物堵塞"));
        
        // 空压机故障
        faults.add(createFaultNode("F_CP_001", "主机过热", "高", "空压机主机温度过高"));
        faults.add(createFaultNode("F_CP_002", "排气压力低", "中", "排气压力达不到设定值"));
        faults.add(createFaultNode("F_CP_003", "润滑油消耗大", "中", "润滑油消耗异常"));
        faults.add(createFaultNode("F_CP_004", "空气含油量高", "中", "压缩空气中含油量超标"));
        faults.add(createFaultNode("F_CP_005", "电机轴承异响", "中", "电机轴承有异常噪音"));
        faults.add(createFaultNode("F_CP_006", "冷却器效果差", "中", "后冷却器冷却效果不佳"));
        faults.add(createFaultNode("F_CP_007", "进气过滤器堵塞", "低", "空气过滤器阻力过大"));
        faults.add(createFaultNode("F_CP_008", "安全阀频繁起跳", "高", "安全阀异常开启"));
        
        return faults;
    }

    private FaultNode createFaultNode(String id, String name, String severity, String desc) {
        FaultNode fault = new FaultNode();
        fault.setFaultId(id);
        fault.setFaultName(name);
        fault.setSeverity(severity);
        fault.setDescription(desc);
        return fault;
    }

    private List<SymptomNode> createAllSymptomNodes() {
        List<SymptomNode> symptoms = new ArrayList<>();
        
        // 温度相关症状
        symptoms.add(createSymptomNode("SY_TEMP_001", "温度过高", "设备温度超过正常范围"));
        symptoms.add(createSymptomNode("SY_TEMP_002", "温度过低", "设备温度低于正常范围"));
        symptoms.add(createSymptomNode("SY_TEMP_003", "温度波动大", "温度不稳定，波动剧烈"));
        symptoms.add(createSymptomNode("SY_TEMP_004", "温度持续上升", "温度呈持续上升趋势"));
        
        // 振动相关症状
        symptoms.add(createSymptomNode("SY_VIB_001", "异常振动", "设备运行时出现异常振动"));
        symptoms.add(createSymptomNode("SY_VIB_002", "振动加剧", "振动幅度持续增大"));
        symptoms.add(createSymptomNode("SY_VIB_003", "周期性振动", "振动呈现周期性变化"));
        symptoms.add(createSymptomNode("SY_VIB_004", "突发性振动", "振动突然出现"));
        
        // 噪音相关症状
        symptoms.add(createSymptomNode("SY_NOISE_001", "异常噪音", "设备运行时产生异常噪音"));
        symptoms.add(createSymptomNode("SY_NOISE_002", "金属摩擦声", "有金属摩擦的声音"));
        symptoms.add(createSymptomNode("SY_NOISE_003", "撞击声", "有物体撞击的声音"));
        symptoms.add(createSymptomNode("SY_NOISE_004", "啸叫声", "有高频啸叫声音"));
        
        // 压力相关症状
        symptoms.add(createSymptomNode("SY_PRESS_001", "压力过高", "系统压力超过设定值"));
        symptoms.add(createSymptomNode("SY_PRESS_002", "压力过低", "系统压力低于设定值"));
        symptoms.add(createSymptomNode("SY_PRESS_003", "压力波动", "压力不稳定"));
        symptoms.add(createSymptomNode("SY_PRESS_004", "无压力", "系统完全没有压力"));
        
        // 泄漏相关症状
        symptoms.add(createSymptomNode("SY_LEAK_001", "油液泄漏", "有润滑油或液压油泄漏"));
        symptoms.add(createSymptomNode("SY_LEAK_002", "气体泄漏", "有压缩空气或气体泄漏"));
        symptoms.add(createSymptomNode("SY_LEAK_003", "水泄漏", "有冷却水泄漏"));
        symptoms.add(createSymptomNode("SY_LEAK_004", "物料泄漏", "有加工物料泄漏"));
        
        // 电气相关症状
        symptoms.add(createSymptomNode("SY_ELEC_001", "电流过大", "电机或设备电流超过额定值"));
        symptoms.add(createSymptomNode("SY_ELEC_002", "电压波动", "供电电压不稳定"));
        symptoms.add(createSymptomNode("SY_ELEC_003", "电机跳闸", "电机保护器跳闸"));
        symptoms.add(createSymptomNode("SY_ELEC_004", "通讯中断", "设备通讯连接中断"));
        
        // 精度相关症状
        symptoms.add(createSymptomNode("SY_PREC_001", "精度下降", "加工或定位精度下降"));
        symptoms.add(createSymptomNode("SY_PREC_002", "尺寸超差", "产品尺寸超出公差范围"));
        symptoms.add(createSymptomNode("SY_PREC_003", "表面质量差", "产品表面质量不符合要求"));
        symptoms.add(createSymptomNode("SY_PREC_004", "重复定位差", "重复定位精度差"));
        
        // 动作相关症状
        symptoms.add(createSymptomNode("SY_ACT_001", "动作缓慢", "设备动作速度变慢"));
        symptoms.add(createSymptomNode("SY_ACT_002", "动作无力", "设备输出力量不足"));
        symptoms.add(createSymptomNode("SY_ACT_003", "动作不到位", "设备动作无法到达指定位置"));
        symptoms.add(createSymptomNode("SY_ACT_004", "无法启动", "设备完全无法启动"));
        
        return symptoms;
    }

    private SymptomNode createSymptomNode(String id, String name, String desc) {
        SymptomNode symptom = new SymptomNode();
        symptom.setSymptomId(id);
        symptom.setSymptomName(name);
        symptom.setDescription(desc);
        return symptom;
    }

    private List<CauseNode> createAllCauseNodes() {
        List<CauseNode> causes = new ArrayList<>();
        
        // 润滑相关原因
        causes.add(createCauseNode("C_LUBE_001", "润滑不足", 0.85, "轴承或齿轮润滑油脂不足或失效"));
        causes.add(createCauseNode("C_LUBE_002", "润滑油变质", 0.75, "润滑油污染或氧化变质"));
        causes.add(createCauseNode("C_LUBE_003", "润滑管路堵塞", 0.65, "润滑油管路被堵塞"));
        causes.add(createCauseNode("C_LUBE_004", "润滑油牌号错误", 0.55, "使用了错误牌号的润滑油"));
        
        // 磨损相关原因
        causes.add(createCauseNode("C_WEAR_001", "正常磨损", 0.80, "零件长期使用后的正常磨损"));
        causes.add(createCauseNode("C_WEAR_002", "异常磨损", 0.75, "由于安装或使用不当造成的异常磨损"));
        causes.add(createCauseNode("C_WEAR_003", "腐蚀磨损", 0.60, "化学腐蚀导致的磨损"));
        causes.add(createCauseNode("C_WEAR_004", "磨粒磨损", 0.70, "杂质进入导致的磨粒磨损"));
        
        // 过载相关原因
        causes.add(createCauseNode("C_OVER_001", "长时间过载", 0.85, "设备长时间在过载状态下运行"));
        causes.add(createCauseNode("C_OVER_002", "瞬间冲击负载", 0.70, "设备承受瞬间冲击负载"));
        causes.add(createCauseNode("C_OVER_003", "负载不平衡", 0.65, "负载分布不均匀"));
        causes.add(createCauseNode("C_OVER_004", "工艺参数错误", 0.60, "加工工艺参数设置错误"));
        
        // 安装相关原因
        causes.add(createCauseNode("C_INST_001", "安装不正", 0.75, "设备或零件安装不垂直/不水平"));
        causes.add(createCauseNode("C_INST_002", "对中不良", 0.80, "联轴器或轴系对中不良"));
        causes.add(createCauseNode("C_INST_003", "间隙不当", 0.70, "配合间隙调整不当"));
        causes.add(createCauseNode("C_INST_004", "紧固不足", 0.65, "螺栓或紧固件松动"));
        
        // 密封相关原因
        causes.add(createCauseNode("C_SEAL_001", "密封老化", 0.85, "密封件自然老化"));
        causes.add(createCauseNode("C_SEAL_002", "密封损坏", 0.80, "密封件被损坏"));
        causes.add(createCauseNode("C_SEAL_003", "密封安装错误", 0.70, "密封件安装方向或方式错误"));
        causes.add(createCauseNode("C_SEAL_004", "压力波动", 0.60, "系统压力波动导致密封失效"));
        
        // 电气相关原因
        causes.add(createCauseNode("C_ELEC_001", "电源电压不稳", 0.70, "供电电压波动过大"));
        causes.add(createCauseNode("C_ELEC_002", "绝缘老化", 0.75, "电气绝缘材料老化"));
        causes.add(createCauseNode("C_ELEC_003", "接线松动", 0.65, "电气接线端子松动"));
        causes.add(createCauseNode("C_ELEC_004", "变频器故障", 0.70, "变频驱动器出现故障"));
        
        // 冷却相关原因
        causes.add(createCauseNode("C_COOL_001", "冷却水量不足", 0.75, "冷却水供应量不足"));
        causes.add(createCauseNode("C_COOL_002", "冷却器堵塞", 0.70, "冷却器被水垢或杂质堵塞"));
        causes.add(createCauseNode("C_COOL_003", "冷却风扇故障", 0.65, "散热风扇不转或转速低"));
        causes.add(createCauseNode("C_COOL_004", "环境温度高", 0.55, "车间环境温度过高"));
        
        // 过滤相关原因
        causes.add(createCauseNode("C_FILT_001", "过滤器堵塞", 0.80, "空气或油过滤器堵塞"));
        causes.add(createCauseNode("C_FILT_002", "滤芯未更换", 0.75, "滤芯超过更换周期未更换"));
        causes.add(createCauseNode("C_FILT_003", "过滤精度不足", 0.60, "过滤器精度达不到要求"));
        causes.add(createCauseNode("C_FILT_004", "旁路打开", 0.55, "过滤器旁路阀异常打开"));
        
        return causes;
    }

    private CauseNode createCauseNode(String id, String name, double prob, String desc) {
        CauseNode cause = new CauseNode();
        cause.setCauseId(id);
        cause.setCauseName(name);
        cause.setProbability(prob);
        cause.setDescription(desc);
        return cause;
    }

    private List<SolutionNode> createAllSolutionNodes() {
        List<SolutionNode> solutions = new ArrayList<>();
        
        // 更换类解决方案
        solutions.add(createSolutionNode("S_REP_001", "更换轴承", 
            "1. 关闭设备电源并挂牌上锁\n2. 拆卸相关防护罩和连接件\n3. 使用拉马拆卸旧轴承\n4. 清洁安装部位\n5. 热装或压装新轴承\n6. 重新组装并测试运行",
            "拉马、扳手、铜棒、加热设备、新轴承", 0.95, "更换损坏的轴承，恢复设备正常运行"));
        solutions.add(createSolutionNode("S_REP_002", "更换密封件",
            "1. 停机并泄压\n2. 拆卸密封组件\n3. 检查轴或密封面磨损情况\n4. 安装新密封件\n5. 重新组装并测试",
            "扳手、螺丝刀、新密封件", 0.90, "更换老化或损坏的密封件"));
        solutions.add(createSolutionNode("S_REP_003", "更换电机",
            "1. 断开电源\n2. 拆卸联轴器\n3. 拆除电机固定螺栓\n4. 更换新电机\n5. 重新对中并连接",
            "扳手、千斤顶、百分表、新电机", 0.92, "更换故障电机"));
        solutions.add(createSolutionNode("S_REP_004", "更换刀具",
            "1. 停机并确认主轴停止\n2. 使用换刀装置或手动更换刀具\n3. 检查刀具安装精度\n4. 进行对刀操作\n5. 试切验证",
            "刀柄、扳手、对刀仪", 0.98, "更换磨损或损坏的刀具"));
        
        // 润滑类解决方案
        solutions.add(createSolutionNode("S_LUBE_001", "补充/更换润滑油",
            "1. 检查润滑油油位\n2. 如油位低则补充至标准油位\n3. 如油变质则彻底更换\n4. 检查润滑系统工作情况",
            "润滑油、油桶、加油枪", 0.88, "补充或更换润滑油"));
        solutions.add(createSolutionNode("S_LUBE_002", "加注润滑脂",
            "1. 清洁润滑嘴\n2. 使用润滑枪加注润滑脂\n3. 加注至新油脂溢出\n4. 擦拭多余油脂",
            "润滑脂、润滑枪、抹布", 0.85, "为轴承加注润滑脂"));
        solutions.add(createSolutionNode("S_LUBE_003", "清洗润滑系统",
            "1. 排放旧润滑油\n2. 加入清洗油运行清洗\n3. 排放清洗油\n4. 更换滤芯\n5. 加入新润滑油",
            "清洗油、新润滑油、滤芯", 0.90, "清洗整个润滑系统"));
        
        // 调整类解决方案
        solutions.add(createSolutionNode("S_ADJ_001", "调整对中",
            "1. 安装百分表\n2. 测量径向和端面跳动\n3. 根据测量结果调整电机位置\n4. 重新测量验证\n5. 紧固地脚螺栓",
            "百分表、塞尺、扳手", 0.92, "调整轴系对中"));
        solutions.add(createSolutionNode("S_ADJ_002", "调整间隙",
            "1. 测量当前间隙\n2. 松开紧固螺栓\n3. 使用调整垫片或螺钉调整间隙\n4. 重新测量确认\n5. 紧固螺栓",
            "塞尺、垫片、扳手", 0.88, "调整机械间隙"));
        solutions.add(createSolutionNode("S_ADJ_003", "调整皮带张紧力",
            "1. 检查皮带磨损情况\n2. 测量皮带张紧度\n3. 调整电机位置或张紧轮\n4. 重新测量张紧度\n5. 试运转",
            "张力计、扳手", 0.85, "调整传动皮带张紧力"));
        
        // 清洁类解决方案
        solutions.add(createSolutionNode("S_CLEAN_001", "清洗过滤器",
            "1. 关闭相关阀门\n2. 拆卸过滤器\n3. 清洗或更换滤芯\n4. 重新安装过滤器\n5. 排气并恢复运行",
            "扳手、清洗剂、新滤芯", 0.85, "清洗或更换过滤器"));
        solutions.add(createSolutionNode("S_CLEAN_002", "清洗冷却器",
            "1. 关闭冷却水进出口\n2. 拆卸冷却器端盖\n3. 使用化学清洗剂或高压水清洗\n4. 检查密封垫\n5. 重新组装",
            "扳手、清洗剂、高压水枪", 0.88, "清洗冷却器"));
        solutions.add(createSolutionNode("S_CLEAN_003", "清理喷嘴",
            "1. 拆卸喷嘴\n2. 使用溶剂浸泡\n3. 使用细针或压缩空气清理\n4. 检查喷嘴孔\n5. 重新安装",
            "溶剂、细针、压缩空气", 0.82, "清理堵塞的喷嘴"));
        
        // 修复类解决方案
        solutions.add(createSolutionNode("S_REPAIR_001", "修复轴颈",
            "1. 测量轴颈磨损量\n2. 根据情况选择电镀、喷涂或刷镀\n3. 机械加工至标准尺寸\n4. 抛光表面\n5. 检查形位公差",
            "车床、磨床、电镀设备", 0.85, "修复磨损的轴颈"));
        solutions.add(createSolutionNode("S_REPAIR_002", "补焊修复",
            "1. 清理缺陷部位\n2. 选择合适的焊条\n3. 进行补焊\n4. 消除应力\n5. 机械加工至要求尺寸",
            "焊机、焊条、机加工设备", 0.80, "采用补焊方法修复"));
        solutions.add(createSolutionNode("S_REPAIR_003", "电气线路修复",
            "1. 断电确认\n2. 查找故障点\n3. 更换损坏的导线或元件\n4. 绝缘处理\n5. 通电测试",
            "万用表、电工工具、导线", 0.90, "修复电气线路故障"));
        
        return solutions;
    }

    private SolutionNode createSolutionNode(String id, String name, String steps, String tools, 
                                          double effectiveness, String desc) {
        SolutionNode solution = new SolutionNode();
        solution.setSolutionId(id);
        solution.setSolutionName(name);
        solution.setSteps(steps);
        solution.setTools(tools);
        solution.setEffectiveness(effectiveness);
        solution.setDescription(desc);
        return solution;
    }

    private List<MaintenanceNode> createAllMaintenanceNodes() {
        List<MaintenanceNode> maintenances = new ArrayList<>();
        
        // 日常维护
        maintenances.add(createMaintenanceNode("M_DAILY_001", "每日点检", "每班一次", 
            "检查设备运行状态、油位、温度、压力、声音等", 1));
        maintenances.add(createMaintenanceNode("M_DAILY_002", "清洁设备", "每日一次",
            "清洁设备外表，清除铁屑、油污等杂物", 2));
        maintenances.add(createMaintenanceNode("M_DAILY_003", "检查安全装置", "每班一次",
            "检查安全门、急停按钮、安全光栅等安全装置", 1));
        
        // 周维护
        maintenances.add(createMaintenanceNode("M_WEEK_001", "检查润滑系统", "每周一次",
            "检查润滑油油位、压力，润滑点供油情况", 1));
        maintenances.add(createMaintenanceNode("M_WEEK_002", "检查冷却系统", "每周一次",
            "检查冷却水流量、温度，清理过滤器", 2));
        maintenances.add(createMaintenanceNode("M_WEEK_003", "检查气动系统", "每周一次",
            "检查气源压力、排水、过滤器", 2));
        maintenances.add(createMaintenanceNode("M_WEEK_004", "检查电气连接", "每周一次",
            "检查接线端子、电缆、接地", 2));
        
        // 月维护
        maintenances.add(createMaintenanceNode("M_MONTH_001", "更换过滤器", "每月一次",
            "更换空气过滤器、油过滤器、水过滤器", 1));
        maintenances.add(createMaintenanceNode("M_MONTH_002", "检查联轴器", "每月一次",
            "检查联轴器对中、紧固、弹性元件", 2));
        maintenances.add(createMaintenanceNode("M_MONTH_003", "检查皮带链条", "每月一次",
            "检查皮带、链条张紧度和磨损情况", 2));
        maintenances.add(createMaintenanceNode("M_MONTH_004", "检查密封", "每月一次",
            "检查各密封点是否有泄漏", 2));
        
        // 季度维护
        maintenances.add(createMaintenanceNode("M_QUAR_001", "更换润滑油", "每季度一次",
            "更换齿轮箱、油箱等的润滑油", 1));
        maintenances.add(createMaintenanceNode("M_QUAR_002", "检查轴承", "每季度一次",
            "检测轴承温度、振动、噪音", 2));
        maintenances.add(createMaintenanceNode("M_QUAR_003", "检查电机", "每季度一次",
            "检测电机绝缘、轴承、温升", 2));
        maintenances.add(createMaintenanceNode("M_QUAR_004", "检查液压系统", "每季度一次",
            "检测液压油品质、压力、温度", 2));
        
        // 半年维护
        maintenances.add(createMaintenanceNode("M_HALF_001", "全面精度检查", "每半年一次",
            "检查设备几何精度、定位精度、重复定位精度", 1));
        maintenances.add(createMaintenanceNode("M_HALF_002", "检查电气柜", "每半年一次",
            "清洁电气柜、检查元器件、紧固端子", 2));
        maintenances.add(createMaintenanceNode("M_HALF_003", "检查导轨", "每半年一次",
            "检查直线导轨、滚珠丝杠磨损情况", 2));
        
        // 年度维护
        maintenances.add(createMaintenanceNode("M_YEAR_001", "大修准备", "每年一次",
            "制定年度大修计划，准备备件", 1));
        maintenances.add(createMaintenanceNode("M_YEAR_002", "安全检测", "每年一次",
            "进行设备安全性能检测、电气安全检测", 1));
        maintenances.add(createMaintenanceNode("M_YEAR_003", "防腐检查", "每年一次",
            "检查设备防腐情况，必要时重新涂装", 3));
        
        return maintenances;
    }

    private MaintenanceNode createMaintenanceNode(String id, String name, String freq, String content, int priority) {
        MaintenanceNode maintenance = new MaintenanceNode();
        maintenance.setMaintenanceId(id);
        maintenance.setMaintenanceName(name);
        maintenance.setFrequency(freq);
        maintenance.setContent(content);
        maintenance.setPriority(priority);
        return maintenance;
    }

    private void buildRelationships(List<DeviceNode> devices, List<FaultNode> faults, 
                                   List<SymptomNode> symptoms, List<CauseNode> causes, 
                                   List<SolutionNode> solutions, List<MaintenanceNode> maintenances) {
        
        // 为每个设备关联相关故障
        for (DeviceNode device : devices) {
            String deviceType = device.getDeviceType();
            
            // 根据设备类型关联故障
            for (FaultNode fault : faults) {
                String faultId = fault.getFaultId();
                
                if ("数控机床".equals(deviceType) && faultId.startsWith("F_CNC_")) {
                    device.addFault(fault);
                } else if ("注塑机".equals(deviceType) && faultId.startsWith("F_IM_")) {
                    device.addFault(fault);
                } else if ("冲压机".equals(deviceType) && faultId.startsWith("F_PM_")) {
                    device.addFault(fault);
                } else if ("流水线设备".equals(deviceType) && faultId.startsWith("F_PL_")) {
                    device.addFault(fault);
                } else if ("机器人".equals(deviceType) && faultId.startsWith("F_RB_")) {
                    device.addFault(fault);
                } else if ("离心泵".equals(deviceType) && faultId.startsWith("F_PP_")) {
                    device.addFault(fault);
                } else if ("空压机".equals(deviceType) && faultId.startsWith("F_CP_")) {
                    device.addFault(fault);
                }
            }
            
            // 为设备关联维护计划
            for (MaintenanceNode maintenance : maintenances) {
                device.addMaintenance(maintenance);
            }
        }
        
        // 为每个故障关联症状、原因、解决方案
        for (FaultNode fault : faults) {
            String faultId = fault.getFaultId();
            
            // 关联症状
            for (SymptomNode symptom : symptoms) {
                String symId = symptom.getSymptomId();
                
                // 温度相关故障
                if (faultId.contains("_001") && symId.startsWith("SY_TEMP_")) {
                    fault.addSymptom(symptom);
                }
                // 振动相关故障
                else if (faultId.contains("_002") && symId.startsWith("SY_VIB_")) {
                    fault.addSymptom(symptom);
                }
                // 噪音相关故障
                else if (faultId.contains("异响") && symId.startsWith("SY_NOISE_")) {
                    fault.addSymptom(symptom);
                }
                // 压力相关故障
                else if (faultId.contains("压力") && symId.startsWith("SY_PRESS_")) {
                    fault.addSymptom(symptom);
                }
                // 泄漏相关故障
                else if (faultId.contains("泄漏") || faultId.contains("漏油") && symId.startsWith("SY_LEAK_")) {
                    fault.addSymptom(symptom);
                }
                // 电气相关故障
                else if (faultId.contains("电气") || faultId.contains("电机") && symId.startsWith("SY_ELEC_")) {
                    fault.addSymptom(symptom);
                }
                // 精度相关故障
                else if (faultId.contains("磨损") || faultId.contains("精度") && symId.startsWith("SY_PREC_")) {
                    fault.addSymptom(symptom);
                }
                // 动作相关故障
                else if (symId.startsWith("SY_ACT_")) {
                    fault.addSymptom(symptom);
                }
            }
            
            // 关联原因
            for (CauseNode cause : causes) {
                String causeId = cause.getCauseId();
                
                // 轴承相关故障
                if (faultId.contains("轴承") && (causeId.contains("_WEAR_") || causeId.contains("_LUBE_"))) {
                    fault.addCause(cause);
                }
                // 密封相关故障
                else if (faultId.contains("密封") && causeId.startsWith("C_SEAL_")) {
                    fault.addCause(cause);
                }
                // 电气相关故障
                else if (faultId.contains("电气") || faultId.contains("电机") && causeId.startsWith("C_ELEC_")) {
                    fault.addCause(cause);
                }
                // 温度相关故障
                else if (faultId.contains("过热") || faultId.contains("温度") && causeId.startsWith("C_COOL_")) {
                    fault.addCause(cause);
                }
                // 其他通用原因
                else if (causeId.startsWith("C_LUBE_") || causeId.startsWith("C_WEAR_") || 
                         causeId.startsWith("C_OVER_") || causeId.startsWith("C_INST_")) {
                    fault.addCause(cause);
                }
            }
            
            // 关联解决方案
            for (SolutionNode solution : solutions) {
                String solId = solution.getSolutionId();
                
                // 轴承相关解决方案
                if (faultId.contains("轴承") && solId.contains("_REP_001")) {
                    fault.addSolution(solution);
                }
                // 密封相关解决方案
                else if (faultId.contains("密封") && solId.contains("_REP_002")) {
                    fault.addSolution(solution);
                }
                // 润滑相关解决方案
                else if (faultId.contains("润滑") || faultId.contains("轴承") && solId.startsWith("S_LUBE_")) {
                    fault.addSolution(solution);
                }
                // 更换类故障
                else if (solId.startsWith("S_REP_")) {
                    fault.addSolution(solution);
                }
                // 调整类故障
                else if (solId.startsWith("S_ADJ_")) {
                    fault.addSolution(solution);
                }
                // 清洁类故障
                else if (solId.startsWith("S_CLEAN_")) {
                    fault.addSolution(solution);
                }
            }
        }
    }

    private void saveToNeo4j(List<DeviceNode> devices) {
        try {
            for (DeviceNode device : devices) {
                deviceNodeRepository.save(device);
            }
            System.out.println("知识图谱数据已保存到Neo4j");
        } catch (Exception e) {
            System.err.println("保存到Neo4j失败: " + e.getMessage());
            e.printStackTrace();
            // 如果Neo4j连接失败，不影响程序继续运行
        }
    }

    // 根据症状查询故障
    public List<FaultNode> findFaultsBySymptoms(List<String> symptomNames) {
        List<FaultNode> result = new ArrayList<>();
        // 这里应该从Neo4j查询，暂时返回空
        return result;
    }

    // 根据故障查询解决方案
    public List<SolutionNode> findSolutionsByFault(String faultId) {
        List<SolutionNode> result = new ArrayList<>();
        // 这里应该从Neo4j查询，暂时返回空
        return result;
    }
}
