package com.wety.demo.module.biz.sample;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wety.demo.core.http.GlobalExceptionHandler;
import com.wety.demo.core.http.GlobalResponseBodyAdvice;
import com.wety.demo.module.biz.sample.controller.BizSampleController;
import com.wety.demo.module.biz.sample.converter.BizSampleConverterImpl;
import com.wety.demo.module.biz.sample.service.BizSampleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * {@link BizSampleController} 接口校验、统一响应包装与字段脱敏测试。
 */
class BizSampleControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        BizSampleService service = new BizSampleService(new BizSampleConverterImpl());
        BizSampleController controller = new BizSampleController(service);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalResponseBodyAdvice(new ObjectMapper()), new GlobalExceptionHandler())
                .build();
    }

    @Test
    void addAndList_shouldWrapResponseAndMaskPhone() throws Exception {
        String payload = """
                {
                  "title": "订单履约示例",
                  "contactPhone": "13800138000",
                  "remark": "测试备注"
                }
                """;

        mockMvc.perform(post("/bac/biz/sample/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("200")))
                .andExpect(jsonPath("$.data.message", is("创建成功")));

        mockMvc.perform(post("/bac/biz/sample/list")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"keyword\":\"履约\",\"pageNumber\":1,\"pageSize\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("200")))
                .andExpect(jsonPath("$.data.content[0].contactPhone", is("138****8000")));
    }

    @Test
    void add_shouldRejectHtmlPayload() throws Exception {
        String xssPayload = """
                {
                  "title": "<script>alert(1)</script>",
                  "contactPhone": "13800138000"
                }
                """;

        mockMvc.perform(post("/bac/biz/sample/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(xssPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("400")))
                .andExpect(jsonPath("$.message", containsString("不能包含 HTML")));
    }
}
