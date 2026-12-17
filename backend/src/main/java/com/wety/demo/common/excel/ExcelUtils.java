package com.wety.demo.common.excel;

import cn.idev.excel.FastExcel;
import cn.idev.excel.context.AnalysisContext;
import cn.idev.excel.event.AnalysisEventListener;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.core.sensitive.Sensitive;
import com.wety.demo.core.sensitive.SensitiveDataMasker;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 基于 FastExcel 的通用 Excel 导入导出工具。
 *
 * <p>内建安全防护：导出时自动执行 {@link Sensitive} 字段脱敏与公式注入中和；
 * 导入时严格校验文件扩展名、空文件与单次最大行数上限。</p>
 *
 * @author wety
 */
public final class ExcelUtils {

    private static final Logger log = LoggerFactory.getLogger(ExcelUtils.class);

    /** 默认单次导入最大行数上限。 */
    public static final int DEFAULT_MAX_IMPORT_ROWS = 5000;

    private ExcelUtils() {
    }

    /**
     * 将数据集合以 {@code .xlsx} 格式流式写入 HTTP 响应。
     *
     * @param response  HTTP 响应
     * @param fileName  下载文件名（不含后缀或含 .xlsx 后缀）
     * @param sheetName 工作表名称
     * @param headClass 表头模型类
     * @param rows      数据列表
     * @param <T>       行模型类型
     */
    public static <T> void exportExcel(
            HttpServletResponse response,
            String fileName,
            String sheetName,
            Class<T> headClass,
            List<T> rows) {
        List<T> safeRows = rows != null ? rows : List.of();
        sanitizeRowsForExport(safeRows);

        String safeBaseName = sanitizeFileName(StringUtils.defaultIfBlank(fileName, "export"));
        if (!safeBaseName.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            safeBaseName = safeBaseName + ".xlsx";
        }
        String encodedFileName = URLEncoder.encode(safeBaseName, StandardCharsets.UTF_8).replace("+", "%20");

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Content-Disposition", "attachment;filename*=UTF-8''" + encodedFileName);

        try {
            writeToStream(response.getOutputStream(), sheetName, headClass, safeRows);
        } catch (IOException ex) {
            log.error("导出 Excel 失败，fileName={}", safeBaseName, ex);
            throw new CustomException("导出 Excel 失败", 500);
        }
    }

    /**
     * 将数据集合写入指定输出流（便于服务端缓存或单元测试）。
     *
     * @param outputStream 输出流
     * @param sheetName    工作表名称
     * @param headClass    表头模型类
     * @param rows         数据列表
     * @param <T>          行模型类型
     */
    public static <T> void writeToStream(
            OutputStream outputStream,
            String sheetName,
            Class<T> headClass,
            List<T> rows) {
        List<T> safeRows = rows != null ? rows : List.of();
        sanitizeRowsForExport(safeRows);
        FastExcel.write(outputStream, headClass)
                .sheet(StringUtils.defaultIfBlank(sheetName, "Sheet1"))
                .doWrite(safeRows);
    }

    /**
     * 解析上传的 Excel 文件为指定模型列表。
     *
     * @param file      上传文件
     * @param headClass 表头模型类
     * @param maxRows   最大允许解析行数
     * @param <T>       行模型类型
     * @return 解析结果列表
     */
    public static <T> List<T> readExcel(MultipartFile file, Class<T> headClass, int maxRows) {
        if (file == null || file.isEmpty()) {
            throw new CustomException("导入文件不能为空", 400);
        }
        String originalName = StringUtils.defaultString(file.getOriginalFilename()).toLowerCase(Locale.ROOT);
        if (!originalName.endsWith(".xlsx") && !originalName.endsWith(".xls")) {
            throw new CustomException("仅支持 .xlsx 或 .xls 格式的 Excel 文件", 400);
        }
        try (InputStream inputStream = file.getInputStream()) {
            return readFromStream(inputStream, headClass, maxRows);
        } catch (CustomException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("解析 Excel 文件失败，filename={}", file.getOriginalFilename(), ex);
            throw new CustomException("Excel 文件解析失败，请检查模板格式", 400);
        }
    }

    /**
     * 从输入流解析 Excel 数据（同步读取并限制最大行数）。
     *
     * @param inputStream 输入流
     * @param headClass   表头模型类
     * @param maxRows     最大允许行数
     * @param <T>         行模型类型
     * @return 行对象列表
     */
    public static <T> List<T> readFromStream(InputStream inputStream, Class<T> headClass, int maxRows) {
        int effectiveMaxRows = maxRows > 0 ? maxRows : DEFAULT_MAX_IMPORT_ROWS;
        List<T> rows = new ArrayList<>();
        FastExcel.read(inputStream, headClass, new AnalysisEventListener<T>() {
            @Override
            public void invoke(T data, AnalysisContext context) {
                if (rows.size() >= effectiveMaxRows) {
                    throw new CustomException("单次导入不能超过 " + effectiveMaxRows + " 行", 400);
                }
                if (data != null) {
                    rows.add(data);
                }
            }

            @Override
            public void doAfterAllAnalysed(AnalysisContext context) {
                // 解析完成，无需额外清理
            }
        }).sheet().doRead();
        return rows;
    }

    private static <T> void sanitizeRowsForExport(List<T> rows) {
        for (T row : rows) {
            if (row == null) {
                continue;
            }
            for (Field field : row.getClass().getDeclaredFields()) {
                if (!String.class.equals(field.getType())) {
                    continue;
                }
                field.setAccessible(true);
                try {
                    String value = (String) field.get(row);
                    if (value == null) {
                        continue;
                    }
                    Sensitive sensitive = field.getAnnotation(Sensitive.class);
                    if (sensitive != null) {
                        value = SensitiveDataMasker.mask(value, sensitive.type());
                    }
                    value = ExcelFormulaNeutralizer.neutralize(value);
                    field.set(row, value);
                } catch (IllegalAccessException ex) {
                    log.debug("处理 Excel 导出字段安全掩码失败，field={}", field.getName(), ex);
                }
            }
        }
    }

    private static String sanitizeFileName(String raw) {
        return raw.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_").trim();
    }
}
