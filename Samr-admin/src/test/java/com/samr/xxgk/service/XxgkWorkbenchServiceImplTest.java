package com.samr.xxgk.service;

import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkAttach;
import com.samr.xxgk.domain.XxgkBizOper;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.domain.vo.XxgkApplyWorkbenchVO;
import com.samr.xxgk.service.impl.XxgkWorkbenchServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * ============================================================================
 * XxgkWorkbenchServiceImpl 单元测试
 * ============================================================================
 * 对应源码：Samr-xxgk/src/main/java/com/samr/xxgk/service/impl/XxgkWorkbenchServiceImpl.java
 * 依赖 Service：IXxgkApplyService / IXxgkProcOrderService / IXxgkAttachService / IXxgkBizOperService
 * 核心业务：**纯聚合，不直接写 SQL**
 *           selectStatCounts — 初始 10 key 全 0 Map，然后把 applyService 返回的
 *           List<Map{STAT_KEY, CNT}> 填入，保证前端 stat-card 不显示 NaN
 *           selectWorkbenchById — 一次 apply + N 次 procOrder(每次再查 oaDocs/opLogs)
 *           + 一次 attachs，聚合到单个 Map 返回
 * ============================================================================
 */
@ExtendWith(MockitoExtension.class)
class XxgkWorkbenchServiceImplTest {

    @Mock
    private IXxgkApplyService applyService;

    @Mock
    private IXxgkProcOrderService procOrderService;

    @Mock
    private IXxgkAttachService attachService;

    @Mock
    private IXxgkBizOperService bizOperService;

    @InjectMocks
    private XxgkWorkbenchServiceImpl workbenchService;

    /* ====================== selectWorkbenchList ====================== */

    @Test
    @DisplayName("selectWorkbenchList - 直接委托 applyService")
    void testSelectWorkbenchList() {
        List<XxgkApplyWorkbenchVO> list = new ArrayList<>();
        XxgkApplyWorkbenchVO vo = new XxgkApplyWorkbenchVO();
        vo.setId(1L);
        vo.setApplyNo("XXGK-2026-0001");
        vo.setInnerStatus("PROCESSING");
        list.add(vo);

        when(applyService.selectWorkbenchList(any())).thenReturn(list);

        XxgkApplyWorkbenchVO query = new XxgkApplyWorkbenchVO();
        query.setInnerStatus("PROCESSING");
        List<XxgkApplyWorkbenchVO> result = workbenchService.selectWorkbenchList(query);

        assertEquals(1, result.size());
        assertEquals("XXGK-2026-0001", result.get(0).getApplyNo());
        verify(applyService).selectWorkbenchList(query);
    }

    /* ====================== selectStatCounts ====================== */

    @Test
    @DisplayName("selectStatCounts - mapper 返回正常数据，正确填入 Map")
    void testSelectStatCounts_WithData() {
        List<Map<String, Object>> rows = new ArrayList<>();
        rows.add(buildStatRow("PROCESSING", 15));
        rows.add(buildStatRow("SUBMITTED", 8));
        rows.add(buildStatRow("EXPIRED", 2));
        rows.add(buildStatRow("9", 3));    // 紧急
        rows.add(buildStatRow("1", 45));   // 普通

        when(applyService.selectWorkbenchStatCounts(any())).thenReturn(rows);

        Map<String, Integer> statCounts = workbenchService.selectStatCounts(new XxgkApplyWorkbenchVO());

        assertEquals(15, statCounts.get("PROCESSING"));
        assertEquals(8, statCounts.get("SUBMITTED"));
        assertEquals(2, statCounts.get("EXPIRED"));
        assertEquals(3, statCounts.get("9"));
        assertEquals(45, statCounts.get("1"));
        // 未返回的 key 应该保持初始 0
        assertEquals(0, statCounts.get("INPUT"));
        assertEquals(0, statCounts.get("TRANSFERRED"));
        assertEquals(0, statCounts.get("SUPPLEMENT"));
    }

    @Test
    @DisplayName("selectStatCounts - mapper 返回 null，返回全 0 默认 Map")
    void testSelectStatCounts_NullRows() {
        when(applyService.selectWorkbenchStatCounts(any())).thenReturn(null);

        Map<String, Integer> statCounts = workbenchService.selectStatCounts(new XxgkApplyWorkbenchVO());

        // 所有初始 key 都为 0
        assertEquals(0, statCounts.get("INPUT"));
        assertEquals(0, statCounts.get("SUBMITTED"));
        assertEquals(0, statCounts.get("PROCESSING"));
        assertEquals(0, statCounts.get("TRANSFERRED"));
        assertEquals(0, statCounts.get("ABOUT_EXPIRE"));
        assertEquals(0, statCounts.get("EXPIRED"));
        assertEquals(0, statCounts.get("SUPPLEMENT"));
        assertEquals(0, statCounts.get("CONSULTING"));
        assertEquals(0, statCounts.get("9"));
        assertEquals(0, statCounts.get("1"));
        assertEquals(10, statCounts.size());  // 不多不少正好 10 个 key
    }

