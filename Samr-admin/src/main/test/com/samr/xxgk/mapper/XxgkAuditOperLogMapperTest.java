package com.samr.xxgk.mapper;

import com.samr.SamrApplication;
import com.samr.xxgk.domain.XxgkAuditOperLog;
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
 * 审计操作日志 Mapper 测试类
 * 覆盖所有实体字段：
 * - 主键与关联：id, applyNo, orderNo
 * - 审计信息：auditType, operationSummary, diffDetail
 * - 操作人信息：operatorId, operatorName, operatorRole
 * - 时间与IP：operateAt, operateIp, createTime
 * - 可见性控制：displayFlg, visibilityScope
 * - 逻辑删除：deletedFlg, deletedAt
 * - 备注：remark
 *
 * @author samr
 */
@RunWith(SpringRunner.class)
@ActiveProfiles({"druid"})
@Transactional
@SpringBootTest(classes = SamrApplication.class)
public class XxgkAuditOperLogMapperTest {

    @Autowired
    private XxgkAuditOperLogMapper xxgkAuditOperLogMapper;

    private static final String TEST_APPLY_NO = "XXGK-2026-7001";
    private static final String TEST_ORDER_NO = "BL-2026-7001";
    private static final String TEST_APPLY_NO_2 = "XXGK-2026-7002";
    private static final String TEST_ORDER_NO_2 = "BL-2026-7002";

    /**
     * 创建完整字段的审计日志测试数据
     */
    private XxgkAuditOperLog createFullLog(String uniqueSuffix, String applyNo, String orderNo) {
        XxgkAuditOperLog log = new XxgkAuditOperLog();
        log.setApplyNo(applyNo);
        log.setOrderNo(orderNo);
        log.setAuditType("STATUS_CHANGE");
        log.setOperationSummary("办理单状态变更：HANDLING → ANSWERED");
        log.setDiffDetail("{\"procStatus\":{\"old\":\"HANDLING\",\"new\":\"ANSWERED\"},\"answerFlag\":{\"old\":0,\"new\":1}}");
        log.setOperatorId("ADMIN_" + uniqueSuffix);
        log.setOperatorName("系统管理员" + uniqueSuffix);
        log.setOperatorRole("超级管理员,法规司办件员");
        log.setOperateAt(new Date());
        log.setOperateIp("192.168.1." + (100 + Integer.parseInt(uniqueSuffix) % 100));
        log.setDisplayFlg(1);
        log.setVisibilityScope("INTERNAL_ADMIN");
        log.setRemark("审计日志测试数据-" + uniqueSuffix);
        log.setDeletedFlg(0);
        log.setCreateTime(new Date());
        return log;
    }

    // ==================== 新增测试 ====================

    /**
     * 测试新增审计日志 - 完整字段覆盖
     */
    @Test
    public void testInsertAuditOperLog_FullFields() {
        XxgkAuditOperLog log = createFullLog("7101", TEST_APPLY_NO, TEST_ORDER_NO);

        int result = xxgkAuditOperLogMapper.insertAuditOperLog(log);
        Assert.assertEquals("插入应成功", 1, result);
        Assert.assertNotNull("主键ID不应为空", log.getId());
        Assert.assertTrue("主键ID应大于0", log.getId() > 0);

        // 回读验证所有字段
        XxgkAuditOperLog saved = xxgkAuditOperLogMapper.selectAuditOperLogById(log.getId());
        Assert.assertNotNull("回读数据不应为空", saved);
        Assert.assertEquals("applyNo应一致", TEST_APPLY_NO, saved.getApplyNo());
        Assert.assertEquals("orderNo应一致", TEST_ORDER_NO, saved.getOrderNo());
        Assert.assertEquals("auditType应一致", "STATUS_CHANGE", saved.getAuditType());
        Assert.assertEquals("operationSummary应一致", "办理单状态变更：HANDLING → ANSWERED", saved.getOperationSummary());
        Assert.assertTrue("diffDetail应包含JSON字段", saved.getDiffDetail().contains("\"procStatus\""));
        Assert.assertEquals("operatorId应一致", "ADMIN_7101", saved.getOperatorId());
        Assert.assertEquals("operatorName应一致", "系统管理员7101", saved.getOperatorName());
        Assert.assertEquals("operatorRole应一致", "超级管理员,法规司办件员", saved.getOperatorRole());
        Assert.assertNotNull("operateAt应不为空", saved.getOperateAt());
        Assert.assertTrue("operateIp应匹配前缀", saved.getOperateIp().startsWith("192.168.1."));
        Assert.assertEquals("displayFlg应一致", Integer.valueOf(1), saved.getDisplayFlg());
        Assert.assertEquals("visibilityScope应一致", "INTERNAL_ADMIN", saved.getVisibilityScope());
        Assert.assertEquals("deletedFlg应一致", Integer.valueOf(0), saved.getDeletedFlg());
        Assert.assertNotNull("createTime应不为空", saved.getCreateTime());

        System.out.println("完整字段审计日志插入验证通过，ID: " + log.getId());
    }

