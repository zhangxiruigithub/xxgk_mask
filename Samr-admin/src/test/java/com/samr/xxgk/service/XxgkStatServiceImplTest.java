package com.samr.xxgk.service;

import com.samr.xxgk.dto.stat.*;
import com.samr.xxgk.mapper.XxgkStatMapper;
import com.samr.xxgk.service.impl.XxgkStatServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * ============================================================================
 * XxgkStatServiceImpl 单元测试
 * ============================================================================
 * 对应源码：Samr-xxgk/src/main/java/com/samr/xxgk/service/impl/XxgkStatServiceImpl.java
 * Mapper 依赖：XxgkStatMapper（只有统计查询，无 CRUD）
 * 核心业务：从 Mapper 返回的 List<Map> 组装为前端图表友好的 DTO
 *           - buildPieResult: NAME/STATUS + COUNT → StatPieResult
 *           - statMonthlyApply: generateMonthSequence + 按月份补零
 *           - statSubjectCompletion: APPLICANT_TYPE 分发到不同槽位
 *           - statMonthlyUsage / statMonthlyInfoFormat: USAGE_ORDER/FORMAT_ORDER
 *             固定顺序 + 零矩阵填充 + 默认日期（null → 当年1/1 ~ 今天）
 * ============================================================================
 */
@ExtendWith(MockitoExtension.class)
class XxgkStatServiceImplTest {

    @Mock
    private XxgkStatMapper statMapper;

    @InjectMocks
    private XxgkStatServiceImpl statService;

    /* ====================== statApplicantType (饼图) ====================== */

    @Test
    @DisplayName("statApplicantType - mapper 返回多类别数据，正确组装饼图结构")
    void testStatApplicantType_Normal() {
        List<Map<String, Object>> raw = new ArrayList<>();
        Map<String, Object> row1 = new HashMap<>();
        row1.put("NAME", "公民");
        row1.put("COUNT", 120);
        raw.add(row1);
        Map<String, Object> row2 = new HashMap<>();
        row2.put("NAME", "法人");
        row2.put("COUNT", 35);
        raw.add(row2);

        when(statMapper.statApplicantType(2026, 10)).thenReturn(raw);

        StatPieResult result = statService.statApplicantType(2026, 10);

        assertNotNull(result);
        assertEquals(2, result.getSeries().size());
        assertEquals(2, result.getLegend().size());
        assertEquals(Integer.valueOf(155), result.getTotal());

        assertEquals("公民", result.getSeries().get(0).getName());
        assertEquals(Integer.valueOf(120), result.getSeries().get(0).getValue());
        assertEquals("法人", result.getSeries().get(1).getName());
        assertEquals(Integer.valueOf(35), result.getSeries().get(1).getValue());
    }

    @Test
    @DisplayName("statApplicantType - mapper 返回空列表，series/legend/total 全空/0")
    void testStatApplicantType_Empty() {
        when(statMapper.statApplicantType(2026, null)).thenReturn(Collections.emptyList());

        StatPieResult result = statService.statApplicantType(2026, null);

        assertNotNull(result);
        assertTrue(result.getSeries().isEmpty());
        assertTrue(result.getLegend().isEmpty());
        assertEquals(Integer.valueOf(0), result.getTotal());
    }

    /* ====================== statAnswerStatus (饼图) ====================== */

    @Test
    @DisplayName("statAnswerStatus - 读取 STATUS 字段而非 NAME")
    void testStatAnswerStatus_Normal() {
        List<Map<String, Object>> raw = new ArrayList<>();
        Map<String, Object> row = new HashMap<>();
        row.put("STATUS", "已答复");
        row.put("COUNT", 88);
        raw.add(row);

        when(statMapper.statAnswerStatus(2026, 9)).thenReturn(raw);

        StatPieResult result = statService.statAnswerStatus(2026, 9);

        assertNotNull(result);
        assertEquals(1, result.getSeries().size());
        assertEquals("已答复", result.getSeries().get(0).getName());
        assertEquals(Integer.valueOf(88), result.getSeries().get(0).getValue());
        assertEquals(Integer.valueOf(88), result.getTotal());
    }

