package com.wety.demo.module.notice.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.wety.demo.common.entity.SysNoticeEntity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Date;

/**
 * 站内通知与公告展示 VO。
 */
@Schema(name = "SysNoticeVO", description = "站内通知与公告信息")
public class SysNoticeVO {

    @Schema(description = "通知业务编码")
    private String code;

    @Schema(description = "通知标题")
    private String title;

    @Schema(description = "通知类型：1-系统通知，2-平台公告")
    private Integer noticeType;

    @Schema(description = "通知内容")
    private String content;

    @Schema(description = "状态：0-草稿，1-已发布，2-已撤回")
    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "发布时间")
    private Date publishTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "更新时间")
    private Date updateTime;

    @Schema(description = "当前用户是否已读（仅个人收件箱接口填充）")
    private Boolean read;

    public SysNoticeVO() {
    }

    public SysNoticeVO(SysNoticeEntity entity) {
        this.code = entity.getCode();
        this.title = entity.getTitle();
        this.noticeType = entity.getNoticeType();
        this.content = entity.getContent();
        this.status = entity.getStatus();
        this.publishTime = entity.getPublishTime();
        this.updateTime = entity.getUpdateTime();
    }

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

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Date getPublishTime() {
        return publishTime;
    }

    public void setPublishTime(Date publishTime) {
        this.publishTime = publishTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    public Boolean getRead() {
        return read;
    }

    public void setRead(Boolean read) {
        this.read = read;
    }
}
