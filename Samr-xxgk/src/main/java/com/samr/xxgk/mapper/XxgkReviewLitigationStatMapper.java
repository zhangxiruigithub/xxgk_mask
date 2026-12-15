package com.samr.xxgk.mapper;

import com.samr.xxgk.domain.XxgkReviewLitigationStat;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 复议诉讼统计表 Mapper接口
 *
 * @author samr
 */
public interface XxgkReviewLitigationStatMapper {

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
     * 删除复议诉讼统计
     *
     * @param id 复议诉讼统计主键
     * @param updateBy 更新者
     * @return 结果
     */
    int deleteXxgkReviewLitigationStatById(@Param("id") Long id, @Param("updateBy") String updateBy);

    /**
     * 批量删除复议诉讼统计
     *
     * @param ids 需要删除的数据主键集合
     * @param updateBy 更新者
     * @return 结果
     */
    int deleteXxgkReviewLitigationStatByIds(@Param("ids") Long[] ids, @Param("updateBy") String updateBy);

    /**
     * 校验周期编码是否唯一
     *
     * @param statPeriodCode 周期编码
     * @return 结果
     */
    int checkStatPeriodCodeUnique(@Param("statPeriodCode") String statPeriodCode);

    /**
     * 根据ID查询复议诉讼统计（包含已逻辑删除的记录）
     * 用于验证逻辑删除生效：deletedFlg=1, deletedAt不为空
     *
     * @param id 复议诉讼统计ID
     * @return 复议诉讼统计（含已删除）
     */
    XxgkReviewLitigationStat selectXxgkReviewLitigationStatByIdIncludeDeleted(Long id);
}
