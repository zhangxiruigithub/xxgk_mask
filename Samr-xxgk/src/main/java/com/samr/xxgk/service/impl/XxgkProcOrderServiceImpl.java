package com.samr.xxgk.service.impl;

import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.domain.dto.SeqResult;
import com.samr.xxgk.enums.ApplyStatusEnum;
import com.samr.xxgk.enums.ConsultStatusEnum;
import com.samr.xxgk.enums.ProcOrderStatusEnum;
import com.samr.xxgk.enums.RevokeStatusEnum;
import com.samr.xxgk.enums.SuppStatusEnum;
import com.samr.xxgk.mapper.XxgkApplyMapper;
import com.samr.xxgk.mapper.XxgkProcOrderMapper;
import com.samr.common.exception.ServiceException;
import com.samr.xxgk.service.IXxgkProcOrderService;
import com.samr.xxgk.service.IXxgkSeqService;
import org.springframework.util.StringUtils;

/**
 * 政府信息公开办理单 Service业务层处理
 *
 * @author samr
 */
@Service
public class XxgkProcOrderServiceImpl implements IXxgkProcOrderService
{
    @Autowired
    private XxgkProcOrderMapper xxgkProcOrderMapper;

    @Autowired
    private XxgkApplyMapper xxgkApplyMapper;

    @Autowired
    private IXxgkSeqService seqService;

    /**
     * 查询政府信息公开办理单
     *
     * @param id 政府信息公开办理单主键
     * @return 政府信息公开办理单
     */
    @Override
    public XxgkProcOrder selectXxgkProcOrderById(Long id)
    {
        return xxgkProcOrderMapper.selectXxgkProcOrderById(id);
    }

    /**
     * 查询政府信息公开办理单列表
     *
     * @param xxgkProcOrder 政府信息公开办理单
     * @return 政府信息公开办理单
     */
    @Override
    public List<XxgkProcOrder> selectXxgkProcOrderList(XxgkProcOrder xxgkProcOrder)
    {
        return xxgkProcOrderMapper.selectXxgkProcOrderList(xxgkProcOrder);
    }

    /**
     * 新增政府信息公开办理单
     * 自动生成办理单号（BL-{年}-{4位流水}）
     * OA文书号由 Domain 的 getOaDocNo() 动态拼接，不需要存储
     * 如与 OA 系统对不上，通过修改 order_no 来调整，OA文书号会自动跟着变
     *
     * @param xxgkProcOrder 政府信息公开办理单
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertXxgkProcOrder(XxgkProcOrder xxgkProcOrder)
    {
        // F-04-047 守卫：申请单级补正进行中（SUPP_STATUS=WAIT_SUPP）时禁止追加办理单。
        // 原因：申请人上传补正材料时，Service 按"有无办理单"分流场合1/场合2；若此时存在办理单，
        // 会误走场合2 去查唯一 WAIT_SUPP 办理单而找不到，导致补正任务无法完成。
        XxgkApply apply = xxgkApplyMapper.selectXxgkApplyByApplyNo(xxgkProcOrder.getApplyNo());
        if (apply != null && SuppStatusEnum.WAIT_SUPP.getCode().equals(apply.getSuppStatus()))
        {
            throw new ServiceException("申请人尚未完成补正，暂不允许追加办理单");
        }

        // 生成办理单号（同时获得年流水号）
        SeqResult seq = seqService.nextSeq("ORDER");
        xxgkProcOrder.setOrderNo(seq.getFullNo());
        xxgkProcOrder.setOrderYear(seq.getYear());
        xxgkProcOrder.setOrderSeq(seq.getSeq());

        if (xxgkProcOrder.getAssignAt() == null)
        {
            xxgkProcOrder.setAssignAt(new Date());
        }
        xxgkProcOrder.setCreateTime(new Date());
        // 兜底：自动计算综合状态
        xxgkProcOrder.setOverallStatus(resolveOverallStatus(xxgkProcOrder));
        return xxgkProcOrderMapper.insertXxgkProcOrder(xxgkProcOrder);
    }

    /**
     * 修改政府信息公开办理单
     *
     * @param xxgkProcOrder 政府信息公开办理单
     * @return 结果
     */
    @Override
    public int updateXxgkProcOrder(XxgkProcOrder xxgkProcOrder)
    {
        xxgkProcOrder.setUpdateTime(new Date());
        // 兜底：自动计算综合状态（防止状态机外直接调用此方法）
        xxgkProcOrder.setOverallStatus(resolveOverallStatus(xxgkProcOrder));
        return xxgkProcOrderMapper.updateXxgkProcOrder(xxgkProcOrder);
    }

