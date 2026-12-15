package com.samr.xxgk.state.rule;

import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.enums.ProcOrderStatusEnum;
import com.samr.xxgk.enums.RevokeStatusEnum;
import com.samr.xxgk.enums.StatusEventEnum;
import com.samr.xxgk.service.IXxgkSeqService;
import com.samr.xxgk.state.AbstractStateRule;
import com.samr.xxgk.state.TriggerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 人工干预调整规则（MANUAL_ADJUST）。
 *
 * 触发入口（前端两个对话框，均走 MANUAL_ADJUST 事件）：
 *   1. 【人工处理】对话框：scope = 申请单级，context.orderNo 为空
 *      extraParams: targetStatus(申请单目标状态), targetDeadlineAt(忽略，申请单无此字段)
 *   2. 【状态维护】对话框：scope = 办理单级，context.orderNo 必填
 *      extraParams: targetStatus(办理单目标状态/含 NEGO_REVOKE), targetDeadlineAt(办理单办结日),
 *                   targetPriority(可选), newOrderSeq(可选，调整OA文书序号)
 *
 * Scope 判定：context.orderNo == null → 申请单级；非空 → 办理单级。
 *
 * 申请单级约束：申请单下必须无办理单，否则提示走办理单【状态维护】逐条调整。
 * 办理单级约束：orderNo 必须存在且属于当前申请单，只改这一条；overallStatus 由 updateProcOrder 自动派生。
 * 终态放行：人工维护是兜底行为（含已办结/已撤销单据的文书序号订正），状态合法性不在此拦截，
 *           一切后果由管理员承担（变更原因 remark 必填 + 双审计留痕）。
 */
@Slf4j
@Component
public class ManualAdjustRule extends AbstractStateRule
{
    @Autowired
    private IXxgkSeqService seqService;

    @Autowired
    private com.samr.xxgk.mapper.XxgkBizOperMapper bizOperMapper;

    @Autowired
    private com.samr.xxgk.mapper.XxgkAttachMapper attachMapper;

    @Override
    public String getEventCode()
    {
        return StatusEventEnum.MANUAL_ADJUST.getCode();
    }

    @Override
    public boolean evaluate(TriggerContext context)
    {
        return context.getApplyNo() != null;
    }

