package com.samr.xxgk.mapper;

import com.samr.SamrApplication;
import com.samr.xxgk.domain.XxgkReviewLitigationStat;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * 复议诉讼统计 Mapper 测试类
 * 覆盖所有实体字段：
 * - 主键：id
 * - 统计周期：statYear, statPeriodType, statPeriodCode
 * - 统计数据：reviewCount, litigationCount
 * - 录入信息：inputUserId, inputUserName, inputAt
 * - 备注：remark
 * - 逻辑删除：deletedFlg, deletedAt
 *
 * @author samr
 */
@RunWith(SpringRunner.class)
@ActiveProfiles({"druid"})
@Transactional
@SpringBootTest(classes = SamrApplication.class)
public class XxgkReviewLitigationStatMapperTest {

    @Autowired
    private XxgkReviewLitigationStatMapper xxgkReviewLitigationStatMapper;

    /**
     * 创建完整字段的复议诉讼统计
     */
    private XxgkReviewLitigationStat createFullStat(Long id, int statYear, String periodType,
                                                    String periodCode, int reviewCount,
                                                    int litigationCount, String uniqueSuffix) {
        XxgkReviewLitigationStat stat = new XxgkReviewLitigationStat();
        if (id != null) stat.setId(id);
        stat.setStatYear(statYear);
        stat.setStatPeriodType(periodType);
        stat.setStatPeriodCode(periodCode);
        stat.setReviewCount(reviewCount);
        stat.setLitigationCount(litigationCount);
        stat.setInputUserId("LAW_" + uniqueSuffix);
        stat.setInputUserName("法规司录入员-" + uniqueSuffix);
        stat.setInputAt(new Date());
        stat.setDeletedFlg(0);
        stat.setCreateBy("test_stat");
        stat.setRemark("复议诉讼统计测试-" + uniqueSuffix);
        return stat;
    }

    // ==================== 新增测试 ====================

    /**
     * 测试新增复议诉讼统计 - 完整字段覆盖
     */
    @Test
    public void testInsertXxgkReviewLitigationStat_FullFields() {
        XxgkReviewLitigationStat stat = createFullStat(
                null, 2026, "QUARTER", "2026-Q2", 12, 5, "9101");

        int result = xxgkReviewLitigationStatMapper.insertXxgkReviewLitigationStat(stat);
        Assert.assertEquals("插入应成功", 1, result);
        Assert.assertNotNull("主键ID不应为空", stat.getId());
        Assert.assertTrue("主键ID应大于0", stat.getId() > 0);

        // 回读验证
        XxgkReviewLitigationStat saved = xxgkReviewLitigationStatMapper
                .selectXxgkReviewLitigationStatById(stat.getId());
        Assert.assertNotNull("回读不应为空", saved);
        Assert.assertEquals("statYear应为2026", Integer.valueOf(2026), saved.getStatYear());
        Assert.assertEquals("statPeriodType应为QUARTER", "QUARTER", saved.getStatPeriodType());
        Assert.assertEquals("statPeriodCode应为2026-Q2", "2026-Q2", saved.getStatPeriodCode());
        Assert.assertEquals("reviewCount应为12", Integer.valueOf(12), saved.getReviewCount());
        Assert.assertEquals("litigationCount应为5", Integer.valueOf(5), saved.getLitigationCount());
        Assert.assertEquals("inputUserId应为LAW_9101", "LAW_9101", saved.getInputUserId());
        Assert.assertEquals("inputUserName应为法规司录入员-9101",
                "法规司录入员-9101", saved.getInputUserName());
        Assert.assertNotNull("inputAt不应为空", saved.getInputAt());
        Assert.assertEquals("deletedFlg应为0", Integer.valueOf(0), saved.getDeletedFlg());
        Assert.assertEquals("创建人一致", "test_stat", saved.getCreateBy());

        System.out.println("完整字段统计数据插入验证通过，ID: " + stat.getId());
    }

