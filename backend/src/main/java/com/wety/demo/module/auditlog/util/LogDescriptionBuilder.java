package com.wety.demo.module.auditlog.util;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.CodeNameDTO;
import com.wety.demo.common.dto.UniversalCodeDTO;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.AccountEntityRepository;
import com.wety.demo.common.entity.DeptEntity;
import com.wety.demo.common.entity.DeptEntityRepository;
import com.wety.demo.common.entity.PositionEntity;
import com.wety.demo.common.entity.PositionEntityRepository;
import com.wety.demo.common.entity.RoleEntity;
import com.wety.demo.common.entity.RoleEntityRepository;
import com.wety.demo.common.entity.SysConfigEntity;
import com.wety.demo.common.entity.SysConfigEntityRepository;
import com.wety.demo.common.entity.SysDictItemEntity;
import com.wety.demo.common.entity.SysDictItemEntityRepository;
import com.wety.demo.common.entity.SysDictTypeEntity;
import com.wety.demo.common.entity.SysDictTypeEntityRepository;
import com.wety.demo.core.annotation.PermissionHolder;
import com.wety.demo.core.authorization.PermissionCache;
import com.wety.demo.module.auditlog.constant.OperationType;
import com.wety.demo.module.auditlog.dto.LoginLogPageQueryDTO;
import com.wety.demo.module.auditlog.dto.OperationLogPageQueryDTO;
import com.wety.demo.module.organization.dto.DeptStatusUpdateDTO;
import com.wety.demo.module.organization.dto.OrgUserResetPasswordDTO;
import com.wety.demo.module.organization.dto.OrgUserStatusUpdateDTO;
import com.wety.demo.module.organization.dto.PositionStatusUpdateDTO;
import com.wety.demo.module.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 日志描述构建器
 *
 * @author wety
 */
@Component("auditLogDescriptionBuilder")
public class LogDescriptionBuilder {

    private static final Logger log = LoggerFactory.getLogger(LogDescriptionBuilder.class);

    @Resource
    private UserService userService;

    @Resource
    private SysConfigEntityRepository sysConfigEntityRepository;

    @Resource
    private SysDictTypeEntityRepository sysDictTypeEntityRepository;

    @Resource
    private SysDictItemEntityRepository sysDictItemEntityRepository;

    @Resource
    private DeptEntityRepository deptEntityRepository;

    @Resource
    private PositionEntityRepository positionEntityRepository;

    @Resource
    private AccountEntityRepository accountEntityRepository;

    @Resource
    private RoleEntityRepository roleEntityRepository;

    /**
     * 构建“查看登录日志列表”的操作日志描述
     *
     * @param dto 登录日志分页查询参数
     * @return 构建后的完整日志内容
     */
    public String buildListPageableDesc(LoginLogPageQueryDTO dto) {
        // 基础前缀：操作名称
        StringBuilder sb = new StringBuilder("查看登录日志列表");

        // 收集所有非空的筛选条件，便于统一拼接
        List<String> filters = new ArrayList<>();

        // 登录名
        if (StringUtils.isNotBlank(dto.getAccountLoginName())) {
            filters.add("登录名=" + dto.getAccountLoginName());
        }

        // 用户名
        if (StringUtils.isNotBlank(dto.getAccountName())) {
            filters.add("用户名=" + dto.getAccountName());
        }

        // 结果（success/fail -> 成功/失败；其他值原样保留）
        if (StringUtils.isNotBlank(dto.getResult())) {
            if(GlobalConst.SUCCESS.equals(dto.getResult())){
                filters.add("结果=" + "成功");
            }else if(GlobalConst.FAIL.equals(dto.getResult())){
                filters.add("结果=" + "失败");
            }else {
                filters.add("结果=" + dto.getResult());
            }
        }

        // 客户端IP
        if (StringUtils.isNotBlank(dto.getClientIp())) {
            filters.add("客户端IP=" + dto.getClientIp());
        }

        // 时间范围（支持一个或两个时间点）
        List<Date> range = dto.getOperationTime();
        if (range != null && !range.isEmpty()) {
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
            String from = fmt.format(range.get(0));
            String timeText = from;
            if (range.size() > 1 && range.get(1) != null) {
                timeText = from + " 至 " + fmt.format(range.get(1));
            }
            filters.add("时间范围=" + timeText);
        }

        // 若存在筛选条件，则统一以“（筛选条件：...）”形式追加
        if (!filters.isEmpty()) {
            sb.append("（筛选条件：").append(String.join("，", filters)).append("）");
        }

        // 分页信息（始终追加，帮助定位列表上下文）
        sb.append("；第").append(dto.getPageNumber())
          .append("页，每页").append(dto.getPageSize())
          .append("条");

        return sb.toString();
    }

