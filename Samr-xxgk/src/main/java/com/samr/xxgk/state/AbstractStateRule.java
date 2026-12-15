package com.samr.xxgk.state;

import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkAuditOperLog;
import com.samr.xxgk.domain.XxgkBizOper;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.enums.ConsultStatusEnum;
import com.samr.xxgk.enums.ProcOrderStatusEnum;
import com.samr.xxgk.enums.RevokeStatusEnum;
import com.samr.xxgk.enums.SuppStatusEnum;
import com.samr.xxgk.mapper.XxgkApplyMapper;
import com.samr.xxgk.mapper.XxgkProcOrderMapper;
import com.samr.xxgk.service.IXxgkAuditOperLogService;
import com.samr.xxgk.service.IXxgkBizOperService;
import com.samr.xxgk.service.IXxgkProcOrderService;
import com.samr.xxgk.service.IXxgkAttachService;
import com.samr.xxgk.service.IXxgkWorkCalendarService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 状态规则抽象基类
 * 提供通用的状态变更、聚合触发、审计日志、业务操作流水能力
 *
 * 子类 Rule 只需关注：
 *   1. evaluate() 中用 getCurrentApplyStatus() / getCurrentProcStatus() 判断前态
 *   2. execute() 中用 updateApplyStatus() / updateProcField() 写库，再调 triggerAggregation()
 *   3. execute() 末尾调 recordBizOper() 记录业务操作流水（XXGK_BIZ_OPER 表）
 *
 * @author samr
 */
@Slf4j
public abstract class AbstractStateRule implements StateRule
{
    @Autowired
    protected XxgkApplyMapper applyMapper;

    @Autowired
    protected XxgkProcOrderMapper procOrderMapper;

    @Autowired
    protected IXxgkProcOrderService procOrderService;

    @Autowired
    protected IXxgkAuditOperLogService auditLogService;

    @Autowired
    protected IXxgkBizOperService bizOperService;

    @Autowired
    protected IXxgkWorkCalendarService workCalendarService;

    @Autowired
    protected IXxgkAttachService attachService;

    // ====
    // 查询类（供子类 evaluate() 判断前态）
    // =====================================================================

    /**
     * 获取申请单当前 APPLY_STATUS（字典 apply_status 字符串值）
     */
    protected String getCurrentApplyStatus(String applyNo)
    {
        XxgkApply apply = applyMapper.selectXxgkApplyByApplyNo(applyNo);
        return apply != null ? apply.getApplyStatus() : null;
    }

    /**
     * 获取申请单完整对象（evaluate 需要更多字段判断时用）
     */
    protected XxgkApply getCurrentApply(String applyNo)
    {
        return applyMapper.selectXxgkApplyByApplyNo(applyNo);
    }

    /**
     * 获取办理单当前 PROC_STATUS（字典 proc_order_status 字符串值）
     */
    protected String getCurrentProcStatus(String orderNo)
    {
        XxgkProcOrder order = procOrderMapper.selectByOrderNo(orderNo);
        return order != null ? order.getProcStatus() : null;
    }

    /**
     * 获取办理单完整对象（evaluate 需要更多字段判断时用）
     */
    protected XxgkProcOrder getCurrentProcOrder(String orderNo)
    {
        return procOrderMapper.selectByOrderNo(orderNo);
    }

    // =====================================================================
    // 写库类（供子类 execute() 更新状态）
    // =====================================================================

    /**
     * 直接更新申请单主状态（轻量级，不走聚合）
     * 适用于不涉及办理单变更的 Rule，如：DRAFT→SUBMITTED、SUBMITTED→ACCEPTED
     *
     * 涉及办理单变更的 Rule 不要调这个方法，改调 triggerAggregation() 让聚合函数决定主状态
     */
    protected void updateApplyStatus(String applyNo, String newApplyStatus,
                                     String operatorId, String operatorName)
    {
        log.info("更新申请单状态：applyNo={}, newStatus={}, operator={}",
                applyNo, newApplyStatus, operatorName);
        applyMapper.updateStatusByApplyNo(applyNo, newApplyStatus, operatorName);
    }

    /**
     * 更新办理单的任意字段（通用方法）
     * 子类 Rule 先查询出 XxgkProcOrder，修改需要的字段，再调此方法回写
     * 自动维护 overallStatus（综合状态）
     *
     * @param order 办理单（需带 id）
     */
    protected void updateProcOrder(XxgkProcOrder order, String operatorName)
    {
        log.info("更新办理单：orderNo={}, procStatus={}, overallStatus={}, operator={}",
                order.getOrderNo(), order.getProcStatus(), order.getOverallStatus(), operatorName);
        // 自动计算综合状态（撤销>补正>征询>主状态）
        order.setOverallStatus(resolveOverallStatus(order));
        order.setUpdateBy(operatorName);
        procOrderMapper.updateXxgkProcOrder(order);
    }

