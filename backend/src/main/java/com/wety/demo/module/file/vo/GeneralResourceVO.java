package com.wety.demo.module.file.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.wety.demo.common.entity.GeneralResourceEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import org.apache.commons.lang3.StringUtils;

import java.util.Date;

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

    @Schema(description = "存储驱动类型：LOCAL/S3")
    private String storageType;

    @Schema(description = "文件大小（字节）")
    private Long fileSize;

    @Schema(description = "文件MIME类型")
    private String contentType;

    @Schema(description = "文件扩展名")
    private String extension;

    @Schema(description = "上传人业务编码")
    private String createUser;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "上传时间")
    private Date createTime;

    public GeneralResourceVO() {
    }

    public GeneralResourceVO(GeneralResourceEntity entity, String serverHost) {
        this.code = entity.getCode();
        this.name = entity.getName();
        this.uri = entity.getUri();
        this.original = entity.getOriginal();
        String host = StringUtils.removeEnd(StringUtils.defaultString(serverHost), "/");
        this.url = host + StringUtils.defaultString(entity.getUri());
        this.storageType = StringUtils.defaultIfBlank(entity.getStorageType(), "LOCAL");
        this.fileSize = entity.getFileSize();
        this.contentType = entity.getContentType();
        this.extension = entity.getExtension();
        this.createUser = entity.getCreateUser();
        this.createTime = entity.getCreateTime();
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

    public String getStorageType() {
        return storageType;
    }

    public void setStorageType(String storageType) {
        this.storageType = storageType;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public String getExtension() {
        return extension;
    }

    public void setExtension(String extension) {
        this.extension = extension;
    }

    public String getCreateUser() {
        return createUser;
    }

    public void setCreateUser(String createUser) {
        this.createUser = createUser;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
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