    @Test
    @DisplayName("statAnswerStatus - NAME/STATUS 都没有时 name 为空字符串，不报错")
    void testStatAnswerStatus_NoNameField() {
        List<Map<String, Object>> raw = new ArrayList<>();
        Map<String, Object> row = new HashMap<>();
        // 既没有 NAME 也没有 STATUS
        row.put("COUNT", 5);
        raw.add(row);

        when(statMapper.statAnswerStatus(null, null)).thenReturn(raw);

        StatPieResult result = statService.statAnswerStatus(null, null);

        assertNotNull(result);
        assertEquals(1, result.getSeries().size());
        assertEquals("", result.getSeries().get(0).getName());
        assertEquals(Integer.valueOf(5), result.getSeries().get(0).getValue());
    }

    /* ====================== statMonthlyApply ====================== */

    @Test
    @DisplayName("statMonthlyApply - mapper 只返回部分月份，缺的补 0")
    void testStatMonthlyApply_PartialMonths() {
        List<Map<String, Object>> raw = new ArrayList<>();
        // 只有 1 月和 3 月有数据，2 月缺失
        raw.add(buildMonthlyRow("2026-01", 10, 8, 2));
        raw.add(buildMonthlyRow("2026-03", 15, 10, 5));

        when(statMapper.statMonthlyApply("2026-01", "2026-03")).thenReturn(raw);

        StatMonthlyTrendResult result = statService.statMonthlyApply("2026-01", "2026-03");

        assertEquals(Arrays.asList(1, 2, 3), result.getMonths());
        // 1 月：10/8/2
        assertEquals(Integer.valueOf(10), result.getTotal().get(0));
        assertEquals(Integer.valueOf(8), result.getAnswered().get(0));
        assertEquals(Integer.valueOf(2), result.getUnanswered().get(0));
        // 2 月：全 0（补零）
        assertEquals(Integer.valueOf(0), result.getTotal().get(1));
        assertEquals(Integer.valueOf(0), result.getAnswered().get(1));
        assertEquals(Integer.valueOf(0), result.getUnanswered().get(1));
        // 3 月：15/10/5
        assertEquals(Integer.valueOf(15), result.getTotal().get(2));
        // 年度合计
        assertEquals(Integer.valueOf(25), result.getYearTotal());
        assertEquals(Integer.valueOf(18), result.getYearAnswered());
    }

    @Test
    @DisplayName("statMonthlyApply - 跨年区间 generateMonthSequence 自动进位")
    void testStatMonthlyApply_CrossYear() {
        List<Map<String, Object>> raw = new ArrayList<>();
        raw.add(buildMonthlyRow("2026-12", 5, 3, 2));
        raw.add(buildMonthlyRow("2027-01", 8, 6, 2));

        when(statMapper.statMonthlyApply("2026-12", "2027-01")).thenReturn(raw);

        StatMonthlyTrendResult result = statService.statMonthlyApply("2026-12", "2027-01");

        assertEquals(Arrays.asList(12, 1), result.getMonths());
        assertEquals(Integer.valueOf(13), result.getYearTotal());
    }

    @Test
    @DisplayName("statMonthlyApply - mapper 返回空列表，全部补零")
    void testStatMonthlyApply_Empty() {
        when(statMapper.statMonthlyApply("2026-01", "2026-02")).thenReturn(Collections.emptyList());

        StatMonthlyTrendResult result = statService.statMonthlyApply("2026-01", "2026-02");

        assertEquals(Arrays.asList(1, 2), result.getMonths());
        assertEquals(Arrays.asList(0, 0), result.getTotal());
        assertEquals(Arrays.asList(0, 0), result.getAnswered());
        assertEquals(Arrays.asList(0, 0), result.getUnanswered());
        assertEquals(Integer.valueOf(0), result.getYearTotal());
        assertEquals(Integer.valueOf(0), result.getYearAnswered());
    }

    /* ====================== statSubjectCompletion ====================== */

