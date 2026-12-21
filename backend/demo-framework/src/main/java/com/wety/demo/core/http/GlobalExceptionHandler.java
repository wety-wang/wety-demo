package com.wety.demo.core.http;

import com.wety.demo.common.constant.GlobalReturnCodeEnum;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.response.ResponseResult;
import com.wety.demo.core.misc.AppThreadLocal;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.util.stream.Collectors;

/**
 * 全局控制器异常处理器。
 *
 * <p>统一将业务异常、参数校验异常与系统异常转换为 {@link ResponseResult}，
 * 并在未捕获系统异常中隐藏内部异常堆栈与敏感消息，仅向客户端返回安全提示与 {@code traceId}。</p>
 *
 * @author wety
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String DEFAULT_BAD_REQUEST_CODE = "400";
    private static final String METHOD_NOT_ALLOWED_CODE = "405";

    /**
     * 处理业务异常。
     *
     * @param ex 业务异常
     * @return 统一错误响应
     */
    @ExceptionHandler(CustomException.class)
    public ResponseResult handleCustomException(CustomException ex) {
        int code = ex.getCode() != null ? ex.getCode() : 400;
        if (code >= 500) {
            log.error("业务异常 [code={}]: {}", code, ex.getMessage(), ex);
        } else {
            log.warn("业务异常 [code={}]: {}", code, ex.getMessage());
        }
        String msg = StringUtils.defaultIfBlank(ex.getMessage(), "业务处理失败");
        return buildErrorResult(String.valueOf(code), msg);
    }

    /**
     * 处理 JSON 请求体 Bean Validation 校验异常。
     *
     * @param ex 参数校验异常
     * @return 统一错误响应
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseResult handleMethodArgumentNotValidException(MethodArgumentNotValidException ex) {
        String message = extractBindingErrors(ex.getBindingResult(), "请求参数校验失败");
        log.warn("请求参数校验失败: {}", message);
        return buildErrorResult(DEFAULT_BAD_REQUEST_CODE, message);
    }

    /**
     * 处理表单/Query 参数绑定校验异常。
     *
     * @param ex 绑定异常
     * @return 统一错误响应
     */
    @ExceptionHandler(BindException.class)
    public ResponseResult handleBindException(BindException ex) {
        String message = extractBindingErrors(ex.getBindingResult(), "请求参数绑定失败");
        log.warn("请求参数绑定失败: {}", message);
        return buildErrorResult(DEFAULT_BAD_REQUEST_CODE, message);
    }

    /**
     * 处理方法参数级约束校验异常。
     *
     * @param ex 约束校验异常
     * @return 统一错误响应
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseResult handleConstraintViolationException(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining("; "));
        if (StringUtils.isBlank(message)) {
            message = "请求参数校验失败";
        }
        log.warn("参数约束校验失败: {}", message);
        return buildErrorResult(DEFAULT_BAD_REQUEST_CODE, message);
    }

    /**
     * 处理请求体 JSON 反序列化失败异常。
     *
     * @param ex 不可读异常
     * @return 统一错误响应
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseResult handleHttpMessageNotReadableException(HttpMessageNotReadableException ex) {
        log.warn("请求体解析失败: {}", ex.getMessage());
        return buildErrorResult(DEFAULT_BAD_REQUEST_CODE, "请求参数格式错误");
    }

    /**
     * 处理缺少必填请求参数或文件分片异常。
     *
     * @param ex 缺参异常
     * @return 统一错误响应
     */
    @ExceptionHandler({MissingServletRequestParameterException.class, MissingServletRequestPartException.class})
    public ResponseResult handleMissingParamException(Exception ex) {
        log.warn("缺少必要请求参数: {}", ex.getMessage());
        return buildErrorResult(DEFAULT_BAD_REQUEST_CODE, "缺少必要请求参数");
    }

    /**
     * 处理不支持的 HTTP 请求方法异常。
     *
     * @param ex 方法不支持异常
     * @return 统一错误响应
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseResult handleHttpRequestMethodNotSupportedException(HttpRequestMethodNotSupportedException ex) {
        log.warn("不支持的请求方法: {}", ex.getMethod());
        return buildErrorResult(METHOD_NOT_ALLOWED_CODE, "不支持的请求方法: " + ex.getMethod());
    }

    /**
     * 处理上传文件超限异常。
     *
     * @param ex 文件大小超限异常
     * @return 统一错误响应
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseResult handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex) {
        log.warn("上传文件超过大小限制: {}", ex.getMessage());
        return buildErrorResult(DEFAULT_BAD_REQUEST_CODE, "上传文件超过大小限制");
    }

    /**
     * 处理异步请求（如 SSE 长连接）客户端主动断开或超时的容器通知。
     *
     * <p>此时响应流已被设为 {@code text/event-stream} 且连接不可用，必须返回 {@code void}，
     * 避免写出 {@link ResponseResult} 引发 {@code HttpMessageNotWritableException} 二次异常。</p>
     *
     * @param ex 异步连接异常
     */
    @ExceptionHandler({AsyncRequestNotUsableException.class, AsyncRequestTimeoutException.class})
    public void handleAsyncDisconnectException(Exception ex) {
        log.debug("异步连接已断开或超时（通常为客户端关闭 SSE 流）: {}", ex.getMessage());
    }

    /**
     * 兜底处理未捕获的系统异常，禁止向前端暴露内部异常详情。
     *
     * @param ex 未知异常
     * @return 统一错误响应
     */
    @ExceptionHandler(Exception.class)
    public ResponseResult handleException(Exception ex) {
        log.error("系统未捕获异常", ex);
        return buildErrorResult(GlobalReturnCodeEnum.INTERNAL_ERROR.getCode(), "系统繁忙，请稍后重试");
    }

    private String extractBindingErrors(BindingResult bindingResult, String fallback) {
        if (bindingResult == null) {
            return fallback;
        }
        String message = bindingResult.getFieldErrors().stream()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .collect(Collectors.joining("; "));
        return StringUtils.isNotBlank(message) ? message : fallback;
    }

    private ResponseResult buildErrorResult(String code, String message) {
        AppThreadLocal threadLocal = AppThreadLocal.getInstance();
        long startTime = threadLocal.getProcessingStartTime();
        long duration = startTime > 0 ? Math.max(0L, System.currentTimeMillis() - startTime) : threadLocal.getProcessingDuration();

        ResponseResult result = new ResponseResult();
        result.setCode(code);
        result.setMessage(message);
        result.setDuration(duration);
        result.setTraceId(threadLocal.getTraceId());
        return result;
    }
}
