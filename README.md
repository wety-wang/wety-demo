# wety-demo 企业级中后台全栈基础脚手架

> 本文档依据当前仓库源码、配置与部署脚本整理；“已实现”代表当前代码库中已具备对应实现与基础单元测试，生产环境交付仍需结合目标环境完成密钥配置、数据库初始化与联调验收。

## 1. 项目定位

`wety-demo` 是一个前后端分离的企业级 Web 后台管理系统基础脚手架，聚焦于中后台项目通用的安全认证、Fail-Closed RBAC 权限控制、组织架构与行级数据权限、数据字典与系统参数、异步操作审计以及安全文件存储能力，同时保留 Ant Design Vue Pro 风格的仪表盘、表单、列表、个人中心等前端样例页面，可直接作为新业务系统的研发底座或原型起点。

## 2. 仓库目录结构

```text
wety-demo/
├── backend/                     # Spring Boot Maven 多模块聚合后端服务
│   ├── pom.xml                  # 聚合父 POM（版本与依赖管理）
│   ├── demo-common/             # 通用常量、异常、JPA 基类、脱敏、工具类与底座 Entity/Repository
│   ├── demo-framework/          # 过滤器链、认证授权扫描器、DataScope、AOP、缓存、全局响应/异常
│   ├── demo-system/             # 系统底座业务模块（common/organization/user/system/auditlog/file/job/notice）
│   ├── demo-biz/                # 二开业务模块（含业务开发示例）
│   ├── demo-admin/              # 唯一启动装配模块（Application.java、application*.yaml、db/migration）
│   ├── deploy/
│   │   ├── script/app.sh        # 服务启停脚本（支持 start/stop/restart/status）
│   │   └── sql/                 # init-db.sql 及增量 upgrade/rollback SQL 脚本
│   └── Dockerfile               # 后端多阶段构建镜像定义
├── frontend/                    # Vue 3 管理后台前端
│   ├── deploy/nginx.conf        # 生产 Nginx SPA 路由与 /api/ 反向代理配置
│   ├── src/
│   │   ├── api/                 # 按业务域封装的 Axios 接口
│   │   ├── components/          # 通用 UI 与权限控制组件
│   │   ├── layouts/             # 后台布局与导航壳
│   │   ├── pages/               # 登录、组织架构、审计日志及各类后台样例页
│   │   ├── router/              # 静态路由、动态路由与导航守卫
│   │   ├── stores/              # Pinia 状态仓库
│   │   └── utils/               # Axios 拦截器、SM2 加解密等工具
│   ├── .env*                    # 前端环境变量模板
│   └── Dockerfile               # 前端多阶段构建镜像定义
├── docs/                        # 项目文档与工作区记录（遵循 AGENTS.md 文档规范）
├── scripts/
│   └── init-scaffold.sh         # 脚手架一键初始化脚本（重命名、改库名/端口、生成 SM2 密钥对）
├── .github/workflows/ci.yml     # GitHub Actions CI（后端测试 + 前端类型检查与构建）
├── docker-compose.yml           # MySQL 8.0 + Backend + Frontend 一键编排
└── .env.docker.example          # Docker Compose 环境变量占位模板
```

## 3. 技术栈

### 3.1 后端（`backend/`）

| 组件 | 版本 / 选型 | 用途说明 |
| --- | --- | --- |
| Java / Spring Boot | JDK 21 / Spring Boot 3.5.16 | 核心运行环境与 Web MVC 容器 |
| 持久化 | Spring Data JPA + MySQL 8.0 + Druid 1.2.28 + Flyway | 数据访问、`BaseRepository` 动态条件查询（已关闭 `ddl-auto` 自动改表，采用 Flyway 版本化迁移） |
| 缓存与异步 | Spring Cache + Caffeine + `@EnableAsync` | 验证码、会话、登录失败计数、部门树、字典、参数缓存与异步审计 |
| 安全与加密 | BouncyCastle 1.80（SM2 `C1C2C3`）+ Spring Security Crypto（BCrypt） | 前端密码 SM2 加密传输、服务端 BCrypt 哈希校验 |
| 接口校验与文档 | `spring-boot-starter-validation` + Knife4j 4.5.0 / SpringDoc 2.8.9 | DTO Bean Validation 校验；Swagger 仅在非生产环境开启 |
| 可观测性 | Spring Boot Actuator + Log4j2 | `/actuator/health` 健康探测与 MDC `traceId` 全链路日志 |

