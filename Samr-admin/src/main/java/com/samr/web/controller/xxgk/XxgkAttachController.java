package com.samr.web.controller.xxgk;

import java.util.List;
import javax.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import com.samr.common.utils.StringUtils;
import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkAttach;
import com.samr.xxgk.service.IXxgkApplyService;
import com.samr.xxgk.service.IXxgkAttachService;

/**
 * ============================================================================
 * XxgkAttachController —— 附件管理（元数据 CRUD + 预览 + 下载）
 * ============================================================================
 *
 * 本 Controller 分两类端点：
 *
 *   ① 管理类（带 @PreAuthorize，走 系统框架 标准权限体系）
 *     GET    /xxgk/attach/list           —— 分页查询附件列表（xxgk:attach:list）
 *     GET    /xxgk/attach/{id}           —— 查询单个附件详情（xxgk:attach:query）
 *     POST   /xxgk/attach                —— 新增附件（xxgk:attach:add）
 *     POST   /xxgk/attach/update          —— 修改附件（xxgk:attach:edit）
 *     POST   /xxgk/attach/{ids}          —— 批量删除附件（xxgk:attach:remove）
 *     GET    /xxgk/attach/apply/{applyNo} —— 按申请单号查附件（xxgk:attach:query）
 *     GET    /xxgk/attach/order/{orderNo} —— 按办理单号查附件（xxgk:attach:query）
 *
 *   ② 预览/下载类（⚠️ 不带 @PreAuthorize，改用 checkAccessPermission 业务校验）
 *     GET /xxgk/attach/preview/{id}  —— inline 预览（浏览器内嵌显示，图片/PDF 等）
 *     GET /xxgk/attach/download/{id} —— attachment 下载（触发浏览器下载，更新下载次数）
 *
 * ⭐ 为什么预览/下载不加 @PreAuthorize：
 *   前端通过 iframe、window.open、link.click 直接访问 URL 时，
 *   无法在 URL 参数中携带 Token（axios 请求头里才有），
 *   如果加了 @PreAuthorize 会导致 401。
 *   改用 Service 层 checkAccessPermission() 做"粗粒度"业务校验：
 *     - 内网用户（admin / 有 *:*:* / 有 xxgk:attach:query）→ 放行全部
 *     - 外网用户：只能访问自己申请单的附件 + 征询文书(CONSULT_DOC)不公开
 *
 * 下载/预览的物理文件获取逻辑在 XxgkAttachServiceImpl.writeFileToResponse()：
 *   attach.objectId 有值 → DCS 下载
 *   attach.objectId 为空 → 本地磁盘下载
 * ============================================================================
 */
@RestController
@RequestMapping("/xxgk/attach")
public class XxgkAttachController extends BaseController
{
    private static final Logger log = LoggerFactory.getLogger(XxgkAttachController.class);

    @Autowired
    private IXxgkAttachService attachService;

    @Autowired
    private IXxgkApplyService applyService;

    // ============================================================================
    // ① 管理类端点（带 @PreAuthorize）
    // ============================================================================

