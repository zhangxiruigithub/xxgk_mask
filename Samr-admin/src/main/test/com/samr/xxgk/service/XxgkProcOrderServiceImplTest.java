package com.samr.xxgk.service;

import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.mapper.XxgkProcOrderMapper;
import com.samr.xxgk.service.impl.XxgkProcOrderServiceImpl;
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
 * 政府信息公开办理单 Service 单元测试
 *
 * @author samr
 */
@ExtendWith(MockitoExtension.class)
class XxgkProcOrderServiceImplTest {

    @Mock
    private XxgkProcOrderMapper xxgkProcOrderMapper;

    @InjectMocks
    private XxgkProcOrderServiceImpl xxgkProcOrderService;

    private XxgkProcOrder createNormalEntity() {
        XxgkProcOrder order = new XxgkProcOrder();
        order.setId(1L);
        order.setApplyNo("20240001");
        order.setOrderNo("ORD20240001");
        order.setOrderYear(2024);
        order.setOrderSeq(1);
        order.setIsCarryOver(0);
        order.setProcPriority("NORMAL");
        order.setAssignDept("综合司");
        order.setAssignDeptHandler("李四");
        order.setStartOaAt(new Date());
        order.setProcStatus("PROCESSING");
        order.setClockStatus("RUNNING");
        order.setSuppFlag(0);
        order.setConsultFlag(0);
        order.setExtendFlag(0);
        order.setRevokeFlag(0);
        order.setAnswerFlag(0);
        order.setCreateBy("test_user");
        order.setCreateTime(new Date());
        return order;
    }

    private XxgkProcOrder createSuppEntity() {
        XxgkProcOrder order = new XxgkProcOrder();
        order.setId(2L);
        order.setApplyNo("20240002");
        order.setOrderNo("ORD20240002");
        order.setOrderYear(2024);
        order.setOrderSeq(2);
        order.setIsCarryOver(0);
        order.setProcPriority("IMPORTANT");
        order.setAssignDept("法规司");
        order.setProcStatus("SUPPLEMENTING");
        order.setClockStatus("STOPPED");
        order.setClockStopReason("等待申请人补正材料");
        order.setSuppFlag(1);
        order.setSuppStatus("WAIT_SUBMIT");
        order.setSuppNoticeAt(new Date());
        order.setCreateBy("test_user");
        order.setCreateTime(new Date());
        return order;
    }

    @Test
    @DisplayName("测试根据ID查询 - 记录存在")
    void testSelectXxgkProcOrderById_WhenExists() {
        XxgkProcOrder order = createNormalEntity();
        when(xxgkProcOrderMapper.selectXxgkProcOrderById(1L)).thenReturn(order);

        XxgkProcOrder result = xxgkProcOrderService.selectXxgkProcOrderById(1L);

        assertNotNull(result);
        assertEquals(Long.valueOf(1L), result.getId());
        assertEquals("20240001", result.getApplyNo());
        assertEquals("ORD20240001", result.getOrderNo());
        assertEquals("PROCESSING", result.getProcStatus());
        verify(xxgkProcOrderMapper, times(1)).selectXxgkProcOrderById(1L);
    }

    @Test
    @DisplayName("测试根据ID查询 - 记录不存在")
    void testSelectXxgkProcOrderById_WhenNotExists() {
        when(xxgkProcOrderMapper.selectXxgkProcOrderById(999L)).thenReturn(null);

        XxgkProcOrder result = xxgkProcOrderService.selectXxgkProcOrderById(999L);

        assertNull(result);
        verify(xxgkProcOrderMapper, times(1)).selectXxgkProcOrderById(999L);
    }

