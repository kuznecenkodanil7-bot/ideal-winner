package dev.raidmine.stafftool.ui;

import dev.raidmine.stafftool.RaidMineStaffMod;
import dev.raidmine.stafftool.rules.PunishmentType;
import dev.raidmine.stafftool.stats.SessionStats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public final class HudOverlay {
    public static final int BASE_WIDTH = 272;
    public static final int BASE_HEIGHT = 28;

    private HudOverlay() {
    }

    public static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen instanceof HudEditorScreen) {
            return;
        }
        renderInternal(context, false);
    }

    public static void renderEditable(DrawContext context) {
        renderInternal(context, true);
    }

    private static void renderInternal(DrawContext context, boolean editing) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options.hudHidden || client.player == null || !RaidMineStaffMod.config().hudEnabled) {
            return;
        }

        SessionStats stats = RaidMineStaffMod.stats();
        stats.observeConnection(client);
        Layout l = layout(client.getWindow().getScaledWidth(), client.getWindow().getScaledHeight());

        UiTheme.shadow(context, l.x(), l.y(), l.width(), l.height(), Math.max(6, scale(9, l.scale())));
        UiTheme.roundedRect(context, l.x(), l.y(), l.width(), l.height(), Math.max(6, scale(9, l.scale())),
                UiTheme.argb(226, 15, 20, 33));
        UiTheme.roundedRect(context, l.x() + 1, l.y() + 1, l.width() - 2, l.height() - 2,
                Math.max(5, scale(8, l.scale())), UiTheme.argb(238, 25, 31, 47));
        context.fillGradient(l.x() + scale(10, l.scale()), l.y() + 1,
                l.x() + l.width() - scale(10, l.scale()), l.y() + Math.max(2, scale(2, l.scale())),
                UiTheme.ACCENT, UiTheme.ACCENT_2);

        TextRenderer tr = client.textRenderer;
        int iconSize = scale(14, l.scale());
        int cursor = l.x() + scale(8, l.scale());
        int centerY = l.y() + (l.height() - iconSize) / 2;
        UiTheme.icon(context, UiIcon.SHIELD, cursor, centerY, iconSize, UiTheme.ACCENT);
        cursor += iconSize + scale(5, l.scale());
        UiTheme.text(context, tr, "STAFF", cursor, l.y() + scale(8, l.scale()),
                Math.max(8F, 9.5F * l.scale()), UiTheme.TEXT, true);
        cursor += scale(41, l.scale());
        context.fill(cursor, l.y() + scale(7, l.scale()), cursor + 1,
                l.y() + l.height() - scale(7, l.scale()), UiTheme.BORDER);
        cursor += scale(8, l.scale());

        cursor = compactStat(context, tr, cursor, l, UiIcon.BAN, stats.bans(), UiTheme.DANGER,
                Math.max(stats.pulse(PunishmentType.BAN), stats.pulse(PunishmentType.PERMANENT_BAN)));
        cursor = compactStat(context, tr, cursor, l, UiIcon.MUTE, stats.mutes(), UiTheme.WARNING,
                stats.pulse(PunishmentType.MUTE));
        cursor = compactStat(context, tr, cursor, l, UiIcon.KICK, stats.kicks(), UiTheme.SUCCESS,
                stats.pulse(PunishmentType.KICK));

        int clockSize = scale(12, l.scale());
        UiTheme.icon(context, UiIcon.CLOCK, cursor, l.y() + (l.height() - clockSize) / 2,
                clockSize, UiTheme.MUTED);
        cursor += clockSize + scale(4, l.scale());
        UiTheme.text(context, tr, formatTime(stats.elapsedSeconds()), cursor,
                l.y() + scale(8, l.scale()), Math.max(8F, 9.2F * l.scale()), UiTheme.TEXT, true);

        if (editing) {
            UiTheme.roundedRect(context, l.x() - 2, l.y() - 2, l.width() + 4, l.height() + 4,
                    Math.max(7, scale(10, l.scale())), UiTheme.withAlpha(UiTheme.ACCENT, 45));
            Rect handle = l.resizeHandle();
            UiTheme.roundedRect(context, handle.x(), handle.y(), handle.w(), handle.h(), 4, UiTheme.ACCENT);
            UiTheme.icon(context, UiIcon.RESIZE, handle.x() + 2, handle.y() + 2,
                    Math.max(8, handle.w() - 4), UiTheme.TEXT);
        }
    }

    private static int compactStat(DrawContext context, TextRenderer tr, int x, Layout l,
                                   UiIcon icon, int value, int accent, float pulse) {
        int blockW = scale(38, l.scale());
        int blockH = l.height() - scale(8, l.scale());
        int y = l.y() + scale(4, l.scale());
        int alpha = 28 + Math.round(58F * pulse);
        UiTheme.roundedRect(context, x, y, blockW, blockH, Math.max(4, scale(6, l.scale())),
                pulse > 0F ? UiTheme.withAlpha(accent, alpha) : UiTheme.argb(98, 35, 42, 60));
        int iconSize = scale(11, l.scale());
        UiTheme.icon(context, icon, x + scale(5, l.scale()),
                y + (blockH - iconSize) / 2, iconSize, accent);
        UiTheme.text(context, tr, Integer.toString(value), x + scale(20, l.scale()),
                y + scale(5, l.scale()), Math.max(8F, 9.2F * l.scale()), UiTheme.TEXT, true);
        return x + blockW + scale(4, l.scale());
    }

    public static Layout layout(int screenWidth, int screenHeight) {
        float scale = RaidMineStaffMod.config().hudScale;
        int width = Math.max(160, Math.round(BASE_WIDTH * scale));
        int height = Math.max(18, Math.round(BASE_HEIGHT * scale));
        int availableX = Math.max(0, screenWidth - width);
        int availableY = Math.max(0, screenHeight - height);
        int x = Math.round(availableX * RaidMineStaffMod.config().hudX);
        int y = Math.round(availableY * RaidMineStaffMod.config().hudY);
        x = Math.max(0, Math.min(availableX, x));
        y = Math.max(0, Math.min(availableY, y));
        return new Layout(x, y, width, height, scale);
    }

    public static void setPosition(int screenWidth, int screenHeight, int x, int y) {
        Layout current = layout(screenWidth, screenHeight);
        int maxX = Math.max(1, screenWidth - current.width());
        int maxY = Math.max(1, screenHeight - current.height());
        int clampedX = Math.max(0, Math.min(maxX, x));
        int clampedY = Math.max(0, Math.min(maxY, y));
        RaidMineStaffMod.config().hudX = clampedX / (float) maxX;
        RaidMineStaffMod.config().hudY = clampedY / (float) maxY;
    }

    public static void setScale(float scale) {
        RaidMineStaffMod.config().hudScale = Math.max(0.65F, Math.min(1.60F, scale));
    }

    public static void reset() {
        RaidMineStaffMod.config().hudX = 0.5F;
        RaidMineStaffMod.config().hudY = 0.015F;
        RaidMineStaffMod.config().hudScale = 0.90F;
        RaidMineStaffMod.config().save();
    }

    private static int scale(int value, float scale) {
        return Math.max(1, Math.round(value * scale));
    }

    private static String formatTime(long seconds) {
        long hours = seconds / 3600L;
        long minutes = (seconds % 3600L) / 60L;
        long secs = seconds % 60L;
        return hours > 0 ? String.format("%02d:%02d:%02d", hours, minutes, secs)
                : String.format("%02d:%02d", minutes, secs);
    }

    public record Layout(int x, int y, int width, int height, float scale) {
        public boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }

        public Rect resizeHandle() {
            int size = Math.max(12, Math.round(16 * scale));
            return new Rect(x + width - size / 2, y + height - size / 2, size, size);
        }
    }

    public record Rect(int x, int y, int w, int h) {
        public boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        }
    }
}
