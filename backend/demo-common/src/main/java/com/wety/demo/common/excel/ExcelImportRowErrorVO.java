package com.wety.demo.common.excel;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Excel 导入单行校验错误信息。
 */
@Schema(name = "ExcelImportRowErrorVO", description = "Excel导入单行错误")
public class ExcelImportRowErrorVO {

    /** Excel 行号（从第 2 行数据行开始计数）。 */
    @Schema(description = "行号")
    private int rowIndex;

    /** 错误原因。 */
    @Schema(description = "错误原因")
    private String message;

    public ExcelImportRowErrorVO() {
    }

    public ExcelImportRowErrorVO(int rowIndex, String message) {
        this.rowIndex = rowIndex;
        this.message = message;
    }

    public int getRowIndex() {
        return rowIndex;
    }

    public void setRowIndex(int rowIndex) {
        this.rowIndex = rowIndex;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
