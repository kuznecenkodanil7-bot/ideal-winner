package dev.raidmine.stafftool.mixin;

import dev.raidmine.stafftool.ui.PunishmentScreen;
import dev.raidmine.stafftool.util.NicknameResolver;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.DrawnTextConsumer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {
    @Inject(
            method = "mouseClicked(Lnet/minecraft/client/gui/Click;Z)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void raidmineStaff$openFromNickname(Click click, boolean doubled,
                                                CallbackInfoReturnable<Boolean> cir) {
        if (click.button() != 0) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.inGameHud == null) {
            return;
        }

        int scaledHeight = client.getWindow().getScaledHeight();
        DrawnTextConsumer.ClickHandler clickHandler = new DrawnTextConsumer.ClickHandler(
                client.textRenderer,
                (int) click.x(),
                (int) click.y()
        );
        client.inGameHud.getChatHud().render(
                clickHandler,
                scaledHeight,
                client.inGameHud.getTicks(),
                true
        );

        Style style = clickHandler.getStyle();
        Optional<String> nickname = NicknameResolver.fromStyle(style);
        if (nickname.isEmpty()) {
            return;
        }

        Screen parent = (Screen) (Object) this;
        client.setScreen(new PunishmentScreen(parent, nickname.get()));
        cir.setReturnValue(true);
    }

    @Inject(
            method = "sendMessage(Ljava/lang/String;Z)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void raidmineStaff$manualOpen(String message, boolean addToHistory, CallbackInfo ci) {
        String trimmed = message == null ? "" : message.trim();
        if (!trimmed.toLowerCase().startsWith("/rmp ")) {
            return;
        }

        String nickname = trimmed.substring(5).trim();
        if (!NicknameResolver.isValid(nickname)) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        Screen parent = (Screen) (Object) this;
        client.setScreen(new PunishmentScreen(parent, nickname));
        ci.cancel();
    }
}