    /**
     * 构建“查看操作日志列表”的操作日志描述
     *
     * @param dto 操作日志分页查询参数
     * @return 构建后的完整日志内容
     */
    public String buildOperationListPageableDesc(OperationLogPageQueryDTO dto) {
        // 基础前缀：操作名称
        StringBuilder sb = new StringBuilder("查看操作日志列表");

        // 收集所有非空的筛选条件，便于统一拼接
        List<String> filters = new ArrayList<>();

        // 模块编码 -> 模块名称（优先还原成模块名称；无法还原时回退展示编码）
        if (!CollectionUtils.isEmpty(dto.getModelCodes())) {
            List<String> moduleNames = convertModelCodesToNames(dto.getModelCodes());
            if (!CollectionUtils.isEmpty(moduleNames)) {
                filters.add("模块=" + String.join(",", moduleNames));
            } else {
                // 兜底：没有找到对应名称时保留原始编码，避免信息丢失
                filters.add("模块编码=" + String.join(",", dto.getModelCodes()));
            }
        }

        // 操作人（多选）：根据账户编码还原用户姓名；未命中时保留编码
        if (!CollectionUtils.isEmpty(dto.getAccountCodes())) {
            List<String> operatorNames = convertAccountCodesToNames(dto.getAccountCodes());
            if (!CollectionUtils.isEmpty(operatorNames)) {
                // 成功还原为姓名，按中文逗号拼接
                filters.add("操作人=" + String.join(",", operatorNames));
            } else {
                // 兜底：保留原始编码，避免信息丢失
                filters.add("操作人编码=" + String.join(",", dto.getAccountCodes()));
            }
        }

        // 操作类型（多选）：将 create/update/delete/query 转换为中文展示
        if (!CollectionUtils.isEmpty(dto.getOperationTypes())) {
            List<String> typeNames = dto.getOperationTypes().stream()
                    .filter(StringUtils::isNotBlank)
                    .map(OperationType::getNameByCode)
                    .collect(Collectors.toList());
            if (!CollectionUtils.isEmpty(typeNames)) {
                filters.add("操作类型=" + String.join(",", typeNames));
            }
        }

        // 结果（success/fail -> 成功/失败；其他值原样保留）
        if (StringUtils.isNotBlank(dto.getResult())) {
            if (GlobalConst.SUCCESS.equals(dto.getResult())) {
                filters.add("结果=成功");
            } else if (GlobalConst.FAIL.equals(dto.getResult())) {
                filters.add("结果=失败");
            } else {
                filters.add("结果=" + dto.getResult());
            }
        }

        // 时间范围（支持一个或两个时间点）
        List<Date> range = dto.getOperationTime();
        if (range != null && !range.isEmpty()) {
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
            String from = fmt.format(range.get(0));
            String timeText = from;
            if (range.size() > 1 && range.get(1) != null) {
                timeText = from + " 至 " + fmt.format(range.get(1));
            }
            filters.add("时间范围=" + timeText);
        }

        // 客户端IP
        if (StringUtils.isNotBlank(dto.getClientIp())) {
            filters.add("客户端IP=" + dto.getClientIp());
        }

        // 若存在筛选条件，则统一以“（筛选条件：...）”形式追加
        if (!filters.isEmpty()) {
            sb.append("（筛选条件：").append(String.join("，", filters)).append("）");
        }

        // 分页信息（始终追加，帮助定位列表上下文）
        sb.append("；第").append(dto.getPageNumber())
                .append("页，每页").append(dto.getPageSize())
                .append("条");

        return sb.toString();
    }

