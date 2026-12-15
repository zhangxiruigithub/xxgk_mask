package com.samr.xxgk.domain.vo;

import com.samr.xxgk.domain.XxgkApply;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 外网用户-我的申请 VO（对应视图 V_XXGK_APPLY_USER 派生列）
 * 继承 XxgkApply 真实字段，额外包含：
 *   - APPLICANT_NAME 申请人姓名（视图冗余拼接字段）
 *   - OUTER_STATUS    外网展示状态（7值字典 outer_status）
 *   - 5个外网按钮位 canEdit/canSubmit/canDelete/canUploadSupp/canRevoke：在本 VO 通过 getter
 *     计算（继承真实字段），视图不再派生 can*，前端只读值
 *
 * 注意：这些字段在 XXGK_APPLY 真实表中不存在，仅通过 Mapper 查视图时填充
 *
 * @author samr
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class XxgkApplyUserVO extends XxgkApply
{
    private static final long serialVersionUID = 1L;

    /** 申请人名称（视图拼接：自然人=姓名，法人=企业名称） */
    private String applicantName;

    /** 外网展示状态（字典 outer_status 7值） */
    private String outerStatus;

    private String keyword;

    // ===== 外网按钮位：VO getter 计算（口径照搬原视图 V_XXGK_APPLY_USER 的 CASE WHEN，列表/详情共用）=====
    // 不声明字段：MyBatis resultMap 已移除 can* 映射，视图也不再派生这些列，避免双写漂移。

    /** 可修改：APPLY_STATUS∈{DRAFT, NEED_MODIFY} */
    public Integer getCanEdit()
    {
        return isDraftOrNeedModify() ? 1 : 0;
    }

    /** 可提交/重新提交：APPLY_STATUS∈{DRAFT, NEED_MODIFY} */
    public Integer getCanSubmit()
    {
        return isDraftOrNeedModify() ? 1 : 0;
    }

    /** 可删除：APPLY_STATUS∈{DRAFT, NEED_MODIFY} */
    public Integer getCanDelete()
    {
        return isDraftOrNeedModify() ? 1 : 0;
    }

    /** 可上传补正材料：APPLY_STATUS∈{ACCEPTED, PROCESSING} 且 SUPP_STATUS=WAIT_SUPP（F-04-047 含受理后分拨前） */
    public Integer getCanUploadSupp()
    {
        String s = getApplyStatus();
        return (("ACCEPTED".equals(s) || "PROCESSING".equals(s)) && "WAIT_SUPP".equals(getSuppStatus())) ? 1 : 0;
    }

    /** 可撤销申请：SUBMITTED 直接可撤；或受理后（ACCEPTED/TRANSFERRED/PROCESSING）协商撤销 NEGO_REVOKE */
    public Integer getCanRevoke()
    {
        String s = getApplyStatus();
        boolean allow = "SUBMITTED".equals(s)
                || (("ACCEPTED".equals(s) || "TRANSFERRED".equals(s) || "PROCESSING".equals(s))
                    && "NEGO_REVOKE".equals(getRevokedStatus()));
        return allow ? 1 : 0;
    }

    private boolean isDraftOrNeedModify()
    {
        String s = getApplyStatus();
        return "DRAFT".equals(s) || "NEED_MODIFY".equals(s);
    }
}
