# 本地启动说明

## 日常启动

在项目根目录双击 `start-local.cmd`，看到 `Application ready` 后访问 <http://localhost:9636/>。
脚本依次检查并启动 MySQL、初始化缺失表、启动 Neo4j、运行现有测试、打包和启动网站。
首次构建需要联网下载 Maven 依赖；之后会复用缓存。网站和数据库进程在后台运行，关闭启动窗口不会停止服务。

双击 `stop-local.cmd` 停止本项目的后台进程。电脑重启后重新双击启动文件即可。
此配置没有注册开机自启服务，也没有修改系统级 Java 环境变量。

| 用途 | 地址或名称 | 用户名 | 密码 |
| --- | --- | --- | --- |
| 网站 | http://localhost:9636/ | admin | 新库见 `.runtime/local-secrets.ps1` 中的 `INITIAL_ADMIN_PASSWORD`；已有库使用原密码 |
| MySQL | localhost:3306 / springboot | root | `.runtime/local-secrets.ps1` 中的 `DB_PASSWORD` |
| Neo4j 浏览器 | http://localhost:7474/ | neo4j | `.runtime/local-secrets.ps1` 中的 `NEO4J_PASSWORD` |
| Neo4j 连接 | bolt://localhost:7687 | neo4j | `.runtime/local-secrets.ps1` 中的 `NEO4J_PASSWORD` |

网站账号与数据库账号相互独立。MySQL 的账号是 `root@localhost`。
当前本地服务只监听本机地址。

## IDEA 启动和调试

1. 在 IDEA 中重新加载 Maven 项目，选择 `Local Application (local)`。
2. 点击运行或调试。此配置使用项目本地 Java 11，由 `cn.tycoding.LocalDevLauncher` 先检查数据库，再启动应用。
3. 如需单独启动并验证数据库，可运行 `powershell -NoProfile -ExecutionPolicy Bypass -File scripts/start-local.ps1 -DependenciesOnly`。

不要同时用 IDEA 和 `start-local.cmd` 启动网站，两者使用相同的 9636 端口。
IDEA 自己启动的应用请在 IDEA 中停止。VS Code 同样提供 `Local Application` 调试配置。

IDEA 的数据库连接已指向 `springboot`。如果数据库工具窗口提示输入密码，填写上表密码并保存到 IDE 密码库；项目文件不保存 IDE 密码库内容。

## 文件与数据

- `.runtime/`：本地 Java 11、MySQL 8.4.9、Neo4j 4.4.48、数据库数据和本机凭据，已排除 Git 跟踪。
- `.runtime/local-secrets.ps1`：首次启动时随机生成的数据库、Neo4j 和初始管理员密码；已有本机数据库缺少此文件时需通过环境变量提供原密码，脚本不会重置已有数据库。
- `.runtime/mysql-data/`：MySQL 数据。不要作为临时文件清理。
- `.runtime/neo4j-community-4.4.48/data/`：知识图谱数据。不要删除。
- `logs/application.log`：应用日志，单个文件达到 10MB 自动归档，归档最多保留 7 天、总计 100MB。
- `logs/app.err.log`、`logs/mysql.err.log`、`logs/neo4j.err.log`：启动错误输出。
- `.runtime/mysql-data/mysql-error.log`：MySQL 服务日志。
- `.runtime/mysql-tmp/` 和 `.runtime/java-tmp/`：本地启动脚本创建的运行时临时目录。MySQL、Neo4j 和应用使用项目内目录，以免 Windows 默认临时目录权限阻止启动。
- `target/`：构建产物，可以重新生成。

启动脚本只对空数据库导入完整初始数据。已有数据库保留原记录，补充缺失用户字段和传感器表；其他业务表由项目现有初始化逻辑创建。
`db/sys_schema_complete.sql` 是空库初始化脚本，包含删除表语句，不要手动导入已有业务数据库。

## 首次安装与故障排查

在另一台 Windows 电脑上先运行 `setup-local.cmd`，再运行 `start-local.cmd`。
安装器从 MySQL、Neo4j 和 Amazon Corretto 官方地址下载组件，数据和安装文件均放在项目 `.runtime/` 下。
已安装环境不需要重复下载。安装包位于 `.runtime/downloads/`，可在安装成功后删除以节省空间。

如果提示端口被占用，先检查现有 MySQL、Neo4j 或网站实例。脚本不会关闭其他项目占用的服务。
如果已有 MySQL 的 root 密码不同，脚本会报错，不会强制重置其他数据库实例的密码。
如需只启动已构建的版本，可运行 `start-local.cmd -SkipBuild`。

Docker 配置与本地运行是两套替代方式，不要同时启动，否则端口会冲突。本次实际验证使用 Windows 本地启动方式。
AI 增强诊断沿用项目已有的外部模型配置；其可用性还取决于 API 密钥、网络和账户额度，本次启动验证未调用收费模型接口。
配置 `DEEPSEEK_API_KEY` 或 `QWEN_API_KEY` 环境变量后才能调用相应外部模型。此前已写入代码或交付材料的密钥需要到服务商后台撤销并轮换，同时清理历史副本。

## 清理可重建文件

在项目根目录运行以下命令预览可释放空间；增加 `-Apply` 才会实际清理：

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/clean-local.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/clean-local.ps1 -Apply
```

脚本只清理本地 MySQL 安装中的 `.pdb` 调试符号，以及确认存在对应 `.py` 源码的 Python 字节码缓存；跳过 Git 已跟踪文件、符号链接和目录联接。调试符号用于原生崩溃调试，正常运行数据库不需要；Python 字节码会在后续使用时重新生成。数据库、凭据、备份、训练数据、实验模型和 `target/` 构建产物均保留。

Docker 构建会通过项目根的 `.dockerignore` 排除本地环境和数据目录，仍保留页面使用的 `src/main/resources/static/lib/`。