    /**
     * 将模块编码列表转换为模块名称列表。
     * 支持以下情况：
     * 1) 精确编码（如：102-02-00）——直接映射到名称；
     * 2) 叶子权限编码（如：102-02-01）——映射其父级模块名称；
     * 3) 前缀通配（如：102-02-%）——匹配所有以该前缀开头的非叶子模块编码，并提取其名称；
     * 若权限缓存未初始化或未命中，返回空列表。
     *
     * @param codes 模块编码列表
     * @return 模块名称列表（去重，保持出现顺序）
     */
    private List<String> convertModelCodesToNames(List<String> codes) {
        List<String> names = new ArrayList<>();
        if (CollectionUtils.isEmpty(codes)) {
            return names;
        }

        // 从权限缓存中获取编码到权限的映射
        Map<String, PermissionHolder> codePermissionMap = PermissionCache.getPermissionCodePermissionMap();
        if (codePermissionMap == null || codePermissionMap.isEmpty()) {
            return names;
        }

        for (String code : codes) {
            if (StringUtils.isBlank(code)) {
                continue;
            }

            // 处理前缀通配（例如：102-02-%），取前缀匹配的非叶子模块名称
            if (code.contains("%")) {
                String prefix = code.replace("%", "");
                for (Map.Entry<String, PermissionHolder> entry : codePermissionMap.entrySet()) {
                    PermissionHolder holder = entry.getValue();
                    // 仅匹配非叶子权限（模块级），并且编码以指定前缀开头
                    if (entry.getKey().startsWith(prefix) && GlobalConst.NO.equals(holder.getLeafNode())) {
                        names.add(holder.getName());
                    }
                }
                continue;
            }

            // 精确编码或叶子编码：优先直接映射；若是叶子则取父级模块名称
            PermissionHolder holder = codePermissionMap.get(code);
            if (holder != null) {
                if (GlobalConst.NO.equals(holder.getLeafNode())) {
                    // 非叶子：模块本身
                    names.add(holder.getName());
                } else {
                    // 叶子：取父级模块
                    String parentCode = holder.getParentCode();
                    PermissionHolder parent = codePermissionMap.get(parentCode);
                    if (parent != null) {
                        names.add(parent.getName());
                    }
                }
            }
        }

        // 去重并保持顺序
        return names.stream().distinct().collect(Collectors.toList());
    }

    /**
     * 将账户编码列表转换为用户姓名列表。
     * 说明：
     * - 优先使用用户服务获取完整 CodeName 列表，构建 code->name 映射；
     * - 没有命中时返回空列表（由调用方做兜底展示编码）。
     * - 保持原出现顺序并去重。
     *
     * @param codes 账户编码列表
     * @return 用户姓名列表（去重，保持顺序）
     */
    private List<String> convertAccountCodesToNames(List<String> codes) {
        List<String> names = new ArrayList<>();
        if (CollectionUtils.isEmpty(codes)) {
            return names;
        }
        // 调用用户服务，获取所有用户的 code/name 列表
        List<CodeNameDTO> all = null;
        try {
            all = userService.listAll();
        } catch (Exception ignore) {
            // 服务异常时返回空列表，由上层兜底
        }
        if (CollectionUtils.isEmpty(all)) {
            return names;
        }
        // 构建映射：code -> name
        Map<String, String> codeNameMap = all.stream()
                .filter(dto -> StringUtils.isNotBlank(dto.getCode()))
                .collect(Collectors.toMap(CodeNameDTO::getCode, CodeNameDTO::getName, (a, b) -> a));

        // 按传入顺序收集姓名，忽略未命中项
        for (String code : codes) {
            if (StringUtils.isBlank(code)) {
                continue;
            }
            String name = codeNameMap.get(code);
            if (StringUtils.isNotBlank(name)) {
                names.add(name);
            }
        }

        // 去重并保持顺序
        return names.stream().distinct().collect(Collectors.toList());
    }

