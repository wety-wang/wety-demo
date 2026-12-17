package com.wety.demo.module.common.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 无状态图形验证码返回对象。
 *
 * @author wety
 */
@Schema(description = "图形验证码信息")
public class CaptchaVO {

    /** 验证码唯一标识。 */
    @Schema(description = "验证码标识")
    private String captchaKey;

    /** Base64 编码的图片数据（data:image/jpeg;base64,...）。 */
    @Schema(description = "图片 Base64 DataURL")
    private String imageBase64;

    public CaptchaVO() {
    }

    public CaptchaVO(String captchaKey, String imageBase64) {
        this.captchaKey = captchaKey;
        this.imageBase64 = imageBase64;
    }

    public String getCaptchaKey() {
        return captchaKey;
    }

    public void setCaptchaKey(String captchaKey) {
        this.captchaKey = captchaKey;
    }

    public String getImageBase64() {
        return imageBase64;
    }

    public void setImageBase64(String imageBase64) {
        this.imageBase64 = imageBase64;
    }
}
