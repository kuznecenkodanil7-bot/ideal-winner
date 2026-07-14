package dev.raidmine.stafftool.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import dev.raidmine.stafftool.RaidMineStaffMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Generates an antialiased font and icon atlas at runtime. No low-resolution
 * bitmap font or third-party font file is bundled with the mod.
 */
public final class SmoothAssets {
    private static final int ATLAS_SIZE = 2048;
    private static final int FONT_SIZE = 48;
    private static final int GLYPH_PADDING = 4;
    private static final int ICON_SOURCE_SIZE = 96;
    private static final Identifier ATLAS_ID = Identifier.of(RaidMineStaffMod.MOD_ID, "runtime/smooth_ui");

    private static final Map<Long, Glyph> GLYPHS = new HashMap<>();
    private static final EnumMap<UiIcon, Region> ICONS = new EnumMap<>(UiIcon.class);

    private static volatile boolean initialized;
    private static volatile boolean failed;
    private static Region circleRegion;
    private static int atlasX = 4;
    private static int atlasY = 4;
    private static int rowHeight;

    private SmoothAssets() {
    }

    public static boolean ensureInitialized() {
        if (initialized) {
            return true;
        }
        if (failed) {
            return false;
        }
        synchronized (SmoothAssets.class) {
            if (initialized) {
                return true;
            }
            try {
                buildAtlas();
                initialized = true;
                return true;
            } catch (Throwable throwable) {
                failed = true;
                RaidMineStaffMod.LOGGER.error("Could not create smooth UI atlas", throwable);
                return false;
            }
        }
    }

