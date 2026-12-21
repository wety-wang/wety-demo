package com.wety.demo.common.entity;

import com.wety.demo.common.jpa.support.BaseRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

/**
 * @author wety
 */
@Repository
public interface AccountSessionEntityRepository extends BaseRepository<AccountSessionEntity, Long> {

    Optional<AccountSessionEntity> findFirstByAccountCodeOrderByIdDesc(String code);

    /**
     * 按会话业务编码查询会话记录。
     *
     * @param code 会话业务编码
     * @return 会话实体
     */
    Optional<AccountSessionEntity> findFirstByCode(String code);

    /**
     * 按会话 Token 查询最新会话记录。
     *
     * @param token 会话 Token
     * @return 会话实体
     */
    Optional<AccountSessionEntity> findFirstByTokenOrderByIdDesc(String token);

    /**
     * 查询账号关联的全部会话记录。
     *
     * @param accountCode 账号业务编码
     * @return 会话列表
     */
    List<AccountSessionEntity> findAllByAccountCode(String accountCode);

    @Modifying
    @Query(value = "update AccountSessionEntity set token = :token where accountCode = :accountCode")
    void updateTokenByAccountCode(@Param("token") String token, @Param("accountCode") String accountCode);

    /**
     * 按账号编码删除全部登录会话（用于禁用、删除或重置密码后强制下线）。
     *
     * @param accountCode 账号业务编码
     */
    void deleteByAccountCode(String accountCode);

    /**
     * 清理过期时间早于指定阈值的会话记录。
     *
     * @param cutoff 过期时间阈值
     * @return 删除记录数
     */
    @Modifying
    @Query("DELETE FROM AccountSessionEntity s WHERE (s.expireTime IS NOT NULL AND s.expireTime < :cutoff) OR (s.expireTime IS NULL AND s.updateTime < :fallbackCutoff)")
    int deleteExpiredSessions(@Param("cutoff") Date cutoff, @Param("fallbackCutoff") Date fallbackCutoff);
}
