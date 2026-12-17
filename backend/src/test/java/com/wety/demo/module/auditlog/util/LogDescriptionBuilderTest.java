package com.wety.demo.module.auditlog.util;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.UniversalCodeDTO;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.AccountEntityRepository;
import com.wety.demo.common.entity.DeptEntity;
import com.wety.demo.common.entity.DeptEntityRepository;
import com.wety.demo.common.entity.PositionEntity;
import com.wety.demo.common.entity.PositionEntityRepository;
import com.wety.demo.common.entity.RoleEntity;
import com.wety.demo.common.entity.RoleEntityRepository;
import com.wety.demo.common.entity.SysConfigEntity;
import com.wety.demo.common.entity.SysConfigEntityRepository;
import com.wety.demo.common.entity.SysDictItemEntity;
import com.wety.demo.common.entity.SysDictItemEntityRepository;
import com.wety.demo.common.entity.SysDictTypeEntity;
import com.wety.demo.common.entity.SysDictTypeEntityRepository;
import com.wety.demo.module.organization.dto.DeptStatusUpdateDTO;
import com.wety.demo.module.organization.dto.OrgUserResetPasswordDTO;
import com.wety.demo.module.organization.dto.OrgUserStatusUpdateDTO;
import com.wety.demo.module.organization.dto.PositionStatusUpdateDTO;
import com.wety.demo.module.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@link LogDescriptionBuilder} 删除与状态变更描述构建单元测试。
 */
@ExtendWith(MockitoExtension.class)
class LogDescriptionBuilderTest {

    @Mock
    private UserService userService;

    @Mock
    private SysConfigEntityRepository sysConfigEntityRepository;

    @Mock
    private SysDictTypeEntityRepository sysDictTypeEntityRepository;

    @Mock
    private SysDictItemEntityRepository sysDictItemEntityRepository;

    @Mock
    private DeptEntityRepository deptEntityRepository;

    @Mock
    private PositionEntityRepository positionEntityRepository;

    @Mock
    private AccountEntityRepository accountEntityRepository;

    @Mock
    private RoleEntityRepository roleEntityRepository;

    @InjectMocks
    private LogDescriptionBuilder logDescriptionBuilder;

    @Test
    void buildSysConfigDeleteDesc_shouldIncludeNameAndKeyOrFallback() {
        SysConfigEntity entity = new SysConfigEntity();
        entity.setConfigName("站点名称");
        entity.setConfigKey("sys.site.name");
        when(sysConfigEntityRepository.findByCodeAndDeleted("cfg-1", GlobalConst.NOT))
                .thenReturn(Optional.of(entity));
        when(sysConfigEntityRepository.findByCodeAndDeleted("cfg-missing", GlobalConst.NOT))
                .thenReturn(Optional.empty());

        assertEquals("删除系统参数：站点名称（sys.site.name）",
                logDescriptionBuilder.buildSysConfigDeleteDesc(codeDto("cfg-1")));
        assertEquals("删除系统参数：cfg-missing",
                logDescriptionBuilder.buildSysConfigDeleteDesc(codeDto("cfg-missing")));
        assertEquals("删除系统参数：",
                logDescriptionBuilder.buildSysConfigDeleteDesc(null));
        assertEquals("删除系统参数：",
                logDescriptionBuilder.buildSysConfigDeleteDesc(codeDto("   ")));
    }

    @Test
    void buildDictTypeDeleteDesc_shouldIncludeNameAndTypeOrFallback() {
        SysDictTypeEntity entity = new SysDictTypeEntity();
        entity.setDictName("通用状态");
        entity.setDictType("sys_common_status");
        when(sysDictTypeEntityRepository.findByCodeAndDeleted("dt-1", GlobalConst.NOT))
                .thenReturn(Optional.of(entity));
        when(sysDictTypeEntityRepository.findByCodeAndDeleted("dt-missing", GlobalConst.NOT))
                .thenReturn(Optional.empty());

        assertEquals("删除字典类型：通用状态（sys_common_status）",
                logDescriptionBuilder.buildDictTypeDeleteDesc(codeDto("dt-1")));
        assertEquals("删除字典类型：dt-missing",
                logDescriptionBuilder.buildDictTypeDeleteDesc(codeDto("dt-missing")));
        assertEquals("删除字典类型：",
                logDescriptionBuilder.buildDictTypeDeleteDesc(null));
    }

    @Test
    void buildDictItemDeleteDesc_shouldIncludeLabelAndValueOrFallback() {
        SysDictItemEntity entity = new SysDictItemEntity();
        entity.setItemLabel("启用");
        entity.setItemValue("1");
        when(sysDictItemEntityRepository.findByCodeAndDeleted("di-1", GlobalConst.NOT))
                .thenReturn(Optional.of(entity));
        when(sysDictItemEntityRepository.findByCodeAndDeleted("di-missing", GlobalConst.NOT))
                .thenReturn(Optional.empty());

        assertEquals("删除字典项：启用（1）",
                logDescriptionBuilder.buildDictItemDeleteDesc(codeDto("di-1")));
        assertEquals("删除字典项：di-missing",
                logDescriptionBuilder.buildDictItemDeleteDesc(codeDto("di-missing")));
        assertEquals("删除字典项：",
                logDescriptionBuilder.buildDictItemDeleteDesc(null));
    }