    @Test
    @DisplayName("测试列表查询 - 有数据")
    void testSelectXxgkProcOrderList_WithData() {
        List<XxgkProcOrder> list = Arrays.asList(createNormalEntity(), createSuppEntity());
        when(xxgkProcOrderMapper.selectXxgkProcOrderList(any(XxgkProcOrder.class))).thenReturn(list);

        XxgkProcOrder query = new XxgkProcOrder();
        query.setOrderYear(2024);
        List<XxgkProcOrder> result = xxgkProcOrderService.selectXxgkProcOrderList(query);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(o -> "PROCESSING".equals(o.getProcStatus())));
        assertTrue(result.stream().anyMatch(o -> "SUPPLEMENTING".equals(o.getProcStatus())));
        verify(xxgkProcOrderMapper, times(1)).selectXxgkProcOrderList(query);
    }

    @Test
    @DisplayName("测试列表查询 - 无数据")
    void testSelectXxgkProcOrderList_Empty() {
        when(xxgkProcOrderMapper.selectXxgkProcOrderList(any(XxgkProcOrder.class))).thenReturn(Collections.emptyList());

        XxgkProcOrder query = new XxgkProcOrder();
        List<XxgkProcOrder> result = xxgkProcOrderService.selectXxgkProcOrderList(query);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("测试列表查询 - 按补正标记筛选")
    void testSelectXxgkProcOrderList_BySuppFlag() {
        List<XxgkProcOrder> list = Arrays.asList(createSuppEntity());
        when(xxgkProcOrderMapper.selectXxgkProcOrderList(any(XxgkProcOrder.class))).thenReturn(list);

        XxgkProcOrder query = new XxgkProcOrder();
        query.setSuppFlag(1);
        List<XxgkProcOrder> result = xxgkProcOrderService.selectXxgkProcOrderList(query);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(Integer.valueOf(1), result.get(0).getSuppFlag());
        assertEquals("WAIT_SUBMIT", result.get(0).getSuppStatus());
    }

    @Test
    @DisplayName("测试新增 - 普通办理单")
    void testInsertXxgkProcOrder_Normal() {
        XxgkProcOrder order = createNormalEntity();
        order.setCreateTime(null);
        when(xxgkProcOrderMapper.insertXxgkProcOrder(any(XxgkProcOrder.class))).thenReturn(1);

        int result = xxgkProcOrderService.insertXxgkProcOrder(order);

        assertEquals(1, result);
        assertNotNull(order.getCreateTime());
        assertEquals("ORD20240001", order.getOrderNo());
        verify(xxgkProcOrderMapper, times(1)).insertXxgkProcOrder(order);
    }

    @Test
    @DisplayName("测试新增 - 补正办理单")
    void testInsertXxgkProcOrder_Supp() {
        XxgkProcOrder order = createSuppEntity();
        when(xxgkProcOrderMapper.insertXxgkProcOrder(any(XxgkProcOrder.class))).thenReturn(1);

        int result = xxgkProcOrderService.insertXxgkProcOrder(order);

        assertEquals(1, result);
        assertEquals(Integer.valueOf(1), order.getSuppFlag());
        assertEquals("STOPPED", order.getClockStatus());
        verify(xxgkProcOrderMapper, times(1)).insertXxgkProcOrder(order);
    }

    @Test
    @DisplayName("测试修改 - 更新办理状态")
    void testUpdateXxgkProcOrder() {
        XxgkProcOrder order = createNormalEntity();
        order.setProcStatus("FINISHED");
        order.setFinishedAt(new Date());
        order.setUpdateBy("test_admin");
        when(xxgkProcOrderMapper.updateXxgkProcOrder(any(XxgkProcOrder.class))).thenReturn(1);

        int result = xxgkProcOrderService.updateXxgkProcOrder(order);

        assertEquals(1, result);
        assertNotNull(order.getUpdateTime());
        assertEquals("CLOSED", order.getProcStatus());
        verify(xxgkProcOrderMapper, times(1)).updateXxgkProcOrder(order);
    }

    @Test
    @DisplayName("测试修改 - 记录不存在返回0")
    void testUpdateXxgkProcOrder_WhenNotExists() {
        XxgkProcOrder order = createNormalEntity();
        order.setId(999L);
        when(xxgkProcOrderMapper.updateXxgkProcOrder(any(XxgkProcOrder.class))).thenReturn(0);

        int result = xxgkProcOrderService.updateXxgkProcOrder(order);

        assertEquals(0, result);
        verify(xxgkProcOrderMapper, times(1)).updateXxgkProcOrder(order);
    }

    @Test
    @DisplayName("测试单个删除")
    void testDeleteXxgkProcOrderById() {
        when(xxgkProcOrderMapper.deleteXxgkProcOrderById(1L, "test_admin")).thenReturn(1);

        int result = xxgkProcOrderService.deleteXxgkProcOrderById(1L, "test_admin");

        assertEquals(1, result);
        verify(xxgkProcOrderMapper, times(1)).deleteXxgkProcOrderById(1L, "test_admin");
    }

    @Test
    @DisplayName("测试单个删除 - 记录不存在返回0")
    void testDeleteXxgkProcOrderById_WhenNotExists() {
        when(xxgkProcOrderMapper.deleteXxgkProcOrderById(999L, "test_admin")).thenReturn(0);

        int result = xxgkProcOrderService.deleteXxgkProcOrderById(999L, "test_admin");

        assertEquals(0, result);
        verify(xxgkProcOrderMapper, times(1)).deleteXxgkProcOrderById(999L, "test_admin");
    }

    @Test
    @DisplayName("测试批量删除")
    void testDeleteXxgkProcOrderByIds() {
        Long[] ids = {1L, 2L, 3L};
        String userName= "admin";
        when(xxgkProcOrderMapper.deleteXxgkProcOrderByIds(ids, userName)).thenReturn(3);

        int result = xxgkProcOrderService.deleteXxgkProcOrderByIds(ids, userName);

        assertEquals(3, result);
        verify(xxgkProcOrderMapper, times(1)).deleteXxgkProcOrderByIds(ids, userName);
    }

    @Test
    @DisplayName("测试批量删除 - 空数组返回0")
    void testDeleteXxgkProcOrderByIds_EmptyArray() {
        Long[] ids = {};
        String userName= "admin";
        when(xxgkProcOrderMapper.deleteXxgkProcOrderByIds(ids,userName)).thenReturn(0);

        int result = xxgkProcOrderService.deleteXxgkProcOrderByIds(ids,userName);

        assertEquals(0, result);
        verify(xxgkProcOrderMapper, times(1)).deleteXxgkProcOrderByIds(ids,userName);
    }
}
