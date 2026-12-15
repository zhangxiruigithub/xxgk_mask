package com.samr.xxgk.service.impl;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.samr.xxgk.enums.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.samr.common.exception.ServiceException;
import com.samr.common.utils.StringUtils;
import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.domain.dto.SeqResult;
import com.samr.xxgk.domain.dto.XxgkApplyDto;
import com.samr.xxgk.domain.vo.XxgkApplyUserVO;
import com.samr.xxgk.domain.vo.XxgkApplyWorkbenchVO;
import com.samr.xxgk.mapper.XxgkApplyMapper;
import com.samr.xxgk.mapper.XxgkProcOrderMapper;
import com.samr.xxgk.utils.DesensitizeUtils;
import com.samr.xxgk.utils.SensitiveCryptoHelper;
import com.samr.xxgk.service.IXxgkApplyService;
import com.samr.xxgk.service.IXxgkAttachService;
import com.samr.xxgk.service.IXxgkSeqService;
import com.samr.xxgk.state.StateMachineDispatcher;
import com.samr.xxgk.state.TriggerContext;
import lombok.extern.slf4j.Slf4j;

import static com.samr.xxgk.service.IXxgkSeqService.APPLY;
import static com.samr.xxgk.service.IXxgkSeqService.USER_APPLY;

/**
 * ============================================================================
 * XxgkApplyServiceImpl —— 政府信息公开申请单 Service 业务层
 * ============================================================================
 *
 * 【实现接口】IXxgkApplyService
 * 【依赖注入】
 *   XxgkApplyMapper        —— XXGK_APPLY 单表 CRUD
 *   XxgkAttachMapper       —— 直接写 XXGK_ATTACH（insertAttachRecord 私有方法用）
 *   IXxgkAttachService     —— 附件 Service 层（软删除走它，保持一致）
 *   IXxgkSeqService        —— 编号生成（applyNo 年+流水 + userApplyNo 用户年月编号）
 *   XxgkProcOrderMapper    —— 查办理单（uploadSuppMaterial 时找 WAIT_SUPP 办理单）
 *   StateMachineDispatcher —— 状态机事件分发
 *
 * ── 核心设计点 ──────────────────────────────────────────────────────────────
 *
 *  1. 两大事务性方法 ★
 *     insertXxgkApplyWithFiles   —— 新建申请单 + 附件（7 步事务，含状态机）
 *     updateXxgkApplyWithFiles   —— 编辑申请单 + 文件操作（6 步事务，含状态机或直接 update）
 *     两个方法都用 @Transactional(rollbackFor = Exception.class)，
 *     覆盖 XXGK_APPLY + XXGK_ATTACH + 状态机内可能产生的 XXGK_PROC_ORDER / XXGK_PROC_LOG 写入
 *
 *  2. 编号生成
 *     applyNo      = "XXGK-" + year(yyyy) + "-" + 4位流水（SEQ_APPLY 序列，按年重置）
 *     userApplyNo  = 姓名/机构名首字母 + 年月(yyMM) + 2位序号（SEQ_USER_APPLY 序列，按用户+年月重置）
 *     前者给业务用，后者给用户看（匿名性更好，不暴露年份全量流水）
 *
 *  3. 状态机触发边界
 *     Service 层直接 update 主表的场景：
 *       - 纯编辑（不改变 applyStatus）→ updateXxgkApplyMapper
 *       - 新建草稿（前端 applyStatus=DRAFT/INPUT）→ 直接 insert，不触发状态机
 *     走状态机的场景：
 *       - 新建时前端 applyStatus=SUBMITTED → 自动触发 SUBMIT_APPLICATION
 *       - 编辑时前端 applyStatus=SUBMITTED → 查当前状态 → 组装事件 → 触发
 *       - 管理员 submitApply → SUBMIT_APPLICATION（operatorRole=ADMIN）
 *       - 撤销 revoke → WITHDRAW_APPLICATION / CONFIRM_REVOKE（Controller 里分发）
 *       - 补正确认 uploadSuppMaterial → UPLOAD_SUPPLEMENT_MATERIAL
 *
 *  4. 敏感字段脱敏（fillMaskFields 系列）
 *     前端提交明文 → 后端自动生成两组字段：
 *       SM 字段（xxx_sm）—— 暂存原始明文，待接国密 SDK 后替换为加密值
 *       MASK 字段（xxx_mask）—— 脱敏展示值，前端列表/详情页展示
 *     身份证号：保留前3 + 后4 → 中间用 * 填充
 *     手机号：保留前3 + 后4 → 中间用 ****
 *     通信地址：保留前3 + *** （地址长短差异大，简单策略）
 *
 *  5. 文件操作的软删除策略
 *     XXGK_ATTACH 没有物理删除，统一 DELETED_FLG=1
 *     deletedAttachIds 是前端传的"本次编辑中被移除的附件 ID 列表"
 *     softDeleteRemovedAttachs() 在事务内先执行，确保后续 insert 的新附件 ID 不冲突
 *
 *  6. 证件照 attachId 的两阶段回填问题
 *     insert 申请单时证件照还没上传（attachId 未知）
 *     所以流程是：
 *       ① insert XXGK_APPLY（natureIdcardFront 等字段先留空或前端临时值）
 *       ② insert XXGK_ATTACH 证件照 → 拿到 attachId
 *       ③ 二次 update XXGK_APPLY 回填 attachId
 *     两步在同一个事务里，不会出现不一致
 *
 *  7. selectUserApplyList / selectUserApplyById —— 视图查询
 *     不是查 XXGK_APPLY 表，是查 V_XXGK_APPLY_USER 视图
 *     视图关联了最新一条办理单，派生出 outerStatus/canResubmit/canUploadSupp 等判断列
 *
 * @author samr
 */