    @Test
    void buildDeptDeleteDesc_shouldIncludeNameOrFallback() {
        DeptEntity entity = new DeptEntity();
        entity.setName("研发部");
        when(deptEntityRepository.findByCodeAndDeleted("dept-1", GlobalConst.NOT))
                .thenReturn(Optional.of(entity));
        when(deptEntityRepository.findByCodeAndDeleted("dept-missing", GlobalConst.NOT))
                .thenReturn(Optional.empty());

        assertEquals("删除部门：研发部",
                logDescriptionBuilder.buildDeptDeleteDesc(codeDto("dept-1")));
        assertEquals("删除部门：dept-missing",
                logDescriptionBuilder.buildDeptDeleteDesc(codeDto("dept-missing")));
        assertEquals("删除部门：",
                logDescriptionBuilder.buildDeptDeleteDesc(null));
    }

    @Test
    void buildDeptStatusDesc_shouldIncludeNameAndStatusOrFallback() {
        DeptEntity entity = new DeptEntity();
        entity.setName("研发部");
        when(deptEntityRepository.findByCodeAndDeleted("dept-1", GlobalConst.NOT))
                .thenReturn(Optional.of(entity));
        when(deptEntityRepository.findByCodeAndDeleted("dept-missing", GlobalConst.NOT))
                .thenReturn(Optional.empty());

        DeptStatusUpdateDTO enableDto = new DeptStatusUpdateDTO();
        enableDto.setCode("dept-1");
        enableDto.setStatus(1);
        assertEquals("更新部门状态：研发部 -> 启用",
                logDescriptionBuilder.buildDeptStatusDesc(enableDto));

        DeptStatusUpdateDTO disableMissingDto = new DeptStatusUpdateDTO();
        disableMissingDto.setCode("dept-missing");
        disableMissingDto.setStatus(0);
        assertEquals("更新部门状态：dept-missing -> 停用",
                logDescriptionBuilder.buildDeptStatusDesc(disableMissingDto));

        assertEquals("更新部门状态：",
                logDescriptionBuilder.buildDeptStatusDesc(null));
    }

    @Test
    void buildPositionDeleteDesc_shouldIncludeNameAndPostCodeOrFallback() {
        PositionEntity entity = new PositionEntity();
        entity.setName("架构师");
        entity.setPostCode("ARCH");
        when(positionEntityRepository.findByCodeAndDeleted("pos-1", GlobalConst.NOT))
                .thenReturn(Optional.of(entity));
        when(positionEntityRepository.findByCodeAndDeleted("pos-missing", GlobalConst.NOT))
                .thenReturn(Optional.empty());

        assertEquals("删除岗位：架构师（ARCH）",
                logDescriptionBuilder.buildPositionDeleteDesc(codeDto("pos-1")));
        assertEquals("删除岗位：pos-missing",
                logDescriptionBuilder.buildPositionDeleteDesc(codeDto("pos-missing")));
        assertEquals("删除岗位：",
                logDescriptionBuilder.buildPositionDeleteDesc(null));
    }

    @Test
    void buildPositionStatusDesc_shouldIncludeNameAndStatusOrFallback() {
        PositionEntity entity = new PositionEntity();
        entity.setName("架构师");
        when(positionEntityRepository.findByCodeAndDeleted("pos-1", GlobalConst.NOT))
                .thenReturn(Optional.of(entity));
        when(positionEntityRepository.findByCodeAndDeleted("pos-missing", GlobalConst.NOT))
                .thenReturn(Optional.empty());

        PositionStatusUpdateDTO enableDto = new PositionStatusUpdateDTO();
        enableDto.setCode("pos-1");
        enableDto.setStatus(1);
        assertEquals("更新岗位状态：架构师 -> 启用",
                logDescriptionBuilder.buildPositionStatusDesc(enableDto));

        PositionStatusUpdateDTO disableMissingDto = new PositionStatusUpdateDTO();
        disableMissingDto.setCode("pos-missing");
        disableMissingDto.setStatus(0);
        assertEquals("更新岗位状态：pos-missing -> 停用",
                logDescriptionBuilder.buildPositionStatusDesc(disableMissingDto));

        assertEquals("更新岗位状态：",
                logDescriptionBuilder.buildPositionStatusDesc(null));
    }

