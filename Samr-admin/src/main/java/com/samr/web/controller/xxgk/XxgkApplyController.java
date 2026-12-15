package com.samr.web.controller.xxgk;

import java.util.Date;
import java.util.List;
import java.util.Map;

import com.samr.common.exception.ServiceException;
import com.samr.xxgk.enums.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.samr.common.annotation.Log;
import com.samr.common.core.controller.BaseController;
import com.samr.common.core.domain.AjaxResult;
import com.samr.common.core.page.TableDataInfo;
import com.samr.common.enums.BusinessType;
import com.samr.common.utils.SecurityUtils;
import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkAttach;
import com.samr.xxgk.domain.XxgkUser;
import com.samr.xxgk.domain.dto.XxgkApplyDto;
import com.samr.xxgk.domain.vo.XxgkApplyUserVO;
import com.samr.xxgk.service.IXxgkApplyService;
import com.samr.xxgk.service.IXxgkUserService;
import com.samr.xxgk.service.IXxgkAttachService;
import com.samr.xxgk.utils.DesensitizeUtils;
import com.samr.xxgk.utils.SensitiveCryptoHelper;
import com.samr.xxgk.state.StateMachineDispatcher;
import com.samr.xxgk.state.TriggerContext;
import com.samr.common.utils.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * ============================================================================
 * XxgkApplyController —— 政府信息公开申请单 Controller
 * ============================================================================
 *
 * 【路由前缀】/xxgk/apply
 * 【定位】内网管理端 + 外网用户端共用的申请单入口
 *
 * ── 路由分组 ────────────────────────────────────────────────────────────────
 *
 *  内网 CRUD 接口（带 @PreAuthorize 权限校验）：
 *    GET    /list                   分页查询申请单列表（管理员后台工作台）
 *    GET    /{id}                   查询申请单详情
 *    POST   /                       新建申请单（含文件元数据，事务内一并写 XXGK_ATTACH）
 *    POST   /update                 编辑申请单（支持删除旧附件 + 新增附件 + 提交）
 *    POST   /{ids}                  批量删除申请单（用 POST 而非 DELETE 兼容中间件限制）
 *    POST   /submit/{applyNo}       ⚠️ 已注释（2026-10-26），无前端调用，统一走 insert/update 内部 triggerSubmit
 *
 *  外网用户自助接口（部分不带 @PreAuthorize，改用 createBy 业务隔离）：
 *    GET    /countDraft             当前用户草稿数量（首页计数）
 *    GET    /countCurrentMonth      当前用户本月已提交申请数（收费阈值统计用）
 *    GET    /myList                 我的申请列表（查 V_XXGK_APPLY_USER 视图）
 *    GET    /myDetail/{id}          我的申请详情（含派生列 canResubmit/canUploadSupp 等）
 *    GET    /replyDocs/{applyNo}    我的申请单对外文书（答复书/补正通知书/延期告知书）
 *    GET    /attachs/{applyNo}      我的申请单附件（过滤掉 CONSULT_DOC/ANSWER_DOC 内部文书）
 *    POST   /suppMaterial/{applyNo} 用户补正材料上传确认（→ 状态机 UPLOAD_SUPPLEMENT_MATERIAL）
 *
 *  状态机入口（由 Controller 组装 TriggerContext 后委托 dispatcher 分发）：
 *    revoke/{id}            —— 撤销申请（三种场景 → WITHDRAW_APPLICATION / CONFIRM_REVOKE / 拒绝）
 *    submit/{applyNo}       —— ⚠️ 已注释（2026-10-26），提交统一走 insert/update 内部
 *    suppMaterial/{applyNo} —— 补正材料确认（UPLOAD_SUPPLEMENT_MATERIAL）
 *
 * ── 核心设计点 ──────────────────────────────────────────────────────────────
 *
 *  1. createBy 业务隔离 ★
 *     外网自助接口（myList/myDetail/replyDocs/attachs/uploadSuppMaterial）
 *     不依赖 @PreAuthorize（那是菜单级权限），改用 SecurityUtils.getUsername()
 *     自动注入 createBy 到查询条件，等价于"租户隔离"，防止用户越权看他人申请
 *
 *  2. fillApplicantInfo —— 申请人信息自动补全
 *     add/edit 时从 XXGK_USER 表（SSO 用户）读取申请人信息
 *     自然人（NATURAL）→ 姓名/证件号/工作单位/联系方式
 *     企业（ENT）     → 企业名称/信用代码/法定代表人/联系人
 *     同时补全 MASK 脱敏字段，前端展示用
 *
 *  3. 撤销申请的三种场景（revoke 方法）
 *     场景1：申请单 SUBMITTED 状态（尚未受理） → WITHDRAW_APPLICATION → 回退 DRAFT
 *     场景2：受理后 + revoked_status=NEGO_REVOKE（办件员已发起协商撤销）
 *           → CONFIRM_REVOKE → 状态机内部遍历所有办理单批量撤销
 *     场景3：受理后 + 未协商 → 返回错误"请联系办件员发起协商撤销"
 *
 *  4. isMailOrWindow —— 邮寄/窗口提交自动回填 receiveAt
 *     线上申请（ONLINE）由办件员受理后手动填 receiveAt
 *     邮寄/窗口（MAIL/WINDOW）在用户提交时就"已收到"，直接 new Date()
 *
 *  5. 状态机 vs 直接 DB update 的边界
 *     涉及状态变更的操作（SUBMIT/REVOKE/SUPP）统一走状态机
 *     状态机内部除了更新主表 APPLY_STATUS，还负责：
 *       - 聚合更新办理单状态
 *       - 写入状态流转流水（XXGK_PROCESS_LOG）
 *       - 触发审计日志
 *     纯编辑（不改变状态）→ Service 直接 update，不经过状态机
 *
 * ── 依赖注入 ────────────────────────────────────────────────────────────────
 *
 *   IXxgkApplyService       —— 申请单 CRUD + insertXxgkApplyWithFiles / updateXxgkApplyWithFiles
 *   IXxgkUserService        —— 查询 XXGK_USER 表（fillApplicantInfo 用）
 *   IXxgkAttachService      —— 查询答复文书 / 附件列表
 *   StateMachineDispatcher  —— 状态机事件分发（SUBMIT/REVOKE/SUPP 等）
 *
 * @author samr
 */
@RestController
@RequestMapping("/xxgk/apply")
public class XxgkApplyController extends XxgkBaseController
{
    private static final Logger log = LoggerFactory.getLogger(XxgkApplyController.class);