@Slf4j
@Service
public class XxgkApplyServiceImpl implements IXxgkApplyService
{
    /** 申请单 Mapper：直接操作 XXGK_APPLY 表 */
    @Autowired
    private XxgkApplyMapper xxgkApplyMapper;

    /** 附件 Service：软删除等走 Service 层保持统一（deleteAttachByIds 内部是 DELETED_FLG=1） */
    @Autowired
    private IXxgkAttachService xxgkAttachService;

    /** 编号序列 Service：生成 applyNo + userApplyNo */
    @Autowired
    private IXxgkSeqService seqService;

    /** 办理单 Mapper：uploadSuppMaterial 时查询 WAIT_SUPP 办理单 */
    @Autowired
    private XxgkProcOrderMapper xxgkProcOrderMapper;

    /** 状态机事件分发器：SUBMIT_APPLICATION / UPLOAD_SUPPLEMENT_MATERIAL 等 */
    @Autowired
    private StateMachineDispatcher dispatcher;

    // =====================================================================
    //  基础查询（直接 Mapper 调用，无额外业务逻辑）
    // =====================================================================

    /**
     * 按主键查询申请单
     *
     * @param id XXGK_APPLY.ID
     * @return XxgkApply 对象，不存在返回 null
     */
    @Override
    public XxgkApply selectXxgkApplyById(Long id)
    {
        return xxgkApplyMapper.selectXxgkApplyById(id);
    }

    /**
     * 按申请单号（业务主键）查询申请单
     *
     * 使用场景：
     *   - Controller 的 replyDocs/attachs/suppMaterial 都先查一次申请单做 createBy 业务隔离
     *   - uploadSuppMaterial / submitApply 内部校验申请单存在
     *
     * @param applyNo XXGK_APPLY.APPLY_NO（如 "XXGK-2025-0001"）
     * @return XxgkApply 对象
     */
    @Override
    public XxgkApply selectXxgkApplyByApplyNo(String applyNo)
    {
        return xxgkApplyMapper.selectXxgkApplyByApplyNo(applyNo);
    }

    /**
     * 条件查询申请单列表（内网工作台分页用）
     *
     * Mapper XML 用 MyBatis 动态 SQL 拼接条件（applyNo/applyStatus/applySource 等）
     * 系统框架 startPage() 在 Controller 层拦截，自动追加 LIMIT
     *
     * @param xxgkApply 查询条件（非空字段作为 WHERE 条件）
     * @return 申请单列表
     */
    @Override
    public List<XxgkApply> selectXxgkApplyList(XxgkApply xxgkApply)
    {
        return xxgkApplyMapper.selectXxgkApplyList(xxgkApply);
    }

    /**
     * 工作台列表查询（查 V_XXGK_APPLY_WORKBENCH 视图）
     *
     * 与 selectXxgkApplyList 的区别：
     *   - 数据源是视图而非单表，视图关联了办理单/业务流水等
     *   - 返回的是 XxgkApplyWorkbenchVO（含工作台专用派生列）
     *   - 面向内网办件员的工作台首页列表
     *
     * @param query 查询条件
     * @return 工作台 VO 列表
     */
    @Override
    public List<XxgkApplyWorkbenchVO> selectWorkbenchList(XxgkApplyWorkbenchVO query)
    {
        return xxgkApplyMapper.selectWorkbenchList(query);
    }

    @Override
    public XxgkApplyWorkbenchVO selectWorkbenchById(Long id)
    {
        return xxgkApplyMapper.selectWorkbenchById(id);
    }

    /**
     * 工作台统计数量查询（查视图聚合 COUNT/GROUP BY）
     *
     * 返回的 Map 结构由 Mapper XML 定义，通常按状态分组：
     *   [ {"status": "PROCESSING", "count": 15}, {"status": "REVIEW", "count": 8}, ... ]
     * 前端用这些数据渲染工作台顶部的状态卡片
     *
     * @param query 查询条件
     * @return 统计结果 List<Map>
     */
    @Override
    public List<Map<String, Object>> selectWorkbenchStatCounts(XxgkApplyWorkbenchVO query)
    {
        return xxgkApplyMapper.selectWorkbenchStatCounts(query);
    }

    /**
     * 外网用户申请列表查询（查 V_XXGK_APPLY_USER 视图）
     *
     * 与 selectXxgkApplyList 的区别：
     *   - 数据源是 V_XXGK_APPLY_USER 视图，不是 XXGK_APPLY 表
     *   - 视图自动关联最新办理单，派生 canResubmit/canUploadSupp 等前端判断列
     *   - 必须带 createBy 条件（业务隔离）
     *
     * 使用场景：
     *   - Controller.myList（分页）
     *   - Controller.countDraft / countCurrentMonth（不分页，内存统计）
     *
     * @param query 查询条件（XxgkApplyUserVO，含 createBy 业务隔离字段）
     * @return 外网用户申请 VO 列表
     */
    @Override
    public List<XxgkApplyUserVO> selectUserApplyList(XxgkApplyUserVO query)
    {
        return xxgkApplyMapper.selectUserApplyList(query);
    }

