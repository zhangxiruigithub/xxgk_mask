package com.samr.xxgk.mapper;

import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.vo.XxgkApplyUserVO;
import com.samr.xxgk.domain.vo.XxgkApplyWorkbenchVO;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 政府信息公开申请受理单 Mapper接口
 *
 * @author samr
 */
public interface XxgkApplyMapper
{
    /**
     * 查询申请受理单
     *
     * @param id 申请受理单主键
     * @return 申请受理单
     */
    public XxgkApply selectXxgkApplyById(Long id);

    /**
     * 根据申请单号查询申请受理单
     *
     * @param applyNo 申请单号
     * @return 申请受理单
     */
    public XxgkApply selectXxgkApplyByApplyNo(String applyNo);

    /**
     * 查询申请受理单列表
     *
     * @param xxgkApply 申请受理单
     * @return 申请受理单集合
     */
    public List<XxgkApply> selectXxgkApplyList(XxgkApply xxgkApply);

    /**
     * 新增申请受理单
     *
     * @param xxgkApply 申请受理单
     * @return 结果
     */
    public int insertXxgkApply(XxgkApply xxgkApply);

    /**
     * 修改申请受理单
     *
     * @param xxgkApply 申请受理单
     * @return 结果
     */
    public int updateXxgkApply(XxgkApply xxgkApply);

    /**
     * 删除申请受理单
     *
     * @param id 申请受理单主键
     * @return 结果
     */
    public int deleteXxgkApplyById(@Param("id")  Long id, @Param("updateBy") String updateBy);

    /**
     * 批量删除申请受理单
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXxgkApplyByIds(@Param("ids") Long[] ids, @Param("updateBy") String updateBy);

    /**
     * 根据ID查询申请受理单（含已删除记录，仅用于测试验证逻辑删除）
     *
     * @param id 申请受理单主键
     * @return 申请受理单（含已删除）
     */
    public XxgkApply selectXxgkApplyByIdIncludeDeleted(Long id);

    /**
     * 仅更新申请单的聚合字段（状态机 rebuildApplyAggregates 专用）
     * 更新列：apply_status / supp_status / consult_status / revoked_status
     *       / has_supp / has_consult / has_extend / has_proc_order
     *       + update_time + update_by
     *
     * @param xxgkApply 申请受理单（需带 applyNo）
     * @return 影响行数
     */
    public int updateAggregateFields(XxgkApply xxgkApply);

    /**
     * 轻量级状态更新：仅更新 APPLY_STATUS（状态机 Rule 直接改主状态用，如 DRAFT→SUBMITTED）
     *
     * @param applyNo 申请单号
     * @param applyStatus 新状态（ApplyStatusEnum.code）
     * @param updateBy 操作人
     * @return 影响行数
     */
    public int updateStatusByApplyNo(@Param("applyNo") String applyNo,
                                     @Param("applyStatus") String applyStatus,
                                     @Param("updateBy") String updateBy);

    /**
     * 轻量级撤销标记更新：仅更新 REVOKED_STATUS
     * 受理前撤回后，聚合会按办理单把 revoked_status 推导为空，此处显式回填"已撤销"标记以保留原语义
     *
     * @param applyNo 申请单号
     * @param revokedStatus 撤销状态（RevokeStatusEnum.code）
     * @param updateBy 操作人
     * @return 影响行数
     */
    public int updateRevokedStatusByApplyNo(@Param("applyNo") String applyNo,
                                            @Param("revokedStatus") String revokedStatus,
                                            @Param("updateBy") String updateBy);

    /**
     * 轻量级受理信息更新：仅更新 ACCEPT_AT（受理日）+ DEADLINE_AT（办结时限）
     * 形式审查通过（FORMAL_REVIEW_PASS）时，状态走 updateStatusByApplyNo，受理日/办结时限走本方法。
     * 两个值均来自工作日历表（DATE 列，00:00:00），即 yyyy-MM-dd 不带时分秒。
     *
     * @param applyNo 申请单号
     * @param acceptAt 受理日
     * @param deadlineAt 办结时限（受理日后20个工作日）
     * @param updateBy 操作人
     * @return 影响行数
     */
    public int updateAcceptInfoByApplyNo(@Param("applyNo") String applyNo,
                                         @Param("acceptAt") Date acceptAt,
                                         @Param("deadlineAt") Date deadlineAt,
                                         @Param("updateBy") String updateBy);

