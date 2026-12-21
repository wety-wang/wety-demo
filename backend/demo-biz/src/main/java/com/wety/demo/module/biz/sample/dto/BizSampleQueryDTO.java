package com.wety.demo.module.biz.sample.dto;

import com.wety.demo.common.dto.PageableDTO;
import com.wety.demo.core.validation.NoHtml;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/**
 * 业务示例分页查询入参。
 */
@Schema(description = "业务示例分页查询入参")
public class BizSampleQueryDTO extends PageableDTO {

    /** 标题关键字（模糊查询）。 */
    @Schema(description = "标题关键字", example = "示例")
    @Size(max = 100, message = "关键字长度不能超过100")
    @NoHtml
    private String keyword;

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }
}