    /**
     * 计算办理单综合状态（兜底版本，与 AbstractStateRule.resolveOverallStatus 保持一致）
     * 优先级：撤销 > 补正 > 征询 > 主状态
     */
    private String resolveOverallStatus(XxgkProcOrder proc)
    {
        // 撤销子状态优先
        String revokeStatus = proc.getRevokeStatus();
        if (revokeStatus != null && !revokeStatus.isEmpty()) {
            if (RevokeStatusEnum.NEGO_REVOKE.getCode().equals(revokeStatus)
                    || RevokeStatusEnum.REVOKED.getCode().equals(revokeStatus)) {
                return revokeStatus;
            }
        }
        // 补正子状态
        String suppStatus = proc.getSuppStatus();
        if (suppStatus != null && !suppStatus.isEmpty()) {
            if (SuppStatusEnum.WAIT_SUPP.getCode().equals(suppStatus)
                    || SuppStatusEnum.SUPP_OVERDUE.getCode().equals(suppStatus)) {
                return suppStatus;
            }
        }
        // 征询子状态
        String consultStatus = proc.getConsultStatus();
        if (consultStatus != null && !consultStatus.isEmpty()) {
            if (ConsultStatusEnum.CONSULTING.getCode().equals(consultStatus)
                    || ConsultStatusEnum.CONSULT_OVERDUE.getCode().equals(consultStatus)) {
                return consultStatus;
            }
        }
        return proc.getProcStatus();
    }

    /**
     * 批量删除政府信息公开办理单
     *
     * @param ids 需要删除的政府信息公开办理单主键
     * @return 结果
     */
    @Override
    public int deleteXxgkProcOrderByIds(Long[] ids, String userName)
    {
        return xxgkProcOrderMapper.deleteXxgkProcOrderByIds(ids, userName);
    }

    /**
     * 删除政府信息公开办理单信息
     *
     * @param id 政府信息公开办理单主键
     * @return 结果
     */
    @Override
    public int deleteXxgkProcOrderById(Long id, String userName)
    {
        return xxgkProcOrderMapper.deleteXxgkProcOrderById(id, userName);
    }

    /**
     * 查询指定年份已存在办理单的最大序号（全局）
     */
    @Override
    public int getMaxOrderSeqByYear(Integer orderYear)
    {
        return xxgkProcOrderMapper.selectMaxOrderSeqByYear(orderYear);
    }

    /**
     * 根据申请单号查询全部办理单
     */
    @Override
    public List<XxgkProcOrder> selectByApplyNo(String applyNo)
    {
        return xxgkProcOrderMapper.selectByApplyNo(applyNo);
    }

    // =========================================================================
    // 状态机聚合方法：办理单任意状态发生变更 → 重算申请单聚合字段 → 写回 XXGK_APPLY
    // =========================================================================