    @Test
    @DisplayName("statSubjectCompletion - 三种主体类型正确分发，未知类型合并进汇总")
    void testStatSubjectCompletion_AllTypes() {
        List<Map<String, Object>> raw = new ArrayList<>();
        // 个人
        raw.add(buildSubjectRow("NATURAL", 100, 80, 20));
        // 企业
        raw.add(buildSubjectRow("CORP", 30, 25, 5));
        // 未知类型（兜底合并，验证 default 分支）
        raw.add(buildSubjectRow("UNKNOWN", 5, 3, 2));

        when(statMapper.statSubjectCompletion("2026-01-01", "2026-10-19")).thenReturn(raw);

        StatSubjectResult result = statService.statSubjectCompletion("2026-01-01", "2026-10-19");

        // 主体标签
        assertEquals(Arrays.asList("个人", "企业"), result.getSubjects());
        // 已完成/未完成 series 对应个人/企业
        assertEquals(Arrays.asList(80, 25), result.getCompleted());
        assertEquals(Arrays.asList(20, 5), result.getUncompleted());

        // 个人明细
        assertEquals(100, result.getPersonalTotal());
        assertEquals(80, result.getPersonalCompleted());
        assertEquals(20, result.getPersonalUncompleted());

        // 企业明细
        assertEquals(30, result.getEnterpriseTotal());
        assertEquals(25, result.getEnterpriseCompleted());
        assertEquals(5, result.getEnterpriseUncompleted());

        // 未知类型合并进汇总
        assertEquals(135, result.getTotal());         // 100+30+5
        assertEquals(108, result.getCompletedSum());   // 80+25+3
        assertEquals(27, result.getUncompletedSum());  // 20+5+2
    }

    @Test
    @DisplayName("statSubjectCompletion - NATURAL/CORP 全没有，未知类型合并进汇总")
    void testStatSubjectCompletion_OnlyOther() {
        List<Map<String, Object>> raw = new ArrayList<>();
        raw.add(buildSubjectRow("UNKNOWN", 10, 7, 3));

        when(statMapper.statSubjectCompletion("2026-01-01", "2026-10-19")).thenReturn(raw);

        StatSubjectResult result = statService.statSubjectCompletion("2026-01-01", "2026-10-19");

        assertEquals(Arrays.asList(0, 0), result.getCompleted());       // 个人/企业完成 = 0
        assertEquals(Arrays.asList(0, 0), result.getUncompleted());     // 个人/企业未完成 = 0
        assertEquals(0, result.getPersonalTotal());
        assertEquals(0, result.getEnterpriseTotal());
        // 未知类型合并进汇总
        assertEquals(10, result.getTotal());
        assertEquals(7, result.getCompletedSum());
        assertEquals(3, result.getUncompletedSum());
    }

    @Test
    @DisplayName("statSubjectCompletion - mapper 返回空，全部默认 0")
    void testStatSubjectCompletion_Empty() {
        when(statMapper.statSubjectCompletion("2026-01-01", "2026-10-19")).thenReturn(Collections.emptyList());

        StatSubjectResult result = statService.statSubjectCompletion("2026-01-01", "2026-10-19");

        assertEquals(Arrays.asList("个人", "企业"), result.getSubjects());
        assertEquals(Arrays.asList(0, 0), result.getCompleted());
        assertEquals(Arrays.asList(0, 0), result.getUncompleted());
        assertEquals(0, result.getTotal());
        assertEquals(0, result.getCompletedSum());
        assertEquals(0, result.getUncompletedSum());
    }

    /* ====================== statMonthlyUsage (用途月度堆叠) ====================== */

    @Test
    @DisplayName("statMonthlyUsage - 正常：按 USAGE_ORDER 固定顺序输出 series")
    void testStatMonthlyUsage_Normal() {
        List<Map<String, Object>> raw = new ArrayList<>();
        // 1 月生产需要 5 件、科研需要 2 件
        raw.add(buildUsageRow(1, "PRODUCTION", 5));
        raw.add(buildUsageRow(1, "RESEARCH", 2));
        // 1 月 SELF_INFO 和 LIVING 没有记录 → 应为 0

        when(statMapper.statMonthlyUsage("2026-01-01", "2026-01-31")).thenReturn(raw);

        StatMonthlyUsageResult result = statService.statMonthlyUsage("2026-01-01", "2026-01-31");

        assertEquals(Arrays.asList(1), result.getMonths());
        // USAGE_ORDER 固定顺序：科研需要[0] → 生活需要[1] → 生产需要[2] → 自身信息[3]
        assertEquals("科研需要", result.getLegend().get(0));
        assertEquals("生活需要", result.getLegend().get(1));
        assertEquals("生产需要", result.getLegend().get(2));
        assertEquals("自身信息", result.getLegend().get(3));

        // series[0] = 科研需要 → 2
        assertEquals(Integer.valueOf(2), result.getSeries().get(0).getData().get(0));
        // series[1] = 生活需要 → 0（补零）
        assertEquals(Integer.valueOf(0), result.getSeries().get(1).getData().get(0));
        // series[2] = 生产需要 → 5
        assertEquals(Integer.valueOf(5), result.getSeries().get(2).getData().get(0));
        // series[3] = 自身信息 → 0（补零）
        assertEquals(Integer.valueOf(0), result.getSeries().get(3).getData().get(0));

        // 年度合计
        assertEquals(Integer.valueOf(7), result.getYearTotal());
    }

