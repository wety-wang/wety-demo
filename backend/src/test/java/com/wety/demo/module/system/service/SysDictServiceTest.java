package com.wety.demo.module.system.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.SysDictItemEntity;
import com.wety.demo.common.entity.SysDictItemEntityRepository;
import com.wety.demo.common.entity.SysDictTypeEntity;
import com.wety.demo.common.entity.SysDictTypeEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.system.dto.SysDictItemAddDTO;
import com.wety.demo.module.system.dto.SysDictItemPageQueryDTO;
import com.wety.demo.module.system.dto.SysDictItemUpdateDTO;
import com.wety.demo.module.system.dto.SysDictTypeAddDTO;
import com.wety.demo.module.system.dto.SysDictTypePageQueryDTO;
import com.wety.demo.module.system.dto.SysDictTypeUpdateDTO;
import com.wety.demo.module.system.vo.SysDictItemVO;
import com.wety.demo.module.system.vo.SysDictTypeVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.wety.demo.common.response.PageResult;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SysDictService} 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class SysDictServiceTest {

    @Mock
    private SysDictTypeEntityRepository sysDictTypeEntityRepository;

    @Mock
    private SysDictItemEntityRepository sysDictItemEntityRepository;

    @InjectMocks
    private SysDictService sysDictService;

    @BeforeEach
    void setUp() {
        AccountEntity operator = new AccountEntity();
        operator.setCode("acc-admin");
        AppThreadLocal.getInstance().putCurrentAccount(operator);
    }

    @AfterEach
    void tearDown() {
        AppThreadLocal.getInstance().removeBinding();
    }

    @Test
    void listTypePageable_shouldForceDeletedNotAndReturnPage() {
        SysDictTypeEntity entity = buildDictType("dt-1", "sys_common_status", "通用状态");
        when(sysDictTypeEntityRepository.findAll(any(SysDictTypePageQueryDTO.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(Collections.singletonList(entity)));

        SysDictTypePageQueryDTO queryDTO = new SysDictTypePageQueryDTO();
        queryDTO.setPageNumber(1);
        queryDTO.setPageSize(10);
        queryDTO.setDeleted(GlobalConst.YESI);
        queryDTO.setDictType(" sys_common ");

        PageResult<SysDictTypeVO> result = sysDictService.listTypePageable(queryDTO);

        assertEquals(GlobalConst.NOT, queryDTO.getDeleted());
        assertEquals("sys_common", queryDTO.getDictType());
        assertEquals(1, result.getTotalElements());
        assertEquals("sys_common_status", result.getContent().get(0).getDictType());
    }

    @Test
    void listTypePageable_shouldRejectInvalidSortColumn() {
        SysDictTypePageQueryDTO queryDTO = new SysDictTypePageQueryDTO();
        queryDTO.setPageNumber(1);
        queryDTO.setPageSize(10);
        queryDTO.setColumn("invalidColumn");
        queryDTO.setOrder("asc");

        CustomException ex = assertThrows(CustomException.class, () -> sysDictService.listTypePageable(queryDTO));
        assertTrue(ex.getMessage().contains("不支持按字段"));
    }

    @Test
    void addType_shouldSaveNewDictType() {
        when(sysDictTypeEntityRepository.existsByDictTypeAndDeleted("sys_gender", GlobalConst.NOT))
                .thenReturn(false);

        SysDictTypeAddDTO addDTO = new SysDictTypeAddDTO();
        addDTO.setDictType(" sys_gender ");
        addDTO.setDictName(" 性别 ");
        addDTO.setRemark(" 用户性别字典 ");

        sysDictService.addType(addDTO);

        ArgumentCaptor<SysDictTypeEntity> captor = ArgumentCaptor.forClass(SysDictTypeEntity.class);
        verify(sysDictTypeEntityRepository).save(captor.capture());
        SysDictTypeEntity saved = captor.getValue();
        assertNotNull(saved.getCode());
        assertEquals("sys_gender", saved.getDictType());
        assertEquals("性别", saved.getDictName());
        assertEquals(GlobalConst.DATA_STATUS_ENABLE, saved.getStatus());
        assertEquals(GlobalConst.NOT, saved.getDeleted());
        assertEquals("acc-admin", saved.getCreateUser());
    }

    @Test
    void addType_shouldRejectDuplicateDictType() {
        when(sysDictTypeEntityRepository.existsByDictTypeAndDeleted("sys_common_status", GlobalConst.NOT))
                .thenReturn(true);

        SysDictTypeAddDTO addDTO = new SysDictTypeAddDTO();
        addDTO.setDictType("sys_common_status");
        addDTO.setDictName("通用状态");

        CustomException ex = assertThrows(CustomException.class, () -> sysDictService.addType(addDTO));
        assertTrue(ex.getMessage().contains("已存在"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void updateType_shouldCascadeUpdateChildItemsWhenDictTypeChanged() {
        SysDictTypeEntity typeEntity = buildDictType("dt-1", "old_type", "旧名称");
        SysDictItemEntity item1 = buildDictItem("di-1", "old_type", "启用", "1", 1);
        SysDictItemEntity item2 = buildDictItem("di-2", "old_type", "停用", "0", 2);

        when(sysDictTypeEntityRepository.findByCodeAndDeleted("dt-1", GlobalConst.NOT))
                .thenReturn(Optional.of(typeEntity));
        when(sysDictTypeEntityRepository.existsByDictTypeAndDeletedAndCodeNot("new_type", GlobalConst.NOT, "dt-1"))
                .thenReturn(false);
        when(sysDictItemEntityRepository.findAllByDictTypeAndDeleted("old_type", GlobalConst.NOT))
                .thenReturn(Arrays.asList(item1, item2));

        SysDictTypeUpdateDTO updateDTO = new SysDictTypeUpdateDTO();
        updateDTO.setCode("dt-1");
        updateDTO.setDictType("new_type");
        updateDTO.setDictName("新名称");
        updateDTO.setStatus(GlobalConst.DATA_STATUS_ENABLE);

        sysDictService.updateType(updateDTO);

        assertEquals("new_type", item1.getDictType());
        assertEquals("new_type", item2.getDictType());
        ArgumentCaptor<List<SysDictItemEntity>> itemsCaptor = ArgumentCaptor.forClass(List.class);
        verify(sysDictItemEntityRepository).saveAll(itemsCaptor.capture());
        assertEquals(2, itemsCaptor.getValue().size());

        assertEquals("new_type", typeEntity.getDictType());
        assertEquals("新名称", typeEntity.getDictName());
        verify(sysDictTypeEntityRepository).save(typeEntity);
    }

    @Test
    void deleteType_shouldRejectWhenItemsExist() {
        SysDictTypeEntity typeEntity = buildDictType("dt-1", "sys_common_status", "通用状态");
        when(sysDictTypeEntityRepository.findByCodeAndDeleted("dt-1", GlobalConst.NOT))
                .thenReturn(Optional.of(typeEntity));
        when(sysDictItemEntityRepository.existsByDictTypeAndDeleted("sys_common_status", GlobalConst.NOT))
                .thenReturn(true);

        CustomException ex = assertThrows(CustomException.class, () -> sysDictService.deleteType("dt-1"));
        assertTrue(ex.getMessage().contains("存在字典项"));
    }

    @Test
    void deleteType_shouldSoftDeleteWhenNoItemsExist() {
        SysDictTypeEntity typeEntity = buildDictType("dt-1", "sys_temp", "临时字典");
        when(sysDictTypeEntityRepository.findByCodeAndDeleted("dt-1", GlobalConst.NOT))
                .thenReturn(Optional.of(typeEntity));
        when(sysDictItemEntityRepository.existsByDictTypeAndDeleted("sys_temp", GlobalConst.NOT))
                .thenReturn(false);

        sysDictService.deleteType("dt-1");

        assertEquals(GlobalConst.YESI, typeEntity.getDeleted());
        verify(sysDictTypeEntityRepository).save(typeEntity);
    }

    @Test
    void listItemPageable_shouldForceDeletedNotAndReturnPage() {
        SysDictItemEntity item = buildDictItem("di-1", "sys_common_status", "启用", "1", 1);
        when(sysDictItemEntityRepository.findAll(any(SysDictItemPageQueryDTO.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(Collections.singletonList(item)));

        SysDictItemPageQueryDTO queryDTO = new SysDictItemPageQueryDTO();
        queryDTO.setPageNumber(1);
        queryDTO.setPageSize(10);
        queryDTO.setDictType(" sys_common_status ");
        queryDTO.setDeleted(GlobalConst.YESI);

        PageResult<SysDictItemVO> result = sysDictService.listItemPageable(queryDTO);

        assertEquals(GlobalConst.NOT, queryDTO.getDeleted());
        assertEquals(1, result.getTotalElements());
        assertEquals("启用", result.getContent().get(0).getItemLabel());
    }

    @Test
    void addItem_shouldRejectWhenDictTypeNotExists() {
        when(sysDictTypeEntityRepository.existsByDictTypeAndDeleted("missing_type", GlobalConst.NOT))
                .thenReturn(false);

        SysDictItemAddDTO addDTO = new SysDictItemAddDTO();
        addDTO.setDictType("missing_type");
        addDTO.setItemLabel("测试");
        addDTO.setItemValue("1");

        CustomException ex = assertThrows(CustomException.class, () -> sysDictService.addItem(addDTO));
        assertTrue(ex.getMessage().contains("所属字典类型不存在"));
    }

    @Test
    void addItem_shouldRejectDuplicateItemValueInSameType() {
        when(sysDictTypeEntityRepository.existsByDictTypeAndDeleted("sys_common_status", GlobalConst.NOT))
                .thenReturn(true);
        when(sysDictItemEntityRepository.existsByDictTypeAndItemValueAndDeleted(
                "sys_common_status", "1", GlobalConst.NOT)).thenReturn(true);

        SysDictItemAddDTO addDTO = new SysDictItemAddDTO();
        addDTO.setDictType("sys_common_status");
        addDTO.setItemLabel("启用");
        addDTO.setItemValue("1");

        CustomException ex = assertThrows(CustomException.class, () -> sysDictService.addItem(addDTO));
        assertTrue(ex.getMessage().contains("已存在相同的字典项值"));
    }

    @Test
    void addItem_shouldSaveValidItem() {
        when(sysDictTypeEntityRepository.existsByDictTypeAndDeleted("sys_common_status", GlobalConst.NOT))
                .thenReturn(true);
        when(sysDictItemEntityRepository.existsByDictTypeAndItemValueAndDeleted(
                "sys_common_status", "2", GlobalConst.NOT)).thenReturn(false);

        SysDictItemAddDTO addDTO = new SysDictItemAddDTO();
        addDTO.setDictType("sys_common_status");
        addDTO.setItemLabel("待审");
        addDTO.setItemValue("2");
        addDTO.setSortOrder(3);
        addDTO.setTagType("warning");

        sysDictService.addItem(addDTO);

        ArgumentCaptor<SysDictItemEntity> captor = ArgumentCaptor.forClass(SysDictItemEntity.class);
        verify(sysDictItemEntityRepository).save(captor.capture());
        SysDictItemEntity saved = captor.getValue();
        assertEquals("sys_common_status", saved.getDictType());
        assertEquals("待审", saved.getItemLabel());
        assertEquals("2", saved.getItemValue());
        assertEquals(3, saved.getSortOrder());
        assertEquals("warning", saved.getTagType());
        assertEquals(GlobalConst.DATA_STATUS_ENABLE, saved.getStatus());
        assertEquals(GlobalConst.NOT, saved.getDeleted());
    }

    @Test
    void updateItem_shouldRejectDuplicateItemValue() {
        SysDictItemEntity existing = buildDictItem("di-1", "sys_common_status", "启用", "1", 1);
        when(sysDictItemEntityRepository.findByCodeAndDeleted("di-1", GlobalConst.NOT))
                .thenReturn(Optional.of(existing));
        when(sysDictItemEntityRepository.existsByDictTypeAndItemValueAndDeletedAndCodeNot(
                "sys_common_status", "0", GlobalConst.NOT, "di-1")).thenReturn(true);

        SysDictItemUpdateDTO updateDTO = new SysDictItemUpdateDTO();
        updateDTO.setCode("di-1");
        updateDTO.setItemLabel("启用");
        updateDTO.setItemValue("0");

        CustomException ex = assertThrows(CustomException.class, () -> sysDictService.updateItem(updateDTO));
        assertTrue(ex.getMessage().contains("已存在相同的字典项值"));
    }

    @Test
    void deleteItem_shouldSoftDeleteItem() {
        SysDictItemEntity existing = buildDictItem("di-1", "sys_common_status", "启用", "1", 1);
        when(sysDictItemEntityRepository.findByCodeAndDeleted("di-1", GlobalConst.NOT))
                .thenReturn(Optional.of(existing));

        sysDictService.deleteItem("di-1");

        assertEquals(GlobalConst.YESI, existing.getDeleted());
        verify(sysDictItemEntityRepository).save(existing);
    }

    @Test
    void listByType_shouldReturnOrderedEnabledItems() {
        SysDictItemEntity item1 = buildDictItem("di-1", "sys_common_status", "启用", "1", 1);
        SysDictItemEntity item2 = buildDictItem("di-2", "sys_common_status", "停用", "0", 2);
        when(sysDictItemEntityRepository.findAllByDictTypeAndStatusAndDeletedOrderBySortOrderAscIdAsc(
                eq("sys_common_status"), eq(GlobalConst.DATA_STATUS_ENABLE), eq(GlobalConst.NOT)))
                .thenReturn(Arrays.asList(item1, item2));

        List<SysDictItemVO> result = sysDictService.listByType(" sys_common_status ");

        assertEquals(2, result.size());
        assertEquals("启用", result.get(0).getItemLabel());
        assertEquals("1", result.get(0).getItemValue());
        assertEquals("停用", result.get(1).getItemLabel());
    }

    private SysDictTypeEntity buildDictType(String code, String dictType, String dictName) {
        SysDictTypeEntity entity = new SysDictTypeEntity();
        entity.setId(1L);
        entity.setCode(code);
        entity.setDictType(dictType);
        entity.setDictName(dictName);
        entity.setStatus(GlobalConst.DATA_STATUS_ENABLE);
        entity.setDeleted(GlobalConst.NOT);
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        return entity;
    }

    private SysDictItemEntity buildDictItem(String code, String dictType, String label, String value, int sortOrder) {
        SysDictItemEntity entity = new SysDictItemEntity();
        entity.setId(1L);
        entity.setCode(code);
        entity.setDictType(dictType);
        entity.setItemLabel(label);
        entity.setItemValue(value);
        entity.setSortOrder(sortOrder);
        entity.setStatus(GlobalConst.DATA_STATUS_ENABLE);
        entity.setDeleted(GlobalConst.NOT);
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        return entity;
    }
}
