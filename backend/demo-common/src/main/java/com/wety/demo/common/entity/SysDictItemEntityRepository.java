package com.wety.demo.common.entity;

import com.wety.demo.common.jpa.support.BaseRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 数据字典项数据访问接口。
 */
@Repository
public interface SysDictItemEntityRepository extends BaseRepository<SysDictItemEntity, Long> {

    /**
     * 根据业务编码查询未删除字典项。
     *
     * @param code    业务编码
     * @param deleted 删除标识（0-未删除）
     * @return 字典项实体
     */
    Optional<SysDictItemEntity> findByCodeAndDeleted(String code, Integer deleted);

    /**
     * 按字典类型查询启用且未删除的字典项列表，按排序号和 ID 升序排列。
     *
     * @param dictType 字典类型编码
     * @param status   状态（1-启用）
     * @param deleted  删除标识（0-未删除）
     * @return 字典项列表
     */
    List<SysDictItemEntity> findAllByDictTypeAndStatusAndDeletedOrderBySortOrderAscIdAsc(
            String dictType, Integer status, Integer deleted);

    /**
     * 查询指定字典类型下所有未删除字典项。
     *
     * @param dictType 字典类型编码
     * @param deleted  删除标识（0-未删除）
     * @return 字典项列表
     */
    List<SysDictItemEntity> findAllByDictTypeAndDeleted(String dictType, Integer deleted);

    /**
     * 判断指定字典类型下是否存在未删除字典项。
     *
     * @param dictType 字典类型编码
     * @param deleted  删除标识（0-未删除）
     * @return 是否存在子项
     */
    boolean existsByDictTypeAndDeleted(String dictType, Integer deleted);

    /**
     * 判断同字典类型下字典项值是否已存在（新增校验）。
     *
     * @param dictType  字典类型编码
     * @param itemValue 字典项值
     * @param deleted   删除标识（0-未删除）
     * @return 是否存在
     */
    boolean existsByDictTypeAndItemValueAndDeleted(String dictType, String itemValue, Integer deleted);

    /**
     * 判断同字典类型下字典项值是否已存在（修改校验，排除自身）。
     *
     * @param dictType  字典类型编码
     * @param itemValue 字典项值
     * @param deleted   删除标识（0-未删除）
     * @param code      需排除的业务编码
     * @return 是否存在
     */
    boolean existsByDictTypeAndItemValueAndDeletedAndCodeNot(
            String dictType, String itemValue, Integer deleted, String code);
}
