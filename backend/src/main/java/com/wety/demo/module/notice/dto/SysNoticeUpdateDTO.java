package com.wety.demo.module.notice.dto;

import com.wety.demo.core.validation.NoHtml;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 修改站内通知/公告参数。
 */
@Schema(name = "SysNoticeUpdateDTO", description = "修改站内通知/公告参数")
public class SysNoticeUpdateDTO {

    /** 通知业务编码。 */
    @NotBlank(message = "通知编码不能为空")
    @Size(max = 40, message = "通知编码长度不能超过40")
    @Schema(description = "通知业务编码")
    private String code;

    /** 通知标题。 */
    @NotBlank(message = "通知标题不能为空")
    @Size(max = 200, message = "通知标题长度不能超过200")
    @NoHtml(message = "通知标题不能包含 HTML 标签或脚本")
    @Schema(description = "通知标题")
    private String title;

    /** 通知类型编码（对应数据字典 sys_notice_type，默认 1-系统通知，2-平台公告）。 */
    @NotNull(message = "通知类型不能为空")
    @Min(value = 1, message = "通知类型须为正整数")
    @Max(value = 127, message = "通知类型取值不能超过127")
    @Schema(description = "通知类型编码（对应数据字典 sys_notice_type）")
    private Integer noticeType;

    /** 通知正文。 */
    @NotBlank(message = "通知内容不能为空")
    @Size(max = 10000, message = "通知内容长度不能超过10000")
    @Schema(description = "通知内容")
    private String content;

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

    public Integer getNoticeType() {
        return noticeType;
    }

    public void setNoticeType(Integer noticeType) {
        this.noticeType = noticeType;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
