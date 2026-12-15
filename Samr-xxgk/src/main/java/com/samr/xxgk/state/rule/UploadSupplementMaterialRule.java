package com.samr.xxgk.state.rule;

import java.util.Date;
import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.enums.ApplyStatusEnum;
import com.samr.xxgk.enums.StatusEventEnum;
import com.samr.xxgk.enums.SuppStatusEnum;
import com.samr.xxgk.state.AbstractStateRule;
import com.samr.xxgk.state.TriggerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class UploadSupplementMaterialRule extends AbstractStateRule
{
    @Override
    public String getEventCode()
    {
        return StatusEventEnum.UPLOAD_SUPPLEMENT_MATERIAL.getCode();
    }

    /**
     * 触发条件（两场合，对应 F-04-047）：
     *   场合1：orderNo 为空 + 申请单状态 ACCEPTED 且申请单 SUPP_STATUS=WAIT_SUPP（受理后分拨前）
     *   场合2：orderNo 非空 + 办理单 SUPP_STATUS=WAIT_SUPP（分拨后，原逻辑）
     */
    @Override
    public boolean evaluate(TriggerContext context)
    {
        String orderNo = context.getOrderNo();
        // 场合1：受理后分拨前，补正材料挂申请单
        if (orderNo == null || orderNo.isEmpty())
        {
            XxgkApply apply = getCurrentApply(context.getApplyNo());
            return apply != null
                    && ApplyStatusEnum.ACCEPTED.getCode().equals(apply.getApplyStatus())
                    && SuppStatusEnum.WAIT_SUPP.getCode().equals(apply.getSuppStatus());
        }
        // 场合2：分拨后，补正材料挂办理单（原逻辑，已验证）
        XxgkProcOrder proc = getCurrentProcOrder(orderNo);
        return proc != null && SuppStatusEnum.WAIT_SUPP.getCode().equals(proc.getSuppStatus());
    }

    @Override
    public void execute(TriggerContext context)
    {
        String orderNo = context.getOrderNo();
        if (orderNo == null || orderNo.isEmpty())
        {
            executeForApply(context);
        }
        else
        {
            executeForProcOrder(context);
        }
    }

    /**
     * 场合2：分拨后申请人补正材料挂办理单（原逻辑，整体抽出，零行为变更）
     */
    private void executeForProcOrder(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String orderNo = context.getOrderNo();
        String operatorId = context.getOperatorId();
        String operatorName = context.getOperatorName();
        String operatorRole = context.getOperatorRole();
        String operatorIp = context.getOperatorIp();

        log.info("执行申请人上传补正材料规则（办理单级）：applyNo={}, orderNo={}", applyNo, orderNo);

        // ★ 附件处理：软删已删除的 + 转正有效 temp 附件（从 extraParams 拿 attachIds）
        processOaAttachments(context);

        XxgkProcOrder proc = getCurrentProcOrder(orderNo);
        String beforeStatus = proc.getSuppStatus();
        Date now = new Date();
        // 申请人上传补正材料 = 办理单收到补正材料时间，由外网上传时直接写入
        proc.setSuppReceiveAt(now);
        proc.setSuppStatus(SuppStatusEnum.SUPP_COMPLETED.getCode());
        updateProcOrder(proc, operatorName);
        // 聚合：申请单 SUPP_RECEIVE_AT / SUPP_UPLOAD_AT 取所有办理单最早值
        triggerAggregation(applyNo);
        recordAuditLog(applyNo, orderNo, proc.getId(),
                StatusEventEnum.UPLOAD_SUPPLEMENT_MATERIAL.getCode(),
                "申请人上传补正材料",
                "办理单SUPP_STATUS=SUPP_COMPLETED，SUPP_RECEIVE_AT=" + now,
                operatorId, operatorName, operatorRole, operatorIp);
        // 记录业务操作流水（办理端操作，申请人上传补正材料文件）
        recordBizOper(applyNo, orderNo,
                StatusEventEnum.UPLOAD_SUPPLEMENT_MATERIAL.getCode(),
                "PROCESS",
                beforeStatus, SuppStatusEnum.SUPP_COMPLETED.getCode(),
                operatorId, operatorName, "申请人上传补正材料",
                1, "UPLOADED", 1);
    }

    /**
     * 场合1：受理后分拨前申请人补正材料挂申请单（F-04-047 新增）
     * 直接写申请单补正子字段；附件转正只带 APPLY_NO（orderNo 为空 → ORDER_NO 留空）。
     * 此时无办理单，聚合走"无办理单短路"，故不触发 triggerAggregation。
     */
    private void executeForApply(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String operatorId = context.getOperatorId();
        String operatorName = context.getOperatorName();
        String operatorRole = context.getOperatorRole();
        String operatorIp = context.getOperatorIp();

        log.info("执行申请人上传补正材料规则（申请单级·分拨前）：applyNo={}", applyNo);

        // ★ 附件处理：orderNo 为空，转正只写 APPLY_NO，ORDER_NO 留空
        processOaAttachments(context);

        XxgkApply apply = getCurrentApply(applyNo);
        String beforeStatus = apply.getSuppStatus();
        Date now = new Date();
        // 申请人上传补正材料 = 申请单收到补正材料时间
        apply.setSuppReceiveAt(now);
        apply.setSuppUploadAt(now);
        apply.setSuppStatus(SuppStatusEnum.SUPP_COMPLETED.getCode());
        apply.setUpdateBy(operatorName);
        applyMapper.updateXxgkApply(apply);
        log.info("申请单级补正材料完成：applyNo={}, suppReceiveAt={}", applyNo, now);
        recordAuditLog(applyNo, null, null,
                StatusEventEnum.UPLOAD_SUPPLEMENT_MATERIAL.getCode(),
                "申请人上传补正材料（分拨前·申请单级）",
                "申请单SUPP_STATUS=SUPP_COMPLETED，SUPP_RECEIVE_AT/SUPP_UPLOAD_AT=" + now,
                operatorId, operatorName, operatorRole, operatorIp);
        recordBizOper(applyNo, null,
                StatusEventEnum.UPLOAD_SUPPLEMENT_MATERIAL.getCode(),
                "PROCESS",
                beforeStatus, SuppStatusEnum.SUPP_COMPLETED.getCode(),
                operatorId, operatorName, "申请人补正材料（分拨前·申请单级）",
                1, "UPLOADED", 1);
    }
}
