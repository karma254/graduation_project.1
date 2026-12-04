# 数据库版本迁移

应用启动时由 Flyway 执行 `src/main/resources/db/migration` 中的迁移，并在数据库的
`flyway_schema_history` 表记录版本与结果。`V1` 建立空库的业务表，不导入演示数据；
`V2` 为已有库补齐角色、告警来源、维修复核字段及审核历史表；
`V3` 创建旧服务过去在启动时创建的辅助业务表。服务类不再在启动时改表。

## 新数据库

1. 创建一个空的 MySQL 数据库，并设置 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD`。
2. 首次启动应用。Flyway 顺序执行 V1、V2、V3；确认 `flyway_schema_history` 中三条迁移均成功。
3. 设置至少 12 位的 `INITIAL_ADMIN_PASSWORD`，由应用创建首个管理员。

不要对新库导入 `db/sys_schema_complete.sql`：该脚本包含删表和演示数据，
仅用于明确需要重建的演示环境。

## 已有数据库

1. 备份数据库和当前工作区，并在数据库副本上演练。确认目标库已有
   `tb_user`、`device`、`task`、`maintenance_execution` 表。
2. 若 `maintenance_execution` 已有 `task_id`，先查询是否有同一非空任务 ID
   对应多条执行记录。可使用 `db/audit_workflow_data.sql` 统计历史异常；
   若旧库尚无 `task_id`，该审计脚本需在 V2 完成后运行。
3. 对副本的首次迁移显式设置 `FLYWAY_BASELINE_ON_MIGRATE=true`。
   Flyway 将现有结构记为版本 1，然后执行 V2。检查版本表与业务数据，
   再按相同步骤迁移正式库。之后移除该环境变量，恢复默认值 `false`。

V2 发现同一任务有多条维修执行时会停止并保留原始行。先人工确认要保留的
记录和关联关系，再修复数据及失败的 Flyway 历史记录，重新迁移。
MySQL 的 DDL 通常不能随应用事务整体回滚；迁移失败时以迁移前备份恢复为准，
不要用 `git` 回退代替数据库恢复。

`FLYWAY_BASELINE_ON_MIGRATE` 默认关闭，防止连接到错误的非空数据库后自动
接受其现状。部署时必须核对 `DB_URL` 指向的数据库。

## MySQL 集成测试

设置 `RUN_MYSQL_INTEGRATION_TESTS=true`，并提供
`MYSQL_TEST_ADMIN_URL`（以 `/` 结尾，例如 `jdbc:mysql://127.0.0.1:3306/`）、
`MYSQL_TEST_ADMIN_USERNAME`、`MYSQL_TEST_ADMIN_PASSWORD`，然后执行 Maven 测试。
测试只创建带随机后缀的独立数据库，并在结束时删除该测试库；需使用允许
`CREATE DATABASE` 和 `DROP DATABASE` 的测试账号。该测试覆盖空库迁移、
维修列表的负责人隔离和分页，以及旧库重复执行记录导致的迁移阻断。

## 当前范围

历史脏数据只由审计脚本报告，本轮迁移不自动重写。
浏览器端到端验收仍需按角色交接文档执行。