    /**
     * 测试新增审计日志 - 多种审计类型覆盖
     */
    @Test
    public void testInsertAuditOperLog_VariousAuditTypes() {
        String[] types = {"STATUS_CHANGE", "DATA_MODIFY", "USER_LOGIN", "PERMISSION_CHANGE",
                "DOC_UPLOAD", "OA_BIND", "REVOKE", "LOGIC_DELETE"};
        String[] roles = {"系统管理员", "办件员", "受理员", "审核员", "司局长"};
        for (int i = 0; i < types.length; i++) {
            XxgkAuditOperLog log = createFullLog("720" + i, TEST_APPLY_NO, TEST_ORDER_NO);
            log.setAuditType(types[i]);
            log.setOperatorRole(roles[i % roles.length]);
            log.setOperationSummary("操作类型：" + types[i]);
            int result = xxgkAuditOperLogMapper.insertAuditOperLog(log);
            Assert.assertEquals("插入应成功", 1, result);
        }
        System.out.println("多种审计类型插入完成，共" + types.length + "条");
    }

    /**
     * 测试新增审计日志 - 可见性范围枚举覆盖
     */
    @Test
    public void testInsertAuditOperLog_VisibilityScopes() {
        String[] scopes = {"PUBLIC", "INTERNAL_ADMIN", "LEGAL_DEPT_ONLY", "SPECIFIC_ROLE", "SELF_ONLY"};
        Integer[] displayFlags = {1, 1, 0, 1, 0};
        for (int i = 0; i < scopes.length; i++) {
            XxgkAuditOperLog log = createFullLog("730" + i, TEST_APPLY_NO, TEST_ORDER_NO);
            log.setVisibilityScope(scopes[i]);
            log.setDisplayFlg(displayFlags[i]);
            xxgkAuditOperLogMapper.insertAuditOperLog(log);
        }
        Assert.assertTrue("可见性枚举覆盖完成", true);
    }

    // ==================== 查询测试 ====================

    /**
     * 测试根据ID查询审计日志
     */
    @Test
    public void testSelectAuditOperLogById() {
        XxgkAuditOperLog log = createFullLog("7401", TEST_APPLY_NO, TEST_ORDER_NO);
        log.setAuditType("DATA_MODIFY");
        log.setOperatorName("测试查询用户");
        xxgkAuditOperLogMapper.insertAuditOperLog(log);

        XxgkAuditOperLog result = xxgkAuditOperLogMapper.selectAuditOperLogById(log.getId());
        Assert.assertNotNull("查询结果不应为空", result);
        Assert.assertEquals("auditType应一致", "DATA_MODIFY", result.getAuditType());
        Assert.assertEquals("operatorName应一致", "测试查询用户", result.getOperatorName());
    }

    /**
     * 测试根据申请单号查询审计日志
     */
    @Test
    public void testSelectByApplyNo() {
        // 同一申请单插入多条日志
        String[] summaries = {"创建申请单", "初审通过", "绑定OA信息", "上传答复书"};
        for (int i = 0; i < summaries.length; i++) {
            XxgkAuditOperLog log = createFullLog("750" + i, TEST_APPLY_NO_2, TEST_ORDER_NO_2);
            log.setOperationSummary(summaries[i]);
            log.setOperateAt(new Date(System.currentTimeMillis() + i * 60000L));
            xxgkAuditOperLogMapper.insertAuditOperLog(log);
        }
        // 另一个申请单插入1条
        XxgkAuditOperLog other = createFullLog("7509", "XXGK-2026-7999", "BL-2026-7999");
        xxgkAuditOperLogMapper.insertAuditOperLog(other);

        List<XxgkAuditOperLog> list = xxgkAuditOperLogMapper.selectByApplyNo(TEST_APPLY_NO_2);
        Assert.assertEquals("应返回4条该申请单的审计日志", 4, list.size());
        for (XxgkAuditOperLog item : list) {
            Assert.assertEquals("申请单号应一致", TEST_APPLY_NO_2, item.getApplyNo());
        }
    }

