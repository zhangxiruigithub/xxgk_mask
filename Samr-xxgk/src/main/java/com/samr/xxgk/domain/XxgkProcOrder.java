package com.samr.xxgk.domain;

import java.util.Date;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import com.samr.common.annotation.Excel;
import com.samr.common.core.domain.BaseEntity;

/**
 * 政府信息公开办理单对象 xxgk_proc_order
 * 
 * @author samr
 * @date 2023-10-27
 */
@Data
public class XxgkProcOrder extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 办理单自增主键 */
    private Long id;

    /** 关联申请受理单号 */
    @Excel(name = "申请受理单号")
    private String applyNo;

    /** 办理单号，内部流转唯一标识 */
    @Excel(name = "办理单号")
    private String orderNo;

    /** 办理年份 */
    @Excel(name = "办理年份")
    private Integer orderYear;

    /** 办理年流水号 */
    @Excel(name = "办理年流水号")
    private Integer orderSeq;

    /** 是否结转：0-否 1-是 */
    @Excel(name = "是否结转", readConverterExp = "0=否,1=是")
    private Integer isCarryOver;

    /** 结转来源年份 */
    @Excel(name = "结转来源年份")
    private Integer carryFromYear;

    /** 处理优先级：9-紧急 1-普通 */
    @Excel(name = "处理优先级", readConverterExp = "9=紧急,1=普通")
    private String procPriority;

    /** 分配至司局的时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "分配时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date assignAt;

    /** 分配的承办司局 */
    @Excel(name = "承办司局")
    private String assignDept;

    /** 司局办件人 */
    @Excel(name = "司局办件人")
    private String assignDeptHandler;

    /** OA开始时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "OA开始时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date startOaAt;

    /** 预计办结时间 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "预计办结时间", width = 30, dateFormat = "yyyy-MM-dd")
    private Date deadlineAt;

    /** 实际办结时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "实际办结时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date finishedAt;

    /** 办理状态：PROCESSING-处理中 ANSWERED-已答复 REVOKED-已撤销 FINISHED-已完成 */
    @Excel(name = "办理状态")
    private String procStatus;

    /** 综合状态：由主状态+子状态派生，优先级：撤销>补正>征询>主状态。用于前端展示和综合判断 */
    @Excel(name = "综合状态")
    private String overallStatus;

    /** 时钟状态（预留） */
    @Excel(name = "时钟状态")
    private String clockStatus;

    /** 停钟原因（预留） */
    @Excel(name = "停钟原因")
    private String clockStopReason;

    /** 是否补正：0-否 1-是 */
    @Excel(name = "是否补正", readConverterExp = "0=否,1=是")
    private Integer suppFlag;

    /** 补正状态：WAIT_SUPP-待补正 SUPP_COMPLETED-已补正 SUPP_OVERDUE-已超期 */
    @Excel(name = "补正状态")
    private String suppStatus;

    /** 补正通知生效时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "补正通知生效时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date suppNoticeAt;

    /** 管理员「已通知申请人」时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "通知申请人时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date suppNotifyAt;

    /** 补正材料提交截止日 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "补正提交截止日", width = 30, dateFormat = "yyyy-MM-dd")
    private Date suppSubmitDeadline;

    /** 管理员「收到材料」时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "收到材料时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date suppReceiveAt;

    /** 是否征询：0-否 1-是 */
    @Excel(name = "是否征询", readConverterExp = "0=否,1=是")
    private Integer consultFlag;

    /** 征询状态：CONSULTING-征询中 CONSULT_REPLIED-收到答复 CONSULT_OVERDUE-征询逾期 */
    @Excel(name = "征询状态")
    private String consultStatus;

    /** 征询函上传时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "征询函上传时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date consultStartAt;

    /** 征询截止日 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "征询截止日", width = 30, dateFormat = "yyyy-MM-dd")
    private Date consultDeadline;

    /** 第三方回复时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "第三方回复时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date consultReplyAt;

    /** 是否延期：0-否 1-是 */
    @Excel(name = "是否延期", readConverterExp = "0=否,1=是")
    private Integer extendFlag;

    /** 延期状态 */
    @Excel(name = "延期状态")
    private String extendStatus;

    /** 延期天数 */
    @Excel(name = "延期天数")
    private Integer extendDays;

    /** 延期告知书上传时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "延期告知书上传时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date extendNoticeAt;

    /** 延期届满日 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "延期届满日", width = 30, dateFormat = "yyyy-MM-dd")
    private Date extendEndAt;

    /** 撤销标记：0-否 1-是 */
    @Excel(name = "撤销标记", readConverterExp = "0=否,1=是")
    private Integer revokeFlag;

    /** 撤销状态：NEGO_REVOKE-协商撤销 REVOKED-已撤销 */
    @Excel(name = "撤销状态")
    private String revokeStatus;

    /** 司局发起撤销时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "发起撤销时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date revokeApplyAt;

    /** 用户确认撤销时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "确认撤销时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date revokeConfirmAt;

    /** 撤销原因 */
    @Excel(name = "撤销原因")
    private String revokeReason;

    /** 撤销完成时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "撤销完成时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date revokeAt;

    /** 是否答复：0-否 1-是 */
    @Excel(name = "是否答复", readConverterExp = "0=否,1=是")
    private Integer answerFlag;

    /** 答复时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "答复时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date answerAt;

    /** 答复信息摘要 */
    @Excel(name = "答复信息摘要")
    private String answerInfo;

    // updated by zhangxl on 20261030 答复子分类字典值唯一化：补 dictType，导出直接走字典翻译
    /** 答复分类 */
    @Excel(name = "答复分类", dictType = "answer_category")
    private String answerCategory;

    /** 答复子分类 */
    @Excel(name = "答复子分类", dictType = "answer_sub_category")
    private String answerSubCategory;

    /** 答复书PDF存储路径 */
    @Excel(name = "答复书路径")
    private String answerFilePath;

    /** 答复书页数 */
    @Excel(name = "答复书页数")
    private Integer answerPageCount;

    /**
     * 邮寄单号（办结时答复获取方式=MAIL 填写，每个办理单独立）
     * 业务含义：办件员将答复书邮寄给申请人时的挂号信/快递单号
     */
    private String mailNo;

    /** OA工单号 */
    @Excel(name = "OA工单号")
    private String oaTaskId;

    /** 是否有缴费记录：0-否 1-是 */
    @Excel(name = "是否有缴费", readConverterExp = "0=否,1=是")
    private Integer hasPayment;

    /** 是否有复议记录：0-否 1-是 */
    @Excel(name = "是否有复议", readConverterExp = "0=否,1=是")
    private Integer hasReview;

    /** 是否有诉讼记录：0-否 1-是 */
    @Excel(name = "是否有诉讼", readConverterExp = "0=否,1=是")
    private Integer hasLitigation;

    /** 预留业务字段1 */
    private String bizColumn1;

    /** 预留业务字段2 */
    private String bizColumn2;

    /** 预留业务字段3 */
    private String bizColumn3;

    /** 预留业务字段4 */
    private String bizColumn4;

    /** 预留业务字段5 */
    private String bizColumn5;

    /** 预留业务字段6 */
    private String bizColumn6;

    /** 预留业务字段7 */
    private String bizColumn7;

    /** 预留业务字段8 */
    private String bizColumn8;

    /** 逻辑删除：0-未删 1-已删 */
    private Integer deletedFlg;

    /** 删除时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date deletedAt;

    /** 办理单关联的OA文书附件列表（非持久化，工作台详情聚合查询时填充） */
    private List<XxgkAttach> oaDocs;

    /** 办理单关联的操作日志列表（非持久化，工作台详情聚合查询时填充，按操作时间倒序） */
    private List<XxgkBizOper> opLogs;

    /**
     * OA文书号（动态拼接，不持久化）
     * 格式：公开办字【order_year】order_no 申请单
     * 如：公开办字【2026】BL-2026-0001 申请单
     *
     * 说明：完全依赖 order_year 和 order_no 计算
     *       如与OA系统对不上，修改 order_no 即可，OA文书号自动跟着变
     */
    public String getOaDocNo()
    {
        if (orderYear != null && orderNo != null && !orderNo.isEmpty())
        {
            return "公开办字〔" + orderYear + "〕" + orderSeq + "号申请单";
        }
        return null;
    }

    /** 关键字搜索（前端传入，模糊匹配申请单号/办理单号/办理司局，任一命中即保留；20261122 查询区合并为单关键字框） */
    private String keywords;

    /** 申请人名称（SQL 子查询关联 XXGK_APPLY 计算得出，非本表字段；自然人取 NATURE_NAME，法人取 ENT_NAME） */
    private String applicant;

    /** 导出范围主键集合（前端勾选行时传入，非本表字段；为空表示按筛选条件导出全量） */
    private List<Long> ids;
}