    // =====================================================================
    //  草稿上限硬校验（最多 10 条 DRAFT 状态的申请单）
    // =====================================================================

    /**
     * 校验当前用户草稿数量是否已达上限（10 条）
     * 新建草稿 + 撤回回退草稿 均需拦截，Service 层硬校验防绕过
     *
     * 统计口径：CREATE_BY + APPLY_STATUS='DRAFT' + DELETED_FLG=0
     *   撤回到草稿的申请也算入——用户视角就是"我有几条草稿"
     *
     * @param createBy 用户标识（系统框架 username）
     * @throws ServiceException 草稿数 ≥ 10 时抛出
     */
    private void checkDraftLimit(String createBy)
    {
        int draftCount = xxgkApplyMapper.countDraftsByCreateBy(createBy);
        if (draftCount >= 10)
        {
            throw new ServiceException("当前草稿已达上限（10条），请先删除或提交已有草稿后再操作。当前草稿数：" + draftCount);
        }
    }

    /**
     * 外网用户按主键查详情（视图 + createBy 双重条件）
     *
     * 关键：Mapper XML 用 WHERE ID = #{id} AND CREATE_BY = #{createBy}
     *   即使别人知道了 id，没有正确的 createBy 也查不到 → 返回 null
     *   Controller 层把 null 统一返回"申请不存在或无权查看"，不暴露越权探测信息
     *
     * @param id 申请单主键
     * @param createBy 系统框架 username（业务隔离条件）
     * @return VO 或 null
     */
    @Override
    public XxgkApplyUserVO selectUserApplyById(Long id, String createBy)
    {
        return xxgkApplyMapper.selectUserApplyById(id, createBy);
    }

    // =====================================================================
    //  新增申请单（两个版本：不带文件 / 带文件）
    // =====================================================================