    /**
     * 分页查询附件列表（内网管理端用）
     * startPage() 由 系统框架 拦截器自动从 request 参数中取 pageNum/pageSize
     */
    @PreAuthorize("@ss.hasPermi('xxgk:attach:list')")
    @GetMapping("/list")
    public TableDataInfo list(XxgkAttach attach)
    {
        startPage();
        List<XxgkAttach> list = attachService.selectAttachList(attach);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('xxgk:attach:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(attachService.selectAttachById(id));
    }

    @PreAuthorize("@ss.hasPermi('xxgk:attach:add')")
    @Log(title = "附件管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XxgkAttach attach)
    {
        return toAjax(attachService.insertAttach(attach));
    }

    @PreAuthorize("@ss.hasPermi('xxgk:attach:edit')")
    @Log(title = "附件管理", businessType = BusinessType.UPDATE)
    @PostMapping("/update")
    public AjaxResult edit(@RequestBody XxgkAttach attach)
    {
        return toAjax(attachService.updateAttach(attach));
    }

    @PreAuthorize("@ss.hasPermi('xxgk:attach:remove')")
    @Log(title = "附件管理", businessType = BusinessType.DELETE)
    @PostMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        // deleteAttachByIds 内部做软删除（DELETED_FLG=1），同时记录 updateBy
        return toAjax(attachService.deleteAttachByIds(ids, SecurityUtils.getUsername()));
    }

    /** 按申请单号查附件（外网申请详情页用，带 @PreAuthorize 是因为前端调 API 走 axios 能带 Token） */
    @PreAuthorize("@ss.hasPermi('xxgk:attach:query')")
    @GetMapping("/apply/{applyNo}")
    public AjaxResult getByApplyNo(@PathVariable("applyNo") String applyNo)
    {
        List<XxgkAttach> list = attachService.selectAttachByApplyNo(applyNo);
        return AjaxResult.success(list);
    }

    @PreAuthorize("@ss.hasPermi('xxgk:attach:query')")
    @GetMapping("/order/{orderNo}")
    public AjaxResult getByOrderNo(@PathVariable("orderNo") String orderNo)
    {
        List<XxgkAttach> list = attachService.selectAttachByOrderNo(orderNo);
        return AjaxResult.success(list);
    }

    // ============================================================================
    // ② 预览端点（⚠️ 无 @PreAuthorize，改用 checkAccessPermission 业务校验）
    // ============================================================================
    /**
     * 附件预览（inline 方式，浏览器内嵌显示）
     * Content-Disposition: inline —— 浏览器尝试在当前窗口内渲染（图片直接显示、PDF 用浏览器内置 PDF 阅读器）
     *
     * 典型调用方：
     *   外网 XxgkFileUpload.handlePreview() —— 文件有 attachId 时走此接口拿 blob 再 window.open
     *   外网/内网 FilePreview 组件 —— 图片/PDF 时用 iframe src 直接内嵌此 URL
     *   内网 workbench/detail —— 自定义文件列表里"查看"按钮
     */
    @Log(title = "附件预览", businessType = BusinessType.OTHER)
    @GetMapping("/preview/{id}")
    public void previewFile(@PathVariable("id") Long id, HttpServletResponse response)
    {
        try
        {
            AjaxResult checkResult = checkAccessPermission(id);  // ⭐ 业务权限校验（替代 @PreAuthorize）
            if (checkResult != null)
            {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            attachService.previewFile(id, response);             // 走 Service：objectId 空→本地 非空→DCS
        }
        catch (Exception e)
        {
            log.error("预览附件失败,附件ID:{}", id, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    // ============================================================================
    // ③ 下载端点（⚠️ 无 @PreAuthorize，同样走业务校验）
    // ============================================================================
    /**
     * 附件下载（attachment 方式，触发浏览器下载）
     * Content-Disposition: attachment —— 浏览器弹"另存为"对话框
     *
     * 额外行为：下载完成后自动更新 XXGK_ATTACH.download_count（+1）
     *
     * 典型调用方：
     *   外网 FilePreview 组件"下载文件"按钮 —— file-saver 库 saveAs(blob, fileName)
     *   外网/内网附件列表 —— link.click() 直接触发浏览器下载
     */
    @Log(title = "附件下载", businessType = BusinessType.OTHER)
    @GetMapping("/download/{id}")
    public void downloadFile(@PathVariable("id") Long id, HttpServletResponse response)
    {
        try
        {
            AjaxResult checkResult = checkAccessPermission(id);  // ⭐ 业务权限校验
            if (checkResult != null)
            {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            attachService.downloadFile(id, response);              // Service 内部含 downloadCount 更新
        }
        catch (Exception e)
        {
            log.error("下载附件失败,附件ID:{}", id, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    // ============================================================================
    // checkAccessPermission —— 业务权限校验（替代 @PreAuthorize）
    // ============================================================================

    /**
     * 访问权限校验（预览/下载端点共用）
     *
     * 规则（按优先级从高到低）：
     *
     *   ① 超级管理员 / 有通配权限 *:*:* / 有 xxgk:attach:query
     *      → 内网用户，放行全部附件（包括征询文书）
     *
     *   ② 外网用户的对外可见标记拦截
     *      display_flg != 1（征询函、申请书PDF 等内部文书）
     *      → 不对外网用户公开，与列表接口的 display_flg 过滤保持一致，
     *        防止知道 attachId 后直接预览/下载绕过列表
     *
     *   ③ 外网用户的敏感文书拦截
     *      attachType=CONSULT_DOC（征询文书）
     *      → 不对外网用户公开（保护涉密/敏感业务内容）
     *
     *   ④ 外网用户的归属校验
     *      必须是该 attach 所属 applyNo 的 applicantUid === 当前登录账号
     *      → 外网用户 userName 即为 SSO 登录账号（authUserId），以此比对
     *      无 applyNo 的附件（如系统生成的文书）→ 外网用户无权访问（默认拦截）
     *
     * @param id 附件 ID
     * @return null=校验通过  非null=校验失败（返回 AjaxResult.error 含错误信息）
     */
    private AjaxResult checkAccessPermission(Long id)
    {
        XxgkAttach attach = attachService.selectAttachById(id);
        if (attach == null)
        {
            return AjaxResult.error("附件不存在");
        }

        // ---- ① 内网判断 ----
        // 系统框架 中 admin 用户（userId=1）的权限集合为 ["*:*:*"]，不含具体权限串，需单独判断
        boolean isAdmin   = SecurityUtils.getLoginUser().getUser().isAdmin();
        boolean hasAll    = SecurityUtils.getLoginUser().getPermissions().contains("*:*:*");
        boolean hasAttach = SecurityUtils.getLoginUser().getPermissions().contains("xxgk:attach:query");
        if (isAdmin || hasAll || hasAttach)
        {
            return null;  // 内网用户，放行全部
        }

        // ---- ② 外网用户：display_flg != 1 的内部文书不可见 ----
        if (attach.getDisplayFlg() == null || attach.getDisplayFlg() != 1)
        {
            return AjaxResult.error("无权访问该附件");
        }

        // ---- ③ 外网用户：征询类内部文书不公开 ----
        if ("CONSULT_DOC".equals(attach.getAttachType())
                || "CO_ISSUE_CONSULT_DOC".equals(attach.getAttachType()))
        {
            return AjaxResult.error("无权访问敏感文书");
        }

        // ---- ④ 外网用户：只能访问自己申请单的附件 ----
        if (StringUtils.isNotEmpty(attach.getApplyNo()))
        {
            XxgkApply apply = applyService.selectXxgkApplyByApplyNo(attach.getApplyNo());
            if (apply == null)
            {
                return AjaxResult.error("关联申请单不存在");
            }
            String currentUid = SecurityUtils.getLoginUser().getUser().getUserName();
            if (!currentUid.equals(apply.getApplicantUid()))
            {
                return AjaxResult.error("无权访问他人附件");
            }
        }

        return null;  // 放行
    }
}
