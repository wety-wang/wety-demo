package com.wety.demo.module.common.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.response.PageResult;
import com.wety.demo.core.http.GlobalExceptionHandler;
import com.wety.demo.core.http.GlobalResponseBodyAdvice;
import com.wety.demo.core.misc.AppThreadLocal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * {@link GlobalResponseBodyAdvice} 与 {@link GlobalExceptionHandler} 集成测试。
 */
class GlobalResponseBodyAdviceAndExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders.standaloneSetup(new DummyController())
                .setControllerAdvice(new GlobalResponseBodyAdvice(objectMapper), new GlobalExceptionHandler())
                .build();
        AppThreadLocal.getInstance().setTraceId("trace-test-123");
    }

    @AfterEach
    void tearDown() {
        AppThreadLocal.getInstance().removeBinding();
    }

    @Test
    void shouldWrapStringAndPageResponsesWithTraceId() throws Exception {
        mockMvc.perform(get("/bac/dummy/str"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data").value("success"))
                .andExpect(jsonPath("$.traceId").value("trace-test-123"));

        mockMvc.perform(get("/bac/dummy/page"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data.content[0]").value("item1"))
                .andExpect(jsonPath("$.data.pageable.pageSize").value(10))
                .andExpect(jsonPath("$.data.pageable.pageNumber").value(0))
                .andExpect(jsonPath("$.data.pageable.totalRow").value(1))
                .andExpect(jsonPath("$.data.pageable.totalPages").value(1))
                .andExpect(jsonPath("$.data.pageable.numberOfElements").value(1));

        mockMvc.perform(get("/bac/dummy/pageResult"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data.content[0]").value("item2"))
                .andExpect(jsonPath("$.data.pageable.pageSize").value(10))
                .andExpect(jsonPath("$.data.pageable.pageNumber").value(0))
                .andExpect(jsonPath("$.data.pageable.totalRow").value(1))
                .andExpect(jsonPath("$.data.pageable.totalPages").value(1))
                .andExpect(jsonPath("$.data.pageable.numberOfElements").value(1))
                .andExpect(jsonPath("$.data.totalElements").doesNotExist());
    }

    @Test
    void shouldHandleValidationCustomAndUnknownExceptionsSafely() throws Exception {
        mockMvc.perform(post("/bac/dummy/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("400"))
                .andExpect(jsonPath("$.message").value("name不能为空"))
                .andExpect(jsonPath("$.traceId").value("trace-test-123"));

        mockMvc.perform(get("/bac/dummy/bizError"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("400"))
                .andExpect(jsonPath("$.message").value("业务校验失败"))
                .andExpect(jsonPath("$.traceId").value("trace-test-123"));

        mockMvc.perform(get("/bac/dummy/sysError"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("500"))
                .andExpect(jsonPath("$.message").value("系统繁忙，请稍后重试"))
                .andExpect(content().string(not(containsString("jdbc://secret-db"))));

        // SSE 客户端断连异步异常应被静默吸收，不写出 ResponseResult JSON
        mockMvc.perform(get("/bac/dummy/sseDisconnect")
                        .accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
    }

    @RestController
    @RequestMapping("/bac/dummy")
    static class DummyController {

        @GetMapping("/str")
        public String str() {
            return "success";
        }

        @GetMapping("/page")
        public Page<String> page() {
            return new PageImpl<>(List.of("item1"), PageRequest.of(0, 10), 1);
        }

        @GetMapping("/pageResult")
        public PageResult<String> pageResult() {
            return PageResult.of(new PageImpl<>(List.of("item2"), PageRequest.of(0, 10), 1));
        }

        @PostMapping("/validate")
        public String validate(@Valid @RequestBody DummyDto dto) {
            return dto.getName();
        }

        @GetMapping("/bizError")
        public String bizError() {
            throw new CustomException("业务校验失败", 400);
        }

        @GetMapping("/sysError")
        public String sysError() {
            throw new RuntimeException("jdbc://secret-db connection leak");
        }

        @GetMapping(value = "/sseDisconnect", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
        public void sseDisconnect() throws AsyncRequestNotUsableException {
            throw new AsyncRequestNotUsableException("Broken pipe");
        }
    }

    static class DummyDto {
        @NotBlank(message = "name不能为空")
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
