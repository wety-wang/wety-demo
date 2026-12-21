package com.wety.demo.module.notice.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.dto.PageableDTO;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.SysNoticeEntity;
import com.wety.demo.common.entity.SysNoticeEntityRepository;
import com.wety.demo.common.entity.SysNoticeReadEntity;
import com.wety.demo.common.entity.SysNoticeReadEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.response.PageResult;
import com.wety.demo.common.util.HtmlSanitizer;
import com.wety.demo.common.util.UUIDGenerator;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.notice.converter.SysNoticeConverter;
import com.wety.demo.module.notice.dto.SysNoticeAddDTO;
import com.wety.demo.module.notice.dto.SysNoticePageQueryDTO;
import com.wety.demo.module.notice.dto.SysNoticePublishDTO;
import com.wety.demo.module.notice.dto.SysNoticeUpdateDTO;
import com.wety.demo.module.notice.vo.SysNoticeVO;
import com.wety.demo.module.system.service.SysDictService;
import com.wety.demo.module.system.vo.SysDictItemVO;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 站内通知与平台公告管理及个人收件箱服务。
 *
 * @author wety
 */
@Service
@Transactional(readOnly = true)
public class SysNoticeService {

    public static final int STATUS_DRAFT = 0;
    public static final int STATUS_PUBLISHED = 1;
    public static final int STATUS_REVOKED = 2;

    private static final Set<String> ALLOWED_SORT_COLUMNS = Set.of(
            "id", "title", "noticeType", "status", "publishTime", "updateTime", "createTime"
    );

    @Resource
    private SysNoticeEntityRepository sysNoticeEntityRepository;

    @Resource
    private SysNoticeReadEntityRepository sysNoticeReadEntityRepository;

    @Resource
    private NoticeSseBroker noticeSseBroker;

    @Autowired(required = false)
    private SysDictService sysDictService;

    /**
     * 管理端分页查询通知公告。
     *
     * @param queryDTO 查询条件
     * @return 通知公告分页结果
     */
    public PageResult<SysNoticeVO> listPageable(SysNoticePageQueryDTO queryDTO) {
        SysNoticePageQueryDTO safeQuery = queryDTO != null ? queryDTO : new SysNoticePageQueryDTO();
        safeQuery.setTitle(StringUtils.trimToNull(safeQuery.getTitle()));
        safeQuery.setDeleted(GlobalConst.NOT);
        if (safeQuery.getPageNumber() == null) {
            safeQuery.setPageNumber(1);
        }
        if (safeQuery.getPageSize() == null) {
            safeQuery.setPageSize(10);
        }
        Pageable pageable = safeQuery.getPageableWithDefault(ALLOWED_SORT_COLUMNS, Sort.Order.desc("updateTime"));
        return PageResult.of(sysNoticeEntityRepository.findAll(safeQuery, pageable), SysNoticeConverter.INSTANCE::toVo);
    }

