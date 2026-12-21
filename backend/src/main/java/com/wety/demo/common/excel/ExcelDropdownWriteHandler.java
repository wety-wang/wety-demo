package com.wety.demo.common.excel;

import cn.idev.excel.write.handler.SheetWriteHandler;
import cn.idev.excel.write.metadata.holder.WriteSheetHolder;
import cn.idev.excel.write.metadata.holder.WriteWorkbookHolder;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.DataValidationHelper;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.ss.util.CellReference;

import java.util.List;
import java.util.Map;

/**
 * 基于 FastExcel 的单元格下拉数据验证处理器。
 *
 * <p>针对 Excel 显式下拉列表存在 255 字符上限的问题自动降级：
 * 当选项拼接后不超过 250 字符且不含逗号时使用显式列表约束；
 * 否则自动写入隐藏辅助 Sheet（{@code _dropdown_options}）并通过公式引用，避免打开文件报错。</p>
 */
public class ExcelDropdownWriteHandler implements SheetWriteHandler {

    /** 显式列表约束安全字符数上限（低于 Excel 255 字节硬限制以留出余量）。 */
    static final int EXPLICIT_LIST_MAX_LENGTH = 250;

    /** 隐藏选项 Sheet 名称。 */
    static final String HIDDEN_SHEET_NAME = "_dropdown_options";

    private final Map<Integer, DropdownSpec> dropdownMap;

    /**
     * 构造下拉约束处理器。
     *
     * @param dropdownMap 列索引（0-based）与下拉配置映射
     */
    public ExcelDropdownWriteHandler(Map<Integer, DropdownSpec> dropdownMap) {
        this.dropdownMap = dropdownMap != null ? dropdownMap : Map.of();
    }

    @Override
    public void afterSheetCreate(WriteWorkbookHolder writeWorkbookHolder, WriteSheetHolder writeSheetHolder) {
        if (dropdownMap.isEmpty()) {
            return;
        }
        Sheet sheet = writeSheetHolder.getSheet();
        Workbook workbook = writeWorkbookHolder.getWorkbook();
        DataValidationHelper helper = sheet.getDataValidationHelper();

        Sheet hiddenSheet = null;
        int hiddenColumnCursor = 0;

        for (Map.Entry<Integer, DropdownSpec> entry : dropdownMap.entrySet()) {
            int columnIndex = entry.getKey();
            DropdownSpec spec = entry.getValue();
            if (columnIndex < 0 || spec == null || spec.options() == null || spec.options().isEmpty()) {
                continue;
            }
            List<String> validOptions = spec.options().stream()
                    .filter(StringUtils::isNotBlank)
                    .map(String::trim)
                    .distinct()
                    .toList();
            if (validOptions.isEmpty()) {
                continue;
            }

            DataValidationConstraint constraint;
            if (canUseExplicitConstraint(validOptions)) {
                constraint = helper.createExplicitListConstraint(validOptions.toArray(String[]::new));
            } else {
                if (hiddenSheet == null) {
                    hiddenSheet = getOrCreateHiddenSheet(workbook);
                }
                int targetCol = hiddenColumnCursor++;
                String formula = writeOptionsToHiddenColumn(hiddenSheet, targetCol, validOptions);
                constraint = helper.createFormulaListConstraint(formula);
            }

            int firstRow = Math.max(0, spec.firstRow());
            int lastRow = Math.max(firstRow, spec.lastRow());
            CellRangeAddressList rangeList = new CellRangeAddressList(firstRow, lastRow, columnIndex, columnIndex);
            DataValidation validation = helper.createValidation(constraint, rangeList);
            validation.setErrorStyle(DataValidation.ErrorStyle.STOP);
            validation.setShowErrorBox(true);
            validation.setSuppressDropDownArrow(true);
            validation.createErrorBox(
                    StringUtils.defaultIfBlank(spec.promptTitle(), "提示"),
                    StringUtils.defaultIfBlank(spec.promptContent(), "请从下拉列表中选择有效选项")
            );
            sheet.addValidationData(validation);
        }
    }

    private boolean canUseExplicitConstraint(List<String> options) {
        int totalLength = 0;
        for (int i = 0; i < options.size(); i++) {
            String option = options.get(i);
            if (option.contains(",")) {
                return false;
            }
            totalLength += option.length() + (i > 0 ? 1 : 0);
            if (totalLength > EXPLICIT_LIST_MAX_LENGTH) {
                return false;
            }
        }
        return true;
    }

    private Sheet getOrCreateHiddenSheet(Workbook workbook) {
        Sheet existing = workbook.getSheet(HIDDEN_SHEET_NAME);
        if (existing != null) {
            return existing;
        }
        Sheet created = workbook.createSheet(HIDDEN_SHEET_NAME);
        int sheetIdx = workbook.getSheetIndex(created);
        workbook.setSheetHidden(sheetIdx, true);
        return created;
    }

    private String writeOptionsToHiddenColumn(Sheet hiddenSheet, int colIndex, List<String> options) {
        for (int rowIndex = 0; rowIndex < options.size(); rowIndex++) {
            Row row = hiddenSheet.getRow(rowIndex);
            if (row == null) {
                row = hiddenSheet.createRow(rowIndex);
            }
            Cell cell = row.createCell(colIndex);
            cell.setCellValue(options.get(rowIndex));
        }
        String colLetter = CellReference.convertNumToColString(colIndex);
        return HIDDEN_SHEET_NAME + "!$" + colLetter + "$1:$" + colLetter + "$" + options.size();
    }

    /**
     * 单列下拉数据验证配置。
     *
     * @param options       候选选项列表
     * @param firstRow      生效起始行号（0-based）
     * @param lastRow       生效结束行号（0-based）
     * @param promptTitle   错误提示标题
     * @param promptContent 错误提示正文
     */
    public record DropdownSpec(
            List<String> options,
            int firstRow,
            int lastRow,
            String promptTitle,
            String promptContent
    ) {
    }
}
