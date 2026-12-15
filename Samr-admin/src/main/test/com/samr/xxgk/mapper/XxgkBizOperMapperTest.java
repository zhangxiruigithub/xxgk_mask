package com.samr.xxgk.mapper;

import com.samr.SamrApplication;
import com.samr.xxgk.domain.XxgkBizOper;
import com.samr.xxgk.dto.XxgkBizOperDto;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 业务操作日志 Mapper 测试类
 *
 * @author samr
 */
@RunWith(SpringRunner.class)
@ActiveProfiles({"druid"})
@Transactional
@SpringBootTest(classes = SamrApplication.class)
public class XxgkBizOperMapperTest {

    @Autowired
    private XxgkBizOperMapper xxgkBizOperMapper;

    private LocalDateTime baseTime;
    private LocalDateTime timePlus1Hour;
    private LocalDateTime timePlus2Hour;
    private LocalDateTime timePlus3Hour;

    private static final String TEST_APPLY_NO = "XXGK-2026-2001";
    private static final String TEST_ORDER_NO = "BL-2026-2001";
    private static final String TEST_APPLY_NO_2 = "XXGK-2026-2002";
    private static final String TEST_ORDER_NO_2 = "BL-2026-2002";

    @Before
    public void setUp() {
        baseTime = LocalDateTime.of(2026, 8, 12, 9, 0, 0);
        timePlus1Hour = baseTime.plusHours(1);
        timePlus2Hour = baseTime.plusHours(2);
        timePlus3Hour = baseTime.plusHours(3);
    }

    /**
     * 创建通用操作日志测试数据
     */
    private XxgkBizOper createBaseBizOper(String operType, String operCategory,
                                          String beforeStatus, String afterStatus,
                                          LocalDateTime operAt,
                                          String applyNo, String orderNo,
                                          String uniqueSuffix) {
        XxgkBizOper oper = new XxgkBizOper();
        oper.setApplyNo(applyNo);
        oper.setOrderNo(orderNo);
        oper.setOperType(operType);
        oper.setOperCategory(operCategory);
        oper.setBeforeStatus(beforeStatus);
        oper.setAfterStatus(afterStatus);
        oper.setOperAt(operAt);
        oper.setOperUserId("U1000" + uniqueSuffix);
        oper.setOperUserName("测试用户" + uniqueSuffix);
        oper.setRemark("操作日志测试数据-" + uniqueSuffix);
        oper.setFileRequired(0);
        oper.setFileStatus("NOT_REQUIRED");
        oper.setDisplayFlg(1);
        oper.setBizColumn1("BIZ1_" + uniqueSuffix);
        oper.setBizColumn2("BIZ2_" + uniqueSuffix);
        oper.setBizColumn3("BIZ3_" + uniqueSuffix);
        oper.setDeletedFlg(0);
        return oper;
    }

    // ==================== 新增测试 ====================

    /**
     * 测试新增操作日志 - 完整字段
     */
    @Test
    public void testInsertFull() {
        XxgkBizOper oper = createBaseBizOper(
                "FORM_REVIEW_PASS", "FORM_REVIEW",
                "PENDING_REVIEW", "REVIEW_PASS",
                baseTime,
                TEST_APPLY_NO, TEST_ORDER_NO, "3001");

        int result = xxgkBizOperMapper.insert(oper);
        Assert.assertEquals("插入操作应该成功", 1, result);
        Assert.assertNotNull("主键ID不应该为空", oper.getId());
        Assert.assertTrue("主键ID应该大于0", oper.getId() > 0);

        System.out.println("插入操作日志成功，ID: " + oper.getId() + ", operType: " + oper.getOperType());
    }

    /**
     * 测试新增操作日志 - 带附件上传需求
     */
    @Test
    public void testInsertWithFileRequired() {
        XxgkBizOper oper = createBaseBizOper(
                "UPLOAD_SUPPLY_DOC", "UPLOAD_DOC",
                "SUPP_NOTICING", "SUPP_DOC_UPLOADED",
                timePlus1Hour,
                TEST_APPLY_NO, TEST_ORDER_NO, "3002");
        oper.setFileRequired(1);
        oper.setFileStatus("PENDING"); // 附件待上传

        int result = xxgkBizOperMapper.insert(oper);
        Assert.assertEquals("插入操作应该成功", 1, result);

        XxgkBizOper saved = xxgkBizOperMapper.selectById(oper.getId());
        Assert.assertEquals("应需上传文件", Integer.valueOf(1), saved.getFileRequired());
        Assert.assertEquals("文件状态应为待上传", "PENDING", saved.getFileStatus());
    }

