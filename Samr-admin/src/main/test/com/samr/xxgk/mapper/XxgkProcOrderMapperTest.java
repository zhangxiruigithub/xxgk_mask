package com.samr.xxgk.mapper;

import com.samr.SamrApplication;
import com.samr.xxgk.domain.XxgkProcOrder;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.transaction.annotation.Transactional;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * 政府信息公开办理单 Mapper 测试类
 *
 * @author samr
 */
@RunWith(SpringRunner.class)
@ActiveProfiles({"druid"})
@Transactional
@SpringBootTest(classes = SamrApplication.class)
public class XxgkProcOrderMapperTest {

    @Autowired
    private XxgkProcOrderMapper xxgkProcOrderMapper;

    private Date today;
    private Date tomorrow;
    private Date nextWeek;
    private Date nextMonth;

    @Before
    public void setUp() {
        Calendar cal = Calendar.getInstance();
        today = cal.getTime();
        cal.add(Calendar.DAY_OF_MONTH, 1);
        tomorrow = cal.getTime();
        cal.add(Calendar.DAY_OF_MONTH, 6);
        nextWeek = cal.getTime();
        cal.add(Calendar.DAY_OF_MONTH, 21);
        nextMonth = cal.getTime();
    }

    /**
     * 创建通用办理单测试数据
     */
    
    private XxgkProcOrder createBaseProcOrder(String uniqueSuffix) {
        XxgkProcOrder order = new XxgkProcOrder();
        order.setApplyNo("XXGK-2026-" + String.format("%04d", Integer.parseInt(uniqueSuffix)));
        order.setOrderNo("BL-2026-" + String.format("%04d", Integer.parseInt(uniqueSuffix)));
        order.setOrderYear(2026);
        order.setOrderSeq(Integer.parseInt(uniqueSuffix));
        order.setIsCarryOver(0);
        order.setProcPriority("NORMAL");
        order.setAssignAt(today);
        order.setAssignDept("反垄断局");
        order.setAssignDeptHandler("张办件");
        order.setStartOaAt(today);
        order.setDeadlineAt(nextMonth);
        order.setProcStatus("TRANSFERRED");
        order.setClockStatus("RUNNING");
        order.setSuppFlag(0);
        order.setConsultFlag(0);
        order.setExtendFlag(0);
        order.setRevokeFlag(0);
        order.setAnswerFlag(0);
        order.setHasPayment(0);
        order.setHasReview(0);
        order.setHasLitigation(0);
        order.setCreateBy("test_mapper");
        order.setRemark("办理单测试数据-" + uniqueSuffix);
        return order;
    }

    // ==================== 新增测试 ====================

    /**
     * 测试新增办理单 - 完整字段
     */
    @Test
    public void testInsertXxgkProcOrderFull() {
        XxgkProcOrder order = createBaseProcOrder("1001");
        // 额外设置完整字段
        order.setCarryFromYear(2025);
        order.setClockStopReason("");
        order.setSuppStatus("");
        order.setConsultStatus(null);
        order.setExtendStatus(null);
        order.setRevokeStatus("");
        order.setAnswerCategory("");
        order.setAnswerSubCategory("");
        order.setBizColumn1("BIZ1_" + order.getOrderSeq());
        order.setBizColumn2("BIZ2_" + order.getOrderSeq());
        order.setBizColumn3("BIZ3");

        int result = xxgkProcOrderMapper.insertXxgkProcOrder(order);
        Assert.assertEquals("插入操作应该成功", 1, result);
        Assert.assertNotNull("主键ID不应该为空", order.getId());
        Assert.assertTrue("主键ID应该大于0", order.getId() > 0);

        System.out.println("插入办理单成功，ID: " + order.getId() + ", orderNo: " + order.getOrderNo());
    }