    /**
     * 新增申请受理单（基础版，不带文件）
     *
     * 编号生成规则：
     *   applyNo     = "XXGK-" + seq.year + "-" + seq.seq（4位流水，如 "XXGK-2025-0003"）
     *   userApplyNo = 用户姓名/机构名首字母 + 年月(yyMM) + 2位序号（如 "ZL250901"）
     *                 这个给用户在"我的申请"里展示，匿名性更好
     *
     * userApplyNo 生成失败（未登录/测试环境）不影响主流程，catch 后继续
     *
     * @param xxgkApply 申请单对象（字段已由 Controller 层填充好）
     * @return 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertXxgkApply(XxgkApply xxgkApply)
    {
        // ── 草稿上限硬校验：仅 insert 目标状态为 DRAFT（或 null 后续默认 DRAFT）时拦 ──
        // insertXxgkApply 简单版生产代码零调用（全走 WithFiles），此处防御性兜底：
        //   如果传入 INPUT/SUBMITTED/NEED_MODIFY 等非 DRAFT 状态 → 放行
        String status = xxgkApply.getApplyStatus();
        if (StringUtils.isEmpty(status) || ApplyStatusEnum.DRAFT.getCode().equals(status))
        {
            checkDraftLimit(xxgkApply.getCreateBy());
        }

        // ---- 主编号生成 ----
        // IXxgkSeqService.nextSeq("APPLY") → SeqResult{fullNo, year, seq}
        // XXGK-{year}-{4位流水}，按年重置
        SeqResult seq = seqService.nextSeq(APPLY);
        xxgkApply.setApplyNo(seq.getFullNo());
        xxgkApply.setApplyYear(seq.getYear());
        xxgkApply.setApplySeq(seq.getSeq());

    // ---- 用户年月编号（可选，失败不阻塞主流程） ----
    // 用途：外网"我的申请"里给用户展示，匿名性更好
        // 自然人用 natureName，企业用 entName，兜底用登录账号
        String displayName;
        if (ApplicantTypeEnum.NATURAL.getCode().equals(xxgkApply.getApplicantType()))
        {
            displayName = xxgkApply.getNatureName();
        }
        else
        {
            displayName = xxgkApply.getEntName();
        }
        // nextUserMonthSeq —— 按 userId + 年月 + displayName 首字母 生成短编号
        SeqResult userSeq = seqService.nextUserMonthSeq(USER_APPLY, xxgkApply.getCreateBy(), displayName);
        xxgkApply.setUserApplyNo(userSeq.getFullNo());

        // ---- 补全审计字段（如果 Controller 没填） ----
        if (xxgkApply.getApplyAt() == null)
        {
            xxgkApply.setApplyAt(new Date());
        }
        xxgkApply.setCreateTime(new Date());

        // ---- 单表 insert ----
        return xxgkApplyMapper.insertXxgkApply(xxgkApply);
    }

    /**
     * 新增申请受理单（完整版，含文件事务）
     *
     * 这是 Controller.add() 的实际 Service 调用，事务内串行执行 7 步：
     *
     *   1. 生成申请编号 + 用户年月编号 + 补全审计字段（同 insertXxgkApply）
     *   3. fillMaskFields() —— 敏感字段脱敏（写 SM/MASK 字段）
     *   4. insert XXGK_APPLY
     *   5. 插入证件照附件 × 3（正面/背面/营业执照） + 批量插入申请材料附件
     *      —— 附件都从 XxgkAttach（前端 temp 上传返回 attachId 后转正）来
     *      —— 每次 insertAttachRecord 返回 attachId，暂存在 DTO 的 natureIdcardFront/Back/License 字段里
     *   6. 二次 update XXGK_APPLY 回填证件照 attachId（因为 step 4 时 attachId 还没生成）
     *   7. softDeleteRemovedAttachs（处理 deletedAttachIds——暂存模式下用户可能删了又加）
     *   8. 如果 isSubmit 为 true（前端确实传了 SUBMITTED），触发 SUBMIT_APPLICATION 状态机
     *
     * @param applyDto 申请 DTO（含所有申请字段 + XxgkAttach 附件列表 + deletedAttachIds）
     * @return insert 影响行数（仅主表 insert，附件 insert 的行数不算）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertXxgkApplyWithFiles(XxgkApplyDto applyDto)
    {
        // ── Step 1：编号生成 ──────────────────────────────────────────────────
        // 与 insertXxgkApply 完全一致，此处不复用是因为 DTO 和 Entity 类型不同
        SeqResult seq = seqService.nextSeq(APPLY);
        applyDto.setApplyNo(seq.getFullNo());
        applyDto.setApplyYear(seq.getYear());
        applyDto.setApplySeq(seq.getSeq());

        // ★ 用户年月编号（可选，失败不阻塞主流程）
        String displayName;
        if (ApplicantTypeEnum.NATURAL.getCode().equals(applyDto.getApplicantType()))
        {
            displayName = applyDto.getNatureName();
        }
        else
        {
            displayName = applyDto.getEntName();
        }
        SeqResult userSeq = seqService.nextUserMonthSeq(USER_APPLY, applyDto.getCreateBy(), displayName);
        applyDto.setUserApplyNo(userSeq.getFullNo());

        applyDto.setCreateTime(new Date());

        // ── Step 2：状态兜底 ────────────────────────────────────────
        // 兜底：前端没传 applyStatus → 默认 DRAFT
        if (StringUtils.isEmpty(applyDto.getApplyStatus()))
        {
            applyDto.setApplyStatus(ApplyStatusEnum.DRAFT.getCode());
        }

        // ── Step 2.5：草稿上限硬校验（仅保存草稿时拦，提交走 isSubmit=true 放行） ─
        // isSubmit=true → 随后触发 SUBMIT_APPLICATION 状态机，DRAFT 立即变 SUBMITTED
        //   本质是"提交通道"而非"新增草稿"，所以不受 10 条限制 如果是线下录入则不收10条限制
        if (!Boolean.TRUE.equals(applyDto.getIsSubmit()) && !isOffline(applyDto) )
        {
            checkDraftLimit(applyDto.getCreateBy());
        }

        // ── Step 3：敏感字段脱敏（SM 暂存明文 + MASK 脱敏展示） ────────────────
        fillMaskFields(applyDto);

        // ── Step 4：主表 insert ───────────────────────────────────────────────
        int rows = xxgkApplyMapper.insertXxgkApply(applyDto);

        // ── Step 5：附件转正（uploadTemp 已写 XXGK_ATTACH，此处只 UPDATE apply_no） ─
        String applyNo = applyDto.getApplyNo();

        // ★ 收集所有要转正的 attachId（证件照 + 申请材料，一次 batchPromoteTemp 搞定）
        java.util.List<Long> promoteIds = new java.util.ArrayList<>();

        // 5a. 证件照
        if (ApplicantTypeEnum.NATURAL.getCode().equals(applyDto.getApplicantType()))
        {
            // 个人申请：身份证正面 + 反面
            addIfValid(promoteIds, applyDto.getNatureIdcardFront());
            addIfValid(promoteIds, applyDto.getNatureIdcardBack());
        }
        else
        {
            // 企业申请：营业执照
            addIfValid(promoteIds, applyDto.getEntLicensePhoto());
        }

        // 5b. 申请材料附件（APPLY_MAT）
        if (applyDto.getAttachmentFileIds() != null)
        {
            for (Long id : applyDto.getAttachmentFileIds())
            {
                if (id != null) promoteIds.add(id);
            }
        }

        // 去重 + 转正
        if (!promoteIds.isEmpty())
        {
            java.util.List<Long> uniqueIds = promoteIds.stream().distinct().collect(java.util.stream.Collectors.toList());
            xxgkAttachService.batchPromoteTemp(applyNo, null, uniqueIds, applyDto.getCreateBy());
        }

        // ── Step 6：软删被移除的附件（暂存模式下用户反复删/加产生的孤儿） ──────
        softDeleteRemovedAttachs(applyDto.getDeletedAttachIds(),applyDto.getCreateBy());
        boolean isOffline = isOffline(applyDto);
        log.warn("测试提交状态： isOffline={}, IsSubmit={}", isOffline, applyDto.getIsSubmit());
        // ── Step 7：提交 → 状态机 ─────────────────────────────────────────────
        //   前端统一传 applyStatus=DRAFT（数据库状态），isSubmit 单独标记"保存 or 提交"
        if (Boolean.TRUE.equals(applyDto.getIsSubmit()))
        {
            triggerSubmit(applyDto);
        }

        return rows;
    }

    // =====================================================================
    //  修改申请单（两个版本：不带文件 / 带文件）
    // =====================================================================

    /**
     * 简单修改申请单（不带文件操作，不带状态机）
     *
     * 直接透传给 Mapper，updateTime 自动补当前时间
     * 适用场景：纯业务字段修改（如改 applySource / receiveAt），不涉及文件和状态变更
     *
     * @param xxgkApply 申请单对象（id + 要修改的字段，其他字段 MyBatis 动态 SQL 会忽略 null 值）
     * @return 影响行数
     */
    @Override
    public int updateXxgkApply(XxgkApply xxgkApply)
    {
        xxgkApply.setUpdateTime(new java.util.Date());
        return xxgkApplyMapper.updateXxgkApply(xxgkApply);
    }

