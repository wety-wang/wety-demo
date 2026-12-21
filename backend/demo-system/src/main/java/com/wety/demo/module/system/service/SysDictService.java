package com.wety.demo.module.system.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.SysDictItemEntity;
import com.wety.demo.common.entity.SysDictItemEntityRepository;
import com.wety.demo.common.entity.SysDictTypeEntity;
import com.wety.demo.common.entity.SysDictTypeEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.response.PageResult;
import com.wety.demo.common.util.UUIDGenerator;
import com.wety.demo.core.config.CacheConfiguration;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.system.dto.SysDictItemAddDTO;
import com.wety.demo.module.system.dto.SysDictItemPageQueryDTO;
import com.wety.demo.module.system.dto.SysDictItemUpdateDTO;
import com.wety.demo.module.system.dto.SysDictTypeAddDTO;
import com.wety.demo.module.system.dto.SysDictTypePageQueryDTO;
import com.wety.demo.module.system.dto.SysDictTypeUpdateDTO;
import com.wety.demo.module.system.vo.SysDictItemVO;
import com.wety.demo.module.system.vo.SysDictTypeVO;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 数据字典管理服务。
 *
 * <p>负责数据字典类型与字典项的 CRUD、关联级联更新、防误删校验及字典缓存管理。</p>
 */
@Service
@Transactional(readOnly = true)
public class SysDictService {

    private static final Logger log = LoggerFactory.getLogger(SysDictService.class);

    /** 启用状态。 */
    private static final Integer STATUS_ENABLE = GlobalConst.DATA_STATUS_ENABLE;

    /** 停用状态。 */
    private static final Integer STATUS_DISABLE = GlobalConst.DATA_STATUS_DISABLE;

    /** 字典类型分页查询允许排序的字段白名单。 */
    private static final Set<String> ALLOWED_TYPE_SORT_COLUMNS = Set.of(
            "id", "dictType", "dictName", "status", "createTime", "updateTime"
    );

    /** 字典项分页查询允许排序的字段白名单。 */
    private static final Set<String> ALLOWED_ITEM_SORT_COLUMNS = Set.of(
            "id", "dictType", "itemLabel", "itemValue", "sortOrder", "status", "createTime", "updateTime"
    );

    @Resource
    private SysDictTypeEntityRepository sysDictTypeEntityRepository;

    @Resource
    private SysDictItemEntityRepository sysDictItemEntityRepository;

    /**
     * 分页查询数据字典类型。
     *
     * @param queryDTO 查询参数
     * @return 字典类型分页结果
     */
    public PageResult<SysDictTypeVO> listTypePageable(SysDictTypePageQueryDTO queryDTO) {
        queryDTO.setDictType(StringUtils.trimToNull(queryDTO.getDictType()));
        queryDTO.setDictName(StringUtils.trimToNull(queryDTO.getDictName()));
        // 强制过滤软删除数据，防止外部传入篡改
        queryDTO.setDeleted(GlobalConst.NOT);
        Pageable pageable = queryDTO.getPageableWithDefault(
                ALLOWED_TYPE_SORT_COLUMNS,
                new Sort.Order(Sort.Direction.DESC, GlobalConst.SORT_CREATE_TIME),
                new Sort.Order(Sort.Direction.DESC, "id")
        );
        return PageResult.of(sysDictTypeEntityRepository.findAll(queryDTO, pageable), SysDictTypeVO::new);
    }