    /**
     * 测试新增办理单 - 紧急优先级 + 结转
     */
    @Test
    public void testInsertProcOrderUrgentCarryOver() {
        XxgkProcOrder order = createBaseProcOrder("1002");
        order.setProcPriority("URGENT");
        order.setIsCarryOver(1);
        order.setCarryFromYear(2025);
        order.setAssignDept("法规司");
        order.setAssignDeptHandler("李办件");

        int result = xxgkProcOrderMapper.insertXxgkProcOrder(order);
        Assert.assertEquals("插入操作应该成功", 1, result);

        XxgkProcOrder saved = xxgkProcOrderMapper.selectXxgkProcOrderById(order.getId());
        Assert.assertEquals("优先级应为紧急", "URGENT", saved.getProcPriority());
        Assert.assertEquals("应为结转", Integer.valueOf(1), saved.getIsCarryOver());
        Assert.assertEquals("结转来源年份应为2025", Integer.valueOf(2025), saved.getCarryFromYear());
        Assert.assertEquals("OA文书号格式应为：公开办字【2026】BL-2026-1002 申请单",
                "公开办字【2026】BL-2026-1002 申请单", saved.getOaDocNo());
    }

    // ==================== 查询测试 ====================

    /**
     * 测试根据ID查询办理单
     */
    @Test
    public void testSelectXxgkProcOrderById() {
        XxgkProcOrder order = createBaseProcOrder("1003");
        order.setProcPriority("IMPORTANT");
        xxgkProcOrderMapper.insertXxgkProcOrder(order);

        XxgkProcOrder result = xxgkProcOrderMapper.selectXxgkProcOrderById(order.getId());
        Assert.assertNotNull("查询结果不应为空", result);
        Assert.assertEquals("申请单号应该一致", order.getApplyNo(), result.getApplyNo());
        Assert.assertEquals("办理单号应该一致", order.getOrderNo(), result.getOrderNo());
        Assert.assertEquals("办理年份应该一致", Integer.valueOf(2026), result.getOrderYear());
        Assert.assertEquals("优先级应该一致", "IMPORTANT", result.getProcPriority());
        Assert.assertEquals("承办司局应该一致", "反垄断局", result.getAssignDept());
        Assert.assertEquals("办理状态应该一致", "TRANSFERRED", result.getProcStatus());
        Assert.assertEquals("时钟状态应该一致", "RUNNING", result.getClockStatus());
        Assert.assertEquals("创建人应该一致", "test_mapper", result.getCreateBy());
    }

    /**
     * 测试办理单列表查询 - 按 applyNo 精确匹配
     */
    @Test
    public void testSelectXxgkProcOrderListByApplyNo() {
        // 准备3条不同申请号的办理单
        for (int i = 0; i < 3; i++) {
            XxgkProcOrder order = createBaseProcOrder("101" + i);
            xxgkProcOrderMapper.insertXxgkProcOrder(order);
        }

        XxgkProcOrder query = new XxgkProcOrder();
        query.setApplyNo("XXGK-2026-1010");

        List<XxgkProcOrder> list = xxgkProcOrderMapper.selectXxgkProcOrderList(query);
        Assert.assertFalse("列表不应为空", list.isEmpty());
        Assert.assertEquals("应只返回匹配的1条", 1, list.size());
        Assert.assertEquals("申请号应该一致", "XXGK-2026-1010", list.get(0).getApplyNo());
    }

    /**
     * 测试办理单列表查询 - 按 procStatus 过滤
     */
    @Test
    public void testSelectProcOrderListByProcStatus() {
        // 插入不同状态的办理单
        String[] statuses = {"TRANSFERRED", "TRANSFERRED", "PROCESSING", "ANSWERED"};
        for (int i = 0; i < statuses.length; i++) {
            XxgkProcOrder order = createBaseProcOrder("102" + i);
            order.setProcStatus(statuses[i]);
            xxgkProcOrderMapper.insertXxgkProcOrder(order);
        }

        XxgkProcOrder query = new XxgkProcOrder();
        query.setProcStatus("TRANSFERRED");

        List<XxgkProcOrder> list = xxgkProcOrderMapper.selectXxgkProcOrderList(query);
        Assert.assertEquals("应返回2条TRANSFERRED状态的记录", 2, list.size());
    }

