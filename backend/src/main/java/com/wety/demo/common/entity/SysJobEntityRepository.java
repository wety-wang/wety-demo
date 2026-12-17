package com.wety.demo.common.entity;

import com.wety.demo.common.jpa.support.BaseRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 定时任务配置数据访问接口。
 */
@Repository
public interface SysJobEntityRepository extends BaseRepository<SysJobEntity, Long> {

    Optional<SysJobEntity> findByCodeAndDeleted(String code, Integer deleted);

    List<SysJobEntity> findAllByStatusAndDeleted(Integer status, Integer deleted);
}
