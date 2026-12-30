package dev.montymod.addon.mixin;

import dev.montymod.addon.modules.AntiArmor;
import dev.montymod.addon.modules.NoTotem;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public abstract class EquipmentGuardMixin {
    @Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
    private void montymod$guardEquipment(int containerId, int slotId, int button, ContainerInput input, Player player, CallbackInfo ci) {
        Modules modules = Modules.get();
        if (modules == null || player != meteordevelopment.meteorclient.MeteorClient.mc.player) return;

        NoTotem noTotem = modules.get(NoTotem.class);
        if (noTotem != null && noTotem.isActive() && NoTotem.blocksOffhandTotem(slotId, button, input, player)) {
            ci.cancel();
            return;
        }

        AntiArmor antiArmor = modules.get(AntiArmor.class);
        if (antiArmor != null && antiArmor.isActive() && AntiArmor.blocksArmorClick(slotId, button, input, player)) {
            ci.cancel();
        }
    }

    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void montymod$guardItemUse(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        Modules modules = Modules.get();
        if (modules == null || player != meteordevelopment.meteorclient.MeteorClient.mc.player) return;

        NoTotem noTotem = modules.get(NoTotem.class);
        if (noTotem != null && noTotem.isActive() && NoTotem.blocksOffhandUse(player, hand)) {
            cir.setReturnValue(InteractionResult.FAIL);
            return;
        }

        AntiArmor antiArmor = modules.get(AntiArmor.class);
        if (antiArmor != null && antiArmor.isActive() && AntiArmor.blocksArmorUse(player, hand)) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
