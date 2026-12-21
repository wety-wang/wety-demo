package com.wety.demo.core.aop;

/**
 * 操作审计日志持久化 SPI 接口。
 *
 * <p>由业务审计模块实现并注册为 Spring Bean，框架切面 {@link UserOperationLogAop} 通过该接口异步投递审计记录。</p>
 */
public interface OperationLogWriter {

    /**
     * 异步写入单条操作审计日志。
     *
     * @param record 审计日志记录
     */
    void writeAsync(OperationLogRecord record);
}
