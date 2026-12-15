package com.samr.xxgk.utils;

import com.lowagie.text.pdf.PdfReader;

/**
 * ============================================================================
 * XxgkPdfValidateUtil —— 营业执照 PDF 校验（F-05-013）
 * ============================================================================
 *
 * 说明：
 *   ① PDF 不做水印、不重写文件，仅做"大小 / 可解析性 / 页数"校验后原样存储；
 *   ② 加密 PDF 系统不接受，但不做专门识别与提示，统一按"无法解析"通用拒收；
 *   ③ 校验失败抛 IllegalArgumentException，由调用方转成业务提示（拒收）；
 *   ④ 抽出独立工具类是为了可单元测试（不依赖 Spring 上下文）。
 * ============================================================================
 */
public final class XxgkPdfValidateUtil
{
    /** PDF 大小上限 10MB（图片/PDF/其他附件统一口径，与前端、Controller 对齐） */
    public static final long MAX_PDF_BYTES = 10L * 1024 * 1024;
    /** PDF 页数上限 */
    public static final int MAX_PDF_PAGES = 10;
    /** 加密 PDF 统一提示 */
    public static final String MSG_UNREADABLE = "PDF 无法解析，请上传有效的 PDF 文件";
    /** 统一的营业执照格式/大小/页数提示（前后端共用同一文案） */
    public static final String MSG_LICENSE_INVALID = "营业执照仅支持 JPG/PNG/PDF，单文件不超过 10MB、PDF 不超过 10 页";

    private XxgkPdfValidateUtil()
    {
    }

    /**
     * 校验营业执照 PDF。
     *
     * @param pdfBytes PDF 字节
     * @throws IllegalArgumentException 大小超限、加密、页数超限、无法解析
     */
    public static void validate(byte[] pdfBytes)
    {
        if (pdfBytes == null || pdfBytes.length == 0)
        {
            throw new IllegalArgumentException("PDF 内容为空，请重新上传");
        }
        if (pdfBytes.length > MAX_PDF_BYTES)
        {
            throw new IllegalArgumentException(MSG_LICENSE_INVALID);
        }
        PdfReader reader = null;
        try
        {
            reader = new PdfReader(pdfBytes);
            if (reader.isEncrypted())
            {
                // 系统不接受加密 PDF：按通用拒收处理，不做"已加密"专门提示
                throw new IllegalArgumentException(MSG_UNREADABLE);
            }
            if (reader.getNumberOfPages() > MAX_PDF_PAGES)
            {
                throw new IllegalArgumentException(MSG_LICENSE_INVALID);
            }
        }
        catch (IllegalArgumentException e)
        {
            throw e;
        }
        catch (Exception | LinkageError e)
        {
            // 解析失败（含缺少 BouncyCastle 时的 LinkageError）统一走通用提示
            throw new IllegalArgumentException(MSG_UNREADABLE);
        }
        finally
        {
            if (reader != null)
            {
                reader.close();
            }
        }
    }

    /**
     * 是否为 PDF（按文件头 %PDF- 判定，不看扩展名）。
     */
    public static boolean isPdf(byte[] bytes)
    {
        return bytes != null && bytes.length >= 5
                && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F' && bytes[4] == '-';
    }

}
