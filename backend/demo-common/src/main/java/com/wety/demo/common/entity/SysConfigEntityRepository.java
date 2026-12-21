package com.wety.demo.common.entity;

import com.wety.demo.common.jpa.support.BaseRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 系统参数配置数据访问接口。
 */
@Repository
public interface SysConfigEntityRepository extends BaseRepository<SysConfigEntity, Long> {

    /**
     * 根据业务编码查询未删除系统参数。
     *
     * @param code    业务编码
     * @param deleted 删除标识（0-未删除）
     * @return 系统参数实体
     */
    Optional<SysConfigEntity> findByCodeAndDeleted(String code, Integer deleted);

    /**
     * 根据参数键名查询未删除系统参数。
     *
     * @param configKey 参数键名
     * @param deleted   删除标识（0-未删除）
     * @return 系统参数实体
     */
    Optional<SysConfigEntity> findByConfigKeyAndDeleted(String configKey, Integer deleted);

    /**
     * 判断参数键名是否已存在（新增校验）。
     *
     * @param configKey 参数键名
     * @param deleted   删除标识（0-未删除）
     * @return 是否存在
     */
    boolean existsByConfigKeyAndDeleted(String configKey, Integer deleted);

    /**
     * 判断参数键名是否已存在（修改校验，排除自身）。
     *
     * @param configKey 参数键名
     * @param deleted   删除标识（0-未删除）
     * @param code      需排除的业务编码
     * @return 是否存在
     */
    boolean existsByConfigKeyAndDeletedAndCodeNot(String configKey, Integer deleted, String code);
}
