package com.samr.xxgk.service.impl;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.xhtmlrenderer.pdf.ITextRenderer;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.PdfStamper;
import com.samr.common.core.domain.entity.SysDictData;
import com.samr.common.utils.DictUtils;
import com.samr.xxgk.domain.XxgkApply;
import com.samr.xxgk.domain.XxgkProcOrder;
import com.samr.xxgk.enums.ApplicantTypeEnum;
import com.samr.xxgk.service.IXxgkPdfService;
import com.samr.xxgk.utils.SensitiveCryptoHelper;

/**
 * PDF 生成 Service 实现
 *
 * 使用 Thymeleaf 渲染 HTML 模板，再通过 Flying Saucer (iText) 转 PDF
 * 中文字体优先从 classpath:/fonts/ 加载，找不到则尝试从系统字体目录加载
 *
 * @author samr
 */
@Service
public class XxgkPdfServiceImpl implements IXxgkPdfService
{
    private static final Logger log = LoggerFactory.getLogger(XxgkPdfServiceImpl.class);

    private static final SimpleDateFormat DATE_FMT = new SimpleDateFormat("yyyy 年 MM 月 dd 日");

    @Autowired
    private TemplateEngine templateEngine;

    @Override
    public byte[] generateApplyPdf(XxgkApply apply, XxgkProcOrder procOrder)
    {
        try
        {
            // 1. 准备模板数据
            Map<String, Object> data = buildTemplateData(apply, procOrder);

            // 2. Thymeleaf 渲染 HTML
            Context context = new Context();
            context.setVariables(data);
            String html = templateEngine.process("xxgk/apply-pdf", context);
            log.debug("申请书HTML渲染完成");

            // 3. Flying Saucer 渲染 PDF
            ByteArrayOutputStream os = new ByteArrayOutputStream();
            ITextRenderer renderer = new ITextRenderer();

            // 设置中文字体
            String fontPath = loadChineseFontPath();
            if (fontPath != null)
            {
                renderer.getFontResolver().addFont(fontPath, BaseFont.IDENTITY_H, BaseFont.NOT_EMBEDDED);
            }

            renderer.setDocumentFromString(html);
            renderer.layout();
            renderer.createPDF(os);
            renderer.finishPDF();

            byte[] pdfBytes = os.toByteArray();
            os.close();
            log.info("申请书PDF生成成功，applyNo={}, size={}bytes", apply.getApplyNo(), pdfBytes.length);
            return pdfBytes;
        }
        catch (Exception e)
        {
            log.error("申请书PDF生成失败, applyNo=" + apply.getApplyNo(), e);
            throw new RuntimeException("申请书PDF生成失败：" + e.getMessage(), e);
        }
    }