### 3.2 前端（`frontend/`）

| 组件 | 版本 / 选型 | 用途说明 |
| --- | --- | --- |
| 核心框架 | Vue 3.5 + TypeScript ~5.8 | Composition API 与类型安全 |
| 构建与包管理 | Rolldown Vite 7.1 + pnpm 10.17.1（Node.js >= 20.15） | 快速开发代理与生产构建 |
| UI 与样式 | Ant Design Vue 4.2 + UnoCSS 66.5 + Less | 中后台交互组件与原子化样式 |
| 路由与状态 | Vue Router 4.5 + Pinia 2.3 | 动态菜单/路由生成与全局状态管理 |
| 网络与安全 | Axios 1.12 + `sm-crypto` 0.3 | 统一 `/api` 前缀请求拦截、SM2 公钥加密 |
| 数据可视化 | AntV G2Plot 2.4 + L7 2.23 | 仪表盘分析与监控样例页面图表 |

## 4. 总体架构与核心能力

```mermaid
flowchart LR
  U[浏览器] --> FE[Vue 3 SPA / Nginx]
  FE -->|"/api/* -> /bac/*"| F[Servlet Filter 链\nTraceId / ClientIP / Auth / Authz]
  F --> C[Controller + @Valid + @DataScope]
  C --> S[Service + Caffeine Cache]
  S --> R[JPA / BaseRepository]
  R --> DB[(MySQL 8.0)]
  S --> FS[(LocalFileStorageService\n白名单目录存储)]
```

### 4.1 认证、无状态验证码与安全防线

- **无状态图形验证码**：`GET /bac/common/captcha` 返回 `{ captchaKey, imageBase64 }`（同时兼容保留 `GET /bac/common/getVerifyImage`，在响应头输出 `X-Captcha-Key`）；验证码存入 Caffeine `captcha` 缓存（TTL 5 分钟），校验一次后立即失效。
- **SM2 密文传输**：`GET /bac/common/publicKey` 下发当前公钥；登录与修改密码由前端使用 `sm-crypto`（`cipherMode = 0`）加密密码，后端通过 `SM2Utils`（BouncyCastle 原生实现）解密后再与 BCrypt 哈希比对。生产环境强制要求通过 `SM2_PUBLIC_KEY` / `SM2_PRIVATE_KEY` 环境变量注入独立密钥对。
- **登录防爆破锁定**：按 `loginName` 在 `loginFailCount` 缓存中计数，默认 15 分钟内连续失败 5 次锁定 15 分钟，登录成功自动清零。
- **Bearer Token 会话**：请求头使用 `Authorization: Bearer <token>`（兼容无前缀裸 Token）。`AuthenticationCheckerImpl` 优先命中 Caffeine `authSession` 缓存，未命中时回源 `account_session` 表校验，并通过节流策略（默认 5 分钟一次）刷新活跃时间；`POST /bac/common/logout` 主动清理缓存与数据库会话。

### 4.2 Fail-Closed RBAC 权限模型

- 应用启动时由 `RequestMappingPermissionScanner`、`RequestMappingNoLoginScanner`、`RequestMappingLoginOnlyScanner` 扫描 Controller 映射并构建权限树与放行清单：
  - `@NoLogin`：匿名可访问接口（如公钥、验证码、登录）。
  - `@LoginOnly`：仅需登录后即可访问的通用接口（如当前账户查询、退出、按类型查字典、按键查参数）。
  - `@Permission` / `@Permissions`：需具备对应菜单/按钮权限编码方可访问。
