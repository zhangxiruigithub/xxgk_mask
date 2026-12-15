package com.samr.xxgk.service.impl;

import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.mapper.XxgkApplyMapper;
import com.samr.xxgk.mapper.XxgkProcOrderMapper;
import com.samr.xxgk.service.IXxgkSeqService;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.*;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/**
 * rebuildApplyAggregates 聚合方法单元测试
 * <p>
 * 测试目标：验证 9 级优先级决策表 + 3 组子状态最坏情况聚合逻辑
 * <p>
 * 用例编号规则：
 *   A01-A06: 边界/早返回（applyNo空、apply不存在、终态短路）
 *   B01-B05: 补正子状态聚合（WAIT_SUPP > SUPP_OVERDUE > SUPP_COMPLETED > null）
 *   C01-C04: 征询子状态聚合（CONSULTING > CONSULT_OVERDUE > CONSULT_REPLIED > null）
 *   D01-D04: 撤销子状态聚合（NEGO_REVOKE > REVOKED > null）
 *   E01-E04: hasExtend / hasProcOrder 标志位
 *   F01-F09: 主状态 APPLY_STATUS 决策表 9 条优先级
 *   G01-G06: 多办理单混合态聚合
 * <p>
 * 运行：mvn -pl Samr-xxgk test -Dtest=RebuildApplyAggregatesTest
 *
 * @author samr
 */
@RunWith(MockitoJUnitRunner.Silent.class)
public class RebuildApplyAggregatesTest
{
    @Mock
    private XxgkProcOrderMapper xxgkProcOrderMapper;

    @Mock
    private XxgkApplyMapper xxgkApplyMapper;

    @Mock
    private IXxgkSeqService seqService;

    @InjectMocks
    private XxgkProcOrderServiceImpl service;

    private static final String APPLY_NO = "XXGK-2026-AGG";

    // ================================================================
    // 工具方法
    // ================================================================

    /** 构建申请单 */
    private XxgkApply buildApply(String applyNo, String status)
    {
        XxgkApply apply = new XxgkApply();
        apply.setId(1L);
        apply.setApplyNo(applyNo);
        apply.setApplyStatus(status);
        return apply;
    }

    /** 构建办理单 */
    private XxgkProcOrder buildProc(String orderNo, String applyNo, String procStatus)
    {
        XxgkProcOrder p = new XxgkProcOrder();
        p.setId(100L);
        p.setOrderNo(orderNo);
        p.setApplyNo(applyNo);
        p.setProcStatus(procStatus);
        p.setSuppFlag(0);
        p.setConsultFlag(0);
        p.setExtendFlag(0);
        p.setRevokeFlag(0);
        p.setAnswerFlag(0);
        return p;
    }

    /** mock 场景：申请单 + 办理单列表 */
    private void mockScenario(String applyNo, String applyStatus, List<XxgkProcOrder> orders)
    {
        XxgkApply apply = buildApply(applyNo, applyStatus);
        when(xxgkApplyMapper.selectXxgkApplyByApplyNo(applyNo)).thenReturn(apply);
        when(xxgkProcOrderMapper.selectByApplyNo(applyNo)).thenReturn(orders);
    }

    /** 捕获 updateAggregateFields 的入参，断言聚合后字段 */
    private XxgkApply captureAggregatedApply()
    {
        ArgumentCaptor<XxgkApply> captor = ArgumentCaptor.forClass(XxgkApply.class);
        verify(xxgkApplyMapper).updateAggregateFields(captor.capture());
        return captor.getValue();
    }

    // ================================================================
    // ==================== A系列：边界/早返回 ====================
    // ================================================================

    /**
     * A01: applyNo=null → 直接返回，不查库
     */
    @Test
    public void A01_nullApplyNo_earlyReturn()
    {
        service.rebuildApplyAggregates(null);
        verify(xxgkApplyMapper, never()).selectXxgkApplyByApplyNo(any());
        verify(xxgkApplyMapper, never()).updateAggregateFields(any());
    }

    /**
     * A02: applyNo="" → 直接返回
     */
    @Test
    public void A02_emptyApplyNo_earlyReturn()
    {
        service.rebuildApplyAggregates("");
        verify(xxgkApplyMapper, never()).selectXxgkApplyByApplyNo(any());
    }

