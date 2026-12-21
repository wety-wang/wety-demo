package com.wety.demo.common.excel;

import cn.idev.excel.FastExcel;
import cn.idev.excel.annotation.ExcelIgnore;
import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import cn.idev.excel.context.AnalysisContext;
import cn.idev.excel.event.AnalysisEventListener;
import cn.idev.excel.write.builder.ExcelWriterBuilder;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.sensitive.Sensitive;
import com.wety.demo.common.sensitive.SensitiveDataMasker;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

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
        exportExcel(response, fileName, sheetName, headClass, rows, null, null);
    }

    /**
     * 将数据集合以 {@code .xlsx} 格式流式写入 HTTP 响应，并附加动态下拉约束。
     *
     * @param response         HTTP 响应
     * @param fileName         下载文件名（不含后缀或含 .xlsx 后缀）
     * @param sheetName        工作表名称
     * @param headClass        表头模型类
     * @param rows             数据列表
     * @param dynamicDropdowns 列索引（0-based）对应的动态下拉选项集合
     * @param <T>              行模型类型
     */
    public static <T> void exportExcel(
            HttpServletResponse response,
            String fileName,
            String sheetName,
            Class<T> headClass,
            List<T> rows,
            Map<Integer, List<String>> dynamicDropdowns) {
        exportExcel(response, fileName, sheetName, headClass, rows, dynamicDropdowns, null);
    }

    /**
     * 将数据集合以 {@code .xlsx} 格式流式写入 HTTP 响应，支持注解、字典与动态下拉数据验证。
     *
     * @param response           HTTP 响应
     * @param fileName           下载文件名（不含后缀或含 .xlsx 后缀）
     * @param sheetName          工作表名称
     * @param headClass          表头模型类
     * @param rows               数据列表
     * @param dynamicDropdowns   列索引（0-based）对应的动态下拉选项集合
     * @param dictOptionResolver 按字典类型编码解析下拉选项的函数
     * @param <T>                行模型类型
     */
    public static <T> void exportExcel(
            HttpServletResponse response,
            String fileName,
            String sheetName,
            Class<T> headClass,
            List<T> rows,
            Map<Integer, List<String>> dynamicDropdowns,
            Function<String, List<String>> dictOptionResolver) {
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
            writeToStream(response.getOutputStream(), sheetName, headClass, safeRows, dynamicDropdowns, dictOptionResolver);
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
        writeToStream(outputStream, sheetName, headClass, rows, null, null);
    }

    /**
     * 将数据集合写入指定输出流，支持 {@link ExcelSelected} 与动态下拉验证。
     *
     * @param outputStream       输出流
     * @param sheetName          工作表名称
     * @param headClass          表头模型类
     * @param rows               数据列表
     * @param dynamicDropdowns   列索引（0-based）对应的动态下拉选项集合
     * @param dictOptionResolver 按字典类型编码解析下拉选项的函数
     * @param <T>                行模型类型
     */
    public static <T> void writeToStream(
            OutputStream outputStream,
            String sheetName,
            Class<T> headClass,
            List<T> rows,
            Map<Integer, List<String>> dynamicDropdowns,
            Function<String, List<String>> dictOptionResolver) {
        List<T> safeRows = rows != null ? rows : List.of();
        sanitizeRowsForExport(safeRows);
        Map<Integer, ExcelDropdownWriteHandler.DropdownSpec> dropdownSpecs =
                resolveDropdowns(headClass, dictOptionResolver, dynamicDropdowns);
        ExcelWriterBuilder writerBuilder = FastExcel.write(outputStream, headClass);
        if (!dropdownSpecs.isEmpty()) {
            writerBuilder.registerWriteHandler(new ExcelDropdownWriteHandler(dropdownSpecs));
        }
        writerBuilder.sheet(StringUtils.defaultIfBlank(sheetName, "Sheet1")).doWrite(safeRows);
    }

    /**
     * 解析表头模型上的 {@link ExcelSelected} 注解及调用方传入的动态下拉选项。
     *
     * @param headClass          表头模型类
     * @param dictOptionResolver 数据字典选项解析器
     * @param dynamicDropdowns   列索引对应的动态选项列表
     * @return 列索引（0-based）与下拉约束配置映射
     */
    static Map<Integer, ExcelDropdownWriteHandler.DropdownSpec> resolveDropdowns(
            Class<?> headClass,
            Function<String, List<String>> dictOptionResolver,
            Map<Integer, List<String>> dynamicDropdowns) {
        Map<Integer, ExcelDropdownWriteHandler.DropdownSpec> result = new LinkedHashMap<>();
        if (headClass != null) {
            boolean ignoreUnannotated = headClass.isAnnotationPresent(ExcelIgnoreUnannotated.class);
            int sequentialCol = 0;
            for (Field field : headClass.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.isAnnotationPresent(ExcelIgnore.class)) {
                    continue;
                }
                ExcelProperty excelProp = field.getAnnotation(ExcelProperty.class);
                if (ignoreUnannotated && excelProp == null) {
                    continue;
                }
                int colIndex = (excelProp != null && excelProp.index() >= 0) ? excelProp.index() : sequentialCol;
                sequentialCol = Math.max(sequentialCol + 1, colIndex + 1);

                ExcelSelected selected = field.getAnnotation(ExcelSelected.class);
                if (selected == null) {
                    continue;
                }
                List<String> options = null;
                if (selected.source().length > 0) {
                    options = Arrays.asList(selected.source());
                } else if (StringUtils.isNotBlank(selected.dictType()) && dictOptionResolver != null) {
                    options = dictOptionResolver.apply(selected.dictType().trim());
                }
                if (options != null && !options.isEmpty()) {
                    result.put(colIndex, new ExcelDropdownWriteHandler.DropdownSpec(
                            options,
                            selected.firstRow(),
                            selected.lastRow(),
                            selected.promptTitle(),
                            selected.promptContent()
                    ));
                }
            }
        }
        if (dynamicDropdowns != null && !dynamicDropdowns.isEmpty()) {
            for (Map.Entry<Integer, List<String>> entry : dynamicDropdowns.entrySet()) {
                Integer colIndex = entry.getKey();
                List<String> options = entry.getValue();
                if (colIndex == null || colIndex < 0 || options == null || options.isEmpty()) {
                    continue;
                }
                ExcelDropdownWriteHandler.DropdownSpec existing = result.get(colIndex);
                result.put(colIndex, new ExcelDropdownWriteHandler.DropdownSpec(
                        options,
                        existing != null ? existing.firstRow() : 1,
                        existing != null ? existing.lastRow() : 2000,
                        existing != null ? existing.promptTitle() : "提示",
                        existing != null ? existing.promptContent() : "请从下拉列表中选择有效选项"
                ));
            }
        }
        return result;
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