    /**
     * 查询内网管理员工作台台账列表（查视图 V_XXGK_WORKBENCH）
     * 返回 XxgkApplyWorkbenchVO：含 innerStatus/remainDays/isExpired/aboutExpire/按钮位等派生列
     *
     * @param query 查询条件（APPLY_NO/INNER_STATUS/APPLICANT_NAME/IS_EXPIRED/REMAIN_DAYS范围/时间范围等）
     *              属性名需和视图列名一一对应（驼峰->下划线映射由ResultMap负责）
     *              注意：参数类型为 VO 本身，因为查询条件可能包含派生列（如 innerStatus/applicantName）
     * @return 符合条件的台账行
     */
    public List<XxgkApplyWorkbenchVO> selectWorkbenchList(XxgkApplyWorkbenchVO query);

    /**
     * 查询内网工作台详情（查视图 V_XXGK_WORKBENCH）
     * 返回 XxgkApplyWorkbenchVO：含 innerStatus/remainDays/按钮位等派生列
     *
     * @param id 申请受理单主键
     * @return 工作台台账详情（含 canXxx 按钮位）
     */
    public XxgkApplyWorkbenchVO selectWorkbenchById(Long id);

    /**
     * 工作台统计：全量未办结申请按 inner_status / 优先级 / 子状态分组计数
     * 返回 List<Map>，每条含 STAT_KEY 和 CNT，Service 层聚合成 statCounts Map
     * 统计口径：V_XXGK_WORKBENCH 视图 + APPLY_STATUS != 'FINISHED'
     *
     * @param query 查询条件（共享列表的 keyword/applySource/时间范围 等）
     * @return 分组计数行 [ {STAT_KEY: 'INPUT', CNT: 2}, ... ]
     */
    public List<java.util.Map<String, Object>> selectWorkbenchStatCounts(XxgkApplyWorkbenchVO query);

    /**
     * 查询外网用户-我的申请列表（查视图 V_XXGK_APPLY_USER，按 APPLICANT_UID 限权）
     * 返回 XxgkApplyUserVO：含 outerStatus/canEdit/canSubmit/canDelete/canUploadSupp/canRevoke 等派生列
     *
     * @param query 查询条件（必须带 applicantUid = 当前登录人UID；可选 outerStatus/APPLY_NO范围/时间范围等）
     *              注意：参数类型为 VO 本身，因为查询条件可能包含派生列（如 outerStatus）
     * @return 符合条件的用户申请行
     */
    public List<XxgkApplyUserVO> selectUserApplyList(XxgkApplyUserVO query);

    /**
     * 外网用户查看自己的申请详情（查视图 V_XXGK_APPLY_USER，按ID+UID查询）
     * 返回 XxgkApplyUserVO：含 outerStatus/canEdit/canSubmit/canDelete/canUploadSupp/canRevoke 等派生列
     *
     * @param id 申请受理单主键
     * @param applicantUid 当前登录用户UID（限权，防止越权查看他人申请）
     * @return 用户申请详情
     */
    public XxgkApplyUserVO selectUserApplyById(@Param("id") Long id, @Param("createBy") String createBy);

    /**
     * 统计指定用户（createBy）当前 DRAFT 状态的草稿数量
     * 用于"草稿上限 10 条"硬校验（新建草稿 + 撤回回退草稿 均需拦截）
     *
     * 统计口径：CREATE_BY = #{createBy} AND APPLY_STATUS = 'DRAFT' AND DELETED_FLG = 0
     *   撤回到草稿的申请也算入——用户视角就是"我有几条草稿"
     *
     * @param createBy 用户标识（系统框架 username：SSO 用户 = "sso_" + ssoUserId）
     * @return DRAFT 状态的草稿数量
     */
    public int countDraftsByCreateBy(@Param("createBy") String createBy);
}