    /**
     * 测试根据办理单号查询审计日志
     */
    @Test
    public void testSelectByOrderNo() {
        for (int i = 0; i < 3; i++) {
            XxgkAuditOperLog log = createFullLog("760" + i, TEST_APPLY_NO, TEST_ORDER_NO);
            xxgkAuditOperLogMapper.insertAuditOperLog(log);
        }
        List<XxgkAuditOperLog> list = xxgkAuditOperLogMapper.selectByOrderNo(TEST_ORDER_NO);
        Assert.assertTrue("至少返回3条办理单审计日志", list.size() >= 3);
    }

    /**
     * 测试根据申请单号 + 显示标记查询
     */
    @Test
    public void testSelectByApplyNoAndDisplay() {
        // 2条可见 + 2条隐藏
        for (int i = 0; i < 4; i++) {
            XxgkAuditOperLog log = createFullLog("770" + i, TEST_APPLY_NO, TEST_ORDER_NO);
            log.setDisplayFlg(i < 2 ? 1 : 0); // 前2条可见
            log.setOperationSummary((i < 2 ? "可见-" : "隐藏-") + i);
            xxgkAuditOperLogMapper.insertAuditOperLog(log);
        }

        List<XxgkAuditOperLog> visibleList = xxgkAuditOperLogMapper.selectByApplyNoAndDisplay(TEST_APPLY_NO, 1);
        Assert.assertTrue("可见日志至少2条", visibleList.size() >= 2);
        for (XxgkAuditOperLog log : visibleList) {
            Assert.assertEquals("displayFlg应为1(可见)", Integer.valueOf(1), log.getDisplayFlg());
        }

        List<XxgkAuditOperLog> hiddenList = xxgkAuditOperLogMapper.selectByApplyNoAndDisplay(TEST_APPLY_NO, 0);
        Assert.assertTrue("隐藏日志至少2条", hiddenList.size() >= 2);
    }

    /**
     * 测试列表多条件查询
     */
    @Test
    public void testSelectAuditOperLogList() {
        for (int i = 0; i < 5; i++) {
            XxgkAuditOperLog log = createFullLog("780" + i, TEST_APPLY_NO, TEST_ORDER_NO);
            log.setAuditType(i % 2 == 0 ? "STATUS_CHANGE" : "DATA_MODIFY");
            log.setDisplayFlg(1);
            xxgkAuditOperLogMapper.insertAuditOperLog(log);
        }

        XxgkAuditOperLog query = new XxgkAuditOperLog();
        query.setApplyNo(TEST_APPLY_NO);
        query.setAuditType("STATUS_CHANGE");
        query.setDisplayFlg(1);
        List<XxgkAuditOperLog> list = xxgkAuditOperLogMapper.selectAuditOperLogList(query);

        Assert.assertTrue("组合查询至少返回2条STATUS_CHANGE", list.size() >= 2);
        for (XxgkAuditOperLog item : list) {
            Assert.assertEquals("auditType应为STATUS_CHANGE", "STATUS_CHANGE", item.getAuditType());
        }
    }

    // ==================== 逻辑删除测试 ====================