    /** 申请单 Service：CRUD + 事务性写入 + 状态机触发 */
    @Autowired
    private IXxgkApplyService xxgkApplyService;

    /** 用户 Service：按 authUserId（SSO 用户 ID）查 XXGK_USER，补全申请人信息 */
    @Autowired
    private IXxgkUserService xxgkUserService;

    /** 附件 Service：答复文书 / 附件列表查询（外网自助接口用） */
    @Autowired
    private IXxgkAttachService xxgkAttachService;

    /** 状态机事件分发器：所有涉及状态变更的操作统一走它 */
    @Autowired
    private StateMachineDispatcher dispatcher;

    // =====================================================================
    //  内网 CRUD 接口
    // =====================================================================

    /**
     * 分页查询政府信息公开申请列表（管理员后台工作台用）
     *
     * 权限：xxgk:apply:list
     * 分页：系统框架 startPage() 拦截，自动从请求参数 pageNum/pageSize 取值
     * 排序：默认按 CREATE_TIME DESC（最新的在前），可通过 orderByColumn 覆盖
     *
     * @param xxgkApply 查询条件（Spring 自动绑定，支持 applyNo/applyStatus/applySource 等）
     * @return TableDataInfo { total: 总数, rows: XxgkApply[] }
     */
    @PreAuthorize("@ss.hasPermi('xxgk:apply:list')")
    @GetMapping("/list")
    public TableDataInfo list(XxgkApply xxgkApply)
    {
        // 系统框架 分页插件：拦截 MyBatis 查询，自动追加 LIMIT/OFFSET
        startPage();
        // Service 层 → Mapper 层，最终 SQL 由 XxgkApplyMapper.xml 的 selectXxgkApplyList 动态生成
        List<XxgkApply> list = xxgkApplyService.selectXxgkApplyList(xxgkApply);
        // 系统框架 工具：把分页插件写进 ThreadLocal 的 total 和实际数据组装成 TableDataInfo 返回
        return getDataTable(list);
    }

    /**
     * 获取政府信息公开申请详细
     *
     * 权限：xxgk:apply:query
     * 典型使用：工作台列表点"查看详情" → 弹详情页 → 调本接口拿数据
     *
     * @param id 申请单主键（XXGK_APPLY.ID，不是 applyNo）
     * @return AjaxResult.data = XxgkApply 完整对象
     */
    @PreAuthorize("@ss.hasPermi('xxgk:apply:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        // 单表查询，Mapper XML 的 selectXxgkApplyById 按主键查
        XxgkApply apply = xxgkApplyService.selectXxgkApplyById(id);
        // 内网详情：_SM 密文解密回填明文属性，前端展示字段名不变；外网 myDetail 走 selectUserApplyById，不在此解密
        SensitiveCryptoHelper.decryptApply(apply);
        return AjaxResult.success(apply);
    }

    /**
     * 新增政府信息公开申请（事务性，含文件）
     *
     * 前端提交结构：XxgkApplyDto（包含申请字段 + 临时上传返回的文件元数据列表）
     *   - 申请人基本信息（authUserId/证件照/传真/申请内容四项/附件）
     *   - 前端文件先走 /xxgk/upload/temp 存到磁盘/DCS，返回 objectKey/objectId
     *   - 提交时只传元数据，本方法在事务内写 XXGK_APPLY + XXGK_ATTACH + 回填 attachId
     *
     * 业务逻辑步骤：
     *   1. 从 SecurityUtils.getLoginUser() 取 authUserId 和 username
     *   2. fillApplicantInfo() —— 查 XXGK_USER 补全申请人信息（姓名/证件/联系方式 + 脱敏字段）
     *   3. isMailOrWindow() —— 邮寄/窗口提交自动回填 receiveAt（线上申请由办件员受理时填）
     *   4. insertXxgkApplyWithFiles() —— Service 层事务：
     *        4.1 生成申请编号（SEQ_APPLY 年+流水）
     *        4.2 insert XXGK_APPLY（脱敏字段填充、状态处理）
     *        4.3 insert XXGK_ATTACH 证件正面照 → 回填 natureIdcardFront
     *        4.4 insert XXGK_ATTACH 证件背面照 → 回填 natureIdcardBack
     *        4.5 insert XXGK_ATTACH 企业营业执照 → 回填 entLicensePhoto
     *        4.6 批量 insert XXGK_ATTACH 申请材料附件
     *        4.7 二次 update XXGK_APPLY 回填证件照 attachId（insert 时 attachId 还没生成）
     *        4.8 触发 SUBMIT_APPLICATION 状态机（仅当前端 isSubmit=true）
     *            —— operatorName 由 Controller 往 applyDto.params.put("operatorName", nickName) 透传
     *
     * 权限：xxgk:apply:add
     * 日志：@Log 记录操作类型 INSERT
     *
     * @param applyDto 前端提交的 DTO（含申请字段 + 文件元数据列表）
     * @return AjaxResult 成功时 rows = 影响行数（>0 表示成功）
     */
    @PreAuthorize("@ss.hasPermi('xxgk:apply:add')")
    @Log(title = "政府信息公开申请", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XxgkApplyDto applyDto)
    {
        // ---- 步骤1：从当前登录用户取 SSO 用户 ID 和 系统框架 username ----
        // authUserId = SSO 体系的用户唯一标识，用于查 XXGK_USER 表
        String authUserId = SecurityUtils.getLoginUser().getUser().getAuthUserId();
        // createBy / createTime —— 系统框架 BaseEntity 标准字段，审计用
        applyDto.setCreateBy(SecurityUtils.getUsername());
        applyDto.setCreateTime(new Date());

        // ---- 步骤2：从 XXGK_USER 表补全申请人信息 ----
        // 前端只需要传 authUserId + 证件照 + 申请内容，姓名/证件号/联系方式从用户中心抄
        fillApplicantInfo(applyDto, authUserId);

        // ---- 步骤3：邮寄/窗口提交自动回填 receiveAt ----
        // 邮寄/窗口是用户"已提交即已收到"，所以 createBy 设完直接 getDate()
        if (isOffline(applyDto)) {
            applyDto.setReceiveAt(applyDto.getApplyAt());
            applyDto.setReceiveUser(SecurityUtils.getUsername());
        }
        // ---- 步骤3.5：往 params 塞 operatorName（triggerSubmit 内部用，不参与数据库）----
        fillOperatorParams(applyDto);
        // ---- 步骤4：Service 层事务写入 ----
        // 事务范围：XXGK_APPLY INSERT + XXGK_ATTACH 批量 INSERT + 回填 UPDATE + 状态机触发
        // 任一步骤异常 → 全部回滚，不会出现"申请单有了但附件没了"的不一致
        int rows = xxgkApplyService.insertXxgkApplyWithFiles(applyDto);

        // ---- 步骤5：把用户在申请单里补齐的可选字段回写到 XXGK_USER（补全 SSO 注册时的空值）----
        if (rows > 0)
        {
            syncUserOptionalFields(authUserId, applyDto);
        }
        return toAjax(rows);
    }

