// =============================================
// 2. Mapper Interface: XxgkProcOrderMapper.java
// 路径: com/samr/xxgk/mapper/XxgkProcOrderMapper.java
// =============================================
package com.samr.xxgk.mapper;

import java.util.List;
import com.samr.xxgk.domain.XxgkProcOrder;
import org.apache.ibatis.annotations.Param;

/**
 * 政府信息公开办理单Mapper接口
 * 
 * @author samr
 * @date 2023-10-27
 */
public interface XxgkProcOrderMapper 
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
     * 删除政府信息公开办理单
     * 
     * @param id 政府信息公开办理单主键
     * @return 结果
     */
    public int deleteXxgkProcOrderById(@Param("id") Long id, @Param("updateBy") String updateBy);

    /**
     * 批量删除政府信息公开办理单
     * 
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXxgkProcOrderByIds(@Param("ids") Long[] ids, @Param("updateBy") String updateBy);

    /**
     * 根据ID查询办理单（包含已逻辑删除的记录）
     * 用于逻辑删除断言验证
     * 
     * @param id 办理单主键
     * @return 办理单
     */
    public XxgkProcOrder selectXxgkProcOrderByIdIncludeDeleted(Long id);

    /**
     * 根据申请单号查询该申请下所有办理单（聚合用）
     *
     * @param applyNo 申请受理单号
     * @return 办理单集合（不包含已逻辑删除）
     */
    public List<XxgkProcOrder> selectByApplyNo(String applyNo);

    /**
     * 根据办理单号查询单条办理单（状态机 evaluate 用）
     *
     * @param orderNo 办理单号
     * @return 办理单（不包含已逻辑删除）
     */
    public XxgkProcOrder selectByOrderNo(String orderNo);

    /**
     * 批量新增办理单（TransferOaRule 分拨到多个司局时一次插多条）
     *
     * @param orders 办理单集合（各字段已赋好值）
     * @return 插入总行数
     */
    public int batchInsertProcOrders(List<XxgkProcOrder> orders);

    /**
     * 查询指定年份已存在办理单的最大序号（全局，非按申请单隔离）
     * 用于分拨司局对话框计算下一个文书号序号
     *
     * @param orderYear 办理年份
     * @return 最大序号，无记录时返回0
     */
    public int selectMaxOrderSeqByYear(Integer orderYear);

    /**
     * 统计同年同序号的办理单数量（人工调整文书序号的唯一性校验）
     *
     * 排除当前办理单自身（excludeOrderNo），DELETED_FLG=0 与分拨取 MAX 口径一致：
     * 已删除单据占用的序号视为仍被占用，避免调整后对账口径不一致。
     *
     * @param orderYear 办理年份
     * @param orderSeq 目标序号
     * @param excludeOrderNo 排除的办理单号（被调整单自身）
     * @return 冲突数量（>0 表示序号已被占用）
     */
    public int countYearSeqConflict(@Param("orderYear") Integer orderYear,
                                    @Param("orderSeq") Integer orderSeq,
                                    @Param("excludeOrderNo") String excludeOrderNo);
}