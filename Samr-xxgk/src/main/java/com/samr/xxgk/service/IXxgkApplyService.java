package com.samr.xxgk.service;

import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.dto.XxgkApplyDto;
import com.samr.xxgk.domain.vo.XxgkApplyUserVO;
import com.samr.xxgk.domain.vo.XxgkApplyWorkbenchVO;
import java.util.List;
import java.util.Map;

/**
 * 政府信息公开申请受理单 Service接口
 *
 * @author samr
 */
public interface IXxgkApplyService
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
     * 内网工作台台账列表查询（查视图 V_XXGK_WORKBENCH）
     * 返回 XxgkApplyWorkbenchVO：含 innerStatus/remainDays/isExpired/aboutExpire/按钮位 等派生列
     *
     * @param query 查询条件（innerStatus/applyNo/applicantName/isExpired/aboutExpire/remainDays/时间范围）
     * @return 台账行
     */
    public List<XxgkApplyWorkbenchVO> selectWorkbenchList(XxgkApplyWorkbenchVO query);

    /**
     * 查询内网工作台详情（查视图 V_XXGK_WORKBENCH）
     *
     * @param id 申请受理单主键
     * @return 工作台台账详情 VO（含 canXxx 按钮位）
     */
    public XxgkApplyWorkbenchVO selectWorkbenchById(Long id);

    /**
     * 工作台统计：全量未办结申请的多维度分组计数
     * 返回 List<Map<STAT_KEY, CNT>>，Service 层聚合成 statCounts Map
     */
    public java.util.List<java.util.Map<String, Object>> selectWorkbenchStatCounts(XxgkApplyWorkbenchVO query);

    /**
     * 外网用户"我的申请"列表查询（查视图 V_XXGK_APPLY_USER，限UID）
     * 返回 XxgkApplyUserVO：含 outerStatus/canEdit/canSubmit/canDelete/canUploadSupp/canRevoke 等派生列
     *
     * @param query 查询条件（必须含 applicantUid；可选 outerStatus/applyNo/时间范围）
     * @return 用户申请行
     */
    public List<XxgkApplyUserVO> selectUserApplyList(XxgkApplyUserVO query);

    /**
     * 外网用户查看自己的申请详情（查视图 V_XXGK_APPLY_USER，限UID）
     * 返回 XxgkApplyUserVO：含 outerStatus/canEdit/canSubmit/canDelete/canUploadSupp/canRevoke 等派生列
     *
     * @param id 申请受理单主键
     * @param createBy 当前登录用户UID（限权）
     * @return 用户申请详情
     */
    public XxgkApplyUserVO selectUserApplyById(Long id, String createBy);

    /**
     * 新增申请受理单
     *
     * @param xxgkApply 申请受理单
     * @return 结果
     */
    public int insertXxgkApply(XxgkApply xxgkApply);

    /**
     * 新增申请受理单(含文件元数据)
     * 事务内:
     *   1. 创建申请记录,生成applyNo
     *   2. 写入证件照附件,回填attachId到 natureIdcardFront/Back
     *   3. 批量写入申请附件
     *
     * @param applyDto 申请DTO(含文件元数据列表)
     * @return 结果
     */
    public int insertXxgkApplyWithFiles(XxgkApplyDto applyDto);

    /**
     * 修改申请受理单
     *
     * @param xxgkApply 申请受理单
     * @return 结果
     */
    public int updateXxgkApply(XxgkApply xxgkApply);

    /**
     * 修改申请受理单(含文件操作)
     * 支持软删除被移除的附件(DELETED_FLG=1)
     *
     * @param applyDto 申请受理单DTO(含deletedAttachIds)
     * @return 结果
     */
    public int updateXxgkApplyWithFiles(XxgkApplyDto applyDto);

    /**
     * 批量删除申请受理单
     *
     * @param ids 需要删除的申请受理单主键集合
     * @return 结果
     */
    public int deleteXxgkApplyByIds(Long[] ids, String updateBy);

    /**
     * 删除申请受理单信息
     *
     * @param id 申请受理单主键
     * @return 结果
     */
    public int deleteXxgkApplyById(Long id, String updateBy);

    /**
     * 申请人上传补正材料确认提交
     * 业务校验：申请单状态 PROCESSING + supp_status WAIT_SUPP，且仅有一个 WAIT_SUPP 办理单
     * 校验通过后触发 UPLOAD_SUPPLEMENT_MATERIAL 状态机：
     *   - 办理单 SUPP_STATUS → SUPP_COMPLETED，写入 SUPP_RECEIVE_AT
     *   - 申请单聚合 SUPP_RECEIVE_AT / SUPP_UPLOAD_AT
     *   - 状态机内部 processOaAttachments 转正 valid temp 附件 + 软删已删除的
     *
     * 当前阶段仅支持单个 WAIT_SUPP 办理单，多个办理单场景后续支持
     *
     * @param apply      申请
     * @param extraParams  附件处理参数（validAttachIds/deletedAttachIds/attachType/attachSource）
     */
    void uploadSuppMaterial(XxgkApply apply, Map<String, Object> extraParams);


}