    /**
     * 构建“删除系统参数”的操作日志描述。
     *
     * @param dto 通用编码请求参数
     * @return 操作描述
     */
    public String buildSysConfigDeleteDesc(UniversalCodeDTO dto) {
        String code = resolveCode(dto == null ? null : dto.getCode());
        SysConfigEntity entity = findSafely(code,
                c -> sysConfigEntityRepository.findByCodeAndDeleted(c, GlobalConst.NOT));
        String target = entity == null
                ? code
                : formatNameWithDetail(entity.getConfigName(), entity.getConfigKey(), code);
        return "删除系统参数：" + target;
    }

    /**
     * 构建“删除字典类型”的操作日志描述。
     *
     * @param dto 通用编码请求参数
     * @return 操作描述
     */
    public String buildDictTypeDeleteDesc(UniversalCodeDTO dto) {
        String code = resolveCode(dto == null ? null : dto.getCode());
        SysDictTypeEntity entity = findSafely(code,
                c -> sysDictTypeEntityRepository.findByCodeAndDeleted(c, GlobalConst.NOT));
        String target = entity == null
                ? code
                : formatNameWithDetail(entity.getDictName(), entity.getDictType(), code);
        return "删除字典类型：" + target;
    }

    /**
     * 构建“删除字典项”的操作日志描述。
     *
     * @param dto 通用编码请求参数
     * @return 操作描述
     */
    public String buildDictItemDeleteDesc(UniversalCodeDTO dto) {
        String code = resolveCode(dto == null ? null : dto.getCode());
        SysDictItemEntity entity = findSafely(code,
                c -> sysDictItemEntityRepository.findByCodeAndDeleted(c, GlobalConst.NOT));
        String target = entity == null
                ? code
                : formatNameWithDetail(entity.getItemLabel(), entity.getItemValue(), code);
        return "删除字典项：" + target;
    }

    /**
     * 构建“删除部门”的操作日志描述。
     *
     * @param dto 通用编码请求参数
     * @return 操作描述
     */
    public String buildDeptDeleteDesc(UniversalCodeDTO dto) {
        String code = resolveCode(dto == null ? null : dto.getCode());
        DeptEntity entity = findSafely(code,
                c -> deptEntityRepository.findByCodeAndDeleted(c, GlobalConst.NOT));
        String target = entity == null ? code : formatName(entity.getName(), code);
        return "删除部门：" + target;
    }

    /**
     * 构建“更新部门状态”的操作日志描述。
     *
     * @param dto 启停部门参数
     * @return 操作描述
     */
    public String buildDeptStatusDesc(DeptStatusUpdateDTO dto) {
        if (dto == null) {
            return "更新部门状态：";
        }
        String code = resolveCode(dto.getCode());
        DeptEntity entity = findSafely(code,
                c -> deptEntityRepository.findByCodeAndDeleted(c, GlobalConst.NOT));
        String target = entity == null ? code : formatName(entity.getName(), code);
        return appendStatusChange("更新部门状态：" + target, dto.getStatus(),
                GlobalConst.DATA_STATUS_ENABLE, "启用", "停用");
    }

    /**
     * 构建“删除岗位”的操作日志描述。
     *
     * @param dto 通用编码请求参数
     * @return 操作描述
     */
    public String buildPositionDeleteDesc(UniversalCodeDTO dto) {
        String code = resolveCode(dto == null ? null : dto.getCode());
        PositionEntity entity = findSafely(code,
                c -> positionEntityRepository.findByCodeAndDeleted(c, GlobalConst.NOT));
        String target = entity == null
                ? code
                : formatNameWithDetail(entity.getName(), entity.getPostCode(), code);
        return "删除岗位：" + target;
    }

    /**
     * 构建“更新岗位状态”的操作日志描述。
     *
     * @param dto 启停岗位参数
     * @return 操作描述
     */
    public String buildPositionStatusDesc(PositionStatusUpdateDTO dto) {
        if (dto == null) {
            return "更新岗位状态：";
        }
        String code = resolveCode(dto.getCode());
        PositionEntity entity = findSafely(code,
                c -> positionEntityRepository.findByCodeAndDeleted(c, GlobalConst.NOT));
        String target = entity == null ? code : formatName(entity.getName(), code);
        return appendStatusChange("更新岗位状态：" + target, dto.getStatus(),
                GlobalConst.DATA_STATUS_ENABLE, "启用", "停用");
    }

