package com.wety.demo.common.entity;

import com.wety.demo.common.jpa.support.BaseRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Optional;

/**
 * @author wety
 */
@Repository
public interface GeneralResourceEntityRepository extends BaseRepository<GeneralResourceEntity, Long> {

    List<GeneralResourceEntity> findAllByOwnerCode(String ownerCode);

    Optional<GeneralResourceEntity> findByCode(String code);

    /**
     * 按资源编码查询未删除资源。
     *
     * @param code    资源编码
     * @param deleted 删除标识
     * @return 资源实体
     */
    Optional<GeneralResourceEntity> findByCodeAndDeleted(String code, Integer deleted);

    /**
     * 按资源编码集合批量查询资源实体。
     *
     * @param codes 资源编码集合
     * @return 资源实体列表
     */
    List<GeneralResourceEntity> findAllByCodeIn(Collection<String> codes);

    @Modifying
    @Query(value = "update GeneralResourceEntity set ownerCode = null where ownerCode =?1")
    void updateToNullByOwnerCode(String ownerCode);

    void deleteByOwnerCode(String ownerCode);

    /**
     * 查询创建时间早于阈值且未绑定业务归属编码的孤儿临时资源。
     *
     * @param deleted 删除标识（0-未删除）
     * @param cutoff  创建时间上限
     * @return 孤儿资源列表
     */
    List<GeneralResourceEntity> findAllByOwnerCodeIsNullAndDeletedAndCreateTimeBefore(Integer deleted, Date cutoff);
}