    /**
     * 测试多种统计周期类型覆盖：YEAR / HALF_YEAR / QUARTER / MONTH / SPECIAL
     */
    @Test
    public void testInsertStat_VariousPeriodTypes() {
        String[][] configs = {
                {"YEAR", "2026-FULL", "100", "45"},
                {"HALF_YEAR", "2026-H1", "52", "22"},
                {"HALF_YEAR", "2026-H2", "48", "23"},
                {"QUARTER", "2026-Q1", "25", "10"},
                {"QUARTER", "2026-Q2", "27", "12"},
                {"QUARTER", "2026-Q3", "24", "11"},
                {"QUARTER", "2026-Q4", "24", "12"},
                {"MONTH", "2026-01", "8", "3"},
                {"MONTH", "2026-02", "7", "2"},
                {"MONTH", "2026-03", "10", "5"},
                {"SPECIAL", "2026-SPECIAL-01", "3", "1"},
        };
        for (int i = 0; i < configs.length; i++) {
            XxgkReviewLitigationStat stat = createFullStat(
                    null, 2026, configs[i][0], configs[i][1],
                    Integer.parseInt(configs[i][2]), Integer.parseInt(configs[i][3]),
                    "920" + i);
            int r = xxgkReviewLitigationStatMapper.insertXxgkReviewLitigationStat(stat);
            Assert.assertEquals("插入" + configs[i][1] + "应成功", 1, r);
        }
        System.out.println("多种统计周期类型覆盖完成，共" + configs.length + "条");
    }

    /**
     * 测试复议/诉讼数量边界值：0, 极大值
     */
    @Test
    public void testInsertStat_BoundaryCounts() {
        // 边界1：0复议 0诉讼
        XxgkReviewLitigationStat zero = createFullStat(
                null, 2026, "MONTH", "2026-00-ZERO", 0, 0, "9301");
        xxgkReviewLitigationStatMapper.insertXxgkReviewLitigationStat(zero);
        XxgkReviewLitigationStat zeroSaved = xxgkReviewLitigationStatMapper
                .selectXxgkReviewLitigationStatById(zero.getId());
        Assert.assertEquals(Integer.valueOf(0), zeroSaved.getReviewCount());
        Assert.assertEquals(Integer.valueOf(0), zeroSaved.getLitigationCount());

        // 边界2：较大值
        XxgkReviewLitigationStat large = createFullStat(
                null, 2026, "YEAR", "2099-FULL-LARGE",
                9999, 8888, "9302");
        xxgkReviewLitigationStatMapper.insertXxgkReviewLitigationStat(large);
        XxgkReviewLitigationStat largeSaved = xxgkReviewLitigationStatMapper
                .selectXxgkReviewLitigationStatById(large.getId());
        Assert.assertEquals(Integer.valueOf(9999), largeSaved.getReviewCount());
        Assert.assertEquals(Integer.valueOf(8888), largeSaved.getLitigationCount());
    }

    // ==================== 查询测试 ====================

    /**
     * 测试根据ID查询
     */
    @Test
    public void testSelectXxgkReviewLitigationStatById() {
        XxgkReviewLitigationStat stat = createFullStat(
                null, 2025, "QUARTER", "2025-Q4", 30, 15, "9401");
        xxgkReviewLitigationStatMapper.insertXxgkReviewLitigationStat(stat);

        XxgkReviewLitigationStat result = xxgkReviewLitigationStatMapper
                .selectXxgkReviewLitigationStatById(stat.getId());
        Assert.assertNotNull("查询结果不应为空", result);
        Assert.assertEquals("2025-Q4", result.getStatPeriodCode());
        Assert.assertEquals(Integer.valueOf(30), result.getReviewCount());
        Assert.assertEquals(Integer.valueOf(15), result.getLitigationCount());
    }

