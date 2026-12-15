package com.samr.xxgk.service;

import com.samr.xxgk.domain.XxgkReviewLitigationStat;
import com.samr.xxgk.mapper.XxgkReviewLitigationStatMapper;
import com.samr.xxgk.service.impl.XxgkReviewLitigationStatServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * ============================================================================
 * XxgkReviewLitigationStatServiceImpl 单元测试
 * ============================================================================
 * 对应源码：Samr-xxgk/src/main/java/com/samr/xxgk/service/impl/XxgkReviewLitigationStatServiceImpl.java
 * Mapper 依赖：XxgkReviewLitigationStatMapper
 * 核心业务：复议诉讼统计表 CRUD + insert 自动填默认值
 *           (createTime/inputAt/deletedFlg/reviewCount/litigationCount 为 null 时补默认)
 *           + update 填 updateTime + checkStatPeriodCodeUnique 反向判断
 * ============================================================================
 */
@ExtendWith(MockitoExtension.class)
class XxgkReviewLitigationStatServiceImplTest {

    @Mock
    private XxgkReviewLitigationStatMapper mapper;

    @InjectMocks
    private XxgkReviewLitigationStatServiceImpl statService;

    private XxgkReviewLitigationStat createStat(Long id, String periodCode) {
        XxgkReviewLitigationStat s = new XxgkReviewLitigationStat();
        s.setId(id);
        s.setStatYear(2026);
        s.setStatPeriodType("QUARTER");
        s.setStatPeriodCode(periodCode);
        s.setReviewCount(5);
        s.setLitigationCount(2);
        s.setInputUserId("u001");
        s.setInputUserName("张三");
        s.setRemark("测试季度数据");
        return s;
    }

    /* ====================== CRUD 查询 ====================== */

    @Test
    @DisplayName("selectXxgkReviewLitigationStatById - 存在")
    void testSelectById_Exists() {
        XxgkReviewLitigationStat s = createStat(1L, "2026Q1");
        when(mapper.selectXxgkReviewLitigationStatById(1L)).thenReturn(s);

        XxgkReviewLitigationStat result = statService.selectXxgkReviewLitigationStatById(1L);
        assertNotNull(result);
        assertEquals("2026Q1", result.getStatPeriodCode());
        assertEquals(Integer.valueOf(5), result.getReviewCount());
    }

    @Test
    @DisplayName("selectXxgkReviewLitigationStatById - 不存在")
    void testSelectById_NotExists() {
        when(mapper.selectXxgkReviewLitigationStatById(999L)).thenReturn(null);
        assertNull(statService.selectXxgkReviewLitigationStatById(999L));
    }

    @Test
    @DisplayName("selectXxgkReviewLitigationStatByPeriodCode - 存在")
    void testSelectByPeriodCode() {
        XxgkReviewLitigationStat s = createStat(1L, "2026Q1");
        when(mapper.selectXxgkReviewLitigationStatByPeriodCode("2026Q1")).thenReturn(s);

        XxgkReviewLitigationStat result = statService.selectXxgkReviewLitigationStatByPeriodCode("2026Q1");
        assertNotNull(result);
        assertEquals("2026Q1", result.getStatPeriodCode());
    }

    @Test
    @DisplayName("selectXxgkReviewLitigationStatList - 有数据")
    void testSelectList_WithData() {
        List<XxgkReviewLitigationStat> list = Arrays.asList(createStat(1L, "2026Q1"), createStat(2L, "2026Q2"));
        when(mapper.selectXxgkReviewLitigationStatList(any())).thenReturn(list);

        List<XxgkReviewLitigationStat> result = statService.selectXxgkReviewLitigationStatList(new XxgkReviewLitigationStat());
        assertEquals(2, result.size());
    }

    @Test
    @DisplayName("selectXxgkReviewLitigationStatList - 空列表")
    void testSelectList_Empty() {
        when(mapper.selectXxgkReviewLitigationStatList(any())).thenReturn(Collections.emptyList());
        assertTrue(statService.selectXxgkReviewLitigationStatList(new XxgkReviewLitigationStat()).isEmpty());
    }

    /* ====================== insert 默认值填充 ====================== */