    /**
     * 测试新增操作日志 - 显示标记为0（仅后台可见）
     */
    @Test
    public void testInsertHiddenOper() {
        XxgkBizOper oper = createBaseBizOper(
                "MANUAL_INTERVENE", "MANUAL",
                "HANDLING", "HANDLING",
                baseTime,
                TEST_APPLY_NO, TEST_ORDER_NO, "3003");
        oper.setDisplayFlg(0); // 管理员手动干预，不对外展示

        int result = xxgkBizOperMapper.insert(oper);
        Assert.assertEquals("插入操作应该成功", 1, result);

        XxgkBizOper saved = xxgkBizOperMapper.selectById(oper.getId());
        Assert.assertEquals("显示标记应为0（隐藏）", Integer.valueOf(0), saved.getDisplayFlg());
    }

    // ==================== 查询测试 ====================

    /**
     * 测试根据ID查询操作日志
     */
    @Test
    public void testSelectById() {
        XxgkBizOper oper = createBaseBizOper(
                "FIRST_TRIAL_PASS", "FIRST_TRIAL",
                "REVIEW_PASS", "TRIAL_PASS",
                timePlus1Hour,
                TEST_APPLY_NO, TEST_ORDER_NO, "3010");
        xxgkBizOperMapper.insert(oper);

        XxgkBizOper result = xxgkBizOperMapper.selectById(oper.getId());
        Assert.assertNotNull("查询结果不应为空", result);
        Assert.assertEquals("申请单号应一致", TEST_APPLY_NO, result.getApplyNo());
        Assert.assertEquals("办理单号应一致", TEST_ORDER_NO, result.getOrderNo());
        Assert.assertEquals("操作类型应一致", "FIRST_TRIAL_PASS", result.getOperType());
        Assert.assertEquals("操作大类应一致", "FIRST_TRIAL", result.getOperCategory());
        Assert.assertEquals("操作前状态应一致", "REVIEW_PASS", result.getBeforeStatus());
        Assert.assertEquals("操作后状态应一致", "TRIAL_PASS", result.getAfterStatus());
        Assert.assertEquals("操作人ID应一致", "U10003010", result.getOperUserId());
        Assert.assertEquals("操作人姓名应一致", "测试用户3010", result.getOperUserName());
        Assert.assertEquals("显示标记应为1", Integer.valueOf(1), result.getDisplayFlg());
        Assert.assertEquals("逻辑删除标记应为0", Integer.valueOf(0), result.getDeletedFlg());
        Assert.assertNotNull("操作时间应不为空", result.getOperAt());
    }

    /**
     * 测试根据 applyNo 查询操作日志
     */
    @Test
    public void testSelectByApplyNo() {
        // 为同一申请单插入多条操作日志
        String[] types = {
                "FORM_REVIEW_PASS", "FIRST_TRIAL_PASS", "BIND_OA_INFO", "UPLOAD_ANSWER_DOC"
        };
        String[] cats = {"FORM_REVIEW", "FIRST_TRIAL", "OA_BIND", "UPLOAD_DOC"};
        String[] befores = {"PENDING_REVIEW", "REVIEW_PASS", "TRIAL_PASS", "HANDLING"};
        String[] afters = {"REVIEW_PASS", "TRIAL_PASS", "OA_BOUND", "ANSWERED"};
        LocalDateTime[] times = {baseTime, timePlus1Hour, timePlus2Hour, timePlus3Hour};

        for (int i = 0; i < types.length; i++) {
            XxgkBizOper oper = createBaseBizOper(
                    types[i], cats[i], befores[i], afters[i],
                    times[i], TEST_APPLY_NO, TEST_ORDER_NO, "302" + i);
            xxgkBizOperMapper.insert(oper);
        }

        // 再插入一条不同申请单的
        XxgkBizOper otherOper = createBaseBizOper(
                "FORM_REVIEW_PASS", "FORM_REVIEW",
                "PENDING_REVIEW", "REVIEW_PASS",
                baseTime, TEST_APPLY_NO_2, TEST_ORDER_NO_2, "3029");
        xxgkBizOperMapper.insert(otherOper);

        // 查询按申请号，应返回4条，按时间倒序
        List<XxgkBizOper> list = xxgkBizOperMapper.selectByApplyNo(TEST_APPLY_NO);
        Assert.assertEquals("应返回4条该申请单的操作日志", 4, list.size());
        // 验证倒序（最后一条操作类型应该是 UPLOAD_ANSWER_DOC）
        Assert.assertEquals("应按时间倒序，第一条应为最晚的操作",
                "UPLOAD_ANSWER_DOC", list.get(0).getOperType());
        Assert.assertEquals("应按时间倒序，最后一条应为最早的操作",
                "FORM_REVIEW_PASS", list.get(3).getOperType());

        // 查询另一个申请单
        List<XxgkBizOper> list2 = xxgkBizOperMapper.selectByApplyNo(TEST_APPLY_NO_2);
        Assert.assertEquals("应只返回1条另一个申请单的日志", 1, list2.size());
    }