    @Test
    @DisplayName("selectStatCounts - 行的 STAT_KEY 或 CNT 为 null 时跳过，不抛 NPE")
    void testSelectStatCounts_NullKeyOrCount() {
        List<Map<String, Object>> rows = new ArrayList<>();
        rows.add(buildStatRow("PROCESSING", 10));
        rows.add(buildStatRow(null, 5));    // key 为 null → 跳过
        rows.add(buildStatRow("EXPIRED", null)); // cnt 为 null → 跳过
        rows.add(buildStatRow("9", 2));

        when(applyService.selectWorkbenchStatCounts(any())).thenReturn(rows);

        Map<String, Integer> statCounts = workbenchService.selectStatCounts(new XxgkApplyWorkbenchVO());

        assertEquals(10, statCounts.get("PROCESSING"));
        assertEquals(2, statCounts.get("9"));
        assertEquals(0, statCounts.get("EXPIRED")); // 被跳过了
    }

    @Test
    @DisplayName("selectStatCounts - CNT 为 Long 类型（达梦驱动可能返回 Long），正确转 int")
    void testSelectStatCounts_LongCount() {
        List<Map<String, Object>> rows = new ArrayList<>();
        Map<String, Object> row = new HashMap<>();
        row.put("STAT_KEY", "PROCESSING");
        row.put("CNT", 150L);  // Long
        rows.add(row);

        when(applyService.selectWorkbenchStatCounts(any())).thenReturn(rows);

        Map<String, Integer> statCounts = workbenchService.selectStatCounts(new XxgkApplyWorkbenchVO());
        assertEquals(150, statCounts.get("PROCESSING"));
    }

    /* ====================== selectWorkbenchById 核心聚合 ====================== */

    @Test
    @DisplayName("selectWorkbenchById - 正常聚合 apply + 1 条 procOrder + 附件")
    void testSelectById_Normal() {
        // 1) apply
        XxgkApplyWorkbenchVO apply = new XxgkApplyWorkbenchVO();
        apply.setId(1L);
        apply.setApplyNo("XXGK-2026-0001");
        apply.setInnerStatus("PROCESSING");
        when(applyService.selectWorkbenchById(1L)).thenReturn(apply);

        // 2) procOrders
        XxgkProcOrder po = new XxgkProcOrder();
        po.setOrderNo("ORD-001");
        when(procOrderService.selectXxgkProcOrderList(any(XxgkProcOrder.class)))
                .thenReturn(Collections.singletonList(po));

        // 3) po[0].oaDocs  +  5) 申请单附件 —— 统一用 thenAnswer 按参数区分
        XxgkAttach doc = new XxgkAttach();
        doc.setFileName("OA决定书.pdf");
        XxgkAttach applyAttach = new XxgkAttach();
        applyAttach.setFileName("申请材料.pdf");

        // 4) po[0].opLogs
        XxgkBizOper log = new XxgkBizOper();
        log.setRemark("分拨OA");
        when(bizOperService.selectByOrderNo("ORD-001")).thenReturn(Collections.singletonList(log));

        // attachService.selectAttachList 会被调用两次（一次 oaDocs，一次申请附件）
        // 按参数里 orderNo / applyNo 区分返回
        when(attachService.selectAttachList(any(XxgkAttach.class))).thenAnswer(inv -> {
            XxgkAttach q = inv.getArgument(0);
            if ("ORD-001".equals(q.getOrderNo())) {
                // OA 文书
                return Collections.singletonList(doc);
            } else if ("XXGK-2026-0001".equals(q.getApplyNo())) {
                // 申请附件
                return Collections.singletonList(applyAttach);
            }
            return Collections.emptyList();
        });

        Map<String, Object> result = workbenchService.selectWorkbenchById(1L);

        assertNotNull(result);
        assertEquals(3, result.size());
        assertSame(apply, result.get("apply"));
        // procOrders
        @SuppressWarnings("unchecked")
        List<XxgkProcOrder> pos = (List<XxgkProcOrder>) result.get("procOrders");
        assertEquals(1, pos.size());
        assertEquals("ORD-001", pos.get(0).getOrderNo());
        // 每个 procOrder 有 oaDocs 和 opLogs
        assertNotNull(pos.get(0).getOaDocs());
        assertEquals(1, pos.get(0).getOaDocs().size());
        assertEquals("OA决定书.pdf", pos.get(0).getOaDocs().get(0).getFileName());
        assertNotNull(pos.get(0).getOpLogs());
        assertEquals(1, pos.get(0).getOpLogs().size());

        // attachs
        @SuppressWarnings("unchecked")
        List<XxgkAttach> attachs = (List<XxgkAttach>) result.get("attachs");
        assertEquals(1, attachs.size());
        assertEquals("申请材料.pdf", attachs.get(0).getFileName());
    }