    /**
     * 测试办理单列表查询 - 按 assignDeptHandler 模糊匹配
     */
    @Test
    public void testSelectProcOrderListByHandlerLike() {
        XxgkProcOrder o1 = createBaseProcOrder("1031");
        o1.setAssignDeptHandler("王小明");
        xxgkProcOrderMapper.insertXxgkProcOrder(o1);

        XxgkProcOrder o2 = createBaseProcOrder("1032");
        o2.setAssignDeptHandler("李大强");
        xxgkProcOrderMapper.insertXxgkProcOrder(o2);

        XxgkProcOrder o3 = createBaseProcOrder("1033");
        o3.setAssignDeptHandler("王小二");
        xxgkProcOrderMapper.insertXxgkProcOrder(o3);

        XxgkProcOrder query = new XxgkProcOrder();
        query.setAssignDeptHandler("王"); // 模糊匹配"王"

        List<XxgkProcOrder> list = xxgkProcOrderMapper.selectXxgkProcOrderList(query);
        Assert.assertEquals("应返回2条姓王的办件人记录", 2, list.size());
    }

    /**
     * 测试办理单列表查询 - 按优先级过滤
     */
    @Test
    public void testSelectProcOrderListByPriority() {
        String[] priorities = {"URGENT", "IMPORTANT", "NORMAL", "NORMAL"};
        for (int i = 0; i < priorities.length; i++) {
            XxgkProcOrder order = createBaseProcOrder("104" + i);
            order.setProcPriority(priorities[i]);
            xxgkProcOrderMapper.insertXxgkProcOrder(order);
        }

        XxgkProcOrder query = new XxgkProcOrder();
        query.setProcPriority("NORMAL");

        List<XxgkProcOrder> list = xxgkProcOrderMapper.selectXxgkProcOrderList(query);
        Assert.assertEquals("应返回2条普通优先级的记录", 2, list.size());
    }

    // ==================== 更新测试 ====================

    /**
     * 测试修改办理单 - 更新状态、办件人、优先级
     */
    @Test
    public void testUpdateXxgkProcOrder() {
        XxgkProcOrder order = createBaseProcOrder("1050");
        xxgkProcOrderMapper.insertXxgkProcOrder(order);
        Long id = order.getId();

        // 查询原始数据
        XxgkProcOrder existing = xxgkProcOrderMapper.selectXxgkProcOrderById(id);
        Assert.assertNotNull("数据应该存在", existing);

        // 修改：状态变为办理中（延期阶段），优先级升级，更换办件人，增加延期天数
        XxgkProcOrder updateData = new XxgkProcOrder();
        updateData.setId(id);
        updateData.setProcStatus("PROCESSING");
        updateData.setClockStatus("STOPPED");
        updateData.setProcPriority("URGENT");
        updateData.setAssignDeptHandler("赵办件");
        updateData.setExtendFlag(1);
        updateData.setExtendStatus("EXTENDED");
        updateData.setExtendDays(15);
        updateData.setExtendNoticeAt(today);
        updateData.setExtendEndAt(nextMonth);
        updateData.setUpdateBy("test_update");
        updateData.setRemark("办理单已延期，延长15天");

        int result = xxgkProcOrderMapper.updateXxgkProcOrder(updateData);
        Assert.assertEquals("更新操作应该成功", 1, result);

        // 验证更新后的数据
        XxgkProcOrder updated = xxgkProcOrderMapper.selectXxgkProcOrderById(id);
        Assert.assertEquals("办理状态应已更新为办理中", "PROCESSING", updated.getProcStatus());
        Assert.assertEquals("时钟状态应已更新为停钟", "STOPPED", updated.getClockStatus());
        Assert.assertEquals("优先级应已升级为紧急", "URGENT", updated.getProcPriority());
        Assert.assertEquals("办件人应已更新", "赵办件", updated.getAssignDeptHandler());
        Assert.assertEquals("延期标志应已设置", Integer.valueOf(1), updated.getExtendFlag());
        Assert.assertEquals("延期天数应已设置", Integer.valueOf(15), updated.getExtendDays());
        Assert.assertEquals("更新人应已记录", "test_update", updated.getUpdateBy());
    }