    /**
     * 修改政府信息公开申请（事务性，含文件操作）
     *
     * 编辑场景：
     *   1. 替换证件照：前端传新的临时文件元数据 → 后端 soft delete 旧附件 + insert 新附件
     *   2. 删除证件照：前端清空 natureIdcardFront/Back + 旧 attachId 放入 deletedAttachIds
     *   3. 新增申请附件：attachmentFiles 里追加新的 XxgkAttach（只含 id/attachId）
     *   4. 删除旧附件：deletedAttachIds 列表
     *   5. 提交草稿：前端 isSubmit=true → 不直接改状态 → 触发 SUBMIT_APPLICATION 状态机
     *      —— operatorName 由 Controller 往 applyDto.params.put("operatorName", nickName) 透传
     *
     * 业务逻辑步骤：
     *   1. 取 authUserId + username → fillApplicantInfo() 刷新申请人信息
     *   2. updateXxgkApplyWithFiles() —— Service 层事务：
     *        2.1 查已有记录（拿 applyNo + 旧证件照 attachId 用于 step 2.4）
     *        2.2 softDeleteRemovedAttachs() —— DELETED_FLG=1 软删除 deletedAttachIds 里的
     *        2.3 替换证件照：前端传新临时文件 → insertAttachRecord + 回填 natureIdcardFront 等
     *        2.4 清空证件照：旧 attachId 在删除列表 + 前端没给新值 → setNatureIdcardFront("")
     *        2.5 批量新增申请附件（APPLY_MAT 类型）
     *        2.6 判断 isSubmit → 是则触发状态机；否则直接 update
     *
     * 权限：xxgk:apply:edit
     * 日志：@Log 记录操作类型 UPDATE
     *
     * @param applyDto 前端提交的 DTO（含 updated 字段 + deletedAttachIds + 新文件元数据）
     * @return AjaxResult
     */
    @PreAuthorize("@ss.hasPermi('xxgk:apply:edit')")
    @Log(title = "政府信息公开申请", businessType = BusinessType.UPDATE)
    @PostMapping("/update")
    public AjaxResult edit(@RequestBody XxgkApplyDto applyDto)
    {
        // ---- 步骤1：越权校验 ----
        // 外网用户（authUserId 能在 XXGK_USER 表查到）→ 只能改自己 createBy 的申请
        // 内网 OA 用户（authUserId 查不到 XXGK_USER）→ 放行（管理员代录/修改）
        String authUserId = SecurityUtils.getLoginUser().getUser().getAuthUserId();
        String username = SecurityUtils.getUsername();
        XxgkUser xxgkUser = xxgkUserService.selectBySsoUserId(authUserId);
        if (xxgkUser != null)
        {
            // 外网用户：从 applyNo 查已有记录，比对 createBy
            if (applyDto.getApplyNo() != null)
            {
                XxgkApply existing = xxgkApplyService.selectXxgkApplyByApplyNo(applyDto.getApplyNo());
                if (existing == null)
                {
                    return AjaxResult.error("申请不存在或已删除");
                }
                if (!username.equals(existing.getCreateBy()))
                {
                    return AjaxResult.error("无权修改他人的申请");
                }
            }
        }

        // ---- 步骤2：刷新审计字段 + 补全申请人信息 ----
        applyDto.setUpdateBy(username);
        applyDto.setUpdateTime(new Date());
        // 编辑时同样从 XXGK_USER 刷新申请人信息（防止用户在用户中心改过姓名/联系方式）
        fillApplicantInfo(applyDto, authUserId);

        // ---- 步骤2.5：往 params 塞 operatorName（triggerSubmit 内部用，不参与数据库）----
        fillOperatorParams(applyDto);
//        applyDto.getParams().put("operatorName", XxgkOperatorUtils.getDisplayName());

        // ---- 步骤3：Service 层事务处理 ----
        // 内部会先查已有记录 → soft delete 旧附件 → insert 新附件 → 回填 attachId → update 主表 → 可选状态
        int rows = xxgkApplyService.updateXxgkApplyWithFiles(applyDto);

        // ---- 步骤4：把用户补齐的可选字段回写到 XXGK_USER ----
        if (rows > 0)
        {
            syncUserOptionalFields(authUserId, applyDto);
        }
        return toAjax(rows);
    }

