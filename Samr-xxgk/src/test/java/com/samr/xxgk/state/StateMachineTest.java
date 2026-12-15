package com.samr.xxgk.state;

import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkAuditOperLog;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.dto.XxgkFileDto;
import com.samr.xxgk.mapper.XxgkApplyMapper;
import com.samr.xxgk.mapper.XxgkAttachMapper;
import com.samr.xxgk.mapper.XxgkBizOperMapper;
import com.samr.xxgk.mapper.XxgkProcOrderMapper;
import com.samr.xxgk.service.IXxgkAttachService;
import com.samr.xxgk.service.IXxgkAuditOperLogService;
import com.samr.xxgk.service.IXxgkBizOperService;
import com.samr.xxgk.service.IXxgkPdfService;
import com.samr.xxgk.service.IXxgkProcOrderService;
import com.samr.xxgk.service.IXxgkSeqService;
import com.samr.xxgk.service.IXxgkStorageService;
import com.samr.xxgk.service.IXxgkWorkCalendarService;
import com.samr.xxgk.state.rule.*;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/**
 * 状态机测试类
 * <p>
 * 测试用例编号规则：
 *   T01-T24（含 T22B）: 正常系（Happy Path）—— 验证各 Rule 的 evaluate() + execute() 正确性
 *   E01-E14: 异常系（Error Path）—— 验证前态校验拒绝、参数校验异常、Dispatcher 异常
 *   D01-D03: Dispatcher 集成测试
 *
 * 20261120 同步 261117-261119 状态机重构（测试方法随最新代码更新）：
 *   - TransferOaRule：procOrders 前端 Map 入参经 ObjectMapper 转 XxgkProcOrder（测试改传 Map）
 *   - GenerateUploadPdfRule：改为单办理单粒度（orderNo 取自 ctx），执行依赖 pdf/storage/attach 服务（新增 mock 打桩）
 *   - SubmitApplicationRule/FormalReviewRejectRule：走 updateXxgkApply 整单更新
 *   - ConfirmRevokeRule：evaluate 按申请单 revoked_status 判定，execute 批量撤销全部办理单
 *   - UploadDelayDocRule：新增 delayWorkdays 入参校验 + 工作日历顺延 deadlineAt
 *   - ManualAdjustRule：参数改名（targetStatus/targetDeadlineAt/targetPriority/newOrderSeq），分申请单级/办理单级
 *   - FormalReviewPassRule：邮寄/窗口未登记收件时间不再硬阻断，降级 warn + applyAt 兜底（E13/E14 改为验证兜底行为）
 * <p>
 * 技术栈：JUnit 4 + Mockito 3.9.0
 * 运行方式：mvn -pl Samr-xxgk test -Dtest=StateMachineTest
 * 逐条运行示例：mvn -pl Samr-xxgk test -Dtest=StateMachineTest#T01_submit_DRAFT_to_SUBMITTED
 *
 * @author samr
 */
@RunWith(MockitoJUnitRunner.Silent.class)
public class StateMachineTest
{
    // ================================================================
    // Mock 依赖（注入到每个 Rule 的 AbstractStateRule protected 字段）
    // ================================================================
    @Mock
    private XxgkApplyMapper applyMapper;

    @Mock
    private XxgkProcOrderMapper procOrderMapper;

    @Mock
    private IXxgkProcOrderService procOrderService;

    @Mock
    private IXxgkAuditOperLogService auditLogService;

    @Mock
    private IXxgkBizOperService bizOperService;

    @Mock
    private IXxgkWorkCalendarService workCalendarService;

    // 20261120 同步：状态机重构后 Rule 新增的执行依赖（PDF 生成/存储/附件/序列/改号联动）
    @Mock
    private IXxgkAttachService attachService;

    @Mock
    private IXxgkPdfService pdfService;

    @Mock
    private IXxgkStorageService storageService;

    @Mock
    private IXxgkSeqService seqService;

    @Mock
    private XxgkBizOperMapper bizOperMapper;

    @Mock
    private XxgkAttachMapper attachMapper;

    // ================================================================
    // 被测 Rule（Mockito 自动注入上方 Mock 到 AbstractStateRule 字段）
    // ================================================================
    @InjectMocks
    private SubmitApplicationRule submitRule;
    @InjectMocks
    private WithdrawApplicationRule withdrawRule;
    @InjectMocks
    private FormalReviewPassRule formalReviewPassRule;
    @InjectMocks
    private FormalReviewRejectRule formalReviewRejectRule;
    @InjectMocks
    private TransferOaRule transferOaRule;
    @InjectMocks
    private GenerateUploadPdfRule generateUploadPdfRule;
    @InjectMocks
    private UploadSupplementDocRule uploadSupplementDocRule;
    @InjectMocks
    private UploadConsultDocRule uploadConsultDocRule;
    @InjectMocks
    private UploadDelayDocRule uploadDelayDocRule;
    @InjectMocks
    private UploadReplyDocRule uploadReplyDocRule;
    @InjectMocks
    private FinishArchiveRule finishArchiveRule;
    @InjectMocks
    private ContactRevokeRule contactRevokeRule;
    @InjectMocks
    private ConfirmRevokeRule confirmRevokeRule;
    @InjectMocks
    private CloseApplicationRule closeApplicationRule;
    @InjectMocks
    private ManualAdjustRule manualAdjustRule;
    @InjectMocks
    private UploadSupplementMaterialRule uploadSupplementMaterialRule;

    // ================================================================
    // 测试常量
    // ================================================================
    private static final String APPLY_NO = "XXGK-2026-TEST";
    private static final String ORDER_NO = "GK-OA-2026-TEST";
    private static final String ORDER_NO_2 = "GK-OA-2026-TEST2";
    private static final String OP_ID = "1";
    private static final String OP_NAME = "testAdmin";
    private static final String OP_ROLE = "admin";

    // ================================================================
    // 工具方法：构建测试数据
    // ================================================================

    /** 构建申请单测试对象 */
    private XxgkApply buildApply(String applyNo, String status)
    {
        XxgkApply apply = new XxgkApply();
        apply.setId(1L);
        apply.setApplyNo(applyNo);
        apply.setApplyStatus(status);
        return apply;
    }

    /** 构建办理单测试对象 */
    private XxgkProcOrder buildProcOrder(String orderNo, String applyNo, String procStatus)
    {
        XxgkProcOrder order = new XxgkProcOrder();
        order.setId(100L);
        order.setOrderNo(orderNo);
        order.setApplyNo(applyNo);
        order.setProcStatus(procStatus);
        return order;
    }