    private static void buildAtlas() {
        BufferedImage image = new BufferedImage(ATLAS_SIZE, ATLAS_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        configure(graphics);
        graphics.setComposite(java.awt.AlphaComposite.Src);
        graphics.setColor(new Color(255, 255, 255, 255));

        Font regular = new Font(Font.SANS_SERIF, Font.PLAIN, FONT_SIZE);
        Font bold = new Font(Font.SANS_SERIF, Font.BOLD, FONT_SIZE);
        packFont(graphics, regular, false);
        packFont(graphics, bold, true);

        alignToNextRow(ICON_SOURCE_SIZE + 8);
        for (UiIcon icon : UiIcon.values()) {
            Region region = allocate(ICON_SOURCE_SIZE, ICON_SOURCE_SIZE);
            ICONS.put(icon, region);
            Graphics2D iconGraphics = (Graphics2D) graphics.create(region.x(), region.y(), region.w(), region.h());
            configure(iconGraphics);
            iconGraphics.setColor(Color.WHITE);
            drawIcon(iconGraphics, icon);
            iconGraphics.dispose();
        }

        circleRegion = allocate(128, 128);
        Graphics2D circleGraphics = (Graphics2D) graphics.create(circleRegion.x(), circleRegion.y(), 128, 128);
        configure(circleGraphics);
        circleGraphics.setColor(Color.WHITE);
        circleGraphics.fill(new Ellipse2D.Float(0, 0, 128, 128));
        circleGraphics.dispose();
        graphics.dispose();

        NativeImage nativeImage = new NativeImage(ATLAS_SIZE, ATLAS_SIZE, false);
        int[] pixels = image.getRGB(0, 0, ATLAS_SIZE, ATLAS_SIZE, null, 0, ATLAS_SIZE);
        for (int y = 0; y < ATLAS_SIZE; y++) {
            int row = y * ATLAS_SIZE;
            for (int x = 0; x < ATLAS_SIZE; x++) {
                nativeImage.setColorArgb(x, y, pixels[row + x]);
            }
        }

        MinecraftClient client = MinecraftClient.getInstance();
        client.getTextureManager().registerTexture(
                ATLAS_ID,
                new LinearTexture(() -> "RaidMine smooth UI atlas", nativeImage)
        );
    }

    private static void packFont(Graphics2D graphics, Font font, boolean bold) {
        graphics.setFont(font);
        FontMetrics metrics = graphics.getFontMetrics(font);

        for (int codePoint = 32; codePoint <= 126; codePoint++) {
            packGlyph(graphics, font, metrics, codePoint, bold);
        }
        for (int codePoint = 0x0400; codePoint <= 0x052F; codePoint++) {
            if (font.canDisplay(codePoint)) {
                packGlyph(graphics, font, metrics, codePoint, bold);
            }
        }
        for (int codePoint : new int[]{0x2026, 0x2116, 0x2039, 0x203A, 0x2014, 0x2713, 0x00D7}) {
            if (font.canDisplay(codePoint)) {
                packGlyph(graphics, font, metrics, codePoint, bold);
            }
        }
    }

    private static void packGlyph(Graphics2D graphics, Font font, FontMetrics metrics, int codePoint, boolean bold) {
        String text = new String(Character.toChars(codePoint));
        int advance = Math.max(1, metrics.stringWidth(text));
        int sourceWidth = advance + GLYPH_PADDING * 2;
        int sourceHeight = metrics.getHeight() + GLYPH_PADDING * 2;
        Region region = allocate(sourceWidth, sourceHeight);

        graphics.setFont(font);
        graphics.setColor(Color.WHITE);
        graphics.drawString(text, region.x() + GLYPH_PADDING, region.y() + GLYPH_PADDING + metrics.getAscent());
        GLYPHS.put(glyphKey(codePoint, bold), new Glyph(
                region.x(), region.y(), region.w(), region.h(), advance, metrics.getHeight(), GLYPH_PADDING
        ));
    }

    private static void configure(Graphics2D graphics) {
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    private static Region allocate(int width, int height) {
        if (atlasX + width + 4 > ATLAS_SIZE) {
            atlasX = 4;
            atlasY += rowHeight + 4;
            rowHeight = 0;
        }
        if (atlasY + height + 4 > ATLAS_SIZE) {
            throw new IllegalStateException("Smooth UI atlas overflow");
        }
        Region region = new Region(atlasX, atlasY, width, height);
        atlasX += width + 4;
        rowHeight = Math.max(rowHeight, height);
        return region;
    }

    private static void alignToNextRow(int minimumHeight) {
        atlasX = 4;
        atlasY += rowHeight + 8;
        rowHeight = minimumHeight;
    }

    public static int drawText(DrawContext context, String text, float x, float y,
                               float size, int color, boolean bold) {
        if (!ensureInitialized() || text == null || text.isEmpty()) {
            return 0;
        }
        float scale = size / FONT_SIZE;
        float cursor = x;
        int[] points = text.codePoints().toArray();
        for (int point : points) {
            Glyph glyph = GLYPHS.get(glyphKey(point, bold));
            if (glyph == null) {
                glyph = GLYPHS.get(glyphKey('?', bold));
            }
            if (glyph == null) {
                continue;
            }
            int pad = Math.max(1, Math.round(glyph.padding() * scale));
            int destWidth = Math.max(1, Math.round(glyph.w() * scale));
            int destHeight = Math.max(1, Math.round(glyph.h() * scale));
            context.drawTexture(
                    RenderPipelines.GUI_TEXTURED,
                    ATLAS_ID,
                    Math.round(cursor) - pad,
                    Math.round(y) - pad,
                    glyph.x(), glyph.y(),
                    destWidth, destHeight,
                    glyph.w(), glyph.h(),
                    ATLAS_SIZE, ATLAS_SIZE,
                    color
            );
            cursor += glyph.advance() * scale;
        }
        return Math.round(cursor - x);
    }

    public static int textWidth(String text, float size, boolean bold) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        if (!ensureInitialized()) {
            return 0;
        }
        float scale = size / FONT_SIZE;
        float width = 0F;
        for (int point : text.codePoints().toArray()) {
            Glyph glyph = GLYPHS.get(glyphKey(point, bold));
            if (glyph == null) {
                glyph = GLYPHS.get(glyphKey('?', bold));
            }
            if (glyph != null) {
                width += glyph.advance() * scale;
            }
        }
        return Math.round(width);
    }

    public static void drawIcon(DrawContext context, UiIcon icon, int x, int y, int size, int color) {
        if (!ensureInitialized()) {
            return;
        }
        Region region = ICONS.get(icon);
        if (region == null) {
            return;
        }
        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                ATLAS_ID,
                x, y,
                region.x(), region.y(),
                size, size,
                region.w(), region.h(),
                ATLAS_SIZE, ATLAS_SIZE,
                color
        );
    }