    /**
     * 构造模板数据
     */
    private Map<String, Object> buildTemplateData(XxgkApply apply, XxgkProcOrder procOrder)
    {
        // PDF 需输出完整明文：_SM 密文解密回填，后续 getNatureIdcardNo() 等读取不变
        SensitiveCryptoHelper.decryptApply(apply);
        Map<String, Object> data = new HashMap<>();

        // 表头信息
        data.put("applyNo", apply.getApplyNo());
        data.put("oaDocNo", procOrder != null ? procOrder.getOaDocNo() : "");
        data.put("orderNo", procOrder != null ? procOrder.getOrderNo() : "");

        // 申请人类型 1-公民 2-法人 3-其他组织
        String applicantType = apply.getApplicantType();
        data.put("applicantType", applicantType);
        data.put("isNature", ApplicantTypeEnum.NATURAL.getCode().equals(applicantType));
        data.put("isEnt", ApplicantTypeEnum.CORP.getCode().equals(applicantType));

        // 公民信息
        data.put("natureName", nvl(apply.getNatureName()));
        data.put("natureOrgName", nvl(apply.getNatureOrgName()));
        data.put("natureIdcardType", nvl(apply.getNatureIdcardType()));
        // 证件名称：读数据字典 id_card_type（CF007 码值，如 111=居民身份证），未命中回退原始码
        data.put("natureIdcardTypeLabel", idcardTypeLabel(apply.getNatureIdcardType()));
        data.put("natureIdcardNo", nvl(apply.getNatureIdcardNo()));

        // 法人信息
        data.put("entName", nvl(apply.getEntName()));
        data.put("entCreditCode", nvl(apply.getEntCreditCode()));
        data.put("entLegalPerson", nvl(apply.getEntLegalPerson()));
        data.put("entContactName", nvl(apply.getEntContactName()));
        if (ApplicantTypeEnum.CORP.getCode().equals(applicantType))
        {
            data.put("entTypeLabel", "法人");
        }
        else
        {
            data.put("entTypeLabel", "");
        }

        // 通用联系方式
        data.put("contactPhone", nvl(apply.getContactPhone()));
        data.put("contactFax", nvl(apply.getContactFax()));
        data.put("contactAddress", nvl(apply.getContactAddress()));
        data.put("contactZip", nvl(apply.getContactZip()));
        data.put("contactEmail", nvl(apply.getContactEmail()));

        // 申请信息
        data.put("applyContent", nvl(apply.getApplyContent()));
        data.put("applyUsage", nvl(apply.getApplyUsage()));
        data.put("applyPurpose", nvl(apply.getApplyPurpose()));
        data.put("applyInfoFormat", nvl(apply.getApplyInfoFormat()));

        // 申请时间
        data.put("applyDate", apply.getApplyAt() != null ? DATE_FMT.format(apply.getApplyAt()) : "");

        // 用途 / 获取方式的可选项均来自数据字典，原始 code 一并传入；勾选判定与标签渲染交给模板遍历字典完成
        // 消除 Java 侧 code 字面量与模板侧中文标签的双重硬编码，字典增减项/改标签/调顺序时 PDF 自动跟随
        data.put("usageOptions", dictOptions("apply_usage"));
        data.put("formatOptions", dictOptions("apply_info_format"));

        return data;
    }

    /**
     * 取数据字典选项列表（缓存中已按 dict_sort 排序）；缓存未加载时返回空列表，避免模板遍历空指针
     */
    private List<SysDictData> dictOptions(String dictType)
    {
        List<SysDictData> list = DictUtils.getDictCache(dictType);
        return list == null ? Collections.emptyList() : list;
    }

    /**
     * 证件类型编码转中文：读数据字典 id_card_type（CF007 码值：111/114/411…），未命中回退原始编码
     * 注意：库中存的是 CF007 数字码（111=居民身份证），原硬编码用的 ID_CARD/MILITARY 旧串码已与字典脱节，
     * 会导致 PDF 直接显示数字码；改读字典后与前端下拉、详情页展示口径统一
     */
    private String idcardTypeLabel(String code)
    {
        if (code == null) return "";
        String label = DictUtils.getDictLabel("id_card_type", code);
        return (label == null || label.isEmpty()) ? code : label;
    }

    /**
     * 加载中文字体文件路径
     * 优先级：classpath:/fonts/simsun.ttc > 系统字体目录 > 返回null
     *
     * classpath 资源无法直接被 Flying Saucer 读取，需先释放到临时文件
     */
    private String loadChineseFontPath() throws IOException
    {
        // 1. 尝试从 classpath 加载（释放到临时文件，JVM 退出时删除）
        try
        {
            ClassPathResource resource = new ClassPathResource("fonts/simsun.ttc");
            if (resource.exists())
            {
                File tempFile = File.createTempFile("simsun-", ".ttc");
                tempFile.deleteOnExit();
                try (InputStream is = resource.getInputStream();
                        FileOutputStream fos = new FileOutputStream(tempFile))
                {
                    byte[] buffer = new byte[4096];
                    int n;
                    while ((n = is.read(buffer)) != -1)
                    {
                        fos.write(buffer, 0, n);
                    }
                }
                log.info("提取classpath字体到临时文件：{}", tempFile.getAbsolutePath());
                return tempFile.getAbsolutePath();
            }
        }
        catch (Exception e)
        {
            log.warn("从classpath加载字体失败：{}", e.getMessage());
        }

        // 2. 尝试从系统字体目录加载（直接返回路径）
        String[] systemFontPaths = {
                "C:/Windows/Fonts/simsun.ttc",
                "C:/Windows/Fonts/simfang.ttf",
                "C:/Windows/Fonts/simhei.ttf",
                "C:/Windows/Fonts/msyh.ttc",
                "/usr/share/fonts/truetype/wqy/wqy-microhei.ttc",
                "/usr/share/fonts/chinese/TrueType/uming.ttc"
        };

        for (String path : systemFontPaths)
        {
            File file = new File(path);
            if (file.exists())
            {
                log.info("找到系统字体：{}", path);
                return path;
            }
        }

        log.warn("未找到中文字体文件，PDF中文可能无法正常显示。请将 simsun.ttf 放到 Samr-xxgk/src/main/resources/fonts/ 目录下");
        return null;
    }

