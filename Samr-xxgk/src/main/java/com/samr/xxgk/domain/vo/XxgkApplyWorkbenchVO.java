package com.samr.xxgk.domain.vo;

import com.samr.xxgk.domain.XxgkApply;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 内网工作台台账 VO（对应视图 V_XXGK_WORKBENCH 派生列）
 * 继承 XxgkApply 真实字段，额外包含：
 *   - APPLICANT_NAME 申请人名称
 *   - INNER_STATUS  内网展示状态（16值字典 inner_status，含EXPIRED/ABOUT_EXPIRE/子状态）
 *   - 聚合信息：PROC_ORDER_COUNT / PROC_PRIORITY_AGG / REMAIN_DAYS / IS_EXPIRED / ABOUT_EXPIRE
 *   - 工作台按钮位 canFormalReview/canTransferOa/canStartSupp/canAddProcOrder/canEditApply
 *     统一在本 VO 通过 getter 计算（继承自 XxgkApply 的真实字段），前端只读值；
 *     视图不再派生 can*（coding.md 规则：can* 在 VO 层计算，不在 SQL 视图 / 前端写判断）
 *
 * 注意：这些字段在 XXGK_APPLY 真实表中不存在，仅通过 Mapper 查视图时填充
 *
 * @author samr
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class XxgkApplyWorkbenchVO extends XxgkApply
{
    private static final long serialVersionUID = 1L;

    // ===== 搜索关键字（模糊搜索：申请编号 OR 申请人名称） =====
    /** 万能关键字：同时匹配 APPLY_NO 和 APPLICANT_NAME（list + stat 共享） */
    private String keyword;

    // ===== 申请人 & 状态展示 =====
    /** 申请人名称（视图拼接：自然人=姓名，法人=企业名称） */
    private String applicantName;
    /** 内网展示状态（字典 inner_status 16值） */
    private String innerStatus;

    // ===== 聚合信息 =====
    /** 办理单数量（该申请下办理单总条数） */
    private Integer procOrderCount;
    /** 聚合后的最坏优先级（9=紧急/1=普通，展示用） */
    private String procPriorityAgg;
    /** 剩余天数：距DEADLINE_AT的天数（负数超期，null未设截止日） */
    private Integer remainDays;

    // ===== 关键时间节点聚合（来自办理单） =====
    /** 最早OA开始时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date firstStartOaAt;
    /** 最晚办结时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date latestFinishedAt;
    /** 最早截止时间 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date earliestDeadline;
    /** 最晚答复时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date latestAnswerAt;
    /** 最晚撤销时间（来自办理单 REVOKE_AT 聚合 MAX） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date latestRevokeAt;

    // ===== 工作台按钮位：VO getter 计算（口径单一，列表/详情共用，前端只读值）=====
    // 说明：不声明字段、不加 @Data 生成的 setter，仅靠 getter 被 Jackson 序列化为 canXxx 属性。
    //       MyBatis resultMap 不映射这些列（视图也不再派生），避免口径双写漂移。

    /** 形式审查：APPLY_STATUS=SUBMITTED 时可审核 */
    public Integer getCanFormalReview()
    {
        return "SUBMITTED".equals(getApplyStatus()) ? 1 : 0;
    }

    /** 分拨司局：APPLY_STATUS=ACCEPTED 时可分拨 */
    public Integer getCanOaTransfer()
    {
        return "ACCEPTED".equals(getApplyStatus()) ? 1 : 0;
    }

    /** F-04-047 受理后分拨前发起补正：APPLY_STATUS=ACCEPTED 且申请单无补正记录（SUPP_STATUS 为空），D4 全局一次守卫 */
    public Integer getCanStartSupp()
    {
        return ("ACCEPTED".equals(getApplyStatus()) && getSuppStatus() == null) ? 1 : 0;
    }

    /** 追加办理单：APPLY_STATUS∈{ACCEPTED,PROCESSING} 且申请单级补正未进行中（非 WAIT_SUPP），与 XxgkProcOrderServiceImpl 守卫一致 */
    public Integer getCanAddProcOrder()
    {
        String s = getApplyStatus();
        boolean allow = ("ACCEPTED".equals(s) || "PROCESSING".equals(s))
                && !"WAIT_SUPP".equals(getSuppStatus());
        return allow ? 1 : 0;
    }

    /** 去修改申请内容：APPLY_STATUS=INPUT（录入中）时可改 */
    public Integer getCanEditApply()
    {
        return "INPUT".equals(getApplyStatus()) ? 1 : 0;
    }
}