- `application.authorization.switch` 在 `dev`/`test`/`prod` 均默认开启（`true`），且采用 **Fail-Closed** 策略：任何 `/bac/**` 接口若未标注 `@NoLogin`、`@LoginOnly` 或 `@Permission`，一律拒绝访问。

### 4.3 已实现后端业务模块

| 模块 | 主要接口前缀 | 核心能力 |
| --- | --- | --- |
| 登录与账户 | `/bac/common` | 公钥获取、无状态验证码、SM2 登录、当前用户信息、退出登录、修改密码 |
| 部门管理 | `/bac/org/dept` | 树形结构查询（含 `deptTree` 缓存）、新增、修改、删除、状态切换、物化路径维护 |
| 岗位管理 | `/bac/org/position` | 分页查询、全量启用岗位列表、新增、修改、删除、启停 |
| 用户管理 | `/bac/org/user` | 组织用户分页（受 `@DataScope` 约束）、详情、新增、修改、删除、启停、重置密码 |
| 角色与权限 | `/bac/org/role` | 角色 CRUD、权限树分配、角色成员绑定/移除、角色数据权限范围（5 级）配置 |
| 数据字典 | `/bac/system/dict` | 字典类型与字典项分页 CRUD、`listByType` 通用查询（带 `sysDict` 缓存） |
| 系统参数 | `/bac/system/config` | 系统参数分页 CRUD（内置参数禁止删除）、`getByKey` 通用查询（带 `sysConfig` 缓存） |
| 审计日志 | `/bac/log/loginLog`、`/bac/log/operationLog` | 登录日志与操作日志分页查询；`@OperationLog` 通过 `auditLogExecutor` 异步入库并透传 `traceId` |
| 文件资源 | `/bac/common/file` | `FileStorageService` / `LocalFileStorageService` 抽象，扩展名白名单与路径穿越校验，禁止匿名直连上传目录 |

> 说明：前端页面位于 `frontend/src/pages/`，除登录页、组织架构（部门/岗位/用户/角色）、审计日志外，还保留了完整的仪表盘、表格、表单、个人页等后台样例页面，供二次开发直接参考或裁剪。

## 5. 快速开始

### 5.1 本地开发（前后端分离运行）

1. **环境准备**：
   - JDK **21**、Maven **3.9+**
   - MySQL **8.0+**（默认示例连接 `127.0.0.1:3307`，库名 `wety_demo`）
   - Node.js **20.15+**（推荐 22）、pnpm **10.17.1**

2. **初始化数据库**：
   - **方式 A（推荐，Flyway 自动迁移）**：仅创建空库，启动后端时将自动按顺序执行 `backend/demo-admin/src/main/resources/db/migration/` 下的迁移脚本：
     ```bash
     mysql -h 127.0.0.1 -P 3307 -u root -p -e "CREATE DATABASE IF NOT EXISTS wety_demo DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
     ```
   - **方式 B（手动执行基线 SQL）**：如需由 DBA/人工预先建库建表，可执行全量脚本（应用配置了 `baseline-on-migrate: true`、`baseline-version: 2`，启动时会自动对齐基线）：
     ```bash
     mysql -h 127.0.0.1 -P 3307 -u root -p wety_demo < backend/deploy/sql/init-db.sql
     ```
   > 若是从历史旧库升级，或需了解 Flyway 详细使用规范、故障排查及生产开关配置，请查阅 [数据库迁移与Flyway使用指南](docs/00-公共资料/数据库迁移与Flyway使用指南.md)。

3. **启动后端**（默认端口 `6676`，激活 `dev` profile）：
   ```bash
   mvn -f backend/pom.xml -pl demo-admin -am spring-boot:run
   ```
   或先运行全模块后端单元测试：
   ```bash
   mvn -f backend/pom.xml test
   ```

