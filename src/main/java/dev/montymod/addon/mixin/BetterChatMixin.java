package dev.montymod.addon.mixin;

import dev.montymod.addon.chat.ChatOptions;
import dev.montymod.addon.chat.ChatOptionsHolder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.misc.BetterChat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BetterChat.class, remap = false)
public abstract class BetterChatMixin implements ChatOptionsHolder {
    @Unique
    private ChatOptions montymod$options;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void montymod$addSettings(CallbackInfo ci) {
        montymod$options = new ChatOptions(((Module) (Object) this).settings.createGroup("Monty Mod"));
    }

    @Override
    public ChatOptions montymod$options() {
        return montymod$options;
    }
}
