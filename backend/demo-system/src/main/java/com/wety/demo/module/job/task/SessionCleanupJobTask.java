package com.wety.demo.module.job.task;

import com.wety.demo.module.system.service.OnlineSessionService;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 内置定时任务：清理过期在线会话记录。
 *
 * @author wety
 */
@Component("sessionCleanupJobTask")
public class SessionCleanupJobTask implements ScheduledJobHandler {

    private static final Logger log = LoggerFactory.getLogger(SessionCleanupJobTask.class);

    @Resource
    private OnlineSessionService onlineSessionService;

    /**
     * 清理数据库中的过期会话记录。
     *
     * @param params 可选任务参数
     */
    @ScheduledJobMethod(description = "清理已过期在线会话记录")
    public void cleanExpiredSessions(String params) {
        int cleaned = onlineSessionService.cleanExpiredSessions();
        log.info("[定时任务] 清理过期在线会话完成，清理数量: {}", cleaned);
    }
}
