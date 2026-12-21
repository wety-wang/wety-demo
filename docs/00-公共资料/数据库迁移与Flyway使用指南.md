# 数据库迁移与 Flyway 使用指南

> 本文档依据当前仓库 [application.yaml](../../backend/demo-admin/src/main/resources/application.yaml)、[pom.xml](../../backend/pom.xml) 及 `backend/demo-admin/src/main/resources/db/migration/`、`backend/deploy/sql/` 目录内容编写，作为团队日常数据库变更与环境交付的长期参考规范。

---

## 1. Flyway 是什么

**Flyway** 可以理解为数据库的“Git 版本控制系统”。它通过元数据表与版本号命名约定，将数据库表结构（DDL）和初始化/字典数据（DML）纳入自动化版本管理：

1. **版本记录表（`flyway_schema_history`）**：Flyway 会在目标库中自动创建并维护该表，记录每次迁移的版本号（`version`）、描述（`description`）、脚本名（`script`）、内容校验和（`checksum`）、执行时间及成功状态（`success`）。
2. **启动自动对齐**：每次 Spring Boot 应用启动时（在 JPA/Hibernate 与业务 Bean 初始化之前），Flyway 会自动扫描迁移脚本目录，将尚未执行的新版本按版本号从小到大依次执行。
3. **防篡改校验（Checksum）**：对于已经执行过的历史脚本，Flyway 会校验当前文件内容的校验和是否与 `flyway_schema_history` 中的记录一致；若发现历史脚本被修改，默认直接拒绝启动，防止不同环境间出现“隐性表结构漂移”。

---

## 2. 本项目的 Flyway 配置与脚本结构

### 2.1 Maven 依赖与核心配置

- 依赖定义（[backend/pom.xml](../../backend/pom.xml)）：引入了 `org.flywaydb:flyway-core` 与 `org.flywaydb:flyway-mysql`（由 Spring Boot 3.5 BOM 托管版本）。
- 生效配置（[backend/demo-admin/src/main/resources/application.yaml](../../backend/demo-admin/src/main/resources/application.yaml)）：

```yaml
spring:
  flyway:
    enabled: ${FLYWAY_ENABLED:true}     # 可通过环境变量开关（生产由DBA/CI独立执行时可设为false）
    baseline-on-migrate: true          # 非空存量库首次接入 Flyway 时自动打基线标记
    baseline-version: 2                # 基线版本号（对齐最新全量 init-db.sql）
    validate-on-migrate: true          # 启动时校验已执行脚本内容未被篡改
    locations: classpath:db/migration  # 迁移脚本扫描路径
```