    /**
     * 计算办理单综合状态
     * 优先级：先判断主状态，完结(归档 > 答复/撤销)
     * 再判断子状态 撤销 > 补正 > 征询 > 主状态
     * - 撤销状态（NEGO_REVOKE/REVOKED）→ 优先返回
     * - 补正状态（WAIT_SUPP/SUPP_OVERDUE）→ 次优先返回（SUPP_COMPLETED 视为完成，不覆盖主状态）
     * - 征询状态（CONSULTING/CONSULT_OVERDUE）→ 再次优先返回（CONSULT_REPLIED 视为完成）
     * - 其他情况返回主状态 procStatus
     *
     * @param proc 办理单
     * @return 综合状态 code
     */
    protected String resolveOverallStatus(XxgkProcOrder proc)
    {
        // 当主状态在processing状态时，聚合子状态其他状态不聚合
        // 撤销子状态优先（终态/协商中均覆盖主状态）
        if (ProcOrderStatusEnum.PROCESSING.getCode().equals(proc.getProcStatus())) {
            String revokeStatus = proc.getRevokeStatus();
            if (revokeStatus != null && !revokeStatus.isEmpty()) {
                if (RevokeStatusEnum.NEGO_REVOKE.getCode().equals(revokeStatus)
                        || RevokeStatusEnum.REVOKED.getCode().equals(revokeStatus)) {
                    return revokeStatus;
                }
            }
            // 补正子状态（待补正/逾期 覆盖主状态；已补正视为完成，不覆盖）
            String suppStatus = proc.getSuppStatus();
            if (suppStatus != null && !suppStatus.isEmpty()) {
                if (SuppStatusEnum.WAIT_SUPP.getCode().equals(suppStatus)
                        || SuppStatusEnum.SUPP_OVERDUE.getCode().equals(suppStatus)) {
                    return suppStatus;
                }
            }
            // 征询子状态（征询中/逾期 覆盖主状态；收到答复视为完成）
            String consultStatus = proc.getConsultStatus();
            if (consultStatus != null && !consultStatus.isEmpty()) {
                if (ConsultStatusEnum.CONSULTING.getCode().equals(consultStatus)
                        || ConsultStatusEnum.CONSULT_OVERDUE.getCode().equals(consultStatus)) {
                    return consultStatus;
                }
            }
        }
        // 兜底：返回主状态
        return proc.getProcStatus();
    }

    // =====================================================================
    // 聚合触发（办理单变更后重算申请单聚合字段）
    // =====================================================================

    /**
     * 触发申请单聚合重算
     * Rule 在 execute() 末尾、办理单字段变更之后调用此方法
     * 聚合函数会按 9 条优先级决策表重算 APPLY_STATUS + 4组子状态并写回 APPLY 表
     */
    protected void triggerAggregation(String applyNo)
    {
        log.info("触发申请单聚合：applyNo={}", applyNo);
        procOrderService.rebuildApplyAggregates(applyNo);
    }

    // =====================================================================
    // 审计日志
    // =====================================================================

    /**
     * 记录审计操作日志
     *
     * @param applyNo 申请编号
     * @param orderNo 办理单编号（可为 null）
     * @param auditType 审计类型（对应 AuditTypeEnum code）
     * @param operationSummary 操作摘要
     * @param diffDetail 变更详情（如 "修改前状态=SUBMITTED，修改后状态=ACCEPTED"）
     * @param operatorId 操作人ID
     * @param operatorName 操作人姓名
     * @param operatorRole 操作人角色
     */
    protected void recordAuditLog(String applyNo, String orderNo, String auditType,
                                  String operationSummary, String diffDetail,
                                  String operatorId, String operatorName, String operatorRole, String operatorIp)
    {
        // 旧签名委托：大多数事件不涉及办理单主键，procOrderId 传 null
        recordAuditLog(applyNo, orderNo, null, auditType, operationSummary, diffDetail,
                operatorId, operatorName, operatorRole, operatorIp);
    }

