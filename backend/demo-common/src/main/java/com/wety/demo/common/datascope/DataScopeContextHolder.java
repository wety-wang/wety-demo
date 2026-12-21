package com.wety.demo.common.datascope;

/**
 * 线程级数据权限上下文持有器。
 *
 * <p>供基础仓储层 {@link com.wety.demo.common.jpa.support.BaseRepositoryImpl} 无侵入读取当前线程的数据权限范围，
 * 避免基础设施层反向依赖上层框架线程上下文。</p>
 */
public final class DataScopeContextHolder {

    private static final ThreadLocal<DataScopeContext> CONTEXT = new ThreadLocal<>();

    private DataScopeContextHolder() {
    }

    /**
     * 绑定当前线程的数据权限上下文（传入 {@code null} 时清除）。
     *
     * @param context 数据权限上下文
     */
    public static void set(DataScopeContext context) {
        if (context == null) {
            CONTEXT.remove();
        } else {
            CONTEXT.set(context);
        }
    }

    /**
     * 获取当前线程绑定的数据权限上下文。
     *
     * @return 数据权限上下文，未绑定时返回 {@code null}
     */
    public static DataScopeContext get() {
        return CONTEXT.get();
    }

    /**
     * 清理当前线程的数据权限上下文。
     */
    public static void clear() {
        CONTEXT.remove();
    }
}