    /**
     * 测试根据 orderNo 查询操作日志
     */
    @Test
    public void testSelectByOrderNo() {
        // 同一 orderNo 插入3条操作
        for (int i = 0; i < 3; i++) {
            XxgkBizOper oper = createBaseBizOper(
                    "TYPE_" + i, "CAT_" + i,
                    "S_" + i, "S_" + (i + 1),
                    baseTime.plusMinutes(30L * i),
                    TEST_APPLY_NO, TEST_ORDER_NO, "303" + i);
            xxgkBizOperMapper.insert(oper);
        }

        // 另一个 orderNo 插入1条
        XxgkBizOper otherOper = createBaseBizOper(
                "TYPE_X", "CAT_X", "SA", "SB",
                baseTime,
                TEST_APPLY_NO_2, TEST_ORDER_NO_2, "3039");
        xxgkBizOperMapper.insert(otherOper);

        List<XxgkBizOper> list = xxgkBizOperMapper.selectByOrderNo(TEST_ORDER_NO);
        Assert.assertEquals("应返回3条该办理单的操作日志", 3, list.size());
        // 时间倒序验证（最晚的在第一条）
        Assert.assertEquals("第一条应为最晚的TYPE_2", "TYPE_2", list.get(0).getOperType());

        List<XxgkBizOper> list2 = xxgkBizOperMapper.selectByOrderNo(TEST_ORDER_NO_2);
        Assert.assertEquals("应只返回1条另一个办理单的日志", 1, list2.size());
    }

    /**
     * 测试 selectList 多条件查询 - 按 operCategory 精确匹配
     */
    @Test
    public void testSelectListByOperCategory() {
        String[] cats = {"FORM_REVIEW", "FORM_REVIEW", "FIRST_TRIAL", "UPLOAD_DOC", "OA_BIND"};
        for (int i = 0; i < cats.length; i++) {
            XxgkBizOper oper = createBaseBizOper(
                    "OP_" + i, cats[i],
                    "A" + i, "B" + i,
                    baseTime.plusMinutes(i * 15),
                    TEST_APPLY_NO, TEST_ORDER_NO, "304" + i);
            xxgkBizOperMapper.insert(oper);
        }

        XxgkBizOperDto query = new XxgkBizOperDto();
        query.setOperCategory("FORM_REVIEW");

        List<XxgkBizOper> list = xxgkBizOperMapper.selectList(query);
        Assert.assertEquals("FORM_REVIEW大类应返回2条记录", 2, list.size());
    }

    /**
     * 测试 selectList 多条件查询 - 按 operUserName 模糊匹配
     */
    @Test
    public void testSelectListByOperUserNameLike() {
        String[] names = {"张三", "李四", "张晓明", "王五", "张丽"};
        for (int i = 0; i < names.length; i++) {
            XxgkBizOper oper = createBaseBizOper(
                    "OP_" + i, "CAT_" + i,
                    "S0", "S1",
                    baseTime.plusMinutes(i * 10),
                    TEST_APPLY_NO, TEST_ORDER_NO, "305" + i);
            oper.setOperUserName(names[i]);
            xxgkBizOperMapper.insert(oper);
        }

        XxgkBizOperDto query = new XxgkBizOperDto();
        query.setOperUserName("张");

        List<XxgkBizOper> list = xxgkBizOperMapper.selectList(query);
        Assert.assertEquals("姓张的操作人应返回3条（张三/张晓明/张丽）", 3, list.size());
    }

