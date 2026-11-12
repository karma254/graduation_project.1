package cn.tycoding.test;

import cn.tycoding.SpringbootApplication;
import cn.tycoding.entity.*;
import cn.tycoding.mapper.DeviceNodeRepository;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;

public class SimpleKnowledgeGraphTest {
    public static void main(String[] args) {
        try {
            // 启动Spring Boot应用
            System.out.println("正在启动Spring Boot应用...");
            ApplicationContext context = SpringApplication.run(SpringbootApplication.class, args);
            System.out.println("Spring Boot应用启动完成！");
            
            // 获取DeviceNodeRepository
            DeviceNodeRepository deviceNodeRepository = context.getBean(DeviceNodeRepository.class);
            System.out.println("获取DeviceNodeRepository成功！");
            
            // 创建设备节点
            DeviceNode device = new DeviceNode();
            device.setDeviceId("D001");
            device.setDeviceName("离心泵");
            device.setDeviceType("流体设备");
            device.setModel("CR100-20");
            device.setWorkshop("一号车间");
            device.setStatus(1);
            device.setDescription("用于输送液体的离心泵");
            
            // 创建故障节点
            FaultNode fault = new FaultNode();
            fault.setFaultId("F001");
            fault.setFaultName("轴承损坏");
            fault.setSeverity("高");
            fault.setDescription("设备轴承磨损或损坏");
            
            // 建立关系
            device.addFault(fault);
            
            // 保存到Neo4j
            System.out.println("正在保存设备节点到Neo4j...");
            deviceNodeRepository.save(device);
            System.out.println("设备节点保存成功！");
            
            // 查询设备节点
            java.util.List<DeviceNode> devices = deviceNodeRepository.findByDeviceId("D001");
            DeviceNode savedDevice = devices != null && !devices.isEmpty() ? devices.get(0) : null;
            if (savedDevice != null) {
                System.out.println("查询设备节点成功：" + savedDevice.getDeviceName());
            } else {
                System.out.println("未找到设备节点");
            }
            
        } catch (Exception e) {
            System.out.println("发生错误：" + e.getMessage());
            e.printStackTrace();
        }
    }
}