    /**
     * 测试修改办理单 - 设置答复完成状态
     */
    @Test
    public void testUpdateProcOrderAnswerCompleted() {
        XxgkProcOrder order = createBaseProcOrder("1051");
        xxgkProcOrderMapper.insertXxgkProcOrder(order);
        Long id = order.getId();

        // 模拟答复完成
        XxgkProcOrder updateData = new XxgkProcOrder();
        updateData.setId(id);
        updateData.setAnswerFlag(1);
        updateData.setAnswerAt(today);
        updateData.setFinishedAt(today);
        updateData.setProcStatus("ANSWERED");
        updateData.setAnswerCategory("予以公开");
        updateData.setAnswerSubCategory("主动公开目录信息");
        updateData.setAnswerInfo("已按要求公开相关政府信息，详见附件");
        updateData.setAnswerPageCount(12);
        updateData.setUpdateBy("test_update");

        int result = xxgkProcOrderMapper.updateXxgkProcOrder(updateData);
        Assert.assertEquals("更新操作应该成功", 1, result);

        XxgkProcOrder updated = xxgkProcOrderMapper.selectXxgkProcOrderById(id);
        Assert.assertEquals("答复标志应为1", Integer.valueOf(1), updated.getAnswerFlag());
        Assert.assertEquals("状态应为已答复", "ANSWERED", updated.getProcStatus());
        Assert.assertNotNull("答复时间应被设置", updated.getAnswerAt());
        Assert.assertNotNull("办结时间应被设置", updated.getFinishedAt());
        Assert.assertEquals("答复分类应已设置", "予以公开", updated.getAnswerCategory());
        Assert.assertEquals("答复页数应为12", Integer.valueOf(12), updated.getAnswerPageCount());

    }

    // ==================== 逻辑删除测试 ====================

    /**
     * 测试单个逻辑删除办理单
     * 验证：记录仍存在，但 DELETED=1 且常规查询查不到
     */
    @Test
    public void testDeleteXxgkProcOrderById() {
        XxgkProcOrder order = createBaseProcOrder("1060");
        xxgkProcOrderMapper.insertXxgkProcOrder(order);
        Long id = order.getId();

        // 删除前验证
        XxgkProcOrder before = xxgkProcOrderMapper.selectXxgkProcOrderByIdIncludeDeleted(id);
        Assert.assertNotNull("删除前记录应存在", before);
        Assert.assertEquals("删除前 DELETED 应为0", Integer.valueOf(0), before.getDeletedFlg());

        // 执行删除
        int result = xxgkProcOrderMapper.deleteXxgkProcOrderById(id, "test_admin");
        Assert.assertEquals("删除操作应该成功", 1, result);

        // 验证1：常规查询应返回null（DELETED=0过滤生效）
        XxgkProcOrder deleted = xxgkProcOrderMapper.selectXxgkProcOrderById(id);
        Assert.assertNull("已逻辑删除的记录在常规查询中应返回null", deleted);

        // 验证2：含已删除记录的查询应能查到，且 DELETED=1（证明是逻辑删除而非物理删除）
        XxgkProcOrder record = xxgkProcOrderMapper.selectXxgkProcOrderByIdIncludeDeleted(id);
        Assert.assertNotNull("逻辑删除后记录仍应存在于数据库中", record);
        Assert.assertEquals("删除标志应为1", Integer.valueOf(1), record.getDeletedFlg());
        Assert.assertNotNull("删除时间应被记录", record.getDeletedAt());
        Assert.assertNotNull("更新时间应被记录", record.getUpdateTime());
    }