    /**
     * 测试根据ID查询 - 不存在
     */
    @Test
    public void testSelectXxgkReviewLitigationStatById_NotFound() {
        XxgkReviewLitigationStat result = xxgkReviewLitigationStatMapper
                .selectXxgkReviewLitigationStatById(999999L);
        Assert.assertNull("不存在的ID应返回null", result);
    }

    /**
     * 测试根据周期编码查询
     */
    @Test
    public void testSelectXxgkReviewLitigationStatByPeriodCode() {
        XxgkReviewLitigationStat stat = createFullStat(
                null, 2026, "MONTH", "2026-05-UNIQUE", 18, 9, "9501");
        xxgkReviewLitigationStatMapper.insertXxgkReviewLitigationStat(stat);

        XxgkReviewLitigationStat result = xxgkReviewLitigationStatMapper
                .selectXxgkReviewLitigationStatByPeriodCode("2026-05-UNIQUE");
        Assert.assertNotNull("周期编码查询应返回数据", result);
        Assert.assertEquals("周期编码应一致", "2026-05-UNIQUE", result.getStatPeriodCode());
        Assert.assertEquals(Integer.valueOf(18), result.getReviewCount());
        Assert.assertEquals(Integer.valueOf(9), result.getLitigationCount());
    }

    /**
     * 测试列表查询 - 多条件
     */
    @Test
    public void testSelectXxgkReviewLitigationStatList() {
        // 插入不同年份、类型的数据
        for (int i = 0; i < 4; i++) {
            XxgkReviewLitigationStat stat = createFullStat(
                    null,
                    (i % 2 == 0) ? 2025 : 2026,
                    (i < 2) ? "QUARTER" : "MONTH",
                    "PCODE-" + i,
                    10 + i, 5 + i,
                    "960" + i);
            xxgkReviewLitigationStatMapper.insertXxgkReviewLitigationStat(stat);
        }

        // 查询2025年 + QUARTER
        XxgkReviewLitigationStat query = new XxgkReviewLitigationStat();
        query.setStatYear(2025);
        query.setStatPeriodType("QUARTER");
        List<XxgkReviewLitigationStat> list = xxgkReviewLitigationStatMapper
                .selectXxgkReviewLitigationStatList(query);
        Assert.assertTrue("2025年QUARTER至少1条", list.size() >= 1);
        for (XxgkReviewLitigationStat s : list) {
            Assert.assertEquals(Integer.valueOf(2025), s.getStatYear());
            Assert.assertEquals("QUARTER", s.getStatPeriodType());
        }
    }

    /**
     * 测试周期编码唯一性校验
     */
    @Test
    public void testCheckStatPeriodCodeUnique() {
        XxgkReviewLitigationStat stat = createFullStat(
                null, 2026, "QUARTER", "UNIQUE-CHECK-2026Q3",
                10, 4, "9701");
        xxgkReviewLitigationStatMapper.insertXxgkReviewLitigationStat(stat);

        int count1 = xxgkReviewLitigationStatMapper.checkStatPeriodCodeUnique("UNIQUE-CHECK-2026Q3");
        Assert.assertTrue("已存在的编码应返回>0", count1 > 0);

        int count2 = xxgkReviewLitigationStatMapper.checkStatPeriodCodeUnique("NON-EXISTENT-CODE");
        Assert.assertEquals("不存在的编码应返回0", 0, count2);
    }

    // ==================== 更新测试 ====================