    @Override
    public void execute(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String orderNo = context.getOrderNo();
        String operatorId = context.getOperatorId();
        String operatorName = context.getOperatorName();
        String operatorRole = context.getOperatorRole();
        String operatorIp = context.getOperatorIp();
        String remarkContent = context.getRemarkContent();
        Map<String, Object> extraParams = context.getExtraParams();

        if (remarkContent == null || remarkContent.trim().isEmpty()) {
            throw new IllegalArgumentException("人工干预必须填写变更原因说明");
        }

        log.info("执行人工干预调整规则：applyNo={}, orderNo={}, remarkContent={}", applyNo, orderNo, remarkContent);

        // ==========================================================
        // 1. 参数解析（统一命名：targetStatus / targetDeadlineAt / targetPriority / newOrderSeq）
        // ==========================================================
        String targetStatus = null;
        Date targetDeadlineAt = null;
        String targetPriority = null;
        Integer newOrderSeq = null;

        if (extraParams != null) {
            Object ts = extraParams.get("targetStatus");
            if (ts instanceof String && ((String) ts).trim().length() > 0) {
                targetStatus = (String) ts;
            }
            Object tp = extraParams.get("targetPriority");
            if (tp instanceof String && ((String) tp).trim().length() > 0) {
                targetPriority = (String) tp;
            }
            Object tda = extraParams.get("targetDeadlineAt");
            if (tda != null && !"".equals(tda)) {
                if (tda instanceof Date) {
                    targetDeadlineAt = (Date) tda;
                } else if (tda instanceof String) {
                    try {
                        targetDeadlineAt = new SimpleDateFormat("yyyy-MM-dd").parse((String) tda);
                    } catch (Exception ex) {
                        log.warn("人工干预 targetDeadlineAt 解析失败：{}", tda, ex);
                    }
                }
            }
            // OA 文书序号调整（可选，仅办理单级有效）：支持 Number/字符串数字两种前端入参形态
            Object nos = extraParams.get("newOrderSeq");
            if (nos != null && !"".equals(nos)) {
                try {
                    newOrderSeq = (nos instanceof Number) ? ((Number) nos).intValue()
                            : Integer.valueOf(String.valueOf(nos).trim());
                } catch (Exception ex) {
                    throw new IllegalArgumentException("文书序号必须是正整数：" + nos);
                }
                if (newOrderSeq < 1) {
                    throw new IllegalArgumentException("文书序号必须为正整数：" + newOrderSeq);
                }
            }
        }

        // ==========================================================
        // 2. 至少填一项校验
        // ==========================================================
        if (targetStatus == null && targetDeadlineAt == null && targetPriority == null && newOrderSeq == null) {
            throw new IllegalArgumentException("至少填写一项调整内容（修改后状态/办结日/级别/文书序号）");
        }

        String beforeStatus = getCurrentApplyStatus(applyNo);
        String afterStatus = beforeStatus;
        boolean isProcScope = orderNo != null && !orderNo.trim().isEmpty();

        // 文书序号调整仅对办理单有意义，申请单级误传直接拒绝（防止静默忽略造成"以为改了"）
        if (!isProcScope && newOrderSeq != null) {
            throw new IllegalArgumentException("文书序号调整仅支持办理单级（状态维护），申请单级不支持");
        }

        // ==========================================================
        // 3. 按 orderNo 区分 scope
        // ==========================================================
        XxgkProcOrder adjustedProc = null;
        if (!isProcScope) {
            // Scope A：申请单级
            afterStatus = executeApplyAdjust(applyNo, operatorName, targetStatus, remarkContent);
        } else {
            // Scope B：办理单级（返回办理单：改号后需取新号与主键写入日志）
            adjustedProc = executeProcAdjust(applyNo, orderNo, operatorName, remarkContent,
                    targetStatus, targetDeadlineAt, targetPriority, newOrderSeq);
            // 流水用 afterStatus：改了主状态用主状态，否则取 overallStatus
            if (targetStatus != null
                    && !RevokeStatusEnum.NEGO_REVOKE.getCode().equals(targetStatus)
                    && isValidProcStatus(targetStatus)) {
                afterStatus = targetStatus;
            } else {
                afterStatus = adjustedProc.getOverallStatus() != null
                        ? adjustedProc.getOverallStatus() : adjustedProc.getProcStatus();
            }
        }

        // ==========================================================
        // 4. 聚合 + 日志
        // ==========================================================
        triggerAggregation(applyNo);

        // 改号场景日志统一记新号（业务流水已跟随刷新，保持口径一致）；申请单级 orderNo 传 null
        String logOrderNo = adjustedProc != null ? adjustedProc.getOrderNo() : orderNo;
        Long procOrderId = adjustedProc != null ? adjustedProc.getId() : null;

        // 审计日志：办理单级传 orderNo（快照）+ procOrderId（追溯关联键，改号后仍可定位本单全部历史），申请单级均传 null
        recordAuditLog(applyNo, isProcScope ? logOrderNo : null, procOrderId,
                StatusEventEnum.MANUAL_ADJUST.getCode(),
                "人工干预调整",
                remarkContent,
                operatorId, operatorName, operatorRole, operatorIp);

        // 业务操作流水
        recordBizOper(applyNo, isProcScope ? logOrderNo : null,
                StatusEventEnum.MANUAL_ADJUST.getCode(),
                isProcScope ? "MANUAL_PROC" : "MANUAL_APPLY",
                beforeStatus, afterStatus,
                operatorId, operatorName, "人工干预：" + remarkContent,
                operatorRole);
    }