    /**
     * 从 XXGK_USER 表查询申请人信息并填充到申请单中（合并模式）
     *
     * 合并规则：
     *   实名强制覆盖（SSO 权威，前端 readonly）：
     *     natureName / natureIdcardNo / natureIdcardType / contactPhone
     *     entName / creditCode / entType / legalPerson
     *     所有 MASK 脱敏展示字段
     *   前端优先（SSO 可能没值，前端可编辑，用户补齐）：
     *     natureOrgName / entContactName / contactEmail / contactAddress
     *
     * @param xxgkApply 申请单对象（XxgkApply 或其子类 XxgkApplyDto）
     * @param authUserId 当前登录用户的 SSO 用户 ID
     */
    private void fillApplicantInfo(XxgkApply xxgkApply, String authUserId)
    {
        XxgkUser xxgkUser = xxgkUserService.selectBySsoUserId(authUserId);
        if (xxgkUser == null)
        {
            return;
        }

        xxgkApply.setApplicantUid(authUserId);
        xxgkApply.setApplicantType(xxgkUser.getUserType());

        // ---- 自然人（NATURAL）----
        if (ApplicantTypeEnum.NATURAL.getCode().equals(xxgkUser.getUserType()))
        {
            // 实名强制覆盖（非敏感字段）
            xxgkApply.setNatureName(xxgkUser.getNatureName());
            xxgkApply.setNatureIdcardType(xxgkUser.getIdCardType());
            // 20261128 敏感字段改造：实名敏感字段直接抄 XXGK_USER 的 SM 密文 + MASK 脱敏
            //   明文列已停用不再 SELECT（值为 null），必须抄 _sm/_mask，否则外网申请密文丢失
            xxgkApply.setIdCardNoSm(xxgkUser.getIdCardNumberSm());
            xxgkApply.setIdCardNoMask(xxgkUser.getIdCardNumberMask());
            xxgkApply.setContactPhoneSm(xxgkUser.getPhoneSm());
            xxgkApply.setContactPhoneMask(xxgkUser.getPhoneMask());

            // 可选字段：前端优先（SSO 注册时可能没填）
            if (StringUtils.isEmpty(xxgkApply.getNatureOrgName()))
            {
                xxgkApply.setNatureOrgName(xxgkUser.getUserWork());
            }
            // 邮箱：前端优先；前端未填则抄 XXGK_USER 的 SM/MASK（不再抄明文）
            if (StringUtils.isEmpty(xxgkApply.getContactEmail()))
            {
                xxgkApply.setEmailSm(xxgkUser.getEmailSm());
                xxgkApply.setEmailMask(xxgkUser.getEmailMask());
            }
            // 地址：前端优先；前端未填则抄 XXGK_USER 的 SM/MASK（不再抄明文）
            if (StringUtils.isEmpty(xxgkApply.getContactAddress()))
            {
                xxgkApply.setMailAddressSm(xxgkUser.getAddressSm());
                xxgkApply.setMailAddressMask(xxgkUser.getAddressMask());
            }
        }
        // ---- 企业/其他组织（CORP）----
        else if (ApplicantTypeEnum.CORP.getCode().equals(xxgkUser.getUserType()))
        {
            // === 实名强制覆盖（非敏感字段）===
            xxgkApply.setEntName(xxgkUser.getEntName());
            xxgkApply.setEntType(xxgkUser.getEntType());
            xxgkApply.setEntCreditCode(xxgkUser.getCreditCode());
            xxgkApply.setEntLegalPerson(xxgkUser.getLegalPerson());

            // === 可选字段：前端优先 ===
            // contactPhone 是【经办人】手机号（xxgk_apply 语义），不是法人代表手机号！
            // xxgk_user.LEGAL_MOBILE 是法人代表的（SSO 实名，不进申请单）；
            // xxgk_user 里没有"经办人手机号"列，所以前端没填时兜底抄 legalMobile 的 SM/MASK。
            // 20261128 改造：抄 legalMobileSm/Mask（明文列已停用）；前端填了明文则由 fillMaskFields 加密覆盖
            if (StringUtils.isEmpty(xxgkApply.getContactPhone()))
            {
                xxgkApply.setContactPhoneSm(xxgkUser.getLegalMobileSm());
                xxgkApply.setContactPhoneMask(xxgkUser.getLegalMobileMask());
            }
            if (StringUtils.isEmpty(xxgkApply.getEntContactName()))
            {
                xxgkApply.setEntContactName(xxgkUser.getContactPerson());
            }
            if (StringUtils.isEmpty(xxgkApply.getContactEmail()))
            {
                xxgkApply.setEmailSm(xxgkUser.getEmailSm());
                xxgkApply.setEmailMask(xxgkUser.getEmailMask());
            }
            if (StringUtils.isEmpty(xxgkApply.getContactAddress()))
            {
                xxgkApply.setMailAddressSm(xxgkUser.getAddressSm());
                xxgkApply.setMailAddressMask(xxgkUser.getAddressMask());
            }
            // 经办人手机号/邮箱/地址若为前端填写，SM 密文与 MASK 脱敏在 fillMaskFields 中按明文生成
        }

    }

    /**
     * 把用户在申请单里补齐的可选字段回写到 XXGK_USER（补全 SSO 注册时的空值）
     *
     * 为什么需要：
     *   SSO 二类接口只同步了实名字段（姓名/证件号/手机号等），工作单位、联系人、邮箱、地址
     *   等可选字段在统一认证注册时可能没填（非必填）。用户在申请单里补了这些值后，
     *   回写到 XXGK_USER → 下次再建申请单时自动回填，不用重复输入。
     *
     * 回写规则：
     *   ┌─────────────────────────────────────────────────────────────┐
     *   │ 只在 XXGK_USER 原值为 NULL/空时才回写！                       │
     *   │ 永远不覆盖 SSO 已经同步过来的值。                              │
     *   ├─────────────────────────────────────────────────────────────┤
     *   │ 自然人：natureOrgName → user_work                            │
     *   │        contactEmail   → email + email_mask                   │
     *   │        contactAddress → address + address_mask               │
     *   ├─────────────────────────────────────────────────────────────┤
     *   │ 法人： entContactName  → contact_person                      │
     *   │        contactEmail   → email + email_mask                   │
     *   │        contactAddress → address + address_mask               │
     *   └─────────────────────────────────────────────────────────────┘
     */
    private void syncUserOptionalFields(String authUserId, XxgkApply apply)
    {
        try
        {
            XxgkUser user = xxgkUserService.selectBySsoUserId(authUserId);
            if (user == null)
            {
                return;
            }

            boolean changed = false;

            if (ApplicantTypeEnum.NATURAL.getCode().equals(user.getUserType()))
            {
                // 自然人：补 user_work
                if (StringUtils.isEmpty(user.getUserWork()) && StringUtils.isNotEmpty(apply.getNatureOrgName()))
                {
                    user.setUserWork(apply.getNatureOrgName());
                    changed = true;
                }

            }
            else if (ApplicantTypeEnum.CORP.getCode().equals(user.getUserType()))
            {
                // 法人：补 contact_person
                if (StringUtils.isEmpty(user.getContactPerson()) && StringUtils.isNotEmpty(apply.getEntContactName()))
                {
                    user.setContactPerson(apply.getEntContactName());
                    changed = true;
                }
                // 法人：补 经办人手机号（按 phoneSm 是否为空判断 SSO 是否已同步）
                if (StringUtils.isEmpty(user.getPhoneSm()) && StringUtils.isNotEmpty(apply.getContactPhone()))
                {
                    user.setPhoneMask(DesensitizeUtils.phone(apply.getContactPhone()));
                    user.setPhoneSm(SensitiveCryptoHelper.encrypt(apply.getContactPhone()));
                    changed = true;
                }
                // 法人：补 ent_type
                if (StringUtils.isEmpty(user.getEntType()) && StringUtils.isNotEmpty(apply.getEntType()))
                {
                    user.setEntType(apply.getEntType());
                    changed = true;
                }
            }

            // 邮箱（自然人/法人共用同一列 EMAIL；按 emailSm 是否为空判断）
            if (StringUtils.isEmpty(user.getEmailSm()) && StringUtils.isNotEmpty(apply.getContactEmail()))
            {
                user.setEmailMask(DesensitizeUtils.email(apply.getContactEmail()));
                user.setEmailSm(SensitiveCryptoHelper.encrypt(apply.getContactEmail()));
                changed = true;
            }

            // 地址（自然人/法人共用同一列 ADDRESS；按 addressSm 是否为空判断）
            if (StringUtils.isEmpty(user.getAddressSm()) && StringUtils.isNotEmpty(apply.getContactAddress()))
            {
                user.setAddressMask(DesensitizeUtils.maskMiddle(apply.getContactAddress(), 3, 3));
                user.setAddressSm(SensitiveCryptoHelper.encrypt(apply.getContactAddress()));
                changed = true;
            }

            if (changed)
            {
                xxgkUserService.updateXxgkUser(user);
                log.info("回写 XXGK_USER 可选字段成功：authUserId={}", authUserId);
            }
        }
        catch (Exception e)
        {
            // 回写失败不影响申请单已提交（事务已提交），只记日志
            log.warn("回写 XXGK_USER 可选字段失败，不影响申请单：authUserId={}", authUserId, e);
        }
    }

