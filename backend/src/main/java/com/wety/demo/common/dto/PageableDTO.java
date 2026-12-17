package com.wety.demo.common.dto;

import com.wety.demo.common.exception.CustomException;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 接受分页参数的 DTO，具体业务 DTO 可以继承该类，不必重复声明分页参数。
 *
 * <p>内建页码范围校验（{@code pageNumber >= 1}、{@code 1 <= pageSize <= 200}）
 * 以及排序字段安全校验，防止超大分页 DoS 与非法字段排序注入。</p>
 *
 * @author wety
 */
public class PageableDTO {

    /** 单页最大允许条数。 */
    public static final int MAX_PAGE_SIZE = 200;

    private static final String MISSING_PAGE_NUMBER_MESSAGE = "缺少参数[pageNumber]";
    private static final String MISSING_PAGE_SIZE_MESSAGE = "缺少参数[pageSize]";

    /** 安全排序字段名正则：字母开头，仅允许字母、数字、下划线，最长 64 字符。 */
    private static final Pattern SAFE_COLUMN_PATTERN = Pattern.compile("^[a-zA-Z][a-zA-Z0-9_]{0,63}$");

    /** 禁止排序的敏感字段集合（小写匹配）。 */
    private static final Set<String> FORBIDDEN_SORT_COLUMNS = Set.of("password", "salt", "token", "secret");

    @Min(value = 1, message = "每页条数[pageSize]不能小于1")
    @Max(value = MAX_PAGE_SIZE, message = "每页条数[pageSize]不能超过200")
    @Schema(description = "每页多少条", requiredMode = Schema.RequiredMode.REQUIRED, example = "10")
    private Integer pageSize;

    @Min(value = 1, message = "页码[pageNumber]不能小于1")
    @Schema(description = "查询第几页，从1开始", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    private Integer pageNumber;

    @Schema(description = "排序字段", example = "createTime")
    private String column;

    @Schema(description = "排序方式", example = "desc")
    private String order;

    public PageableDTO() {
    }

    public PageableDTO(PageableDTO dto) {
        this.pageSize = dto.getPageSize();
        this.pageNumber = dto.getPageNumber();
        this.column = dto.getColumn();
        this.order = dto.getOrder();
    }

    /**
     * 每页多少条。
     *
     * @return 每页条数
     */
    @Schema(hidden = true)
    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }

    /**
     * 请求页码数（从 1 开始）。
     *
     * @return 页码
     */
    @Schema(hidden = true)
    public Integer getPageNumber() {
        return pageNumber;
    }

    /**
     * 实际页码数（从 0 开始，供 Spring Data Pageable 使用）。
     *
     * @return 从 0 开始的页码
     */
    @Schema(hidden = true)
    public Integer getRealPageNumber() {
        validatePagination();
        return pageNumber - 1;
    }

    public void setPageNumber(Integer pageNumber) {
        this.pageNumber = pageNumber;
    }

    public String getColumn() {
        return column;
    }

    public void setColumn(String column) {
        this.column = column;
    }

    public String getOrder() {
        return order;
    }

    public void setOrder(String order) {
        this.order = order;
    }

    @Schema(hidden = true)
    public Pageable getPageable() {
        return getPageable((Sort.Order) null);
    }

    /**
     * 如果没有设置排序，则使用默认排序字段和排序方式。
     *
     * @param defaultOrders 默认排序
     * @return 分页对象
     */
    @Schema(hidden = true)
    public Pageable getPageableWithDefault(Sort.Order... defaultOrders) {
        return getPageableWithDefault(null, defaultOrders);
    }

