# 调研发现（Findings）

## 实测与源码排查结论
1. **菜单功能权限越权分配 + 提权闭环**：
   - `RoleController.queryPermission` 返回全量权限树，`PermissionService.saveRolePermissions` 未校验非超管操作人是否拥有目标权限码及目标角色原权限是否越权。
   - `RoleUserService.addRoleUser` / `deleteRoleUser` 未复用 `OrgUserService.assertAssignableRoles`，也未禁止非超管修改自身角色，可形成“建角色 -> 赋高权 -> 绑自己”的提权链路。
2. **数据权限越权设置**：
   - `RoleService.add` / `update` / `updateDataScope` 仅校验范围码合法性，未限制非超管设置超出自身范围的数据权限（如 `ALL` 或跨部门 `CUSTOM`）。
   - 前端 `role-edit-modal`、`role-data-scope-modal` 无条件展示全量 `DATA_SCOPE_OPTIONS` 和全部门树。
3. **个人中心不显示所属角色**：
   - `UserService.queryAccount()` 未查询并填充 `AccountDetailVO.roleCodes` 与 `roleNames`。
4. **角色成员弹窗细节问题**：
   - `RoleUserService.listPageable` 将 `loginName` 赋给 `accountName`，与 `listAllUser` 返回的 `userName` 不一致；未过滤已关联用户；前端弹窗切换角色或重开时未重置搜索条件与表格选中状态。
5. **菜单与跨模块依赖问题**：
   - 业务路由 `meta.access` 包含父级编码（如 `['101-03-00', '101-03-01']`），配合 `saveRolePermissions` 自动补全父级，导致仅勾写权限时菜单可见但进页报无权限。
   - `OrgUserController`（`101-03-01/02/03`）和 `RoleController`（`101-04-10/11`）缺少对 `101-01-01`（查看部门树）的 `dependencyCodes`。
   - `FileManageController` 缺失文件管理专属上传权限 `103-04-03`，前端 `<FileUploadButton>` 未配置 `access`。
   - 权限变更后前端未主动重拉 `/queryAccount` 刷新侧边栏菜单与路由。
