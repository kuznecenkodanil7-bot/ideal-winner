package dev.raidmine.stafftool.ui;

import dev.raidmine.stafftool.RaidMineStaffMod;
import dev.raidmine.stafftool.rules.PunishmentType;
import dev.raidmine.stafftool.stats.SessionStats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public final class HudOverlay {
    private static final int WIDTH = 430;
    private static final int HEIGHT = 34;

    private HudOverlay() {
    }

    public static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options.hudHidden || client.player == null || !RaidMineStaffMod.config().hudEnabled) {
            return;
        }

        SessionStats stats = RaidMineStaffMod.stats();
        stats.observeConnection(client);

        int screenWidth = client.getWindow().getScaledWidth();
        int x = (screenWidth - WIDTH) / 2;
        int y = RaidMineStaffMod.config().hudYOffset;

        UiTheme.shadow(context, x, y, WIDTH, HEIGHT, 11);
        UiTheme.roundedRect(context, x, y, WIDTH, HEIGHT, 11, UiTheme.argb(224, 14, 19, 31));
        UiTheme.roundedRect(context, x + 1, y + 1, WIDTH - 2, HEIGHT - 2, 10, UiTheme.argb(228, 25, 31, 47));
        context.fillGradient(x + 13, y + 1, x + WIDTH - 13, y + 3, UiTheme.ACCENT, UiTheme.ACCENT_2);

        TextRenderer tr = client.textRenderer;
        int cursor = x + 14;
        UiTheme.text(context, tr, "RAIDMINE STAFF", cursor, y + 13, UiTheme.TEXT);
        cursor += 104;

        cursor = stat(context, tr, cursor, y, "БАН", stats.bans(), UiTheme.DANGER,
                Math.max(stats.pulse(PunishmentType.BAN), stats.pulse(PunishmentType.PERMANENT_BAN)));
        cursor = stat(context, tr, cursor, y, "МУТ", stats.mutes(), UiTheme.WARNING,
                stats.pulse(PunishmentType.MUTE));
        cursor = stat(context, tr, cursor, y, "КИК", stats.kicks(), UiTheme.SUCCESS,
                stats.pulse(PunishmentType.KICK));

        String time = formatTime(stats.elapsedSeconds());
        UiTheme.text(context, tr, "СЕССИЯ", cursor + 8, y + 8, UiTheme.FAINT);
        UiTheme.text(context, tr, time, cursor + 8, y + 18, UiTheme.TEXT);
    }

    private static int stat(DrawContext context, TextRenderer tr, int x, int y,
                            String label, int value, int accent, float pulse) {
        int width = 66;
        int pulseAlpha = Math.round(60 * pulse);
        UiTheme.roundedRect(context, x, y + 7, width, 21, 7,
                pulse > 0F ? UiTheme.withAlpha(accent, 34 + pulseAlpha) : UiTheme.argb(120, 35, 42, 60));
        UiTheme.roundedRect(context, x + 7, y + 12, 3, 11, 2, accent);
        UiTheme.text(context, tr, label, x + 15, y + 10, UiTheme.FAINT);
        UiTheme.text(context, tr, Integer.toString(value), x + 15, y + 19, UiTheme.TEXT);
        return x + width + 6;
    }

    private static String formatTime(long seconds) {
        long hours = seconds / 3600L;
        long minutes = (seconds % 3600L) / 60L;
        long secs = seconds % 60L;
        return hours > 0 ? String.format("%02d:%02d:%02d", hours, minutes, secs)
                : String.format("%02d:%02d", minutes, secs);
    }
}
