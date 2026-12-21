package com.wety.demo.module.organization.converter;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.module.organization.dto.OrgUserAddDTO;
import com.wety.demo.module.organization.vo.OrgUserInfoVO;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * 组织架构用户对象转换器（MapStruct 编译期生成）。
 *
 * <p>显式忽略密码、主键、业务编码、账号类型与审计字段，防止外部入参覆盖敏感或内部控制属性。</p>
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface OrgUserConverter {

    OrgUserConverter INSTANCE = Mappers.getMapper(OrgUserConverter.class);

    /**
     * 新增用户 DTO 转为账号实体（密码须经 SM2 解密与 BCrypt 编码后由服务层显式赋值）。
     *
     * @param dto 新增用户请求参数
     * @return 账号实体
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "type", ignore = true)
    @Mapping(target = "superAdmin", ignore = true)
    @Mapping(target = "createUser", ignore = true)
    @Mapping(target = "deleted", ignore = true)
    @Mapping(target = "createTime", ignore = true)
    @Mapping(target = "updateTime", ignore = true)
    AccountEntity toEntity(OrgUserAddDTO dto);

    /**
     * 账号实体转组织架构用户展示 VO（不映射密码等敏感字段）。
     *
     * @param entity 账号实体
     * @return 用户展示 VO
     */
    @Mapping(target = "primaryDeptName", ignore = true)
    @Mapping(target = "positionCodes", ignore = true)
    @Mapping(target = "positionNames", ignore = true)
    @Mapping(target = "roleCodes", ignore = true)
    @Mapping(target = "roleNames", ignore = true)
    OrgUserInfoVO toInfoVo(AccountEntity entity);

    /**
     * 规范化默认状态值，确保空值回落为未禁用 / 非超管。
     */
    @AfterMapping
    default void applyDefaults(AccountEntity entity, @MappingTarget OrgUserInfoVO vo) {
        if (vo.getDisabled() == null) {
            vo.setDisabled(GlobalConst.NOT);
        }
        if (vo.getSuperAdmin() == null) {
            vo.setSuperAdmin(GlobalConst.NOT);
        }
    }
}