    @Test
    @DisplayName("selectWorkbenchById - apply 为 null，procOrders 返回空，attachs 为 null")
    void testSelectById_ApplyNull() {
        when(applyService.selectWorkbenchById(999L)).thenReturn(null);
        // 源码里 procOrderService 始终会被调用（先 new XxgkProcOrder() 再查询，不判断 apply 是否为 null）
        when(procOrderService.selectXxgkProcOrderList(any(XxgkProcOrder.class))).thenReturn(Collections.emptyList());

        Map<String, Object> result = workbenchService.selectWorkbenchById(999L);

        assertNotNull(result);
        assertNull(result.get("apply"));
        // apply 为 null → applyNo 也为 null → 不会查申请单附件
        verify(attachService, never()).selectAttachList(any());
        verify(bizOperService, never()).selectByOrderNo(anyString());
    }

    @Test
    @DisplayName("selectWorkbenchById - applyNo 为空时不查 procOrders/attachs")
    void testSelectById_ApplyNoNull() {
        XxgkApplyWorkbenchVO apply = new XxgkApplyWorkbenchVO();
        apply.setId(1L);
        // applyNo 不设
        when(applyService.selectWorkbenchById(1L)).thenReturn(apply);

        Map<String, Object> result = workbenchService.selectWorkbenchById(1L);

        assertNotNull(result);
        assertSame(apply, result.get("apply"));
        // applyNo 为空 → procOrders 应是空 List（query 没 applyNo，但还是会被调，因为代码里 procOrderQuery 总是 new）
        // 但 attachService.selectAttachList 不会被调（因为 applyNo == null）
        verify(attachService, never()).selectAttachList(any());
    }

    @Test
    @DisplayName("selectWorkbenchById - 多个 procOrder 每个独立查 oaDocs 和 opLogs")
    void testSelectById_MultipleProcOrders() {
        XxgkApplyWorkbenchVO apply = new XxgkApplyWorkbenchVO();
        apply.setId(1L);
        apply.setApplyNo("XXGK-2026-0001");
        when(applyService.selectWorkbenchById(1L)).thenReturn(apply);

        XxgkProcOrder po1 = new XxgkProcOrder();
        po1.setOrderNo("ORD-001");
        XxgkProcOrder po2 = new XxgkProcOrder();
        po2.setOrderNo("ORD-002");
        when(procOrderService.selectXxgkProcOrderList(any())).thenReturn(Arrays.asList(po1, po2));

        when(attachService.selectAttachList(any(XxgkAttach.class))).thenAnswer(inv -> {
            XxgkAttach q = inv.getArgument(0);
            if (q.getOrderNo() != null) {
                return Collections.singletonList(new XxgkAttach());
            }
            return Collections.emptyList();
        });

        when(bizOperService.selectByOrderNo(anyString())).thenReturn(Collections.singletonList(new XxgkBizOper()));

        workbenchService.selectWorkbenchById(1L);

        // po1 和 po2 各查一次 oaDocs（attachService）和一次 opLogs（bizOperService）
        verify(attachService, times(3)).selectAttachList(any());  // 2 次 oaDocs + 1 次 申请附件
        verify(bizOperService, times(2)).selectByOrderNo(anyString());
    }

    @Test
    @DisplayName("selectWorkbenchById - procOrder 的 orderNo 为空时跳过 oaDocs/opLogs 查询")
    void testSelectById_ProcOrderNoOrderNo() {
        XxgkApplyWorkbenchVO apply = new XxgkApplyWorkbenchVO();
        apply.setId(1L);
        apply.setApplyNo("XXGK-2026-0001");
        when(applyService.selectWorkbenchById(1L)).thenReturn(apply);

        XxgkProcOrder po = new XxgkProcOrder();
        // orderNo 不设
        when(procOrderService.selectXxgkProcOrderList(any())).thenReturn(Collections.singletonList(po));

        when(attachService.selectAttachList(any(XxgkAttach.class))).thenReturn(Collections.emptyList());

        workbenchService.selectWorkbenchById(1L);

        // po.orderNo 为空 → 不查 oaDocs/opLogs
        verify(attachService, times(1)).selectAttachList(any());  // 只有申请附件那次
        verify(bizOperService, never()).selectByOrderNo(anyString());
    }

    /* ====================== updateWorkbench ====================== */

    @Test
    @DisplayName("updateWorkbench - 直接委托 applyService")
    void testUpdateWorkbench() {
        XxgkApply apply = new XxgkApply();
        apply.setId(1L);
        apply.setApplyNo("XXGK-2026-0001");

        when(applyService.updateXxgkApply(apply)).thenReturn(1);

        int rows = workbenchService.updateWorkbench(apply);
        assertEquals(1, rows);
        verify(applyService).updateXxgkApply(apply);
    }

    // ======== 辅助 ========

    private Map<String, Object> buildStatRow(String key, Object cnt) {
        Map<String, Object> m = new HashMap<>();
        m.put("STAT_KEY", key);
        m.put("CNT", cnt);
        return m;
    }
}
