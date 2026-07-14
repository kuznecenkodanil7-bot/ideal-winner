package dev.raidmine.stafftool.mixin;

import dev.raidmine.stafftool.ui.PunishmentScreen;
import dev.raidmine.stafftool.util.NicknameResolver;
import net.minecraft.client.MinecraftClient;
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
    @Inject(method = "mouseClicked(DDI)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void raidmineStaff$openFromNickname(double mouseX, double mouseY, int button,
                                                CallbackInfoReturnable<Boolean> cir) {
        if (button != 0) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.inGameHud == null) {
            return;
        }

        Style style = client.inGameHud.getChatHud().getTextStyleAt(mouseX, mouseY);
        Optional<String> nickname = NicknameResolver.fromStyle(style);
        if (nickname.isEmpty()) {
            return;
        }

        Screen parent = (Screen) (Object) this;
        client.setScreen(new PunishmentScreen(parent, nickname.get()));
        cir.setReturnValue(true);
    }

    @Inject(method = "sendMessage(Ljava/lang/String;Z)V", at = @At("HEAD"), cancellable = true, require = 0)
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