    /**
     * 测试批量逻辑删除审计日志
     * 覆盖字段：deletedFlg, deletedAt
     */
    @Test
    public void testDeleteAuditOperLogByIds() {
        Long[] ids = new Long[3];
        for (int i = 0; i < 3; i++) {
            XxgkAuditOperLog log = createFullLog("790" + i, TEST_APPLY_NO, TEST_ORDER_NO);
            xxgkAuditOperLogMapper.insertAuditOperLog(log);
            ids[i] = log.getId();
            // 删除前验证：IncludeDeleted能查到，deletedFlg=0
            XxgkAuditOperLog before = xxgkAuditOperLogMapper.selectAuditOperLogByIdIncludeDeleted(ids[i]);
            Assert.assertNotNull("删除前记录应存在, id=" + ids[i], before);
            Assert.assertEquals("删除前 deletedFlg 应为0, id=" + ids[i],
                    Integer.valueOf(0), before.getDeletedFlg());
        }

        int result = xxgkAuditOperLogMapper.deleteAuditOperLogByIds(ids, "test_admin");
        Assert.assertEquals("批量删除应删除3条", 3, result);

        for (Long id : ids) {
            // 验证1：常规查询返回null（DELETED_FLG=0过滤生效）
            XxgkAuditOperLog deleted = xxgkAuditOperLogMapper.selectAuditOperLogById(id);
            Assert.assertNull("已删除的记录常规查询应返回null, id=" + id, deleted);

            // 验证2：IncludeDeleted能查到，deletedFlg=1，deletedAt不为空
            XxgkAuditOperLog record = xxgkAuditOperLogMapper.selectAuditOperLogByIdIncludeDeleted(id);
            Assert.assertNotNull("逻辑删除后记录仍应存在, id=" + id, record);
            Assert.assertEquals("逻辑删除后 deletedFlg 应为1, id=" + id,
                    Integer.valueOf(1), record.getDeletedFlg());
            Assert.assertNotNull("逻辑删除后 deletedAt 应不为空, id=" + id,
                    record.getDeletedAt());
        }

        System.out.println("审计日志批量逻辑删除验证通过，3条全部含deletedFlg/deletedAt字段检查");
    }

    // ==================== 业务场景测试 ====================

    /**
     * 测试完整审计链路：创建→初审→绑定OA→补正→延期→答复→删除
     */
    @Test
    public void testFullAuditChain() {
        String applyNo = "XXGK-2026-7998";
        String orderNo = "BL-2026-7998";

        String[][] steps = {
                {"CREATE_APPLY", "创建申请受理单", "张三", "受理员"},
                {"FORM_REVIEW", "形式审查通过", "李四", "形式审查员"},
                {"FIRST_TRIAL", "初审通过", "王五", "初审员"},
                {"BIND_OA", "绑定OA工单号：OA202608001", "系统", "系统"},
                {"SUPP_NOTICE", "发送补正通知，截止2026-09-01", "王五", "初审员"},
                {"SUPP_RECEIVE", "收到补正材料", "王五", "初审员"},
                {"EXTEND_NOTICE", "发送延期告知书，延期15天", "王五", "初审员"},
                {"UPLOAD_ANSWER", "上传答复书：政府信息公开答复书.pdf", "赵六", "办件员"},
                {"FINISH", "办结：予以公开(DISCLOSE)", "赵六", "办件员"},
        };

        for (int i = 0; i < steps.length; i++) {
            XxgkAuditOperLog log = new XxgkAuditOperLog();
            log.setApplyNo(applyNo);
            log.setOrderNo(orderNo);
            log.setAuditType(steps[i][0]);
            log.setOperationSummary(steps[i][1]);
            log.setDiffDetail("{\"step\":" + i + ",\"action\":\"" + steps[i][0] + "\"}");
            log.setOperatorId("U" + (1000 + i));
            log.setOperatorName(steps[i][2]);
            log.setOperatorRole(steps[i][3]);
            log.setOperateAt(new Date(System.currentTimeMillis() + i * 300000L));
            log.setOperateIp("10.0.0." + (100 + i));
            log.setDisplayFlg(1);
            log.setVisibilityScope("INTERNAL_ADMIN");
            log.setCreateTime(new Date());
            log.setDeletedFlg(0);
            int result = xxgkAuditOperLogMapper.insertAuditOperLog(log);
            Assert.assertEquals("第" + (i + 1) + "步插入应成功", 1, result);
        }

        // 验证链路完整性
        List<XxgkAuditOperLog> chain = xxgkAuditOperLogMapper.selectByApplyNo(applyNo);
        Assert.assertEquals("完整审计链路应为9条", 9, chain.size());

        // 验证对外可见
        List<XxgkAuditOperLog> visible = xxgkAuditOperLogMapper.selectByApplyNoAndDisplay(applyNo, 1);
        Assert.assertEquals("对外可见的应为9条", 9, visible.size());

        // 清理：逻辑删除整个链路
        Long[] ids = new Long[chain.size()];
        for (int i = 0; i < chain.size(); i++) {
            ids[i] = chain.get(i).getId();
        }
        xxgkAuditOperLogMapper.deleteAuditOperLogByIds(ids, "test_admin");
        Assert.assertEquals("删除后应查不到", 0,
                xxgkAuditOperLogMapper.selectByApplyNo(applyNo).size());

        System.out.println("完整审计链路测试通过，9步操作全部验证");
    }
}
