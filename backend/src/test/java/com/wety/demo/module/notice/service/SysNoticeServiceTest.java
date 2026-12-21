package com.wety.demo.module.notice.service;

import com.wety.demo.common.constant.GlobalConst;
import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.entity.SysNoticeEntity;
import com.wety.demo.common.entity.SysNoticeEntityRepository;
import com.wety.demo.common.entity.SysNoticeReadEntity;
import com.wety.demo.common.entity.SysNoticeReadEntityRepository;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.notice.dto.SysNoticeAddDTO;
import com.wety.demo.module.notice.dto.SysNoticePublishDTO;
import com.wety.demo.module.notice.vo.SysNoticeVO;
import com.wety.demo.module.system.service.SysDictService;
import com.wety.demo.module.system.vo.SysDictItemVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link SysNoticeService} 与 {@link NoticeSseBroker} 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class SysNoticeServiceTest {

    @Mock
    private SysNoticeEntityRepository sysNoticeEntityRepository;

    @Mock
    private SysNoticeReadEntityRepository sysNoticeReadEntityRepository;

    @Mock
    private NoticeSseBroker noticeSseBroker;

    @InjectMocks
    private SysNoticeService sysNoticeService;

    @BeforeEach
    void setUp() {
        AccountEntity user = new AccountEntity();
        user.setCode("acc-user");
        AppThreadLocal.getInstance().putCurrentAccount(user);
    }

    @AfterEach
    void tearDown() {
        AppThreadLocal.getInstance().removeBinding();
    }

    @Test
    void addWithPublishNow_shouldPersistAndBroadcastSse() {
        SysNoticeAddDTO dto = new SysNoticeAddDTO();
        dto.setTitle("系统维护公告");
        dto.setNoticeType(2);
        dto.setContent("今晚 23:00 进行例行维护");
        dto.setPublishNow(true);

        sysNoticeService.add(dto);

        ArgumentCaptor<SysNoticeEntity> captor = ArgumentCaptor.forClass(SysNoticeEntity.class);
        verify(sysNoticeEntityRepository).save(captor.capture());
        assertEquals(SysNoticeService.STATUS_PUBLISHED, captor.getValue().getStatus());
        assertNotNull(captor.getValue().getPublishTime());
        verify(noticeSseBroker).broadcastNotice(any(SysNoticeVO.class));
    }

    @Test
    void publishAndMarkAllRead_shouldHandleStatusAndUnreadRecords() {
        SysNoticeEntity notice1 = new SysNoticeEntity();
        notice1.setCode("notice-1");
        notice1.setTitle("通知1");
        notice1.setNoticeType(1);
        notice1.setContent("内容1");
        notice1.setStatus(SysNoticeService.STATUS_DRAFT);
        notice1.setDeleted(GlobalConst.NOT);

        when(sysNoticeEntityRepository.findByCodeAndDeleted("notice-1", GlobalConst.NOT))
                .thenReturn(Optional.of(notice1));
        SysNoticePublishDTO publishDTO = new SysNoticePublishDTO();
        publishDTO.setCode("notice-1");
        publishDTO.setStatus(SysNoticeService.STATUS_PUBLISHED);

        sysNoticeService.publish(publishDTO);
        assertEquals(SysNoticeService.STATUS_PUBLISHED, notice1.getStatus());
        verify(noticeSseBroker).broadcastNotice(any(SysNoticeVO.class));

        SysNoticeEntity notice2 = new SysNoticeEntity();
        notice2.setCode("notice-2");
        notice2.setStatus(SysNoticeService.STATUS_PUBLISHED);
        when(sysNoticeEntityRepository.findAllByStatusAndDeleted(SysNoticeService.STATUS_PUBLISHED, GlobalConst.NOT))
                .thenReturn(List.of(notice1, notice2));
        SysNoticeReadEntity alreadyRead = new SysNoticeReadEntity();
        alreadyRead.setNoticeCode("notice-1");
        alreadyRead.setAccountCode("acc-user");
        when(sysNoticeReadEntityRepository.findAllByAccountCode("acc-user")).thenReturn(List.of(alreadyRead));

        sysNoticeService.markAllRead();

        ArgumentCaptor<List<SysNoticeReadEntity>> listCaptor = ArgumentCaptor.forClass(List.class);
        verify(sysNoticeReadEntityRepository).saveAll(listCaptor.capture());
        assertEquals(1, listCaptor.getValue().size());
        assertEquals("notice-2", listCaptor.getValue().get(0).getNoticeCode());
    }

    @Test
    void noticeSseBroker_shouldCapConnectionsPerUser() {
        NoticeSseBroker broker = new NoticeSseBroker();
        for (int i = 0; i < 7; i++) {
            broker.subscribe("acc-stream");
        }
        assertEquals(5, broker.activeConnectionCount());
    }

    @Test
    void add_shouldValidateNoticeTypeAgainstDynamicDictItems() {
        SysDictService dictService = mock(SysDictService.class);
        SysDictItemVO item1 = new SysDictItemVO();
        item1.setItemValue("1");
        SysDictItemVO item3 = new SysDictItemVO();
        item3.setItemValue("3");
        when(dictService.listByType("sys_notice_type")).thenReturn(List.of(item1, item3));
        ReflectionTestUtils.setField(sysNoticeService, "sysDictService", dictService);

        SysNoticeAddDTO validDto = new SysNoticeAddDTO();
        validDto.setTitle("紧急告警通知");
        validDto.setNoticeType(3);
        validDto.setContent("支持数据字典扩展的通知类型");
        validDto.setPublishNow(false);

        sysNoticeService.add(validDto);
        verify(sysNoticeEntityRepository).save(any(SysNoticeEntity.class));

        SysNoticeAddDTO invalidDto = new SysNoticeAddDTO();
        invalidDto.setTitle("非法类型通知");
        invalidDto.setNoticeType(9);
        invalidDto.setContent("未配置在字典中的类型应被拦截");

        CustomException ex = assertThrows(CustomException.class, () -> sysNoticeService.add(invalidDto));
        assertTrue(ex.getMessage().contains("无效的通知类型"));
    }

    @Test
    void add_shouldSanitizeRichTextAndRejectPureMaliciousScriptContent() {
        SysNoticeAddDTO mixedDto = new SysNoticeAddDTO();
        mixedDto.setTitle("安全公告");
        mixedDto.setNoticeType(2);
        mixedDto.setContent("<p>系统公告正文</p><script>alert(1)</script><img src=\"https://example.com/a.png\" onerror=\"alert(1)\">");

        sysNoticeService.add(mixedDto);

        ArgumentCaptor<SysNoticeEntity> captor = ArgumentCaptor.forClass(SysNoticeEntity.class);
        verify(sysNoticeEntityRepository).save(captor.capture());
        String savedContent = captor.getValue().getContent();
        assertTrue(savedContent.contains("<p>系统公告正文</p>"));
        assertFalse(savedContent.contains("<script"));
        assertFalse(savedContent.contains("onerror"));

        SysNoticeAddDTO pureScriptDto = new SysNoticeAddDTO();
        pureScriptDto.setTitle("纯脚本测试");
        pureScriptDto.setNoticeType(1);
        pureScriptDto.setContent("<script>alert(document.cookie)</script>");

        CustomException ex = assertThrows(CustomException.class, () -> sysNoticeService.add(pureScriptDto));
        assertTrue(ex.getMessage().contains("非法脚本或为空"));
    }
}
