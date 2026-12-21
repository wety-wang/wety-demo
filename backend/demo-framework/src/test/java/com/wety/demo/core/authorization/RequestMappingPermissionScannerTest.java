package com.wety.demo.core.authorization;

import com.wety.demo.core.annotation.Permission;
import com.wety.demo.core.annotation.PermissionHolder;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * {@link RequestMappingPermissionScanner} 单元测试（使用框架包内测试夹具验证各类映射注解扫描）。
 */
class RequestMappingPermissionScannerTest {

    @Test
    void scanRequestMappingPermissions_shouldRecognizeGetPostAndRequestMappingFixtures() {
        RequestMappingPermissionScanner scanner = new RequestMappingPermissionScanner();
        scanner.scanRequestMappingPermissions(SampleFixtureController.class.getPackageName());

        Map<String, PermissionHolder> mapping = PermissionCache.getRequestMappingPermissionMapping();
        assertNotNull(mapping);

        assertNotNull(mapping.get("/fixture/sample/get"));
        assertEquals("999-01-01", mapping.get("/fixture/sample/get").getCode());
        assertNotNull(mapping.get("/fixture/sample/list"));
        assertEquals("999-01-02", mapping.get("/fixture/sample/list").getCode());
        assertNotNull(mapping.get("/fixture/sample/add"));
        assertEquals("999-01-03", mapping.get("/fixture/sample/add").getCode());
    }

    @Permission(code = "999-01", name = "测试夹具模块")
    @RequestMapping(value = "/fixture/sample")
    static class SampleFixtureController {

        @Permission(code = "999-01-01", name = "详情", parentCode = "999-01")
        @GetMapping(value = "/get")
        public void get() {
        }

        @Permission(code = "999-01-02", name = "列表", parentCode = "999-01")
        @PostMapping(value = "/list")
        public void list() {
        }

        @Permission(code = "999-01-03", name = "新增", parentCode = "999-01")
        @RequestMapping(value = "/add", method = RequestMethod.POST)
        public void add() {
        }
    }
}
