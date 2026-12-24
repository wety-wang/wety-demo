# 工作区索引

本索引维护 `docs/90-工作区/` 下的过程记录。正式需求、设计与验收文档请查阅主索引 [docs/README.md](../README.md)。

## 管理规则

- 当月进行中的任务建在 `docs/90-工作区/<YYYY-MM-DD-主题>/`，包含 `task_plan.md`、`findings.md`、`progress.md`。
- 新增或归档工作区任务只需更新本文件，**不要**向主索引 `docs/README.md` 追加历史过程记录。
- 每月初将上月已完结的任务目录整体移入 `archive/YYYY-MM/` 并同步更新本索引。

## 当月活跃（2026-12）

- [2026-12-24-操作日志失败原因展示](2026-12-24-操作日志失败原因展示/task_plan.md)：采集并持久化操作失败原因，在操作日志列表失败 Tag 上鼠标悬浮展示并同步支持 Excel 导出。
- [2026-12-24-登录与会话策略系统参数化](2026-12-24-登录与会话策略系统参数化/task_plan.md)：将会话超时时间（分钟）、多端并发登录开关、登录失败最大尝试次数与锁定时长（分钟）纳入 `sys_config` 系统参数表管理，支持页面实时配置生效。
- [2026-12-21-后端多模块单体改造](2026-12-21-后端多模块单体改造/task_plan.md)：将后端重构为 `demo-common`、`demo-framework`、`demo-system`、`demo-biz`、`demo-admin` 五模块单体架构，解除包级反向依赖并补充 `demo-biz` 业务使用示例。
- [2026-12-21-p0-p1-capabilities-adoption](2026-12-21-p0-p1-capabilities-adoption/task_plan.md)：借鉴 Remi 优秀工程实践落地 P0/P1 能力（MapStruct 编译期转换、Excel 模板动态下拉校验、XSS 输入防线与富文本清洗、`ip2region` 离线归属地与 IP 黑白名单）。
- [2026-12-18-修复用户删除后登录名无法复用](2026-12-18-修复用户删除后登录名无法复用/task_plan.md)：排查全库软删除唯一约束，采用 MySQL 虚拟生成列唯一索引与服务层 `deleted = 0` 查重修复用户软删除后登录名无法复用问题。
- [2026-12-18-角色权限漏洞修复与菜单权限对齐](2026-12-18-角色权限漏洞修复与菜单权限对齐/task_plan.md)：修复角色管理菜单/数据权限及成员绑定越权漏洞、个人中心角色显示、角色成员弹窗交互问题，并对齐业务菜单收敛、跨模块依赖权限与前端权限同步。
- [2026-12-18-数据字典范围收敛与纯分类字典落地](2026-12-18-数据字典范围收敛与纯分类字典落地/task_plan.md)：将 5 组强业务状态/权限枚举移回业务代码常量，保留并打通 `sys_notice_type`、新增 `sys_job_group` 作为纯分类字典落地。
- [2026-12-18-前端公共组件封装与布局优化](2026-12-18-前端公共组件封装与布局优化/task_plan.md)：分 4 阶段增强表格/查询/布局公共组件，沉淀列表操作、导出、分栏、弹窗抽屉壳、导入与树面板组件并统一迁移业务页面。
- [2026-12-18-security-sse-and-ops-hardening](2026-12-18-security-sse-and-ops-hardening/task_plan.md)：单机 SSE 心跳保活与 Nginx 缓冲修复、安全与鉴权加固（弱配置收敛/可信代理 IP/Redis 白名单/权限缓存/多端并发登录方案 A/前置 CORS）、数据层与文件存储优化及优雅停机配置。
- [2026-12-17-scaffold-enhancements](2026-12-17-scaffold-enhancements/task_plan.md)：脚手架全栈能力增强（Flyway、响应脱敏、防重与限流、在线会话强退、FastExcel 导入导出、S3 对象存储与文件管理、Redis 可插拔缓存、站内通知与 SSE 推送、轻量定时任务管理）。
- [2026-12-17-base-scaffold-hardening](2026-12-17-base-scaffold-hardening/task_plan.md)：通用项目底座代码审查全量修复、认证与基础设施升级、数据字典与系统参数模块建设及 Docker/CI/初始化脚本补齐。

## 历史活跃（2026-11）

- [2026-11-24-组织架构与数据权限](2026-11-24-组织架构与数据权限/task_plan.md)：组织架构（部门/岗位/用户/角色）与角色数据权限核心引擎升级。
- [2026-11-24-java21-springboot35-upgrade](2026-11-24-java21-springboot35-upgrade/task_plan.md)：后端 `wety-demo-api` 升级至 JDK 21 与 Spring Boot 3.5.16（含 Jakarta EE、OpenAPI 3 / Knife4j 4 与 Hibernate 6 适配）。
- [2026-11-24-登录失败验证码刷新](2026-11-24-登录失败验证码刷新/task_plan.md)：修复登录失败后前端验证码不刷新及后端会话验证码未单次失效的问题。

## 历史按月归档（`archive/`）

<details>
<summary><strong>2026-10</strong>（共 0 项）</summary>

</details>
