package com.wety.demo.common.entity;

import com.wety.demo.common.jpa.support.BaseRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 站内通知与公告数据访问接口。
 */
@Repository
public interface SysNoticeEntityRepository extends BaseRepository<SysNoticeEntity, Long> {

    Optional<SysNoticeEntity> findByCodeAndDeleted(String code, Integer deleted);

    List<SysNoticeEntity> findAllByStatusAndDeleted(Integer status, Integer deleted);

    @Query("SELECT COUNT(n) FROM SysNoticeEntity n WHERE n.status = :status AND n.deleted = 0 "
            + "AND NOT EXISTS (SELECT 1 FROM SysNoticeReadEntity r WHERE r.noticeCode = n.code AND r.accountCode = :accountCode)")
    long countUnreadByAccountCode(@Param("status") Integer status, @Param("accountCode") String accountCode);
}