    /**
     * A03: apply不存在（mapper返回null）→ 直接返回
     */
    @Test
    public void A03_applyNotFound_earlyReturn()
    {
        when(xxgkApplyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(null);
        service.rebuildApplyAggregates(APPLY_NO);
        verify(xxgkProcOrderMapper, never()).selectByApplyNo(any());
        verify(xxgkApplyMapper, never()).updateAggregateFields(any());
    }

    /**
     * A04: 申请单已ANSWERED + 办理单为空（未全部FINISHED）→ 保持ANSWERED，不写库
     *      注：ANSWERED 不再无条件短路，需查办理单判断是否已全部 FINISHED（只升不降）
     */
    @Test
    public void A04_terminalANSWERED_notAllFinished_keepStatus()
    {
        mockScenario(APPLY_NO, "ANSWERED", Collections.emptyList());
        service.rebuildApplyAggregates(APPLY_NO);
        verify(xxgkApplyMapper, never()).updateAggregateFields(any());
    }

    /**
     * A05: 申请单已REVOKED（锁定终态）→ 短路返回，不写库
     */
    @Test
    public void A05_terminalREVOKED_shortCircuit()
    {
        mockScenario(APPLY_NO, "REVOKED", Collections.emptyList());
        service.rebuildApplyAggregates(APPLY_NO);
        verify(xxgkApplyMapper, never()).updateAggregateFields(any());
    }

    /**
     * A06: 申请单已CLOSED（人工维护兜底终态）→ 短路返回，不写库
     */
    @Test
    public void A06_terminalCLOSED_shortCircuit()
    {
        mockScenario(APPLY_NO, "CLOSED", Collections.emptyList());
        service.rebuildApplyAggregates(APPLY_NO);
        verify(xxgkApplyMapper, never()).updateAggregateFields(any());
    }

    // ================================================================
    // ==================== B系列：补正子状态聚合 ====================
    // ================================================================

    /**
     * B01: 单条办理单 suppStatus=WAIT_SUPP → 聚合后 suppStatus=WAIT_SUPP, hasSupp=1
     */
    @Test
    public void B01_suppSingleWAIT_SUPP()
    {
        XxgkProcOrder p = buildProc("O1", APPLY_NO, "PROCESSING");
        p.setSuppStatus("WAIT_SUPP");
        mockScenario(APPLY_NO, "PROCESSING", Collections.singletonList(p));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("WAIT_SUPP", result.getSuppStatus());
        assertEquals(Integer.valueOf(1), result.getHasSupp());
    }

    /**
     * B02: 多条混合（WAIT_SUPP + SUPP_COMPLETED）→ WAIT_SUPP（最坏优先）
     */
    @Test
    public void B02_suppMixedWAIT_and_COMPLETED()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "PROCESSING");
        p1.setSuppStatus("WAIT_SUPP");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "PROCESSING");
        p2.setSuppStatus("SUPP_COMPLETED");
        mockScenario(APPLY_NO, "PROCESSING", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("WAIT_SUPP", result.getSuppStatus());
    }

    /**
     * B03: 多条（SUPP_OVERDUE + SUPP_COMPLETED）→ SUPP_OVERDUE
     */
    @Test
    public void B03_suppMixedOVERDUE_and_COMPLETED()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "PROCESSING");
        p1.setSuppStatus("SUPP_OVERDUE");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "PROCESSING");
        p2.setSuppStatus("SUPP_COMPLETED");
        mockScenario(APPLY_NO, "PROCESSING", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("SUPP_OVERDUE", result.getSuppStatus());
    }

    /**
     * B04: 单条 SUPP_COMPLETED → suppStatus=SUPP_COMPLETED
     */
    @Test
    public void B04_suppSingleCOMPLETED()
    {
        XxgkProcOrder p = buildProc("O1", APPLY_NO, "PROCESSING");
        p.setSuppStatus("SUPP_COMPLETED");
        mockScenario(APPLY_NO, "PROCESSING", Collections.singletonList(p));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("SUPP_COMPLETED", result.getSuppStatus());
        assertEquals(Integer.valueOf(1), result.getHasSupp());
    }

    /**
     * B05: 无补正（所有 suppStatus=null）→ suppStatus=null, hasSupp=0
     */
    @Test
    public void B05_suppNone()
    {
        XxgkProcOrder p = buildProc("O1", APPLY_NO, "PROCESSING");
        // suppStatus 未设置（null）
        mockScenario(APPLY_NO, "PROCESSING", Collections.singletonList(p));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertNull(result.getSuppStatus());
        assertEquals(Integer.valueOf(0), result.getHasSupp());
    }

    /**
     * B06: 申请单预填 SUPP_COMPLETED（受理后分拨前在申请单级完成的补正成果）+ 办理单无补正
     *      → 聚合补正为 null，但方案A 保留申请单现有 SUPP_COMPLETED（不被冲掉），hasSupp 仍为 1，
     *      补正时间字段也不被覆盖。对应 F-04-047 方案A：分拨一聚合不能把前置补正成果清空
     */
    @Test
    public void B06_preCompletedSupp_preservedWhenNoProcSupp()
    {
        XxgkApply apply = buildApply(APPLY_NO, "PROCESSING");
        apply.setSuppStatus("SUPP_COMPLETED");
        apply.setHasSupp(1);
        Date preReceiveAt = new Date();
        apply.setSuppReceiveAt(preReceiveAt);
        when(xxgkApplyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);

        XxgkProcOrder p = buildProc("O1", APPLY_NO, "PROCESSING"); // 办理单 suppStatus 未设置（null）
        when(xxgkProcOrderMapper.selectByApplyNo(APPLY_NO)).thenReturn(Collections.singletonList(p));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("前置补正成果 SUPP_COMPLETED 必须保留，不得被聚合清空", "SUPP_COMPLETED", result.getSuppStatus());
        assertEquals(Integer.valueOf(1), result.getHasSupp());
        assertEquals("补正时间字段不得被聚合覆盖", preReceiveAt, result.getSuppReceiveAt());
    }

    /**
     * B07: 申请单预填 WAIT_SUPP + 办理单无补正 → 聚合补正为 null，申请单 WAIT_SUPP 被清空，hasSupp 置 0
     *      方案A 收敛边界：WAIT_SUPP 只可能来自办理单（D2 禁分拨守卫保证不会带着 WAIT_SUPP 分拨），
     *      聚合为 null 说明办理单已无对应补正（如人工调整清理），照常清空才正确——不保留
     */
    @Test
    public void B07_waitSupp_clearedWhenNoProcSupp()
    {
        XxgkApply apply = buildApply(APPLY_NO, "PROCESSING");
        apply.setSuppStatus("WAIT_SUPP");
        apply.setHasSupp(1);
        when(xxgkApplyMapper.selectXxgkApplyByApplyNo(APPLY_NO)).thenReturn(apply);

        XxgkProcOrder p = buildProc("O1", APPLY_NO, "PROCESSING");
        when(xxgkProcOrderMapper.selectByApplyNo(APPLY_NO)).thenReturn(Collections.singletonList(p));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertNull("WAIT_SUPP 不属于前置补正成果，聚合为 null 时必须清空", result.getSuppStatus());
        assertEquals(Integer.valueOf(0), result.getHasSupp());
    }

    // ================================================================
    // ==================== C系列：征询子状态聚合 ====================
    // ================================================================

    /**
     * C01: 单条 CONSULTING → consultStatus=CONSULTING
     */
    @Test
    public void C01_consultSingleCONSULTING()
    {
        XxgkProcOrder p = buildProc("O1", APPLY_NO, "PROCESSING");
        p.setConsultStatus("CONSULTING");
        mockScenario(APPLY_NO, "PROCESSING", Collections.singletonList(p));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("CONSULTING", result.getConsultStatus());
        assertEquals(Integer.valueOf(1), result.getHasConsult());
    }

    /**
     * C02: 混合（CONSULTING + CONSULT_REPLIED）→ CONSULTING（最坏优先）
     */
    @Test
    public void C02_consultMixedCONSULTING_and_REPLIED()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "PROCESSING");
        p1.setConsultStatus("CONSULTING");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "PROCESSING");
        p2.setConsultStatus("CONSULT_REPLIED");
        mockScenario(APPLY_NO, "PROCESSING", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("CONSULTING", result.getConsultStatus());
    }

    /**
     * C03: 混合（CONSULT_OVERDUE + CONSULT_REPLIED）→ CONSULT_OVERDUE
     */
    @Test
    public void C03_consultMixedOVERDUE_and_REPLIED()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "PROCESSING");
        p1.setConsultStatus("CONSULT_OVERDUE");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "PROCESSING");
        p2.setConsultStatus("CONSULT_REPLIED");
        mockScenario(APPLY_NO, "PROCESSING", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("CONSULT_OVERDUE", result.getConsultStatus());
    }

    /**
     * C04: 无征询 → consultStatus=null, hasConsult=0
     */
    @Test
    public void C04_consultNone()
    {
        XxgkProcOrder p = buildProc("O1", APPLY_NO, "PROCESSING");
        mockScenario(APPLY_NO, "PROCESSING", Collections.singletonList(p));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertNull(result.getConsultStatus());
        assertEquals(Integer.valueOf(0), result.getHasConsult());
    }

    // ================================================================
    // ==================== D系列：撤销子状态聚合 ====================
    // ================================================================

    /**
     * D01: 单条 NEGO_REVOKE → revokedStatus=NEGO_REVOKE
     */
    @Test
    public void D01_revokeSingleNEGO()
    {
        XxgkProcOrder p = buildProc("O1", APPLY_NO, "PROCESSING");
        p.setRevokeStatus("NEGO_REVOKE");
        mockScenario(APPLY_NO, "PROCESSING", Collections.singletonList(p));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("NEGO_REVOKE", result.getRevokedStatus());
    }

    /**
     * D02: 混合（NEGO_REVOKE + REVOKED）→ NEGO_REVOKE（最坏优先）
     */
    @Test
    public void D02_revokeMixedNEGO_and_REVOKED()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "PROCESSING");
        p1.setRevokeStatus("NEGO_REVOKE");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "PROCESSING");
        p2.setRevokeStatus("REVOKED");
        mockScenario(APPLY_NO, "PROCESSING", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("NEGO_REVOKE", result.getRevokedStatus());
    }

    /**
     * D03: 单条 REVOKED → revokedStatus=REVOKED
     */
    @Test
    public void D03_revokeSingleREVOKED()
    {
        XxgkProcOrder p = buildProc("O1", APPLY_NO, "PROCESSING");
        p.setRevokeStatus("REVOKED");
        mockScenario(APPLY_NO, "PROCESSING", Collections.singletonList(p));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("REVOKED", result.getRevokedStatus());
    }

    /**
     * D04: 无撤销 → revokedStatus=null
     */
    @Test
    public void D04_revokeNone()
    {
        XxgkProcOrder p = buildProc("O1", APPLY_NO, "PROCESSING");
        mockScenario(APPLY_NO, "PROCESSING", Collections.singletonList(p));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertNull(result.getRevokedStatus());
    }

    // ================================================================
    // ==================== E系列：hasExtend / hasProcOrder ======
    // ================================================================

    /**
     * E01: 有办理单 extendFlag=1 → hasExtend=1
     */
    @Test
    public void E01_hasExtendTrue()
    {
        XxgkProcOrder p = buildProc("O1", APPLY_NO, "PROCESSING");
        p.setExtendFlag(1);
        mockScenario(APPLY_NO, "PROCESSING", Collections.singletonList(p));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals(Integer.valueOf(1), result.getHasExtend());
    }

    /**
     * E02: 所有办理单 extendFlag=0 → hasExtend=0
     */
    @Test
    public void E02_hasExtendFalse()
    {
        XxgkProcOrder p = buildProc("O1", APPLY_NO, "PROCESSING");
        p.setExtendFlag(0);
        mockScenario(APPLY_NO, "PROCESSING", Collections.singletonList(p));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals(Integer.valueOf(0), result.getHasExtend());
    }

    /**
     * E03: orders为空 → 无办理单短路，不重算聚合字段（保留原 HAS_PROC_ORDER 与主状态）
     *      设计：尚未分拨司局时保留形式审查/受理环节显式设置的状态
     */
    @Test
    public void E03_emptyOrders_noUpdate()
    {
        mockScenario(APPLY_NO, "ACCEPTED", Collections.emptyList());

        service.rebuildApplyAggregates(APPLY_NO);

        verify(xxgkApplyMapper, never()).updateAggregateFields(any());
    }

    /**
     * E04: orders非空 → hasProcOrder=1
     */
    @Test
    public void E04_nonEmptyOrders_hasProcOrder1()
    {
        XxgkProcOrder p = buildProc("O1", APPLY_NO, "TRANSFERRED");
        mockScenario(APPLY_NO, "TRANSFERRED", Collections.singletonList(p));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals(Integer.valueOf(1), result.getHasProcOrder());
    }

    // ================================================================
    // ==================== F系列：主状态决策9条优先级 ============
    // ================================================================

    /**
     * F01: ① suppStatus=WAIT_SUPP → APPLY_STATUS=PROCESSING（最高优先级；WAIT_SUPP 仅作子状态，
     *      外网"需补正"由视图 OUTER_STATUS 派生，不写主状态）
     */
    @Test
    public void F01_priority1_suppWaitSupp_to_PROCESSING()
    {
        XxgkProcOrder p = buildProc("O1", APPLY_NO, "PROCESSING");
        p.setSuppStatus("WAIT_SUPP");
        mockScenario(APPLY_NO, "PROCESSING", Collections.singletonList(p));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("PROCESSING", result.getApplyStatus());
    }

    /**
     * F02: ② revokedStatus=NEGO_REVOKE → 主状态保持原值不变
     *      当前applyStatus=TRANSFERRED，聚合后仍为 TRANSFERRED
     */
    @Test
    public void F02_priority2_negoRevoke_keepOriginal()
    {
        XxgkProcOrder p = buildProc("O1", APPLY_NO, "TRANSFERRED");
        p.setRevokeStatus("NEGO_REVOKE");
        mockScenario(APPLY_NO, "TRANSFERRED", Collections.singletonList(p));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("TRANSFERRED", result.getApplyStatus());
    }

    /**
     * F03: ③ 全部ANSWERED → APPLY_STATUS=ANSWERED
     */
    @Test
    public void F03_priority3_allAnswered_to_ANSWERED()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "ANSWERED");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "ANSWERED");
        mockScenario(APPLY_NO, "PROCESSING", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("ANSWERED", result.getApplyStatus());
    }

    /**
     * F03b: 申请单已ANSWERED + 全部办理单FINISHED → 升级为FINISHED（ANSWERED 不再无条件短路）
     */
    @Test
    public void F03b_answeredApply_allFinished_upgradeToFINISHED()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "FINISHED");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "FINISHED");
        mockScenario(APPLY_NO, "ANSWERED", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("FINISHED", result.getApplyStatus());
    }

    /**
     * F03c: 申请单已ANSWERED + 未全部FINISHED → 保持ANSWERED，不写库（只升不降）
     */
    @Test
    public void F03c_answeredApply_notAllFinished_keepANSWERED()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "ANSWERED");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "FINISHED");
        mockScenario(APPLY_NO, "ANSWERED", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        verify(xxgkApplyMapper, never()).updateAggregateFields(any());
    }

    /**
     * F04: ④ 全部FINISHED → APPLY_STATUS=FINISHED（内网最终态：全部办理单办结归档）
     */
    @Test
    public void F04_priority4_allFinished_to_FINISHED()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "FINISHED");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "FINISHED");
        mockScenario(APPLY_NO, "PROCESSING", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("FINISHED", result.getApplyStatus());
    }

    /**
     * F05: ⑤ 全部REVOKED → APPLY_STATUS=REVOKED
     */
    @Test
    public void F05_priority5_allRevoked_to_REVOKED()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "REVOKED");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "REVOKED");
        mockScenario(APPLY_NO, "PROCESSING", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("REVOKED", result.getApplyStatus());
    }

    /**
     * F06: ⑥ 有PROCESSING → APPLY_STATUS=PROCESSING（含混合TRANSFERRED+PROCESSING）
     */
    @Test
    public void F06_priority6_hasProcessing_to_PROCESSING()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "TRANSFERRED");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "PROCESSING");
        mockScenario(APPLY_NO, "TRANSFERRED", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("PROCESSING", result.getApplyStatus());
    }

    /**
     * F07: ⑦ 有TRANSFERRED且无PROCESSING → APPLY_STATUS=TRANSFERRED
     */
    @Test
    public void F07_priority7_hasTransferred_to_TRANSFERRED()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "TRANSFERRED");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "TRANSFERRED");
        mockScenario(APPLY_NO, "ACCEPTED", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("TRANSFERRED", result.getApplyStatus());
    }

    /**
     * F08: ⑨ 混合终态（ANSWERED + FINISHED）→ APPLY_STATUS=ANSWERED
     *      ③/④/⑤ 要求"全部"才命中；⑥/⑦ 不命中；⑧ terminalCount==size 不命中
     *      走 ⑨：全为终态的混合组合，只要有已答复/已办结记录，对外口径即为 ANSWERED
     */
    @Test
    public void F08_mixedTerminal_to_ANSWERED()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "ANSWERED");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "FINISHED");
        mockScenario(APPLY_NO, "PROCESSING", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("ANSWERED", result.getApplyStatus());
    }

    /**
     * F08b: ⑧ 真正的混合态（ANSWERED + PROCESSING）→ PROCESSING
     *       terminalCount(1) < size(2) → 命中 ⑧ → PROCESSING
     */
    @Test
    public void F08b_priority8_mixedAnsweredAndProcessing_to_PROCESSING()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "ANSWERED");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "PROCESSING");
        mockScenario(APPLY_NO, "PROCESSING", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("PROCESSING", result.getApplyStatus());
    }

    /**
     * F09: orders为空 → 无办理单短路，不重算主状态（保留 ACCEPTED，不写库）
     */
    @Test
    public void F09_emptyOrders_keepStatus()
    {
        mockScenario(APPLY_NO, "ACCEPTED", Collections.emptyList());

        service.rebuildApplyAggregates(APPLY_NO);

        verify(xxgkApplyMapper, never()).updateAggregateFields(any());
    }

    // ================================================================
    // ==================== G系列：多办理单混合态 =================
    // ================================================================

    /**
     * G01: 2条都TRANSFERRED → TRANSFERRED
     */
    @Test
    public void G01_twoTransferred_to_TRANSFERRED()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "TRANSFERRED");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "TRANSFERRED");
        mockScenario(APPLY_NO, "ACCEPTED", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("TRANSFERRED", result.getApplyStatus());
        assertEquals(Integer.valueOf(1), result.getHasProcOrder());
    }

    /**
     * G01b: TRANSFERRED + ANSWERED → TRANSFERRED（决策⑦ 先于混合兜底，20261109 已确认口径）
     */
    @Test
    public void G01b_transferredAndAnswered_to_TRANSFERRED()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "TRANSFERRED");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "ANSWERED");
        mockScenario(APPLY_NO, "ACCEPTED", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("TRANSFERRED", result.getApplyStatus());
    }

    /**
     * G02: TRANSFERRED + PROCESSING → PROCESSING（决策⑥）
     */
    @Test
    public void G02_transferredAndProcessing_to_PROCESSING()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "TRANSFERRED");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "PROCESSING");
        mockScenario(APPLY_NO, "TRANSFERRED", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("PROCESSING", result.getApplyStatus());
    }

    /**
     * G03: PROCESSING + ANSWERED → PROCESSING（非全ANSWERED，有PROCESSING）
     */
    @Test
    public void G03_processingAndAnswered_to_PROCESSING()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "PROCESSING");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "ANSWERED");
        mockScenario(APPLY_NO, "PROCESSING", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("PROCESSING", result.getApplyStatus());
    }

    /**
     * G04: ANSWERED + FINISHED → 全为终态的混合组合 → ANSWERED（同 F08，从混合态角度再覆盖一次）
     */
    @Test
    public void G04_answeredAndFinished_to_ANSWERED()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "ANSWERED");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "FINISHED");
        mockScenario(APPLY_NO, "PROCESSING", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("ANSWERED", result.getApplyStatus());
    }

    /**
     * G05: 2条都ANSWERED → ANSWERED（决策③）
     */
    @Test
    public void G05_twoAnswered_to_ANSWERED()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "ANSWERED");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "ANSWERED");
        mockScenario(APPLY_NO, "PROCESSING", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("ANSWERED", result.getApplyStatus());
    }

    /**
     * G06: 3条混合（TRANSFERRED + PROCESSING + ANSWERED）→ PROCESSING
     *      有PROCESSING就优先返回PROCESSING（决策⑥）
     */
    @Test
    public void G06_threeMixed_to_PROCESSING()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "TRANSFERRED");
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "PROCESSING");
        XxgkProcOrder p3 = buildProc("O3", APPLY_NO, "ANSWERED");
        mockScenario(APPLY_NO, "TRANSFERRED", Arrays.asList(p1, p2, p3));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        assertEquals("PROCESSING", result.getApplyStatus());
        assertEquals(Integer.valueOf(1), result.getHasProcOrder());
    }

    // ================================================================
    // ==================== H系列：综合场景 =======================
    // ================================================================

    /**
     * H01: 补正+征询+延期同时存在 → 子状态各自聚合，主状态=PROCESSING（决策①）
     */
    @Test
    public void H01_allSubStatusPresent_mainIsPROCESSING()
    {
        XxgkProcOrder p1 = buildProc("O1", APPLY_NO, "PROCESSING");
        p1.setSuppStatus("WAIT_SUPP");
        p1.setConsultStatus("CONSULTING");
        p1.setExtendFlag(1);
        XxgkProcOrder p2 = buildProc("O2", APPLY_NO, "PROCESSING");
        p2.setSuppStatus("SUPP_COMPLETED");
        p2.setConsultStatus("CONSULT_REPLIED");
        mockScenario(APPLY_NO, "PROCESSING", Arrays.asList(p1, p2));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        // 子状态各自取最坏情况
        assertEquals("WAIT_SUPP", result.getSuppStatus());
        assertEquals(Integer.valueOf(1), result.getHasSupp());
        assertEquals("CONSULTING", result.getConsultStatus());
        assertEquals(Integer.valueOf(1), result.getHasConsult());
        assertEquals(Integer.valueOf(1), result.getHasExtend());
        assertEquals(Integer.valueOf(1), result.getHasProcOrder());
        // 主状态：决策① 固定 PROCESSING
        assertEquals("PROCESSING", result.getApplyStatus());
    }

    /**
     * H02: 撤销协商中（NEGO_REVOKE）+ 办理单 PROCESSING → 主状态保持原值（决策②）
     *      补正/征询/延期都不存在 → 不触发决策①
     */
    @Test
    public void H02_negoRevoke_keepOriginalStatus()
    {
        XxgkProcOrder p = buildProc("O1", APPLY_NO, "PROCESSING");
        p.setRevokeStatus("NEGO_REVOKE");
        mockScenario(APPLY_NO, "TRANSFERRED", Collections.singletonList(p));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        // 主状态保持原值 TRANSFERRED（不被 PROCESSING 覆盖）
        assertEquals("TRANSFERRED", result.getApplyStatus());
        assertEquals("NEGO_REVOKE", result.getRevokedStatus());
    }

    /**
     * H03: 状态未变化时不覆盖（newStatus == oldStatus → applyStatus 不变）
     *      验证"只有状态真的发生变化才覆盖"的逻辑
     */
    @Test
    public void H03_statusUnchanged_noOverwrite()
    {
        XxgkProcOrder p = buildProc("O1", APPLY_NO, "PROCESSING");
        mockScenario(APPLY_NO, "PROCESSING", Collections.singletonList(p));

        service.rebuildApplyAggregates(APPLY_NO);
        XxgkApply result = captureAggregatedApply();

        // 状态相同，applyStatus 仍为 PROCESSING
        assertEquals("PROCESSING", result.getApplyStatus());
        // updateAggregateFields 仍然被调（写子状态聚合结果）
        verify(xxgkApplyMapper).updateAggregateFields(any());
    }
}