    /** 构建指定日期（00:00:00，无时分秒） */
    private Date date(int year, int month, int day)
    {
        Calendar c = Calendar.getInstance();
        c.set(year, month, day, 0, 0, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTime();
    }

    /** 构建 TriggerContext */
    private TriggerContext buildContext(String applyNo, String orderNo)
    {
        TriggerContext ctx = new TriggerContext();
        ctx.setApplyNo(applyNo);
        ctx.setOrderNo(orderNo);
        ctx.setOperatorId(OP_ID);
        ctx.setOperatorName(OP_NAME);
        ctx.setOperatorRole(OP_ROLE);
        return ctx;
    }

    /** mock 申请单查询返回指定状态 */
    private void mockApplyStatus(String applyNo, String status)
    {
        when(applyMapper.selectXxgkApplyByApplyNo(applyNo))
                .thenReturn(buildApply(applyNo, status));
    }

    /** mock 办理单查询返回指定状态 */
    private void mockProcStatus(String orderNo, String applyNo, String procStatus)
    {
        when(procOrderMapper.selectByOrderNo(orderNo))
                .thenReturn(buildProcOrder(orderNo, applyNo, procStatus));
    }

    // ================================================================
    // ==================== 正常系 T01-T24 ====================
    // ================================================================

    // -------- 主流程：提交→审查→分拨→生成PDF→答复→办结 --------

    /**
     * T01: 提交申请 DRAFT → SUBMITTED
     */
    @Test
    public void T01_submit_DRAFT_to_SUBMITTED()
    {
        mockApplyStatus(APPLY_NO, "DRAFT");
        TriggerContext ctx = buildContext(APPLY_NO, null);

        assertTrue("DRAFT状态下应允许提交", submitRule.evaluate(ctx));
        submitRule.execute(ctx);

        verify(applyMapper).updateXxgkApply(any(XxgkApply.class));
        verify(procOrderService).rebuildApplyAggregates(APPLY_NO);
        verify(auditLogService).insertAuditOperLog(any());
    }

    /**
     * T02: 提交申请 INPUT → SUBMITTED（INPUT也允许提交）
     */
    @Test
    public void T02_submit_INPUT_to_SUBMITTED()
    {
        mockApplyStatus(APPLY_NO, "INPUT");
        TriggerContext ctx = buildContext(APPLY_NO, null);

        assertTrue("INPUT状态下应允许提交", submitRule.evaluate(ctx));
        submitRule.execute(ctx);

        verify(applyMapper).updateXxgkApply(any(XxgkApply.class));
    }

    /**
     * T03: 形式审查通过 SUBMITTED → ACCEPTED
     */
    @Test
    public void T03_formalReviewPass_SUBMITTED_to_ACCEPTED()
    {
        mockApplyStatus(APPLY_NO, "SUBMITTED");
        TriggerContext ctx = buildContext(APPLY_NO, null);

        assertTrue("SUBMITTED状态下应允许形式审查通过", formalReviewPassRule.evaluate(ctx));
        formalReviewPassRule.execute(ctx);

        verify(applyMapper).updateStatusByApplyNo(APPLY_NO, "ACCEPTED", OP_NAME);
        verify(procOrderService).rebuildApplyAggregates(APPLY_NO);
    }

    /**
     * T04: 分拨OA ACCEPTED → TRANSFERRED（生成1条办理单）
     * <p>
     * 20261120 同步：TransferOaRule 用 ObjectMapper 把前端 Map 负载转 XxgkProcOrder，
     * 测试按前端契约传 Map。注：XxgkProcOrder.getOaDocNo() 是动态拼接的只读属性（无 setter），
     * 转换器已配置 FAIL_ON_UNKNOWN_PROPERTIES=false 忽略未知属性（20261120 修复），
     * 含 oaDocNo 的负载不再抛 UnrecognizedPropertyException
     */
    @Test
    public void T04_transferOa_ACCEPTED_to_TRANSFERRED_singleOrder()
    {
        mockApplyStatus(APPLY_NO, "ACCEPTED");
        TriggerContext ctx = buildContext(APPLY_NO, null);

        // 准备1条办理单（前端提交的 Map 负载）
        Map<String, Object> orderMap = new HashMap<>();
        orderMap.put("orderNo", ORDER_NO);
        Map<String, Object> extraParams = new HashMap<>();
        extraParams.put("procOrders", Collections.singletonList(orderMap));
        ctx.setExtraParams(extraParams);

        assertTrue("ACCEPTED状态下应允许分拨OA", transferOaRule.evaluate(ctx));
        transferOaRule.execute(ctx);

        // 验证批量插入并断言转换后办理单的关键字段
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<XxgkProcOrder>> captor = ArgumentCaptor.forClass(List.class);
        verify(procOrderMapper).batchInsertProcOrders(captor.capture());
        XxgkProcOrder saved = captor.getValue().get(0);
        assertEquals(ORDER_NO, saved.getOrderNo());
        assertEquals("TRANSFERRED", saved.getProcStatus());
        assertEquals(Integer.valueOf(0), saved.getSuppFlag());
        // 验证申请单状态更新为TRANSFERRED
        verify(applyMapper).updateStatusByApplyNo(APPLY_NO, "TRANSFERRED", OP_NAME);
        // 验证聚合触发
        verify(procOrderService).rebuildApplyAggregates(APPLY_NO);
    }

    /**
     * T05: 分拨OA ACCEPTED → TRANSFERRED（生成2条办理单）
     * <p>
     * 20261120 同步：同 T04，procOrders 改传前端 Map 负载
     */
    @Test
    public void T05_transferOa_ACCEPTED_to_TRANSFERRED_multiOrders()
    {
        mockApplyStatus(APPLY_NO, "ACCEPTED");
        TriggerContext ctx = buildContext(APPLY_NO, null);

        // 准备2条办理单（前端提交的 Map 负载）
        Map<String, Object> orderMap1 = new HashMap<>();
        orderMap1.put("orderNo", ORDER_NO);
        Map<String, Object> orderMap2 = new HashMap<>();
        orderMap2.put("orderNo", ORDER_NO_2);
        Map<String, Object> extraParams = new HashMap<>();
        extraParams.put("procOrders", Arrays.asList(orderMap1, orderMap2));
        ctx.setExtraParams(extraParams);

        assertTrue(transferOaRule.evaluate(ctx));
        transferOaRule.execute(ctx);

        // 验证2条办理单批量插入（经 Map 转换后字段正确）
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<XxgkProcOrder>> captor = ArgumentCaptor.forClass(List.class);
        verify(procOrderMapper).batchInsertProcOrders(captor.capture());
        List<XxgkProcOrder> savedOrders = captor.getValue();
        assertEquals(2, savedOrders.size());
        assertEquals(ORDER_NO, savedOrders.get(0).getOrderNo());
        assertEquals("TRANSFERRED", savedOrders.get(0).getProcStatus());
        assertEquals(ORDER_NO_2, savedOrders.get(1).getOrderNo());
        assertEquals("TRANSFERRED", savedOrders.get(1).getProcStatus());
        verify(applyMapper).updateStatusByApplyNo(APPLY_NO, "TRANSFERRED", OP_NAME);
    }

    /**
     * T06: 生成PDF并上传OA TRANSFERRED → PROCESSING（单条办理单）
     * <p>
     * 20261120 同步：GenerateUploadPdfRule 重构为单办理单粒度（orderNo 取自 ctx，
     * 不再收 extraParams.orderNos），且执行依赖 pdfService/storageService/attachService，需打桩
     */
    @Test
    public void T06_generatePdf_TRANSFERRED_to_PROCESSING_single() throws Exception
    {
        mockApplyStatus(APPLY_NO, "TRANSFERRED");
        mockProcStatus(ORDER_NO, APPLY_NO, "TRANSFERRED");
        stubPdfPipeline();
        TriggerContext ctx = buildContext(APPLY_NO, ORDER_NO);

        assertTrue("TRANSFERRED状态下应允许生成PDF", generateUploadPdfRule.evaluate(ctx));
        generateUploadPdfRule.execute(ctx);

        // 验证办理单状态更新为PROCESSING
        ArgumentCaptor<XxgkProcOrder> captor = ArgumentCaptor.forClass(XxgkProcOrder.class);
        verify(procOrderMapper).updateXxgkProcOrder(captor.capture());
        assertEquals("PROCESSING", captor.getValue().getProcStatus());
        // 验证聚合触发
        verify(procOrderService).rebuildApplyAggregates(APPLY_NO);
    }

    /**
     * T07: 生成PDF并上传OA TRANSFERRED → PROCESSING（多条办理单）
     * <p>
     * 20261120 同步：规则重构为单办理单粒度（orderNo 取自 ctx），
     * 多单场景由调用方逐单 dispatch，本用例连续执行两次模拟
     */
    @Test
    public void T07_generatePdf_TRANSFERRED_to_PROCESSING_multi() throws Exception
    {
        mockApplyStatus(APPLY_NO, "TRANSFERRED");
        mockProcStatus(ORDER_NO, APPLY_NO, "TRANSFERRED");
        mockProcStatus(ORDER_NO_2, APPLY_NO, "TRANSFERRED");
        stubPdfPipeline();

        generateUploadPdfRule.execute(buildContext(APPLY_NO, ORDER_NO));
        generateUploadPdfRule.execute(buildContext(APPLY_NO, ORDER_NO_2));

        verify(procOrderMapper, times(2)).updateXxgkProcOrder(any());
        verify(procOrderService, times(2)).rebuildApplyAggregates(APPLY_NO);
    }

    /**
     * T08: 上传答复书 PROCESSING → ANSWERED
     */
    @Test
    public void T08_uploadReplyDoc_PROCESSING_to_ANSWERED()
    {
        mockProcStatus(ORDER_NO, APPLY_NO, "PROCESSING");
        TriggerContext ctx = buildContext(APPLY_NO, ORDER_NO);

        assertTrue("PROCESSING状态下应允许上传答复书", uploadReplyDocRule.evaluate(ctx));
        uploadReplyDocRule.execute(ctx);

        ArgumentCaptor<XxgkProcOrder> captor = ArgumentCaptor.forClass(XxgkProcOrder.class);
        verify(procOrderMapper).updateXxgkProcOrder(captor.capture());
        assertEquals("ANSWERED", captor.getValue().getProcStatus());
        assertEquals(Integer.valueOf(1), captor.getValue().getAnswerFlag());
        assertNotNull(captor.getValue().getAnswerAt());
        verify(procOrderService).rebuildApplyAggregates(APPLY_NO);
    }

    /**
     * T09: 办结归档 ANSWERED → FINISHED（单条办理单）
     */
    @Test
    public void T09_finishArchive_ANSWERED_to_FINISHED_single()
    {
        mockProcStatus(ORDER_NO, APPLY_NO, "ANSWERED");
        TriggerContext ctx = buildContext(APPLY_NO, null);
        ctx.setPublicDocNo("GK-2026-001");

        Map<String, Object> extraParams = new HashMap<>();
        extraParams.put("orderNos", Collections.singletonList(ORDER_NO));
        ctx.setExtraParams(extraParams);

        assertTrue("ANSWERED状态下应允许办结归档", finishArchiveRule.evaluate(ctx));
        finishArchiveRule.execute(ctx);

        ArgumentCaptor<XxgkProcOrder> captor = ArgumentCaptor.forClass(XxgkProcOrder.class);
        verify(procOrderMapper).updateXxgkProcOrder(captor.capture());
        assertEquals("FINISHED", captor.getValue().getProcStatus());
        assertNotNull(captor.getValue().getFinishedAt());
        verify(procOrderService).rebuildApplyAggregates(APPLY_NO);
    }

    /**
     * T10: 办结归档 ANSWERED → FINISHED（多条办理单全部ANSWERED）
     */
    @Test
    public void T10_finishArchive_ANSWERED_to_FINISHED_multi()
    {
        mockProcStatus(ORDER_NO, APPLY_NO, "ANSWERED");
        mockProcStatus(ORDER_NO_2, APPLY_NO, "ANSWERED");
        TriggerContext ctx = buildContext(APPLY_NO, null);

        Map<String, Object> extraParams = new HashMap<>();
        extraParams.put("orderNos", Arrays.asList(ORDER_NO, ORDER_NO_2));
        ctx.setExtraParams(extraParams);

        assertTrue(finishArchiveRule.evaluate(ctx));
        finishArchiveRule.execute(ctx);

        verify(procOrderMapper, times(2)).updateXxgkProcOrder(any());
    }

    // -------- 驳回-重提流程 --------

    /**
     * T11: 形式审查驳回 SUBMITTED → NEED_MODIFY
     * <p>
     * 20261120 同步：规则改走 updateXxgkApply 整单更新（同时写入 FORM_VIEW_REMARK 驳回原因）
     */
    @Test
    public void T11_formalReviewReject_SUBMITTED_to_NEED_MODIFY()
    {
        mockApplyStatus(APPLY_NO, "SUBMITTED");
        TriggerContext ctx = buildContext(APPLY_NO, null);
        ctx.setRejectReason("申请内容不明确");

        assertTrue("SUBMITTED状态下应允许形式审查驳回", formalReviewRejectRule.evaluate(ctx));
        formalReviewRejectRule.execute(ctx);

        ArgumentCaptor<XxgkApply> captor = ArgumentCaptor.forClass(XxgkApply.class);
        verify(applyMapper).updateXxgkApply(captor.capture());
        assertEquals("NEED_MODIFY", captor.getValue().getApplyStatus());
        assertEquals("申请内容不明确", captor.getValue().getFormViewRemark());
    }

    /**
     * T12: 重新提交 NEED_MODIFY → SUBMITTED（合并到 SubmitApplicationRule）
     */
    @Test
    public void T12_resubmit_NEED_MODIFY_to_SUBMITTED()
    {
        mockApplyStatus(APPLY_NO, "NEED_MODIFY");
        TriggerContext ctx = buildContext(APPLY_NO, null);

        assertTrue("NEED_MODIFY状态下应允许提交", submitRule.evaluate(ctx));
        submitRule.execute(ctx);

        verify(applyMapper).updateXxgkApply(any(XxgkApply.class));
    }

    /**
     * T13: 撤回到草稿 SUBMITTED → DRAFT
     */
    @Test
    public void T13_withdraw_SUBMITTED_to_DRAFT()
    {
        mockApplyStatus(APPLY_NO, "SUBMITTED");
        TriggerContext ctx = buildContext(APPLY_NO, null);

        assertTrue("SUBMITTED状态下应允许撤回", withdrawRule.evaluate(ctx));
        withdrawRule.execute(ctx);

        verify(applyMapper).updateStatusByApplyNo(APPLY_NO, "DRAFT", OP_NAME);
        // 受理前撤回需回填撤销标记（聚合会按办理单把 revoked_status 置空，Rule 必须显式回填）
        verify(applyMapper).updateRevokedStatusByApplyNo(APPLY_NO, "REVOKED", OP_NAME);
    }

    // -------- 补正流程 --------
    /**
     * T15: 申请人上传补正材料 WAIT_SUPP → SUPP_COMPLETED
     */
    @Test
    public void T15_uploadSupplementMaterial_WAIT_SUPP_to_COMPLETED()
    {
        XxgkProcOrder proc = buildProcOrder(ORDER_NO, APPLY_NO, "PROCESSING");
        proc.setSuppStatus("WAIT_SUPP");
        when(procOrderMapper.selectByOrderNo(ORDER_NO)).thenReturn(proc);
        TriggerContext ctx = buildContext(APPLY_NO, ORDER_NO);

        assertTrue("WAIT_SUPP状态下应允许上传补正材料", uploadSupplementMaterialRule.evaluate(ctx));
        uploadSupplementMaterialRule.execute(ctx);

        ArgumentCaptor<XxgkProcOrder> captor = ArgumentCaptor.forClass(XxgkProcOrder.class);
        verify(procOrderMapper).updateXxgkProcOrder(captor.capture());
        assertEquals("SUPP_COMPLETED", captor.getValue().getSuppStatus());
    }

    // -------- 征询/延期流程 --------

    /**
     * T17: 发出征询函 PROCESSING → consultFlag=1, consultStatus=CONSULTING
     */
    @Test
    public void T17_uploadConsultDoc_PROCESSING()
    {
        mockProcStatus(ORDER_NO, APPLY_NO, "PROCESSING");
        TriggerContext ctx = buildContext(APPLY_NO, ORDER_NO);

        assertTrue("PROCESSING状态下应允许发出征询函", uploadConsultDocRule.evaluate(ctx));
        uploadConsultDocRule.execute(ctx);

        ArgumentCaptor<XxgkProcOrder> captor = ArgumentCaptor.forClass(XxgkProcOrder.class);
        verify(procOrderMapper).updateXxgkProcOrder(captor.capture());
        assertEquals(Integer.valueOf(1), captor.getValue().getConsultFlag());
        assertEquals("CONSULTING", captor.getValue().getConsultStatus());
        assertNotNull(captor.getValue().getConsultStartAt());
    }

    /**
     * T18: 延期通知 PROCESSING → extendFlag=1
     * <p>
     * 20261120 同步：规则新增 delayWorkdays 入参校验（正整数且>0），
     * 并按工作日历顺延 deadlineAt
     */
    @Test
    public void T18_uploadDelayDoc_PROCESSING()
    {
        mockProcStatus(ORDER_NO, APPLY_NO, "PROCESSING");
        TriggerContext ctx = buildContext(APPLY_NO, ORDER_NO);
        // 延期工作日数入参 + 打桩工作日历顺延结果
        Map<String, Object> extraParams = new HashMap<>();
        extraParams.put("delayWorkdays", 5);
        ctx.setExtraParams(extraParams);
        Date newDeadline = date(2026, Calendar.NOVEMBER, 20);
        when(workCalendarService.calculateDeadlineByWorkdays(any(Date.class), eq(5))).thenReturn(newDeadline);

        assertTrue("PROCESSING状态下应允许延期通知", uploadDelayDocRule.evaluate(ctx));
        uploadDelayDocRule.execute(ctx);

        ArgumentCaptor<XxgkProcOrder> captor = ArgumentCaptor.forClass(XxgkProcOrder.class);
        verify(procOrderMapper).updateXxgkProcOrder(captor.capture());
        assertEquals(Integer.valueOf(1), captor.getValue().getExtendFlag());
        assertNotNull(captor.getValue().getExtendNoticeAt());
        assertEquals(newDeadline, captor.getValue().getDeadlineAt());
    }

    // -------- 撤销流程 --------

    /**
     * T19: 联系撤销 PROCESSING → revokeFlag=1, revokeStatus=NEGO_REVOKE
     */
    @Test
    public void T19_contactRevoke_PROCESSING_to_NEGO_REVOKE()
    {
        mockProcStatus(ORDER_NO, APPLY_NO, "PROCESSING");
        TriggerContext ctx = buildContext(APPLY_NO, ORDER_NO);
        ctx.setCloseReason("申请人主动要求撤销");

        assertTrue("PROCESSING状态下应允许联系撤销", contactRevokeRule.evaluate(ctx));
        contactRevokeRule.execute(ctx);

        ArgumentCaptor<XxgkProcOrder> captor = ArgumentCaptor.forClass(XxgkProcOrder.class);
        verify(procOrderMapper).updateXxgkProcOrder(captor.capture());
        assertEquals(Integer.valueOf(1), captor.getValue().getRevokeFlag());
        assertEquals("NEGO_REVOKE", captor.getValue().getRevokeStatus());
        assertEquals("申请人主动要求撤销", captor.getValue().getRevokeReason());
    }

    /**
     * T20: 确认撤销 NEGO_REVOKE → REVOKED
     * <p>
     * 20261120 同步：evaluate 改为按申请单 revoked_status=NEGO_REVOKE 判定（不要求 orderNo）；
     * execute 批量撤销申请单下全部办理单（selectByApplyNo），申请单撤销状态由聚合回写
     */
    @Test
    public void T20_confirmRevoke_NEGO_REVOKE_to_REVOKED()
    {
        XxgkApply apply = buildApply(APPLY_NO, "PROCESSING");
        apply.setRevokedStatus("NEGO_REVOKE");
        when(applyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);
        XxgkProcOrder o1 = buildProcOrder(ORDER_NO, APPLY_NO, "PROCESSING");
        when(procOrderMapper.selectByApplyNo(APPLY_NO)).thenReturn(Collections.singletonList(o1));
        TriggerContext ctx = buildContext(APPLY_NO, null);

        assertTrue("NEGO_REVOKE状态下应允许确认撤销", confirmRevokeRule.evaluate(ctx));
        confirmRevokeRule.execute(ctx);

        ArgumentCaptor<XxgkProcOrder> captor = ArgumentCaptor.forClass(XxgkProcOrder.class);
        verify(procOrderMapper).updateXxgkProcOrder(captor.capture());
        assertEquals("REVOKED", captor.getValue().getProcStatus());
        assertEquals("REVOKED", captor.getValue().getRevokeStatus());
        assertNotNull(captor.getValue().getRevokeConfirmAt());
    }

    // -------- 关闭申请/人工干预 --------

    /**
     * T21: 关闭申请 TRANSFERRED → CLOSED（批量关闭未完成办理单）
     */
    @Test
    public void T21_closeApplication_TRANSFERRED_to_CLOSED()
    {
        mockApplyStatus(APPLY_NO, "TRANSFERRED");
        // mock 申请单完整对象（CloseApplicationRule 中需要 getCurrentApply）
        XxgkApply apply = buildApply(APPLY_NO, "TRANSFERRED");
        when(applyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);
        // mock 办理单列表（1条TRANSFERRED + 1条ANSWERED，只有TRANSFERRED应被关闭）
        XxgkProcOrder o1 = buildProcOrder(ORDER_NO, APPLY_NO, "TRANSFERRED");
        XxgkProcOrder o2 = buildProcOrder(ORDER_NO_2, APPLY_NO, "ANSWERED");
        when(procOrderMapper.selectByApplyNo(APPLY_NO)).thenReturn(Arrays.asList(o1, o2));

        TriggerContext ctx = buildContext(APPLY_NO, null);
        ctx.setCloseReason("OTHER");

        assertTrue("TRANSFERRED状态下应允许关闭申请", closeApplicationRule.evaluate(ctx));
        closeApplicationRule.execute(ctx);

        // 验证只关闭了1条非终态办理单（TRANSFERRED被关闭，ANSWERED跳过）
        verify(procOrderMapper, times(1)).updateXxgkProcOrder(any());
        // 验证申请单状态更新为CLOSED
        verify(applyMapper).updateXxgkApply(any());
        assertEquals("CLOSED", apply.getApplyStatus());
        assertEquals("OTHER", apply.getCloseReason());
    }

    /**
     * T22: 人工干预——办理单级状态调整
     * <p>
     * 20261120 同步：ManualAdjustRule 参数改名（targetStatus/targetDeadlineAt/targetPriority/newOrderSeq），
     * 并按申请单级/办理单级分治（申请单下有办理单时禁止申请单级调整）
     */
    @Test
    public void T22_manualAdjust_procScope_targetStatus()
    {
        XxgkProcOrder o1 = buildProcOrder(ORDER_NO, APPLY_NO, "PROCESSING");
        when(procOrderMapper.selectByOrderNo(ORDER_NO)).thenReturn(o1);

        TriggerContext ctx = buildContext(APPLY_NO, ORDER_NO);
        ctx.setRemarkContent("人工干预测试：强制改为ANSWERED");
        Map<String, Object> extraParams = new HashMap<>();
        extraParams.put("targetStatus", "ANSWERED");
        ctx.setExtraParams(extraParams);

        assertTrue("人工干预只要applyNo非空即可", manualAdjustRule.evaluate(ctx));
        manualAdjustRule.execute(ctx);

        verify(procOrderMapper).updateXxgkProcOrder(any());
        assertEquals("ANSWERED", o1.getProcStatus());
    }

    /**
     * T22B: 人工干预——申请单级状态调整（申请单下无办理单时允许直接改申请单状态）
     */
    @Test
    public void T22B_manualAdjust_applyScope_targetStatus()
    {
        XxgkApply apply = buildApply(APPLY_NO, "PROCESSING");
        when(applyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);
        when(procOrderMapper.selectByApplyNo(APPLY_NO)).thenReturn(Collections.emptyList());

        TriggerContext ctx = buildContext(APPLY_NO, null);
        ctx.setRemarkContent("人工干预测试：申请单强制改为ANSWERED");
        Map<String, Object> extraParams = new HashMap<>();
        extraParams.put("targetStatus", "ANSWERED");
        ctx.setExtraParams(extraParams);

        manualAdjustRule.execute(ctx);

        verify(applyMapper).updateXxgkApply(any());
        assertEquals("ANSWERED", apply.getApplyStatus());
    }

    /**
     * T25A: 人工调整——改文书序号成功（20261120 新增，覆盖改号分支）
     * 验证：序号落库、ORDER_NO 联动重算（BL-年-4位）、计数器推进、
     *       流水/附件跟随刷新号、申请书 PDF 显示名重算
     */
    @Test
    public void T25A_manualAdjust_changeOrderSeq_success()
    {
        XxgkApply apply = buildApply(APPLY_NO, "PROCESSING");
        when(applyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);

        XxgkProcOrder o1 = buildProcOrder("BL-2026-0010", APPLY_NO, "PROCESSING");
        o1.setOrderYear(2026);
        o1.setOrderSeq(10);
        when(procOrderMapper.selectByOrderNo("BL-2026-0010")).thenReturn(o1);
        when(procOrderMapper.countYearSeqConflict(2026, 5, "BL-2026-0010")).thenReturn(0);

        TriggerContext ctx = buildContext(APPLY_NO, "BL-2026-0010");
        ctx.setRemarkContent("改号测试：10改5");
        Map<String, Object> extraParams = new HashMap<>();
        extraParams.put("newOrderSeq", 5);
        ctx.setExtraParams(extraParams);

        assertTrue("改号仅办理单级，evaluate 恒真", manualAdjustRule.evaluate(ctx));
        manualAdjustRule.execute(ctx);

        // 序号落库 + 办理单号联动重算
        assertEquals(Integer.valueOf(5), o1.getOrderSeq());
        assertEquals("BL-2026-0005", o1.getOrderNo());
        // 联动：计数器只进不退推进、业务流水/附件跟随刷新号、PDF 显示名重算（物理文件不动）
        verify(seqService).advanceTo(IXxgkSeqService.ORDER, 2026, 5);
        verify(bizOperMapper).updateOrderNoByApplyAndOld(APPLY_NO, "BL-2026-0010", "BL-2026-0005");
        verify(attachMapper).updateOrderNoByApplyAndOld(APPLY_NO, "BL-2026-0010", "BL-2026-0005");
        verify(attachMapper).updateApplyPdfFileName(APPLY_NO, "BL-2026-0005", "公开办字〔2026〕5号申请单.pdf");
        verify(procOrderMapper).updateXxgkProcOrder(any());
    }

    /**
     * T25B: 人工调整——目标序号同年已被占用，拒绝改号且不产生任何写操作
     */
    @Test
    public void T25B_manualAdjust_changeOrderSeq_conflictRejected()
    {
        XxgkApply apply = buildApply(APPLY_NO, "PROCESSING");
        when(applyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);

        XxgkProcOrder o1 = buildProcOrder("BL-2026-0010", APPLY_NO, "PROCESSING");
        o1.setOrderYear(2026);
        o1.setOrderSeq(10);
        when(procOrderMapper.selectByOrderNo("BL-2026-0010")).thenReturn(o1);
        when(procOrderMapper.countYearSeqConflict(2026, 5, "BL-2026-0010")).thenReturn(1);

        TriggerContext ctx = buildContext(APPLY_NO, "BL-2026-0010");
        ctx.setRemarkContent("对账纠错改号");
        Map<String, Object> extraParams = new HashMap<>();
        extraParams.put("newOrderSeq", 5);
        ctx.setExtraParams(extraParams);

        try
        {
            manualAdjustRule.execute(ctx);
            assertTrue("序号冲突必须拒绝", false);
        }
        catch (IllegalArgumentException ex)
        {
            assertTrue("提示应说明占用：" + ex.getMessage(),
                    ex.getMessage().contains("已被其他办理单占用"));
        }
        // 冲突时不推进计数器、不落库、不刷任何业务数据
        verify(seqService, never()).advanceTo(anyString(), any(), anyInt());
        verify(procOrderMapper, never()).updateXxgkProcOrder(any());
        verify(bizOperMapper, never()).updateOrderNoByApplyAndOld(anyString(), anyString(), anyString());
        verify(attachMapper, never()).updateOrderNoByApplyAndOld(anyString(), anyString(), anyString());
    }

    /**
     * T25C: 人工调整——新序号与当前值相同，静默跳过改号（无任何写操作）
     */
    @Test
    public void T25C_manualAdjust_changeOrderSeq_sameSeqSkipped()
    {
        XxgkApply apply = buildApply(APPLY_NO, "PROCESSING");
        when(applyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);

        XxgkProcOrder o1 = buildProcOrder("BL-2026-0005", APPLY_NO, "PROCESSING");
        o1.setOrderYear(2026);
        o1.setOrderSeq(5);
        when(procOrderMapper.selectByOrderNo("BL-2026-0005")).thenReturn(o1);

        TriggerContext ctx = buildContext(APPLY_NO, "BL-2026-0005");
        ctx.setRemarkContent("误操作回填测试");
        Map<String, Object> extraParams = new HashMap<>();
        extraParams.put("newOrderSeq", 5);
        ctx.setExtraParams(extraParams);

        manualAdjustRule.execute(ctx);

        verify(seqService, never()).advanceTo(anyString(), any(), anyInt());
        verify(procOrderMapper, never()).updateXxgkProcOrder(any());
    }

    /**
     * T25D: 人工调整——终态办理单允许改号（人工维护是兜底行为，只改号不动状态）
     */
    @Test
    public void T25D_manualAdjust_changeOrderSeq_terminalStatusAllowed()
    {
        XxgkApply apply = buildApply(APPLY_NO, "FINISHED");
        when(applyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);

        XxgkProcOrder o1 = buildProcOrder("BL-2026-0010", APPLY_NO, "REVOKED");
        o1.setOrderYear(2026);
        o1.setOrderSeq(10);
        when(procOrderMapper.selectByOrderNo("BL-2026-0010")).thenReturn(o1);
        when(procOrderMapper.countYearSeqConflict(2026, 8, "BL-2026-0010")).thenReturn(0);

        TriggerContext ctx = buildContext(APPLY_NO, "BL-2026-0010");
        ctx.setRemarkContent("终态单据对账改号");
        Map<String, Object> extraParams = new HashMap<>();
        extraParams.put("newOrderSeq", 8);
        ctx.setExtraParams(extraParams);

        manualAdjustRule.execute(ctx);

        assertEquals(Integer.valueOf(8), o1.getOrderSeq());
        assertEquals("BL-2026-0008", o1.getOrderNo());
        assertEquals("终态不被改号影响", "REVOKED", o1.getProcStatus());
        verify(seqService).advanceTo(IXxgkSeqService.ORDER, 2026, 8);
        verify(procOrderMapper).updateXxgkProcOrder(any());
    }

    /**
     * T16: 上传补正通知书——TRANSFERRED/PROCESSING 下设置补正子状态与提交截止时间
     * （恢复用例：原 T16 缺失导致 UploadSupplementDocRule 无覆盖）
     */
    @Test
    public void T16_uploadSupplementDoc_PROCESSING_setsSuppFields()
    {
        XxgkProcOrder o1 = buildProcOrder(ORDER_NO, APPLY_NO, "PROCESSING");
        when(procOrderMapper.selectByOrderNo(ORDER_NO)).thenReturn(o1);
        // 补正材料提交截止 = 当前时间 + 15 个工作日（工作日历计算，mock 返回固定日期）
        when(workCalendarService.calculateDeadlineByWorkdays(any(Date.class), eq(15)))
                .thenReturn(date(2026, Calendar.OCTOBER, 30));

        TriggerContext ctx = buildContext(APPLY_NO, ORDER_NO);
        assertTrue("TRANSFERRED/PROCESSING 允许上传补正通知书", uploadSupplementDocRule.evaluate(ctx));
        uploadSupplementDocRule.execute(ctx);

        assertEquals(Integer.valueOf(1), o1.getSuppFlag());
        assertEquals("WAIT_SUPP", o1.getSuppStatus());
        assertNotNull("补正通知时间为当前", o1.getSuppNoticeAt());
        assertNotNull("上传文书即视为已通知申请人", o1.getSuppNotifyAt());
        assertEquals("截止时间取工作日历计算结果", date(2026, Calendar.OCTOBER, 30), o1.getSuppSubmitDeadline());
        verify(procOrderMapper).updateXxgkProcOrder(any());
    }

    /**
     * T26: 上传补正通知书——场合1（分拨前·申请单级）：orderNo=null + ACCEPTED + 无补正 → evaluate=true
     *      对应 F-04-047：受理后分拨前无办理单，补正挂申请单
     */
    @Test
    public void T26_uploadSupplementDoc_applyScope_evaluateTrue()
    {
        mockApplyStatus(APPLY_NO, "ACCEPTED");
        TriggerContext ctx = buildContext(APPLY_NO, null); // orderNo=null → 场合1

        assertTrue("受理后分拨前应允许在申请单级发起补正", uploadSupplementDocRule.evaluate(ctx));
    }

    /**
     * T27: 上传补正通知书——场合1 执行：写申请单补正子字段（HAS_SUPP=1 / SUPP_STATUS=WAIT_SUPP /
     *      通知双时间 / 15工作日截止），不写办理单、不触发聚合（无办理单短路）。
     *      对应 F-04-047 UploadSupplementDocRule.executeForApply
     */
    @Test
    public void T27_uploadSupplementDoc_applyScope_setsApplyFields()
    {
        XxgkApply apply = buildApply(APPLY_NO, "ACCEPTED");
        when(applyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);
        when(workCalendarService.calculateDeadlineByWorkdays(any(Date.class), eq(15)))
                .thenReturn(date(2026, Calendar.DECEMBER, 30));

        TriggerContext ctx = buildContext(APPLY_NO, null); // 场合1：orderNo=null
        uploadSupplementDocRule.execute(ctx);

        // 申请单字段正确写入
        ArgumentCaptor<XxgkApply> captor = ArgumentCaptor.forClass(XxgkApply.class);
        verify(applyMapper).updateXxgkApply(captor.capture());
        XxgkApply saved = captor.getValue();
        assertEquals(Integer.valueOf(1), saved.getHasSupp());
        assertEquals("WAIT_SUPP", saved.getSuppStatus());
        assertNotNull(saved.getSuppNoticeAt());
        assertNotNull(saved.getSuppNotifyAt());
        assertEquals(date(2026, Calendar.DECEMBER, 30), saved.getSuppSubmitDeadline());
        // 场合1 无办理单 → 不写办理单、不触发聚合（聚合会短路，Rule 故意不调）
        verify(procOrderMapper, never()).updateXxgkProcOrder(any());
        verify(procOrderService, never()).rebuildApplyAggregates(any());
    }

    /**
     * T28: 申请人上传补正材料——场合1（分拨前·申请单级）：orderNo=null + ACCEPTED + WAIT_SUPP → evaluate=true，
     *      执行后申请单 SUPP_STATUS=SUPP_COMPLETED，SUPP_RECEIVE_AT / SUPP_UPLOAD_AT 落库，不触发聚合。
     *      对应 F-04-047 UploadSupplementMaterialRule.executeForApply
     */
    @Test
    public void T28_uploadSupplementMaterial_applyScope_completesSupp()
    {
        XxgkApply apply = buildApply(APPLY_NO, "ACCEPTED");
        apply.setSuppStatus("WAIT_SUPP");
        when(applyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);

        TriggerContext ctx = buildContext(APPLY_NO, null); // 场合1：orderNo=null
        assertTrue("ACCEPTED + WAIT_SUPP 应允许申请人提交补正材料", uploadSupplementMaterialRule.evaluate(ctx));
        uploadSupplementMaterialRule.execute(ctx);

        ArgumentCaptor<XxgkApply> captor = ArgumentCaptor.forClass(XxgkApply.class);
        verify(applyMapper).updateXxgkApply(captor.capture());
        XxgkApply saved = captor.getValue();
        assertEquals("SUPP_COMPLETED", saved.getSuppStatus());
        assertNotNull(saved.getSuppReceiveAt());
        assertNotNull(saved.getSuppUploadAt());
        // 场合1 无办理单 → 不写办理单、不触发聚合
        verify(procOrderMapper, never()).updateXxgkProcOrder(any());
        verify(procOrderService, never()).rebuildApplyAggregates(any());
    }

    /**
     * T23: 形式审查通过——工作时间内提交（周一 10:00，工作日+时刻符合），受理日=次日（基准日之后第 1 个工作日）
     */
    @Test
    public void T23_acceptDate_withinWorkingHours_nextWorkday()
    {
        XxgkApply apply = buildApply(APPLY_NO, "SUBMITTED");
        apply.setApplySource("WEBSITE");
        Calendar c = Calendar.getInstance();
        c.set(2026, Calendar.SEPTEMBER, 7, 10, 0, 0); // 2026-09-07 周一 10:00（工作日+工作时间内）
        apply.setApplyAt(c.getTime());
        when(applyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);

        Date acceptDate = date(2026, Calendar.SEPTEMBER, 8);   // 周二（次日）
        Date deadline = date(2026, Calendar.OCTOBER, 6);       // 受理日 + 20 个工作日
        // isWithinWorkingHours → true（工作日 + 08:00-17:00）
        when(workCalendarService.isWithinWorkingHours(any(Date.class))).thenReturn(true);
        // workdayAfter 调用 findWorkdayAfter（受理日）；办结时限调用 calculateDeadlineByWorkdays（20）
        when(workCalendarService.findWorkdayAfter(any(Date.class), eq(1))).thenReturn(acceptDate);
        when(workCalendarService.calculateDeadlineByWorkdays(any(Date.class), eq(20))).thenReturn(deadline);

        TriggerContext ctx = buildContext(APPLY_NO, null);
        assertTrue("工作时间内提交应允许形式审查通过", formalReviewPassRule.evaluate(ctx));
        formalReviewPassRule.execute(ctx);

        // 工作时间内 → offset=1（workdayAfter(base,1) → findWorkdayAfter(base, 1)）
        verify(workCalendarService).isWithinWorkingHours(any(Date.class));
        verify(workCalendarService).findWorkdayAfter(any(Date.class), eq(1));

        ArgumentCaptor<Date> acceptCaptor = ArgumentCaptor.forClass(Date.class);
        ArgumentCaptor<Date> deadlineCaptor = ArgumentCaptor.forClass(Date.class);
        verify(applyMapper).updateAcceptInfoByApplyNo(eq(APPLY_NO), acceptCaptor.capture(), deadlineCaptor.capture(), eq(OP_NAME));
        assertEquals(acceptDate, acceptCaptor.getValue());
        assertEquals(deadline, deadlineCaptor.getValue());
    }

    /**
     * T24: 形式审查通过——工作时间外提交（周一 18:00），受理日=基准日之后第 2 个工作日（即“第 3 个工作日”）
     */
    @Test
    public void T24_acceptDate_outsideWorkingHours_thirdWorkday()
    {
        XxgkApply apply = buildApply(APPLY_NO, "SUBMITTED");
        apply.setApplySource("WEBSITE");
        Calendar c = Calendar.getInstance();
        c.set(2026, Calendar.SEPTEMBER, 7, 18, 0, 0); // 2026-09-07 周一 18:00（工作日但时刻超出）
        apply.setApplyAt(c.getTime());
        when(applyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);

        Date acceptDate = date(2026, Calendar.SEPTEMBER, 9);   // 周三（第 3 个工作日）
        Date deadline = date(2026, Calendar.OCTOBER, 7);
        // isWithinWorkingHours → false（工作日但时刻超出）
        when(workCalendarService.isWithinWorkingHours(any(Date.class))).thenReturn(false);
        when(workCalendarService.findWorkdayAfter(any(Date.class), eq(2))).thenReturn(acceptDate);
        when(workCalendarService.calculateDeadlineByWorkdays(any(Date.class), eq(20))).thenReturn(deadline);

        TriggerContext ctx = buildContext(APPLY_NO, null);
        assertTrue("工作时间外提交应允许形式审查通过", formalReviewPassRule.evaluate(ctx));
        formalReviewPassRule.execute(ctx);

        // 工作时间外 → offset=2（workdayAfter(base,2) → findWorkdayAfter(base, 2)）
        verify(workCalendarService).isWithinWorkingHours(any(Date.class));
        verify(workCalendarService).findWorkdayAfter(any(Date.class), eq(2));

        ArgumentCaptor<Date> acceptCaptor = ArgumentCaptor.forClass(Date.class);
        verify(applyMapper).updateAcceptInfoByApplyNo(eq(APPLY_NO), acceptCaptor.capture(), any(Date.class), eq(OP_NAME));
        assertEquals(acceptDate, acceptCaptor.getValue());
    }

    // ================================================================
    // ==================== 异常系 E01-E14 ====================
    // ================================================================

    /**
     * E01: DRAFT状态下尝试形式审查通过 → evaluate=false
     */
    @Test
    public void E01_formalReviewPass_from_DRAFT_evaluateFalse()
    {
        mockApplyStatus(APPLY_NO, "DRAFT");
        TriggerContext ctx = buildContext(APPLY_NO, null);

        assertFalse("DRAFT状态下不允许形式审查通过", formalReviewPassRule.evaluate(ctx));
    }

    /**
     * E02: SUBMITTED状态下尝试分拨OA → evaluate=false（需先ACCEPTED）
     */
    @Test
    public void E02_transferOa_from_SUBMITTED_evaluateFalse()
    {
        mockApplyStatus(APPLY_NO, "SUBMITTED");
        TriggerContext ctx = buildContext(APPLY_NO, null);

        assertFalse("SUBMITTED状态下不允许分拨OA", transferOaRule.evaluate(ctx));
    }

    /**
     * E03: ACCEPTED状态下尝试上传答复书(orderNo=null) → evaluate=false
     */
    @Test
    public void E03_uploadReplyDoc_noOrderNo_evaluateFalse()
    {
        TriggerContext ctx = buildContext(APPLY_NO, null);

        assertFalse("orderNo为null时上传答复书应拒绝", uploadReplyDocRule.evaluate(ctx));
    }

    /**
     * E04: CLOSED状态下尝试关闭申请 → evaluate=false（终态保护）
     */
    @Test
    public void E04_closeApplication_from_CLOSED_evaluateFalse()
    {
        mockApplyStatus(APPLY_NO, "CLOSED");
        TriggerContext ctx = buildContext(APPLY_NO, null);

        assertFalse("CLOSED终态不允许再关闭", closeApplicationRule.evaluate(ctx));
    }

    /**
     * E05: ANSWERED状态下尝试关闭申请 → evaluate=false（终态保护）
     */
    @Test
    public void E05_closeApplication_from_ANSWERED_evaluateFalse()
    {
        mockApplyStatus(APPLY_NO, "ANSWERED");
        TriggerContext ctx = buildContext(APPLY_NO, null);

        assertFalse("ANSWERED终态不允许关闭", closeApplicationRule.evaluate(ctx));
    }

    /**
     * E06: Dispatcher未找到事件对应规则 → 抛IllegalArgumentException
     */
    @Test(expected = IllegalArgumentException.class)
    public void E06_dispatcher_unknownEventCode_throwsException()
    {
        StateMachineDispatcher dispatcher = new StateMachineDispatcher();
        // 注入空的规则列表
        ReflectionTestUtils.setField(dispatcher, "rules", Collections.emptyList());
        ReflectionTestUtils.setField(dispatcher, "auditLogService", auditLogService);
        dispatcher.init();

        TriggerContext ctx = buildContext(APPLY_NO, null);
        dispatcher.dispatch("NON_EXISTENT_EVENT", ctx);
    }

    /**
     * E07: TRANSFER_OA时extraParams=null → 抛NullPointerException
     */
    @Test(expected = NullPointerException.class)
    public void E07_transferOa_nullExtraParams_throwsNPE()
    {
        mockApplyStatus(APPLY_NO, "ACCEPTED");
        TriggerContext ctx = buildContext(APPLY_NO, null);
        // extraParams 未设置（null）
        ctx.setExtraParams(null);

        transferOaRule.execute(ctx);
    }

    /**
     * E08: FINISH_ARCHIVE时办理单未全部ANSWERED → evaluate=false
     */
    @Test
    public void E08_finishArchive_notAllAnswered_evaluateFalse()
    {
        mockProcStatus(ORDER_NO, APPLY_NO, "ANSWERED");
        mockProcStatus(ORDER_NO_2, APPLY_NO, "PROCESSING"); // 这条不是ANSWERED
        TriggerContext ctx = buildContext(APPLY_NO, null);

        Map<String, Object> extraParams = new HashMap<>();
        extraParams.put("orderNos", Arrays.asList(ORDER_NO, ORDER_NO_2));
        ctx.setExtraParams(extraParams);

        assertFalse("办理单未全部ANSWERED时不允许办结归档", finishArchiveRule.evaluate(ctx));
    }

    /**
     * E09: FINISH_ARCHIVE时extraParams=null → evaluate=false
     */
    @Test
    public void E09_finishArchive_nullExtraParams_evaluateFalse()
    {
        TriggerContext ctx = buildContext(APPLY_NO, null);
        ctx.setExtraParams(null);

        assertFalse("extraParams为null时不允许办结归档", finishArchiveRule.evaluate(ctx));
    }

    /**
     * E10: CLOSE_APPLICATION时closeReason为空 → 抛IllegalArgumentException
     */
    @Test(expected = IllegalArgumentException.class)
    public void E10_closeApplication_emptyReason_throwsException()
    {
        mockApplyStatus(APPLY_NO, "TRANSFERRED");
        XxgkApply apply = buildApply(APPLY_NO, "TRANSFERRED");
        when(applyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);
        when(procOrderMapper.selectByApplyNo(APPLY_NO)).thenReturn(Collections.emptyList());

        TriggerContext ctx = buildContext(APPLY_NO, null);
        ctx.setCloseReason("");  // 空字符串

        closeApplicationRule.execute(ctx);
    }

    /**
     * E11: UploadReplyDoc时orderNo为null → evaluate=false
     */
    @Test
    public void E11_uploadReplyDoc_nullOrderNo_evaluateFalse()
    {
        TriggerContext ctx = buildContext(APPLY_NO, null);

        assertFalse("orderNo为null时上传答复书应拒绝", uploadReplyDocRule.evaluate(ctx));
    }

    /**
     * E12: ManualAdjust时remarkContent为空 → 抛IllegalArgumentException
     */
    @Test(expected = IllegalArgumentException.class)
    public void E12_manualAdjust_emptyRemark_throwsException()
    {
        TriggerContext ctx = buildContext(APPLY_NO, null);
        ctx.setRemarkContent("");  // 空字符串

        manualAdjustRule.execute(ctx);
    }

    /**
     * E13: MAIL（邮寄）方式未登记收件时间
     * <p>
     * 20261119 重构后不再硬阻断：evaluate 降级放行（warn），execute 兜底用 applyAt 作为受理基准时间。
     * 本用例改为验证"放行 + applyAt 兜底"行为
     */
    @Test
    public void E13_formalReviewPass_mailWithoutReceiveAt_fallbackToApplyAt()
    {
        XxgkApply apply = buildApply(APPLY_NO, "SUBMITTED");
        apply.setApplySource("MAIL");
        apply.setReceiveAt(null);
        apply.setApplyAt(new Date());
        when(applyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);

        Date acceptDate = date(2026, Calendar.SEPTEMBER, 8);
        Date deadline = date(2026, Calendar.OCTOBER, 6);
        when(workCalendarService.isWithinWorkingHours(any(Date.class))).thenReturn(true);
        when(workCalendarService.findWorkdayAfter(any(Date.class), eq(1))).thenReturn(acceptDate);
        when(workCalendarService.calculateDeadlineByWorkdays(any(Date.class), eq(20))).thenReturn(deadline);

        TriggerContext ctx = buildContext(APPLY_NO, null);
        assertTrue("邮寄方式未登记收件时间不再阻断（warn+applyAt兜底）", formalReviewPassRule.evaluate(ctx));
        formalReviewPassRule.execute(ctx);

        // 兜底基准时间=applyAt：受理日仍正常计算并落库
        verify(applyMapper).updateAcceptInfoByApplyNo(eq(APPLY_NO), eq(acceptDate), any(Date.class), eq(OP_NAME));
    }

    /**
     * E14: WINDOW（窗口）方式未登记收件时间
     * <p>
     * 20261119 重构后不再硬阻断：同 E13，改为验证"放行 + applyAt 兜底"行为
     */
    @Test
    public void E14_formalReviewPass_windowWithoutReceiveAt_fallbackToApplyAt()
    {
        XxgkApply apply = buildApply(APPLY_NO, "SUBMITTED");
        apply.setApplySource("WINDOW");
        apply.setReceiveAt(null);
        apply.setApplyAt(new Date());
        when(applyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);

        Date acceptDate = date(2026, Calendar.SEPTEMBER, 8);
        Date deadline = date(2026, Calendar.OCTOBER, 6);
        when(workCalendarService.isWithinWorkingHours(any(Date.class))).thenReturn(true);
        when(workCalendarService.findWorkdayAfter(any(Date.class), eq(1))).thenReturn(acceptDate);
        when(workCalendarService.calculateDeadlineByWorkdays(any(Date.class), eq(20))).thenReturn(deadline);

        TriggerContext ctx = buildContext(APPLY_NO, null);
        assertTrue("窗口方式未登记收件时间不再阻断（warn+applyAt兜底）", formalReviewPassRule.evaluate(ctx));
        formalReviewPassRule.execute(ctx);

        verify(applyMapper).updateAcceptInfoByApplyNo(eq(APPLY_NO), eq(acceptDate), any(Date.class), eq(OP_NAME));
    }

    /**
     * E15: 分拨OA——申请单处于 WAIT_SUPP（申请人未补正）时 evaluate 抛 IllegalStateException
     *      对应 F-04-047 D2：补正期间禁止分拨，防止新建办理单的空补正状态经聚合冲掉申请单级补正成果
     */
    @Test(expected = IllegalStateException.class)
    public void E15_transferOa_waitSupp_throws()
    {
        XxgkApply apply = buildApply(APPLY_NO, "ACCEPTED");
        apply.setSuppStatus("WAIT_SUPP");
        when(applyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);
        TriggerContext ctx = buildContext(APPLY_NO, null);

        transferOaRule.evaluate(ctx);
    }

    /**
     * E16: 上传补正通知书——申请单已有补正记录（suppStatus 非空）时 evaluate 抛 IllegalStateException
     *      对应 F-04-047 D4：同一申请单全局只允许一次补正（分拨前发起过，分拨后不得再发起；场合2 同样被拒）
     */
    @Test(expected = IllegalStateException.class)
    public void E16_uploadSupplementDoc_alreadyHasSupp_throws()
    {
        XxgkApply apply = buildApply(APPLY_NO, "PROCESSING");
        apply.setSuppStatus("SUPP_COMPLETED");
        when(applyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);
        TriggerContext ctx = buildContext(APPLY_NO, ORDER_NO); // 场合2 也受 D4 全局守卫约束

        uploadSupplementDocRule.evaluate(ctx);
    }

    /**
     * E17: 上传补正通知书——场合1（orderNo=null）但申请单非 ACCEPTED → evaluate=false
     *      对应 F-04-047 场合1：仅受理后（ACCEPTED）分拨前可发起
     */
    @Test
    public void E17_uploadSupplementDoc_applyScope_notAccepted_evaluateFalse()
    {
        mockApplyStatus(APPLY_NO, "SUBMITTED");
        TriggerContext ctx = buildContext(APPLY_NO, null);

        assertFalse("非 ACCEPTED 状态不应允许申请单级发起补正", uploadSupplementDocRule.evaluate(ctx));
    }

    // ================================================================
    // ==================== Dispatcher 集成测试 ====================
    // ================================================================

    /**
     * D01: Dispatcher完整流程调度——提交→形式审查通过→分拨OA→生成PDF→上传答复→办结归档
     * 验证 Dispatcher 能正确路由到对应 Rule 并执行
     */
    @Test
    public void D01_dispatcher_fullHappyPath() throws Exception
    {
        // 构建Dispatcher并注入所有Rule
        StateMachineDispatcher dispatcher = buildDispatcher();

        // ---- Step1: 提交申请 DRAFT → SUBMITTED ----
        // 20261120 同步：SubmitApplicationRule 走 updateXxgkApply 整单更新
        mockApplyStatus(APPLY_NO, "DRAFT");
        TriggerContext ctx1 = buildContext(APPLY_NO, null);
        dispatcher.dispatch("SUBMIT_APPLICATION", ctx1);
        ArgumentCaptor<XxgkApply> submitCaptor = ArgumentCaptor.forClass(XxgkApply.class);
        verify(applyMapper).updateXxgkApply(submitCaptor.capture());
        assertEquals("SUBMITTED", submitCaptor.getValue().getApplyStatus());

        // ---- Step2: 形式审查通过 SUBMITTED → ACCEPTED ----
        // 注意：Mockito的mock不会真正改变状态，需要重新mock
        mockApplyStatus(APPLY_NO, "SUBMITTED");
        TriggerContext ctx2 = buildContext(APPLY_NO, null);
        dispatcher.dispatch("FORMAL_REVIEW_PASS", ctx2);
        verify(applyMapper).updateStatusByApplyNo(APPLY_NO, "ACCEPTED", OP_NAME);

        // ---- Step3: 分拨OA ACCEPTED → TRANSFERRED ----
        // 20261120 同步：procOrders 按前端契约传 Map 负载（不含 oaDocNo，见 T04 注释）
        mockApplyStatus(APPLY_NO, "ACCEPTED");
        TriggerContext ctx3 = buildContext(APPLY_NO, null);
        Map<String, Object> orderMap = new HashMap<>();
        orderMap.put("orderNo", ORDER_NO);
        Map<String, Object> extra3 = new HashMap<>();
        extra3.put("procOrders", Collections.singletonList(orderMap));
        ctx3.setExtraParams(extra3);
        dispatcher.dispatch("TRANSFER_OA", ctx3);
        verify(applyMapper).updateStatusByApplyNo(APPLY_NO, "TRANSFERRED", OP_NAME);

        // ---- Step4: 生成PDF TRANSFERRED → PROCESSING ----
        // 20261120 同步：规则为单办理单粒度（orderNo 取自 ctx），PDF/存储/附件链路打桩
        mockApplyStatus(APPLY_NO, "TRANSFERRED");
        mockProcStatus(ORDER_NO, APPLY_NO, "TRANSFERRED");
        stubPdfPipeline();
        TriggerContext ctx4 = buildContext(APPLY_NO, ORDER_NO);
        dispatcher.dispatch("GENERATE_UPLOAD_PDF", ctx4);

        // ---- Step5: 上传答复书 PROCESSING → ANSWERED ----
        mockProcStatus(ORDER_NO, APPLY_NO, "PROCESSING");
        TriggerContext ctx5 = buildContext(APPLY_NO, ORDER_NO);
        dispatcher.dispatch("UPLOAD_REPLY_DOC", ctx5);

        // ---- Step6: 办结归档 ANSWERED → FINISHED ----
        mockProcStatus(ORDER_NO, APPLY_NO, "ANSWERED");
        TriggerContext ctx6 = buildContext(APPLY_NO, null);
        Map<String, Object> extra6 = new HashMap<>();
        extra6.put("orderNos", Collections.singletonList(ORDER_NO));
        ctx6.setExtraParams(extra6);
        dispatcher.dispatch("FINISH_ARCHIVE", ctx6);

        // 验证审计日志被记录了6次
        verify(auditLogService, atLeast(6)).insertAuditOperLog(any());
    }

    /**
     * D02: Dispatcher evaluate失败时抛IllegalStateException
     */
    @Test(expected = IllegalStateException.class)
    public void D02_dispatcher_evaluateFails_throwsException()
    {
        StateMachineDispatcher dispatcher = buildDispatcher();

        // DRAFT状态下尝试形式审查通过
        mockApplyStatus(APPLY_NO, "DRAFT");
        TriggerContext ctx = buildContext(APPLY_NO, null);
        dispatcher.dispatch("FORMAL_REVIEW_PASS", ctx);
    }

    /**
     * D03: CLOSE_APPLICATION 兜底分支暂不注册 → dispatch 按"未找到规则"抛 IllegalArgumentException
     *      CloseApplicationRule 代码保留，仅服务端停止注册（人工维护场景走 MANUAL_ADJUST）
     */
    @Test(expected = IllegalArgumentException.class)
    public void D03_dispatcher_closeApplicationNotRegistered()
    {
        StateMachineDispatcher dispatcher = buildDispatcher();

        mockApplyStatus(APPLY_NO, "PROCESSING");
        TriggerContext ctx = buildContext(APPLY_NO, null);
        dispatcher.dispatch("CLOSE_APPLICATION", ctx);
    }

    // ================================================================
    // ==================== 内部工具方法 ====================
    // ================================================================

    /**
     * 打桩 PDF 生成/存储/附件链路（GenerateUploadPdfRule 20261117 重构后的执行依赖）
     */
    private void stubPdfPipeline() throws Exception
    {
        when(pdfService.generateApplyPdf(any(XxgkApply.class), any(XxgkProcOrder.class))).thenReturn(new byte[]{1});
        XxgkFileDto fileDto = new XxgkFileDto();
        fileDto.setStorageType("LOCAL");
        fileDto.setLocalPath("/profile/upload/test.pdf");
        fileDto.setFileSize(1L);
        when(storageService.uploadBytes(any(byte[].class), anyString(), anyString())).thenReturn(fileDto);
    }

    /**
     * 构建一个注入了所有16个Rule的Dispatcher（CLOSE_APPLICATION 停止注册，见 D03）
     */
    private StateMachineDispatcher buildDispatcher()
    {
        StateMachineDispatcher dispatcher = new StateMachineDispatcher();
        List<StateRule> ruleList = Arrays.asList(
                submitRule, withdrawRule,
                formalReviewPassRule, formalReviewRejectRule,
                transferOaRule, generateUploadPdfRule,
                 uploadSupplementDocRule,
                uploadConsultDocRule,
                uploadDelayDocRule, uploadReplyDocRule,
                finishArchiveRule, contactRevokeRule,
                confirmRevokeRule, closeApplicationRule,
                manualAdjustRule, uploadSupplementMaterialRule
        );
        ReflectionTestUtils.setField(dispatcher, "rules", ruleList);
        ReflectionTestUtils.setField(dispatcher, "auditLogService", auditLogService);
        dispatcher.init();
        return dispatcher;
    }
}