    /**
     * 批量删除政府信息公开申请
     *
     * ⚠️ 用 POST + path variable 而非 DELETE，
     *    因为 Nginx/AAS9 中间件默认不允许 DELETE 方法穿透到后端
     *
     * 删除方式：Service 层 deleteXxgkApplyByIds 内部是软删除（DELETED_FLG=1 + updateBy/updateTime）
     *
     * 权限：xxgk:apply:remove
     *
     * @param ids 要删除的申请单主键数组（Spring 自动用逗号分隔解析）
     */
    @PreAuthorize("@ss.hasPermi('xxgk:apply:remove')")
    @Log(title = "政府信息公开申请", businessType = BusinessType.DELETE)
    @PostMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        // ---- 状态校验：仅未进入正式办理的申请允许删除 ----
        // Samr_inner 有 INPUT（录入中）状态，Samr_outer 只有 DRAFT/NEED_MODIFY
        // 已提交/办理中/已办结等状态一律拒绝删除，防止误删在办件
        String[] allowedStatus = {"INPUT", "DRAFT", "NEED_MODIFY"};
        for (Long id : ids)
        {
            XxgkApply apply = xxgkApplyService.selectXxgkApplyById(id);
            if (apply == null)
            {
                return AjaxResult.error("申请单不存在或已删除");
            }
            boolean ok = false;
            for (String s : allowedStatus)
            {
                if (s.equals(apply.getApplyStatus())) { ok = true; break; }
            }
            if (!ok)
            {
                return AjaxResult.error("申请单[" + apply.getApplyNo() + "]当前状态不允许删除");
            }
        }
        return toAjax(xxgkApplyService.deleteXxgkApplyByIds(ids, SecurityUtils.getUsername()));
    }

    /**
     * 撤销申请（三种场景）
     *
     * 申请单撤销是"状态逆向流转"，不同阶段走不同路径：
     *
     * 场景1：申请单 SUBMITTED 状态（尚未受理/形式审查前）
     *   → 状态机事件 WITHDRAW_APPLICATION
     *   → WithdrawApplicationRule 负责：SUBMITTED → DRAFT + 聚合更新办理单 + 双流水 + 回填 REVOKED
     *   → 用户可以重新编辑草稿再提交
     *
     * 场景2：已受理 + revoked_status=NEGO_REVOKE（办件员已发起协商撤销）
     *   → 状态机事件 CONFIRM_REVOKE
     *   → 状态机内部遍历所有关联办理单，逐个走撤销逻辑
     *   → 多办理单场景按 applyNo 批量处理，不需要逐个传 orderNo
     *
     * 场景3：已受理 + revoked_status != NEGO_REVOKE（办件员没发起协商）
     *   → 返回错误提示"请联系办件员发起协商撤销"
     *   → 防止用户单方面硬撤销破坏流程闭环
     *
     * 权限：xxgk:apply:revoke
     * body 参数（可选）：{ reason: "撤销原因" }，默认 "用户主动撤销"
     *
     * @param id 申请单主键
     * @param body 可选 JSON：{ reason: String } 撤销原因
     */
    @PreAuthorize("@ss.hasPermi('xxgk:apply:revoke')")
    @Log(title = "撤销政府信息公开申请", businessType = BusinessType.UPDATE)
    @PostMapping("/revoke/{id}")
    public AjaxResult revoke(@PathVariable("id") Long id, @RequestBody(required = false) Map<String, Object> body)
    {
        // 1. 先查申请单——确认存在 + 拿到 applyNo + 当前状态 + 撤销状态
        XxgkApply apply = xxgkApplyService.selectXxgkApplyById(id);
        if (apply == null)
        {
            return AjaxResult.error("申请不存在");
        }
        // applyStatus 决定走哪个场景
        String status = apply.getApplyStatus();
        // revokedStatus 用于区分"协商撤销中" vs "未发起协商"
        String revokedStatus = apply.getRevokedStatus();
        // 撤销原因——前端可选传，默认 "用户主动撤销"
        String reason = (body == null || body.get("reason") == null)
                ? "用户主动撤销"
                : String.valueOf(body.get("reason"));

        // ─────────────────────────────────────────────────────────────────────
        // 场景1：受理前（形式审查前）撤回草稿
        // ─────────────────────────────────────────────────────────────────────
        // 由 WithdrawApplicationRule 负责：
        //   ① SUBMITTED → DRAFT（状态逆向）
        //   ② 聚合更新关联办理单（取消所有办理单）
        //   ③ 双流水：XXGK_PROCESS_LOG + 业务专用日志
        //   ④ 回填 revokedStatus=REVOKED
        if (ApplyStatusEnum.SUBMITTED.getCode().equals(status))
        {
            TriggerContext ctx = new TriggerContext();
            ctx.setApplyNo(apply.getApplyNo());
            ctx.setCloseReason(reason);
            // operatorId/operatorRole/operatorName：统一收敛到父类 XxgkBaseController
            ctx.setOperatorId(getOperatorId());
            ctx.setOperatorRole(getXxgkRole());
            ctx.setOperatorName(getOperatorName());
            ctx.setOperatorIp(getOperatorIp());
            dispatcher.dispatch(StatusEventEnum.WITHDRAW_APPLICATION, ctx);
            return AjaxResult.success();
        }

        // ─────────────────────────────────────────────────────────────────────
        // 场景2：受理后 + 协商撤销中
        // ─────────────────────────────────────────────────────────────────────
        // revoked_status=NEGO_REVOKE 说明办件员已经在系统里发起了"协商撤销"流程
        // 此时用户确认撤销 → 走 CONFIRM_REVOKE
        // 不传 orderNo，状态机内部遍历 applyNo 下所有办理单批量处理
        if (RevokeStatusEnum.NEGO_REVOKE.getCode().equals(revokedStatus))
        {
            TriggerContext ctx = new TriggerContext();
            ctx.setApplyNo(apply.getApplyNo());
            ctx.setCloseReason(reason);
            // operatorId/operatorRole/operatorName：统一收敛到父类 XxgkBaseController
            ctx.setOperatorId(getOperatorId());
            ctx.setOperatorRole(getXxgkRole());
            ctx.setOperatorName(getOperatorName());
            ctx.setOperatorIp(getOperatorIp());
            // 注意：CONFIRM_REVOKE 没有 StatusEventEnum 枚举，直接用字符串
            dispatcher.dispatch("CONFIRM_REVOKE", ctx);
            return AjaxResult.success();
        }

        // ─────────────────────────────────────────────────────────────────────
        // 场景3：受理后 + 未协商 → 拒绝
        // ─────────────────────────────────────────────────────────────────────
        // 防止用户在办件员不知情的情况下单方面撤销，破坏办理单状态一致性
        return AjaxResult.error("办件员尚未发起协商撤销，暂不可自行撤销。请联系办件员");
    }


    // =====================================================================
    //  外网用户自助接口（不带 @PreAuthorize，改用 createBy 业务隔离）
    // =====================================================================

    /**
     * 查询当前用户草稿数量（我的申请页头部计数）
     *
     * 业务隔离：createBy = SecurityUtils.getUsername()
     *   系统框架 的 username 规则是：SSO 用户 = "sso_" + ssoUserId
     *   以此作为租户隔离，不同外网用户的申请单互不越权
     *
     * 统计口径：APPLY_STATUS = DRAFT 的申请单数量
     *
     * @return AjaxResult.data = 整数（草稿数量）
     */
    @GetMapping("/countDraft")
    public AjaxResult countDraft()
    {
        // 用 V_XXGK_APPLY_USER 视图（selectUserApplyList 是视图查询，带派生列）
        XxgkApplyUserVO query = new XxgkApplyUserVO();
        // ★ 关键：createBy 业务隔离——等价于 WHERE CREATE_BY = 当前用户
        query.setCreateBy(SecurityUtils.getUsername());
        // 只统计 DRAFT 状态
        query.setApplyStatus(ApplyStatusEnum.DRAFT.getCode());
        // 查全部（不分页），内存 count
        List<XxgkApplyUserVO> list = xxgkApplyService.selectUserApplyList(query);
        return AjaxResult.success(list.size());
    }

    /**
     * 查询当前用户本月已提交申请数量（收费阈值统计用）
     *
     * 业务规则：政府信息公开申请每月前 N 件免费，超过 N 件收费
     *   本接口给前端算"当前用户本月已经申请了多少件"
     *   前端据此决定是否弹出收费提示
     *
     * 统计口径：
     *   - 时间范围：本月 1 号 00:00:00 ~ 下月 1 号 00:00:00（左闭右开）
     *   - APPLY_AT 在范围内
     *   - 排除 DRAFT 状态（草稿不算已提交）
     *
     * @return AjaxResult.data = 整数（本月已提交数量）
     */
    @GetMapping("/countCurrentMonth")
    public AjaxResult countCurrentMonth()
    {
        java.util.Calendar cal = java.util.Calendar.getInstance();

        // ---- 计算本月开始时间：本月第一天 00:00:00 ----
        cal.set(java.util.Calendar.DAY_OF_MONTH, 1);
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String monthStart = sdf.format(cal.getTime());

        // ---- 计算本月结束时间：下月第一天 00:00:00 ----
        // SQL 用 >= monthStart AND < monthEnd（左闭右开，不重叠）
        cal.add(java.util.Calendar.MONTH, 1);
        String monthEnd = sdf.format(cal.getTime());

        // ---- 组装查询条件 ----
        XxgkApplyUserVO query = new XxgkApplyUserVO();
        query.setCreateBy(SecurityUtils.getUsername());  // ★ 业务隔离
        // 系统框架 的 params 是 Map，Mapper XML 用 #{params.beginTime} 取值
        query.getParams().put("beginTime", monthStart);
        query.getParams().put("endTime", monthEnd);

        // ---- 查询 + 内存过滤 ----
        // 先查本月所有申请（包括草稿），再用 stream 过滤掉 DRAFT
        // 这样做是因为 Mapper XML 的时间条件是写死在 params 里的，方便扩展
        List<XxgkApplyUserVO> monthList = xxgkApplyService.selectUserApplyList(query);
        long count = monthList.stream()
                // applyAt 非空（理论上必有） + 状态非 DRAFT
                .filter(a -> a.getApplyAt() != null && !ApplyStatusEnum.DRAFT.getCode().equals(a.getApplyStatus()))
                .count();
        return AjaxResult.success((int) count);
    }

    /**
     * 外网用户"我的申请"列表
     *
     * 数据源：V_XXGK_APPLY_USER 视图（不是 XXGK_APPLY 表）
     *   视图负责把 XXGK_APPLY + XXGK_PROC_ORDER（最新一条办理单）关联起来，
     *   派生出 outerStatus / canResubmit / canUploadSupp / canRevoke 等前端需要的判断列
     *
     * 业务隔离：createBy = SecurityUtils.getUsername()（WHERE CREATE_BY = 当前用户）
     * 分页：系统框架 startPage() 自动处理
     *
     * @param xxgkApply 查询条件（Spring 自动绑定，支持 applyNo/applyStatus 等）
     * @return TableDataInfo
     */
    @GetMapping("/myList")
    public TableDataInfo myList(XxgkApplyUserVO xxgkApply)
    {
        startPage();
        // ★ 关键：业务隔离——防止用户越权查他人申请单
        xxgkApply.setCreateBy(SecurityUtils.getUsername());
        List<XxgkApplyUserVO> list = xxgkApplyService.selectUserApplyList(xxgkApply);
        return getDataTable(list);
    }

    /**
     * 外网用户查看自己的申请详情
     *
     * 数据源：V_XXGK_APPLY_USER 视图（同 myList）
     * 业务隔离：selectUserApplyById 内部用 id + createBy 双重条件查询，
     *   别人传 id 过来但 createBy 不匹配 → 返回 null → "申请不存在或无权查看"
     *
     * 派生列包括：
     *   outerStatus       —— 对外展示的状态文案（如"办理中"而非 PROCESSING）
     *   canResubmit       —— 是否可以重新提交（被打回需补正/NEED_MODIFY）
     *   canUploadSupp     —— 是否可以上传补正材料（WAIT_SUPP）
     *   canRevoke         —— 是否可以撤销（SUBMITTED 或 NEGO_REVOKE）
     *   canDownload       —— 是否可以下载答复文书
     *
     * @param id 申请单主键
     * @return AjaxResult.data = XxgkApplyUserVO（含所有派生列）
     */
    @GetMapping("/myDetail/{id}")
    public AjaxResult myDetail(@PathVariable("id") Long id)
    {
        // 传入 createBy 让 Service 层做双重过滤
        XxgkApplyUserVO vo = xxgkApplyService.selectUserApplyById(id, SecurityUtils.getUsername());
        if (vo == null)
        {
            // null 可能是两种情况：①申请单不存在 ②越权看他人申请
            // 统一返回"或"让用户无法枚举探测
            return AjaxResult.error("申请不存在或无权查看");
        }
        // 本人编辑回显：通信地址为可编辑字段，解密 _SM 回填明文供前端编辑；
        // 仅本人可见（selectUserApplyById 已按 id+createBy 双重过滤），详情页展示用 mailAddressMask 不受影响
        if (StringUtils.isNotEmpty(vo.getMailAddressSm()))
        {
            vo.setContactAddress(SensitiveCryptoHelper.decrypt(vo.getMailAddressSm()));
        }
        return AjaxResult.success(vo);
    }

    /**
     * 外网用户查询自己申请单的对外文书列表
     *
     * 业务含义：办件员对申请作出答复后上传答复书（ANSWER_DOC），
     *   发起补正时上传补正通知书（SUPPLEMENT_DOC），延期时上传延期告知书（EXTEND_DOC）。
     *   这三类文书都需要送达申请人，外网详情页统一展示在"相关文书"区域。
     *
     * 权限校验流程：
     *   1. applyNo 非空校验
     *   2. 查 XXGK_APPLY 拿到 createBy
     *   3. 比对 SecurityUtils.getUsername() == apply.createBy → 是本人 → 放行
     *   4. 调 xxgkAttachService.selectAttachList() 拿 display_flg=1 的附件，
     *      再按类型白名单过滤出答复书/补正通知书/延期告知书
     *
     * 为什么不用视图 V_XXGK_APPLY_USER：
     *   文书是多记录（一个申请单可能多份文书），而视图是一行一申请单
     *   所以单独调附件 Service
     *
     * @param applyNo 申请单号（业务主键）
     * @return AjaxResult.data = List<XxgkAttach>（display_flg=1 且类型为答复书/补正通知书/延期告知书）
     */
    @GetMapping("/replyDocs/{applyNo}")
    public AjaxResult replyDocs(@PathVariable("applyNo") String applyNo)
    {
        if (StringUtils.isEmpty(applyNo))
        {
            return AjaxResult.error("申请单号不能为空");
        }
        // ★ 业务隔离第一步：查申请单 + 比 createBy
        XxgkApply apply = xxgkApplyService.selectXxgkApplyByApplyNo(applyNo);
        if (apply == null)
        {
            return AjaxResult.error("申请单不存在");
        }
        if (!SecurityUtils.getUsername().equals(apply.getCreateBy()))
        {
            return AjaxResult.error("无权查看他人申请单的答复文书");
        }
        // 查询对外可见文书（display_flg=1），再按类型白名单过滤：
        // 答复书 / 补正通知书 / 延期告知书对外公开，征询函、申请书PDF 等内部文书不对外
        XxgkAttach query = new XxgkAttach();
        query.setDisplayFlg(1);
        query.setApplyNo(applyNo);
        List<XxgkAttach> all = xxgkAttachService.selectAttachList(query);
        List<XxgkAttach> list = new java.util.ArrayList<>();
        for (XxgkAttach a : all)
        {
            String type = a.getAttachType();
            if (AttachTypeEnum.ANSWER_DOC.getCode().equals(type)
                    || AttachTypeEnum.SUPPLEMENT_DOC.getCode().equals(type)
                    || AttachTypeEnum.EXTEND_DOC.getCode().equals(type))
            {
                list.add(a);
            }
        }
        return AjaxResult.success(list);
    }

    /**
     * 外网用户查询自己申请单的附件列表（申请材料 + 补正材料，不含内部文书）
     *
     * 过滤机制（两层，缺一不可）：
     *   ① DISPLAY_FLG=1 —— 主过滤，写入侧已按附件类型落值（见 AttachTypeEnum.outerVisible），
     *      外网只取对外可见的附件；存量数据该字段可能仍为 1，故需第②层兜底
     *   ② 类型排除 —— 兜底，排除内部流转文书：
     *      CONSULT_DOC           征询函（征求第三方意见告知书，办件员内部流转）
     *      CO_ISSUE_CONSULT_DOC  联合发文征求意见函（内部流转）
     *      ANSWER_DOC            答复书（单独走 /replyDocs 接口，避免重复展示）
     *
     * 返回内容分三类（前端按 attachType 分组展示）：
     *   ID_CARD / ENT_LICENSE —— 证件照/营业执照
     *   APPLY_MAT             —— 申请材料（用户提交的）
     *   SUPPLEMENT_MAT        —— 补正材料（用户补充的）
     *
     * 权限校验流程同 replyDocs：applyNo → 查申请单 → 比 createBy
     *
     * @param applyNo 申请单号
     * @return AjaxResult.data = List<XxgkAttach>（display_flg=1 且排除内部文书）
     */
    @GetMapping("/attachs/{applyNo}")
    public AjaxResult attachs(@PathVariable("applyNo") String applyNo)
    {
        if (StringUtils.isEmpty(applyNo))
        {
            return AjaxResult.error("申请单号不能为空");
        }
        // ★ 业务隔离
        XxgkApply apply = xxgkApplyService.selectXxgkApplyByApplyNo(applyNo);
        if (apply == null)
        {
            return AjaxResult.error("申请单不存在");
        }
        if (!SecurityUtils.getUsername().equals(apply.getCreateBy()))
        {
            return AjaxResult.error("无权查看他人申请单的附件");
        }
        // 查全部附件（含内部文书）
        XxgkAttach query = new XxgkAttach();
        query.setDisplayFlg(1);
        query.setApplyNo(applyNo);
        List<XxgkAttach> all = xxgkAttachService.selectAttachList(query);
        // 内存过滤掉内部文书——保持 Mapper XML 简单（只做按 applyNo 查），过滤逻辑在 Controller 集中
        List<XxgkAttach> filtered = new java.util.ArrayList<>();
        for (XxgkAttach a : all)
        {
            String type = a.getAttachType();
            // 内部征询类文书与答复书不在此接口返回（答复书走 /replyDocs 单独接口），统一用枚举比较避免字面量硬编码
            if (AttachTypeEnum.CONSULT_DOC.getCode().equals(type)
                    || AttachTypeEnum.CO_ISSUE_CONSULT_DOC.getCode().equals(type)
                    || AttachTypeEnum.ANSWER_DOC.getCode().equals(type))
            {
                continue;
            }
            filtered.add(a);
        }
        return AjaxResult.success(filtered);
    }

    /**
     * 申请人上传补正材料确认提交
     *
     * 业务流程：
     *   1. 办件员在形式审查阶段发现材料不全 → 走状态机 REQUEST_SUPPLEMENT →
     *      申请单 PROCESSING + 办理单 WAIT_SUPP + 前端按钮位 CAN_UPLOAD_SUPP=true
     *   2. 申请人在外网"我的申请详情"看到"需要补正材料"提示
     *   3. 调 /xxgk/upload/temp 上传补正文件（attachType=SUPPLEMENT_MAT）
     *      后端 insertTemp 写 XXGK_ATTACH（APPLY_NO=null），返回真实 attachId
     *   4. 用户点"确认提交" → 前端把 validAttachIds/deletedAttachIds/attachType/attachSource
     *      塞进请求体 extraParams，调本接口
     *   5. 后端校验 + 触发状态机 UPLOAD_SUPPLEMENT_MATERIAL
     *      → 办理单 SUPP_STATUS 从 WAIT_SUPP → SUPP_COMPLETED
     *      → 办理单 SUPP_RECEIVE_AT 回填当前时间
     *      → 聚合更新申请单 SUPP_STATUS + SUPP_RECEIVE_AT
     *      → 状态机内部 processOaAttachments：转正 valid temp 附件 + 软删已删除的
     *      → 办件员工作台看到补正已完成，可以继续后续审查
     *
     * 权限：xxgk:apply:edit
     * 日志：@Log 记录 UPDATE
     *
     * @param applyNo 申请单号（路径变量）
     * @param body    请求体（可选）：{ validAttachIds, deletedAttachIds, attachType, attachSource }
     */
    @PreAuthorize("@ss.hasPermi('xxgk:apply:edit')")
    @Log(title = "上传补正材料", businessType = BusinessType.UPDATE)
    @PostMapping("/suppMaterial/{applyNo}")
    public AjaxResult uploadSuppMaterial(
            @PathVariable("applyNo") String applyNo,
            @RequestBody(required = false) Map<String, Object> body)
    {
        if (StringUtils.isEmpty(applyNo))
        {
            return AjaxResult.error("申请单号不能为空");
        }
        // ★ 业务隔离 + 存在性校验
        XxgkApply apply = xxgkApplyService.selectXxgkApplyByApplyNo(applyNo);
        if (apply == null)
        {
            return AjaxResult.error("申请单不存在");
        }
        if (!SecurityUtils.getUsername().equals(apply.getCreateBy()))
        {
            return AjaxResult.error("无权操作他人申请单");
        }
        // ── 校验2：申请单状态 + 补正状态 ────────────────────────────────────
        // F-04-047：受理后分拨前（ACCEPTED）补正挂申请单，分拨后（PROCESSING）补正挂办理单；
        // 两种状态均允许，且当前 suppStatus 必须 = WAIT_SUPP（有待补正任务）
        String applyStatus = apply.getApplyStatus();
        boolean statusAllowed = ApplyStatusEnum.ACCEPTED.getCode().equals(applyStatus)
                || ApplyStatusEnum.PROCESSING.getCode().equals(applyStatus);
        if (!statusAllowed)
        {
            return AjaxResult.error("申请单当前状态不允许上传补正材料");
        }
        if (!SuppStatusEnum.WAIT_SUPP.getCode().equals(apply.getSuppStatus()))
        {
            return AjaxResult.error("申请单当前没有待补正任务");
        }
        // ★ 组装 extraParams 传给 Service，状态机 Rule 内部 processOaAttachments 会消费
        Map<String, Object> extraParams = body != null ? body : new java.util.HashMap<>();
        // attachType 默认 SUPPLEMENT_MAT，attachSource 默认 APPLICANT
        if (!extraParams.containsKey("attachType"))   extraParams.put("attachType",   "SUPPLEMENT_MAT");
        if (!extraParams.containsKey("attachSource")) extraParams.put("attachSource", "APPLICANT");
        // Service 层内部继续分流：无办理单走申请单级（场合1），有办理单走唯一 WAIT_SUPP 办理单（场合2）
        apply.setUpdateBy(SecurityUtils.getUsername());
        // operatorName：Controller 组装好（Service 不碰 SecurityUtils），通过 apply.params 透传
        fillOperatorParams(apply);
        xxgkApplyService.uploadSuppMaterial(apply, extraParams);
        return AjaxResult.success();
    }

    // =====================================================================
    //  私有辅助方法
    // =====================================================================

    /**
     * 判断申请来源是否为"邮寄"或"窗口提交"
     *
     * 业务含义：
     *   线上申请（WEBSITE）—— 用户通过samr-outer提交的
     *   窗口申请（WINDOW）—— 用户亲自到政务大厅提交 → 用户提交时即"已收到"
     *   邮寄申请（MAIL）—— 用户邮寄材料 → 窗口收到时即"已收到"
     *
     * 用途：add() 里 WINDOW/MAIL 自动 setReceiveAt(new Date())
     *
     * @param apply 申请单
     * @return true = 邮寄或窗口，false = 线上
     */
    private boolean isOffline(XxgkApply apply)
    {
        String src = apply.getApplySource();
        return !ApplySourceEnum.WEBSITE.getCode().equals(src) && apply.getReceiveFlag() == 1;
    }
}
