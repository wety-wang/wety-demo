package com.wety.demo.common.jpa.support;

import com.wety.demo.common.jpa.CriteriaExpression;
import com.wety.demo.common.jpa.CriteriaQueryObject;
import com.wety.demo.common.jpa.ExpressionType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceUnitUtil;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.Metamodel;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link BaseRepositoryImpl} 查询构造单元测试（验证父类继承字段、LIKE 通配符转义与 BETWEEN 兼容）。
 */
class BaseRepositoryImplTest {

    static class DummyEntity {
        private Long id;
        private String name;
        private Integer age;
        private Integer score;
    }

    static class BaseQuery implements CriteriaQueryObject {
        @CriteriaExpression(expressionType = ExpressionType.LIKE)
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    static class ChildQuery extends BaseQuery {
        @CriteriaExpression(expressionType = ExpressionType.BETWEEN)
        private List<Integer> age;

        @SuppressWarnings("deprecation")
        @CriteriaExpression(expressionType = ExpressionType.BEWTEEN)
        private List<Integer> score;

        public List<Integer> getAge() {
            return age;
        }

        public void setAge(List<Integer> age) {
            this.age = age;
        }

        public List<Integer> getScore() {
            return score;
        }

        public void setScore(List<Integer> score) {
            this.score = score;
        }
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void generateSpecification_shouldSupportInheritedFieldsLikeEscapeAndBetween() {
        EntityManager em = mock(EntityManager.class);
        EntityManagerFactory emf = mock(EntityManagerFactory.class);
        PersistenceUnitUtil util = mock(PersistenceUnitUtil.class);
        Metamodel metamodel = mock(Metamodel.class);
        EntityType<DummyEntity> entityType = mock(EntityType.class);
        when(em.getEntityManagerFactory()).thenReturn(emf);
        when(emf.getPersistenceUnitUtil()).thenReturn(util);
        when(em.getMetamodel()).thenReturn(metamodel);
        when(metamodel.managedType(DummyEntity.class)).thenReturn(entityType);
        when(entityType.getIdType()).thenReturn((jakarta.persistence.metamodel.Type) mock(jakarta.persistence.metamodel.Type.class));
        when(em.getDelegate()).thenReturn(em);
        BaseRepositoryImpl<DummyEntity, Long> repo = new BaseRepositoryImpl<>(DummyEntity.class, em);

        ChildQuery queryObj = new ChildQuery();
        queryObj.setName("100%_test\\a");
        queryObj.setAge(Arrays.asList(18, 30));
        queryObj.setScore(Arrays.asList(60, 100));

        Specification<DummyEntity> spec = ReflectionTestUtils.invokeMethod(repo, "generateSpecification", queryObj);
        assertNotNull(spec);

        Root<DummyEntity> root = mock(Root.class);
        CriteriaQuery<?> cq = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Path namePath = mock(Path.class);
        Path agePath = mock(Path.class);
        Path scorePath = mock(Path.class);

        when(root.getModel()).thenReturn(entityType);
        when(entityType.getAttributes()).thenReturn(Collections.emptySet());
        when(root.get("name")).thenReturn(namePath);
        when(root.get("age")).thenReturn(agePath);
        when(root.get("score")).thenReturn(scorePath);

        Predicate dummyPredicate = mock(Predicate.class);
        when(cb.like(eq(namePath), any(String.class), eq('\\'))).thenReturn(dummyPredicate);
        when(cb.lessThanOrEqualTo(any(), any(Comparable.class))).thenReturn(dummyPredicate);
        when(cb.greaterThanOrEqualTo(any(), any(Comparable.class))).thenReturn(dummyPredicate);
        when(cb.and(any(Predicate.class), any(Predicate.class))).thenReturn(dummyPredicate);
        when(cb.and(any(Predicate[].class))).thenReturn(dummyPredicate);

        spec.toPredicate(root, cq, cb);

        verify(cb).like(namePath, "%100\\%\\_test\\\\a%", '\\');
        verify(cb).greaterThanOrEqualTo(agePath, 18);
        verify(cb).lessThanOrEqualTo(agePath, 30);
        verify(cb).greaterThanOrEqualTo(scorePath, 60);
        verify(cb).lessThanOrEqualTo(scorePath, 100);
    }
}