    /**
     * 新增数据字典类型。
     *
     * @param addDTO 新增字典类型参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void addType(SysDictTypeAddDTO addDTO) {
        if (addDTO == null || StringUtils.isBlank(addDTO.getDictType())) {
            throw new CustomException("字典类型编码不能为空");
        }
        if (StringUtils.isBlank(addDTO.getDictName())) {
            throw new CustomException("字典类型名称不能为空");
        }
        String dictType = addDTO.getDictType().trim();
        String dictName = addDTO.getDictName().trim();
        validateLength(dictType, 64, "字典类型编码长度不能超过64");
        validateLength(dictName, 100, "字典类型名称长度不能超过100");

        if (sysDictTypeEntityRepository.existsByDictTypeAndDeleted(dictType, GlobalConst.NOT)) {
            throw new CustomException("字典类型编码已存在");
        }

        Integer status = normalizeStatus(addDTO.getStatus(), STATUS_ENABLE);
        String currentUserCode = getCurrentAccountCode();
        LocalDateTime now = LocalDateTime.now();

        SysDictTypeEntity entity = new SysDictTypeEntity();
        entity.setCode(UUIDGenerator.generatorUUID());
        entity.setDictType(dictType);
        entity.setDictName(dictName);
        entity.setStatus(status);
        entity.setRemark(StringUtils.trimToNull(addDTO.getRemark()));
        entity.setCreateUser(currentUserCode);
        entity.setUpdateUser(currentUserCode);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        entity.setDeleted(GlobalConst.NOT);

        sysDictTypeEntityRepository.save(entity);
        log.info("新增字典类型成功，code: {}, dictType: {}, dictName: {}", entity.getCode(), dictType, dictName);
    }

    /**
     * 修改数据字典类型；若 {@code dictType} 变更，同步级联更新子字典项并清理字典缓存。
     *
     * @param updateDTO 修改字典类型参数
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = CacheConfiguration.CACHE_SYS_DICT, allEntries = true)
    public void updateType(SysDictTypeUpdateDTO updateDTO) {
        if (updateDTO == null || StringUtils.isBlank(updateDTO.getCode())) {
            throw new CustomException("字典类型业务编码不能为空");
        }
        if (StringUtils.isBlank(updateDTO.getDictType())) {
            throw new CustomException("字典类型编码不能为空");
        }
        if (StringUtils.isBlank(updateDTO.getDictName())) {
            throw new CustomException("字典类型名称不能为空");
        }
        String code = updateDTO.getCode().trim();
        String newDictType = updateDTO.getDictType().trim();
        String dictName = updateDTO.getDictName().trim();
        validateLength(newDictType, 64, "字典类型编码长度不能超过64");
        validateLength(dictName, 100, "字典类型名称长度不能超过100");

        SysDictTypeEntity entity = getUndeletedDictType(code);
        if (sysDictTypeEntityRepository.existsByDictTypeAndDeletedAndCodeNot(newDictType, GlobalConst.NOT, code)) {
            throw new CustomException("字典类型编码已存在");
        }

        String oldDictType = entity.getDictType();
        String currentUserCode = getCurrentAccountCode();
        LocalDateTime now = LocalDateTime.now();

        // 若字典类型编码发生变化，需同步更新关联的未删除字典项，保证引用一致
        if (!Objects.equals(oldDictType, newDictType)) {
            List<SysDictItemEntity> childItems = sysDictItemEntityRepository
                    .findAllByDictTypeAndDeleted(oldDictType, GlobalConst.NOT);
            if (!CollectionUtils.isEmpty(childItems)) {
                for (SysDictItemEntity item : childItems) {
                    item.setDictType(newDictType);
                    item.setUpdateUser(currentUserCode);
                    item.setUpdateTime(now);
                }
                sysDictItemEntityRepository.saveAll(childItems);
            }
        }

        entity.setDictType(newDictType);
        entity.setDictName(dictName);
        if (updateDTO.getStatus() != null) {
            entity.setStatus(normalizeStatus(updateDTO.getStatus(), entity.getStatus()));
        }
        entity.setRemark(StringUtils.trimToNull(updateDTO.getRemark()));
        entity.setUpdateUser(currentUserCode);
        entity.setUpdateTime(now);

        sysDictTypeEntityRepository.save(entity);
        log.info("修改字典类型成功，code: {}, oldDictType: {}, newDictType: {}", code, oldDictType, newDictType);
    }

    /**
     * 软删除数据字典类型；存在未删除字典项时拒绝删除。
     *
     * @param code 字典类型业务编码
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = CacheConfiguration.CACHE_SYS_DICT, allEntries = true)
    public void deleteType(String code) {
        if (StringUtils.isBlank(code)) {
            throw new CustomException("字典类型业务编码不能为空");
        }
        SysDictTypeEntity entity = getUndeletedDictType(code.trim());
        if (sysDictItemEntityRepository.existsByDictTypeAndDeleted(entity.getDictType(), GlobalConst.NOT)) {
            throw new CustomException("该字典类型下存在字典项，无法删除");
        }

        entity.setDeleted(GlobalConst.YESI);
        entity.setUpdateUser(getCurrentAccountCode());
        entity.setUpdateTime(LocalDateTime.now());
        sysDictTypeEntityRepository.save(entity);
        log.info("删除字典类型成功，code: {}, dictType: {}", entity.getCode(), entity.getDictType());
    }

    /**
     * 分页查询数据字典项。
     *
     * @param queryDTO 查询参数
     * @return 字典项分页结果
     */
    public PageResult<SysDictItemVO> listItemPageable(SysDictItemPageQueryDTO queryDTO) {
        queryDTO.setDictType(StringUtils.trimToNull(queryDTO.getDictType()));
        queryDTO.setItemLabel(StringUtils.trimToNull(queryDTO.getItemLabel()));
        queryDTO.setItemValue(StringUtils.trimToNull(queryDTO.getItemValue()));
        queryDTO.setDeleted(GlobalConst.NOT);
        Pageable pageable = queryDTO.getPageableWithDefault(
                ALLOWED_ITEM_SORT_COLUMNS,
                new Sort.Order(Sort.Direction.ASC, "sortOrder"),
                new Sort.Order(Sort.Direction.ASC, "id")
        );
        return PageResult.of(sysDictItemEntityRepository.findAll(queryDTO, pageable), SysDictItemVO::new);
    }