    /**
     * 构建“删除用户”的操作日志描述。
     *
     * @param dto 通用编码请求参数
     * @return 操作描述
     */
    public String buildOrgUserDeleteDesc(UniversalCodeDTO dto) {
        String code = resolveCode(dto == null ? null : dto.getCode());
        AccountEntity entity = findSafely(code,
                c -> accountEntityRepository.findByCodeAndDeleted(c, GlobalConst.NOT));
        String target = entity == null
                ? code
                : formatNameWithDetail(entity.getUserName(), entity.getLoginName(), code);
        return "删除用户：" + target;
    }

    /**
     * 构建“更新用户状态”的操作日志描述。
     *
     * @param dto 启停用户参数
     * @return 操作描述
     */
    public String buildOrgUserStatusDesc(OrgUserStatusUpdateDTO dto) {
        if (dto == null) {
            return "更新用户状态：";
        }
        String code = resolveCode(dto.getCode());
        AccountEntity entity = findSafely(code,
                c -> accountEntityRepository.findByCodeAndDeleted(c, GlobalConst.NOT));
        String target = entity == null
                ? code
                : formatNameWithDetail(entity.getUserName(), entity.getLoginName(), code);
        return appendStatusChange("更新用户状态：" + target, dto.getDisabled(),
                GlobalConst.YESI, "禁用", "启用");
    }

    /**
     * 构建“重置用户密码”的操作日志描述。
     *
     * @param dto 重置密码参数
     * @return 操作描述
     */
    public String buildOrgUserResetPasswordDesc(OrgUserResetPasswordDTO dto) {
        String code = resolveCode(dto == null ? null : dto.getCode());
        AccountEntity entity = findSafely(code,
                c -> accountEntityRepository.findByCodeAndDeleted(c, GlobalConst.NOT));
        String target = entity == null
                ? code
                : formatNameWithDetail(entity.getUserName(), entity.getLoginName(), code);
        return "重置用户密码：" + target;
    }

    /**
     * 构建“删除角色”的操作日志描述。
     *
     * @param dto 通用编码请求参数
     * @return 操作描述
     */
    public String buildRoleDeleteDesc(UniversalCodeDTO dto) {
        String code = resolveCode(dto == null ? null : dto.getCode());
        RoleEntity entity = findSafely(code,
                c -> roleEntityRepository.findByCodeAndDeleted(c, GlobalConst.NOT));
        String target = entity == null ? code : formatName(entity.getName(), code);
        return "删除角色：" + target;
    }

    private String resolveCode(String rawCode) {
        return StringUtils.isBlank(rawCode) ? "" : rawCode.trim();
    }

    private <T> T findSafely(String code, Function<String, Optional<T>> finder) {
        if (StringUtils.isBlank(code)) {
            return null;
        }
        try {
            return finder.apply(code).orElse(null);
        } catch (Exception ex) {
            // 审计日志查询失败绝不允许阻断主业务执行，记录告警并回退使用原始 code
            log.warn("查询审计日志关联对象失败，code={}", code, ex);
            return null;
        }
    }

    private String formatName(String name, String fallbackCode) {
        return StringUtils.isNotBlank(name) ? name : fallbackCode;
    }

    private String formatNameWithDetail(String name, String detail, String fallbackCode) {
        if (StringUtils.isNotBlank(name) && StringUtils.isNotBlank(detail)) {
            return name + "（" + detail + "）";
        }
        if (StringUtils.isNotBlank(name)) {
            return name;
        }
        if (StringUtils.isNotBlank(detail)) {
            return detail;
        }
        return fallbackCode;
    }

    private String appendStatusChange(String prefix, Integer value, Integer positiveValue,
                                      String positiveLabel, String negativeLabel) {
        if (value == null) {
            return prefix;
        }
        return prefix + " -> " + (positiveValue.equals(value) ? positiveLabel : negativeLabel);
    }
}
