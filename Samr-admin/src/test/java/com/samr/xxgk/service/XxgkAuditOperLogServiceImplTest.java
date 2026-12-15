package com.samr.xxgk.service;

import com.samr.xxgk.domain.XxgkAuditOperLog;
import com.samr.xxgk.mapper.XxgkAuditOperLogMapper;
import com.samr.xxgk.service.impl.XxgkAuditOperLogServiceImpl;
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
import static org.mockito.Mockito.*;

/**
 * ============================================================================
 * XxgkAuditOperLogServiceImpl 单元测试
 * ============================================================================
 * 对应源码：Samr-xxgk/src/main/java/com/samr/xxgk/service/impl/XxgkAuditOperLogServiceImpl.java
 * Mapper 依赖：XxgkAuditOperLogMapper
 * 核心业务：审计操作日志 CRUD + insertAuditOperLog 吞掉异常(保证主流程不被日志写入打断)
 *           + selectVisibleLogs 按 operatorRole 过滤可见范围(APPLICANT 只看 ALL/APPLICANT 范围)
 * ============================================================================
 */
@ExtendWith(MockitoExtension.class)
class XxgkAuditOperLogServiceImplTest {

    @Mock
    private XxgkAuditOperLogMapper auditMapper;

    @InjectMocks
    private XxgkAuditOperLogServiceImpl auditService;

    private XxgkAuditOperLog createLog(Long id, String applyNo, String visibilityScope, String operatorRole) {
        XxgkAuditOperLog l = new XxgkAuditOperLog();
        l.setId(id);
        l.setApplyNo(applyNo);
        l.setOrderNo("ORD-001");
        l.setAuditType("ANSWER");
        l.setOperationSummary("答复政府信息公开申请");
        l.setOperatorRole(operatorRole);
        l.setVisibilityScope(visibilityScope);
        l.setDisplayFlg(1);
        l.setDeletedFlg(0);
        return l;
    }

    /* ====================== insertAuditOperLog ====================== */

    @Test
    @DisplayName("insertAuditOperLog - 正常写入调用 mapper")
    void testInsertAuditOperLog_Normal() {
        XxgkAuditOperLog log = createLog(1L, "XXGK-2026-0001", "ALL", "HANDLER");
        when(auditMapper.insertAuditOperLog(log)).thenReturn(1);

        assertDoesNotThrow(() -> auditService.insertAuditOperLog(log));
        verify(auditMapper, times(1)).insertAuditOperLog(log);
    }

    @Test
    @DisplayName("insertAuditOperLog - mapper 抛异常被 Service 吞掉，不向调用方传播")
    void testInsertAuditOperLog_MapperErrorSwallowed() {
        XxgkAuditOperLog log = createLog(1L, "XXGK-2026-0001", "ALL", "HANDLER");
        doThrow(new RuntimeException("DB connection lost")).when(auditMapper).insertAuditOperLog(log);

        // Service 的 try-catch 应该吞掉异常，不向调用方抛
        assertDoesNotThrow(() -> auditService.insertAuditOperLog(log));
        verify(auditMapper).insertAuditOperLog(log);
    }

    /* ====================== 查询 ====================== */

    @Test
    @DisplayName("selectByApplyNo - 委托 mapper 返回多条")
    void testSelectByApplyNo() {
        List<XxgkAuditOperLog> list = Arrays.asList(
                createLog(1L, "XXGK-001", "ALL", "HANDLER"),
                createLog(2L, "XXGK-001", "APPLICANT", "HANDLER")
        );
        when(auditMapper.selectByApplyNo("XXGK-001")).thenReturn(list);

        List<XxgkAuditOperLog> result = auditService.selectByApplyNo("XXGK-001");
        assertEquals(2, result.size());
        verify(auditMapper).selectByApplyNo("XXGK-001");
    }

    @Test
    @DisplayName("selectByOrderNo - 委托 mapper")
    void testSelectByOrderNo() {
        List<XxgkAuditOperLog> list = Collections.singletonList(createLog(1L, "XXGK-001", "ALL", "HANDLER"));
        when(auditMapper.selectByOrderNo("ORD-001")).thenReturn(list);

        List<XxgkAuditOperLog> result = auditService.selectByOrderNo("ORD-001");
        assertEquals(1, result.size());
    }

    @Test
    @DisplayName("selectAuditOperLogList - 委托 mapper")
    void testSelectAuditOperLogList() {
        XxgkAuditOperLog query = new XxgkAuditOperLog();
        List<XxgkAuditOperLog> list = Collections.singletonList(createLog(1L, "XXGK-001", "ALL", "HANDLER"));
        when(auditMapper.selectAuditOperLogList(query)).thenReturn(list);

        List<XxgkAuditOperLog> result = auditService.selectAuditOperLogList(query);
        assertEquals(1, result.size());
    }

