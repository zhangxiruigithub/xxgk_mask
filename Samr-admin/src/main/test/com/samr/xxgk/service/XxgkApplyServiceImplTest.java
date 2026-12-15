package com.samr.xxgk.service;

import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.dto.SeqResult;
import com.samr.xxgk.mapper.XxgkApplyMapper;
import com.samr.xxgk.service.impl.XxgkApplyServiceImpl;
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
 * 政府信息公开申请受理单 Service 单元测试
 *
 * @author samr
 */
@ExtendWith(MockitoExtension.class)
class XxgkApplyServiceImplTest {

    @Mock
    private XxgkApplyMapper xxgkApplyMapper;

    @Mock
    private IXxgkSeqService seqService;

    @InjectMocks
    private XxgkApplyServiceImpl xxgkApplyService;

    private XxgkApply createNaturalPersonEntity() {
        XxgkApply apply = new XxgkApply();
        apply.setId(1L);
        apply.setApplyNo("20240001");
        apply.setApplyYear(2024);
        apply.setApplySeq(1);
        apply.setApplicantType("NATURAL");
        apply.setNatureName("张三");
        apply.setNatureIdcardType("ID_CARD");
        apply.setNatureIdcardNo("110101199001011234");
        apply.setContactPhone("13800138000");
        apply.setContactEmail("zhangsan@example.com");
        apply.setContactAddress("北京市朝阳区测试街道1号");
        apply.setContactZip("100000");
        apply.setApplySource("政务服务网");
        apply.setApplyContent("申请公开行政事项审批流程相关文件");
        apply.setReceiveFlag(1);
        apply.setReceiveUser("系统");
        apply.setCreateBy("test_user");
        apply.setCreateTime(new Date());
        return apply;
    }

    private XxgkApply createEnterpriseEntity() {
        XxgkApply apply = new XxgkApply();
        apply.setId(2L);
        apply.setApplyNo("20240002");
        apply.setApplyYear(2024);
        apply.setApplySeq(2);
        apply.setApplicantType("CORP");
        apply.setEntName("测试科技有限公司");
        apply.setEntType("COMMERCIAL");
        apply.setEntCreditCode("91110000MA1234567X");
        apply.setEntLegalPerson("王五");
        apply.setContactPhone("010-87654321");
        apply.setContactEmail("ent@example.com");
        apply.setContactAddress("上海市浦东新区测试路100号");
        apply.setContactZip("200000");
        apply.setApplySource("现场提交");
        apply.setApplyContent("申请公开行业监管政策文件");
        apply.setReceiveFlag(1);
        apply.setReceiveUser("系统");
        apply.setCreateBy("test_user");
        apply.setCreateTime(new Date());
        return apply;
    }

    @Test
    @DisplayName("测试根据ID查询 - 记录存在")
    void testSelectXxgkApplyById_WhenExists() {
        XxgkApply apply = createNaturalPersonEntity();
        when(xxgkApplyMapper.selectXxgkApplyById(1L)).thenReturn(apply);

        XxgkApply result = xxgkApplyService.selectXxgkApplyById(1L);

        assertNotNull(result);
        assertEquals(Long.valueOf(1L), result.getId());
        assertEquals("20240001", result.getApplyNo());
        assertEquals("张三", result.getNatureName());
        assertEquals("13800138000", result.getContactPhone());
        verify(xxgkApplyMapper, times(1)).selectXxgkApplyById(1L);
    }

    @Test
    @DisplayName("测试根据ID查询 - 记录不存在")
    void testSelectXxgkApplyById_WhenNotExists() {
        when(xxgkApplyMapper.selectXxgkApplyById(999L)).thenReturn(null);

        XxgkApply result = xxgkApplyService.selectXxgkApplyById(999L);

        assertNull(result);
        verify(xxgkApplyMapper, times(1)).selectXxgkApplyById(999L);
    }

    @Test
    @DisplayName("测试根据申请单号查询 - 记录存在")
    void testSelectXxgkApplyByApplyNo_WhenExists() {
        XxgkApply apply = createNaturalPersonEntity();
        when(xxgkApplyMapper.selectXxgkApplyByApplyNo("20240001")).thenReturn(apply);

        XxgkApply result = xxgkApplyService.selectXxgkApplyByApplyNo("20240001");

        assertNotNull(result);
        assertEquals("20240001", result.getApplyNo());
        assertEquals("张三", result.getNatureName());
        verify(xxgkApplyMapper, times(1)).selectXxgkApplyByApplyNo("20240001");
    }

