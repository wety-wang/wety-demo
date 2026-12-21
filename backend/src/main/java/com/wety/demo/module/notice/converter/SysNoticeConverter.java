package com.wety.demo.module.notice.converter;

import com.wety.demo.common.entity.SysNoticeEntity;
import com.wety.demo.module.notice.dto.SysNoticeAddDTO;
import com.wety.demo.module.notice.dto.SysNoticeUpdateDTO;
import com.wety.demo.module.notice.vo.SysNoticeVO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * 站内通知与公告对象转换器（MapStruct 编译期生成）。
 *
 * <p>显式忽略主键、业务编码、状态及审计字段，防止外部入参覆盖受保护的内部状态。</p>
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface SysNoticeConverter {

    SysNoticeConverter INSTANCE = Mappers.getMapper(SysNoticeConverter.class);

    /**
     * 新增 DTO 转为公告实体。
     *
     * @param dto 新增请求参数
     * @return 公告实体
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "publishTime", ignore = true)
    @Mapping(target = "createUser", ignore = true)
    @Mapping(target = "updateUser", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    SysNoticeEntity toEntity(SysNoticeAddDTO dto);

    /**
     * 使用更新 DTO 原地更新已有公告实体。
     *
     * @param dto    修改请求参数
     * @param entity 目标公告实体
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "publishTime", ignore = true)
    @Mapping(target = "createUser", ignore = true)
    @Mapping(target = "updateUser", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    void updateEntity(SysNoticeUpdateDTO dto, @MappingTarget SysNoticeEntity entity);

    /**
     * 公告实体转为展示 VO。
     *
     * @param entity 公告实体
     * @return 公告展示 VO
     */
    @Mapping(target = "read", ignore = true)
    SysNoticeVO toVo(SysNoticeEntity entity);
}
