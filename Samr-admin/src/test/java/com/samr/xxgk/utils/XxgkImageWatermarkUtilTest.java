package com.samr.xxgk.utils;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.zip.CRC32;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * XxgkImageWatermarkUtil 单元测试（F-05-013）
 *
 * 全部为纯静态方法，不依赖 Spring 上下文。
 */
class XxgkImageWatermarkUtilTest
{
    private static final String TEXT = "仅供政府信息公开申请身份核验使用";
    private static final String DATE = "2026-11-30";

    @Test
    @DisplayName("detectImageType - 按魔数识别 JPEG/PNG，BMP 返回 null")
    void detectImageTypeByMagic()
    {
        byte[] jpeg = new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0, 0, 0};
        byte[] png = new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};
        byte[] bmp = new byte[] {0x42, 0x4D, 0, 0, 0, 0, 0, 0, 0, 0};
        byte[] tooShort = new byte[] {(byte) 0xFF, (byte) 0xD8};

        assertEquals(XxgkImageWatermarkUtil.TYPE_JPEG, XxgkImageWatermarkUtil.detectImageType(jpeg));
        assertEquals(XxgkImageWatermarkUtil.TYPE_PNG, XxgkImageWatermarkUtil.detectImageType(png));
        assertNull(XxgkImageWatermarkUtil.detectImageType(bmp));
        assertNull(XxgkImageWatermarkUtil.detectImageType(tooShort));
        assertNull(XxgkImageWatermarkUtil.detectImageType(null));
    }

    @Test
    @DisplayName("watermark - 透明 PNG 保留透明通道、不出现黑底")
    void transparentPngKeepsAlpha() throws Exception
    {
        BufferedImage source = new BufferedImage(320, 200, BufferedImage.TYPE_INT_ARGB);
        byte[] origin = toBytes(source, "png");

        byte[] watermarked = XxgkImageWatermarkUtil.watermark(origin, TEXT, DATE);
        BufferedImage result = ImageIO.read(new ByteArrayInputStream(watermarked));

        assertNotNull(result);
        assertTrue(result.getColorModel().hasAlpha(), "输出必须保留 alpha 通道");
        boolean hasTransparentPixel = false;
        boolean hasSemiTransparentPixel = false;
        for (int y = 0; y < result.getHeight(); y++)
        {
            for (int x = 0; x < result.getWidth(); x++)
            {
                int alpha = (result.getRGB(x, y) >>> 24) & 0xFF;
                if (alpha == 0)
                {
                    hasTransparentPixel = true;
                }
                else if (alpha < 255)
                {
                    hasSemiTransparentPixel = true;
                }
            }
        }
        assertTrue(hasTransparentPixel, "未覆盖水印的区域应保持全透明，不能变成黑底");
        assertTrue(hasSemiTransparentPixel, "应存在半透明水印像素");
    }

    @Test
    @DisplayName("watermark - 损坏图片 / 非 JPG-PNG 抛 IllegalArgumentException")
    void corruptedImageThrows()
    {
        byte[] bmp = new byte[] {0x42, 0x4D, 0, 0, 0, 0, 0, 0, 0, 0};
        assertThrows(IllegalArgumentException.class,
                () -> XxgkImageWatermarkUtil.watermark(bmp, TEXT, DATE));

        byte[] brokenJpeg = new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0,
                0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01, 0x02, 0x03};
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> XxgkImageWatermarkUtil.watermark(brokenJpeg, TEXT, DATE));
        assertTrue(ex.getMessage() != null && !ex.getMessage().isEmpty());
    }

    @Test
    @DisplayName("watermark - 普通 JPEG 处理后仍为 JPEG")
    void jpegWatermarkKeepsFormat() throws Exception
    {
        BufferedImage source = new BufferedImage(240, 160, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = source.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, source.getWidth(), source.getHeight());
        g.dispose();

        byte[] watermarked = XxgkImageWatermarkUtil.watermark(toBytes(source, "jpg"), TEXT, DATE);

        assertEquals(XxgkImageWatermarkUtil.TYPE_JPEG, XxgkImageWatermarkUtil.detectImageType(watermarked));
        assertNotNull(ImageIO.read(new ByteArrayInputStream(watermarked)));
    }

    @Test
    @DisplayName("watermark - EXIF 方向 2/3/4/5/6/7/8 均不越界且像素映射正确")
    void exifOrientationAllDirections() throws Exception
    {
        int width = 40;
        int height = 30;
        int blockWidth = width / 2;
        int blockHeight = height / 3;
        Color[] colors = {
                Color.RED, Color.GREEN, Color.BLUE,
                Color.YELLOW, Color.MAGENTA, Color.CYAN
        };
        // 2 列 × 3 行，每块一个纯色，便于按方向映射校验
        BufferedImage source = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = source.createGraphics();
        for (int row = 0; row < 3; row++)
        {
            for (int col = 0; col < 2; col++)
            {
                g.setColor(colors[row * 2 + col]);
                g.fillRect(col * blockWidth, row * blockHeight, blockWidth, blockHeight);
            }
        }
        g.dispose();
        byte[] jpeg = toBytes(source, "jpg");

        for (int orientation = 2; orientation <= 8; orientation++)
        {
            byte[] withExif = injectExifOrientation(jpeg, orientation);
            byte[] out = XxgkImageWatermarkUtil.watermark(withExif, TEXT, DATE);
            BufferedImage result = ImageIO.read(new ByteArrayInputStream(out));
            assertNotNull(result, "orientation=" + orientation + " 输出为空");

            int expectedWidth = orientation >= 5 ? height : width;
            int expectedHeight = orientation >= 5 ? width : height;
            assertEquals(expectedWidth, result.getWidth(), "orientation=" + orientation + " 宽度不正确");
            assertEquals(expectedHeight, result.getHeight(), "orientation=" + orientation + " 高度不正确");

            // 逐块校验像素映射（用块中心采样，避免 JPEG 边缘串色）
            for (int row = 0; row < 3; row++)
            {
                for (int col = 0; col < 2; col++)
                {
                    int sx = col * blockWidth + blockWidth / 2;
                    int sy = row * blockHeight + blockHeight / 2;
                    int[] target = mapPoint(orientation, width, height, sx, sy);
                    int actual = result.getRGB(target[0], target[1]);
                    Color expected = colors[row * 2 + col];
                    assertColorEquals(expected, actual, "orientation=" + orientation
                            + " 源(" + sx + "," + sy + ") 映射到 (" + target[0] + "," + target[1] + ") 颜色不符");
                }
            }
        }
    }

    @Test
    @DisplayName("watermark - 长边 ≤2500 不缩放（判定不看字节大小）")
    void notScaleWhenEdgeWithin2500() throws Exception
    {
        BufferedImage source = new BufferedImage(2000, 1500, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = source.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, source.getWidth(), source.getHeight());
        g.dispose();

        byte[] out = XxgkImageWatermarkUtil.watermark(toBytes(source, "jpg"), TEXT, DATE);
        BufferedImage result = ImageIO.read(new ByteArrayInputStream(out));

        assertEquals(2000, result.getWidth(), "长边 ≤2500 不应缩放");
        assertEquals(1500, result.getHeight(), "长边 ≤2500 不应缩放");
    }

    @Test
    @DisplayName("watermark - 长边 >2500 等比缩小到 2500，不放大小图")
    void scaleByLongEdge() throws Exception
    {
        BufferedImage source = new BufferedImage(4000, 3000, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = source.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, source.getWidth(), source.getHeight());
        g.dispose();

        byte[] out = XxgkImageWatermarkUtil.watermark(toBytes(source, "jpg"), TEXT, DATE);
        BufferedImage result = ImageIO.read(new ByteArrayInputStream(out));

        assertEquals(2500, result.getWidth(), "长边应缩放到 2500");
        assertEquals(1875, result.getHeight(), "应等比缩放");
    }

    @Test
    @DisplayName("watermark - 头信息声明超大像素时在解码前拒收（解压炸弹）")
    void rejectHugePixelBeforeDecode()
    {
        byte[] bomb = pngHeaderWithSize(30000, 30000);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> XxgkImageWatermarkUtil.watermark(bomb, TEXT, DATE));
        assertTrue(ex.getMessage().contains("像素过大"), "应命中像素预检，实际提示：" + ex.getMessage());
    }

    @Test
    @DisplayName("watermark - 源字节超 10MB 直接拒收")
    void rejectOversizeBytes()
    {
        byte[] big = new byte[10 * 1024 * 1024 + 1];
        big[0] = (byte) 0x89;
        big[1] = 0x50;
        big[2] = 0x4E;
        big[3] = 0x47;
        big[4] = 0x0D;
        big[5] = 0x0A;
        big[6] = 0x1A;
        big[7] = 0x0A;
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> XxgkImageWatermarkUtil.watermark(big, TEXT, DATE));
        assertTrue(ex.getMessage().contains("10MB"), "应命中字节上限，实际提示：" + ex.getMessage());
    }

    // ------------------------------------------------------------------------
    // 测试辅助
    // ------------------------------------------------------------------------

    /** 按 EXIF 方向把源像素映射到输出像素（与实现中的仿射矩阵等价） */
    private int[] mapPoint(int orientation, int w, int h, int sx, int sy)
    {
        switch (orientation)
        {
            case 2:
                return new int[] {w - 1 - sx, sy};
            case 3:
                return new int[] {w - 1 - sx, h - 1 - sy};
            case 4:
                return new int[] {sx, h - 1 - sy};
            case 5:
                return new int[] {sy, sx};
            case 6:
                return new int[] {h - 1 - sy, sx};
            case 7:
                return new int[] {h - 1 - sy, w - 1 - sx};
            case 8:
                return new int[] {sy, w - 1 - sx};
            default:
                return new int[] {sx, sy};
        }
    }

    private void assertColorEquals(Color expected, int actualRgb, String message)
    {
        int r = (actualRgb >> 16) & 0xFF;
        int g = (actualRgb >> 8) & 0xFF;
        int b = actualRgb & 0xFF;
        // JPEG 有损，允许一定色差
        int tolerance = 70;
        boolean ok = Math.abs(r - expected.getRed()) <= tolerance
                && Math.abs(g - expected.getGreen()) <= tolerance
                && Math.abs(b - expected.getBlue()) <= tolerance;
        assertTrue(ok, message + "：期望 " + expected + "，实际 rgb(" + r + "," + g + "," + b + ")");
    }

    /** 在 SOI 后插入带 Orientation 的 EXIF APP1 段 */
    private byte[] injectExifOrientation(byte[] jpeg, int orientation) throws Exception
    {
        ByteArrayOutputStream app1 = new ByteArrayOutputStream();
        app1.write(new byte[] {(byte) 0xFF, (byte) 0xE1, 0x00, 0x22});
        app1.write(new byte[] {'E', 'x', 'i', 'f', 0, 0});
        // TIFF 头：II + 42 + IFD 偏移 8
        app1.write(new byte[] {'I', 'I', 0x2A, 0x00, 0x08, 0x00, 0x00, 0x00});
        // 1 个目录项
        app1.write(new byte[] {0x01, 0x00});
        // tag=0x0112(Orientation), type=3(SHORT), count=1, value=orientation
        app1.write(new byte[] {0x12, 0x01, 0x03, 0x00, 0x01, 0x00, 0x00, 0x00,
                (byte) orientation, 0x00, 0x00, 0x00});
        // 下一个 IFD 偏移 0
        app1.write(new byte[] {0x00, 0x00, 0x00, 0x00});

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(jpeg, 0, 2);              // SOI
        out.write(app1.toByteArray());      // APP1
        out.write(jpeg, 2, jpeg.length - 2);
        return out.toByteArray();
    }

    /** 仅含合法 IHDR 的 PNG 头，用于声明超大尺寸但不实际解码 */
    private byte[] pngHeaderWithSize(int width, int height)
    {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A}, 0, 8);
        byte[] ihdr = new byte[13];
        writeInt(ihdr, 0, width);
        writeInt(ihdr, 4, height);
        ihdr[8] = 8;   // bit depth
        ihdr[9] = 2;   // color type RGB
        ihdr[10] = 0;
        ihdr[11] = 0;
        ihdr[12] = 0;
        byte[] length = new byte[4];
        writeInt(length, 0, 13);
        out.write(length, 0, 4);
        byte[] typeAndData = new byte[4 + 13];
        System.arraycopy(new byte[] {'I', 'H', 'D', 'R'}, 0, typeAndData, 0, 4);
        System.arraycopy(ihdr, 0, typeAndData, 4, 13);
        out.write(typeAndData, 0, typeAndData.length);
        CRC32 crc = new CRC32();
        crc.update(typeAndData);
        byte[] crcBytes = new byte[4];
        writeInt(crcBytes, 0, (int) crc.getValue());
        out.write(crcBytes, 0, 4);
        return out.toByteArray();
    }

    private void writeInt(byte[] target, int offset, int value)
    {
        target[offset] = (byte) (value >>> 24);
        target[offset + 1] = (byte) (value >>> 16);
        target[offset + 2] = (byte) (value >>> 8);
        target[offset + 3] = (byte) value;
    }

    private byte[] toBytes(BufferedImage image, String format) throws Exception
    {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream())
        {
            ImageIO.write(image, format, out);
            return out.toByteArray();
        }
    }
}