    /**
     * 新增站内通知/公告（支持直接发布并触发 SSE 推送）。
     *
     * @param addDTO 新增参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void add(SysNoticeAddDTO addDTO) {
        if (addDTO == null || StringUtils.isBlank(addDTO.getTitle()) || StringUtils.isBlank(addDTO.getContent())) {
            throw new CustomException("通知标题与内容不能为空");
        }
        validateNoticeType(addDTO.getNoticeType());
        String sanitizedContent = sanitizeNoticeContent(addDTO.getContent());
        String operator = currentAccountCode();
        Date now = new Date();
        boolean publishNow = Boolean.TRUE.equals(addDTO.getPublishNow());

        SysNoticeEntity entity = SysNoticeConverter.INSTANCE.toEntity(addDTO);
        entity.setCode(UUIDGenerator.generatorUUID());
        entity.setTitle(addDTO.getTitle().trim());
        entity.setNoticeType(addDTO.getNoticeType());
        entity.setContent(sanitizedContent);
        entity.setStatus(publishNow ? STATUS_PUBLISHED : STATUS_DRAFT);
        entity.setPublishTime(publishNow ? now : null);
        entity.setCreateUser(operator);
        entity.setUpdateUser(operator);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        entity.setDeleted(GlobalConst.NOT);
        sysNoticeEntityRepository.save(entity);

        if (publishNow && noticeSseBroker != null) {
            noticeSseBroker.broadcastNotice(SysNoticeConverter.INSTANCE.toVo(entity));
        }
    }

    /**
     * 修改站内通知/公告。
     *
     * @param updateDTO 修改参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void update(SysNoticeUpdateDTO updateDTO) {
        if (updateDTO == null || StringUtils.isBlank(updateDTO.getCode())) {
            throw new CustomException("通知编码不能为空");
        }
        validateNoticeType(updateDTO.getNoticeType());
        String sanitizedContent = sanitizeNoticeContent(updateDTO.getContent());
        SysNoticeEntity entity = getUndeletedNotice(updateDTO.getCode().trim());
        SysNoticeConverter.INSTANCE.updateEntity(updateDTO, entity);
        entity.setTitle(updateDTO.getTitle().trim());
        entity.setNoticeType(updateDTO.getNoticeType());
        entity.setContent(sanitizedContent);
        entity.setUpdateUser(currentAccountCode());
        entity.setUpdateTime(new Date());
        sysNoticeEntityRepository.save(entity);
    }

    /**
     * 发布或撤回指定通知公告。
     *
     * @param publishDTO 发布参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void publish(SysNoticePublishDTO publishDTO) {
        if (publishDTO == null || StringUtils.isBlank(publishDTO.getCode()) || publishDTO.getStatus() == null) {
            throw new CustomException("发布参数不完整");
        }
        SysNoticeEntity entity = getUndeletedNotice(publishDTO.getCode().trim());
        Date now = new Date();
        entity.setStatus(publishDTO.getStatus());
        if (STATUS_PUBLISHED == publishDTO.getStatus()) {
            entity.setPublishTime(now);
        }
        entity.setUpdateUser(currentAccountCode());
        entity.setUpdateTime(now);
        sysNoticeEntityRepository.save(entity);

        if (STATUS_PUBLISHED == publishDTO.getStatus() && noticeSseBroker != null) {
            noticeSseBroker.broadcastNotice(SysNoticeConverter.INSTANCE.toVo(entity));
        }
    }

    /**
     * 软删除通知公告。
     *
     * @param code 通知业务编码
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(String code) {
        if (StringUtils.isBlank(code)) {
            throw new CustomException("通知编码不能为空");
        }
        SysNoticeEntity entity = getUndeletedNotice(code.trim());
        entity.setDeleted(GlobalConst.YESI);
        entity.setUpdateUser(currentAccountCode());
        entity.setUpdateTime(new Date());
        sysNoticeEntityRepository.save(entity);
    }

    /**
     * 分页查询当前登录用户可见的已发布通知，并标记是否已读。
     *
     * @param pageableDTO 分页参数
     * @return 已发布通知分页列表
     */
    public PageResult<SysNoticeVO> listMyPublished(PageableDTO pageableDTO) {
        SysNoticePageQueryDTO queryDTO = new SysNoticePageQueryDTO();
        queryDTO.setStatus(STATUS_PUBLISHED);
        queryDTO.setDeleted(GlobalConst.NOT);
        queryDTO.setPageNumber(pageableDTO != null && pageableDTO.getPageNumber() != null ? pageableDTO.getPageNumber() : 1);
        queryDTO.setPageSize(pageableDTO != null && pageableDTO.getPageSize() != null ? pageableDTO.getPageSize() : 10);
        Pageable pageable = queryDTO.getPageableWithDefault(ALLOWED_SORT_COLUMNS, Sort.Order.desc("publishTime"));

        String accountCode = currentAccountCode();
        Set<String> readNoticeCodes = StringUtils.isBlank(accountCode)
                ? Set.of()
                : sysNoticeReadEntityRepository.findAllByAccountCode(accountCode).stream()
                        .map(SysNoticeReadEntity::getNoticeCode)
                        .collect(Collectors.toSet());

        return PageResult.of(sysNoticeEntityRepository.findAll(queryDTO, pageable), entity -> {
            SysNoticeVO vo = SysNoticeConverter.INSTANCE.toVo(entity);
            vo.setRead(readNoticeCodes.contains(entity.getCode()));
            return vo;
        });
    }