    /**
     * 测试批量逻辑删除办理单
     */
    @Test
    public void testDeleteXxgkProcOrderByIds() {
        Long[] ids = new Long[3];
        for (int i = 0; i < 3; i++) {
            XxgkProcOrder order = createBaseProcOrder("107" + i);
            xxgkProcOrderMapper.insertXxgkProcOrder(order);
            ids[i] = order.getId();
        }

        // 批量删除
        String userName = "admin";
        int result = xxgkProcOrderMapper.deleteXxgkProcOrderByIds(ids, userName);
        Assert.assertEquals("批量删除应删除3条记录", 3, result);

        for (Long id : ids) {
            // 验证1：常规查询查不到
            XxgkProcOrder deleted = xxgkProcOrderMapper.selectXxgkProcOrderById(id);
            Assert.assertNull("已逻辑删除的记录在常规查询中应返回null, id=" + id, deleted);

            // 验证2：绕过DELETED过滤能查到，证明是逻辑删除
            XxgkProcOrder record = xxgkProcOrderMapper.selectXxgkProcOrderByIdIncludeDeleted(id);
            Assert.assertNotNull("逻辑删除后记录仍应存在", record);
            Assert.assertEquals("删除标志应为1, id=" + id, Integer.valueOf(1), record.getDeletedFlg());
            Assert.assertNotNull("删除时间应被记录, id=" + id, record.getDeletedAt());
        }
    }

    // ==================== 业务场景测试 ====================

    /**
     * 测试完整业务流转：新增→分配→补正→征询→延期→答复→办结→删除
     */
    @Test
    public void testFullBusinessFlow() {
        // 1. 新增办理单
        XxgkProcOrder order = createBaseProcOrder("1100");
        order.setProcPriority("URGENT");
        xxgkProcOrderMapper.insertXxgkProcOrder(order);
        Long id = order.getId();

        // 2. 司局接收受理
        XxgkProcOrder step2 = new XxgkProcOrder();
        step2.setId(id);
        step2.setProcStatus("PROCESSING");
        step2.setAssignAt(today);
        xxgkProcOrderMapper.updateXxgkProcOrder(step2);

        // 3. 发起补正
        XxgkProcOrder step3 = new XxgkProcOrder();
        step3.setId(id);
        step3.setSuppFlag(1);
        step3.setSuppStatus("WAIT_SUPP");
        step3.setClockStatus("STOPPED");
        step3.setClockStopReason("申请人申请材料不完整，已通知补正");
        step3.setSuppNoticeAt(today);
        step3.setSuppSubmitDeadline(nextWeek);
        xxgkProcOrderMapper.updateXxgkProcOrder(step3);
        XxgkProcOrder step3Saved = xxgkProcOrderMapper.selectXxgkProcOrderById(id);
        Assert.assertEquals("补正标志应为1", Integer.valueOf(1), step3Saved.getSuppFlag());
        Assert.assertEquals("时钟应为停钟状态", "STOPPED", step3Saved.getClockStatus());

        // 4. 补正完成，恢复计时
        XxgkProcOrder step4 = new XxgkProcOrder();
        step4.setId(id);
        step4.setSuppStatus("SUPP_COMPLETED");
        step4.setSuppReceiveAt(tomorrow);
        step4.setClockStatus("RUNNING");
        step4.setClockStopReason("");
        xxgkProcOrderMapper.updateXxgkProcOrder(step4);
        XxgkProcOrder step4Saved = xxgkProcOrderMapper.selectXxgkProcOrderById(id);
        Assert.assertEquals("补正状态应为SUPP_COMPLETED", "SUPP_COMPLETED", step4Saved.getSuppStatus());
        Assert.assertEquals("时钟应恢复运行", "RUNNING", step4Saved.getClockStatus());

        // 5. 发起第三方征询
        XxgkProcOrder step5 = new XxgkProcOrder();
        step5.setId(id);
        step5.setConsultFlag(1);
        step5.setConsultStatus("CONSULTING");
        step5.setConsultStartAt(tomorrow);
        step5.setConsultDeadline(nextWeek);
        step5.setClockStatus("STOPPED");
        step5.setClockStopReason("等待第三方部门征询回复");
        xxgkProcOrderMapper.updateXxgkProcOrder(step5);

        // 6. 征询完成 + 延期
        XxgkProcOrder step6 = new XxgkProcOrder();
        step6.setId(id);
        step6.setConsultStatus("CONSULT_REPLIED");
        step6.setConsultReplyAt(nextWeek);
        step6.setExtendFlag(1);
        step6.setExtendStatus("EXTENDED");
        step6.setExtendDays(15);
        step6.setExtendNoticeAt(nextWeek);
        xxgkProcOrderMapper.updateXxgkProcOrder(step6);

        // 7. 答复并办结
        XxgkProcOrder step7 = new XxgkProcOrder();
        step7.setId(id);
        step7.setAnswerFlag(1);
        step7.setAnswerAt(nextMonth);
        step7.setFinishedAt(nextMonth);
        step7.setProcStatus("ANSWERED");
        step7.setClockStatus("STOPPED");
        step7.setAnswerCategory("PART_DISCLOSE");
        step7.setAnswerInfo("已按要求公开部分相关政府信息");
        step7.setAnswerPageCount(8);
        xxgkProcOrderMapper.updateXxgkProcOrder(step7);

        // 验证最终状态
        XxgkProcOrder finalOrder = xxgkProcOrderMapper.selectXxgkProcOrderById(id);
        Assert.assertEquals("最终状态应为已答复", "ANSWERED", finalOrder.getProcStatus());
        Assert.assertEquals("答复标志应为1", Integer.valueOf(1), finalOrder.getAnswerFlag());
        Assert.assertEquals("补正标志应为1", Integer.valueOf(1), finalOrder.getSuppFlag());
        Assert.assertEquals("征询标志应为1", Integer.valueOf(1), finalOrder.getConsultFlag());
        Assert.assertEquals("延期标志应为1", Integer.valueOf(1), finalOrder.getExtendFlag());
        Assert.assertEquals("延期天数应为15", Integer.valueOf(15), finalOrder.getExtendDays());

        // 8. 逻辑删除（归档）
        xxgkProcOrderMapper.deleteXxgkProcOrderById(id, "test_admin");
        Assert.assertNull("归档后常规查询应查不到",
                xxgkProcOrderMapper.selectXxgkProcOrderById(id));
        XxgkProcOrder archived = xxgkProcOrderMapper.selectXxgkProcOrderByIdIncludeDeleted(id);
        Assert.assertEquals("归档后删除标志应为1", Integer.valueOf(1), archived.getDeletedFlg());

        System.out.println("完整业务流转测试通过，共8步");
    }