    /**
     * 记录审计日志（带办理单主键关联）
     *
     * procOrderId 为审计关联键：办理单号（orderNo）可能因人工调整文书序号而变更，
     * 变更后历史审计记录中的 orderNo 仅代表操作时点快照，跨改号追溯必须靠本字段。
     * 办理单级操作建议传 procOrder.getId()；申请单级操作传 null。
     */
    protected void recordAuditLog(String applyNo, String orderNo, Long procOrderId, String auditType,
                                  String operationSummary, String diffDetail,
                                  String operatorId, String operatorName, String operatorRole, String operatorIp)
    {
        log.info("记录审计日志：applyNo={}, orderNo={}, procOrderId={}, auditType={}, summary={}",
                applyNo, orderNo, procOrderId, auditType, operationSummary);

        XxgkAuditOperLog logEntry = new XxgkAuditOperLog();
        logEntry.setApplyNo(applyNo);
        logEntry.setOrderNo(orderNo);
        logEntry.setProcOrderId(procOrderId);
        logEntry.setAuditType(auditType);
        logEntry.setOperationSummary(operationSummary);
        logEntry.setDiffDetail(diffDetail);
        logEntry.setOperatorId(operatorId);
        logEntry.setOperatorName(operatorName);
        logEntry.setOperatorRole(operatorRole);
        logEntry.setOperateIp(operatorIp);
        logEntry.setOperateAt(new Date());
        // Samr-inner admin(ADMIN) 操作 → displayFlg=1；Samr-outer 申请人(APPLICANT) 操作 → displayFlg=0（不在 admin 操作日志抽屉展示）
        logEntry.setDisplayFlg(!"APPLICANT".equals(operatorRole) ? 1 : 0);
        logEntry.setVisibilityScope("ALL");
        logEntry.setDeletedFlg(0);
        logEntry.setCreateTime(new Date());

        auditLogService.insertAuditOperLog(logEntry);
    }

    // =====================================================================
    // 业务操作流水（XXGK_BIZ_OPER 表）
    // =====================================================================

    /**
     * 记录业务操作流水（推荐在 execute() 末尾、状态变更与聚合之后调用）
     *
     * 该表为"按钮式业务操作"的主流水记录，承载申请/办理单的完整办理轨迹，
     * 并管控文件补传（FILE_REQUIRED / FILE_STATUS）。
     *
     * 与 recordAuditLog 的区别：
     *   - recordAuditLog  → XXGK_AUDIT_OPER_LOG，偏审计，记录 diffDetail 变更详情
     *   - recordBizOper   → XXGK_BIZ_OPER，偏业务，记录操作类型/前后状态/文件状态/显示标记
     *
     * @param applyNo        申请单号（必填）
     * @param orderNo        办理单号（办理单层级操作必填，申请层级操作传 null）
     * @param operType       操作类型（建议传 StatusEventEnum.code，如 FORMAL_REVIEW_REJECT）
     * @param operCategory   操作大类：APPLY-申请端操作 PROCESS-办理端操作 MANUAL-人工干预
     * @param beforeStatus   操作前业务状态（如 SUBMITTED）
     * @param afterStatus    操作后业务状态（如 NEED_MODIFY）
     * @param operatorId     操作人ID
     * @param operatorName   操作人姓名
     * @param remark         操作备注（可传驳回原因、关闭原因等）
     * @param fileRequired   是否必须上传文件：0-否 1-是（如答复书强制为1）
     * @param fileStatus     文件状态：NOT_REQUIRED-无需上传 PENDING-待补传 UPLOADED-已上传
     * @param displayFlg     显示标记：1-显示 0-不显示
     */
    protected void recordBizOper(String applyNo, String orderNo, String operType, String operCategory,
                                 String beforeStatus, String afterStatus,
                                 String operatorId, String operatorName, String remark,
                                 Integer fileRequired, String fileStatus, Integer displayFlg)
    {
        log.info("记录业务操作流水：applyNo={}, orderNo={}, operType={}, {} -> {}",
                applyNo, orderNo, operType, beforeStatus, afterStatus);

        XxgkBizOper oper = new XxgkBizOper();
        oper.setApplyNo(applyNo);
        oper.setOrderNo(orderNo);
        oper.setOperType(operType);
        oper.setOperCategory(operCategory);
        oper.setBeforeStatus(beforeStatus);
        oper.setAfterStatus(afterStatus);
        oper.setOperAt(LocalDateTime.now());
        oper.setOperUserId(operatorId);
        oper.setOperUserName(operatorName);
        oper.setRemark(remark);
        oper.setFileRequired(fileRequired != null ? fileRequired : 0);
        oper.setFileStatus(fileStatus != null ? fileStatus : "NOT_REQUIRED");
        oper.setDisplayFlg(displayFlg != null ? displayFlg : 1);
        oper.setDeletedFlg(0);

        bizOperService.insert(oper);
    }

