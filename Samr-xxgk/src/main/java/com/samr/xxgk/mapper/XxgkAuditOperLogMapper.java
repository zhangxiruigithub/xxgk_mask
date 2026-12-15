package com.samr.xxgk.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.samr.xxgk.domain.XxgkAuditOperLog;

public interface XxgkAuditOperLogMapper
{
    public int insertAuditOperLog(XxgkAuditOperLog auditOperLog);

    public List<XxgkAuditOperLog> selectByApplyNo(String applyNo);

    public List<XxgkAuditOperLog> selectByOrderNo(String orderNo);

    public List<XxgkAuditOperLog> selectByApplyNoAndDisplay(String applyNo, Integer displayFlg);

    /**
     * 查询审计操作日志列表
     */
    public List<XxgkAuditOperLog> selectAuditOperLogList(XxgkAuditOperLog auditOperLog);

    /**
     * 查询审计操作日志详细
     */
    public XxgkAuditOperLog selectAuditOperLogById(Long id);

    /**
     * 批量删除审计操作日志（逻辑删除）
     *
     * @param ids 审计日志ID数组
     * @param updateBy 更新者
     * @return 结果
     */
    public int deleteAuditOperLogByIds(@Param("ids") Long[] ids, @Param("updateBy") String updateBy);

    /**
     * 根据ID查询审计操作日志（包含已逻辑删除的记录）
     * 用于验证逻辑删除生效：deletedFlg=1, deletedAt不为空
     *
     * @param id 审计日志ID
     * @return 审计操作日志（含已删除）
     */
    public XxgkAuditOperLog selectAuditOperLogByIdIncludeDeleted(Long id);
}