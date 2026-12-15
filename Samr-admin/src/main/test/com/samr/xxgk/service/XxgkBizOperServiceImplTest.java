package com.samr.xxgk.service;

import com.samr.xxgk.domain.XxgkBizOper;
import com.samr.xxgk.dto.XxgkBizOperDto;
import com.samr.xxgk.mapper.XxgkBizOperMapper;
import com.samr.xxgk.service.impl.XxgkBizOperServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 业务操作记录 Service 单元测试
 *
 * @author samr
 */
@ExtendWith(MockitoExtension.class)
class XxgkBizOperServiceImplTest {

    @Mock
    private XxgkBizOperMapper xxgkBizOperMapper;

    @InjectMocks
    private XxgkBizOperServiceImpl xxgkBizOperService;

    private XxgkBizOper createTestEntity() {
        XxgkBizOper entity = new XxgkBizOper();
        entity.setId(1L);
        entity.setApplyNo("APP20240001");
        entity.setOrderNo("ORD20240001");
        entity.setOperType("CREATE");
        entity.setOperCategory("系统操作");
        entity.setBeforeStatus("DRAFT");
        entity.setAfterStatus("CREATED");
        entity.setOperAt(LocalDateTime.of(2024, 1, 15, 10, 30));
        entity.setOperUserId("user001");
        entity.setOperUserName("张三");
        entity.setRemark("测试备注");
        entity.setBizColumn1("value1");
        return entity;
    }

    @Test
    @DisplayName("测试根据ID查询 - 记录存在")
    void testSelectById_WhenExists() {
        XxgkBizOper entity = createTestEntity();
        when(xxgkBizOperMapper.selectById(1L)).thenReturn(entity);

        XxgkBizOper result = xxgkBizOperService.selectById(1L);

        assertNotNull(result);
        assertEquals(Long.valueOf(1L), result.getId());
        assertEquals("APP20240001", result.getApplyNo());
        assertEquals("张三", result.getOperUserName());
        verify(xxgkBizOperMapper, times(1)).selectById(1L);
    }

    @Test
    @DisplayName("测试根据ID查询 - 记录不存在")
    void testSelectById_WhenNotExists() {
        when(xxgkBizOperMapper.selectById(999L)).thenReturn(null);

        XxgkBizOper result = xxgkBizOperService.selectById(999L);

        assertNull(result);
        verify(xxgkBizOperMapper, times(1)).selectById(999L);
    }


    @Test
    @DisplayName("测试列表查询 - 有数据")
    void testSelectList_WithData() {
        List<XxgkBizOper> entities = Arrays.asList(createTestEntity(), createTestEntity());
        when(xxgkBizOperMapper.selectList(any(XxgkBizOperDto.class))).thenReturn(entities);

        XxgkBizOperDto query = new XxgkBizOperDto();
        List<XxgkBizOper> result = xxgkBizOperService.selectList(query);

        assertNotNull(result);
        assertEquals(2, result.size());
        verify(xxgkBizOperMapper, times(1)).selectList(query);
    }