    /**
     * 给图片添加半透明水印
     * 使用Java内置Graphics2D绘制斜向重复水印文字
     */
    @Override
    public byte[] addWatermark(byte[] imageBytes, String watermarkText)
    {
        try
        {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageBytes));
            if (image == null)
            {
                log.warn("无法解析图片格式，跳过水印");
                return imageBytes;
            }

            int width = image.getWidth();
            int height = image.getHeight();

            // 创建可编辑的副本
            BufferedImage watermarked = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = watermarked.createGraphics();
            g.drawImage(image, 0, 0, null);

            // 水印设置
            int fontSize = Math.max(16, width / 20);
            g.setColor(new Color(180, 180, 180, 60));
            g.setFont(new Font("宋体", Font.PLAIN, fontSize));
            g.setStroke(new BasicStroke(1));

            // 斜向平铺水印
            for (int x = -height; x < width; x += fontSize * 5)
            {
                for (int y = 0; y < height + width; y += fontSize * 3)
                {
                    g.rotate(Math.toRadians(-30), x, y);
                    g.drawString(watermarkText, x, y);
                    g.rotate(Math.toRadians(30), x, y);
                }
            }
            g.dispose();

            ByteArrayOutputStream os = new ByteArrayOutputStream();
            String formatName = "jpg";
            // 根据原始图片类型保留格式
            if (imageBytes.length > 3 && imageBytes[1] == (byte) 0x50 && imageBytes[2] == (byte) 0x4E)
            {
                formatName = "png";
            }
            ImageIO.write(watermarked, formatName, os);
            byte[] result = os.toByteArray();
            os.close();
            log.info("图片水印添加成功，watermark={}, originalSize={}bytes, resultSize={}bytes",
                    watermarkText, imageBytes.length, result.length);
            return result;
        }
        catch (Exception e)
        {
            log.error("图片水印添加失败，返回原图", e);
            return imageBytes;
        }
    }

    /**
     * 将图片追加到已有PDF末尾，每张图片占一页
     * 使用iText 2.x的PdfReader+PdfStamper实现
     */
    @Override
    public byte[] appendImagesToPdf(byte[] pdfBytes, List<byte[]> images)
    {
        if (images == null || images.isEmpty())
        {
            return pdfBytes;
        }
        try
        {
            PdfReader reader = new PdfReader(pdfBytes);
            ByteArrayOutputStream os = new ByteArrayOutputStream();
            PdfStamper stamper = new PdfStamper(reader, os);
            int pageNum = reader.getNumberOfPages();

            for (byte[] imgBytes : images)
            {
                if (imgBytes == null || imgBytes.length == 0)
                {
                    continue;
                }
                Image img = Image.getInstance(imgBytes);
                // 等比缩放到A4页面（A4: 595x842pt）
                img.scaleToFit(PageSize.A4.getWidth(), PageSize.A4.getHeight());
                stamper.insertPage(++pageNum, PageSize.A4);
                // 图片居中放置
                float x = (PageSize.A4.getWidth() - img.getScaledWidth()) / 2;
                float y = (PageSize.A4.getHeight() - img.getScaledHeight()) / 2;
                img.setAbsolutePosition(x, y);
                PdfContentByte cb = stamper.getOverContent(pageNum);
                cb.addImage(img);
            }

            stamper.close();
            reader.close();
            byte[] result = os.toByteArray();
            os.close();
            log.info("图片追加到PDF成功，追加{}张图片，原PDF页数={}，合并后页数={}",
                    images.size(), reader.getNumberOfPages(), pageNum);
            return result;
        }
        catch (Exception e)
        {
            log.error("图片追加到PDF失败，返回原PDF", e);
            return pdfBytes;
        }
    }

    private String nvl(String s)
    {
        return s == null ? "" : s;
    }
}
