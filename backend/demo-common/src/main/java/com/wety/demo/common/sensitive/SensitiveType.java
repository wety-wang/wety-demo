package com.wety.demo.common.sensitive;

/**
 * 响应字段脱敏策略枚举。
 *
 * @author wety
 */
public enum SensitiveType {

    /** 手机号：保留前 3 后 4 位（如 138****1234）。 */
    PHONE,

    /** 电子邮箱：保留首字符与域名（如 w***@163.com）。 */
    EMAIL,

    /** 身份证号：保留前 3 后 4 位。 */
    ID_CARD,

    /** 姓名：保留首字符（2 字保留首字，3 字及以上保留首尾）。 */
    NAME,

    /** 银行卡号：保留前 4 后 4 位。 */
    BANK_CARD,

    /** 固定电话：保留前 4 后 2 位。 */
    FIXED_PHONE,

    /** 密码等高敏凭据：全量掩码。 */
    PASSWORD
}