    /**
     * 测试 selectList 多条件查询 - 按 displayFlg 过滤
     */
    @Test
    public void testSelectListByDisplayFlg() {
        // 5条可见 + 3条隐藏
        for (int i = 0; i < 8; i++) {
            XxgkBizOper oper = createBaseBizOper(
                    "OP_" + i, "CAT_" + i,
                    "A" + i, "B" + i,
                    baseTime.plusMinutes(i * 10),
                    TEST_APPLY_NO, TEST_ORDER_NO, "306" + i);
            oper.setDisplayFlg(i < 5 ? 1 : 0);
            xxgkBizOperMapper.insert(oper);
        }

        XxgkBizOperDto query = new XxgkBizOperDto();
        query.setDisplayFlg(1);

        List<XxgkBizOper> list = xxgkBizOperMapper.selectList(query);
        Assert.assertEquals("可见记录应返回5条", 5, list.size());
    }

    /**
     * 测试 selectList 多条件查询 - 按 fileStatus 过滤
     */
    @Test
    public void testSelectListByFileStatus() {
        String[] statuses = {"NOT_UPLOADED", "PENDING", "UPLOADED", "NOT_REQUIRED", "UPLOADED"};
        for (int i = 0; i < statuses.length; i++) {
            XxgkBizOper oper = createBaseBizOper(
                    "OP_" + i, "CAT_" + i,
                    "A" + i, "B" + i,
                    baseTime.plusMinutes(i * 10),
                    TEST_APPLY_NO, TEST_ORDER_NO, "307" + i);
            oper.setFileStatus(statuses[i]);
            xxgkBizOperMapper.insert(oper);
        }

        XxgkBizOperDto query = new XxgkBizOperDto();
        query.setFileStatus("UPLOADED");

        List<XxgkBizOper> list = xxgkBizOperMapper.selectList(query);
        Assert.assertEquals("UPLOADED状态应返回2条", 2, list.size());
    }

    /**
     * 测试 selectList 多条件查询 - 按 beginOperAt / endOperAt 时间范围
     */
    @Test
    public void testSelectListByOperAtRange() {
        // 分布在4个时间点
        LocalDateTime[] times = {
                baseTime.minusDays(1),  // 昨天
                baseTime,               // 今天9点
                timePlus2Hour,          // 今天11点
                baseTime.plusDays(1)    // 明天
        };
        for (int i = 0; i < times.length; i++) {
            XxgkBizOper oper = createBaseBizOper(
                    "OP_" + i, "CAT_" + i,
                    "A" + i, "B" + i,
                    times[i],
                    TEST_APPLY_NO, TEST_ORDER_NO, "308" + i);
            xxgkBizOperMapper.insert(oper);
        }

        // 查询今天 09:00 ~ 12:00 之间
        XxgkBizOperDto query = new XxgkBizOperDto();
        query.setBeginOperAt(baseTime);
        query.setEndOperAt(baseTime.plusHours(3)); // 今天12点

        List<XxgkBizOper> list = xxgkBizOperMapper.selectList(query);
        Assert.assertEquals("时间范围内应返回2条（9点和11点）", 2, list.size());
    }

    /**
     * 测试 selectList 多条件查询 - 组合条件
     */
    @Test
    public void testSelectListCombinedConditions() {
        // 组合场景：查某申请单 + 某操作大类 + 某显示标记
        String applyA = "XXGK-2026-2101";
        String applyB = "XXGK-2026-2102";
        String[] configs = {
                // applyNo, category, displayFlg, suffix
                applyA + ",FORM_REVIEW,1,3091",
                applyA + ",FORM_REVIEW,1,3092",
                applyA + ",FIRST_TRIAL,1,3093",
                applyA + ",FORM_REVIEW,0,3094", // 隐藏
                applyB + ",FORM_REVIEW,1,3095", // 另一个申请单
        };
        for (String cfg : configs) {
            String[] parts = cfg.split(",");
            XxgkBizOper oper = createBaseBizOper(
                    "OP_" + parts[3], parts[1],
                    "S0", "S1",
                    baseTime,
                    parts[0], "BL-TEST-" + parts[3], parts[3]);
            oper.setDisplayFlg(Integer.parseInt(parts[2]));
            xxgkBizOperMapper.insert(oper);
        }

        XxgkBizOperDto query = new XxgkBizOperDto();
        query.setApplyNo(applyA);
        query.setOperCategory("FORM_REVIEW");
        query.setDisplayFlg(1);

        List<XxgkBizOper> list = xxgkBizOperMapper.selectList(query);
        Assert.assertEquals("组合条件应匹配2条记录", 2, list.size());
    }

    // ==================== 更新测试 ====================