    // ==================== 字段覆盖专项测试 ====================

    /**
     * 测试 suppNotifyAt（管理员点击已通知申请人时间）+ 补正全流程5字段完整覆盖
     * 覆盖：suppNoticeAt / suppNotifyAt / suppSubmitDeadline / suppReceiveAt / suppStatus
     */
    @Test
    public void testSupplementNotifyFields() throws Exception {
        java.text.SimpleDateFormat sdfDT = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        java.text.SimpleDateFormat sdfD = new java.text.SimpleDateFormat("yyyy-MM-dd");

        XxgkProcOrder order = createBaseProcOrder("1110");
        order.setSuppFlag(1);
        order.setSuppStatus("SUPP_COMPLETED");
        order.setSuppNoticeAt(sdfDT.parse("2026-08-15 09:00:00"));     // 补正通知生效时间
        order.setSuppNotifyAt(sdfDT.parse("2026-08-15 14:30:00"));     // 管理员已通知申请人（专项覆盖）
        order.setSuppSubmitDeadline(sdfD.parse("2026-09-01"));         // 补正提交截止日
        order.setSuppReceiveAt(sdfDT.parse("2026-08-28 10:15:00"));    // 管理员收到补正材料
        xxgkProcOrderMapper.insertXxgkProcOrder(order);
        Long id = order.getId();

        XxgkProcOrder saved = xxgkProcOrderMapper.selectXxgkProcOrderById(id);
        Assert.assertEquals("suppFlag应为1", Integer.valueOf(1), saved.getSuppFlag());
        Assert.assertEquals("suppStatus应为SUPP_COMPLETED", "SUPP_COMPLETED", saved.getSuppStatus());
        Assert.assertNotNull("suppNoticeAt应不为空", saved.getSuppNoticeAt());
        Assert.assertNotNull("suppNotifyAt(管理员通知申请人时间)应不为空", saved.getSuppNotifyAt());
        Assert.assertNotNull("suppSubmitDeadline应不为空", saved.getSuppSubmitDeadline());
        Assert.assertNotNull("suppReceiveAt应不为空", saved.getSuppReceiveAt());

        System.out.println("suppNotifyAt + 补正5字段完整覆盖测试通过");
    }

