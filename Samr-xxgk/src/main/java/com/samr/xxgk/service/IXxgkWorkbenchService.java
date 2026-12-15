package com.samr.xxgk.service;

import java.util.List;
import java.util.Map;
import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.vo.XxgkApplyWorkbenchVO;

/**
 * 工作台 Service接口
 * 工作台为复合视图，复用已有申请受理单、办理单、附件Service
 *
 * @author samr
 */
public interface IXxgkWorkbenchService
{
    /**
     * 查询工作台列表（查视图 V_XXGK_WORKBENCH）
     * 返回 XxgkApplyWorkbenchVO：含 innerStatus/remainDays/isExpired/aboutExpire/按钮位 等派生列
     *
     * @param xxgkApply 申请受理单查询条件（innerStatus/applyNo/applicantName/isExpired/aboutExpire/remainDays/时间范围）
     * @return 工作台台账行
     */
    public List<XxgkApplyWorkbenchVO> selectWorkbenchList(XxgkApplyWorkbenchVO xxgkApply);

    /**
     * 工作台统计：全量未办结申请的多维度分组计数
     * 统计口径：V_XXGK_WORKBENCH 视图 + APPLY_STATUS != 'FINISHED'
     * 返回 Map，key = stat-card key（如 INPUT/SUBMITTED/ABOUT_EXPIRED/'9' 等），value = 数量
     *
     * @param xxgkApply 查询条件（keyword/applySource 等，与列表共享）
     * @return statCounts Map
     */
    public Map<String, Integer> selectStatCounts(XxgkApplyWorkbenchVO xxgkApply);

    /**
     * 查询工作台详细（含申请人信息、关联办理单信息、附件列表）
     *
     * @param id 申请受理单主键
     * @return Map包含：apply(申请受理单)、procOrders(办理单列表)、attachs(附件列表)
     */
    public Map<String, Object> selectWorkbenchById(Long id);

    /**
     * 修改工作台（仅备注、答复方式等补充字段）
     *
     * @param xxgkApply 申请受理单
     * @return 结果
     */
    public int updateWorkbench(XxgkApply xxgkApply);
}