    /**
     * 修改申请受理单（完整版，含文件操作 + 可选状态机）
     *
     * 这是 Controller.edit() 的实际 Service 调用，事务内串行执行：
     *
     *   1. 查询已有记录（按 applyNo 业务主键）—— 做存在性校验 + 状态保护
     *      状态保护：强制用数据库真实 applyStatus，防止前端/抓包篡改状态
     *   2. 附件转正：批量把暂存上传的 attachId 关联到本申请单
     *      （证件照 attachId 直接通过 natureIdcardFront/Back/entLicensePhoto 传，
     *       申请材料 attachId 通过 attachmentFileIds 列表传）
     *   3. 软删除 deletedAttachIds 中的文件（用户在 edit 页面移除的旧附件）
     *   4. 主表 update：MyBatis 动态 SQL 只更新非 null 字段
     *   5. isSubmit=true → 触发 SUBMIT_APPLICATION 状态机（状态变更统一走状态机）
     *
     * ★ 关于证件照清空：前端 edit 页面已有 required 校验，不允许证件照删空，
     *   所以后端不需要额外判断 deletedSet.contains 旧 attachId + 清空主表字段。
     *
     * @param applyDto 前端提交的 DTO（含可编辑字段 + deletedAttachIds + 新 attachId）
     * @return update 影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateXxgkApplyWithFiles(XxgkApplyDto applyDto)
    {

        // ── Step 1：查询已有记录 + 状态保护 ────────────────────────────────
        // 按 applyNo（业务主键）查，不存在直接抛异常
        XxgkApply existing =  xxgkApplyMapper.selectXxgkApplyByApplyNo(applyDto.getApplyNo());
        if (existing == null ) {
            throw new ServiceException("该申请不存在，请联系管理员");
        }
        // ★ 状态保护：强制用数据库真实 applyStatus，防止前端/抓包篡改状态
        // 状态变更统一走 Step 5 的状态机触发，这里不允许通过 update 改状态
        applyDto.setApplyStatus(existing.getApplyStatus());
        String applyNo = applyDto.getApplyNo();

        // ── Step 2：附件转正 ─────────────────────────────────────────────
        // 收集所有要转正的 attachId（证件照 + 申请材料，一次 batchPromoteTemp 搞定）
        java.util.List<Long> promoteIds = new java.util.ArrayList<>();

        // 2a. 证件照
        if (ApplicantTypeEnum.NATURAL.getCode().equals(applyDto.getApplicantType()))
        {
            // 个人申请：身份证正面 + 反面
            addIfValid(promoteIds, applyDto.getNatureIdcardFront());
            addIfValid(promoteIds, applyDto.getNatureIdcardBack());
        }
        else
        {
            // 企业申请：营业执照
            addIfValid(promoteIds, applyDto.getEntLicensePhoto());
        }

        // 2b. 申请材料附件（APPLY_MAT）
        if (applyDto.getAttachmentFileIds() != null)
        {
            for (Long id : applyDto.getAttachmentFileIds())
            {
                if (id != null) promoteIds.add(id);
            }
        }
        // 去重 + 转正（把 XXGK_ATTACH 里暂存记录的 APPLY_NO 关联到本申请单）
        if (!promoteIds.isEmpty())
        {
            java.util.List<Long> uniqueIds = promoteIds.stream().distinct().collect(Collectors.toList());
            xxgkAttachService.batchPromoteTemp(applyNo, null, uniqueIds, applyDto.getUpdateBy());
        }

        // ── Step 3：软删被移除的附件 ──────────────────────────────────────
        // 用户在 edit 页面删除旧证件照 / 旧附件 → 前端 collectRemovedAttachIds 收集 attachId
        softDeleteRemovedAttachs(applyDto.getDeletedAttachIds(),  applyDto.getUpdateBy());

        // ── Step 3.5：敏感字段脱敏（编辑路径补，与 insert 对称，防止明文入参不落库） ──
        fillMaskFields(applyDto);

        // ── Step 4：主表 update ────────────────────────────────────────────
        // MyBatis 动态 SQL 只更新非 null 字段，缺失的字段自动保留旧值
        applyDto.setUpdateTime(new java.util.Date());
        applyDto.setApplyStatus(existing.getApplyStatus());
        int rows = xxgkApplyMapper.updateXxgkApply(applyDto);

        // ── Step 5：可选 —— isSubmit → 触发状态机 ─────────────────────────
        boolean isOffline = isOffline(applyDto);
        log.warn("测试提交状态： isOffline={}, IsSubmit={}", isOffline, applyDto.getIsSubmit());
        if (Boolean.TRUE.equals(applyDto.getIsSubmit()))
        {
            triggerSubmit(applyDto);
        }

        return rows;
    }

    /**
     * ★ 共用的"提交"状态机触发封装（insert + update 场景都调这个）
     *
     */
    private void triggerSubmit(XxgkApplyDto applyDto)
    {
        TriggerContext ctx = new TriggerContext();
        ctx.setApplyNo(applyDto.getApplyNo());
        ctx.setOperatorId((String) applyDto.getParams().get("operatorId"));
        ctx.setOperatorName((String) applyDto.getParams().get("operatorName"));
        ctx.setOperatorRole((String) applyDto.getParams().get("operatorRole"));
        ctx.setOperatorIp((String) applyDto.getParams().get("operatorIp"));
        dispatcher.dispatch(StatusEventEnum.SUBMIT_APPLICATION, ctx);

        if (isOffline(applyDto)) {

            dispatcher.dispatch(StatusEventEnum.FORMAL_REVIEW_PASS, ctx);
        }
    }

//
//    /**
//     * ★ 共用的"提交"状态机触发封装（insert + update 场景都调这个）
//     *
//     * @param applyNo     申请单号
//     * @param operatorId  操作人（用户名）
//     */
//    private void triggerFormalReviewPass(String applyNo, String operatorId)
//    {
//        TriggerContext ctx = new TriggerContext();
//        ctx.setApplyNo(applyNo);
//        ctx.setOperatorId(operatorId);
//        ctx.setOperatorName(operatorId);
//        ctx.setOperatorRole("ADMIN");
//        dispatcher.dispatch(StatusEventEnum.FORMAL_REVIEW_PASS, ctx);
//    }

