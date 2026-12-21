package com.wety.demo.common.sensitive;

/**
 * 请求级响应脱敏控制上下文。
 *
 * <p>用于在已授权的详情回显接口中临时关闭自动脱敏，并在请求结束时由外层过滤器统一清理。</p>
 *
 * @author wety
 */
public final class SensitiveContext {

    private static final ThreadLocal<Boolean> SKIP_MASKING = new ThreadLocal<>();

    private SensitiveContext() {
    }

    /**
     * 设置当前线程是否跳过响应脱敏。
     *
     * @param skip true 表示跳过脱敏返回原文
     */
    public static void setSkipMasking(boolean skip) {
        if (skip) {
            SKIP_MASKING.set(Boolean.TRUE);
        } else {
            SKIP_MASKING.remove();
        }
    }

    /**
     * 当前线程是否跳过脱敏。
     *
     * @return true 表示跳过脱敏
     */
    public static boolean isSkipMasking() {
        return Boolean.TRUE.equals(SKIP_MASKING.get());
    }

    /**
     * 清理当前线程脱敏上下文，防止线程池复用串号。
     */
    public static void clear() {
        SKIP_MASKING.remove();
    }
}