    public static void roundedRect(DrawContext context, int x, int y, int width, int height, int radius, int color) {
        if (!ensureInitialized() || circleRegion == null) {
            context.fill(x, y, x + width, y + height, color);
            return;
        }
        if (width <= 0 || height <= 0) {
            return;
        }
        radius = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
        if (radius == 0) {
            context.fill(x, y, x + width, y + height, color);
            return;
        }

        context.fill(x + radius, y, x + width - radius, y + height, color);
        context.fill(x, y + radius, x + radius, y + height - radius, color);
        context.fill(x + width - radius, y + radius, x + width, y + height - radius, color);

        int half = circleRegion.w() / 2;
        drawRegion(context, circleRegion.x(), circleRegion.y(), half, half,
                x, y, radius, radius, color);
        drawRegion(context, circleRegion.x() + half, circleRegion.y(), half, half,
                x + width - radius, y, radius, radius, color);
        drawRegion(context, circleRegion.x(), circleRegion.y() + half, half, half,
                x, y + height - radius, radius, radius, color);
        drawRegion(context, circleRegion.x() + half, circleRegion.y() + half, half, half,
                x + width - radius, y + height - radius, radius, radius, color);
    }

    private static void drawRegion(DrawContext context, int sourceX, int sourceY, int sourceW, int sourceH,
                                   int x, int y, int width, int height, int color) {
        context.drawTexture(
                RenderPipelines.GUI_TEXTURED,
                ATLAS_ID,
                x, y,
                sourceX, sourceY,
                width, height,
                sourceW, sourceH,
                ATLAS_SIZE, ATLAS_SIZE,
                color
        );
    }

    private static long glyphKey(int codePoint, boolean bold) {
        return ((long) codePoint << 1) | (bold ? 1L : 0L);
    }

