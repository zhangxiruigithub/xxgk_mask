package com.samr.xxgk.service;

import com.samr.xxgk.constant.StorageTypeConstants;
import com.samr.xxgk.domain.XxgkAttach;
import com.samr.xxgk.dto.XxgkFileDto;
import com.samr.xxgk.enums.AttachSourceEnum;
import com.samr.xxgk.enums.AttachTypeEnum;
import com.samr.xxgk.mapper.XxgkAttachMapper;
import com.samr.xxgk.service.impl.XxgkAttachServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * ============================================================================
 * XxgkAttachServiceImpl 单元测试
 * ============================================================================
 * 对应源码：Samr-xxgk/src/main/java/com/samr/xxgk/service/impl/XxgkAttachServiceImpl.java
 * Mapper 依赖：XxgkAttachMapper
 * 核心业务：附件 CRUD + temp 附件转正 + 物理删除孤儿 + 下载/预览（后者因涉及
 *           HttpServletResponse + 静态 SamrConfig/FileUtils，这里不测）
 * ============================================================================
 */
@ExtendWith(MockitoExtension.class)
class XxgkAttachServiceImplTest {

    @Mock
    private XxgkAttachMapper attachMapper;

    @InjectMocks
    private XxgkAttachServiceImpl attachService;

    private XxgkAttach createLocalAttach(Long id, String applyNo) {
        XxgkAttach a = new XxgkAttach();
        a.setId(id);
        a.setApplyNo(applyNo);
        a.setOrderNo("ORD-001");
        a.setStorageType(StorageTypeConstants.LOCAL);
        a.setLocalPath("/profile/upload/2026/test.pdf");
        a.setFileName("test.pdf");
        a.setFileSize(102400L);
        a.setContentType("application/pdf");
        a.setFileExt("pdf");
        a.setAttachType(AttachTypeEnum.APPLY_MAT.getCode());
        a.setAttachSource(AttachSourceEnum.APPLICANT.getCode());
        a.setUploadStatus(1);
        a.setDisplayFlg(1);
        a.setDownloadCount(0);
        return a;
    }

    private XxgkAttach createDcsAttach(Long id) {
        XxgkAttach a = new XxgkAttach();
        a.setId(id);
        a.setApplyNo("XXGK-2026-0001");
        a.setStorageType(StorageTypeConstants.DCS);
        a.setObjectKey("dcs-bucket/2026/test.pdf");
        a.setObjectId("obj-001");
        a.setBucketId("bucket-001");
        a.setFileName("test.pdf");
        a.setFileSize(204800L);
        a.setContentType("application/pdf");
        return a;
    }

    /* ====================== insertTemp ====================== */

    @Test
    @DisplayName("insertTemp - 本地存储 L 模式，指定 attachType/attachSource")
    void testInsertTemp_LocalStorage() {
        XxgkFileDto fileDto = new XxgkFileDto();
        fileDto.setStorageType(StorageTypeConstants.LOCAL);
        fileDto.setLocalPath("/profile/upload/2026/apply.pdf");
        fileDto.setOriginalFilename("apply.pdf");
        fileDto.setFileSize(10240L);
        fileDto.setFileType("application/pdf");
        fileDto.setStorageUrl("/profile/upload/2026/apply.pdf");

        when(attachMapper.insertAttach(any(XxgkAttach.class))).thenAnswer(inv -> {
            XxgkAttach arg = inv.getArgument(0);
            arg.setId(1L);  // 模拟 useGeneratedKeys 回填
            return 1;
        });

        Long result = attachService.insertTemp(fileDto, "admin", AttachTypeEnum.APPLY_MAT.getCode(), AttachSourceEnum.APPLICANT.getCode());

        assertEquals(Long.valueOf(1L), result);

        // 验证 mapper 收到的参数
        verify(attachMapper, times(1)).insertAttach(argThat(a ->
            StorageTypeConstants.LOCAL.equals(a.getStorageType()) &&
            "/profile/upload/2026/apply.pdf".equals(a.getLocalPath()) &&
            AttachTypeEnum.APPLY_MAT.getCode().equals(a.getAttachType()) &&
            AttachSourceEnum.APPLICANT.getCode().equals(a.getAttachSource()) &&
            Integer.valueOf(1).equals(a.getUploadStatus()) &&
            Integer.valueOf(1).equals(a.getDisplayFlg()) &&
            Integer.valueOf(0).equals(a.getDownloadCount()) &&
            "pdf".equals(a.getFileExt()) &&
            "admin".equals(a.getCreateBy()) &&
            // DCS 字段必须为空
            a.getObjectKey() == null && a.getObjectId() == null && a.getBucketId() == null
        ));
    }

