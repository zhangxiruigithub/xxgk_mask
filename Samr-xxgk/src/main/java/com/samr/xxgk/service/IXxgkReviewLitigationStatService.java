package com.samr.xxgk.service;

import com.samr.xxgk.domain.XxgkReviewLitigationStat;

import java.util.List;

/**
 * 复议诉讼统计表 Service接口
 *
 * @author samr
 */
public interface IXxgkReviewLitigationStatService {

    /**
     * 查询复议诉讼统计
     *
     * @param id 复议诉讼统计主键
     * @return 复议诉讼统计
     */
    XxgkReviewLitigationStat selectXxgkReviewLitigationStatById(Long id);

    /**
     * 根据周期编码查询复议诉讼统计
     *
     * @param statPeriodCode 周期编码
     * @return 复议诉讼统计
     */
    XxgkReviewLitigationStat selectXxgkReviewLitigationStatByPeriodCode(String statPeriodCode);

    /**
     * 查询复议诉讼统计列表
     *
     * @param xxgkReviewLitigationStat 复议诉讼统计
     * @return 复议诉讼统计集合
     */
    List<XxgkReviewLitigationStat> selectXxgkReviewLitigationStatList(XxgkReviewLitigationStat xxgkReviewLitigationStat);

    /**
     * 新增复议诉讼统计
     *
     * @param xxgkReviewLitigationStat 复议诉讼统计
     * @return 结果
     */
    int insertXxgkReviewLitigationStat(XxgkReviewLitigationStat xxgkReviewLitigationStat);

    /**
     * 修改复议诉讼统计
     *
     * @param xxgkReviewLitigationStat 复议诉讼统计
     * @return 结果
     */
    int updateXxgkReviewLitigationStat(XxgkReviewLitigationStat xxgkReviewLitigationStat);

    /**
     * 批量删除复议诉讼统计
     *
     * @param ids 需要删除的复议诉讼统计主键集合
     * @param updateBy 更新者
     * @return 结果
     */
    int deleteXxgkReviewLitigationStatByIds(Long[] ids, String updateBy);

    /**
     * 删除复议诉讼统计信息
     *
     * @param id 复议诉讼统计主键
     * @param updateBy 更新者
     * @return 结果
     */
    int deleteXxgkReviewLitigationStatById(Long id, String updateBy);

    /**
     * 校验周期编码是否唯一
     *
     * @param statPeriodCode 周期编码
     * @return 结果
     */
    boolean checkStatPeriodCodeUnique(String statPeriodCode);
}