    /**
     * 重算申请单聚合字段（状态机聚合枢纽：办理单 → 申请单数据回流）
     *
     * <p>业务定位：办理单（XXGK_PROC_ORDER）任意状态变更后，将 N 张办理单的状态聚合回写
     * 申请单（XXGK_APPLY），供外网视图 V_XXGK_APPLY_USER 派生 can* 按钮位（CAN_UPLOAD_SUPP /
     * CAN_REVOKE 等）、内网台账展示、受理期限计算消费。由 AbstractStateRule.triggerAggregation
     * 在状态机事务内统一驱动，与 Rule 写办理单同事务提交——事务提交后查询即刻可见，无延迟。
     *
     * <p><b>核心设计原则：子状态聚合与主状态保护解耦。</b>
     * 子状态/派生字段是外网按钮位与台账展示的直接数据源，必须与办理单实时一致，
     * <b>任何场景下都无条件聚合</b>；主状态（APPLY_STATUS）才受终态保护规则约束，两者互不影响。
     * 修订背景（20261117）：旧实现终态/ANSWERED 短路直接 return，把子状态聚合一并跳过，
     * 导致已答复单发起协商撤销后 REVOKED_STATUS 不更新、外网"确认撤销"按钮不出现。
     *
     * <p>执行步骤：
     * <ol>
     *   <li>Step 0 前置：applyNo 非空、申请单存在，查询该申请单全部未删除办理单，任一不满足直接返回</li>
     *   <li>Step 1 子状态与派生字段聚合（无条件执行，不受任何短路影响）：
     *     <ul>
     *       <li>deadlineAt = max(办理单截止日)——最坏情况优先；办结归档打印信函需要最新截止日，
     *           故即使终态也必须聚合（含延期后的新截止日）</li>
     *       <li>suppStatus 最坏情况：WAIT_SUPP(待补正) &gt; SUPP_OVERDUE(补正逾期) &gt;
     *           SUPP_COMPLETED(已补正) &gt; null；同步聚合 hasSupp 与补正时间字段
     *           （SUPP_NOTICE_AT / SUPP_NOTIFY_AT / SUPP_SUBMIT_DEADLINE / SUPP_RECEIVE_AT
     *           取所有办理单中最早值——给申请人留的补正时间最少）</li>
     *       <li>consultStatus 最坏情况：CONSULTING(征询中) &gt; CONSULT_OVERDUE(征询逾期) &gt;
     *           CONSULT_REPLIED(已答复) &gt; null；同步聚合 hasConsult</li>
     *       <li>revokedStatus 最坏情况：NEGO_REVOKE(协商撤销中) &gt; REVOKED(已撤销) &gt; null</li>
     *       <li>hasExtend / hasProcOrder 等关联标记按办理单如实计算</li>
     *       <li>无办理单：子状态全部置空、hasProcOrder=0（子状态均源于办理单流程）</li>
     *     </ul></li>
     *   <li>Step 2 主状态决策（保护规则，仅约束 APPLY_STATUS，不跳过 Step 1）：
     *     <ul>
     *       <li>终态锁：申请单已 REVOKED / FINISHED / CLOSED（人工兜底态）时，主状态不再被
     *           任何办理单变化覆盖</li>
     *       <li>ANSWERED 只升不降：仅当全部办理单 FINISHED 时升级为 FINISHED，否则保持
     *           ANSWERED（避免补正/征询/延期等把已答复单打回办理中）</li>
     *       <li>无办理单：主状态保持不变（保留 FORM_REVIEW 等受理环节的显式状态）</li>
     *       <li>其余场景：calcApplyMainStatus 按优先级决策（先命中先返回）；
     *           仅状态真实变化才覆盖（减少审计日志噪声与无效 UPDATE）</li>
     *     </ul></li>
     *   <li>Step 3 落库：单次 updateAggregateFields 写回全部聚合字段（含子状态与主状态，
     *       避免多次 UPDATE）</li>
     * </ol>
     *
     * <p>事务语义：方法自带 @Transactional，与状态机 Rule 同一事务，任一环节异常整体回滚，
     * 保证办理单与申请单聚合数据的一致性。
     *
     * @param applyNo 申请单号（受理编号）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rebuildApplyAggregates(String applyNo)
    {
        if (!StringUtils.hasText(applyNo))
        {
            return;
        }
        XxgkApply apply = xxgkApplyMapper.selectXxgkApplyByApplyNo(applyNo);
        if (apply == null)
        {
            return;
        }

        List<XxgkProcOrder> orders = xxgkProcOrderMapper.selectByApplyNo(applyNo);

        // ================================================================================
        // Step 0（最前置）：DEADLINE_AT 聚合 —— 取所有办理单 deadlineAt 的最大值（最坏情况优先）
        //   注意：必须放在"终态短路"之前，因为即使 ANSWERED 终态，办结归档打印信函也需要最新的截止日；
        //        同时"无办理单短路"前也要先入库，保证受理阶段 20WD 截止日能写回聚合。
        // ================================================================================
        Date maxDeadline = null;
        if (orders != null && !orders.isEmpty())
        {
            for (XxgkProcOrder p : orders)
            {
                if (p.getDeadlineAt() != null && (maxDeadline == null || p.getDeadlineAt().after(maxDeadline)))
                {
                    maxDeadline = p.getDeadlineAt();
                }
            }
        }
        boolean deadlineChanged = false;
        if (maxDeadline != null
                && (apply.getDeadlineAt() == null || Math.abs(maxDeadline.getTime() - apply.getDeadlineAt().getTime()) > 1000L))
        {
            apply.setDeadlineAt(maxDeadline);
            deadlineChanged = true;
        }

        // ======= 终态短路：REVOKED / FINISHED / CLOSED(人工兜底) 不再被任何办理单变化覆盖 =======
        //   但若 deadlineAt 刚刚更新过（延期后新截止日），先把 deadlineAt 落库再短路。
        //   ANSWERED 不在此列：全部办理单办结归档后需由 ANSWERED 升级为 FINISHED，见下方单独判断。
        String currentApplyStatus = apply.getApplyStatus();
        boolean isLockedTerminal = ApplyStatusEnum.REVOKED.getCode().equals(currentApplyStatus)
                || ApplyStatusEnum.FINISHED.getCode().equals(currentApplyStatus)
                || ApplyStatusEnum.CLOSED.getCode().equals(currentApplyStatus);
        if (isLockedTerminal)
        {
            if (deadlineChanged)
            {
                xxgkApplyMapper.updateAggregateFields(apply);
            }
            return;
        }

        // ======= ANSWERED 只升不降：仅当全部办理单已 FINISHED 时放行进入聚合（升级为 FINISHED）；
        //   否则保持 ANSWERED，避免办理单字段变化（补正/征询/延期等）把申请单打回办理中 =======
        boolean allOrdersFinished = orders != null && !orders.isEmpty()
                && orders.stream().allMatch(p -> ProcOrderStatusEnum.FINISHED.getCode().equals(p.getProcStatus()));
        if (ApplyStatusEnum.ANSWERED.getCode().equals(currentApplyStatus) && !allOrdersFinished)
        {
            if (deadlineChanged)
            {
                xxgkApplyMapper.updateAggregateFields(apply);
            }
            return;
        }

        // ======= 无办理单短路：尚未分拨司局，不重算 APPLY_STATUS（保留 FormReview 等环节的显式状态） =======
        //   同理，若 deadlineAt 有变化，先落库再短路
        if (orders == null || orders.isEmpty())
        {
            if (deadlineChanged)
            {
                xxgkApplyMapper.updateAggregateFields(apply);
            }
            return;
        }

        // ======= Step 1: 4 组子状态按"最坏情况"聚合 =======
        String aggSupp = aggregateWorstSupp(orders);
        // ★ 方案A（F-04-047）：聚合补正为 null 时，不一律清空申请单——
        //   若申请单已有 SUPP_COMPLETED，说明是受理后分拨前在申请单上发起的补正成果（此时办理单均无补正记录），
        //   必须保留，否则分拨一聚合就把补正成果冲掉了。
        //   而 WAIT_SUPP / SUPP_OVERDUE 只可能来自办理单（受理前不可能带着这两个状态走到分拨后，TransferOaRule 的
        //   WAIT_SUPP 禁分拨守卫已保证），聚合为 null 说明办理单已无对应补正（如人工调整清理），照常清空才正确。
        if (aggSupp == null && SuppStatusEnum.SUPP_COMPLETED.getCode().equals(apply.getSuppStatus()))
        {
            // 保留申请单现有补正状态与时间字段（SUPP_COMPLETED + 4 个时间 + HAS_SUPP=1），不覆盖
        }
        else
        {
            apply.setSuppStatus(aggSupp);
            apply.setHasSupp(apply.getSuppStatus() != null ? 1 : 0);
            // 聚合补正时间字段：取所有办理单中最早的 SUPP_NOTICE_AT/SUPP_NOTIFY_AT/SUPP_SUBMIT_DEADLINE（最坏情况）
            aggregateSuppTimes(apply, orders);
        }

        apply.setConsultStatus(aggregateWorstConsult(orders));
        apply.setHasConsult(apply.getConsultStatus() != null ? 1 : 0);

        apply.setRevokedStatus(aggregateWorstRevoke(orders));
        apply.setHasExtend(orders.stream().anyMatch(p -> Objects.equals(Integer.valueOf(1), p.getExtendFlag())) ? 1 : 0);
        apply.setHasProcOrder(orders.isEmpty() ? 0 : 1);

        // ======= Step 2: APPLY_STATUS 主状态按优先级决策（先命中先return） =======
        String newStatus = calcApplyMainStatus(apply, orders);

        // 只有状态真的发生变化才覆盖 applyStatus（减少审计日志噪声，避免重复UPDATE同一个值）
        if (!newStatus.equals(apply.getApplyStatus()))
        {
            apply.setApplyStatus(newStatus);
        }

        xxgkApplyMapper.updateAggregateFields(apply);
    }

    /**
     * 聚合补正时间字段到申请单（取所有办理单中最早的值，最坏情况优先）
     * - SUPP_NOTICE_AT：补正通知书发出时间（最早）
     * - SUPP_NOTIFY_AT：通知申请人时间（最早）
     * - SUPP_SUBMIT_DEADLINE：补正提交截止时间（最早，给申请人留的补正时间最少）
     * - SUPP_RECEIVE_AT / SUPP_UPLOAD_AT：申请人上传补正时间（最早，等于办理单收到补正时间）
     * 仅在存在补正办理单时更新，无补正则清空（null）
     */
    private void aggregateSuppTimes(XxgkApply apply, List<XxgkProcOrder> orders)
    {
        Date earliestNoticeAt = null;
        Date earliestNotifyAt = null;
        Date earliestSubmitDeadline = null;
        Date earliestReceiveAt = null;
        boolean hasSupp = false;
        for (XxgkProcOrder p : orders)
        {
            String s = p.getSuppStatus();
            if (s == null) continue;
            hasSupp = true;
            if (p.getSuppNoticeAt() != null)
            {
                if (earliestNoticeAt == null || p.getSuppNoticeAt().before(earliestNoticeAt))
                {
                    earliestNoticeAt = p.getSuppNoticeAt();
                }
            }
            if (p.getSuppNotifyAt() != null)
            {
                if (earliestNotifyAt == null || p.getSuppNotifyAt().before(earliestNotifyAt))
                {
                    earliestNotifyAt = p.getSuppNotifyAt();
                }
            }
            if (p.getSuppSubmitDeadline() != null)
            {
                if (earliestSubmitDeadline == null || p.getSuppSubmitDeadline().before(earliestSubmitDeadline))
                {
                    earliestSubmitDeadline = p.getSuppSubmitDeadline();
                }
            }
            if (p.getSuppReceiveAt() != null)
            {
                if (earliestReceiveAt == null || p.getSuppReceiveAt().before(earliestReceiveAt))
                {
                    earliestReceiveAt = p.getSuppReceiveAt();
                }
            }
        }
        // 仅在存在补正办理单时更新时间字段，无补正则置 null
        apply.setSuppNoticeAt(hasSupp ? earliestNoticeAt : null);
        apply.setSuppNotifyAt(hasSupp ? earliestNotifyAt : null);
        apply.setSuppSubmitDeadline(hasSupp ? earliestSubmitDeadline : null);
        // SUPP_RECEIVE_AT / SUPP_UPLOAD_AT 同语义（申请人上传时刻），取最早办理单值
        apply.setSuppReceiveAt(hasSupp ? earliestReceiveAt : null);
        apply.setSuppUploadAt(hasSupp ? earliestReceiveAt : null);
    }

