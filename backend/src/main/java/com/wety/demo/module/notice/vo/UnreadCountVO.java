package com.wety.demo.module.notice.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 未读站内通知数量 VO。
 */
@Schema(name = "UnreadCountVO", description = "未读通知数量")
public class UnreadCountVO {

    @Schema(description = "未读数量")
    private long count;

    public UnreadCountVO() {
    }

    public UnreadCountVO(long count) {
        this.count = count;
    }

    public long getCount() {
        return count;
    }

    public void setCount(long count) {
        this.count = count;
    }
}
