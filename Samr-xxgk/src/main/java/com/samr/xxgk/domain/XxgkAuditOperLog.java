package com.samr.xxgk.domain;

import java.io.Serializable;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;

public class XxgkAuditOperLog implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String applyNo;
    private String orderNo;
    /** 办理单主键ID（审计关联键：办理单级操作记录；改号等变更后 orderNo 仅作操作时点快照，追溯靠本字段） */
    private Long procOrderId;
    private String auditType;
    private String operationSummary;
    private String diffDetail;
    private String operatorId;
    private String operatorName;
    private String operatorRole;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date operateAt;
    private String operateIp;
    private Integer displayFlg;
    private String visibilityScope;
    private String remark;
    private Integer deletedFlg;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date deletedAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    /** 关键字查询（非表字段）：模糊匹配操作摘要/申请单号/操作人/办理单号，20261122 查询区合并筛选项新增 */
    private String keyword;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getApplyNo() {
        return applyNo;
    }

    public void setApplyNo(String applyNo) {
        this.applyNo = applyNo;
    }

    public String getOrderNo() {
        return orderNo;
    }

    public void setOrderNo(String orderNo) {
        this.orderNo = orderNo;
    }

    public Long getProcOrderId() {
        return procOrderId;
    }

    public void setProcOrderId(Long procOrderId) {
        this.procOrderId = procOrderId;
    }

    public String getAuditType() {
        return auditType;
    }

    public void setAuditType(String auditType) {
        this.auditType = auditType;
    }

    public String getOperationSummary() {
        return operationSummary;
    }

    public void setOperationSummary(String operationSummary) {
        this.operationSummary = operationSummary;
    }

    public String getDiffDetail() {
        return diffDetail;
    }

    public void setDiffDetail(String diffDetail) {
        this.diffDetail = diffDetail;
    }

    public String getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(String operatorId) {
        this.operatorId = operatorId;
    }

    public String getOperatorName() {
        return operatorName;
    }

    public void setOperatorName(String operatorName) {
        this.operatorName = operatorName;
    }

    public String getOperatorRole() {
        return operatorRole;
    }

    public void setOperatorRole(String operatorRole) {
        this.operatorRole = operatorRole;
    }

    public Date getOperateAt() {
        return operateAt;
    }

    public void setOperateAt(Date operateAt) {
        this.operateAt = operateAt;
    }

    public String getOperateIp() {
        return operateIp;
    }

    public void setOperateIp(String operateIp) {
        this.operateIp = operateIp;
    }

    public Integer getDisplayFlg() {
        return displayFlg;
    }

    public void setDisplayFlg(Integer displayFlg) {
        this.displayFlg = displayFlg;
    }

    public String getVisibilityScope() {
        return visibilityScope;
    }

    public void setVisibilityScope(String visibilityScope) {
        this.visibilityScope = visibilityScope;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Integer getDeletedFlg() {
        return deletedFlg;
    }

    public void setDeletedFlg(Integer deletedFlg) {
        this.deletedFlg = deletedFlg;
    }

    public Date getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(Date deletedAt) {
        this.deletedAt = deletedAt;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }
}