    /**
     * 测试更新操作日志 - 更新文件状态为已上传
     */
    @Test
    public void testUpdateFileStatus() {
        XxgkBizOper oper = createBaseBizOper(
                "UPLOAD_SUPPLY_DOC", "UPLOAD_DOC",
                "SUPP_NOTICING", "SUPP_DOC_UPLOADED",
                baseTime,
                TEST_APPLY_NO, TEST_ORDER_NO, "3100");
        oper.setFileRequired(1);
        oper.setFileStatus("PENDING");
        xxgkBizOperMapper.insert(oper);
        Long id = oper.getId();

        // 模拟管理员上传文件后，更新状态
        XxgkBizOper update = new XxgkBizOper();
        update.setId(id);
        update.setFileStatus("UPLOADED");
        update.setBizColumn1("上传补正材料.pdf");
        update.setRemark("已上传补正材料");

        int result = xxgkBizOperMapper.update(update);
        Assert.assertEquals("更新操作应该成功", 1, result);

        XxgkBizOper updated = xxgkBizOperMapper.selectById(id);
        Assert.assertEquals("文件状态应为已上传", "UPLOADED", updated.getFileStatus());
        Assert.assertEquals("业务字段1应已更新", "上传补正材料.pdf", updated.getBizColumn1());
    }

    // ==================== 逻辑删除测试 ====================

    /**
     * 测试单个逻辑删除操作日志
     * 验证：记录仍存在，但 DELETED_FLG=1 且常规查询查不到
     */
    @Test
    public void testDeleteById() {
        XxgkBizOper oper = createBaseBizOper(
                "UPLOAD_CONSULT_DOC", "UPLOAD_DOC",
                "S0", "S1",
                baseTime,
                TEST_APPLY_NO, TEST_ORDER_NO, "3110");
        xxgkBizOperMapper.insert(oper);
        Long id = oper.getId();

        // 删除前验证
        XxgkBizOper before = xxgkBizOperMapper.selectByIdIncludeDeleted(id);
        Assert.assertNotNull("删除前记录应存在", before);
        Assert.assertEquals("删除前 DELETED_FLG 应为0", Integer.valueOf(0), before.getDeletedFlg());

        // 执行删除
        int result = xxgkBizOperMapper.deleteById(id, "test_admin");
        Assert.assertEquals("删除操作应该成功", 1, result);

        // 验证1：常规查询应返回null（DELETED_FLG=0过滤生效）
        XxgkBizOper deleted = xxgkBizOperMapper.selectById(id);
        Assert.assertNull("已逻辑删除的记录在常规查询中应返回null", deleted);

        // 验证2：包含逻辑删除的查询应能查到
        XxgkBizOper record = xxgkBizOperMapper.selectByIdIncludeDeleted(id);
        Assert.assertNotNull("逻辑删除后记录仍应存在于数据库中", record);
        Assert.assertEquals("DELETED_FLG 应为1", Integer.valueOf(1), record.getDeletedFlg());
        Assert.assertNotNull("删除时间应被记录", record.getDeletedAt());
    }

    /**
     * 测试批量逻辑删除操作日志
     */
    @Test
    public void testDeleteByIds() {
        Long[] ids = new Long[3];
        for (int i = 0; i < 3; i++) {
            XxgkBizOper oper = createBaseBizOper(
                    "OP_" + i, "CAT_" + i,
                    "A" + i, "B" + i,
                    baseTime,
                    TEST_APPLY_NO, TEST_ORDER_NO, "312" + i);
            xxgkBizOperMapper.insert(oper);
            ids[i] = oper.getId();
        }

        int result = xxgkBizOperMapper.deleteByIds(ids, "test_admin");
        Assert.assertEquals("批量删除应删除3条记录", 3, result);

        for (Long id : ids) {
            // 验证1：常规查询查不到
            XxgkBizOper deleted = xxgkBizOperMapper.selectById(id);
            Assert.assertNull("常规查询应返回null, id=" + id, deleted);

            // 验证2：绕过DELETED_FLG过滤能查到
            XxgkBizOper record = xxgkBizOperMapper.selectByIdIncludeDeleted(id);
            Assert.assertNotNull("记录应仍存在", record);
            Assert.assertEquals("DELETED_FLG应为1, id=" + id, Integer.valueOf(1), record.getDeletedFlg());
            Assert.assertNotNull("删除时间应被记录, id=" + id, record.getDeletedAt());
        }
    }