    @Test
    @DisplayName("测试根据申请单号查询 - 记录不存在")
    void testSelectXxgkApplyByApplyNo_WhenNotExists() {
        when(xxgkApplyMapper.selectXxgkApplyByApplyNo("NOT_EXIST")).thenReturn(null);

        XxgkApply result = xxgkApplyService.selectXxgkApplyByApplyNo("NOT_EXIST");

        assertNull(result);
    }

    @Test
    @DisplayName("测试列表查询 - 有数据")
    void testSelectXxgkApplyList_WithData() {
        List<XxgkApply> list = Arrays.asList(createNaturalPersonEntity(), createEnterpriseEntity());
        when(xxgkApplyMapper.selectXxgkApplyList(any(XxgkApply.class))).thenReturn(list);

        XxgkApply query = new XxgkApply();
        query.setCreateBy("test_user");
        List<XxgkApply> result = xxgkApplyService.selectXxgkApplyList(query);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(a -> "NATURAL".equals(a.getApplicantType())));
        assertTrue(result.stream().anyMatch(a -> "CORP".equals(a.getApplicantType())));
        verify(xxgkApplyMapper, times(1)).selectXxgkApplyList(query);
    }

    @Test
    @DisplayName("测试列表查询 - 无数据")
    void testSelectXxgkApplyList_Empty() {
        when(xxgkApplyMapper.selectXxgkApplyList(any(XxgkApply.class))).thenReturn(Collections.emptyList());

        XxgkApply query = new XxgkApply();
        List<XxgkApply> result = xxgkApplyService.selectXxgkApplyList(query);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("测试列表查询 - 按申请人类型筛选")
    void testSelectXxgkApplyList_ByApplicantType() {
        XxgkApply naturalPerson = createNaturalPersonEntity();
        List<XxgkApply> list = Arrays.asList(naturalPerson);
        when(xxgkApplyMapper.selectXxgkApplyList(any(XxgkApply.class))).thenReturn(list);

        XxgkApply query = new XxgkApply();
        query.setApplicantType("NATURAL");
        List<XxgkApply> result = xxgkApplyService.selectXxgkApplyList(query);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("NATURAL", result.get(0).getApplicantType());
    }

    @Test
    @DisplayName("测试新增 - 自然人申请")
    void testInsertXxgkApply_NaturalPerson() {
        XxgkApply apply = createNaturalPersonEntity();
        when(seqService.nextSeq("APPLY")).thenReturn(new SeqResult(2026, 1, "XXGK-2026-0001"));
        when(xxgkApplyMapper.insertXxgkApply(any(XxgkApply.class))).thenReturn(1);

        int result = xxgkApplyService.insertXxgkApply(apply);

        assertEquals(1, result);
        assertNotNull(apply.getCreateTime());
        assertEquals("XXGK-2026-0001", apply.getApplyNo());
        assertEquals(Integer.valueOf(2026), apply.getApplyYear());
        assertEquals(Integer.valueOf(1), apply.getApplySeq());
        assertEquals("NATURAL", apply.getApplicantType());
        assertEquals("张三", apply.getNatureName());
        verify(seqService, times(1)).nextSeq("APPLY");
        verify(xxgkApplyMapper, times(1)).insertXxgkApply(apply);
    }

    @Test
    @DisplayName("测试新增 - 法人申请")
    void testInsertXxgkApply_Enterprise() {
        XxgkApply apply = createEnterpriseEntity();
        when(seqService.nextSeq("APPLY")).thenReturn(new SeqResult(2026, 2, "XXGK-2026-0002"));
        when(xxgkApplyMapper.insertXxgkApply(any(XxgkApply.class))).thenReturn(1);

        int result = xxgkApplyService.insertXxgkApply(apply);

        assertEquals(1, result);
        assertNotNull(apply.getCreateTime());
        assertEquals("XXGK-2026-0002", apply.getApplyNo());
        assertEquals("CORP", apply.getApplicantType());
        assertEquals("测试科技有限公司", apply.getEntName());
        verify(seqService, times(1)).nextSeq("APPLY");
        verify(xxgkApplyMapper, times(1)).insertXxgkApply(apply);
    }

    @Test
    @DisplayName("测试修改 - 成功")
    void testUpdateXxgkApply_Success() {
        XxgkApply apply = createNaturalPersonEntity();
        apply.setContactPhone("13900139000");
        apply.setContactEmail("updated@example.com");

        when(xxgkApplyMapper.updateXxgkApply(any(XxgkApply.class))).thenReturn(1);

        int result = xxgkApplyService.updateXxgkApply(apply);

        assertEquals(1, result);
        assertNotNull(apply.getUpdateTime());
        assertEquals("13900139000", apply.getContactPhone());
        assertEquals("updated@example.com", apply.getContactEmail());
        verify(xxgkApplyMapper, times(1)).updateXxgkApply(apply);
    }

    @Test
    @DisplayName("测试单个删除 - 成功")
    void testDeleteXxgkApplyById_Success() {
        when(xxgkApplyMapper.deleteXxgkApplyById(1L, "admin")).thenReturn(1);

        int result = xxgkApplyService.deleteXxgkApplyById(1L, "admin");

        assertEquals(1, result);
        verify(xxgkApplyMapper, times(1)).deleteXxgkApplyById(1L, "admin");
    }

    @Test
    @DisplayName("测试单个删除 - 使用空updateBy")
    void testDeleteXxgkApplyById_EmptyUpdateBy() {
        when(xxgkApplyMapper.deleteXxgkApplyById(1L, "")).thenReturn(1);

        int result = xxgkApplyService.deleteXxgkApplyById(1L, "");

        assertEquals(1, result);
    }

    @Test
    @DisplayName("测试批量删除 - 成功")
    void testDeleteXxgkApplyByIds_Success() {
        Long[] ids = {1L, 2L, 3L};
        when(xxgkApplyMapper.deleteXxgkApplyByIds(ids, "admin")).thenReturn(3);

        int result = xxgkApplyService.deleteXxgkApplyByIds(ids, "admin");

        assertEquals(3, result);
        verify(xxgkApplyMapper, times(1)).deleteXxgkApplyByIds(ids, "admin");
    }

    @Test
    @DisplayName("测试批量删除 - 空数组")
    void testDeleteXxgkApplyByIds_EmptyArray() {
        Long[] ids = {};
        when(xxgkApplyMapper.deleteXxgkApplyByIds(ids, "admin")).thenReturn(0);

        int result = xxgkApplyService.deleteXxgkApplyByIds(ids, "admin");

        assertEquals(0, result);
    }

    @Test
    @DisplayName("测试完整CRUD流程 - 自然人")
    void testFullCRUD_NaturalPerson() {
        XxgkApply apply = createNaturalPersonEntity();
        when(seqService.nextSeq("APPLY")).thenReturn(new SeqResult(2026, 1, "XXGK-2026-0001"));
        when(xxgkApplyMapper.insertXxgkApply(any(XxgkApply.class))).thenReturn(1);
        when(xxgkApplyMapper.selectXxgkApplyById(1L)).thenReturn(apply);
        when(xxgkApplyMapper.updateXxgkApply(any(XxgkApply.class))).thenReturn(1);
        when(xxgkApplyMapper.deleteXxgkApplyById(1L, "admin")).thenReturn(1);

        int insertResult = xxgkApplyService.insertXxgkApply(apply);
        assertEquals(1, insertResult);

        XxgkApply queried = xxgkApplyService.selectXxgkApplyById(1L);
        assertNotNull(queried);
        assertEquals("张三", queried.getNatureName());

        apply.setContactPhone("13900139000");
        int updateResult = xxgkApplyService.updateXxgkApply(apply);
        assertEquals(1, updateResult);

        int deleteResult = xxgkApplyService.deleteXxgkApplyById(1L, "admin");
        assertEquals(1, deleteResult);

        verify(seqService).nextSeq("APPLY");
        verify(xxgkApplyMapper).insertXxgkApply(apply);
        verify(xxgkApplyMapper).selectXxgkApplyById(1L);
        verify(xxgkApplyMapper).updateXxgkApply(apply);
        verify(xxgkApplyMapper).deleteXxgkApplyById(1L, "admin");
    }
}