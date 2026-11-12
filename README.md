# 工业数据异常检测服务

## 项目简介

工业数据异常检测服务是一个基于 Java 和 Vue.js 的设备运维演示系统。系统对设备温度、振动等时序参数进行规则检测，记录异常并联动告警；另提供设备照片规则检测，以及独立的 MVTec AD `metal_nut` 零件外观异常检测演示。

## 核心功能

- **时序数据异常检测**：定时生成模拟设备数据，主检测链路使用静态阈值；另有基于最近历史数据的动态阈值接口
- **图像异常识别（规则基线）**：上传关联设备的图片，提取亮度、颜色、边缘密度和对称性等全图特征，按人工阈值返回疑似异常与诊断建议
- **零件外观异常检测（PatchCore 基线）**：对 MVTec AD `metal_nut` 类别使用正常图像建库，输出异常分数、正常集校准阈值和热力图；通过独立 Python 推理服务接入图像页面
- **智能告警系统**：当检测到异常时，自动触发告警通知，确保及时响应和处理

### 当前能力边界

- 图像检测接口已经实现，但当前规则未经公开数据集的系统评估；返回的 `confidence` 是规则分数，不是经过校准的缺陷概率。
- PatchCore 已在公开数据集的 `metal_nut` 单类别上完成离线训练和像素级评估，结果见 [实验记录](experiments/patchcore_mvtec/RESULTS.md)。它只能说明该零件外观质检任务的效果，不能证明系统可诊断设备运行故障；页面仍需单独启动本地 Python 推理服务。
- 默认定时设备数据来自模拟器；独立的真实设备接入支持 ESP32-C3 + DS18B20 的 USB 温度采集与超温告警，真实设备不会混入模拟值。公开数据集指标与生产现场故障检测性能尚未建立。
- [PatchCore 实验与本地推理说明](experiments/patchcore_mvtec/README.md)记录了数据审查、模型配置、阈值策略和页面联调命令；每次运行的原始指标以其 `metrics.json` 为准。

## 技术栈

- **后端**：Spring Boot、MyBatis、MySQL、Neo4j
- **前端**：Vue.js、Element UI、ECharts
- **构建工具**：Maven

## 快速开始

本机启动环境已经配置完成，详细说明见 [本地启动说明](docs/local-startup.md)。

- 双击 `start-local.cmd`：启动 MySQL、Neo4j，执行测试、打包并启动网站。
- 双击 `stop-local.cmd`：停止本项目启动的进程，保留数据库数据。
- 网站入口：<http://localhost:9636/>。新数据库首次启动使用 `INITIAL_ADMIN_PASSWORD` 创建 `admin`，本地脚本生成的密码保存在被 Git 忽略的 `.runtime/local-secrets.ps1`；已有账号保持原密码，需自行轮换旧的演示口令。
- MySQL：`localhost:3306`，数据库 `springboot`，账号 `root`；本机密码保存在被 Git 忽略的 `.runtime/local-secrets.ps1`。
- 首次在其他电脑使用时，先运行 `setup-local.cmd` 安装本地组件。
- 当前页面与后端由同一个服务提供，无需单独安装 Node.js 或启动前端。
- 零件质检区域另需启动本地 Python 模型服务，命令与权重目录见 [PatchCore 推理说明](experiments/patchcore_mvtec/README.md)。

### 环境要求

- JDK 1.8+
- Maven 3.6+
- MySQL 5.7+
- Neo4j 4.0+

### 安装和运行

1. **克隆项目**

2. **配置数据库**
   - 确保MySQL和Neo4j服务已启动
   - 数据库连接配置位于 `src/main/resources/application.yml`；运行前提供 `DB_PASSWORD` 和 `NEO4J_PASSWORD` 环境变量。新库还需提供至少 12 位的 `INITIAL_ADMIN_PASSWORD`。本地启动脚本会生成并加载 `.runtime/local-secrets.ps1`。
   - HTTPS 部署时设置 `SESSION_COOKIE_SECURE=true`；应用会对写操作校验会话 CSRF 令牌。
   - AI 增强功能分别读取 `DEEPSEEK_API_KEY` 和 `QWEN_API_KEY`，未配置时不在源码中使用默认密钥。
   - Docker Compose 需要在启动前设置 `DB_PASSWORD`、`NEO4J_PASSWORD` 和 `INITIAL_ADMIN_PASSWORD`。