    @Test
    @DisplayName("statMonthlyUsage - startDate/endDate 为空时自动填当年1/1 ~ 今天")
    void testStatMonthlyUsage_DefaultDate() {
        // 只要验证 mapper 被传入了合理的起始日期即可
        when(statMapper.statMonthlyUsage(anyString(), anyString())).thenReturn(Collections.emptyList());

        StatMonthlyUsageResult result = statService.statMonthlyUsage(null, null);

        assertNotNull(result);
        // 会生成当年 1 月到今天之间的月份
        assertTrue(result.getMonths().size() >= 1);
        verify(statMapper).statMonthlyUsage(argThat(s -> s.endsWith("-01-01")), anyString());
    }

    @Test
    @DisplayName("statMonthlyUsage - USAGE_CODE 为 null 时跳过该行")
    void testStatMonthlyUsage_NullCodeSkipped() {
        List<Map<String, Object>> raw = new ArrayList<>();
        raw.add(buildUsageRow(1, null, 99)); // 应被跳过

        when(statMapper.statMonthlyUsage("2026-01-01", "2026-01-31")).thenReturn(raw);

        StatMonthlyUsageResult result = statService.statMonthlyUsage("2026-01-01", "2026-01-31");

        // 全部 series 应该都是 0
        for (StatMonthlyUsageResult.Series s : result.getSeries()) {
            for (Integer v : s.getData()) {
                assertEquals(Integer.valueOf(0), v);
            }
        }
        assertEquals(Integer.valueOf(0), result.getYearTotal());
    }

    /* ====================== statMonthlyInfoFormat (获取信息方式堆叠) ====================== */

    @Test
    @DisplayName("statMonthlyInfoFormat - 按 FORMAT_ORDER 固定顺序输出 series")
    void testStatMonthlyInfoFormat_Normal() {
        List<Map<String, Object>> raw = new ArrayList<>();
        // 1 月邮件 3 件、邮寄 1 件
        raw.add(buildFormatRow(1, "EMAIL", 3));
        raw.add(buildFormatRow(1, "MAIL", 1));
        // 2 月在线 4 件
        raw.add(buildFormatRow(2, "ONLINE_REPLY", 4));

        when(statMapper.statMonthlyInfoFormat("2026-01-01", "2026-02-28")).thenReturn(raw);

        StatMonthlyUsageResult result = statService.statMonthlyInfoFormat("2026-01-01", "2026-02-28");

        assertEquals(Arrays.asList(1, 2), result.getMonths());
        // FORMAT_ORDER 固定顺序：电子邮件 → 当面领取 → 在线平台 → 邮寄
        assertEquals("电子邮件", result.getLegend().get(0));
        assertEquals("当面领取", result.getLegend().get(1));
        assertEquals("在线平台", result.getLegend().get(2));
        assertEquals("邮寄", result.getLegend().get(3));

        // series[0] 电子邮件: [3, 0]
        assertEquals(Integer.valueOf(3), result.getSeries().get(0).getData().get(0));
        assertEquals(Integer.valueOf(0), result.getSeries().get(0).getData().get(1));
        // series[2] 在线平台: [0, 4]
        assertEquals(Integer.valueOf(0), result.getSeries().get(2).getData().get(0));
        assertEquals(Integer.valueOf(4), result.getSeries().get(2).getData().get(1));
        // series[3] 邮寄: [1, 0]
        assertEquals(Integer.valueOf(1), result.getSeries().get(3).getData().get(0));

        assertEquals(Integer.valueOf(8), result.getYearTotal());
    }