    /**
     * 记录业务操作流水（简化重载，默认无需上传文件、显示）
     *
     * @param applyNo        申请单号
     * @param orderNo        办理单号（可 null）
     * @param operType       操作类型
     * @param operCategory   操作大类：APPLY / PROCESS / MANUAL
     * @param beforeStatus   操作前状态
     * @param afterStatus     操作后状态
     * @param operatorId     操作人ID
     * @param operatorName   操作人姓名
     * @param remark         备注
     * @param operatorRole   操作人角色（ADMIN-内部操作 APPLICANT-申请人操作，决定 displayFlg）
     */
    protected void recordBizOper(String applyNo, String orderNo, String operType, String operCategory,
                                 String beforeStatus, String afterStatus,
                                 String operatorId, String operatorName, String remark,
                                 String operatorRole)
    {
        // Samr-inner admin(ADMIN) 操作 → displayFlg=1；Samr-outer 申请人(APPLICANT) 操作 → displayFlg=0（不在 admin 操作日志抽屉展示）
        int displayFlg = !"APPLICANT".equals(operatorRole) ? 1 : 0;
        recordBizOper(applyNo, orderNo, operType, operCategory,
                beforeStatus, afterStatus,
                operatorId, operatorName, remark,
                0, "NOT_REQUIRED", displayFlg);
    }

    // =====================================================================
    // OA 文书附件处理模板方法（4 个 OA Rule 共用）
    // =====================================================================

    /**
     * OA 文书上传：软删孤儿 + 转正有效 temp 附件
     *
     * 前端通过 dispatchState 把 attachIds 放进 extraParams：
     *   "validAttachIds"    → List<Long>  有效 temp attach ID（转正）
     *   "deletedAttachIds"  → List<Long>  已删除 temp attach ID（软删）
     *   "attachType"        → String      转正后统一设置的附件类型（如 ANSWER_DOC）
     *   "attachSource"      → String      转正后统一设置的附件来源（默认 HANDLER）
     *
     * 软删约束：DELETE_FLG 只能从 0→1
     * 转正约束：WHERE (APPLY_NO IS NULL OR '') AND DELETE_FLG = 0
     *
     * @return 转正成功的行数，extraParams 里没 validAttachIds 则返回 0
     */
    protected int processOaAttachments(TriggerContext context)
    {
        Map<String, Object> extra = context.getExtraParams();
        if (extra == null) return 0;

        String applyNo      = context.getApplyNo();
        String orderNo      = context.getOrderNo();
        String operatorName = context.getOperatorName();

        // ① 软删已删除的 temp 附件
        Object deletedObj = extra.get("deletedAttachIds");
        if (deletedObj != null )
        {
            List<Long> deletedIds = parseLongList(deletedObj);
            if (!deletedIds.isEmpty())
            {
                int softDeleted = attachService.deleteAttachByIds(
                        deletedIds.toArray(new Long[0]), operatorName);
                log.info("OA文书附件软删：applyNo={}, orderNo={}, 删除 {} 条孤儿 attach", applyNo, orderNo, softDeleted);
            }
        }

        // ② 转正有效 temp 附件
        Object validObj = extra.get("validAttachIds");
        if (validObj == null) return 0;
        List<Long> validIds = parseLongList(validObj);
        if (validIds.isEmpty()) return 0;

        // ★ 转正只关心 applyNo / orderNo 关联
        //   attachType / attachSource 在 insertTemp 时前端已配好，此处不再改写
        int promoted = attachService.batchPromoteTemp(
                applyNo, orderNo, validIds, operatorName);
        log.info("OA文书附件转正：applyNo={}, orderNo={}, 共请求 {} 条，实际转正 {} 条",
                applyNo, orderNo, validIds.size(), promoted);
        return promoted;
    }

    /** 把前端 extraParams 里的 Object 统一解析为 List<Long>（兼容 Number/String 数组） */
    @SuppressWarnings("unchecked")
    private List<Long> parseLongList(Object obj)
    {
        List<Long> result = new ArrayList<>();
        if (obj == null) return result;
        if (obj instanceof Iterable)
        {
            for (Object item : (Iterable<?>) obj)
            {
                if (item == null) continue;
                if (item instanceof Number)
                {
                    result.add(((Number) item).longValue());
                }
                else if (item instanceof String)
                {
                    try { result.add(Long.parseLong((String) item)); }
                    catch (NumberFormatException ignored) {}
                }
            }
        }
        return result;
    }
}