    @Test
    @DisplayName("insertTemp - DCS 分布式存储 D 模式")
    void testInsertTemp_DcsStorage() {
        XxgkFileDto fileDto = new XxgkFileDto();
        fileDto.setStorageType(StorageTypeConstants.DCS);
        fileDto.setObjectKey("dcs-bucket/test.pdf");
        fileDto.setObjectId("obj-001");
        fileDto.setBucketId("bucket-001");
        fileDto.setOriginalFilename("test.pdf");
        fileDto.setFileSize(20480L);
        fileDto.setFileType("application/pdf");

        when(attachMapper.insertAttach(any(XxgkAttach.class))).thenAnswer(inv -> {
            XxgkAttach arg = inv.getArgument(0);
            arg.setId(100L);
            return 1;
        });

        Long result = attachService.insertTemp(fileDto, "handler", AttachTypeEnum.ANSWER_DOC.getCode(), AttachSourceEnum.HANDLER.getCode());

        assertEquals(Long.valueOf(100L), result);

        verify(attachMapper).insertAttach(argThat(a ->
            StorageTypeConstants.DCS.equals(a.getStorageType()) &&
            "dcs-bucket/test.pdf".equals(a.getObjectKey()) &&
            "obj-001".equals(a.getObjectId()) &&
            "bucket-001".equals(a.getBucketId()) &&
            // 本地字段必须为空
            a.getLocalPath() == null
        ));
    }

    @Test
    @DisplayName("insertTemp - storageType 为空，兜底走本地")
    void testInsertTemp_DefaultLocalStorage() {
        XxgkFileDto fileDto = new XxgkFileDto();
        // storageType 不设置
        fileDto.setLocalPath("/profile/upload/2026/default.pdf");
        fileDto.setOriginalFilename("default.pdf");
        fileDto.setFileSize(512L);
        fileDto.setFileType("application/octet-stream");

        when(attachMapper.insertAttach(any(XxgkAttach.class))).thenAnswer(inv -> {
            XxgkAttach arg = inv.getArgument(0);
            arg.setId(999L);
            return 1;
        });

        Long result = attachService.insertTemp(fileDto, "sys", null, null);

        assertEquals(Long.valueOf(999L), result);

        verify(attachMapper).insertAttach(argThat(a ->
            StorageTypeConstants.LOCAL.equals(a.getStorageType()) &&  // 兜底 LOCAL
            AttachTypeEnum.APPLY_MAT.getCode().equals(a.getAttachType()) && // attachType 兜底
            AttachSourceEnum.APPLICANT.getCode().equals(a.getAttachSource()) // attachSource 兜底
        ));
    }

    /* ====================== batchPromoteTemp ====================== */

    @Test
    @DisplayName("batchPromoteTemp - attachIds 为空列表直接返回 0")
    void testBatchPromoteTemp_EmptyList() {
        int rows = attachService.batchPromoteTemp("XXGK-2026-0001", null, Collections.emptyList(), "admin");
        assertEquals(0, rows);
        verify(attachMapper, never()).batchPromoteTemp(anyString(), any(), anyList(), anyString());
    }

    @Test
    @DisplayName("batchPromoteTemp - attachIds 为 null 直接返回 0")
    void testBatchPromoteTemp_NullList() {
        int rows = attachService.batchPromoteTemp("XXGK-2026-0001", null, null, "admin");
        assertEquals(0, rows);
    }

    @Test
    @DisplayName("batchPromoteTemp - 正常转正，返回 mapper 更新行数")
    void testBatchPromoteTemp_Normal() {
        List<Long> ids = Arrays.asList(1L, 2L, 3L);
        when(attachMapper.batchPromoteTemp("XXGK-2026-0001", "ORD-001", ids, "admin")).thenReturn(2);

        int rows = attachService.batchPromoteTemp("XXGK-2026-0001", "ORD-001", ids, "admin");

        assertEquals(2, rows);
        verify(attachMapper, times(1)).batchPromoteTemp("XXGK-2026-0001", "ORD-001", ids, "admin");
    }

    /* ====================== physicalDeleteByIds ====================== */

    @Test
    @DisplayName("physicalDeleteByIds - ids 为空列表直接返回 0")
    void testPhysicalDeleteByIds_Empty() {
        int rows = attachService.physicalDeleteByIds(Collections.emptyList());
        assertEquals(0, rows);
        verify(attachMapper, never()).physicalDeleteByIds(anyList());
    }

    @Test
    @DisplayName("physicalDeleteByIds - ids 为 null 直接返回 0")
    void testPhysicalDeleteByIds_Null() {
        int rows = attachService.physicalDeleteByIds(null);
        assertEquals(0, rows);
    }

    @Test
    @DisplayName("physicalDeleteByIds - 正常删除孤儿")
    void testPhysicalDeleteByIds_Normal() {
        List<Long> ids = Arrays.asList(10L, 20L);
        when(attachMapper.physicalDeleteByIds(ids)).thenReturn(2);

        int rows = attachService.physicalDeleteByIds(ids);

        assertEquals(2, rows);
        verify(attachMapper, times(1)).physicalDeleteByIds(ids);
    }

    /* ====================== CRUD ====================== */

    @Test
    @DisplayName("insertAttach - 直接委托 mapper")
    void testInsertAttach() {
        XxgkAttach attach = createLocalAttach(1L, "XXGK-2026-0001");
        when(attachMapper.insertAttach(attach)).thenReturn(1);

        int result = attachService.insertAttach(attach);
        assertEquals(1, result);
        verify(attachMapper, times(1)).insertAttach(attach);
    }