    /**
     * 测试修改统计数据 - 调整数据+修改录入信息
     */
    @Test
    public void testUpdateXxgkReviewLitigationStat() {
        XxgkReviewLitigationStat stat = createFullStat(
                null, 2026, "QUARTER", "2026-Q1-UPD", 10, 5, "9801");
        xxgkReviewLitigationStatMapper.insertXxgkReviewLitigationStat(stat);
        Long id = stat.getId();

        XxgkReviewLitigationStat update = new XxgkReviewLitigationStat();
        update.setId(id);
        update.setReviewCount(15);       // 复议数量修正
        update.setLitigationCount(8);   // 诉讼数量修正
        update.setInputUserId("LAW_9801-UPD");
        update.setInputUserName("法规司录入员-修正");
        update.setInputAt(new Date());
        update.setRemark("数据复核，复议+5件，诉讼+3件");
        update.setUpdateBy("law_admin");

        int result = xxgkReviewLitigationStatMapper.updateXxgkReviewLitigationStat(update);
        Assert.assertEquals("更新应成功", 1, result);

        XxgkReviewLitigationStat updated = xxgkReviewLitigationStatMapper
                .selectXxgkReviewLitigationStatById(id);
        Assert.assertEquals("复议数应为15", Integer.valueOf(15), updated.getReviewCount());
        Assert.assertEquals("诉讼数应为8", Integer.valueOf(8), updated.getLitigationCount());
        Assert.assertEquals("录入人ID应更新", "LAW_9801-UPD", updated.getInputUserId());
        Assert.assertEquals("录入人姓名应更新", "法规司录入员-修正", updated.getInputUserName());
    }

    // ==================== 删除测试 ====================

    /**
     * 测试单个删除复议诉讼统计
     * 覆盖字段：deletedFlg, deletedAt
     */
    @Test
    public void testDeleteXxgkReviewLitigationStatById() {
        XxgkReviewLitigationStat stat = createFullStat(
                null, 2026, "MONTH", "2026-09-DEL", 6, 2, "9901");
        xxgkReviewLitigationStatMapper.insertXxgkReviewLitigationStat(stat);
        Long id = stat.getId();

        // 删除前验证：IncludeDeleted能查到，deletedFlg=0
        XxgkReviewLitigationStat before = xxgkReviewLitigationStatMapper
                .selectXxgkReviewLitigationStatByIdIncludeDeleted(id);
        Assert.assertNotNull("删除前应存在", before);
        Assert.assertEquals("删除前 deletedFlg 应为0", Integer.valueOf(0), before.getDeletedFlg());
        Assert.assertNull("删除前 deletedAt 应为null", before.getDeletedAt());

        int result = xxgkReviewLitigationStatMapper.deleteXxgkReviewLitigationStatById(id, "test_admin");
        Assert.assertEquals("删除应成功", 1, result);

        // 验证1：常规查询返回null（DELETED_FLG=0过滤生效）
        Assert.assertNull("删除后常规查询应为null",
                xxgkReviewLitigationStatMapper.selectXxgkReviewLitigationStatById(id));

        // 验证2：IncludeDeleted能查到，deletedFlg=1，deletedAt不为空
        XxgkReviewLitigationStat record = xxgkReviewLitigationStatMapper
                .selectXxgkReviewLitigationStatByIdIncludeDeleted(id);
        Assert.assertNotNull("逻辑删除后记录仍应存在", record);
        Assert.assertEquals("逻辑删除后 deletedFlg 应为1", Integer.valueOf(1), record.getDeletedFlg());
        Assert.assertNotNull("逻辑删除后 deletedAt 应不为空", record.getDeletedAt());

        System.out.println("单个复议诉讼统计逻辑删除验证通过，含deletedFlg/deletedAt字段检查");
    }