    @Test
    @DisplayName("selectAuditOperLogById - 存在返回记录")
    void testSelectById_Exists() {
        XxgkAuditOperLog log = createLog(1L, "XXGK-001", "ALL", "HANDLER");
        when(auditMapper.selectAuditOperLogById(1L)).thenReturn(log);

        XxgkAuditOperLog result = auditService.selectAuditOperLogById(1L);
        assertNotNull(result);
        assertEquals(Long.valueOf(1L), result.getId());
    }

    @Test
    @DisplayName("selectAuditOperLogById - 不存在返回 null")
    void testSelectById_NotExists() {
        when(auditMapper.selectAuditOperLogById(999L)).thenReturn(null);

        XxgkAuditOperLog result = auditService.selectAuditOperLogById(999L);
        assertNull(result);
    }

    /* ====================== delete ====================== */

    @Test
    @DisplayName("deleteAuditOperLogByIds - 批量逻辑删除")
    void testDeleteByIds() {
        Long[] ids = {1L, 2L};
        when(auditMapper.deleteAuditOperLogByIds(ids, "admin")).thenReturn(2);

        int rows = auditService.deleteAuditOperLogByIds(ids, "admin");
        assertEquals(2, rows);
        verify(auditMapper).deleteAuditOperLogByIds(ids, "admin");
    }

    /* ====================== selectVisibleLogs 核心逻辑 ====================== */

    @Test
    @DisplayName("selectVisibleLogs - APPLICANT 角色：返回可见范围为 ALL 或 APPLICANT 的日志")
    void testSelectVisibleLogs_ApplicantRole_Filtered() {
        XxgkAuditOperLog logAll = createLog(1L, "XXGK-001", "ALL", "HANDLER");
        XxgkAuditOperLog logApplicant = createLog(2L, "XXGK-001", "APPLICANT", "HANDLER");
        XxgkAuditOperLog logHandlerOnly = createLog(3L, "XXGK-001", "HANDLER", "HANDLER");
        XxgkAuditOperLog logOther = createLog(4L, "XXGK-001", "OTHER", "HANDLER");

        when(auditMapper.selectByApplyNoAndDisplay("XXGK-001", 1))
                .thenReturn(Arrays.asList(logAll, logApplicant, logHandlerOnly, logOther));

        List<XxgkAuditOperLog> result = auditService.selectVisibleLogs("XXGK-001", "APPLICANT");

        assertEquals(2, result.size());
        assertTrue(result.contains(logAll));
        assertTrue(result.contains(logApplicant));
        assertFalse(result.contains(logHandlerOnly));
        assertFalse(result.contains(logOther));
    }

    @Test
    @DisplayName("selectVisibleLogs - 非 APPLICANT 角色（如 HANDLER/ADMIN）：返回全部")
    void testSelectVisibleLogs_NonApplicantRole_All() {
        XxgkAuditOperLog logAll = createLog(1L, "XXGK-001", "ALL", "HANDLER");
        XxgkAuditOperLog logApplicant = createLog(2L, "XXGK-001", "APPLICANT", "HANDLER");
        XxgkAuditOperLog logHandlerOnly = createLog(3L, "XXGK-001", "HANDLER", "HANDLER");

        when(auditMapper.selectByApplyNoAndDisplay("XXGK-001", 1))
                .thenReturn(Arrays.asList(logAll, logApplicant, logHandlerOnly));

        // HANDLER 角色
        List<XxgkAuditOperLog> result = auditService.selectVisibleLogs("XXGK-001", "HANDLER");
        assertEquals(3, result.size());

        // ADMIN 角色（不是 APPLICANT）
        List<XxgkAuditOperLog> resultAdmin = auditService.selectVisibleLogs("XXGK-001", "ADMIN");
        assertEquals(3, resultAdmin.size());
    }

    @Test
    @DisplayName("selectVisibleLogs - mapper 返回空列表，APPLICANT 角色仍返回空（不报错）")
    void testSelectVisibleLogs_EmptyFromMapper() {
        when(auditMapper.selectByApplyNoAndDisplay("XXGK-001", 1)).thenReturn(Collections.emptyList());

        List<XxgkAuditOperLog> result = auditService.selectVisibleLogs("XXGK-001", "APPLICANT");
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("selectVisibleLogs - APPLICANT 角色，全部日志都不可见时返回空列表")
    void testSelectVisibleLogs_ApplicantAllHidden() {
        XxgkAuditOperLog logHandler = createLog(1L, "XXGK-001", "HANDLER", "HANDLER");
        XxgkAuditOperLog logOther = createLog(2L, "XXGK-001", "OTHER", "HANDLER");

        when(auditMapper.selectByApplyNoAndDisplay("XXGK-001", 1))
                .thenReturn(Arrays.asList(logHandler, logOther));

        List<XxgkAuditOperLog> result = auditService.selectVisibleLogs("XXGK-001", "APPLICANT");
        assertTrue(result.isEmpty());
    }
}