    // ---------- 4 组子状态聚合工具（最坏情况优先） ----------

    /**
     * 补正子状态最坏情况：WAIT_SUPP(待补正) > SUPP_OVERDUE(补正逾期) > SUPP_COMPLETED(已补正) > null(无补正)
     */
    private String aggregateWorstSupp(List<XxgkProcOrder> orders)
    {
        boolean hasCompleted = false;
        boolean hasOverdue = false;
        for (XxgkProcOrder p : orders)
        {
            String s = p.getSuppStatus();
            if (SuppStatusEnum.WAIT_SUPP.getCode().equals(s))
            {
                return SuppStatusEnum.WAIT_SUPP.getCode();   // 最高优先级：只要一个在待补正，整体就待补正
            }
            if (SuppStatusEnum.SUPP_OVERDUE.getCode().equals(s))
            {
                hasOverdue = true;
            }
            if (SuppStatusEnum.SUPP_COMPLETED.getCode().equals(s))
            {
                hasCompleted = true;
            }
        }
        if (hasOverdue) return SuppStatusEnum.SUPP_OVERDUE.getCode();
        if (hasCompleted) return SuppStatusEnum.SUPP_COMPLETED.getCode();
        return null;
    }

    /**
     * 征询子状态最坏情况：CONSULTING(征询中) > CONSULT_OVERDUE(征询逾期) > CONSULT_REPLIED(已收到答复) > null(无征询)
     */
    private String aggregateWorstConsult(List<XxgkProcOrder> orders)
    {
        boolean hasReplied = false;
        boolean hasOverdue = false;
        for (XxgkProcOrder p : orders)
        {
            String s = p.getConsultStatus();
            if (ConsultStatusEnum.CONSULTING.getCode().equals(s))
            {
                return ConsultStatusEnum.CONSULTING.getCode();
            }
            if (ConsultStatusEnum.CONSULT_OVERDUE.getCode().equals(s))
            {
                hasOverdue = true;
            }
            if (ConsultStatusEnum.CONSULT_REPLIED.getCode().equals(s))
            {
                hasReplied = true;
            }
        }
        if (hasOverdue) return ConsultStatusEnum.CONSULT_OVERDUE.getCode();
        if (hasReplied) return ConsultStatusEnum.CONSULT_REPLIED.getCode();
        return null;
    }