    /**
     * 测试批量删除复议诉讼统计
     * 覆盖字段：deletedFlg, deletedAt
     */
    @Test
    public void testDeleteXxgkReviewLitigationStatByIds() {
        Long[] ids = new Long[3];
        for (int i = 0; i < 3; i++) {
            XxgkReviewLitigationStat stat = createFullStat(
                    null, 2026, "MONTH", "BATCH-DEL-" + i,
                    i + 1, i, "991" + i);
            xxgkReviewLitigationStatMapper.insertXxgkReviewLitigationStat(stat);
            ids[i] = stat.getId();
        }

        int result = xxgkReviewLitigationStatMapper.deleteXxgkReviewLitigationStatByIds(ids, "test_admin");
        Assert.assertEquals("批量删除应删除3条", 3, result);

        for (Long id : ids) {
            // 验证1：常规查询返回null
            Assert.assertNull("已删除的id=" + id + "常规查询应返回null",
                    xxgkReviewLitigationStatMapper.selectXxgkReviewLitigationStatById(id));

            // 验证2：IncludeDeleted能查到，deletedFlg=1，deletedAt不为空
            XxgkReviewLitigationStat record = xxgkReviewLitigationStatMapper
                    .selectXxgkReviewLitigationStatByIdIncludeDeleted(id);
            Assert.assertNotNull("逻辑删除后记录仍应存在, id=" + id, record);
            Assert.assertEquals("逻辑删除后 deletedFlg 应为1, id=" + id,
                    Integer.valueOf(1), record.getDeletedFlg());
            Assert.assertNotNull("逻辑删除后 deletedAt 应不为空, id=" + id,
                    record.getDeletedAt());
        }

        System.out.println("批量复议诉讼统计逻辑删除验证通过，3条全部含deletedFlg/deletedAt字段检查");
    }

    // ==================== 业务场景测试 ====================

    /**
     * 测试一年四个季度统计完整流程
     */
    @Test
    public void testFullYearQuarterlyStats() {
        // 录入四个季度
        String[] codes = {"2026-Q1", "2026-Q2", "2026-Q3", "2026-Q4"};
        int[] reviews = {15, 20, 18, 22};
        int[] lits = {6, 8, 7, 9};

        for (int i = 0; i < 4; i++) {
            XxgkReviewLitigationStat stat = createFullStat(
                    null, 2026, "QUARTER", codes[i],
                    reviews[i], lits[i], "FY" + i);
            xxgkReviewLitigationStatMapper.insertXxgkReviewLitigationStat(stat);
        }

        // 验证全年汇总
        XxgkReviewLitigationStat query = new XxgkReviewLitigationStat();
        query.setStatYear(2026);
        query.setStatPeriodType("QUARTER");
        List<XxgkReviewLitigationStat> yearList = xxgkReviewLitigationStatMapper
                .selectXxgkReviewLitigationStatList(query);
        Assert.assertEquals("应返回4个季度", 4, yearList.size());

        int totalReview = 0, totalLitigation = 0;
        for (XxgkReviewLitigationStat s : yearList) {
            totalReview += s.getReviewCount();
            totalLitigation += s.getLitigationCount();
        }
        Assert.assertEquals("全年复议总数=15+20+18+22=75", 75, totalReview);
        Assert.assertEquals("全年诉讼总数=6+8+7+9=30", 30, totalLitigation);

        // 修正Q3数据（复核后）
        Long q3Id = null;
        for (XxgkReviewLitigationStat s : yearList) {
            if ("2026-Q3".equals(s.getStatPeriodCode())) q3Id = s.getId();
        }
        Assert.assertNotNull("Q3 ID应存在", q3Id);
        XxgkReviewLitigationStat upd = new XxgkReviewLitigationStat();
        upd.setId(q3Id);
        upd.setReviewCount(21);
        upd.setLitigationCount(10);
        upd.setRemark("Q3数据复核，增加3件复议3件诉讼");
        xxgkReviewLitigationStatMapper.updateXxgkReviewLitigationStat(upd);

        // 验证Q4后清理：删除Q1
        Long q1Id = null;
        for (XxgkReviewLitigationStat s : yearList) {
            if ("2026-Q1".equals(s.getStatPeriodCode())) q1Id = s.getId();
        }
        xxgkReviewLitigationStatMapper.deleteXxgkReviewLitigationStatById(q1Id, "test_admin");
        Assert.assertNull("Q1已删除，应查不到",
                xxgkReviewLitigationStatMapper.selectXxgkReviewLitigationStatById(q1Id));

        System.out.println("全年季度统计完整流程测试通过");
    }
}
