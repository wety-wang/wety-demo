package com.wety.demo.common.excel;

import cn.idev.excel.annotation.ExcelProperty;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.sensitive.Sensitive;
import com.wety.demo.common.sensitive.SensitiveType;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link ExcelUtils} 与 {@link ExcelFormulaNeutralizer} 单元测试。
 */
class ExcelUtilsTest {

    @Test
    void writeAndRead_shouldMaskSensitiveFieldsAndNeutralizeFormulas() {
        DemoRow row = new DemoRow();
        row.setName("=cmd|' /C calc'!A0");
        row.setPhone("13800131234");

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ExcelUtils.writeToStream(out, "测试", DemoRow.class, List.of(row));

        List<DemoRow> parsed = ExcelUtils.readFromStream(new ByteArrayInputStream(out.toByteArray()), DemoRow.class, 100);
        assertEquals(1, parsed.size());
        assertEquals("'=cmd|' /C calc'!A0", parsed.get(0).getName());
        assertEquals("138****1234", parsed.get(0).getPhone());
    }

    @Test
    void readExcel_shouldRejectInvalidExtensionAndMaxRows() {
        MockMultipartFile txtFile = new MockMultipartFile(
                "file", "bad.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8));
        CustomException extEx = assertThrows(CustomException.class,
                () -> ExcelUtils.readExcel(txtFile, DemoRow.class, 10));
        assertTrue(extEx.getMessage().contains(".xlsx"));

        DemoRow row1 = new DemoRow();
        row1.setName("Alice");
        DemoRow row2 = new DemoRow();
        row2.setName("Bob");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ExcelUtils.writeToStream(out, "测试", DemoRow.class, List.of(row1, row2));

        CustomException maxEx = assertThrows(CustomException.class,
                () -> ExcelUtils.readFromStream(new ByteArrayInputStream(out.toByteArray()), DemoRow.class, 1));
        assertTrue(maxEx.getMessage().contains("不能超过 1 行"));
    }

    @Test
    void writeToStream_shouldGenerateExplicitAndHiddenSheetDropdownValidations() throws Exception {
        List<String> longOptions = new ArrayList<>();
        for (int i = 1; i <= 30; i++) {
            longOptions.add("dept-engineering-division-" + i);
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ExcelUtils.writeToStream(
                out,
                "模板",
                DropdownDemoRow.class,
                List.of(),
                Map.of(1, longOptions),
                dictType -> "sys_notice_type".equals(dictType) ? List.of("系统通知", "平台公告") : List.of()
        );

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(out.toByteArray()))) {
            Sheet mainSheet = workbook.getSheet("模板");
            assertNotNull(mainSheet);
            List<? extends DataValidation> validations = mainSheet.getDataValidations();
            assertEquals(3, validations.size());

            // 隐藏 Sheet 应已创建并设为隐藏状态（用于承载超过 250 字符的动态选项）
            int hiddenIdx = workbook.getSheetIndex(ExcelDropdownWriteHandler.HIDDEN_SHEET_NAME);
            assertTrue(hiddenIdx >= 0);
            assertTrue(workbook.isSheetHidden(hiddenIdx));

            boolean hasFormulaValidation = validations.stream()
                    .map(DataValidation::getValidationConstraint)
                    .anyMatch(c -> c.getValidationType() == DataValidationConstraint.ValidationType.LIST
                            && c.getFormula1() != null
                            && c.getFormula1().contains(ExcelDropdownWriteHandler.HIDDEN_SHEET_NAME));
            assertTrue(hasFormulaValidation);
        }
    }

    public static class DropdownDemoRow {

        @ExcelProperty("状态")
        @ExcelSelected(source = {"正常", "禁用"})
        private String status;

        @ExcelProperty("部门编码")
        private String deptCode;

        @ExcelProperty("通知类型")
        @ExcelSelected(dictType = "sys_notice_type")
        private String noticeType;

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getDeptCode() {
            return deptCode;
        }

        public void setDeptCode(String deptCode) {
            this.deptCode = deptCode;
        }

        public String getNoticeType() {
            return noticeType;
        }

        public void setNoticeType(String noticeType) {
            this.noticeType = noticeType;
        }
    }

    public static class DemoRow {

        @ExcelProperty("姓名")
        private String name;

        @ExcelProperty("手机号")
        @Sensitive(type = SensitiveType.PHONE)
        private String phone;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }
    }
}
