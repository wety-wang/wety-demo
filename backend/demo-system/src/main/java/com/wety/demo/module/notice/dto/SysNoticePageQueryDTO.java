package com.wety.demo.module.notice.dto;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.PageableDTO;
import com.wety.demo.common.jpa.CriteriaExpression;
import com.wety.demo.common.jpa.CriteriaQueryObject;
import com.wety.demo.common.jpa.ExpressionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * 站内通知分页查询参数。
 */
@Schema(name = "SysNoticePageQueryDTO", description = "站内通知分页查询参数")
public class SysNoticePageQueryDTO extends PageableDTO implements CriteriaQueryObject {

    /** 标题模糊搜索。 */
    @Size(max = 200, message = "标题长度不能超过200")
    @CriteriaExpression(expressionType = ExpressionType.LIKE)
    @Schema(description = "通知标题模糊搜索")
    private String title;

    /** 类型筛选：1-通知，2-公告。 */
    @Min(value = 1, message = "通知类型只能为1或2")
    @Max(value = 2, message = "通知类型只能为1或2")
    @CriteriaExpression(expressionType = ExpressionType.EQUAL)
    @Schema(description = "通知类型")
    private Integer noticeType;

    /** 状态筛选：0-草稿，1-已发布，2-已撤回。 */
    @Min(value = 0, message = "通知状态只能为0、1或2")
    @Max(value = 2, message = "通知状态只能为0、1或2")
    @CriteriaExpression(expressionType = ExpressionType.EQUAL)
    @Schema(description = "状态：0-草稿，1-已发布，2-已撤回")
    private Integer status;

    /** 软删除过滤条件。 */
    @CriteriaExpression(expressionType = ExpressionType.EQUAL)
    @Schema(hidden = true)
    private Integer deleted = GlobalConst.NOT;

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

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }
}
