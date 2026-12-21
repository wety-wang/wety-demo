package com.wety.demo.module.biz.sample.vo;

import com.wety.demo.common.sensitive.Sensitive;
import com.wety.demo.common.sensitive.SensitiveType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

/**
 * 业务示例详情返回模型。
 *
 * <p>演示只向前端暴露所需 VO 字段，并通过 {@link Sensitive} 自动脱敏敏感字段。</p>
 */
@Schema(description = "业务示例返回模型")
public class BizSampleVO {

    /** 业务唯一编码。 */
    @Schema(description = "业务唯一编码")
    private String code;

    /** 示例标题。 */
    @Schema(description = "示例标题")
    private String title;

    /** 联系人手机号（响应序列化时自动脱敏为 138****8000）。 */
    @Schema(description = "联系人手机号（脱敏）")
    @Sensitive(type = SensitiveType.PHONE)
    private String contactPhone;

    /** 备注说明。 */
    @Schema(description = "备注说明")
    private String remark;

    /** 创建人业务编码。 */
    @Schema(description = "创建人业务编码")
    private String createUser;

    /** 创建时间。 */
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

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

    public String getCreateUser() {
        return createUser;
    }

    public void setCreateUser(String createUser) {
        this.createUser = createUser;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
