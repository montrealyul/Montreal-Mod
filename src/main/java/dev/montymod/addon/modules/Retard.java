package dev.montymod.addon.modules;

import dev.montymod.addon.audio.MontySounds;
import dev.montymod.addon.MontyModAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class Retard extends Module {
    private final Setting<Integer> alertHeight = settings.getDefaultGroup().add(new IntSetting.Builder()
        .name("alert-height")
        .description("Warn when controlled flight comes within this many blocks of the ground.")
        .defaultValue(3)
        .range(1, 24)
        .sliderRange(1, 24)
        .build()
    );

    private final Setting<Double> cooldown = settings.getDefaultGroup().add(new DoubleSetting.Builder()
        .name("cooldown")
        .description("Seconds between ground warnings.")
        .defaultValue(1.0)
        .range(0.1, 5)
        .sliderRange(0.1, 5)
        .build()
    );

    private int cooldownTicks;

    public Retard() {
        super(MontyModAddon.CATEGORY, "retard", "Displays a throttled low-altitude warning during controlled flight. Uses the 'RETARD' sound from Airbus Airplanes.");
    }

    @Override
    public void onActivate() {
        cooldownTicks = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.level == null) return;
        if (cooldownTicks > 0) cooldownTicks--;
        if (cooldownTicks > 0 || !(mc.player.isFallFlying() || mc.player.getAbilities().flying)) return;

        Vec3 start = mc.player.position();
        Vec3 end = start.add(0, -alertHeight.get() - 1, 0);
        BlockHitResult hit = mc.level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
        if (hit.getType() == HitResult.Type.MISS) return;

        if (start.y - hit.getLocation().y <= alertHeight.get()) {
            mc.gui.hud.getChat().addClientSystemMessage(Component.literal("retard"));
            mc.player.playSound(MontySounds.RETARD_CALLOUT, 1f, 1f);
            cooldownTicks = (int) Math.round(cooldown.get() * 20);
        }
    }
}