    /**
     * 新增数据字典项。
     *
     * @param addDTO 新增字典项参数
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = CacheConfiguration.CACHE_SYS_DICT, allEntries = true)
    public void addItem(SysDictItemAddDTO addDTO) {
        if (addDTO == null || StringUtils.isBlank(addDTO.getDictType())) {
            throw new CustomException("字典类型编码不能为空");
        }
        if (StringUtils.isBlank(addDTO.getItemLabel())) {
            throw new CustomException("字典项标签不能为空");
        }
        if (StringUtils.isBlank(addDTO.getItemValue())) {
            throw new CustomException("字典项值不能为空");
        }
        String dictType = addDTO.getDictType().trim();
        String itemLabel = addDTO.getItemLabel().trim();
        String itemValue = addDTO.getItemValue().trim();
        validateLength(dictType, 64, "字典类型编码长度不能超过64");
        validateLength(itemLabel, 100, "字典项标签长度不能超过100");
        validateLength(itemValue, 100, "字典项值长度不能超过100");

        if (!sysDictTypeEntityRepository.existsByDictTypeAndDeleted(dictType, GlobalConst.NOT)) {
            throw new CustomException("所属字典类型不存在或已删除");
        }
        if (sysDictItemEntityRepository.existsByDictTypeAndItemValueAndDeleted(dictType, itemValue, GlobalConst.NOT)) {
            throw new CustomException("同字典类型下已存在相同的字典项值");
        }

        Integer status = normalizeStatus(addDTO.getStatus(), STATUS_ENABLE);
        String currentUserCode = getCurrentAccountCode();
        LocalDateTime now = LocalDateTime.now();

        SysDictItemEntity entity = new SysDictItemEntity();
        entity.setCode(UUIDGenerator.generatorUUID());
        entity.setDictType(dictType);
        entity.setItemLabel(itemLabel);
        entity.setItemValue(itemValue);
        entity.setSortOrder(addDTO.getSortOrder() == null ? 0 : addDTO.getSortOrder());
        entity.setStatus(status);
        entity.setTagType(StringUtils.trimToNull(addDTO.getTagType()));
        entity.setRemark(StringUtils.trimToNull(addDTO.getRemark()));
        entity.setCreateUser(currentUserCode);
        entity.setUpdateUser(currentUserCode);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        entity.setDeleted(GlobalConst.NOT);

        sysDictItemEntityRepository.save(entity);
        log.info("新增字典项成功，code: {}, dictType: {}, itemValue: {}", entity.getCode(), dictType, itemValue);
    }

    /**
     * 修改数据字典项。
     *
     * @param updateDTO 修改字典项参数
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = CacheConfiguration.CACHE_SYS_DICT, allEntries = true)
    public void updateItem(SysDictItemUpdateDTO updateDTO) {
        if (updateDTO == null || StringUtils.isBlank(updateDTO.getCode())) {
            throw new CustomException("字典项业务编码不能为空");
        }
        if (StringUtils.isBlank(updateDTO.getItemLabel())) {
            throw new CustomException("字典项标签不能为空");
        }
        if (StringUtils.isBlank(updateDTO.getItemValue())) {
            throw new CustomException("字典项值不能为空");
        }
        String code = updateDTO.getCode().trim();
        String itemLabel = updateDTO.getItemLabel().trim();
        String itemValue = updateDTO.getItemValue().trim();
        validateLength(itemLabel, 100, "字典项标签长度不能超过100");
        validateLength(itemValue, 100, "字典项值长度不能超过100");

        SysDictItemEntity entity = getUndeletedDictItem(code);
        String targetDictType = StringUtils.isNotBlank(updateDTO.getDictType())
                ? updateDTO.getDictType().trim()
                : entity.getDictType();
        validateLength(targetDictType, 64, "字典类型编码长度不能超过64");

        if (!Objects.equals(targetDictType, entity.getDictType())
                && !sysDictTypeEntityRepository.existsByDictTypeAndDeleted(targetDictType, GlobalConst.NOT)) {
            throw new CustomException("所属字典类型不存在或已删除");
        }
        if (sysDictItemEntityRepository.existsByDictTypeAndItemValueAndDeletedAndCodeNot(
                targetDictType, itemValue, GlobalConst.NOT, code)) {
            throw new CustomException("同字典类型下已存在相同的字典项值");
        }

        entity.setDictType(targetDictType);
        entity.setItemLabel(itemLabel);
        entity.setItemValue(itemValue);
        if (updateDTO.getSortOrder() != null) {
            entity.setSortOrder(updateDTO.getSortOrder());
        }
        if (updateDTO.getStatus() != null) {
            entity.setStatus(normalizeStatus(updateDTO.getStatus(), entity.getStatus()));
        }
        entity.setTagType(StringUtils.trimToNull(updateDTO.getTagType()));
        entity.setRemark(StringUtils.trimToNull(updateDTO.getRemark()));
        entity.setUpdateUser(getCurrentAccountCode());
        entity.setUpdateTime(LocalDateTime.now());

        sysDictItemEntityRepository.save(entity);
        log.info("修改字典项成功，code: {}, dictType: {}, itemValue: {}", code, targetDictType, itemValue);
    }

    /**
     * 软删除数据字典项。
     *
     * @param code 字典项业务编码
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = CacheConfiguration.CACHE_SYS_DICT, allEntries = true)
    public void deleteItem(String code) {
        if (StringUtils.isBlank(code)) {
            throw new CustomException("字典项业务编码不能为空");
        }
        SysDictItemEntity entity = getUndeletedDictItem(code.trim());
        entity.setDeleted(GlobalConst.YESI);
        entity.setUpdateUser(getCurrentAccountCode());
        entity.setUpdateTime(LocalDateTime.now());

        sysDictItemEntityRepository.save(entity);
        log.info("删除字典项成功，code: {}, dictType: {}", entity.getCode(), entity.getDictType());
    }

    /**
     * 按字典类型查询全部启用且未删除的字典项（按 sortOrder ASC, id ASC 排序并启用缓存）。
     *
     * @param dictType 字典类型编码
     * @return 启用字典项列表
     */
    @Cacheable(cacheNames = CacheConfiguration.CACHE_SYS_DICT, key = "#dictType")
    public List<SysDictItemVO> listByType(String dictType) {
        if (StringUtils.isBlank(dictType)) {
            throw new CustomException("字典类型编码不能为空");
        }
        List<SysDictItemEntity> items = sysDictItemEntityRepository
                .findAllByDictTypeAndStatusAndDeletedOrderBySortOrderAscIdAsc(
                        dictType.trim(), STATUS_ENABLE, GlobalConst.NOT);
        return items.stream()
                .map(SysDictItemVO::new)
                .collect(Collectors.toList());
    }

