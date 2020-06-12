package cn.tycoding.init;

import cn.tycoding.service.KnowledgeGraphService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class KnowledgeGraphInitializer implements CommandLineRunner {

    @Autowired
    private KnowledgeGraphService knowledgeGraphService;

    @Override
    public void run(String... args) throws Exception {
        // 初始化知识图谱数据
        System.out.println("开始初始化知识图谱数据...");
        knowledgeGraphService.initKnowledgeGraph();
        System.out.println("知识图谱数据初始化完成！");
    }
}