    @Test
    @DisplayName("测试列表查询 - 无数据")
    void testSelectList_Empty() {
        when(xxgkBizOperMapper.selectList(any(XxgkBizOperDto.class))).thenReturn(Collections.emptyList());

        XxgkBizOperDto query = new XxgkBizOperDto();
        List<XxgkBizOper> result = xxgkBizOperService.selectList(query);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("测试根据申请单号查询")
    void testSelectByApplyNo() {
        List<XxgkBizOper> entities = Arrays.asList(createTestEntity());
        when(xxgkBizOperMapper.selectByApplyNo("APP20240001")).thenReturn(entities);

        List<XxgkBizOper> result = xxgkBizOperService.selectByApplyNo("APP20240001");

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("APP20240001", result.get(0).getApplyNo());
        verify(xxgkBizOperMapper, times(1)).selectByApplyNo("APP20240001");
    }

    @Test
    @DisplayName("测试根据办理单号查询")
    void testSelectByOrderNo() {
        List<XxgkBizOper> entities = Arrays.asList(createTestEntity());
        when(xxgkBizOperMapper.selectByOrderNo("ORD20240001")).thenReturn(entities);

        List<XxgkBizOper> result = xxgkBizOperService.selectByOrderNo("ORD20240001");

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("ORD20240001", result.get(0).getOrderNo());
        verify(xxgkBizOperMapper, times(1)).selectByOrderNo("ORD20240001");
    }

    @Test
    @DisplayName("测试新增 - 正常流程")
    void testInsert_Success() {
        XxgkBizOper entity = new XxgkBizOper();
        entity.setId(1L);
        entity.setApplyNo("APP20240001");
        entity.setOperType("CREATE");

        when(xxgkBizOperMapper.insert(any(XxgkBizOper.class))).thenReturn(1);

        Long result = xxgkBizOperService.insert(entity);

        assertNotNull(result);
        assertEquals(Long.valueOf(1L), result);
        assertNotNull(entity.getCreateTime());
        assertNotNull(entity.getUpdateTime());
        assertNotNull(entity.getOperAt());
        assertEquals(Integer.valueOf(0), entity.getFileRequired());
        assertEquals("NOT_REQUIRED", entity.getFileStatus());
        assertEquals(Integer.valueOf(1), entity.getDisplayFlg());
        assertEquals(Integer.valueOf(0), entity.getDeletedFlg());
        verify(xxgkBizOperMapper, times(1)).insert(entity);
    }

    @Test
    @DisplayName("测试新增 - 自定义默认值覆盖")
    void testInsert_WithCustomValues() {
        XxgkBizOper entity = new XxgkBizOper();
        entity.setApplyNo("APP20240002");
        entity.setOperType("UPDATE");
        entity.setOperAt(LocalDateTime.of(2024, 1, 1, 12, 0));
        entity.setFileRequired(1);
        entity.setFileStatus("UPLOADED");
        entity.setDisplayFlg(0);

        when(xxgkBizOperMapper.insert(any(XxgkBizOper.class))).thenReturn(1);

        Long result = xxgkBizOperService.insert(entity);

        assertNotNull(result);
        assertEquals(LocalDateTime.of(2024, 1, 1, 12, 0), entity.getOperAt());
        assertEquals(Integer.valueOf(1), entity.getFileRequired());
        assertEquals("UPLOADED", entity.getFileStatus());
        assertEquals(Integer.valueOf(0), entity.getDisplayFlg());
    }

    @Test
    @DisplayName("测试修改 - 成功")
    void testUpdate_Success() {
        XxgkBizOper entity = new XxgkBizOper();
        entity.setId(1L);
        entity.setOperType("UPDATE");

        when(xxgkBizOperMapper.update(any(XxgkBizOper.class))).thenReturn(1);

        int result = xxgkBizOperService.update(entity);

        assertEquals(1, result);
        assertNotNull(entity.getUpdateTime());
        verify(xxgkBizOperMapper, times(1)).update(entity);
    }

    @Test
    @DisplayName("测试单个删除")
    void testDeleteById_Success() {
        when(xxgkBizOperMapper.deleteById(1L, "test_admin")).thenReturn(1);

        int result = xxgkBizOperService.deleteById(1L, "test_admin");

        assertEquals(1, result);
        verify(xxgkBizOperMapper, times(1)).deleteById(1L, "test_admin");
    }

    @Test
    @DisplayName("测试批量删除")
    void testDeleteByIds_Success() {
        Long[] ids = {1L, 2L, 3L};
        when(xxgkBizOperMapper.deleteByIds(ids, "test_admin")).thenReturn(3);

        int result = xxgkBizOperService.deleteByIds(ids, "test_admin");

        assertEquals(3, result);
        verify(xxgkBizOperMapper, times(1)).deleteByIds(ids, "test_admin");
    }

    @Test
    @DisplayName("测试批量删除 - 空数组")
    void testDeleteByIds_EmptyArray() {
        Long[] ids = {};
        when(xxgkBizOperMapper.deleteByIds(ids, "test_admin")).thenReturn(0);

        int result = xxgkBizOperService.deleteByIds(ids, "test_admin");

        assertEquals(0, result);
    }
}