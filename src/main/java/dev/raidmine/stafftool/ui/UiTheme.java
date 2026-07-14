package dev.raidmine.stafftool.ui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

public final class UiTheme {
    public static final int BG = argb(248, 12, 16, 27);
    public static final int PANEL = argb(246, 20, 25, 39);
    public static final int PANEL_2 = argb(250, 27, 33, 49);
    public static final int CARD = argb(240, 31, 38, 56);
    public static final int CARD_HOVER = argb(255, 40, 49, 70);
    public static final int ACCENT = argb(255, 97, 111, 255);
    public static final int ACCENT_2 = argb(255, 142, 92, 246);
    public static final int SUCCESS = argb(255, 72, 210, 153);
    public static final int DANGER = argb(255, 248, 113, 113);
    public static final int WARNING = argb(255, 251, 191, 36);
    public static final int TEXT = argb(255, 241, 245, 249);
    public static final int MUTED = argb(255, 153, 164, 184);
    public static final int FAINT = argb(255, 95, 107, 128);
    public static final int BORDER = argb(120, 83, 96, 122);

    private UiTheme() {
    }

    public static int argb(int a, int r, int g, int b) {
        return ((a & 0xFF) << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    public static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    public static int blend(int from, int to, float t) {
        t = Math.max(0F, Math.min(1F, t));
        int a = Math.round(channel(from, 24) + (channel(to, 24) - channel(from, 24)) * t);
        int r = Math.round(channel(from, 16) + (channel(to, 16) - channel(from, 16)) * t);
        int g = Math.round(channel(from, 8) + (channel(to, 8) - channel(from, 8)) * t);
        int b = Math.round(channel(from, 0) + (channel(to, 0) - channel(from, 0)) * t);
        return argb(a, r, g, b);
    }

    private static int channel(int color, int shift) {
        return (color >> shift) & 0xFF;
    }

    public static void shadow(DrawContext context, int x, int y, int width, int height, int radius) {
        for (int i = 10; i >= 1; i--) {
            int alpha = Math.max(2, 22 - i * 2);
            roundedRect(context, x - i, y - i, width + i * 2, height + i * 2, radius + i,
                    argb(alpha, 0, 0, 0));
        }
    }

    public static void roundedRect(DrawContext context, int x, int y, int width, int height, int radius, int color) {
        if (width <= 0 || height <= 0) {
            return;
        }
        radius = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
        if (radius == 0) {
            context.fill(x, y, x + width, y + height, color);
            return;
        }

        context.fill(x + radius, y, x + width - radius, y + height, color);
        context.fill(x, y + radius, x + width, y + height - radius, color);

        for (int dy = 0; dy < radius; dy++) {
            double normalized = (radius - dy - 0.5) / radius;
            int inset = (int) Math.ceil(radius - Math.sqrt(Math.max(0D, 1D - normalized * normalized)) * radius);
            context.fill(x + inset, y + dy, x + width - inset, y + dy + 1, color);
            context.fill(x + inset, y + height - dy - 1, x + width - inset, y + height - dy, color);
        }
    }

    public static void outline(DrawContext context, int x, int y, int width, int height, int radius, int color) {
        roundedRect(context, x, y, width, height, radius, color);
        roundedRect(context, x + 1, y + 1, width - 2, height - 2, Math.max(0, radius - 1), PANEL_2);
    }

    public static void text(DrawContext context, TextRenderer renderer, String value, int x, int y, int color) {
        context.drawText(renderer, Text.literal(value), x, y, color, false);
    }

    public static String ellipsize(TextRenderer renderer, String value, int maxWidth) {
        if (renderer.getWidth(value) <= maxWidth) {
            return value;
        }
        String suffix = "…";
        int allowed = Math.max(0, maxWidth - renderer.getWidth(suffix));
        return renderer.trimToWidth(value, allowed) + suffix;
    }

    public static float easeOutCubic(float t) {
        t = Math.max(0F, Math.min(1F, t));
        float p = 1F - t;
        return 1F - p * p * p;
    }

    public static float easeOutBack(float t) {
        t = Math.max(0F, Math.min(1F, t));
        float c1 = 1.70158F;
        float c3 = c1 + 1F;
        float p = t - 1F;
        return 1F + c3 * p * p * p + c1 * p * p;
    }
}
