package com.wety.demo.common.excel;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.ArrayList;
import java.util.List;

/**
 * Excel 导入汇总结果 VO。
 */
@Schema(name = "ExcelImportResultVO", description = "Excel导入汇总结果")
public class ExcelImportResultVO {

    /** 总处理行数。 */
    @Schema(description = "总行数")
    private int totalCount;

    /** 成功导入行数。 */
    @Schema(description = "成功行数")
    private int successCount;

    /** 失败行数。 */
    @Schema(description = "失败行数")
    private int failCount;

    /** 失败明细列表。 */
    @Schema(description = "失败明细")
    private List<ExcelImportRowErrorVO> errors = new ArrayList<>();

    public int getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(int totalCount) {
        this.totalCount = totalCount;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public void setSuccessCount(int successCount) {
        this.successCount = successCount;
    }

    public int getFailCount() {
        return failCount;
    }

    public void setFailCount(int failCount) {
        this.failCount = failCount;
    }

    public List<ExcelImportRowErrorVO> getErrors() {
        return errors;
    }

    public void setErrors(List<ExcelImportRowErrorVO> errors) {
        this.errors = errors;
    }
}
