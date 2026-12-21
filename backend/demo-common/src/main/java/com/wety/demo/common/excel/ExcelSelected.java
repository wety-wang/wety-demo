package com.wety.demo.common.excel;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记 Excel 导出模型列需要生成下拉数据验证约束。
 *
 * <p>支持两种来源配置：</p>
 * <ul>
 *     <li>通过 {@link #source()} 声明静态固定选项；</li>
 *     <li>通过 {@link #dictType()} 关联系统数据字典类型（由导出端动态解析启用项）；</li>
 *     <li>也可在调用 {@link ExcelUtils#exportExcel} 时直接传入动态下拉选项列表覆盖。</li>
 * </ul>
 */
@Documented
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ExcelSelected {

    /** 固定下拉选项列表。 */
    String[] source() default {};

    /** 关联的数据字典类型编码（如 {@code sys_notice_type}）。 */
    String dictType() default "";

    /** 下拉生效起始行号（0-based，默认从第 2 行开始跳过表头）。 */
    int firstRow() default 1;

    /** 下拉生效结束行号（0-based，默认覆盖前 2000 行数据）。 */
    int lastRow() default 2000;

    /** 非法输入错误提示标题。 */
    String promptTitle() default "提示";

    /** 非法输入错误提示内容。 */
    String promptContent() default "请从下拉列表中选择有效选项";
}