    /**
     * 测试撤销全流程字段 + oaTaskId 专项覆盖
     * 覆盖：revokeFlag, revokeStatus, revokeApplyAt, revokeConfirmAt, revokeReason, revokeAt
     * 覆盖：oaTaskId
     */
    @Test
    public void testRevokeFullFlowAndOaTaskId() throws Exception {
        java.text.SimpleDateFormat sdfDT = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        XxgkProcOrder order = createBaseProcOrder("1120");
        // OA工单号（专项覆盖）
        order.setOaTaskId("OA-2026-GK-001120");
        // 撤销全流程5字段
        order.setRevokeFlag(1);
        order.setRevokeStatus("REVOKED");
        order.setRevokeApplyAt(sdfDT.parse("2026-08-20 09:30:00"));   // 司局发起撤销时间
        order.setRevokeConfirmAt(sdfDT.parse("2026-08-20 15:00:00")); // 用户确认撤销时间
        order.setRevokeReason("申请人主动要求撤单，已电话确认");
        order.setRevokeAt(sdfDT.parse("2026-08-20 15:30:00"));        // 撤销完成时间
        xxgkProcOrderMapper.insertXxgkProcOrder(order);
        Long id = order.getId();

        XxgkProcOrder saved = xxgkProcOrderMapper.selectXxgkProcOrderById(id);
        // OA工单号
        Assert.assertEquals("oaTaskId应一致", "OA-2026-GK-001120", saved.getOaTaskId());
        // 撤销5字段 + status/flag
        Assert.assertEquals("revokeFlag应为1", Integer.valueOf(1), saved.getRevokeFlag());
        Assert.assertEquals("revokeStatus应为REVOKED", "REVOKED", saved.getRevokeStatus());
        Assert.assertNotNull("revokeApplyAt(司局发起撤销)应不为空", saved.getRevokeApplyAt());
        Assert.assertNotNull("revokeConfirmAt(用户确认撤销)应不为空", saved.getRevokeConfirmAt());
        Assert.assertEquals("revokeReason应一致", "申请人主动要求撤单，已电话确认", saved.getRevokeReason());
        Assert.assertNotNull("revokeAt(撤销完成)应不为空", saved.getRevokeAt());

        System.out.println("撤销全流程字段(7项) + oaTaskId 专项覆盖测试通过");
    }