    /**
     * 查询未删除的字典类型实体，不存在时抛出业务异常。
     */
    private SysDictTypeEntity getUndeletedDictType(String code) {
        return sysDictTypeEntityRepository.findByCodeAndDeleted(code, GlobalConst.NOT)
                .orElseThrow(() -> new CustomException("字典类型不存在或已删除"));
    }

    /**
     * 查询未删除的字典项实体，不存在时抛出业务异常。
     */
    private SysDictItemEntity getUndeletedDictItem(String code) {
        return sysDictItemEntityRepository.findByCodeAndDeleted(code, GlobalConst.NOT)
                .orElseThrow(() -> new CustomException("字典项不存在或已删除"));
    }

    /**
     * 校验字符串长度上限。
     */
    private void validateLength(String value, int maxLength, String errorMessage) {
        if (value != null && value.length() > maxLength) {
            throw new CustomException(errorMessage);
        }
    }

    /**
     * 校验并规范化状态值（仅允许 0 或 1）。
     */
    private Integer normalizeStatus(Integer status, Integer defaultValue) {
        if (status == null) {
            if (defaultValue != null) {
                return defaultValue;
            }
            throw new CustomException("状态不能为空");
        }
        if (!STATUS_ENABLE.equals(status) && !STATUS_DISABLE.equals(status)) {
            throw new CustomException("非法的状态值，仅支持 0（停用）或 1（启用）");
        }
        return status;
    }

    /**
     * 获取当前登录账号编码。
     */
    private String getCurrentAccountCode() {
        AccountEntity currentAccount = AppThreadLocal.getInstance().getCurrentAccount();
        return currentAccount != null ? currentAccount.getCode() : null;
    }
}
