package com.wety.demo.module.auditlog.controller;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.core.annotation.PermissionHolder;
import com.wety.demo.core.authorization.PermissionCache;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * {@link OperationLogController} 与 {@link PermissionCache} 深拷贝回归测试。
 */
class OperationLogControllerTest {

    @AfterEach
    void tearDown() {
        PermissionCache.setPermissionHierarchicalList(Collections.emptyList());
    }

    @Test
    void queryModuleTree_shouldNotMutateCachedPermissionHierarchyLeafNodes() {
        PermissionHolder rootModule = new PermissionHolder();
        rootModule.setCode("101-00-00");
        rootModule.setName("组织架构");
        rootModule.setLeafNode(GlobalConst.NO);
        rootModule.setOrder(1);

        PermissionHolder subModule = new PermissionHolder();
        subModule.setCode("101-01-00");
        subModule.setParentCode("101-00-00");
        subModule.setName("部门管理");
        subModule.setLeafNode(GlobalConst.NO);
        subModule.setOrder(1);

        PermissionHolder leafPerm = new PermissionHolder();
        leafPerm.setCode("101-01-01");
        leafPerm.setParentCode("101-01-00");
        leafPerm.setName("查看部门树");
        leafPerm.setLeafNode(GlobalConst.YES);
        leafPerm.setOrder(1);

        subModule.addChild(leafPerm);
        rootModule.addChild(subModule);
        PermissionCache.setPermissionHierarchicalList(Collections.singletonList(rootModule));

        OperationLogController controller = new OperationLogController();
        List<PermissionHolder> moduleTree = controller.queryModuleTree();

        assertNotNull(moduleTree);
        assertEquals(1, moduleTree.size());
        assertEquals(1, moduleTree.get(0).getChildren().size());
        // 模块树结果中叶子节点应已被移除
        assertNull(moduleTree.get(0).getChildren().get(0).getChildren());

        // 验证全局权限树缓存中的叶子权限节点完好无损
        List<PermissionHolder> cachedAfterQuery = PermissionCache.getPermissionHierarchicalList();
        assertNotNull(cachedAfterQuery);
        assertEquals(1, cachedAfterQuery.size());
        PermissionHolder cachedSub = cachedAfterQuery.get(0).getChildren().get(0);
        assertNotNull(cachedSub.getChildren());
        assertEquals(1, cachedSub.getChildren().size());
        assertEquals("101-01-01", cachedSub.getChildren().get(0).getCode());

        // 验证调用方篡改返回列表也不会影响后续读取
        cachedSub.setChildren(null);
        List<PermissionHolder> cachedAfterExternalMutation = PermissionCache.getPermissionHierarchicalList();
        assertEquals(1, cachedAfterExternalMutation.get(0).getChildren().get(0).getChildren().size());
    }
}
