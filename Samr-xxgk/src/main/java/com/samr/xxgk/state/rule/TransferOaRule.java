package com.samr.xxgk.state.rule;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.enums.ApplyStatusEnum;
import com.samr.xxgk.enums.ProcOrderStatusEnum;
import com.samr.xxgk.enums.StatusEventEnum;
import com.samr.xxgk.enums.SuppStatusEnum;
import com.samr.xxgk.state.AbstractStateRule;
import com.samr.xxgk.state.TriggerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class TransferOaRule extends AbstractStateRule
{
    /** 前端 Map 转 Domain 的转换器（改号序列联动链路） */
    // 20261120 关闭"未知属性报错"：XxgkProcOrder.getOaDocNo() 是动态拼接的只读属性（无 setter），
    // Jackson 序列化会带出 oaDocNo 但反序列化不识别，若负载含该 key 会抛 UnrecognizedPropertyException；
    // 统一忽略未知属性，保证含 oaDocNo 等冗余字段的负载也能正常转换
    private static final ObjectMapper objectMapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    @Override
    public String getEventCode()
    {
        return StatusEventEnum.TRANSFER_OA.getCode();
    }

    @Override
    public boolean evaluate(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        XxgkApply apply = getCurrentApply(applyNo);
        if (apply == null)
        {
            return false;
        }
        // D2：申请人尚未完成补正（WAIT_SUPP）时禁止分拨——
        //   此时补正挂在申请单上尚无办理单，若放行分拨，聚合会用新建办理单的空补正状态覆盖申请单，
        //   导致补正成果丢失；必须等申请人补齐（SUPP_COMPLETED）后再分拨。
        if (SuppStatusEnum.WAIT_SUPP.getCode().equals(apply.getSuppStatus()))
        {
            throw new IllegalStateException("申请人尚未完成补正，暂不可分拨");
        }
        return ApplyStatusEnum.ACCEPTED.getCode().equals(apply.getApplyStatus());
    }

    @Override
    @SuppressWarnings("unchecked")
    public void execute(TriggerContext context)
    {
        String applyNo = context.getApplyNo();
        String operatorId = context.getOperatorId();
        String operatorName = context.getOperatorName();
        String operatorRole = context.getOperatorRole();
        String operatorIp = context.getOperatorIp();
        Map<String, Object> extraParams = context.getExtraParams();

        log.info("执行分拨司局规则：applyNo={}", applyNo);

        // 从申请单复制数据
        XxgkApply apply = getCurrentApply(applyNo);
        Date now = new Date();

        // 前端传来的 procOrders 是 List<Map>（HashMap），需用 ObjectMapper 转换为 XxgkProcOrder
        Object raw = extraParams.get("procOrders");
        List<XxgkProcOrder> procOrders = new ArrayList<>();
        if (raw instanceof List) {
            for (Object item : (List<?>) raw) {
                XxgkProcOrder order = objectMapper.convertValue(item, XxgkProcOrder.class);
                procOrders.add(order);
            }
        }

        if (!procOrders.isEmpty()) {
            for (XxgkProcOrder procOrder : procOrders) {
                // 从申请单复制数据
                procOrder.setApplyNo(applyNo);
                procOrder.setDeadlineAt(apply.getDeadlineAt());
                // 写入分配时间
                procOrder.setAssignAt(now);
                // 设置办理单初始状态和标记
                procOrder.setProcStatus(ProcOrderStatusEnum.TRANSFERRED.getCode());
                procOrder.setSuppFlag(0);
                procOrder.setConsultFlag(0);
                procOrder.setExtendFlag(0);
                procOrder.setRevokeFlag(0);
                procOrder.setAnswerFlag(0);
                procOrder.setDeletedFlg(0);
                procOrder.setCreateBy(operatorName);
                procOrder.setUpdateBy(operatorName);
            }
            procOrderMapper.batchInsertProcOrders(procOrders);
        }

        // 更新申请单的办理单数量
        apply.setHasProcOrder(procOrders.size());
        applyMapper.updateXxgkApply(apply);

        updateApplyStatus(applyNo, ApplyStatusEnum.TRANSFERRED.getCode(), operatorId, operatorName);
        triggerAggregation(applyNo);

        int size = procOrders.size();
        recordAuditLog(applyNo, null,
                StatusEventEnum.TRANSFER_OA.getCode(),
                "分拨司局",
                "修改前状态=ACCEPTED，修改后状态=TRANSFERRED，生成" + size + "条办理单",
                operatorId, operatorName, operatorRole, operatorIp);
        // 记录业务操作流水（申请端操作，批量创建办理单）
        recordBizOper(applyNo, null,
                StatusEventEnum.TRANSFER_OA.getCode(),
                "APPLY",
                ApplyStatusEnum.ACCEPTED.getCode(), ApplyStatusEnum.TRANSFERRED.getCode(),
                operatorId, operatorName, "分拨司局，生成" + size + "条办理单",
                operatorRole);
    }
}