同时，开发环境（[application-dev.yaml](../../backend/demo-admin/src/main/resources/application-dev.yaml)）保持关闭 Hibernate 自动改表：

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: none
```

### 2.2 迁移脚本清单与对应关系

当前 `backend/demo-admin/src/main/resources/db/migration/` 目录与 `backend/deploy/sql/` 目录的对应关系如下：

| Flyway 迁移脚本 | 版本号 | 用途说明 | 对应 `backend/deploy/sql/` 脚本 |
| --- | --- | --- | --- |
| `V0__init_schema.sql` | `0` | 初始底座建表与基础种子数据（含组织架构、账号角色、权限日志、文件资源） | 历史最初版 `init-db.sql` |
| `V1__scaffold_hardening.sql` | `1` | 底座安全加固（扩宽审计表字段、加 `token` 索引、新增字典与系统参数表） | `upgrade-v1-scaffold-hardening.sql` |
| `V2__scaffold_enhancements.sql` | `2` | 脚手架全栈能力增强（扩展 `account_session` / `general_resource`、新增通知与定时任务表） | `upgrade-v2-scaffold-enhancements.sql` |
| `V3__allow_concurrent_session.sql` | `3` | 调整 `account_session.account_code` 为普通索引以支持多端并发登录，并写入孤儿临时文件清理内置任务 | `upgrade-v3-allow-concurrent-session.sql` |
| `V4__trim_builtin_dicts.sql` | `4` | 软删除 5 组强业务状态字典（保留 `sys_notice_type`），并新增 `sys_job_group` 纯分类字典 | `upgrade-v4-trim-builtin-dicts.sql` |
| `V5__allow_reusing_deleted_login_name.sql` | `5` | 调整 `account` 登录名唯一索引至虚拟列 `active_login_name`，支持软删除后登录名复用 | `upgrade-v5-allow-reusing-deleted-login-name.sql` |

> **说明**：`backend/deploy/sql/init-db.sql` 为包含 `V0 + V1 + V2 + V3` 的最新全量建库基线；`backend/deploy/sql/rollback-v*.sql` 为人工应急回滚脚本；每次变更后可运行 `./scripts/check-sql-sync.sh` 校验迁移脚本与 `deploy/sql/` 的一致性。

---

## 3. 如何使用 Flyway

### 3.1 四种典型使用场景

1. **全新空库冷启动（推荐本地/新环境初始化方式）**
   - 只需提前创建一个空库：
     ```sql
     CREATE DATABASE IF NOT EXISTS wety_demo DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
     ```
   - 直接启动后端服务，Flyway 会自动按顺序执行 `V0` → `V1` → `V2`，无需手工导入 SQL。

2. **已使用最新 `init-db.sql` 初始化的存量库（如 Docker Compose 首次建库）**
   - 由于 `init-db.sql` 已包含 `V0`、`V1`、`V2` 的全部表结构与数据，而 `application.yaml` 配置了 `baseline-on-migrate: true` 与 `baseline-version: 2`：
   - 后端首次启动检测到库非空且不存在 `flyway_schema_history` 表时，会自动写入一条 `version = 2` 的基线记录，跳过 `V0`、`V1`、`V2`，后续新增 `V3` 时再自动增量执行。

3. **历史旧库（仅停留在 `V0` 或 `V1`）升级**
   - **停留在 `V1` 的库**：建议先确认已执行过 `upgrade-v1-scaffold-hardening.sql`，随后可执行 `upgrade-v2-scaffold-enhancements.sql` 对齐至 `V2`；或者启动时临时指定 `--spring.flyway.baseline-version=1`，让 Flyway 将其标记为 `V1` 后自动执行 `V2`。
   - **停留在 `V0` 的库**：同理，启动时临时指定 `--spring.flyway.baseline-version=0`，或先手工按序执行 `upgrade-v1`、`upgrade-v2`。

4. **后续业务迭代新增表或修改字段（日常开发规范）**
   - 在 `backend/demo-admin/src/main/resources/db/migration/` 新增递增版本脚本，命名严格遵循：
     ```text
     V<版本号>__<简短英文或拼音描述>.sql
     ```
     - `V` 必须大写；
     - 版本号与描述之间必须是**两个下划线 `__`**（如 `V3__add_order_table.sql`）；
     - 若需兼容直接运行全量 `init-db.sql` 的环境，建议在增量 DDL 中使用幂等判断或同步更新 `init-db.sql`（若同步更新 `init-db.sql`，需相应评估新环境基线版本）。
   - **绝对禁止修改已提交并执行过的 `V0`、`V1`、`V2` 脚本**：发现遗漏或错误时，一律通过新增更高版本号脚本（如 `V3`、`V4`）修正。
   - 按 [AGENTS.md](../../AGENTS.md) 规范，同步在 `backend/deploy/sql/` 下沉淀对应的 `upgrade-v<序号>-*.sql`（及高风险变更时的 `rollback-v<序号>-*.sql`）。

### 3.2 生产环境权限收口模式

如果生产环境安全规范禁止应用进程使用具备 `CREATE` / `ALTER` / `DROP` 等 DDL 权限的数据库账号：
- 在生产环境变量中设置 `FLYWAY_ENABLED=false`（应用只以普通 DML 账号运行）；
- 在上线发布前由 DBA 或 CI/CD 流水线使用高权限账号单独运行 Flyway CLI 或按序执行 `backend/deploy/sql/upgrade-v*.sql`。

---

## 4. 常见问题与排查

| 问题现象 | 常见原因 | 处理方式 |
| --- | --- | --- |
| `Validate failed: Migration checksum mismatch` | 已经执行过的 `V*` 文件被改动（哪怕只改了注释或空格） | 若尚未发布到共享环境，本地开发库可删库重建；若仅改了非逻辑注释且确认无需重跑，可执行 Flyway `repair` 修复校验和（**正式环境严禁修改历史脚本**） |
| `Detected failed migration to version ...` | 某次新脚本执行到一半报错中断，历史表留下 `success = 0` 记录 | 1. 修复脚本 SQL 语法/约束错误；2. 手工清理该次失败脚本执行一半的半成品表/列；3. 执行 Flyway `repair` 或删除 `flyway_schema_history` 中对应的 `success = 0` 记录后重启 |
| Flyway 未识别新脚本 | 文件名未使用大写 `V` 或漏写了双下划线 `__` | 检查文件名是否符合 `V3__description.sql` 格式，且位于 `classpath:db/migration` 下 |

---

## 5. 对比 `hibernate.ddl-auto: none` 的优缺点

首先需要明确：**Flyway 与 `hibernate.ddl-auto: none` 并非互斥替代关系，而是组合关系**。

引入 Flyway 后，本项目**依然保持 `hibernate.ddl-auto: none`**（禁止 JPA/Hibernate 在运行时自动推演改表），区别在于将原本“纯手工登录 MySQL 执行 SQL”升级为“Flyway 按版本号自动执行并校验 SQL”。

以下对比三种常见方案：

| 对比维度 | 纯 `ddl-auto: none` + 人工跑 SQL | `ddl-auto: none` + Flyway（本项目方案） | `ddl-auto: update`（Hibernate 自动改表） |
| --- | --- | --- | --- |
| **多环境一致性** | **较差**：开发、测试、生产各跑各的，极易漏跑 `ALTER TABLE` 或执行顺序出错 | **极佳**：SQL 与代码同仓同版本，启动即自动对齐到目标版本 | **一般**：能自动加表加列，但无法处理字段重命名、删除、复杂索引与数据迁移 |
| **版本可追溯性** | 依赖人工记录或文档核对，难以直接确认某个库当前的准确版本 | 查询 `flyway_schema_history` 即可精确看到已执行版本、耗时与结果 | 无任何迁移历史与审计记录 |
| **SQL 规范控制力** | **100% 可控**：字符集、索引前缀、字段注释、字典初始化完全由 SQL 掌控 | **100% 可控**：依然编写原生 SQL，完整保留规范与性能调优能力 | **弱**：无法初始化种子数据，容易生成非预期外键或命名不规范的索引 |
| **新环境 / CI 成本** | 需人工或外挂脚本预先导入多份 SQL | 建好空库即可一键启动，Docker 与 CI 集成测试零人工介入 | 无需维护 SQL，但无法覆盖初始化数据 |
| **容错与约束** | 本地调表可随时修改同一份脚本或重建，自由度最高 | **有纪律约束**：已执行脚本不可修改，错改需通过新增版本修复；且需应用拥有 DDL 权限（或生产关闭 `FLYWAY_ENABLED`） | **高危**：生产环境可能引发意外锁表或破坏存量结构 |
| **回滚能力** | 人工执行预先编写的 `rollback-*.sql` | Flyway 社区版**不自带自动向下回滚**，需配合 `backend/deploy/sql/rollback-v*.sql` 人工应急 | 无回滚能力 |

### 结论

- 相比**只配 `hibernate.ddl-auto: none` 靠纯人工跑 SQL**，Flyway 的主要收益是**解决多环境表结构漏同步、版本不可见和冷启动繁琐问题**；主要代价是要求团队遵守“**只增不改历史脚本**”的迁移纪律，并在生产严控应用 DDL 权限时通过 `FLYWAY_ENABLED=false` 交由发布流水线/DBA 执行。
- 相比 **`hibernate.ddl-auto: update`**，本项目保留 `ddl-auto: none` 并结合 Flyway，既确保了生产库表变更的可审查性与规范性，又获得了自动化版本迁移的便利。