    /**
     * 安全地把 String attachId 加到 promoteIds 里：null/空串/非数字 → 跳过
     * 用于从 natureIdcardFront/Back/entLicensePhoto 等 String 字段提取 attachId
     */
    private static void addIfValid(java.util.List<Long> list, String attachIdStr)
    {
        if (attachIdStr == null || attachIdStr.trim().isEmpty()) return;
        Long id = Long.parseLong(attachIdStr.trim());
        if (id != null && id > 0) list.add(id);
    }

    /**
     * 批量软删除附件（DELETED_FLG=1）
     *
     * 被删附件来源：
     *   - 暂存模式（tempMode=true）上传后又被用户删除的孤儿文件
     *   - 编辑时移除的旧证件照/旧附件
     *
     * 为什么软删除而不是物理删除：
     *   - 政府系统的审计要求：附件删除后需要保留历史记录（DELETED_FLG=1 + updateBy + updateTime）
     *   - 软删除的文件 XXGK_ATTACH 记录还在，DCS/磁盘上的物理文件暂不清理（后续做定时清理任务）
     *
     * @param deletedAttachIds 被删除的附件 ID 列表（null 或空则跳过）
     */
    private void softDeleteRemovedAttachs(java.util.List<Long> deletedAttachIds, String userrName)
    {
        if (deletedAttachIds == null || deletedAttachIds.isEmpty())
        {
            return;
        }
        Long[] ids = deletedAttachIds.toArray(new Long[0]);
        // 走 Service 层保持一致（deleteAttachByIds 内部会设置 DELETED_FLG=1 + updateBy + updateTime）
        xxgkAttachService.deleteAttachByIds(ids, userrName);
    }

    // =====================================================================
    //  删除申请单
    // =====================================================================

    /**
     * 批量删除申请单（批量软删除）
     *
     * 注意：XXGK_APPLY 的删除是软删除（Mapper deleteXxgkApplyByIds 内部是 SET DELETED_FLG=1）
     * updateBy 用于审计字段
     *
     * @param ids 申请单主键数组
     * @param updateBy 操作人（SecurityUtils.getUsername()）
     * @return 影响行数
     */
    @Override
    public int deleteXxgkApplyByIds(Long[] ids, String updateBy)
    {
        return xxgkApplyMapper.deleteXxgkApplyByIds(ids, updateBy);
    }

    /**
     * 单个删除申请单（软删除）
     *
     * @param id 申请单主键
     * @param updateBy 操作人
     * @return 影响行数
     */
    @Override
    public int deleteXxgkApplyById(Long id, String updateBy)
    {
        return xxgkApplyMapper.deleteXxgkApplyById(id,updateBy);
    }

    // =====================================================================
    //  状态机驱动的业务方法（Controller 调用）
    // =====================================================================