    // =================================================================
    // Scope A：申请单级人工调整
    // 约束：申请单下必须无办理单（否则提示走办理单【状态维护】逐条调整）
    // =================================================================
    private String executeApplyAdjust(String applyNo, String operatorName,
                                      String targetStatus, String remarkContent)
    {
        List<XxgkProcOrder> all = procOrderMapper.selectByApplyNo(applyNo);
        if (all != null && !all.isEmpty()) {
            throw new IllegalArgumentException("申请单已生成办理单，请通过【办理单→状态维护】逐条调整，不得直接修改申请单");
        }
        XxgkApply apply = getCurrentApply(applyNo);
        if (targetStatus != null) {
            apply.setApplyStatus(targetStatus);
        }
        // 备注写日志即可，不强制覆盖申请单 remark
        apply.setUpdateBy(operatorName);
        applyMapper.updateXxgkApply(apply);
        // 可选：将变更原因写入申请单 remark
        // apply.setRemark(remarkContent);
        return targetStatus != null ? targetStatus : apply.getApplyStatus();
    }

    // =================================================================
    // Scope B：办理单级人工调整
    // 约束：orderNo 必须存在且属于当前申请单，只改这一条
    // 终态放行：人工维护为兜底行为，已办结/已撤销单据同样允许调整（后果由管理员承担）
    // =================================================================
    private XxgkProcOrder executeProcAdjust(String applyNo, String orderNo, String operatorName,
                                     String remarkContent,
                                     String targetStatus, Date targetDeadlineAt, String targetPriority,
                                     Integer newOrderSeq)
    {
        XxgkProcOrder proc = getCurrentProcOrder(orderNo);
        if (proc == null) {
            throw new IllegalArgumentException("办理单不存在：" + orderNo);
        }
        if (!applyNo.equals(proc.getApplyNo())) {
            throw new IllegalArgumentException("办理单不属于当前申请单：" + orderNo);
        }
        boolean needUpdate = false;

        // ---------- OA 文书序号调整分支（可独立执行，与状态调整互不影响） ----------
        if (newOrderSeq != null && !newOrderSeq.equals(proc.getOrderSeq())) {
            if (proc.getOrderYear() == null) {
                throw new IllegalArgumentException("办理单缺少办理年份，无法调整文书序号：" + orderNo);
            }
            // 唯一性校验：同年内目标序号不得被其他办理单占用（排除自身）
            int conflict = procOrderMapper.countYearSeqConflict(
                    proc.getOrderYear(), newOrderSeq, proc.getOrderNo());
            if (conflict > 0) {
                throw new IllegalArgumentException(String.format(
                        "文书序号 %d 在 %d 年已被其他办理单占用，请换号或先调整占用单据",
                        newOrderSeq, proc.getOrderYear()));
            }
            Integer oldSeq = proc.getOrderSeq();
            String oldOrderNo = proc.getOrderNo();
            proc.setOrderSeq(newOrderSeq);
            // 联动重算办理单号（BL-年-4位），保持 orderNo 与 orderSeq 同源，避免数据自相矛盾
            proc.setOrderNo(String.format("BL-%d-%04d", proc.getOrderYear(), newOrderSeq));
            // 推进该年份计数器（只进不退），保证后续分拨/管理页自动取号不与本号撞号
            seqService.advanceTo(IXxgkSeqService.ORDER, proc.getOrderYear(), newOrderSeq);
            // 业务数据跟随改号：流水与附件关联刷成新号（办件人视角看现行号；跨改号审计追溯走 AUDIT_OPER.PROC_ORDER_ID）
            String newOrderNo = proc.getOrderNo();
            int bizRows = bizOperMapper.updateOrderNoByApplyAndOld(applyNo, oldOrderNo, newOrderNo);
            int attachRows = attachMapper.updateOrderNoByApplyAndOld(applyNo, oldOrderNo, newOrderNo);
            // 申请书 PDF 仅改显示文件名（新文书号.pdf），物理文件（FILE_PATH）不动，下载取文件按 FILE_PATH
            int pdfRows = attachMapper.updateApplyPdfFileName(applyNo, newOrderNo, proc.getOaDocNo() + ".pdf");
            log.info("人工调整OA文书序号：applyNo={}, orderNo {}→{}，序号 {}→{}，跟随刷新流水{}条/附件{}条/PDF名{}条",
                    applyNo, oldOrderNo, newOrderNo, oldSeq, newOrderSeq, bizRows, attachRows, pdfRows);
            needUpdate = true;
        }

        // ---------- 目标状态分支 ----------
        if (targetStatus != null) {
            if (RevokeStatusEnum.NEGO_REVOKE.getCode().equals(targetStatus)) {
                // ★ 协商撤销：设置撤销子状态（不改变 procStatus），overallStatus 由 updateProcOrder 自动派生
                proc.setRevokeFlag(1);
                proc.setRevokeStatus(RevokeStatusEnum.NEGO_REVOKE.getCode());
                if (proc.getRevokeApplyAt() == null) {
                    proc.setRevokeApplyAt(new Date());
                }
                proc.setRevokeReason(remarkContent);
                needUpdate = true;
            } else {
                // 主状态：合法性校验
                if (!isValidProcStatus(targetStatus)) {
                    throw new IllegalArgumentException("非法的办理单目标状态：" + targetStatus);
                }
                proc.setProcStatus(targetStatus);
                // 终态同步清理子状态（避免 overallStatus 派生冲突）
                syncFinalSubStatus(proc, targetStatus, remarkContent);
                needUpdate = true;
            }
        }

        // ---------- 其他办理单级字段 ----------
        if (targetPriority != null) {
            proc.setProcPriority(targetPriority);
            needUpdate = true;
        }
        if (targetDeadlineAt != null) {
            proc.setDeadlineAt(targetDeadlineAt);
            needUpdate = true;
        }

        if (needUpdate) {
            updateProcOrder(proc, operatorName);
        }

        // 返回办理单（afterStatus 判定与日志写入已前移至 execute()，需要新号与主键）
        return proc;
    }