    /**
     * 统计当前登录用户未读通知数量。
     *
     * @return 未读数量
     */
    public long countUnread() {
        String accountCode = currentAccountCode();
        if (StringUtils.isBlank(accountCode)) {
            return 0L;
        }
        return sysNoticeEntityRepository.countUnreadByAccountCode(STATUS_PUBLISHED, accountCode);
    }

    /**
     * 将指定通知标记为当前用户已读（幂等）。
     *
     * @param noticeCode 通知业务编码
     */
    @Transactional(rollbackFor = Exception.class)
    public void markRead(String noticeCode) {
        if (StringUtils.isBlank(noticeCode)) {
            throw new CustomException("通知编码不能为空");
        }
        String accountCode = requireCurrentAccountCode();
        String trimmedCode = noticeCode.trim();
        getUndeletedNotice(trimmedCode);
        if (sysNoticeReadEntityRepository.existsByNoticeCodeAndAccountCode(trimmedCode, accountCode)) {
            return;
        }
        SysNoticeReadEntity readEntity = new SysNoticeReadEntity();
        readEntity.setNoticeCode(trimmedCode);
        readEntity.setAccountCode(accountCode);
        readEntity.setReadTime(new Date());
        sysNoticeReadEntityRepository.save(readEntity);
    }

    /**
     * 将当前用户所有已发布未读通知全部标记为已读。
     */
    @Transactional(rollbackFor = Exception.class)
    public void markAllRead() {
        String accountCode = requireCurrentAccountCode();
        List<SysNoticeEntity> publishedList = sysNoticeEntityRepository
                .findAllByStatusAndDeleted(STATUS_PUBLISHED, GlobalConst.NOT);
        if (publishedList.isEmpty()) {
            return;
        }
        Set<String> alreadyRead = sysNoticeReadEntityRepository.findAllByAccountCode(accountCode).stream()
                .map(SysNoticeReadEntity::getNoticeCode)
                .collect(Collectors.toSet());
        Date now = new Date();
        List<SysNoticeReadEntity> toSave = new ArrayList<>();
        for (SysNoticeEntity notice : publishedList) {
            if (!alreadyRead.contains(notice.getCode())) {
                SysNoticeReadEntity readEntity = new SysNoticeReadEntity();
                readEntity.setNoticeCode(notice.getCode());
                readEntity.setAccountCode(accountCode);
                readEntity.setReadTime(now);
                toSave.add(readEntity);
            }
        }
        if (!toSave.isEmpty()) {
            sysNoticeReadEntityRepository.saveAll(toSave);
        }
    }

    private String sanitizeNoticeContent(String rawContent) {
        String sanitized = HtmlSanitizer.sanitizeRichText(rawContent);
        if (StringUtils.isBlank(sanitized)) {
            throw new CustomException("通知内容包含非法脚本或为空", 400);
        }
        return sanitized;
    }

    private SysNoticeEntity getUndeletedNotice(String code) {
        return sysNoticeEntityRepository.findByCodeAndDeleted(code, GlobalConst.NOT)
                .orElseThrow(() -> new CustomException("通知不存在或已删除"));
    }

    private String currentAccountCode() {
        AccountEntity current = AppThreadLocal.getInstance().getCurrentAccount();
        return current != null ? current.getCode() : null;
    }

    private String requireCurrentAccountCode() {
        String code = currentAccountCode();
        if (StringUtils.isBlank(code)) {
            throw new CustomException("当前登录状态无效", 401);
        }
        return code;
    }

    /**
     * 校验通知类型：结合数据字典 {@code sys_notice_type} 的启用项进行合法性校验。
     */
    private void validateNoticeType(Integer noticeType) {
        if (noticeType == null || noticeType < 1 || noticeType > 127) {
            throw new CustomException("通知类型须为 1~127 之间的整数");
        }
        if (sysDictService == null) {
            return;
        }
        List<SysDictItemVO> dictItems = sysDictService.listByType("sys_notice_type");
        if (dictItems == null || dictItems.isEmpty()) {
            return;
        }
        String target = String.valueOf(noticeType);
        boolean matched = dictItems.stream().anyMatch(item -> target.equals(item.getItemValue()));
        if (!matched) {
            throw new CustomException("无效的通知类型，请从系统通知类型字典中选择");
        }
    }
}
