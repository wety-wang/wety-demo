package com.wety.demo.module.biz.sample.converter;

import com.wety.demo.module.biz.sample.dto.BizSampleAddDTO;
import com.wety.demo.module.biz.sample.vo.BizSampleVO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 业务示例对象映射器（基于 MapStruct 编译期生成实现）。
 */
@Mapper(componentModel = "spring")
public interface BizSampleConverter {

    /**
     * 将新增入参映射为展示模型（忽略服务端生成字段）。
     *
     * @param dto 新增入参
     * @return 业务示例展示模型
     */
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "createUser", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    BizSampleVO toVo(BizSampleAddDTO dto);
}
