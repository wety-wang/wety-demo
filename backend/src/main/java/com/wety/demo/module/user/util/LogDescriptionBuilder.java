package com.wety.demo.module.user.util;

import com.wety.demo.module.user.dto.RolePageQueryDTO;
import com.wety.demo.module.user.dto.RoleUserPageQueryDTO;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 角色模块日志描述构建器。
 *
 * @author wety
 */
@Component("userLogDescriptionBuilder")
public class LogDescriptionBuilder {

    /**
     * 构建“查看角色列表”的描述。
     *
     * @param dto 角色分页查询参数
     * @return 操作描述
     */
    public String buildRoleListPageableDesc(RolePageQueryDTO dto) {
        StringBuilder sb = new StringBuilder("查看角色列表");
        List<String> filters = new ArrayList<>();
        if (StringUtils.isNotBlank(dto.getName())) {
            filters.add("角色名称=" + dto.getName());
        }
        if (!filters.isEmpty()) {
            sb.append("（筛选条件：").append(String.join("，", filters)).append("）");
        }
        sb.append("；第").append(dto.getPageNumber())
          .append("页，每页").append(dto.getPageSize())
          .append("条");
        return sb.toString();
    }

    /**
     * 构建“查看角色关联用户列表”的描述。
     *
     * @param dto 角色关联用户分页查询参数
     * @return 操作描述
     */
    public String buildRoleUserListPageableDesc(RoleUserPageQueryDTO dto) {
        StringBuilder sb = new StringBuilder("查看角色关联用户列表");
        List<String> filters = new ArrayList<>();
        if (StringUtils.isNotBlank(dto.getRoleCode())) {
            filters.add("角色编码=" + dto.getRoleCode());
        }
        if (StringUtils.isNotBlank(dto.getUserName())) {
            filters.add("用户名=" + dto.getUserName());
        }
        if (!filters.isEmpty()) {
            sb.append("（筛选条件：").append(String.join("，", filters)).append("）");
        }
        sb.append("；第").append(dto.getPageNumber())
          .append("页，每页").append(dto.getPageSize())
          .append("条");
        return sb.toString();
    }
}
