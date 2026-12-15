package com.samr.xxgk.service;

import java.util.List;
import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkProcOrder;

/**
 * PDF 生成 Service 接口
 *
 * @author samr
 */
public interface IXxgkPdfService
{
    /**
     * 生成政府信息公开申请书 PDF
     *
     * @param apply    申请受理单
     * @param procOrder 办理单（含OA文书号等）
     * @return PDF 字节流
     */
    byte[] generateApplyPdf(XxgkApply apply, XxgkProcOrder procOrder);

    /**
     * 给图片添加半透明水印
     *
     * @param imageBytes 原始图片字节流
     * @param watermarkText 水印文字（如申请号）
     * @return 加水印后的图片字节流
     */
    byte[] addWatermark(byte[] imageBytes, String watermarkText);

    /**
     * 将图片追加到已有PDF末尾，每张图片占一页
     *
     * @param pdfBytes 原始PDF字节流
     * @param images 图片字节流列表（已加水印）
     * @return 合并后的PDF字节流
     */
    byte[] appendImagesToPdf(byte[] pdfBytes, List<byte[]> images);
}
