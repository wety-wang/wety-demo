# demo-biz 业务模块开发指南

`demo-biz` 是专门用于承载二次开发业务模块的独立 Maven 子模块，已依赖 `demo-system`（并传递引入 `demo-framework` 与 `demo-common`），可直接使用项目底座提供的认证鉴权、数据权限、操作审计、字段脱敏、XSS 防护、MapStruct 与 JPA 动态查询能力。

## 1. 推荐目录结构

按 `AGENTS.md` 第 3 节规范，新建业务域放在 `com.wety.demo.module.<业务域>` 下：

```text
com.wety.demo.module.<biz>
├── entity/       # 继承 BaseAuditEntity 的 JPA 实体
├── dao/          # 继承 BaseRepository<XxxEntity, Long> 的 Spring Data JPA 接口
├── dto/          # 请求入参 DTO（QueryDto / AddDto / UpdateDto 等，使用 Bean Validation）
├── vo/           # 接口返回 VO（禁止直接暴露 Entity 或使用 Map）
├── converter/    # MapStruct @Mapper(componentModel = "spring") 对象转换器
├── service/      # 业务逻辑层（默认 @Transactional(readOnly = true)，写操作加 rollbackFor = Exception.class）
└── controller/   # 接口层（仅使用 @RequestMapping / @GetMapping / @PostMapping 并显式声明 value）
```

## 2. 数据库脚本约定

若业务模块新增了数据表，请同步维护：

1. Flyway 迁移脚本：`backend/demo-admin/src/main/resources/db/migration/V<序号>__<主题>.sql`
2. 增量升级脚本：`backend/deploy/sql/upgrade-v<序号>-<主题>.sql`
3. 全量基线脚本：`backend/deploy/sql/init-db.sql`

## 3. 内置示例说明

`com.wety.demo.module.biz.sample` 提供了一个**零数据库表依赖**的内存示例（默认通过 `application.biz-sample.enabled=true` 按需开启，避免污染生产路由与权限树），演示了：

- `BizSampleController`：严格遵循 GET/POST 映射、显式 `value`、`@Valid @RequestBody` / `@ModelAttribute`、`@LoginOnly` 与 `@OperationLog`；
- `BizSampleService`：读取当前登录账号（`AppThreadLocal`）、分页构造 `PageResult` 与异常校验；
- `BizSampleConverter`：MapStruct 编译期映射验证；
- `BizSampleAddDTO` / `BizSampleQueryDTO` / `BizSampleDetailQueryDTO` / `BizSampleVO` / `BizSampleOperationVO`：输入 `@NoHtml` 防护与输出 `@Sensitive` 自动脱敏。
