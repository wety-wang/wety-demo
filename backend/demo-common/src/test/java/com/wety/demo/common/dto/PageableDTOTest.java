package com.wety.demo.common.dto;

import com.wety.demo.common.exception.CustomException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@link PageableDTO} 分页与排序安全加固单元测试。
 */
class PageableDTOTest {

    @Test
    void getPageable_shouldRejectInvalidPageBounds() {
        PageableDTO missing = new PageableDTO();
        assertThrows(CustomException.class, missing::getPageable);

        PageableDTO zeroPage = new PageableDTO();
        zeroPage.setPageNumber(0);
        zeroPage.setPageSize(10);
        assertThrows(CustomException.class, zeroPage::getPageable);

        PageableDTO oversized = new PageableDTO();
        oversized.setPageNumber(1);
        oversized.setPageSize(201);
        assertThrows(CustomException.class, oversized::getPageable);
    }

    @Test
    void getPageable_shouldRejectUnsafeOrUnlistedSortColumns() {
        PageableDTO sensitive = new PageableDTO();
        sensitive.setPageNumber(1);
        sensitive.setPageSize(10);
        sensitive.setColumn("password");
        sensitive.setOrder("asc");
        assertThrows(CustomException.class, sensitive::getPageable);

        PageableDTO sqlInjection = new PageableDTO();
        sqlInjection.setPageNumber(1);
        sqlInjection.setPageSize(10);
        sqlInjection.setColumn("id; drop table account");
        sqlInjection.setOrder("desc");
        assertThrows(CustomException.class, sqlInjection::getPageable);

        PageableDTO unlisted = new PageableDTO();
        unlisted.setPageNumber(1);
        unlisted.setPageSize(10);
        unlisted.setColumn("email");
        unlisted.setOrder("asc");
        assertThrows(CustomException.class, () -> unlisted.getPageable(Set.of("createTime", "userName")));
    }

    @Test
    void getPageable_shouldAcceptValidPaginationAndWhitelistedSortColumn() {
        PageableDTO dto = new PageableDTO();
        dto.setPageNumber(2);
        dto.setPageSize(20);
        dto.setColumn("createTime");
        dto.setOrder("desc");

        Pageable pageable = dto.getPageableWithDefault(Set.of("createTime", "userName"), Sort.Order.asc("id"));
        assertNotNull(pageable);
        assertEquals(1, pageable.getPageNumber());
        assertEquals(20, pageable.getPageSize());
        assertEquals(Sort.Direction.DESC, pageable.getSort().getOrderFor("createTime").getDirection());
    }
}
