package com.wety.demo.module.auditlog.converter;

import com.wety.demo.common.entity.LoginAuditLogEntity;
import com.wety.demo.module.auditlog.vo.LoginLogExportExcelVO;
import com.wety.demo.module.auditlog.vo.LoginLogInfoVO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

/**
 * 登录审计日志对象转换器（MapStruct 编译期生成）。
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface LoginLogConverter {

    LoginLogConverter INSTANCE = Mappers.getMapper(LoginLogConverter.class);

    /**
     * 登录日志实体转展示 VO。
     *
     * @param entity 登录日志实体
     * @return 展示 VO
     */
    @Mapping(target = "deptName", ignore = true)
    LoginLogInfoVO toInfoVo(LoginAuditLogEntity entity);

    /**
     * 登录日志展示 VO 转 Excel 导出行模型（客户端 IP 自动附带括号内的登录地点）。
     *
     * @param vo 展示 VO
     * @return Excel 导出行模型
     */
    @Mapping(target = "clientIp", expression = "java(LoginLogExportExcelVO.formatClientIpWithLocation(vo))")
    @Mapping(target = "operationTime", source = "operationTime", dateFormat = "yyyy-MM-dd HH:mm:ss")
    @Mapping(target = "logoutTime", source = "logoutTime", dateFormat = "yyyy-MM-dd HH:mm:ss")
    LoginLogExportExcelVO toExportVo(LoginLogInfoVO vo);
}
