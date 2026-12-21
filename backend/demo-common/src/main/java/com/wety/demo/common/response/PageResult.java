package com.wety.demo.common.response;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * 统一分页响应模型，替代 Spring Data {@link Page} 直接作为控制器返回值。
 *
 * <p>JSON 字段与前端分页组件约定保持完全一致：{@code content} 与 {@code pageable}
 * （含 {@code pageSize}、{@code pageNumber}、{@code offset}、{@code totalRow}、
 * {@code totalPages}、{@code numberOfElements}），避免 Spring Data {@code PageImpl} 序列化警告。</p>
 *
 * @param <T> 分页元素类型
 * @author wety
 */
@Schema(description = "统一分页响应结果")
public class PageResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "当前页数据列表")
    private List<T> content;

    @Schema(description = "分页元信息")
    private PageMeta pageable;

    public PageResult() {
        this.content = Collections.emptyList();
        this.pageable = new PageMeta();
    }

    public PageResult(List<T> content, PageMeta pageable) {
        this.content = content != null ? content : Collections.emptyList();
        this.pageable = pageable != null ? pageable : new PageMeta();
    }

    /**
     * 直接由 Spring Data {@link Page} 构建 {@link PageResult}。
     *
     * @param page Spring Data 分页结果
     * @param <T>  元素类型
     * @return 统一分页响应模型
     */
    public static <T> PageResult<T> of(Page<T> page) {
        if (page == null) {
            return new PageResult<>();
        }
        return of(page, page.getContent());
    }

    /**
     * 基于 Spring Data {@link Page} 与元素映射函数构建 {@link PageResult}。
     *
     * @param page   源分页结果
     * @param mapper 元素转换函数
     * @param <S>    源元素类型
     * @param <T>    目标元素类型
     * @return 统一分页响应模型
     */
    public static <S, T> PageResult<T> of(Page<S> page, Function<S, T> mapper) {
        if (page == null) {
            return new PageResult<>();
        }
        List<T> mapped = page.getContent().stream().map(mapper).toList();
        return of(page, mapped);
    }

    /**
     * 复用源分页元信息与转换后的视图列表构建 {@link PageResult}。
     *
     * @param sourcePage 源 Spring Data 分页结果
     * @param content    转换后的 VO 列表
     * @param <T>        目标元素类型
     * @return 统一分页响应模型
     */
    public static <T> PageResult<T> of(Page<?> sourcePage, List<T> content) {
        if (sourcePage == null) {
            return new PageResult<>(content, new PageMeta());
        }
        Pageable sourcePageable = sourcePage.getPageable();
        PageMeta meta = new PageMeta();
        if (sourcePageable != null && sourcePageable.isPaged()) {
            meta.setPageSize(sourcePageable.getPageSize());
            meta.setPageNumber(sourcePageable.getPageNumber());
            meta.setOffset(sourcePageable.getOffset());
        } else {
            int size = content != null ? content.size() : 0;
            meta.setPageSize(size);
            meta.setPageNumber(0);
            meta.setOffset(0L);
        }
        meta.setTotalRow(sourcePage.getTotalElements());
        meta.setTotalPages(sourcePage.getTotalPages());
        meta.setNumberOfElements(content != null ? content.size() : sourcePage.getNumberOfElements());
        return new PageResult<>(content, meta);
    }

    /**
     * 构建空分页结果。
     *
     * @param pageable Spring Data 分页参数
     * @param <T>      元素类型
     * @return 空分页结果
     */
    public static <T> PageResult<T> empty(Pageable pageable) {
        PageMeta meta = new PageMeta();
        if (pageable != null && pageable.isPaged()) {
            meta.setPageSize(pageable.getPageSize());
            meta.setPageNumber(pageable.getPageNumber());
            meta.setOffset(pageable.getOffset());
        }
        meta.setTotalRow(0L);
        meta.setTotalPages(0);
        meta.setNumberOfElements(0);
        return new PageResult<>(Collections.emptyList(), meta);
    }

    public List<T> getContent() {
        return content;
    }

    public void setContent(List<T> content) {
        this.content = content != null ? content : Collections.emptyList();
    }

    public PageMeta getPageable() {
        return pageable;
    }

    public void setPageable(PageMeta pageable) {
        this.pageable = pageable != null ? pageable : new PageMeta();
    }

    /**
     * 便捷读取总记录数（等价于 {@code getPageable().getTotalRow()}，不参与 JSON 序列化）。
     *
     * @return 总记录数
     */
    @JsonIgnore
    public long getTotalElements() {
        return pageable != null ? pageable.getTotalRow() : 0L;
    }

    /**
     * 判断是否还有下一页（供导出等分页遍历场景使用）。
     *
     * @return true 表示存在下一页
     */
    public boolean hasNext() {
        if (pageable == null) {
            return false;
        }
        return pageable.getPageNumber() + 1 < pageable.getTotalPages();
    }

    /**
     * 分页元数据（与前端 {@code pageable} 字段契约对齐）。
     */
    @Schema(description = "分页元数据")
    public static class PageMeta implements Serializable {

        private static final long serialVersionUID = 1L;

        @Schema(description = "每页条数")
        private int pageSize;

        @Schema(description = "当前页索引（从0开始）")
        private int pageNumber;

        @Schema(description = "当前页偏移量")
        private long offset;

        @Schema(description = "总记录数")
        private long totalRow;

        @Schema(description = "总页数")
        private int totalPages;

        @Schema(description = "当前页实际条数")
        private int numberOfElements;

        public int getPageSize() {
            return pageSize;
        }

        public void setPageSize(int pageSize) {
            this.pageSize = pageSize;
        }

        public int getPageNumber() {
            return pageNumber;
        }

        public void setPageNumber(int pageNumber) {
            this.pageNumber = pageNumber;
        }

        public long getOffset() {
            return offset;
        }

        public void setOffset(long offset) {
            this.offset = offset;
        }

        public long getTotalRow() {
            return totalRow;
        }

        public void setTotalRow(long totalRow) {
            this.totalRow = totalRow;
        }

        public int getTotalPages() {
            return totalPages;
        }

        public void setTotalPages(int totalPages) {
            this.totalPages = totalPages;
        }

        public int getNumberOfElements() {
            return numberOfElements;
        }

        public void setNumberOfElements(int numberOfElements) {
            this.numberOfElements = numberOfElements;
        }
    }
}
