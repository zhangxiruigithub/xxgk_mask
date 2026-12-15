package com.samr.xxgk.service.impl;

import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import com.samr.xxgk.domain.XxgkAuditOperLog;
import com.samr.xxgk.mapper.XxgkAuditOperLogMapper;
import com.samr.xxgk.service.IXxgkAuditOperLogService;

@Service
public class XxgkAuditOperLogServiceImpl implements IXxgkAuditOperLogService
{
    private static final Logger log = LoggerFactory.getLogger(XxgkAuditOperLogServiceImpl.class);

    @Autowired
    private XxgkAuditOperLogMapper auditOperLogMapper;

    @Async
    @Override
    public void insertAuditOperLog(XxgkAuditOperLog auditOperLog)
    {
        try
        {
            auditOperLogMapper.insertAuditOperLog(auditOperLog);
        }
        catch (Exception e)
        {
            log.error("记录审计日志异常: {}", e.getMessage(), e);
        }
    }

    @Override
    public List<XxgkAuditOperLog> selectByApplyNo(String applyNo)
    {
        return auditOperLogMapper.selectByApplyNo(applyNo);
    }

    @Override
    public List<XxgkAuditOperLog> selectByOrderNo(String orderNo)
    {
        return auditOperLogMapper.selectByOrderNo(orderNo);
    }

    @Override
    public List<XxgkAuditOperLog> selectVisibleLogs(String applyNo, String operatorRole)
    {
        List<XxgkAuditOperLog> allLogs = auditOperLogMapper.selectByApplyNoAndDisplay(applyNo, 1);
        if ("APPLICANT".equals(operatorRole))
        {
            return allLogs.stream()
                    .filter(l -> "ALL".equals(l.getVisibilityScope()) || "APPLICANT".equals(l.getVisibilityScope()))
                    .collect(Collectors.toList());
        }
        return allLogs;
    }

    @Override
    public List<XxgkAuditOperLog> selectAuditOperLogList(XxgkAuditOperLog auditOperLog)
    {
        return auditOperLogMapper.selectAuditOperLogList(auditOperLog);
    }

    @Override
    public XxgkAuditOperLog selectAuditOperLogById(Long id)
    {
        return auditOperLogMapper.selectAuditOperLogById(id);
    }

    @Override
    public int deleteAuditOperLogByIds(Long[] ids, String updateBy)
    {
        return auditOperLogMapper.deleteAuditOperLogByIds(ids, updateBy);
    }
}