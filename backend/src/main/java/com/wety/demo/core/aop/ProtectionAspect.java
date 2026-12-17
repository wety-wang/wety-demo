package com.wety.demo.core.aop;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.core.annotation.RateLimit;
import com.wety.demo.core.annotation.RepeatSubmit;
import com.wety.demo.core.coordination.CoordinationStore;
import com.wety.demo.core.misc.AppThreadLocal;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * 接口限流与防重复提交 AOP 切面。
 *
 * @author wety
 */
@Aspect
@Component
@Order(10)
public class ProtectionAspect {

    private final CoordinationStore coordinationStore;
    private final ObjectMapper objectMapper;

    public ProtectionAspect(CoordinationStore coordinationStore, ObjectMapper objectMapper) {
        this.coordinationStore = coordinationStore;
        this.objectMapper = objectMapper;
    }

    /**
     * 执行 {@link RateLimit} 限流检查。
     */
    @Before("@annotation(rateLimit)")
    public void checkRateLimit(JoinPoint joinPoint, RateLimit rateLimit) {
        String key = buildRateLimitKey(joinPoint, rateLimit);
        long current = coordinationStore.incrementAndGet(key, Duration.ofSeconds(Math.max(rateLimit.windowSeconds(), 1)));
        if (current > rateLimit.count()) {
            throw new CustomException(rateLimit.message(), 429);
        }
    }

    /**
     * 执行 {@link RepeatSubmit} 防重提交检查。
     */
    @Before("@annotation(repeatSubmit)")
    public void checkRepeatSubmit(JoinPoint joinPoint, RepeatSubmit repeatSubmit) {
        String key = buildRepeatSubmitKey(joinPoint);
        boolean acquired = coordinationStore.tryAcquireLock(key, Duration.ofMillis(Math.max(repeatSubmit.intervalMillis(), 500L)));
        if (!acquired) {
            throw new CustomException(repeatSubmit.message(), 429);
        }
    }

    private String buildRateLimitKey(JoinPoint joinPoint, RateLimit rateLimit) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String methodId = signature.getDeclaringTypeName() + "#" + signature.getName();
        String subject = switch (rateLimit.limitType()) {
            case GLOBAL -> "global";
            case USER -> resolveAccountOrIp();
            case IP -> resolveClientIp();
        };
        return methodId + ":" + subject;
    }

    private String buildRepeatSubmitKey(JoinPoint joinPoint) {
        String subject = resolveAccountOrIp();
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        String uri = attrs != null ? attrs.getRequest().getRequestURI() : joinPoint.getSignature().toShortString();
        String method = attrs != null ? attrs.getRequest().getMethod() : "CALL";
        String argsDigest = sha256Hex(serializeArgs(joinPoint.getArgs()));
        return subject + ":" + method + ":" + uri + ":" + argsDigest;
    }

    private String resolveAccountOrIp() {
        AccountEntity current = AppThreadLocal.getInstance().getCurrentAccount();
        if (current != null && StringUtils.isNotBlank(current.getCode())) {
            return "u:" + current.getCode();
        }
        return "ip:" + resolveClientIp();
    }

    private String resolveClientIp() {
        String ip = AppThreadLocal.getInstance().getClientIp();
        if (StringUtils.isNotBlank(ip)) {
            return ip.trim();
        }
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null && StringUtils.isNotBlank(attrs.getRequest().getRemoteAddr())) {
            return attrs.getRequest().getRemoteAddr();
        }
        return "unknown";
    }

    private String serializeArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "";
        }
        List<Object> safeArgs = new ArrayList<>(args.length);
        for (Object arg : args) {
            if (arg instanceof ServletRequest || arg instanceof ServletResponse) {
                continue;
            }
            if (arg instanceof MultipartFile file) {
                safeArgs.add(file.getOriginalFilename() + ":" + file.getSize());
                continue;
            }
            safeArgs.add(arg);
        }
        try {
            return objectMapper.writeValueAsString(safeArgs);
        } catch (Exception ex) {
            return String.valueOf(safeArgs.hashCode());
        }
    }

    private String sha256Hex(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception ex) {
            return Integer.toHexString(text.hashCode());
        }
    }
}
