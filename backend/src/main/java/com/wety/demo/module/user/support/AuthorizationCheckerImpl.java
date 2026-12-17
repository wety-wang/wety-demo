package com.wety.demo.module.user.support;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.core.annotation.PermissionHolder;
import com.wety.demo.core.authentication.NoLoginCache;
import com.wety.demo.core.authorization.AuthorizationChecker;
import com.wety.demo.core.authorization.LoginOnlyCache;
import com.wety.demo.core.authorization.PermissionCache;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.user.constant.AccountTypeConst;
import com.wety.demo.module.user.service.PermissionService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Map;

/**
 * 基于 Fail-Closed 策略的接口授权校验实现。
 *
 * <p>路径必须命中 {@code @NoLogin}、{@code @LoginOnly} 或已扫描的 {@code @Permission} 映射；
 * 未配置任何访问控制注解的接口默认拒绝访问。</p>
 *
 * @author wety
 */
@Service
public class AuthorizationCheckerImpl implements AuthorizationChecker {

    private static final Logger log = LoggerFactory.getLogger(AuthorizationCheckerImpl.class);

    @Resource
    private PermissionService permissionService;

    @Override
    public boolean hasPermission(HttpServletRequest request, HttpServletResponse response) {
        String rawPath = StringUtils.isNotBlank(request.getServletPath())
                ? request.getServletPath()
                : request.getRequestURI();
        String path = normalizePath(rawPath);

        if (NoLoginCache.contains(path) || LoginOnlyCache.contains(path)) {
            return true;
        }

        Map<String, PermissionHolder> permissionMapping = PermissionCache.getRequestMappingPermissionMapping();
        PermissionHolder requestingPermission = permissionMapping != null ? permissionMapping.get(path) : null;
        if (requestingPermission == null) {
            // Fail-Closed：未标注 @NoLogin / @LoginOnly / @Permission 的接口一律拒绝访问
            log.warn("接口未配置访问权限控制，Fail-Closed 拒绝访问: {}", path);
            return false;
        }

        AccountEntity accountEntity = AppThreadLocal.getInstance().getCurrentAccount();
        if (accountEntity == null
                || GlobalConst.YESI.equals(accountEntity.getDeleted())
                || GlobalConst.DATA_STATUS_YES.equals(accountEntity.getDisabled())) {
            log.warn("当前请求未绑定有效登录账号，拒绝访问: {}", path);
            return false;
        }

        if (Integer.valueOf(1).equals(accountEntity.getSuperAdmin())
                || AccountTypeConst.ADMIN.equals(accountEntity.getType())) {
            return true;
        }

        return hasPermission(accountEntity, requestingPermission.getCode());
    }

    /**
     * 检查指定账号是否拥有目标权限编码（包含依赖权限传递）。
     *
     * @param accountEntity  账号实体
     * @param requestingCode 请求权限编码
     * @return true 表示拥有权限
     */
    private boolean hasPermission(AccountEntity accountEntity, String requestingCode) {
        List<String> permissionCodes = permissionService.listAccountPermission(accountEntity);
        if (CollectionUtils.isEmpty(permissionCodes)) {
            return false;
        }
        Map<String, PermissionHolder> codeMap = PermissionCache.getPermissionCodePermissionMap();
        for (String permissionCode : permissionCodes) {
            if (StringUtils.equals(requestingCode, permissionCode)) {
                return true;
            }
            PermissionHolder ownedPermissionHolder = codeMap != null ? codeMap.get(permissionCode) : null;
            if (ownedPermissionHolder != null
                    && !CollectionUtils.isEmpty(ownedPermissionHolder.getDependencyCodes())
                    && ownedPermissionHolder.getDependencyCodes().contains(requestingCode)) {
                return true;
            }
        }
        return false;
    }

    private String normalizePath(String servletPath) {
        if (StringUtils.isBlank(servletPath)) {
            return "/";
        }
        String normalized = servletPath.replaceAll("/+", "/");
        if (normalized.length() > 1 && normalized.endsWith("/")) {
            return normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }
}