    /**
     * 测试 answerFilePath（答复书PDF存储路径）+ bizColumn4-8 扩展预留列 专项覆盖
     * 覆盖：answerFilePath
     * 覆盖：bizColumn1, bizColumn2, bizColumn3, bizColumn4, bizColumn5, bizColumn6, bizColumn7, bizColumn8
     */
    @Test
    public void testAnswerFilePathAndBizColumns4To8() {
        XxgkProcOrder order = createBaseProcOrder("1130");
        order.setAnswerFlag(1);
        // 答复书PDF路径（专项覆盖）
        order.setAnswerFilePath("/xxgk/answer/2026/XXGK-2026-1130_答复书.pdf");
        order.setAnswerCategory("DISCLOSE");
        order.setAnswerSubCategory("主动公开目录类信息");
        order.setAnswerPageCount(36);
        // bizColumn 1~8 完整覆盖（之前只覆盖了1-3）
        order.setBizColumn1("BC1_承办处室：政府信息公开办");
        order.setBizColumn2("BC2_经办人：张答复");
        order.setBizColumn3("BC3_审核人：李主任");
        order.setBizColumn4("BC4_会签处室：法规司、办公室");  // 专项：4
        order.setBizColumn5("BC5_信息分类：机构职能类");      // 专项：5
        order.setBizColumn6("BC6_是否第三方制作：否");        // 专项：6
        order.setBizColumn7("BC7_是否涉密：否");              // 专项：7
        order.setBizColumn8("BC8_档案盒号：XXGK-2026-A-0113"); // 专项：8
        xxgkProcOrderMapper.insertXxgkProcOrder(order);
        Long id = order.getId();

        XxgkProcOrder saved = xxgkProcOrderMapper.selectXxgkProcOrderById(id);
        // 答复书路径
        Assert.assertEquals("answerFilePath(答复书PDF路径)应一致",
                "/xxgk/answer/2026/XXGK-2026-1130_答复书.pdf", saved.getAnswerFilePath());
        Assert.assertEquals("answerSubCategory应一致", "主动公开目录类信息", saved.getAnswerSubCategory());
        Assert.assertEquals("answerPageCount应为36", Integer.valueOf(36), saved.getAnswerPageCount());

        // bizColumn 1~8 全断言
        Assert.assertEquals("bizColumn1应一致", "BC1_承办处室：政府信息公开办", saved.getBizColumn1());
        Assert.assertEquals("bizColumn2应一致", "BC2_经办人：张答复", saved.getBizColumn2());
        Assert.assertEquals("bizColumn3应一致", "BC3_审核人：李主任", saved.getBizColumn3());
        Assert.assertEquals("bizColumn4应一致", "BC4_会签处室：法规司、办公室", saved.getBizColumn4());
        Assert.assertEquals("bizColumn5应一致", "BC5_信息分类：机构职能类", saved.getBizColumn5());
        Assert.assertEquals("bizColumn6应一致", "BC6_是否第三方制作：否", saved.getBizColumn6());
        Assert.assertEquals("bizColumn7应一致", "BC7_是否涉密：否", saved.getBizColumn7());
        Assert.assertEquals("bizColumn8应一致", "BC8_档案盒号：XXGK-2026-A-0113", saved.getBizColumn8());

        System.out.println("answerFilePath + bizColumn1~8(完整8项) 专项覆盖测试通过");
    }

    /**
     * 测试修改办理单 - 更新撤销字段 + answerFilePath 更新断言
     * 确保更新语句中包含这些字段的 SET 子句
     */
    @Test
    public void testUpdateProcOrderRevokeAndAnswerFields() {
        XxgkProcOrder order = createBaseProcOrder("1140");
        xxgkProcOrderMapper.insertXxgkProcOrder(order);
        Long id = order.getId();

        // 更新：模拟用户确认撤销 + 上传答复书PDF
        XxgkProcOrder updateData = new XxgkProcOrder();
        updateData.setId(id);
        updateData.setRevokeFlag(1);
        updateData.setRevokeStatus("REVOKED");
        updateData.setRevokeReason("更新：申请人电话申请撤单");
        updateData.setAnswerFilePath("/xxgk/answer/2026/updated/BL-2026-1140.pdf");
        updateData.setOaTaskId("OA-UPDATED-2026-1140");
        updateData.setBizColumn4("BC4_更新后的会签信息");
        updateData.setUpdateBy("test_update_fields");

        int result = xxgkProcOrderMapper.updateXxgkProcOrder(updateData);
        Assert.assertEquals("更新应成功", 1, result);

        XxgkProcOrder updated = xxgkProcOrderMapper.selectXxgkProcOrderById(id);
        Assert.assertEquals("revokeFlag更新为1", Integer.valueOf(1), updated.getRevokeFlag());
        Assert.assertEquals("revokeStatus更新为REVOKED", "REVOKED", updated.getRevokeStatus());
        Assert.assertEquals("revokeReason应更新", "更新：申请人电话申请撤单", updated.getRevokeReason());
        Assert.assertEquals("answerFilePath应更新",
                "/xxgk/answer/2026/updated/BL-2026-1140.pdf", updated.getAnswerFilePath());
        Assert.assertEquals("oaTaskId应更新", "OA-UPDATED-2026-1140", updated.getOaTaskId());
        Assert.assertEquals("bizColumn4应更新", "BC4_更新后的会签信息", updated.getBizColumn4());

        System.out.println("XxgkProcOrder更新语句中撤销/答复/扩展预留列字段SET子句验证通过");
    }
}