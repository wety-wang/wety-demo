package com.wety.demo.common.entity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 站内通知已读记录数据访问接口。
 */
@Repository
public interface SysNoticeReadEntityRepository extends JpaRepository<SysNoticeReadEntity, Long> {

    boolean existsByNoticeCodeAndAccountCode(String noticeCode, String accountCode);

    List<SysNoticeReadEntity> findAllByAccountCode(String accountCode);
}
