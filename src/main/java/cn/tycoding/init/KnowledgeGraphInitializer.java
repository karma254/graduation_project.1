package cn.tycoding.init;

import cn.tycoding.service.KnowledgeGraphService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "knowledge-graph.bootstrap.enabled", havingValue = "true", matchIfMissing = true)
public class KnowledgeGraphInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeGraphInitializer.class);

    @Autowired
    private KnowledgeGraphService knowledgeGraphService;

    @Override
    public void run(String... args) throws Exception {
        log.info("开始初始化知识图谱数据...");
        try {
            knowledgeGraphService.initKnowledgeGraph();
            log.info("知识图谱数据初始化完成！");
        } catch (Exception e) {
            log.error("知识图谱初始化失败，应用程序将继续运行", e);
        }
    }
}
