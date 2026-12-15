package com.samr.xxgk.utils;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Iterator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

/**
 * ============================================================================
 * XxgkImageWatermarkUtil —— 证件图片用途水印工具（F-05-013）
 * ============================================================================
 *
 * 职责：在图片落盘之前加注"用途声明 + 上传日期"的半透明斜向平铺水印。
 *
 * 设计约束：
 *   ① 纯 JDK 实现（ImageIO + Graphics2D），不依赖 Spring / 不读配置，
 *      文案与日期由调用方（XxgkUploadController）传入，避免模块间耦合；
 *   ② 只认 JPEG / PNG 两种格式，判定基于文件魔数而非扩展名；
 *   ③ 透明 PNG 使用 ARGB 画布，避免转 RGB 后透明区变黑底；
 *   ④ 自行解析 JPEG EXIF Orientation，防止手机竖拍照片水印方向错误；
 *   ⑤ 输出重新编码，不写 EXIF（同时去掉 GPS/机型等无关隐私信息）；
 *   ⑥ 处理失败一律抛 IllegalArgumentException，由调用方转成"拒收"提示，
 *      禁止静默返回原图（需求要求"证件类落盘必带水印"）。
 *
 * ⚠️ 不复用 XxgkPdfServiceImpl.addWatermark：该方法固定 TYPE_INT_RGB（透明 PNG 黑底）、
 *    未处理 EXIF、字体硬编码"宋体"（Linux 缺字变方块），仅复用其"网格平铺"的参数口径。
 * ============================================================================
 */
public final class XxgkImageWatermarkUtil
{
    /** JPEG 类型标识 */
    public static final String TYPE_JPEG = "JPEG";
    /** PNG 类型标识 */
    public static final String TYPE_PNG = "PNG";

    /** 源文件字节硬上限（10MB，与前端/框架对齐）：超过直接拒收 */
    private static final int MAX_SOURCE_BYTES = 10 * 1024 * 1024;
    /** 像素硬上限：基于文件头预检，超过直接拒收，防止解压炸弹 OOM */
    private static final long MAX_PIXELS = 100_000_000L;
    /** 缩放触发阈值：像素超过 4000 万（兜底，长边阈值已覆盖绝大多数场景） */
    private static final long SCALE_PIXELS = 40_000_000L;
    /** 缩放目标长边（只缩小不放大） */
    private static final int MAX_EDGE = 2500;
    /** 水印透明度（可读性与不遮挡证件信息的折中） */
    private static final float ALPHA = 0.15f;
    /** 水印颜色 */
    private static final Color TEXT_COLOR = new Color(0x66, 0x66, 0x66);
    /** 水印倾斜角度（度） */
    private static final double ROTATE_DEGREE = -30d;
    /** JPEG 重编码质量 */
    private static final float JPEG_QUALITY = 0.9f;

    private XxgkImageWatermarkUtil()
    {
    }

    private static final Logger LOG = LoggerFactory.getLogger(XxgkImageWatermarkUtil.class);

    /** 打包中文字体缓存（避免每次绘制重复读取字体文件） */
    private static volatile Font FONT_CACHE;

