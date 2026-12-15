package com.samr.web.controller.xxgk;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.util.Date;
import java.util.List;
import javax.servlet.http.HttpServletResponse;

import com.samr.common.utils.SecurityUtils;
import com.samr.xxgk.enums.ProcOrderStatusEnum;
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
import com.samr.common.utils.StringUtils;
import com.samr.common.utils.poi.ExcelUtil;
import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.service.IXxgkApplyService;
import com.samr.xxgk.service.IXxgkPdfService;
import com.samr.xxgk.service.IXxgkProcOrderService;

/**
 * 政府信息公开办理单 Controller
 *
 * @author samr
 */
@RestController
@RequestMapping("/xxgk/procOrder")
public class XxgkProcOrderController extends BaseController
{
    private static final Logger log = LoggerFactory.getLogger(XxgkProcOrderController.class);

    @Autowired
    private IXxgkProcOrderService xxgkProcOrderService;

    @Autowired
    private IXxgkApplyService xxgkApplyService;

    @Autowired
    private IXxgkPdfService xxgkPdfService;

    /**
     * 查询政府信息公开办理单列表
     */
    @PreAuthorize("@ss.hasPermi('xxgk:procOrder:list')")
    @GetMapping("/list")
    public TableDataInfo list(XxgkProcOrder xxgkProcOrder)
    {
        startPage();
        List<XxgkProcOrder> list = xxgkProcOrderService.selectXxgkProcOrderList(xxgkProcOrder);
        return getDataTable(list);
    }

    /**
     * 导出政府信息公开办理单列表
     *
     * 导出范围：前端勾选行时传 ids，只导出勾选数据；未勾选则按当前筛选条件导出全量。
     * 注：路径固定为 /export，避免被 @PostMapping("/{ids}") 当作删除接口解析主键而报类型转换错误。
     */
    @PreAuthorize("@ss.hasPermi('xxgk:procOrder:export')")
    @Log(title = "办理单管理", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XxgkProcOrder xxgkProcOrder)
    {
        List<XxgkProcOrder> list = xxgkProcOrderService.selectXxgkProcOrderList(xxgkProcOrder);
        ExcelUtil<XxgkProcOrder> util = new ExcelUtil<XxgkProcOrder>(XxgkProcOrder.class);
        util.exportExcel(response, list, "办理单数据");
    }

    /**
     * 查询指定年份已存在办理单的最大序号（全局）
     * 用于分拨司局对话框计算下一个文书号序号
     */
    @PreAuthorize("@ss.hasPermi('xxgk:procOrder:query')")
    @GetMapping("/maxSeq/{year}")
    public AjaxResult getMaxSeq(@PathVariable("year") Integer year)
    {
        int maxSeq = xxgkProcOrderService.getMaxOrderSeqByYear(year);
        return AjaxResult.success(maxSeq);
    }

    /**
     * 获取政府信息公开办理单详细
     */
    @PreAuthorize("@ss.hasPermi('xxgk:procOrder:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return AjaxResult.success(xxgkProcOrderService.selectXxgkProcOrderById(id));
    }

    /**
     * 新增政府信息公开办理单
     */
    @PreAuthorize("@ss.hasPermi('xxgk:procOrder:add')")
    @Log(title = "政府信息公开办理单", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XxgkProcOrder xxgkProcOrder)
    {
        xxgkProcOrder.setCreateBy(SecurityUtils.getUsername());
        xxgkProcOrder.setCreateTime(new Date());
        return toAjax(xxgkProcOrderService.insertXxgkProcOrder(xxgkProcOrder));
    }

    /**
     * 修改政府信息公开办理单
     */
    @PreAuthorize("@ss.hasPermi('xxgk:procOrder:edit')")
    @Log(title = "政府信息公开办理单", businessType = BusinessType.UPDATE)
    @PostMapping("/update")
    public AjaxResult edit(@RequestBody XxgkProcOrder xxgkProcOrder)
    {
        xxgkProcOrder.setUpdateBy(SecurityUtils.getUsername());
        xxgkProcOrder.setUpdateTime(new Date());
        return toAjax(xxgkProcOrderService.updateXxgkProcOrder(xxgkProcOrder));
    }

    /**
     * 删除政府信息公开办理单
     */
    @PreAuthorize("@ss.hasPermi('xxgk:procOrder:remove')")
    @Log(title = "政府信息公开办理单", businessType = BusinessType.DELETE)
    @PostMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        String userName = SecurityUtils.getUsername();
        return toAjax(xxgkProcOrderService.deleteXxgkProcOrderByIds(ids,userName));
    }

    /**
     * 下载政府信息公开申请书 PDF
     *
     * 仅在办理单已转办OA后可下载（通过procOrder存在且orderNo非空判断）
     *
     * @param id 办理单ID
     */
    @PreAuthorize("@ss.hasPermi('xxgk:procOrder:export')")
    @Log(title = "政府信息公开申请书", businessType = BusinessType.EXPORT)
    @GetMapping("/exportApplyPdf/{id}")
    public void exportApplyPdf(@PathVariable("id") Long id, HttpServletResponse response)
    {
        try
        {
            // 1. 查询办理单
            XxgkProcOrder procOrder = xxgkProcOrderService.selectXxgkProcOrderById(id);
            if (procOrder == null)
            {
                response.setContentType("application/json;charset=utf-8");
                response.getWriter().write("{\"code\":500,\"msg\":\"办理单不存在\"}");
                return;
            }

            // 2. 校验办理单状态是否为已分拨（TRANSFERRED）
            if (!ProcOrderStatusEnum.TRANSFERRED.getCode().equals(procOrder.getProcStatus()))
            {
                response.setContentType("application/json;charset=utf-8");
                response.getWriter().write("{\"code\":500,\"msg\":\"办理单未分拨司局，无法下载申请书\"}");
                return;
            }

            // 3. 查询关联的申请单
            XxgkApply apply = xxgkApplyService.selectXxgkApplyByApplyNo(procOrder.getApplyNo());
            if (apply == null)
            {
                response.setContentType("application/json;charset=utf-8");
                response.getWriter().write("{\"code\":500,\"msg\":\"关联的申请受理单不存在\"}");
                return;
            }

            // 4. 生成 PDF
            byte[] pdfBytes = xxgkPdfService.generateApplyPdf(apply, procOrder);

            // 5. 输出 PDF 流（文件名格式：公开办字[2026]001.pdf）
            String fileName = "公开办字[" + procOrder.getOrderYear() + "]"
                    + String.format("%03d", procOrder.getOrderSeq()) + ".pdf";
            response.setContentType("application/pdf");
            response.setHeader("Content-Disposition",
                    "attachment;filename=" + URLEncoder.encode(fileName, "UTF-8"));
            response.setContentLength(pdfBytes.length);
            OutputStream os = response.getOutputStream();
            os.write(pdfBytes);
            os.flush();
            os.close();
        }
        catch (Exception e)
        {
            log.error("下载申请书PDF失败, procOrderId=" + id, e);
            try
            {
                response.setContentType("application/json;charset=utf-8");
                response.getWriter().write("{\"code\":500,\"msg\":\"申请书PDF生成失败：" + e.getMessage() + "\"}");
            }
            catch (IOException ignored)
            {
            }
        }
    }
}