3. **构建项目**
   ```bash
   mvn clean install
   ```

4. **运行服务**
   ```bash
   mvn spring-boot:run
   ```

5. **访问服务**
   - 当前单页应用：http://127.0.0.1:9636/index
   - 设备状态监控：http://127.0.0.1:9636/index#/device-status
   - 图像异常检测（含 PatchCore 零件质检）：http://127.0.0.1:9636/index#/image
   - 告警中心：http://127.0.0.1:9636/index#/alert

   `/device`、`/image-anomaly` 等旧地址会跳转到当前单页应用。

## 登录与权限

- 页面登录会建立服务端会话；调用 `/api/**` 前需先通过 `POST /api/auth/login` 登录并保留会话 Cookie。
- 公开注册只创建操作员账号，其他角色由管理员在用户管理中分配。
- 登录页的“修改密码”需要用户名、原密码和新密码；修改成功后重新登录。既有明文演示账号在首次成功登录时会自动迁移为密码哈希。
- 管理员接口由服务端检查角色；退出登录会使服务端会话失效。
## API接口

### 真实设备接入

- 网站“监控中心 → 真实设备接入”：独立配置 USB 串口、采集启停、超温与恢复阈值，查看真实温度、历史曲线及关联告警。
- 后端直接读取 ESP32-C3 + DS18B20，真实设备从模拟器中排除；具体接线、权限、重连和持久化说明见 [真实温度接入](docs/real-device-access.md)。

### 时序数据异常检测

- **POST /api/time-series-anomaly/detect**：单条设备数据的静态阈值检测
- **POST /api/time-series-anomaly/dynamic-threshold**：参考该设备历史数据的动态阈值检测

### 图像异常识别

- **POST /api/image-anomaly/detect**：使用 `multipart/form-data` 上传 `file`（或 `image`），并传入 `deviceDbId`（或 `deviceCode`）；返回规则基线的检测结果
- **POST /api/patchcore-demo/detect**：上传金属螺母图片，由本地 PatchCore 模型返回异常分数、阈值和热力图；需先启动 Python 推理服务

## 项目结构

```
├── src/
│   ├── main/
│   │   ├── java/cn/tycoding/
│   │   │   ├── controller/     # 控制器
│   │   │   ├── entity/         # 实体类
│   │   │   ├── mapper/          # 数据访问层
│   │   │   ├── service/         # 业务逻辑层
│   │   │   └── SpringbootApplication.java  # 应用入口
│   │   ├── resources/
│   │   │   ├── static/          # 静态资源
│   │   │   │   ├── image/       # 图像资源
│   │   │   │   ├── lib/          # 第三方库
│   │   │   │   ├── index.html    # 首页
│   │   │   └── index.html       # 静态入口
│   │   ├── templates/home/     # 设备、图像、告警等页面
│   │   └── application.yml     # 主要配置文件
│   └── test/                    # 测试代码
├── pom.xml                      # Maven配置文件
└── README.md                    # 项目说明
```

## 注意事项

1. **数据库配置**：确保MySQL和Neo4j服务已正确配置并启动
2. **端口配置**：默认服务端口为9636，配置位于 `application.yml`
3. **图像上传**：页面支持 JPG 和 PNG，文件大小须小于 10MB
4. **接口范围**：以控制器实际映射为准；当前图像和时序检测控制器没有 `/status` 接口

## 常见问题

1. **服务启动失败**：检查端口是否被占用，数据库连接是否正常
2. **图像检测失败**：确保上传的是有效的图像文件，格式为JPG或PNG
3. **时序数据检测失败**：确保输入的设备数据格式正确，包含所有必要的参数

## 联系方式

如有问题或建议，请联系项目维护人员。

---

© 2026 工业数据异常检测服务
