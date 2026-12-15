package com.samr.xxgk.service;

import java.util.List;
import com.samr.xxgk.domain.XxgkAuditOperLog;

public interface IXxgkAuditOperLogService
{
    public void insertAuditOperLog(XxgkAuditOperLog auditOperLog);

    public List<XxgkAuditOperLog> selectByApplyNo(String applyNo);

    public List<XxgkAuditOperLog> selectByOrderNo(String orderNo);

    public List<XxgkAuditOperLog> selectVisibleLogs(String applyNo, String operatorRole);

    /**
     * 查询审计操作日志列表
     */
    public List<XxgkAuditOperLog> selectAuditOperLogList(XxgkAuditOperLog auditOperLog);

    /**
     * 查询审计操作日志详细
     */
    public XxgkAuditOperLog selectAuditOperLogById(Long id);

    /**
     * 批量删除审计操作日志
     *
     * @param ids 审计日志ID数组
     * @param updateBy 更新者
     * @return 结果
     */
    public int deleteAuditOperLogByIds(Long[] ids, String updateBy);
}