package com.wety.demo.common.entity;

import com.wety.demo.common.jpa.support.BaseRepository;
import org.springframework.stereotype.Repository;

/**
 * 定时任务执行日志数据访问接口。
 */
@Repository
public interface SysJobLogEntityRepository extends BaseRepository<SysJobLogEntity, Long> {
}
