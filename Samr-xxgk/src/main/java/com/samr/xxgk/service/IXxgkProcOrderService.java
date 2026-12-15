package com.samr.xxgk.service;

import java.util.List;
import com.samr.xxgk.domain.XxgkProcOrder;

/**
 * 政府信息公开办理单Service接口
 * 
 * @author samr
 */
public interface IXxgkProcOrderService 
{
    /**
     * 查询政府信息公开办理单
     * 
     * @param id 政府信息公开办理单主键
     * @return 政府信息公开办理单
     */
    public XxgkProcOrder selectXxgkProcOrderById(Long id);

    /**
     * 查询政府信息公开办理单列表
     * 
     * @param xxgkProcOrder 政府信息公开办理单
     * @return 政府信息公开办理单集合
     */
    public List<XxgkProcOrder> selectXxgkProcOrderList(XxgkProcOrder xxgkProcOrder);

    /**
     * 新增政府信息公开办理单
     * 
     * @param xxgkProcOrder 政府信息公开办理单
     * @return 结果
     */
    public int insertXxgkProcOrder(XxgkProcOrder xxgkProcOrder);

    /**
     * 修改政府信息公开办理单
     * 
     * @param xxgkProcOrder 政府信息公开办理单
     * @return 结果
     */
    public int updateXxgkProcOrder(XxgkProcOrder xxgkProcOrder);

    /**
     * 批量删除政府信息公开办理单
     * 
     * @param ids 需要删除的政府信息公开办理单主键集合
     * @return 结果
     */
    public int deleteXxgkProcOrderByIds(Long[] ids, String userName);

    /**
     * 删除政府信息公开办理单信息
     * 
     * @param id 政府信息公开办理单主键
     * @return 结果
     */
    public int deleteXxgkProcOrderById(Long id, String userName);

    /**
     * 查询指定年份已存在办理单的最大序号（全局）
     * 用于分拨司局对话框计算下一个文书号序号
     *
     * @param orderYear 办理年份
     * @return 最大序号，无记录时返回0
     */
    public int getMaxOrderSeqByYear(Integer orderYear);

    /**
     * 根据申请单号查询全部办理单（含补正/征询/撤销等子状态）
     * 用于补正材料上传等场景按 suppStatus 筛选目标办理单
     *
     * @param applyNo 申请单号
     * @return 办理单列表
     */
    public List<XxgkProcOrder> selectByApplyNo(String applyNo);

    /**
     * 【状态机聚合】办理单状态发生变更后，重算申请单的聚合字段并写回 XXGK_APPLY
     *
     * 聚合规则（按优先级，先命中先返回）：
     *   1. 补正子状态 WAIT_SUPP → APPLY_STATUS = PROCESSING
     *      （WAIT_SUPP 只作为子状态 SUPP_STATUS 存在，不会写入主状态；
     *        外网"需补正"由视图 V_XXGK_APPLY_USER 的 OUTER_STATUS 派生展示）
     *   2. 撤销协商中 NEGO_REVOKE → 主状态保持原值不动
     *   3. 所有办理单 ANSWERED → APPLY_STATUS = ANSWERED
     *   4. 所有办理单 FINISHED → APPLY_STATUS = FINISHED（内网最终态：全部办结归档）
     *   5. 所有办理单 REVOKED → APPLY_STATUS = REVOKED
     *      注：③④⑤ 均要求"全部"同一状态，互斥，顺序不影响结果；
     *         FINISHED 优先级高于 REVOKED，ANSWERED 与 REVOKED 同级
     *   6. 有办理单 PROCESSING → APPLY_STATUS = PROCESSING（办理员已生成PDF上传OA，真正办理中）
     *   7. 有办理单 TRANSFERRED 且无 PROCESSING → APPLY_STATUS = TRANSFERRED
     *      （已分拨但办理员尚未点【生成申请单PDF】；TRANSFERRED+ANSWERED 混合也落此条 → TRANSFERRED）
     *   8. 仍有非终态办理单未全部到终态 → PROCESSING
     *   9. 全为终态但为混合组合（如 FINISHED+ANSWERED、ANSWERED+REVOKED）→ ANSWERED
     *  10. 无办理单（尚未分拨司局）→ 短路返回，不重算主状态
     *      （保留形式审查/受理环节显式设置的状态，如 ACCEPTED，不会自动置 ACCEPTED）
     *
     * 终态保护：APPLY_STATUS 已在 {REVOKED, FINISHED, CLOSED(人工维护兜底)} 时直接短路不覆盖；
     *          ANSWERED 只升不降——仅当全部办理单已 FINISHED 时升级为 FINISHED，其余情况保持 ANSWERED
     *
     * 同时回写子状态（最坏情况聚合）：SUPP_STATUS / CONSULT_STATUS / REVOKED_STATUS
     * 以及 4 个标记位：HAS_SUPP / HAS_CONSULT / HAS_EXTEND / HAS_PROC_ORDER
     *
     * @param applyNo 申请受理单号
     */
    void rebuildApplyAggregates(String applyNo);
}