    @Test
    void buildOrgUserDeleteDesc_shouldIncludeUserNameAndLoginNameOrFallback() {
        AccountEntity entity = new AccountEntity();
        entity.setUserName("张三");
        entity.setLoginName("zhangsan");
        when(accountEntityRepository.findByCodeAndDeleted("acc-1", GlobalConst.NOT))
                .thenReturn(Optional.of(entity));
        when(accountEntityRepository.findByCodeAndDeleted("acc-missing", GlobalConst.NOT))
                .thenReturn(Optional.empty());

        assertEquals("删除用户：张三（zhangsan）",
                logDescriptionBuilder.buildOrgUserDeleteDesc(codeDto("acc-1")));
        assertEquals("删除用户：acc-missing",
                logDescriptionBuilder.buildOrgUserDeleteDesc(codeDto("acc-missing")));
        assertEquals("删除用户：",
                logDescriptionBuilder.buildOrgUserDeleteDesc(null));
    }

    @Test
    void buildOrgUserStatusDesc_shouldIncludeUserNameAndLoginNameAndStatusOrFallback() {
        AccountEntity entity = new AccountEntity();
        entity.setUserName("张三");
        entity.setLoginName("zhangsan");
        when(accountEntityRepository.findByCodeAndDeleted("acc-1", GlobalConst.NOT))
                .thenReturn(Optional.of(entity));
        when(accountEntityRepository.findByCodeAndDeleted("acc-missing", GlobalConst.NOT))
                .thenReturn(Optional.empty());

        OrgUserStatusUpdateDTO disableDto = new OrgUserStatusUpdateDTO();
        disableDto.setCode("acc-1");
        disableDto.setDisabled(1);
        assertEquals("更新用户状态：张三（zhangsan） -> 禁用",
                logDescriptionBuilder.buildOrgUserStatusDesc(disableDto));

        OrgUserStatusUpdateDTO enableMissingDto = new OrgUserStatusUpdateDTO();
        enableMissingDto.setCode("acc-missing");
        enableMissingDto.setDisabled(0);
        assertEquals("更新用户状态：acc-missing -> 启用",
                logDescriptionBuilder.buildOrgUserStatusDesc(enableMissingDto));

        assertEquals("更新用户状态：",
                logDescriptionBuilder.buildOrgUserStatusDesc(null));
    }

    @Test
    void buildOrgUserResetPasswordDesc_shouldIncludeUserNameAndLoginNameOrFallback() {
        AccountEntity entity = new AccountEntity();
        entity.setUserName("张三");
        entity.setLoginName("zhangsan");
        when(accountEntityRepository.findByCodeAndDeleted("acc-1", GlobalConst.NOT))
                .thenReturn(Optional.of(entity));
        when(accountEntityRepository.findByCodeAndDeleted("acc-missing", GlobalConst.NOT))
                .thenReturn(Optional.empty());

        OrgUserResetPasswordDTO dto = new OrgUserResetPasswordDTO();
        dto.setCode("acc-1");
        assertEquals("重置用户密码：张三（zhangsan）",
                logDescriptionBuilder.buildOrgUserResetPasswordDesc(dto));

        OrgUserResetPasswordDTO missingDto = new OrgUserResetPasswordDTO();
        missingDto.setCode("acc-missing");
        assertEquals("重置用户密码：acc-missing",
                logDescriptionBuilder.buildOrgUserResetPasswordDesc(missingDto));

        assertEquals("重置用户密码：",
                logDescriptionBuilder.buildOrgUserResetPasswordDesc(null));
    }

    @Test
    void buildRoleDeleteDesc_shouldIncludeNameOrFallback() {
        RoleEntity entity = new RoleEntity();
        entity.setName("系统管理员");
        when(roleEntityRepository.findByCodeAndDeleted("role-1", GlobalConst.NOT))
                .thenReturn(Optional.of(entity));
        when(roleEntityRepository.findByCodeAndDeleted("role-missing", GlobalConst.NOT))
                .thenReturn(Optional.empty());

        assertEquals("删除角色：系统管理员",
                logDescriptionBuilder.buildRoleDeleteDesc(codeDto("role-1")));
        assertEquals("删除角色：role-missing",
                logDescriptionBuilder.buildRoleDeleteDesc(codeDto("role-missing")));
        assertEquals("删除角色：",
                logDescriptionBuilder.buildRoleDeleteDesc(null));
    }

    @Test
    void shouldFallbackToCodeWhenRepositoryThrowsOrCodeIsBlank() {
        when(roleEntityRepository.findByCodeAndDeleted("role-err", GlobalConst.NOT))
                .thenThrow(new RuntimeException("DB error"));

        assertEquals("删除角色：role-err",
                logDescriptionBuilder.buildRoleDeleteDesc(codeDto("role-err")));
        assertEquals("删除系统参数：",
                logDescriptionBuilder.buildSysConfigDeleteDesc(codeDto("")));
        verifyNoInteractions(sysConfigEntityRepository);
    }

    private UniversalCodeDTO codeDto(String code) {
        UniversalCodeDTO dto = new UniversalCodeDTO();
        dto.setCode(code);
        return dto;
    }
}
