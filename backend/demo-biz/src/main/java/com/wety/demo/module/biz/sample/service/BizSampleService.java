package com.wety.demo.module.biz.sample.service;

import com.wety.demo.common.entity.AccountEntity;
import com.wety.demo.common.exception.CustomException;
import com.wety.demo.common.response.PageResult;
import com.wety.demo.common.util.UUIDGenerator;
import com.wety.demo.core.misc.AppThreadLocal;
import com.wety.demo.module.biz.sample.converter.BizSampleConverter;
import com.wety.demo.module.biz.sample.dto.BizSampleAddDTO;
import com.wety.demo.module.biz.sample.dto.BizSampleDetailQueryDTO;
import com.wety.demo.module.biz.sample.dto.BizSampleQueryDTO;
import com.wety.demo.module.biz.sample.vo.BizSampleOperationVO;
import com.wety.demo.module.biz.sample.vo.BizSampleVO;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 业务示例服务。
 *
 * <p>为保持脚手架开箱即用且不污染核心业务表结构，本示例使用内存集合模拟持久化；
 * 实际开发新业务模块时，可在 {@code entity/} 与 {@code dao/} 下创建继承 {@code BaseAuditEntity}
 * 与 {@code BaseRepository} 的持久化对象，并补充 {@code @Transactional} 事务边界。</p>
 */
@Service
public class BizSampleService {

    private final BizSampleConverter converter;

    /** 仅用于无表占位示例的内存存储。 */
    private final Map<String, BizSampleVO> store = new ConcurrentHashMap<>();

    public BizSampleService(BizSampleConverter converter) {
        this.converter = converter;
    }

    /**
     * 分页查询业务示例列表。
     *
     * @param dto 查询条件
     * @return 分页结果
     */
    public PageResult<BizSampleVO> query(BizSampleQueryDTO dto) {
        String keyword = dto.getKeyword() != null ? dto.getKeyword().trim() : "";
        List<BizSampleVO> filtered = store.values().stream()
                .filter(item -> StringUtils.isBlank(keyword)
                        || (item.getTitle() != null && item.getTitle().contains(keyword)))
                .sorted(Comparator.comparing(BizSampleVO::getCreateTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        Pageable pageable = dto.getPageable();
        int fromIndex = (int) Math.min(pageable.getOffset(), filtered.size());
        int toIndex = Math.min(fromIndex + pageable.getPageSize(), filtered.size());
        return PageResult.of(new PageImpl<>(filtered.subList(fromIndex, toIndex), pageable, filtered.size()));
    }

    /**
     * 按业务编码查询业务示例详情。
     *
     * @param dto 详情查询参数
     * @return 示例详情
     * @throws CustomException 记录不存在时抛出
     */
    public BizSampleVO get(BizSampleDetailQueryDTO dto) {
        BizSampleVO vo = store.get(dto.getCode());
        if (vo == null) {
            throw new CustomException("示例记录不存在", 404);
        }
        return vo;
    }

    /**
     * 新增业务示例。
     *
     * @param dto 新增入参
     * @return 操作结果
     */
    public BizSampleOperationVO addSample(BizSampleAddDTO dto) {
        BizSampleVO vo = converter.toVo(dto);
        vo.setCode(UUIDGenerator.generatorUUID());
        AccountEntity currentAccount = AppThreadLocal.getInstance().getCurrentAccount();
        vo.setCreateUser(currentAccount != null ? currentAccount.getCode() : "anonymous");
        vo.setCreateTime(LocalDateTime.now());
        store.put(vo.getCode(), vo);
        return new BizSampleOperationVO(vo.getCode(), "创建成功");
    }
}