    /* ====================== 工具：toInt 边界覆盖 ====================== */

    // 注：toInt 是私有方法，通过上面各统计方法间接覆盖
    // 但我们可以用已知场景验证 toInt 的 null / Number / 字符串解析路径
    @Test
    @DisplayName("toInt - COUNT 字段为 null 时返回 0（通过饼图间接覆盖）")
    void testToInt_Null() {
        List<Map<String, Object>> raw = new ArrayList<>();
        Map<String, Object> row = new HashMap<>();
        row.put("NAME", "test");
        row.put("COUNT", null);
        raw.add(row);

        when(statMapper.statApplicantType(any(), any())).thenReturn(raw);

        StatPieResult result = statService.statApplicantType(null, null);
        assertEquals(Integer.valueOf(0), result.getSeries().get(0).getValue());
        assertEquals(Integer.valueOf(0), result.getTotal());
    }

    @Test
    @DisplayName("toInt - COUNT 为字符串 '7' 时正确解析为 7")
    void testToInt_StringNumber() {
        List<Map<String, Object>> raw = new ArrayList<>();
        Map<String, Object> row = new HashMap<>();
        row.put("NAME", "test");
        row.put("COUNT", "7");  // 字符串数字（某些数据库驱动可能返回 String）
        raw.add(row);

        when(statMapper.statApplicantType(any(), any())).thenReturn(raw);

        StatPieResult result = statService.statApplicantType(null, null);
        assertEquals(Integer.valueOf(7), result.getSeries().get(0).getValue());
    }

    @Test
    @DisplayName("toInt - COUNT 为 Long 类型时正确取值")
    void testToInt_Long() {
        List<Map<String, Object>> raw = new ArrayList<>();
        Map<String, Object> row = new HashMap<>();
        row.put("NAME", "test");
        row.put("COUNT", 12345L);
        raw.add(row);

        when(statMapper.statApplicantType(any(), any())).thenReturn(raw);

        StatPieResult result = statService.statApplicantType(null, null);
        assertEquals(Integer.valueOf(12345), result.getSeries().get(0).getValue());
    }

    /* ====================== generateMonthSequence 边界 ====================== */

    @Test
    @DisplayName("statMonthlyApply - endMonth 精确等于 startMonth 时只返回 1 项")
    void testGenerateMonthSequence_SingleMonth() {
        List<Map<String, Object>> raw = new ArrayList<>();
        raw.add(buildMonthlyRow("2026-06", 20, 15, 5));

        when(statMapper.statMonthlyApply("2026-06", "2026-06")).thenReturn(raw);

        StatMonthlyTrendResult result = statService.statMonthlyApply("2026-06", "2026-06");

        assertEquals(1, result.getMonths().size());
        assertEquals(Integer.valueOf(6), result.getMonths().get(0));
    }

    // ======== 辅助：构造 List<Map> 原始行 ========

    private Map<String, Object> buildMonthlyRow(String month, int total, int answered, int unanswered) {
        Map<String, Object> m = new HashMap<>();
        m.put("MONTH", month);
        m.put("TOTAL", total);
        m.put("ANSWERED", answered);
        m.put("UNANSWERED", unanswered);
        return m;
    }

    private Map<String, Object> buildSubjectRow(String applicantType, int total, int completed, int uncompleted) {
        Map<String, Object> m = new HashMap<>();
        m.put("APPLICANT_TYPE", applicantType);
        m.put("TOTAL", total);
        m.put("COMPLETED", completed);
        m.put("UNCOMPLETED", uncompleted);
        return m;
    }

    private Map<String, Object> buildUsageRow(int monthNum, String usageCode, int count) {
        Map<String, Object> m = new HashMap<>();
        m.put("MONTH_NUM", monthNum);
        m.put("USAGE_CODE", usageCode);
        m.put("COUNT", count);
        return m;
    }

    private Map<String, Object> buildFormatRow(int monthNum, String formatCode, int count) {
        Map<String, Object> m = new HashMap<>();
        m.put("MONTH_NUM", monthNum);
        m.put("FORMAT_CODE", formatCode);
        m.put("COUNT", count);
        return m;
    }
}
