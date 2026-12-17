package com.wety.demo.common.excel;

import cn.idev.excel.annotation.ExcelProperty;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.core.sensitive.Sensitive;
import com.wety.demo.core.sensitive.SensitiveType;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
