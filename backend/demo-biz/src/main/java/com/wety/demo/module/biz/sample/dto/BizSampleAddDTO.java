package com.wety.demo.module.biz.sample.dto;

import com.wety.demo.core.validation.NoHtml;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 业务示例新增入参。
 *
 * <p>演示 Bean Validation 边界校验与 {@link NoHtml} XSS 输入防护。</p>
 */
@Schema(description = "业务示例新增入参")
public class BizSampleAddDTO {

    /** 示例标题。 */
    @Schema(description = "示例标题", example = "示例项目 A")
    @NotBlank(message = "标题不能为空")
    @Size(max = 100, message = "标题长度不能超过100")
    @NoHtml
    private String title;

    /** 联系人手机号。 */
    @Schema(description = "联系人手机号", example = "13800138000")
    @NotBlank(message = "联系人手机号不能为空")
    @Size(max = 20, message = "手机号长度不能超过20")
    @NoHtml
    private String contactPhone;

    /** 备注说明。 */
    @Schema(description = "备注说明", example = "业务模块示例数据")
    @Size(max = 200, message = "备注长度不能超过200")
    @NoHtml
    private String remark;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = contactPhone;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