    // ---------- 辅助：合法主状态 ----------
    private boolean isValidProcStatus(String code)
    {
        for (ProcOrderStatusEnum e : ProcOrderStatusEnum.values()) {
            if (e.getCode().equals(code)) return true;
        }
        return false;
    }

    // ---------- 辅助：主状态变终态时同步清理/设置子状态 ----------
    private void syncFinalSubStatus(XxgkProcOrder proc, String newProcStatus, String remarkContent)
    {
        Date now = new Date();
        if (ProcOrderStatusEnum.REVOKED.getCode().equals(newProcStatus)) {
            // 直接设"已撤销"：同步撤销子状态
            proc.setRevokeFlag(1);
            proc.setRevokeStatus(RevokeStatusEnum.REVOKED.getCode());
            if (proc.getRevokeApplyAt() == null) proc.setRevokeApplyAt(now);
            if (proc.getRevokeAt() == null) proc.setRevokeAt(now);
            if ((proc.getRevokeReason() == null || proc.getRevokeReason().trim().isEmpty())
                    && remarkContent != null) {
                proc.setRevokeReason(remarkContent);
            }
            // 清理补正/征询子状态（撤销终态后分支行为不再有效）
            proc.setSuppStatus(null);
            proc.setConsultStatus(null);
        } else if (ProcOrderStatusEnum.ANSWERED.getCode().equals(newProcStatus)
                || ProcOrderStatusEnum.FINISHED.getCode().equals(newProcStatus)) {
            // 已答复 / 已办结：清理中间子状态
            if (!RevokeStatusEnum.REVOKED.getCode().equals(proc.getRevokeStatus())) {
                proc.setRevokeStatus(null);
                proc.setRevokeFlag(0);
            }
            String supp = proc.getSuppStatus();
            if (supp != null && !"SUPP_COMPLETED".equals(supp)) {
                proc.setSuppStatus(null);
            }
            String cons = proc.getConsultStatus();
            if (cons != null && !"CONSULT_REPLIED".equals(cons)) {
                proc.setConsultStatus(null);
            }
        }
    }
}