    /**
     * 按文件魔数判定图片类型。
     *
     * @param data 原始字节
     * @return {@link #TYPE_JPEG} / {@link #TYPE_PNG}；其它格式（含 BMP/WEBP/HEIC）返回 null
     */
    public static String detectImageType(byte[] data)
    {
        if (data == null || data.length < 8)
        {
            return null;
        }
        // JPEG：FF D8 FF
        if ((data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF)
        {
            return TYPE_JPEG;
        }
        // PNG：89 50 4E 47 0D 0A 1A 0A
        if ((data[0] & 0xFF) == 0x89 && (data[1] & 0xFF) == 0x50 && (data[2] & 0xFF) == 0x4E
                && (data[3] & 0xFF) == 0x47 && (data[4] & 0xFF) == 0x0D && (data[5] & 0xFF) == 0x0A
                && (data[6] & 0xFF) == 0x1A && (data[7] & 0xFF) == 0x0A)
        {
            return TYPE_PNG;
        }
        return null;
    }

    /**
     * 给图片加水印，返回水印后的完整字节。
     *
     * 处理顺序：魔数判定 → 字节上限（10MB）→ 文件头宽高预检（1 亿像素）→ 解码 → EXIF 方向校正
     *          → 长边/像素缩放 → 网格绘制 → 重新编码。
     *
     * @param src      原图字节
     * @param text     用途声明（来自 sys_config，调用方负责兜底）
     * @param dateText 上传日期，形如 2026-11-30
     * @return 水印后的图片字节（JPEG 输出 JPEG、PNG 输出 PNG）
     * @throws IllegalArgumentException 格式不支持、无法解码、像素超限、编码失败
     */
    public static byte[] watermark(byte[] src, String text, String dateText)
    {
        if (src == null || src.length == 0)
        {
            throw new IllegalArgumentException("图片内容为空，请重新上传");
        }
        if (text == null || text.trim().isEmpty())
        {
            throw new IllegalArgumentException("水印文案未配置，请联系管理员");
        }

        String imageType = detectImageType(src);
        if (imageType == null)
        {
            throw new IllegalArgumentException("仅支持 JPG/PNG 格式图片，请重新选择");
        }
        // ① 字节上限：解码前先拦，避免超大文件进入后续流程
        if (src.length > MAX_SOURCE_BYTES)
        {
            throw new IllegalArgumentException("图片不能超过 10MB，请压缩后重新上传");
        }
        // ② 宽高预检：只读文件头、不整图解码，防止解压炸弹（小文件声明超大尺寸）OOM
        int[] dimension = readDimension(src);
        if (dimension == null)
        {
            throw new IllegalArgumentException("图片无法解析，请重新上传 JPG/PNG 格式图片");
        }
        long pixels = (long) dimension[0] * dimension[1];
        if (pixels > MAX_PIXELS)
        {
            throw new IllegalArgumentException("图片像素过大（超过 1 亿像素），请压缩后重新上传");
        }
        // ③ 通过预检后才整图解码
        BufferedImage source = readImage(src);

        // EXIF 方向校正（仅 JPEG 需要，PNG 无 Orientation）
        if (TYPE_JPEG.equals(imageType))
        {
            source = applyOrientation(source, readJpegOrientation(src));
        }
        // 仅按长边/像素缩放（不看字节大小），只缩小不放大
        source = scaleIfNeeded(source);

        String content = dateText == null || dateText.trim().isEmpty()
                ? text.trim() : text.trim() + " " + dateText.trim();
        BufferedImage canvas = drawWatermark(source, content, TYPE_PNG.equals(imageType));
        return encode(canvas, imageType);
    }

    /**
     * 解码图片；失败统一转为业务可读的异常。
     */
    private static BufferedImage readImage(byte[] src)
    {
        try
        {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(src));
            if (image == null)
            {
                throw new IllegalArgumentException("图片无法解析，请重新上传 JPG/PNG 格式图片");
            }
            return image;
        }
        catch (IllegalArgumentException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new IllegalArgumentException("图片无法解析，请重新上传 JPG/PNG 格式图片");
        }
    }

