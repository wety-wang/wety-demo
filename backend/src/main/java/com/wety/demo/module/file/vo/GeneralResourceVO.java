package com.wety.demo.module.file.vo;

import com.wety.demo.common.entity.GeneralResourceEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import org.apache.commons.lang3.StringUtils;

/**
 * @author wety
 */
@Schema(name = "GeneralResourceVO", description = "文件资源VO")
public class GeneralResourceVO {

    @Column(name = "code")
    @Schema(description = "资源code")
    private String code;

    @Column(name = "name")
    @Schema(description = "资源名称(eg:background.png)")
    private String name;

    @Column(name = "uri")
    @Schema(description = "资源访问路径，在前面加上域名就能直接访问的，以/开头")
    private String uri;

    @Column(name = "original")
    @Schema(description = "原始文件名")
    private String original;

    @Schema(description = "资源访问url", example = "https://photo.16pic.com/00/24/45/16pic_2445172_b.jpg")
    private String url;

    public GeneralResourceVO() {
    }

    public GeneralResourceVO(GeneralResourceEntity entity, String serverHost) {
        this.code = entity.getCode();
        this.name = entity.getName();
        this.uri = entity.getUri();
        this.original = entity.getOriginal();
        String host = StringUtils.removeEnd(StringUtils.defaultString(serverHost), "/");
        this.url = host + StringUtils.defaultString(entity.getUri());
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUri() {
        return uri;
    }

    public void setUri(String uri) {
        this.uri = uri;
    }

    public String getOriginal() {
        return original;
    }

    public void setOriginal(String original) {
        this.original = original;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    @Override
    public String toString() {
        return "GeneralResourceVO{"+
                "code='"+code+'\''+
                ", name='"+name+'\''+
                ", uri='"+uri+'\''+
                ", original='"+original+'\''+
                ", url='"+url+'\''+
                '}';
    }
}
