package dev.raidmine.stafftool.ui;

import dev.raidmine.stafftool.RaidMineStaffMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class HudEditorScreen extends Screen {
    private DragMode dragMode = DragMode.NONE;
    private double dragOffsetX;
    private double dragOffsetY;
    private int resizeStartX;
    private int resizeAnchorX;
    private int resizeAnchorY;
    private float resizeStartScale;

    public HudEditorScreen() {
        super(Text.literal("RaidMine HUD editor"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, UiTheme.argb(90, 4, 7, 15));
        drawGuides(context);
        HudOverlay.renderEditable(context);

        String title = "Настройка панели персонала";
        int titleW = UiTheme.textWidth(title, UiTheme.FONT_TITLE, true);
        UiTheme.roundedRect(context, (width - titleW) / 2 - 18, height - 54,
                titleW + 36, 38, 12, UiTheme.argb(225, 20, 25, 39));
        UiTheme.textTitle(context, textRenderer, title, (width - titleW) / 2, height - 47, UiTheme.TEXT);
        String hint = "Перетащите панель • потяните за угол • колесо — размер • R — сброс • Esc — сохранить";
        int hintW = UiTheme.textWidth(hint, UiTheme.FONT_SMALL, false);
        UiTheme.text(context, textRenderer, hint, (width - hintW) / 2, height - 26,
                UiTheme.FONT_SMALL, UiTheme.MUTED, false);
    }

    private void drawGuides(DrawContext context) {
        int centerX = width / 2;
        int centerY = height / 2;
        context.fill(centerX, 0, centerX + 1, height, UiTheme.argb(28, 140, 150, 180));
        context.fill(0, centerY, width, centerY + 1, UiTheme.argb(20, 140, 150, 180));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        HudOverlay.Layout layout = HudOverlay.layout(width, height);
        if (layout.resizeHandle().contains(click.x(), click.y())) {
            dragMode = DragMode.RESIZE;
            resizeStartX = (int) click.x();
            resizeAnchorX = layout.x();
            resizeAnchorY = layout.y();
            resizeStartScale = RaidMineStaffMod.config().hudScale;
            return true;
        }
        if (layout.contains(click.x(), click.y())) {
            dragMode = DragMode.MOVE;
            dragOffsetX = click.x() - layout.x();
            dragOffsetY = click.y() - layout.y();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragMode == DragMode.MOVE) {
            HudOverlay.setPosition(width, height,
                    (int) Math.round(click.x() - dragOffsetX),
                    (int) Math.round(click.y() - dragOffsetY));
            return true;
        }
        if (dragMode == DragMode.RESIZE) {
            float deltaScale = ((float) click.x() - resizeStartX) / HudOverlay.BASE_WIDTH;
            HudOverlay.setScale(resizeStartScale + deltaScale);
            HudOverlay.setPosition(width, height, resizeAnchorX, resizeAnchorY);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragMode != DragMode.NONE) {
            dragMode = DragMode.NONE;
            RaidMineStaffMod.config().save();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        HudOverlay.Layout layout = HudOverlay.layout(width, height);
        if (!layout.contains(mouseX, mouseY)) {
            return false;
        }
        HudOverlay.setScale(RaidMineStaffMod.config().hudScale + (verticalAmount > 0 ? 0.05F : -0.05F));
        RaidMineStaffMod.config().save();
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_R) {
            HudOverlay.reset();
            return true;
        }
        if (input.key() == GLFW.GLFW_KEY_ESCAPE || input.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void close() {
        RaidMineStaffMod.config().save();
        MinecraftClient.getInstance().setScreen(null);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private enum DragMode {
        NONE,
        MOVE,
        RESIZE
    }
}
