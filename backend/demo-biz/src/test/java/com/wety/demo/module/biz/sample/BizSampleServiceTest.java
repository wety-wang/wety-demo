package com.wety.demo.module.biz.sample;

import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.response.PageResult;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.biz.sample.converter.BizSampleConverterImpl;
import com.wety.demo.module.biz.sample.dto.BizSampleAddDTO;
import com.wety.demo.module.biz.sample.dto.BizSampleDetailQueryDTO;
import com.wety.demo.module.biz.sample.dto.BizSampleQueryDTO;
import com.wety.demo.module.biz.sample.service.BizSampleService;
import com.wety.demo.module.biz.sample.vo.BizSampleOperationVO;
import com.wety.demo.module.biz.sample.vo.BizSampleVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@link BizSampleService} 业务示例单元测试。
 */
class BizSampleServiceTest {

    private BizSampleService bizSampleService;

    @BeforeEach
    void setUp() {
        bizSampleService = new BizSampleService(new BizSampleConverterImpl());
    }

    @AfterEach
    void tearDown() {
        AppThreadLocal.getInstance().removeBinding();
    }

    @Test
    void addAndQuery_shouldRecordCurrentUserAndFilterByKeyword() {
        AccountEntity current = new AccountEntity();
        current.setCode("acc-demo");
        AppThreadLocal.getInstance().putCurrentAccount(current);

        BizSampleAddDTO addDto = new BizSampleAddDTO();
        addDto.setTitle("智慧园区工单模块");
        addDto.setContactPhone("13800138000");
        addDto.setRemark("示例备注");

        BizSampleOperationVO opVo = bizSampleService.addSample(addDto);
        assertNotNull(opVo.getCode());

        BizSampleDetailQueryDTO detailQuery = new BizSampleDetailQueryDTO();
        detailQuery.setCode(opVo.getCode());
        BizSampleVO detail = bizSampleService.get(detailQuery);
        assertEquals("智慧园区工单模块", detail.getTitle());
        assertEquals("acc-demo", detail.getCreateUser());

        BizSampleQueryDTO pageQuery = new BizSampleQueryDTO();
        pageQuery.setKeyword("工单");
        pageQuery.setPageNumber(1);
        pageQuery.setPageSize(10);
        PageResult<BizSampleVO> page = bizSampleService.query(pageQuery);
        assertEquals(1L, page.getTotalElements());
    }

    @Test
    void get_shouldThrowWhenNotFound() {
        BizSampleDetailQueryDTO query = new BizSampleDetailQueryDTO();
        query.setCode("not-exists");
        assertThrows(CustomException.class, () -> bizSampleService.get(query));
    }
}
