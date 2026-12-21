package com.wety.demo.module.job.task;

import com.wety.demo.module.file.service.GeneralResourceService;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 内置定时任务：清理超时未绑定业务归属的孤儿临时文件。
 *
 * @author wety
 */
@Component("orphanFileCleanupJobTask")
public class OrphanFileCleanupJobTask implements ScheduledJobHandler {

    private static final Logger log = LoggerFactory.getLogger(OrphanFileCleanupJobTask.class);

    private static final int DEFAULT_EXPIRE_HOURS = 24;

    @Resource
    private GeneralResourceService generalResourceService;

    /**
     * 清理超过指定小时数仍未绑定业务归属（ownerCode 为空）的临时文件资源。
     *
     * @param params 超时小时数字符串（为空或非法时回退默认 24 小时）
     */
    @ScheduledJobMethod(description = "清理超时未绑定业务归属的孤儿临时文件")
    public void cleanOrphanFiles(String params) {
        int expireHours = DEFAULT_EXPIRE_HOURS;
        if (StringUtils.isNotBlank(params)) {
            try {
                int parsed = Integer.parseInt(params.trim());
                if (parsed > 0) {
                    expireHours = parsed;
                }
            } catch (NumberFormatException ignored) {
                log.warn("[定时任务] 孤儿文件清理任务参数格式非整数，回退默认 {} 小时: {}", DEFAULT_EXPIRE_HOURS, params);
            }
        }
        int cleaned = generalResourceService.cleanOrphanFiles(expireHours);
        log.info("[定时任务] 清理孤儿临时文件完成（超时阈值 {} 小时），清理数量: {}", expireHours, cleaned);
    }
}
