package com.wety.demo.core.http;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wety.demo.common.constant.GlobalReturnCodeEnum;
import com.wety.demo.common.response.PageResult;
import com.wety.demo.common.response.ResponseResult;
import com.wety.demo.core.misc.AppThreadLocal;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.MethodParameter;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyEmitter;

import java.nio.charset.StandardCharsets;

/**
 * 业务接口统一响应包装器，替代自定义 {@code HttpMessageConverter} 与切面包装。
 *
 * <p>自动为控制器返回值封装 {@link ResponseResult}（含 {@code code}、{@code data}、{@code message}、
 * {@code duration} 与 {@code traceId}），并兜底兼容 Spring Data {@link Page}。</p>
 *
 * @author wety
 */
@RestControllerAdvice(basePackages = "com.wety.demo.module")
public class GlobalResponseBodyAdvice implements ResponseBodyAdvice<Object> {

    private static final MediaType APPLICATION_JSON_UTF8 = new MediaType("application", "json", StandardCharsets.UTF_8);

    private final ObjectMapper objectMapper;

    public GlobalResponseBodyAdvice(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        Class<?> paramType = returnType.getParameterType();
        if (ResponseResult.class.isAssignableFrom(paramType)
                || ResponseEntity.class.isAssignableFrom(paramType)
                || Resource.class.isAssignableFrom(paramType)
                || ResponseBodyEmitter.class.isAssignableFrom(paramType)
                || byte[].class.equals(paramType)
                || void.class.equals(paramType)
                || Void.class.equals(paramType)) {
            return false;
        }
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body,
                                  MethodParameter returnType,
                                  MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request,
                                  ServerHttpResponse response) {
        if (body instanceof ResponseResult
                || body instanceof ResponseEntity<?>
                || body instanceof Resource
                || body instanceof byte[]) {
            return body;
        }

        Object wrappedData = (body instanceof Page<?> pageInfo) ? PageResult.of(pageInfo) : body;
        ResponseResult responseResult = buildSuccessResult(wrappedData);

        if (body instanceof String || StringHttpMessageConverter.class.isAssignableFrom(selectedConverterType)) {
            response.getHeaders().setContentType(APPLICATION_JSON_UTF8);
            try {
                return objectMapper.writeValueAsString(responseResult);
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("响应 JSON 序列化失败", e);
            }
        }
        return responseResult;
    }

    private ResponseResult buildSuccessResult(Object data) {
        AppThreadLocal threadLocal = AppThreadLocal.getInstance();
        long startTime = threadLocal.getProcessingStartTime();
        long duration = startTime > 0 ? Math.max(0L, System.currentTimeMillis() - startTime) : threadLocal.getProcessingDuration();

        ResponseResult responseResult = new ResponseResult();
        responseResult.setCode(StringUtils.defaultIfBlank(threadLocal.getReturnCode(), GlobalReturnCodeEnum.SUCCESS.getCode()));
        responseResult.setMessage(threadLocal.getReturnMessage());
        responseResult.setData(data);
        responseResult.setDuration(duration);
        responseResult.setTraceId(threadLocal.getTraceId());
        return responseResult;
    }
}