    /**
     * 撤销子状态最坏情况：NEGO_REVOKE(协商撤销中) > REVOKED(已撤销) > null(未经历撤销)
     */
    private String aggregateWorstRevoke(List<XxgkProcOrder> orders)
    {
        boolean hasRevoked = false;
        for (XxgkProcOrder p : orders)
        {
            String s = p.getRevokeStatus();
            if (RevokeStatusEnum.NEGO_REVOKE.getCode().equals(s))
            {
                return RevokeStatusEnum.NEGO_REVOKE.getCode();
            }
            if (RevokeStatusEnum.REVOKED.getCode().equals(s))
            {
                hasRevoked = true;
            }
        }
        return hasRevoked ? RevokeStatusEnum.REVOKED.getCode() : null;
    }

    // ---------- 主状态 APPLY_STATUS 决策 ----------

    /**
     * 主状态 APPLY_STATUS 计算（优先级从高到低，先命中先return）
     * 注意：调用方已保证 apply 不在 {REVOKED, FINISHED, CLOSED} 锁定终态里；
     *      ANSWERED 仅当全部办理单 FINISHED 时才会进入本方法（只升不降，见 rebuildApplyAggregates）
     */
    private String calcApplyMainStatus(XxgkApply apply, List<XxgkProcOrder> orders)
    {
        String transferredCode = ProcOrderStatusEnum.TRANSFERRED.getCode();
        String processingCode  = ProcOrderStatusEnum.PROCESSING.getCode();
        String answeredCode    = ProcOrderStatusEnum.ANSWERED.getCode();
        String finishedCode    = ProcOrderStatusEnum.FINISHED.getCode();
        String revokedCode     = ProcOrderStatusEnum.REVOKED.getCode();

        List<String> procStatusList = orders.stream().map(XxgkProcOrder::getProcStatus).filter(Objects::nonNull).collect(Collectors.toList());

        // ⓪ 办理前阶段保留：当前 APPLY_STATUS 属于办理前阶段（人工干预或 FormReview 设置）时，
        //    仅在办理单实际进入流转态（TRANSFERRED/PROCESSING/ANSWERED/FINISHED/REVOKED）后才覆盖；
        //    办理单尚未流转（procStatusList 全部为空或不存在上述状态）时保留当前值，避免被聚合覆盖。
        String currentStatus = apply.getApplyStatus();
        if (isPreProcessStage(currentStatus))
        {
            boolean hasFlowing = procStatusList.stream().anyMatch(s ->
                    transferredCode.equals(s) || processingCode.equals(s)
                            || answeredCode.equals(s) || finishedCode.equals(s) || revokedCode.equals(s));
            if (!hasFlowing)
            {
                return currentStatus;
            }
        }

        // ① 补正进行中 → 主状态固定 PROCESSING（WAIT_SUPP 只作子状态，外网"需补正"由视图 OUTER_STATUS 派生）
        if (SuppStatusEnum.WAIT_SUPP.getCode().equals(apply.getSuppStatus()))
        {
            return ApplyStatusEnum.PROCESSING.getCode();
        }

        // ② 撤销协商中（NEGO_REVOKE 只是子流程，主状态保持原值不变）
        if (RevokeStatusEnum.NEGO_REVOKE.getCode().equals(apply.getRevokedStatus()))
        {
            return apply.getApplyStatus();
        }

        // ③ 所有办理单 ANSWERED → 申请单 ANSWERED（终态1）
        if (!procStatusList.isEmpty() && procStatusList.stream().allMatch(answeredCode::equals))
        {
            return ApplyStatusEnum.ANSWERED.getCode();
        }

        // ④ 所有办理单 FINISHED（全部办结归档）→ 申请单 FINISHED（内网最终态）
        if (!procStatusList.isEmpty() && procStatusList.stream().allMatch(finishedCode::equals))
        {
            return ApplyStatusEnum.FINISHED.getCode();
        }

        // ⑤ 所有办理单 REVOKED → 申请单 REVOKED（终态2）
        if (!procStatusList.isEmpty() && procStatusList.stream().allMatch(revokedCode::equals))
        {
            return ApplyStatusEnum.REVOKED.getCode();
        }

        // ⑥ 有办理单 PROCESSING → 申请单 PROCESSING（办理员已生成申请PDF，真正办理中）
        if (procStatusList.stream().anyMatch(processingCode::equals))
        {
            return ApplyStatusEnum.PROCESSING.getCode();
        }

        // ⑦ 有办理单 TRANSFERRED 且 没有任何PROCESSING → 申请单 TRANSFERRED
        //    （已分拨司局生成办理单，但办理员尚未点【生成申请单PDF】按钮）
        if (procStatusList.stream().anyMatch(transferredCode::equals))
        {
            return ApplyStatusEnum.TRANSFERRED.getCode();
        }

        // ⑧ 混合状态（有ANSWERED+FINISHED等非TRANSFERRED/PROCESSING的非全终态组合）
        //    只要还有非终态办理单未全到终态 → PROCESSING
        if (!procStatusList.isEmpty())
        {
            long terminalCount = procStatusList.stream()
                    .filter(s -> answeredCode.equals(s) || finishedCode.equals(s) || revokedCode.equals(s))
                    .count();
            if (terminalCount < procStatusList.size())
            {
                return ApplyStatusEnum.PROCESSING.getCode();
            }
        }

        // ⑨ 全部办理单均已是终态，但为混合组合（FINISHED+REVOKED / ANSWERED+REVOKED 等）
        //    口径：只要存在已答复或已办结记录，申请单对外即为 ANSWERED；全 REVOKED 已在上方 ⑤ 返回
        if (!procStatusList.isEmpty() && procStatusList.stream().allMatch(s ->
                answeredCode.equals(s) || finishedCode.equals(s) || revokedCode.equals(s)))
        {
            return ApplyStatusEnum.ANSWERED.getCode();
        }

        // 兜底（来自维修工单经验：禁止默认分支返回null/UNKNOWN，避免出现脏状态）
        // 正常流程不可达：办理单状态值全部缺失等异常数据才走到这里
        throw new IllegalStateException("无法判定APPLY_STATUS聚合结果, applyNo=" + apply.getApplyNo()
                + ", procStatusList=" + procStatusList);
    }

    /**
     * 判断状态是否属于"办理前阶段"
     * 包括：草稿、录入中、已提交、需用户修改、已受理（待分拨司局）
     * 这些状态由人工干预或形式审查设置，不应被后续聚合覆盖
     */
    private boolean isPreProcessStage(String status)
    {
        return ApplyStatusEnum.DRAFT.getCode().equals(status)
                || ApplyStatusEnum.INPUT.getCode().equals(status)
                || ApplyStatusEnum.SUBMITTED.getCode().equals(status)
                || ApplyStatusEnum.NEED_MODIFY.getCode().equals(status)
                || ApplyStatusEnum.ACCEPTED.getCode().equals(status);
    }
}