    private static void drawIcon(Graphics2D g, UiIcon icon) {
        g.setStroke(new BasicStroke(7.5F, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (icon) {
            case SHIELD -> {
                Path2D path = new Path2D.Float();
                path.moveTo(48, 9);
                path.lineTo(79, 21);
                path.lineTo(75, 58);
                path.curveTo(72, 74, 61, 84, 48, 89);
                path.curveTo(35, 84, 24, 74, 21, 58);
                path.lineTo(17, 21);
                path.closePath();
                g.draw(path);
                g.draw(new Line2D.Float(34, 48, 44, 59));
                g.draw(new Line2D.Float(44, 59, 65, 36));
            }
            case CHAT -> {
                g.drawRoundRect(13, 16, 70, 52, 18, 18);
                Path2D tail = new Path2D.Float();
                tail.moveTo(34, 67);
                tail.lineTo(25, 84);
                tail.lineTo(49, 68);
                g.draw(tail);
                g.fill(new Ellipse2D.Float(28, 39, 7, 7));
                g.fill(new Ellipse2D.Float(45, 39, 7, 7));
                g.fill(new Ellipse2D.Float(62, 39, 7, 7));
            }
            case GAMEPLAY -> {
                g.drawRoundRect(13, 29, 70, 43, 19, 19);
                g.draw(new Line2D.Float(31, 42, 31, 58));
                g.draw(new Line2D.Float(23, 50, 39, 50));
                g.fill(new Ellipse2D.Float(59, 42, 7, 7));
                g.fill(new Ellipse2D.Float(68, 52, 7, 7));
            }
            case DONATER -> {
                Path2D diamond = new Path2D.Float();
                diamond.moveTo(48, 10);
                diamond.lineTo(84, 39);
                diamond.lineTo(48, 87);
                diamond.lineTo(12, 39);
                diamond.closePath();
                g.draw(diamond);
                g.draw(new Line2D.Float(12, 39, 84, 39));
                g.draw(new Line2D.Float(31, 16, 48, 87));
                g.draw(new Line2D.Float(65, 16, 48, 87));
            }
            case QUICK -> {
                Path2D bolt = new Path2D.Float();
                bolt.moveTo(54, 8);
                bolt.lineTo(22, 53);
                bolt.lineTo(44, 53);
                bolt.lineTo(38, 88);
                bolt.lineTo(76, 42);
                bolt.lineTo(53, 42);
                bolt.closePath();
                g.fill(bolt);
            }
            case USER -> {
                g.draw(new Ellipse2D.Float(31, 12, 34, 34));
                g.drawArc(17, 48, 62, 43, 190, 160);
            }
            case WARN -> {
                Path2D triangle = new Path2D.Float();
                triangle.moveTo(48, 10);
                triangle.lineTo(88, 82);
                triangle.lineTo(8, 82);
                triangle.closePath();
                g.draw(triangle);
                g.draw(new Line2D.Float(48, 34, 48, 58));
                g.fill(new Ellipse2D.Float(44, 68, 8, 8));
            }
            case MUTE -> {
                Path2D speaker = new Path2D.Float();
                speaker.moveTo(13, 39);
                speaker.lineTo(31, 39);
                speaker.lineTo(50, 23);
                speaker.lineTo(50, 73);
                speaker.lineTo(31, 57);
                speaker.lineTo(13, 57);
                speaker.closePath();
                g.draw(speaker);
                g.draw(new Line2D.Float(63, 35, 84, 61));
                g.draw(new Line2D.Float(84, 35, 63, 61));
            }
            case BAN -> {
                g.draw(new Ellipse2D.Float(11, 11, 74, 74));
                g.draw(new Line2D.Float(23, 73, 73, 23));
            }
            case KICK -> {
                g.draw(new Rectangle2D.Float(14, 18, 45, 60));
                g.draw(new Line2D.Float(40, 48, 84, 48));
                g.draw(new Line2D.Float(70, 35, 84, 48));
                g.draw(new Line2D.Float(70, 61, 84, 48));
            }
            case CLOCK -> {
                g.draw(new Ellipse2D.Float(12, 12, 72, 72));
                g.draw(new Line2D.Float(48, 28, 48, 50));
                g.draw(new Line2D.Float(48, 50, 64, 60));
            }
            case CHEVRON_LEFT -> {
                g.draw(new Line2D.Float(61, 22, 34, 48));
                g.draw(new Line2D.Float(34, 48, 61, 74));
            }
            case CHEVRON_RIGHT -> {
                g.draw(new Line2D.Float(35, 22, 62, 48));
                g.draw(new Line2D.Float(62, 48, 35, 74));
            }
            case CHECK -> {
                g.draw(new Line2D.Float(18, 50, 39, 70));
                g.draw(new Line2D.Float(39, 70, 79, 27));
            }
            case CLOSE -> {
                g.draw(new Line2D.Float(23, 23, 73, 73));
                g.draw(new Line2D.Float(73, 23, 23, 73));
            }
            case MOVE -> {
                g.draw(new Line2D.Float(48, 10, 48, 86));
                g.draw(new Line2D.Float(10, 48, 86, 48));
                g.draw(new Line2D.Float(48, 10, 36, 23));
                g.draw(new Line2D.Float(48, 10, 60, 23));
                g.draw(new Line2D.Float(48, 86, 36, 73));
                g.draw(new Line2D.Float(48, 86, 60, 73));
                g.draw(new Line2D.Float(10, 48, 23, 36));
                g.draw(new Line2D.Float(10, 48, 23, 60));
                g.draw(new Line2D.Float(86, 48, 73, 36));
                g.draw(new Line2D.Float(86, 48, 73, 60));
            }
            case RESIZE -> {
                g.draw(new Line2D.Float(22, 74, 74, 22));
                g.draw(new Line2D.Float(50, 74, 74, 74));
                g.draw(new Line2D.Float(74, 50, 74, 74));
                g.draw(new Line2D.Float(22, 46, 22, 22));
                g.draw(new Line2D.Float(22, 22, 46, 22));
            }
        }
    }

    private record Glyph(int x, int y, int w, int h, int advance, int sourceLineHeight, int padding) {
    }

    private record Region(int x, int y, int w, int h) {
    }

    private static final class LinearTexture extends NativeImageBackedTexture {
        private LinearTexture(java.util.function.Supplier<String> nameSupplier, NativeImage image) {
            super(nameSupplier, image);
            this.sampler = RenderSystem.getSamplerCache().getRepeated(FilterMode.LINEAR);
        }
    }
}