    @Test
    @DisplayName("updateAttach - 直接委托 mapper")
    void testUpdateAttach() {
        XxgkAttach attach = createLocalAttach(1L, "XXGK-2026-0001");
        when(attachMapper.updateAttach(attach)).thenReturn(1);

        int result = attachService.updateAttach(attach);
        assertEquals(1, result);
    }

    @Test
    @DisplayName("selectAttachById - 存在")
    void testSelectAttachById_Exists() {
        XxgkAttach attach = createLocalAttach(1L, "XXGK-2026-0001");
        when(attachMapper.selectAttachById(1L)).thenReturn(attach);

        XxgkAttach result = attachService.selectAttachById(1L);
        assertNotNull(result);
        assertEquals(Long.valueOf(1L), result.getId());
        assertEquals("test.pdf", result.getFileName());
    }

    @Test
    @DisplayName("selectAttachById - 不存在")
    void testSelectAttachById_NotExists() {
        when(attachMapper.selectAttachById(999L)).thenReturn(null);

        XxgkAttach result = attachService.selectAttachById(999L);
        assertNull(result);
    }

    @Test
    @DisplayName("selectAttachList - 有数据")
    void testSelectAttachList_WithData() {
        List<XxgkAttach> list = Arrays.asList(createLocalAttach(1L, "XXGK-001"), createDcsAttach(2L));
        when(attachMapper.selectAttachList(any(XxgkAttach.class))).thenReturn(list);

        XxgkAttach query = new XxgkAttach();
        query.setApplyNo("XXGK-001");
        List<XxgkAttach> result = attachService.selectAttachList(query);

        assertEquals(2, result.size());
    }

    @Test
    @DisplayName("selectAttachList - 空列表")
    void testSelectAttachList_Empty() {
        when(attachMapper.selectAttachList(any())).thenReturn(Collections.emptyList());

        List<XxgkAttach> result = attachService.selectAttachList(new XxgkAttach());
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("selectAttachByApplyNo - 自动设置 displayFlg=1")
    void testSelectAttachByApplyNo() {
        List<XxgkAttach> list = Collections.singletonList(createLocalAttach(1L, "XXGK-001"));
        when(attachMapper.selectAttachList(any(XxgkAttach.class))).thenAnswer(inv -> {
            XxgkAttach arg = inv.getArgument(0);
            // 验证 Service 层自动设置了 displayFlg=1
            assertEquals(Integer.valueOf(1), arg.getDisplayFlg());
            assertEquals("XXGK-001", arg.getApplyNo());
            return list;
        });

        List<XxgkAttach> result = attachService.selectAttachByApplyNo("XXGK-001");
        assertEquals(1, result.size());
    }

    @Test
    @DisplayName("selectAttachByOrderNo - 自动设置 orderNo 查询条件")
    void testSelectAttachByOrderNo() {
        List<XxgkAttach> list = Collections.singletonList(createLocalAttach(1L, "XXGK-001"));
        when(attachMapper.selectAttachList(any(XxgkAttach.class))).thenAnswer(inv -> {
            XxgkAttach arg = inv.getArgument(0);
            assertEquals("ORD-001", arg.getOrderNo());
            return list;
        });

        List<XxgkAttach> result = attachService.selectAttachByOrderNo("ORD-001");
        assertEquals(1, result.size());
    }

    @Test
    @DisplayName("deleteAttachById - 单条逻辑删除")
    void testDeleteAttachById() {
        when(attachMapper.deleteAttachById(1L, "admin")).thenReturn(1);

        int rows = attachService.deleteAttachById(1L, "admin");
        assertEquals(1, rows);
        verify(attachMapper).deleteAttachById(1L, "admin");
    }

    @Test
    @DisplayName("deleteAttachByIds - 批量逻辑删除")
    void testDeleteAttachByIds() {
        Long[] ids = {1L, 2L, 3L};
        when(attachMapper.deleteAttachByIds(ids, "admin")).thenReturn(3);

        int rows = attachService.deleteAttachByIds(ids, "admin");
        assertEquals(3, rows);
    }

    @Test
    @DisplayName("updateDownloadCount - 调用 mapper")
    void testUpdateDownloadCount() {
        when(attachMapper.updateDownloadCount(1L)).thenReturn(1);

        int rows = attachService.updateDownloadCount(1L);
        assertEquals(1, rows);
        verify(attachMapper).updateDownloadCount(1L);
    }

    @Test
    @DisplayName("updatePreviewUrl - 调用 mapper")
    void testUpdatePreviewUrl() {
        when(attachMapper.updatePreviewUrl(1L, "/preview/test.pdf")).thenReturn(1);

        int rows = attachService.updatePreviewUrl(1L, "/preview/test.pdf");
        assertEquals(1, rows);
    }

    @Test
    @DisplayName("updatePageCount - 调用 mapper")
    void testUpdatePageCount() {
        when(attachMapper.updatePageCount(1L, 10)).thenReturn(1);

        int rows = attachService.updatePageCount(1L, 10);
        assertEquals(1, rows);
    }
}