    /**
     * 如果没有设置排序，则使用默认排序字段和排序方式，并对客户端传入的排序字段执行白名单校验。
     *
     * @param allowedColumns 允许排序的字段白名单（为 null 时执行基础安全正则校验）
     * @param defaultOrders  默认排序
     * @return 分页对象
     */
    @Schema(hidden = true)
    public Pageable getPageableWithDefault(Set<String> allowedColumns, Sort.Order... defaultOrders) {
        validatePagination();
        List<Sort.Order> orderList = new ArrayList<>();
        if (StringUtils.isNotBlank(column) && StringUtils.isNotBlank(order)) {
            String safeColumn = validateSortColumn(column, allowedColumns);
            orderList.add(new Sort.Order(parseSortDirection(order), safeColumn));
        } else {
            if (StringUtils.isNotBlank(column)) {
                validateSortColumn(column, allowedColumns);
            }
            if (defaultOrders != null) {
                for (Sort.Order sortOrder : defaultOrders) {
                    if (sortOrder != null) {
                        orderList.add(sortOrder);
                    }
                }
            }
        }
        return buildPageRequest(orderList);
    }

    /**
     * 构建分页请求（示例：{@code queryDTO.getPageable(new Sort.Order(Direction.DESC, "id"))}）。
     *
     * @param orders 追加排序条件
     * @return 分页对象
     */
    @Schema(hidden = true)
    public Pageable getPageable(Sort.Order... orders) {
        return getPageable(null, orders);
    }

    /**
     * 构建分页请求，并对客户端传入的排序字段执行白名单校验。
     *
     * @param allowedColumns 允许排序的字段白名单（为 null 时执行基础安全正则校验）
     * @param orders         追加排序条件
     * @return 分页对象
     */
    @Schema(hidden = true)
    public Pageable getPageable(Set<String> allowedColumns, Sort.Order... orders) {
        validatePagination();
        List<Sort.Order> orderList = new ArrayList<>();
        if (StringUtils.isNotBlank(column) && StringUtils.isNotBlank(order)) {
            String safeColumn = validateSortColumn(column, allowedColumns);
            orderList.add(new Sort.Order(parseSortDirection(order), safeColumn));
        } else if (StringUtils.isNotBlank(column)) {
            validateSortColumn(column, allowedColumns);
        }
        if (orders != null) {
            for (Sort.Order sortOrder : orders) {
                if (sortOrder != null) {
                    orderList.add(sortOrder);
                }
            }
        }
        return buildPageRequest(orderList);
    }

    private void validatePagination() {
        if (null == pageNumber) {
            throw new CustomException(MISSING_PAGE_NUMBER_MESSAGE, 400);
        }
        if (pageNumber < 1) {
            throw new CustomException("页码[pageNumber]不能小于1", 400);
        }
        if (null == pageSize) {
            throw new CustomException(MISSING_PAGE_SIZE_MESSAGE, 400);
        }
        if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new CustomException("每页条数[pageSize]必须在1到" + MAX_PAGE_SIZE + "之间", 400);
        }
    }

    private String validateSortColumn(String rawColumn, Set<String> allowedColumns) {
        String trimmed = rawColumn.trim();
        if (!SAFE_COLUMN_PATTERN.matcher(trimmed).matches()) {
            throw new CustomException("非法的排序字段: " + trimmed, 400);
        }
        if (FORBIDDEN_SORT_COLUMNS.contains(trimmed.toLowerCase(Locale.ROOT))) {
            throw new CustomException("禁止按敏感字段排序", 400);
        }
        if (allowedColumns != null && !allowedColumns.contains(trimmed)) {
            throw new CustomException("不支持按字段[" + trimmed + "]排序", 400);
        }
        return trimmed;
    }

    private Sort.Direction parseSortDirection(String rawOrder) {
        return Sort.Direction.fromOptionalString(rawOrder.trim())
                .orElseThrow(() -> new CustomException("非法的排序方式[order]，仅支持 asc 或 desc", 400));
    }

    private Pageable buildPageRequest(List<Sort.Order> orderList) {
        int realPageNumber = pageNumber - 1;
        if (!CollectionUtils.isEmpty(orderList)) {
            return PageRequest.of(realPageNumber, pageSize, Sort.by(orderList));
        }
        return PageRequest.of(realPageNumber, pageSize);
    }

    @Override
    public String toString() {
        return "PageableDTO{" + "pageSize=" + pageSize + ", pageNumber=" + pageNumber + '}';
    }
}
