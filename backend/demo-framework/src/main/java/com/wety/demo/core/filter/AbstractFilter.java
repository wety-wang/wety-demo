package com.wety.demo.core.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wety.demo.common.constant.GlobalReturnCodeEnum;
import com.wety.demo.common.response.ResponseResult;
import com.wety.demo.core.misc.AppThreadLocal;
import jakarta.servlet.Filter;
import jakarta.servlet.ServletResponse;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * 过滤器基类，提供统一失败 JSON 响应输出能力。
 *
 * @author wety
 */
public abstract class AbstractFilter implements Filter {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 使用预定义返回码输出失败响应。
     *
     * @param returnCodeEnum 全局返回码枚举
     * @param response       Servlet 响应
     * @throws IOException 写入响应失败时抛出
     */
    protected void renderFailure(GlobalReturnCodeEnum returnCodeEnum, ServletResponse response) throws IOException {
        renderFailure(returnCodeEnum.getMessage(), returnCodeEnum.getCode(), response);
    }

    /**
     * 输出统一格式的失败 JSON 响应。
     *
     * @param message   错误提示
     * @param errorCode 业务错误码
     * @param response  Servlet 响应
     * @throws IOException 写入响应失败时抛出
     */
    protected void renderFailure(String message, String errorCode, ServletResponse response) throws IOException {
        AppThreadLocal threadLocal = AppThreadLocal.getInstance();
        long startTime = threadLocal.getProcessingStartTime();
        long duration = startTime > 0 ? Math.max(0L, System.currentTimeMillis() - startTime) : threadLocal.getProcessingDuration();

        ResponseResult responseResult = new ResponseResult();
        responseResult.setCode(errorCode);
        responseResult.setMessage(message);
        responseResult.setDuration(duration);
        responseResult.setTraceId(threadLocal.getTraceId());
        writeObjectJson(responseResult, response);
    }

    /**
     * 将对象序列化为 UTF-8 JSON 并写入响应流。
     *
     * @param object   待序列化对象
     * @param response Servlet 响应
     * @throws IOException 写入响应失败时抛出
     */
    protected void writeObjectJson(Object object, ServletResponse response) throws IOException {
        String jsonResult = objectMapper.writeValueAsString(object);
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        OutputStream outputStream = response.getOutputStream();
        outputStream.write(jsonResult.getBytes(StandardCharsets.UTF_8));
        outputStream.flush();
    }
}
