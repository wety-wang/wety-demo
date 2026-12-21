package com.wety.demo.module.common.vo;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * SM2 公钥下发返回对象。
 *
 * @author wety
 */
@Schema(description = "SM2 公钥信息")
public class PublicKeyVO {

    /** SM2 公钥（非压缩点，04 前缀十六进制）。 */
    @Schema(description = "SM2 公钥")
    private String publicKey;

    public PublicKeyVO() {
    }

    public PublicKeyVO(String publicKey) {
        this.publicKey = publicKey;
    }

    public String getPublicKey() {
        return publicKey;
    }

    public void setPublicKey(String publicKey) {
        this.publicKey = publicKey;
    }
}
