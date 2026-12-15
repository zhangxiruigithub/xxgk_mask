package com.samr.xxgk.utils;

import java.io.ByteArrayOutputStream;
import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * XxgkPdfValidateUtil 单元测试（F-05-013 营业执照 PDF 校验）
 */
class XxgkPdfValidateUtilTest
{
    @Test
    @DisplayName("validate - 正常 PDF（2 页）通过")
    void normalPdfPass() throws Exception
    {
        byte[] pdf = buildPdf(2);
        assertDoesNotThrow(() -> XxgkPdfValidateUtil.validate(pdf));
    }

    @Test
    @DisplayName("validate - 超过 10 页拒收")
    void tooManyPagesRejected() throws Exception
    {
        byte[] pdf = buildPdf(11);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> XxgkPdfValidateUtil.validate(pdf));
        assertTrue(ex.getMessage().contains("10 页"), "实际提示：" + ex.getMessage());
    }

    @Test
    @DisplayName("validate - 超过 10MB 拒收")
    void oversizePdfRejected()
    {
        byte[] big = new byte[10 * 1024 * 1024 + 1];
        big[0] = '%';
        big[1] = 'P';
        big[2] = 'D';
        big[3] = 'F';
        big[4] = '-';
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> XxgkPdfValidateUtil.validate(big));
        assertTrue(ex.getMessage().contains("10MB"), "实际提示：" + ex.getMessage());
    }

    @Test
    @DisplayName("validate - 非法 PDF 内容拒收")
    void brokenPdfRejected()
    {
        byte[] broken = new byte[] {'%', 'P', 'D', 'F', '-', '1', '.', '7', 0x0A, 0x00, 0x01};
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> XxgkPdfValidateUtil.validate(broken));
        assertTrue(ex.getMessage().contains("无法解析"), "实际提示：" + ex.getMessage());
    }

    @Test
    @DisplayName("isPdf - 按 %PDF- 头判定，不看扩展名")
    void isPdfByHeader()
    {
        assertTrue(XxgkPdfValidateUtil.isPdf(new byte[] {'%', 'P', 'D', 'F', '-', '1'}));
        assertFalse(XxgkPdfValidateUtil.isPdf(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}));
        assertFalse(XxgkPdfValidateUtil.isPdf(null));
    }

    private byte[] buildPdf(int pages) throws Exception
    {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream())
        {
            Document document = new Document();
            PdfWriter.getInstance(document, out);
            document.open();
            for (int i = 0; i < pages; i++)
            {
                document.add(new Paragraph("page " + (i + 1)));
                if (i < pages - 1)
                {
                    document.newPage();
                }
            }
            document.close();
            return out.toByteArray();
        }
    }
}
