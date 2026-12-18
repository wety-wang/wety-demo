package com.wety.demo.core.authorization;

import com.wety.demo.core.annotation.PermissionHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 系统缓存数据存储的地方，数据的初始化在具体的业务里进行操作并缓存在这里（静态类表示单例吧）
 *
 * @author wety
 */
public class PermissionCache {

    private static final Logger log = LoggerFactory.getLogger(PermissionCache.class);

    /**
     * Permission编码code和Permission的Map緩存，方便通过编码查询权限用
     */
    private static Map<String, PermissionHolder> permissionCodePermissionMap;

    /**
     * Permission注解扫描后分层级的List缓存
     */
    private static List<PermissionHolder> permissionHierarchicalList;

    private static Map<String, PermissionHolder> requestMappingPermissionMapping;

    private PermissionCache() {
    }

    /**
     * 获取分层级权限树列表的深拷贝，避免调用方就地修改静态缓存中的节点或子节点集合。
     *
     * @return 权限树深拷贝列表（未初始化时返回 null）
     */
    public static List<PermissionHolder> getPermissionHierarchicalList() {
        if (permissionHierarchicalList == null) {
            return null;
        }
        List<PermissionHolder> copy = new ArrayList<>(permissionHierarchicalList.size());
        for (PermissionHolder holder : permissionHierarchicalList) {
            if (holder != null) {
                copy.add(holder.deepCopy());
            }
        }
        return copy;
    }

    public static void setPermissionHierarchicalList(List<PermissionHolder> permissionHierarchicalList) {
        if (permissionHierarchicalList == null) {
            PermissionCache.permissionHierarchicalList = Collections.emptyList();
            return;
        }
        List<PermissionHolder> copy = new ArrayList<>(permissionHierarchicalList.size());
        for (PermissionHolder holder : permissionHierarchicalList) {
            if (holder != null) {
                copy.add(holder.deepCopy());
            }
        }
        copy.sort(Comparator.comparingInt(PermissionHolder::getOrder));
        PermissionCache.permissionHierarchicalList = copy;
        // log.info("setPermissionHierarchicalList: {}", copy);
    }

    public static Map<String, PermissionHolder> getPermissionCodePermissionMap() {
        return permissionCodePermissionMap;
    }

    public static void setPermissionCodePermissionMap(Map<String, PermissionHolder> permissionCodePermissionMap) {
        PermissionCache.permissionCodePermissionMap = permissionCodePermissionMap;
    }

    public static Map<String, PermissionHolder> getRequestMappingPermissionMapping() {
        return requestMappingPermissionMapping;
    }

    public static void setRequestMappingPermissionMapping(Map<String, PermissionHolder> requestMappingPermissionMapping) {
        PermissionCache.requestMappingPermissionMapping = requestMappingPermissionMapping;
    }

}