4. **启动前端**（默认端口 `6678`，通过 Vite 代理将 `/api` 转发至 `http://127.0.0.1:6676`）：
   ```bash
   cd frontend
   pnpm install
   pnpm dev
   ```

### 5.2 Docker Compose 一键启动（推荐预览/交付）

1. 复制环境变量示例文件并生成独立 SM2 密钥对：
   ```bash
   cp .env.docker.example .env
   ./scripts/init-scaffold.sh --gen-sm2
   ```
2. 编辑 `.env`，填入强密码 `MYSQL_ROOT_PASSWORD` 以及上一步生成的 `SM2_PUBLIC_KEY`、`SM2_PRIVATE_KEY`。
3. 构建并启动 `mysql`、`backend`、`frontend`：
   ```bash
   docker compose --env-file .env up -d --build
   ```
   - 首次启动会自动将 `backend/deploy/sql/init-db.sql` 导入 MySQL。
   - 启动完成后访问前端入口 `http://localhost:8080`，Nginx 会将 `/api/` 代理至后端 `http://backend:6676/`。

## 6. 脚手架一键初始化（`scripts/init-scaffold.sh`）

基于本仓库创建新项目时，可使用初始化脚本一键替换 Maven `artifactId`/`name`/`description`、运维脚本 `APP_NAME`、SQL 数据库名、配置文件默认端口、前端 `.env` 标题与开发代理端口，并支持生成全新 SM2 密钥对：

```bash
# 1. 先以 dry-run 预览所有待修改文件（不落盘）
./scripts/init-scaffold.sh \
  --app-name "Acme Admin" \
  --artifact-id acme-api \
  --db-name acme_admin \
  --port 8090 \
  --gen-sm2 \
  --dry-run

# 2. 确认无误后执行替换与密钥生成
./scripts/init-scaffold.sh \
  --app-name "Acme Admin" \
  --artifact-id acme-api \
  --db-name acme_admin \
  --port 8090 \
  --gen-sm2
```

查看全部参数说明：`./scripts/init-scaffold.sh --help`。

## 7. 独立生产部署与 CI

### 7.1 独立包部署

- **后端打包与启停**：
  ```bash
  mvn -B -DskipTests -f backend/pom.xml clean package
  # 将 backend/demo-admin/target/backend-1.0.0.jar 与 backend/deploy/script/app.sh 部署到目标目录
  export DB_URL='jdbc:mysql://<db-host>:3306/<db-name>?useUnicode=true&characterEncoding=UTF-8&useSSL=false&serverTimezone=Asia/Shanghai'
  export DB_USERNAME='<db-user>'
  export DB_PASSWORD='<db-password>'
  export SM2_PUBLIC_KEY='<prod-sm2-public-key>'
  export SM2_PRIVATE_KEY='<prod-sm2-private-key>'
  export UPLOAD_HOST='https://your-domain.example.com'

  ./app.sh start --spring.profiles.active=prod
  ./app.sh status
  ./app.sh stop
  ```
  `app.sh` 默认在后台启动后轮询进程与 `/actuator/health`（最多 30 秒）即返回，不会卡死 CI/CD；如需实时查看日志，可追加 `-f` / `--follow`。

- **前端构建与 Nginx 托管**：
  ```bash
  cd frontend
  pnpm install --frozen-lockfile
  pnpm build
  ```
  将 `frontend/dist/` 与 `frontend/deploy/nginx.conf` 部署到 Nginx，按实际后端地址调整 `proxy_pass` 即可。

### 7.2 CI 流水线（`.github/workflows/ci.yml`）

仓库内置 GitHub Actions 工作流，在推送或发起 PR 至 `main`、`master`、`develop` 分支时自动执行：

1. `backend-test`：基于 Temurin JDK 21 运行 `mvn -B -f backend/pom.xml test`。
2. `frontend-check`：基于 Node 22 + pnpm 10.17.1 执行 `pnpm install --frozen-lockfile`、`pnpm typecheck` 与 `pnpm build`。