    /**
     * 只读文件头取宽高（不触发整图解码），用于解压炸弹预检。
     *
     * @return {宽, 高}；无法读取返回 null
     */
    private static int[] readDimension(byte[] src)
    {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(src)))
        {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext())
            {
                return null;
            }
            ImageReader reader = readers.next();
            try
            {
                reader.setInput(input, true, true);
                return new int[] {reader.getWidth(0), reader.getHeight(0)};
            }
            finally
            {
                reader.dispose();
            }
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /**
     * 缩放：判定只依据长边与像素（不再看字节大小）——长边 > 2500 或像素 > 4000 万时触发；
     * 目标长边 2500，只缩小不放大；未超阈值（含常见 12MP 以内且长边 ≤2500）不缩放。
     */
    private static BufferedImage scaleIfNeeded(BufferedImage source)
    {
        int width = source.getWidth();
        int height = source.getHeight();
        int maxEdge = Math.max(width, height);
        long pixels = (long) width * height;
        if (maxEdge <= MAX_EDGE && pixels <= SCALE_PIXELS)
        {
            return source;
        }
        double ratio = maxEdge > MAX_EDGE ? (double) MAX_EDGE / maxEdge : 1d;
        if (ratio >= 1d)
        {
            return source;
        }
        int targetWidth = Math.max(1, (int) Math.round(width * ratio));
        int targetHeight = Math.max(1, (int) Math.round(height * ratio));
        boolean hasAlpha = source.getColorModel().hasAlpha();
        BufferedImage scaled = new BufferedImage(targetWidth, targetHeight,
                hasAlpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D g = scaled.createGraphics();
        try
        {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(source, 0, 0, targetWidth, targetHeight, null);
        }
        finally
        {
            g.dispose();
        }
        return scaled;
    }

    /**
     * 在画布上绘制斜向平铺水印。
     *
     * @param source  底图
     * @param content 水印文字（文案 + 日期）
     * @param keepAlpha true=PNG 用 ARGB 画布保留透明；false=JPEG 用 RGB 画布并铺白底
     */
    private static BufferedImage drawWatermark(BufferedImage source, String content, boolean keepAlpha)
    {
        int width = source.getWidth();
        int height = source.getHeight();
        BufferedImage canvas = new BufferedImage(width, height,
                keepAlpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D g = canvas.createGraphics();
        try
        {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (!keepAlpha)
            {
                // JPEG 无透明通道，先铺白底，避免透明源图转 RGB 后出现黑底
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, width, height);
            }
            g.drawImage(source, 0, 0, null);

            int fontSize = clamp((int) Math.round(width * 0.035), 16, 48);
            // 优先使用打包的 simsun.ttc，避免 Linux 无 CJK 字体时渲染方块
            g.setFont(resolveFont(fontSize));
            g.setColor(TEXT_COLOR);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, ALPHA));

            FontMetrics metrics = g.getFontMetrics();
            int textWidth = metrics.stringWidth(content);
            int stepX = (int) (textWidth * 1.8) + 40;
            int stepY = (int) (metrics.getHeight() * 2.2);
            double radian = Math.toRadians(ROTATE_DEGREE);

            for (int y = -stepY; y < height + stepY; y += stepY)
            {
                for (int x = -stepX; x < width + stepX; x += stepX)
                {
                    AffineTransform old = g.getTransform();
                    g.rotate(radian, x, y);
                    g.drawString(content, x, y);
                    g.setTransform(old);
                }
            }
        }
        finally
        {
            g.dispose();
        }
        return canvas;
    }

    /**
     * 按原格式编码；JPEG 显式指定 0.9 质量。
     */
    private static byte[] encode(BufferedImage image, String imageType)
    {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream())
        {
            if (TYPE_JPEG.equals(imageType))
            {
                Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
                if (!writers.hasNext())
                {
                    throw new IllegalArgumentException("当前环境缺少 JPEG 编码器，请联系管理员");
                }
                ImageWriter writer = writers.next();
                try (ImageOutputStream ios = ImageIO.createImageOutputStream(out))
                {
                    ImageWriteParam param = writer.getDefaultWriteParam();
                    if (param.canWriteCompressed())
                    {
                        param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                        param.setCompressionQuality(JPEG_QUALITY);
                    }
                    writer.setOutput(ios);
                    writer.write(null, new IIOImage(image, null, null), param);
                }
                finally
                {
                    writer.dispose();
                }
            }
            else
            {
                ImageIO.write(image, "png", out);
            }
            return out.toByteArray();
        }
        catch (IllegalArgumentException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new IllegalArgumentException("图片水印处理失败，请重新上传");
        }
    }

    /**
     * 读取 JPEG 的 EXIF Orientation（tag 0x0112）；解析失败按 1 处理。
     */
    private static int readJpegOrientation(byte[] data)
    {
        try
        {
            int index = 2;
            while (index + 4 <= data.length)
            {
                if ((data[index] & 0xFF) != 0xFF)
                {
                    index++;
                    continue;
                }
                int marker = data[index + 1] & 0xFF;
                // 无长度字段的标记
                if (marker == 0xD8 || marker == 0x01 || (marker >= 0xD0 && marker <= 0xD7) || marker == 0xFF)
                {
                    index += 2;
                    continue;
                }
                // 图像数据开始或结束，无需继续找
                if (marker == 0xDA || marker == 0xD9)
                {
                    break;
                }
                int length = ((data[index + 2] & 0xFF) << 8) | (data[index + 3] & 0xFF);
                if (length < 2)
                {
                    break;
                }
                boolean isExif = marker == 0xE1 && length >= 8
                        && data[index + 4] == 'E' && data[index + 5] == 'x'
                        && data[index + 6] == 'i' && data[index + 7] == 'f';
                if (isExif)
                {
                    // "Exif\0\0" 之后为 TIFF 头
                    return parseTiffOrientation(data, index + 10);
                }
                index += 2 + length;
            }
        }
        catch (Exception ignore)
        {
            // 解析异常按无方向处理，水印方向以原图像素为准
        }
        return 1;
    }

    /**
     * 解析 TIFF 头中的 Orientation 值。
     *
     * @param data  完整 JPEG 字节
     * @param start TIFF 头起始偏移
     */
    private static int parseTiffOrientation(byte[] data, int start)
    {
        if (start + 8 > data.length)
        {
            return 1;
        }
        boolean littleEndian;
        if (data[start] == 'I' && data[start + 1] == 'I')
        {
            littleEndian = true;
        }
        else if (data[start] == 'M' && data[start + 1] == 'M')
        {
            littleEndian = false;
        }
        else
        {
            return 1;
        }
        int ifdOffset = readInt(data, start + 4, littleEndian);
        int ifdStart = start + ifdOffset;
        if (ifdStart < 0 || ifdStart + 2 > data.length)
        {
            return 1;
        }
        int entryCount = readShort(data, ifdStart, littleEndian);
        for (int i = 0; i < entryCount; i++)
        {
            int entry = ifdStart + 2 + i * 12;
            if (entry + 12 > data.length)
            {
                return 1;
            }
            int tag = readShort(data, entry, littleEndian);
            if (tag == 0x0112)
            {
                int value = readShort(data, entry + 8, littleEndian);
                return (value >= 1 && value <= 8) ? value : 1;
            }
        }
        return 1;
    }

    private static int readShort(byte[] data, int offset, boolean littleEndian)
    {
        int b0 = data[offset] & 0xFF;
        int b1 = data[offset + 1] & 0xFF;
        return littleEndian ? (b1 << 8) | b0 : (b0 << 8) | b1;
    }

    private static int readInt(byte[] data, int offset, boolean littleEndian)
    {
        int b0 = data[offset] & 0xFF;
        int b1 = data[offset + 1] & 0xFF;
        int b2 = data[offset + 2] & 0xFF;
        int b3 = data[offset + 3] & 0xFF;
        return littleEndian
                ? (b3 << 24) | (b2 << 16) | (b1 << 8) | b0
                : (b0 << 24) | (b1 << 16) | (b2 << 8) | b3;
    }

    /**
     * 按 EXIF Orientation 把图像转正（1-8）。
     */
    private static BufferedImage applyOrientation(BufferedImage source, int orientation)
    {
        if (orientation < 2 || orientation > 8)
        {
            return source;
        }
        int width = source.getWidth();
        int height = source.getHeight();
        boolean swap = orientation >= 5;
        int targetWidth = swap ? height : width;
        int targetHeight = swap ? width : height;
        boolean hasAlpha = source.getColorModel().hasAlpha();
        BufferedImage target = new BufferedImage(targetWidth, targetHeight,
                hasAlpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D g = target.createGraphics();
        try
        {
            // 用显式仿射矩阵表达 8 种方向（避免级联 translate/scale 顺序错算导致画到画布外）
            AffineTransform transform;
            switch (orientation)
            {
                case 2: // 水平镜像
                    transform = new AffineTransform(-1, 0, 0, 1, width, 0);
                    break;
                case 3: // 旋转 180 度
                    transform = new AffineTransform(-1, 0, 0, -1, width, height);
                    break;
                case 4: // 垂直镜像
                    transform = new AffineTransform(1, 0, 0, -1, 0, height);
                    break;
                case 5: // 主对角线翻转
                    transform = new AffineTransform(0, 1, 1, 0, 0, 0);
                    break;
                case 6: // 顺时针 90 度
                    transform = new AffineTransform(0, 1, -1, 0, height, 0);
                    break;
                case 7: // 副对角线翻转：dx = 高 - sy，dy = 宽 - sx
                    transform = new AffineTransform(0, -1, -1, 0, height, width);
                    break;
                case 8: // 逆时针 90 度
                    transform = new AffineTransform(0, -1, 1, 0, 0, width);
                    break;
                default:
                    return source;
            }
            g.drawImage(source, transform, null);
        }
        finally
        {
            g.dispose();
        }
        return target;
    }

    /**
     * 水印字体：优先加载随包中文字体 /fonts/simsun.ttc，失败回退 JDK 逻辑字体。
     */
    private static Font resolveFont(int size)
    {
        Font base = FONT_CACHE;
        if (base == null)
        {
            synchronized (XxgkImageWatermarkUtil.class)
            {
                if (FONT_CACHE == null)
                {
                    FONT_CACHE = loadBundledFont();
                }
                base = FONT_CACHE;
            }
        }
        return base.deriveFont(Font.BOLD, (float) size);
    }

    private static Font loadBundledFont()
    {
        try (InputStream in = XxgkImageWatermarkUtil.class.getResourceAsStream("/fonts/simsun.ttc"))
        {
            if (in != null)
            {
                return Font.createFont(Font.TRUETYPE_FONT, in);
            }
            LOG.warn("未找到打包字体 fonts/simsun.ttc，水印回退逻辑字体 SansSerif");
        }
        catch (Exception e)
        {
            LOG.warn("加载打包字体失败，水印回退逻辑字体 SansSerif：{}", e.getMessage());
        }
        return new Font("SansSerif", Font.PLAIN, 12);
    }

    private static int clamp(int value, int min, int max)
    {
        return Math.max(min, Math.min(max, value));
    }
}