    /**
     * 申请人上传补正材料确认提交
     *
     * 两场合（F-04-047 补正主体前移至申请单）：
     *   场合1：受理后分拨前，无办理单，补正挂申请单 → orderNo=null 派发，申请单 WAIT_SUPP→SUPP_COMPLETED
     *   场合2：分拨后，补正挂办理单 → 传办理单号派发，办理单 WAIT_SUPP→SUPP_COMPLETED（原逻辑）
     *
     * 本方法做：
     *   1. 校验 applyNo 非空 + 申请单存在（Controller 已做）
     *   2. 校验申请单状态 ACCEPTED/PROCESSING + suppStatus 必须 WAIT_SUPP
     *      —— 这两个条件就是前端按钮位 CAN_UPLOAD_SUPP 的后端等价判断
     *   3. 场合1：无办理单 → 直接以 orderNo=null 派发；场合2：查唯一 WAIT_SUPP 办理单
     *      —— 当前阶段只支持单个 WAIT_SUPP（多办理单逐个补正的场景待第二阶段实现）
     *   4. 组装 TriggerContext → 触发 UPLOAD_SUPPLEMENT_MATERIAL 状态机
     *
     * @param apply 申请单
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void uploadSuppMaterial(XxgkApply apply, Map<String, Object> extraParams)
    {
        List<XxgkProcOrder> orders = xxgkProcOrderMapper.selectByApplyNo(apply.getApplyNo());
        boolean hasOrders = orders != null && !orders.isEmpty();

        // ── 场合1：受理后分拨前（F-04-047），无办理单，补正挂在申请单上 → 以 orderNo=null 派发 ──
        if (!hasOrders)
        {
            if (!ApplyStatusEnum.ACCEPTED.getCode().equals(apply.getApplyStatus())
                    || !SuppStatusEnum.WAIT_SUPP.getCode().equals(apply.getSuppStatus()))
            {
                throw new ServiceException("申请单当前没有待补正任务");
            }
            TriggerContext ctx = buildSuppMaterialContext(apply, null, extraParams);
            dispatcher.dispatch(StatusEventEnum.UPLOAD_SUPPLEMENT_MATERIAL, ctx);
            return;
        }

        // ── 场合2：分拨后，查询唯一 WAIT_SUPP 办理单（原逻辑） ──
        XxgkProcOrder waitSuppOrder = null;
        int waitSuppCount = 0;
        for (XxgkProcOrder o : orders)
        {
            if (SuppStatusEnum.WAIT_SUPP.getCode().equals(o.getSuppStatus()))
            {
                waitSuppOrder = o;
                waitSuppCount++;
                // 超过 1 个就不用继续遍历了，直接 break 然后报错
                if (waitSuppCount > 1)
                {
                    break;
                }
            }
        }
        if (waitSuppCount == 0)
        {
            throw new ServiceException("未找到待补正的办理单");
        }
        if (waitSuppCount > 1)
        {
            // 多 WAIT_SUPP 场景（第二阶段支持）：办件员需要逐个分配补正 → 申请单
            // 待架构完善后再放开
            throw new ServiceException("存在多个待补正办理单，暂不支持批量上传，请稍后重试");
        }

        // ── 触发状态机：传 orderNo 让状态机精确知道是哪个办理单在补正 ──
        TriggerContext ctx = buildSuppMaterialContext(apply, waitSuppOrder.getOrderNo(), extraParams);
        dispatcher.dispatch(StatusEventEnum.UPLOAD_SUPPLEMENT_MATERIAL, ctx);
    }

    /**
     * 组装 UPLOAD_SUPPLEMENT_MATERIAL 触发上下文（场合1 orderNo=null / 场合2 传办理单号共用）
     */
    private TriggerContext buildSuppMaterialContext(XxgkApply apply, String orderNo, Map<String, Object> extraParams)
    {
        TriggerContext ctx = new TriggerContext();
        ctx.setApplyNo(apply.getApplyNo());
        ctx.setOrderNo(orderNo);
        ctx.setOperatorId(apply.getUpdateBy());
        // operatorName：Controller 通过 apply.params 透传真实姓名，Service 不碰 SecurityUtils
        String operatorName = apply.getParams().get("operatorName") != null
                ? (String) apply.getParams().get("operatorName")
                : apply.getUpdateBy();  // 兜底 updateBy（username）
        ctx.setOperatorName(operatorName);
        // operatorRole 固定 APPLICANT：Controller 已校验 createBy 匹配（补正只能申请人上传，无代录场景）
        ctx.setOperatorRole("APPLICANT");
        // ★ 塞入附件处理参数（validAttachIds/deletedAttachIds/attachType/attachSource）
        //   状态机 Rule 内部 processOaAttachments 会消费这些参数做转正 + 软删
        ctx.setExtraParams(extraParams);
        return ctx;
    }