    @Test
    @DisplayName("insert - 全部数字字段为 null 时自动填默认值 0")
    void testInsert_AllDefaults() {
        XxgkReviewLitigationStat s = new XxgkReviewLitigationStat();
        s.setStatYear(2026);
        s.setStatPeriodCode("2026Q1");
        // reviewCount / litigationCount / deletedFlg / inputAt 全不设

        when(mapper.insertXxgkReviewLitigationStat(any())).thenAnswer(inv -> {
            XxgkReviewLitigationStat arg = inv.getArgument(0);
            assertNotNull(arg.getCreateTime());
            assertNotNull(arg.getInputAt());         // inputAt 兜底为 nowDate
            assertEquals(Integer.valueOf(0), arg.getDeletedFlg());
            assertEquals(Integer.valueOf(0), arg.getReviewCount());
            assertEquals(Integer.valueOf(0), arg.getLitigationCount());
            return 1;
        });

        int rows = statService.insertXxgkReviewLitigationStat(s);
        assertEquals(1, rows);
        verify(mapper).insertXxgkReviewLitigationStat(s);
    }

    @Test
    @DisplayName("insert - 已有字段值不被覆盖")
    void testInsert_PreserveExisting() {
        XxgkReviewLitigationStat s = createStat(1L, "2026Q1");
        Date customInputAt = new Date(System.currentTimeMillis() - 3600_000);
        s.setInputAt(customInputAt);
        s.setDeletedFlg(0);

        when(mapper.insertXxgkReviewLitigationStat(any())).thenReturn(1);

        statService.insertXxgkReviewLitigationStat(s);

        verify(mapper).insertXxgkReviewLitigationStat(argThat(arg ->
            // inputAt 保留了调用方设置的值
            arg.getInputAt() == customInputAt &&
            // createTime 被 Service 设置了（不管调用方之前有没有）
            arg.getCreateTime() != null &&
            // reviewCount / litigationCount 保留原值
            Integer.valueOf(5).equals(arg.getReviewCount()) &&
            Integer.valueOf(2).equals(arg.getLitigationCount())
        ));
    }

    @Test
    @DisplayName("insert - 零值也算「存在」不被覆盖")
    void testInsert_ZeroValuesPreserved() {
        XxgkReviewLitigationStat s = createStat(1L, "2026Q1");
        s.setReviewCount(0);       // 复议 0 件
        s.setLitigationCount(0);   // 诉讼 0 件

        when(mapper.insertXxgkReviewLitigationStat(any())).thenReturn(1);

        statService.insertXxgkReviewLitigationStat(s);

        verify(mapper).insertXxgkReviewLitigationStat(argThat(arg ->
            Integer.valueOf(0).equals(arg.getReviewCount()) &&
            Integer.valueOf(0).equals(arg.getLitigationCount())
        ));
    }

    /* ====================== update ====================== */

    @Test
    @DisplayName("update - 自动填 updateTime")
    void testUpdate_SetsUpdateTime() {
        XxgkReviewLitigationStat s = createStat(1L, "2026Q1");
        when(mapper.updateXxgkReviewLitigationStat(any())).thenAnswer(inv -> {
            XxgkReviewLitigationStat arg = inv.getArgument(0);
            assertNotNull(arg.getUpdateTime());
            return 1;
        });

        int rows = statService.updateXxgkReviewLitigationStat(s);
        assertEquals(1, rows);
        verify(mapper).updateXxgkReviewLitigationStat(s);
    }

    /* ====================== delete ====================== */

    @Test
    @DisplayName("deleteXxgkReviewLitigationStatById - 单条逻辑删除")
    void testDeleteById() {
        when(mapper.deleteXxgkReviewLitigationStatById(1L, "admin")).thenReturn(1);

        int rows = statService.deleteXxgkReviewLitigationStatById(1L, "admin");
        assertEquals(1, rows);
        verify(mapper).deleteXxgkReviewLitigationStatById(1L, "admin");
    }

    @Test
    @DisplayName("deleteXxgkReviewLitigationStatByIds - 批量逻辑删除")
    void testDeleteByIds() {
        Long[] ids = {1L, 2L, 3L};
        when(mapper.deleteXxgkReviewLitigationStatByIds(ids, "admin")).thenReturn(3);

        int rows = statService.deleteXxgkReviewLitigationStatByIds(ids, "admin");
        assertEquals(3, rows);
    }

    /* ====================== checkStatPeriodCodeUnique ====================== */

    @Test
    @DisplayName("checkStatPeriodCodeUnique - mapper 返回 0 表示唯一 → true")
    void testCheckPeriodCode_Unique() {
        when(mapper.checkStatPeriodCodeUnique("2026Q4")).thenReturn(0);
        assertTrue(statService.checkStatPeriodCodeUnique("2026Q4"));
    }

    @Test
    @DisplayName("checkStatPeriodCodeUnique - mapper 返回 1 表示重复 → false")
    void testCheckPeriodCode_Duplicate() {
        when(mapper.checkStatPeriodCodeUnique("2026Q1")).thenReturn(1);
        assertFalse(statService.checkStatPeriodCodeUnique("2026Q1"));
    }
}