    // ==================== 业务场景测试 ====================

    /**
     * 测试申请单完整操作日志链路
     * 模拟：形式审查通过 → 初审通过 → 绑定OA信息 → 上传延期告知书 → 上传答复书 → 办结
     */
    @Test
    public void testFullOperLogChain() {
        String applyNo = "XXGK-2026-2201";
        String orderNo = "BL-2026-2201";

        // 1. 形式审查通过
        XxgkBizOper step1 = createBaseBizOper(
                "FORM_REVIEW_PASS", "FORM_REVIEW",
                "PENDING_REVIEW", "REVIEW_PASS",
                baseTime,
                applyNo, orderNo, "L01");
        step1.setOperUserName("受理员-小王");
        step1.setDisplayFlg(1);
        xxgkBizOperMapper.insert(step1);

        // 2. 初审通过
        XxgkBizOper step2 = createBaseBizOper(
                "FIRST_TRIAL_PASS", "FIRST_TRIAL",
                "REVIEW_PASS", "TRIAL_PASS",
                timePlus1Hour,
                applyNo, orderNo, "L02");
        step2.setOperUserName("审查员-小李");
        step2.setDisplayFlg(1);
        xxgkBizOperMapper.insert(step2);

        // 3. 绑定OA信息
        XxgkBizOper step3 = createBaseBizOper(
                "BIND_OA_INFO", "OA_BIND",
                "TRIAL_PASS", "OA_BOUND",
                timePlus1Hour.plusMinutes(30),
                applyNo, orderNo, "L03");
        step3.setOperUserName("系统管理员");
        step3.setDisplayFlg(0); // 内部操作，对外不展示
        xxgkBizOperMapper.insert(step3);

        // 4. 上传延期告知书
        XxgkBizOper step4 = createBaseBizOper(
                "UPLOAD_DELAY_DOC", "UPLOAD_DOC",
                "OA_BOUND", "HANDLING",
                timePlus2Hour,
                applyNo, orderNo, "L04");
        step4.setOperUserName("审查员-小李");
        step4.setFileRequired(1);
        step4.setFileStatus("UPLOADED");
        step4.setDisplayFlg(1);
        step4.setBizColumn1("延期告知书.pdf");
        step4.setBizColumn2("pages=3");
        xxgkBizOperMapper.insert(step4);

        // 5. 上传答复书
        XxgkBizOper step5 = createBaseBizOper(
                "UPLOAD_ANSWER_DOC", "UPLOAD_DOC",
                "HANDLING", "ANSWERED",
                timePlus3Hour,
                applyNo, orderNo, "L05");
        step5.setOperUserName("审查员-小李");
        step5.setFileRequired(1);
        step5.setFileStatus("UPLOADED");
        step5.setDisplayFlg(1);
        step5.setBizColumn1("政府信息公开答复书.pdf");
        step5.setBizColumn2("pages=15");
        xxgkBizOperMapper.insert(step5);

        // 验证查询
        List<XxgkBizOper> all = xxgkBizOperMapper.selectByApplyNo(applyNo);
        Assert.assertEquals("完整链路应有5条操作日志", 5, all.size());

        // 验证对外可见的：displayFlg=1 应返回4条（跳过绑定OA信息那条隐藏的）
        XxgkBizOperDto q = new XxgkBizOperDto();
        q.setApplyNo(applyNo);
        q.setDisplayFlg(1);
        List<XxgkBizOper> visible = xxgkBizOperMapper.selectList(q);
        Assert.assertEquals("对外可见应返回4条（跳过隐藏的绑定OA操作）", 4, visible.size());

        // 验证上传文档类操作（UPLOAD_DOC）：应含延期告知书+答复书 共2条
        XxgkBizOperDto q2 = new XxgkBizOperDto();
        q2.setApplyNo(applyNo);
        q2.setOperCategory("UPLOAD_DOC");
        List<XxgkBizOper> docOpes = xxgkBizOperMapper.selectList(q2);
        Assert.assertEquals("上传文档操作应返回2条", 2, docOpes.size());
        Assert.assertEquals("文件状态均应为UPLOADED", "UPLOADED", docOpes.get(0).getFileStatus());

        // 验证按办理单号查询
        List<XxgkBizOper> byOrder = xxgkBizOperMapper.selectByOrderNo(orderNo);
        Assert.assertEquals("按办理单号查询应返回5条", 5, byOrder.size());

        System.out.println("完整操作日志链路测试通过，共5步");
    }
}
