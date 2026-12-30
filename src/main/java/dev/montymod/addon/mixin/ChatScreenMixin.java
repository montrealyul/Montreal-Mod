package dev.montymod.addon.mixin;

import dev.montymod.addon.chat.MontyChat;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {
    @Inject(method = "handleChatInput(Ljava/lang/String;Z)V", at = @At("HEAD"))
    private void montymod$recordOutgoingWhisper(String input, boolean addToHistory, CallbackInfo ci) {
        MontyChat.recordOutgoingWhisper(input);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void montymod$clickTab(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        if (MontyChat.clickTab(event.x(), event.y())) cir.setReturnValue(true);
    }
}
