package com.wety.demo.common.entity;

import com.wety.demo.common.jpa.support.BaseRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 数据字典类型数据访问接口。
 */
@Repository
public interface SysDictTypeEntityRepository extends BaseRepository<SysDictTypeEntity, Long> {

    /**
     * 根据业务编码查询未删除字典类型。
     *
     * @param code    业务编码
     * @param deleted 删除标识（0-未删除）
     * @return 字典类型实体
     */
    Optional<SysDictTypeEntity> findByCodeAndDeleted(String code, Integer deleted);

    /**
     * 根据字典类型编码查询未删除字典类型。
     *
     * @param dictType 字典类型编码
     * @param deleted  删除标识（0-未删除）
     * @return 字典类型实体
     */
    Optional<SysDictTypeEntity> findByDictTypeAndDeleted(String dictType, Integer deleted);

    /**
     * 判断字典类型编码是否已存在（新增校验）。
     *
     * @param dictType 字典类型编码
     * @param deleted  删除标识（0-未删除）
     * @return 是否存在
     */
    boolean existsByDictTypeAndDeleted(String dictType, Integer deleted);

    /**
     * 判断字典类型编码是否已存在（修改校验，排除自身）。
     *
     * @param dictType 字典类型编码
     * @param deleted  删除标识（0-未删除）
     * @param code     需排除的业务编码
     * @return 是否存在
     */
    boolean existsByDictTypeAndDeletedAndCodeNot(String dictType, Integer deleted, String code);
}