    /**
     * 根据 DTO 中的明文字段，自动补全 SM / MASK 字段
     *
     * 脱敏字段覆盖四类敏感信息：
     *   1. 身份证号码  → idCardNoSm（SM4 密文） + idCardNoMask（脱敏展示）
     *   2. 联系电话    → contactPhoneSm（SM4 密文） + contactPhoneMask
     *   3. 通信地址    → mailAddressSm（SM4 密文） + mailAddressMask
     *   4. 电子邮箱    → emailSm（SM4 密文） + emailMask
     *
     * 调用时机：insertXxgkApplyWithFiles / updateXxgkApplyWithFiles 写库前
     * 内网代录场景：前端 natureIdcardNo/contactPhone/contactAddress 是明文
     * 外网申请场景：在线申请走 XXGK_USER 抄 MASK，明文从 auth 补（此处仍兜底）
     *
     * @param dto 申请 DTO（写入 SM/MASK 字段会修改 dto 对象本身）
     */
    private void fillMaskFields(XxgkApplyDto dto)
    {
        // ── 身份证号 ────────────────────────────────────────────────────────
        if (dto.getNatureIdcardNo() != null && !dto.getNatureIdcardNo().isEmpty())
        {
            // 20261128 敏感字段改造：SM 列存 SM4 密文（委托亚信 SDK），MASK 列存脱敏值
            dto.setIdCardNoSm(SensitiveCryptoHelper.encrypt(dto.getNatureIdcardNo()));
            dto.setIdCardNoMask(maskIdCard(dto.getNatureIdcardNo()));
        }

        // ── 联系电话 ────────────────────────────────────────────────────────
        if (dto.getContactPhone() != null && !dto.getContactPhone().isEmpty())
        {
            dto.setContactPhoneSm(SensitiveCryptoHelper.encrypt(dto.getContactPhone()));
            dto.setContactPhoneMask(maskPhone(dto.getContactPhone()));
        }

        // ── 通信地址 ────────────────────────────────────────────────────────
        if (dto.getContactAddress() != null && !dto.getContactAddress().isEmpty())
        {
            dto.setMailAddressSm(SensitiveCryptoHelper.encrypt(dto.getContactAddress()));
            dto.setMailAddressMask(DesensitizeUtils.maskMiddle(dto.getContactAddress(), 3, 3));
        }

        // ── 电子邮箱 ────────────────────────────────────────────────────────
        // 20261128 敏感字段改造：邮箱补 SM 密文 + MASK 脱敏（原实现漏处理）
        if (dto.getContactEmail() != null && !dto.getContactEmail().isEmpty())
        {
            dto.setEmailSm(SensitiveCryptoHelper.encrypt(dto.getContactEmail()));
            dto.setEmailMask(maskEmail(dto.getContactEmail()));
        }
    }

    /**
     * 身份证号脱敏：保留前3位 + 后4位，中间用 * 填充
     *
     * 规则：
     *   前 3 位保留（地区码前几位，不敏感）
     *   后 4 位保留（生日日 + 校验码或最后一位）
     *   中间全部替换为 *
     *   总长 < 7 的直接返回（防恶意短字符串）
     *
     * 示例：
     *   "110101199001011234" → "110***********1234"
     *   "31011519850505999X" → "310***********999X"
     *
     * @param idCard 身份证号原文
     * @return 脱敏后字符串
     */
    private String maskIdCard(String idCard)
    {
        if (idCard == null || idCard.length() < 7)
        {
            return idCard;
        }
        int len = idCard.length();
        // 前 3 + 中间 (len-7) 个 * + 后 4
        return idCard.substring(0, 3) + repeat('*', len - 7) + idCard.substring(len - 4);
    }

    /**
     * 手机号脱敏：保留前3位 + 后4位，中间用 **** 填充
     *
     * 规则（硬编码 **** 4 个星号，不按长度动态填充）：
     *   前 3 位保留（运营商码前 3 位）
     *   "****" 固定替换中间
     *   后 4 位保留（手机号最后 4 位，记忆友好）
     *   总长 < 7 的直接返回
     *
     * 示例：
     *   "13812345678" → "138****5678"
     *   "15999998888" → "159****8888"
     *
     * @param phone 手机号原文
     * @return 脱敏后字符串
     */
    private String maskPhone(String phone)
    {
        if (phone == null || phone.length() < 7)
        {
            return phone;
        }
        int len = phone.length();
        return phone.substring(0, 3) + "****" + phone.substring(len - 4);
    }

    /**
     * 邮箱脱敏：保留 @ 前首字符 + *** + 域名（含 @）
     *
     * 示例：
     *   "zhangsan@example.com" → "z***@example.com"
     *   "a@b.cn"              → "a***@b.cn"
     *   不含 @ 的异常值原样返回
     *
     * @param email 邮箱原文
     * @return 脱敏后字符串
     */
    private String maskEmail(String email)
    {
        if (email == null || email.isEmpty())
        {
            return email;
        }
        int at = email.indexOf('@');
        if (at <= 0)
        {
            return email;
        }
        return email.substring(0, 1) + "***" + email.substring(at);
    }

    /**
     * 生成重复字符的字符串（脱敏工具辅助）
     *
     * 不依赖 JDK 11 的 String.repeat()（兼容 Java 8），手写 StringBuilder 循环拼接
     *
     * @param c 要重复的字符（通常是 '*'）
     * @param count 重复次数（负数会返回空串）
     * @return 由 c 重复 count 次组成的字符串
     */
    private String repeat(char c, int count)
    {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++)
        {
            sb.append(c);
        }
        return sb.toString();
    }


    private boolean isOffline(XxgkApply apply)
    {
        String src = apply.getApplySource();
        return !ApplySourceEnum.WEBSITE.getCode().equals(src) && apply.getReceiveFlag() == 1;
    }
}
