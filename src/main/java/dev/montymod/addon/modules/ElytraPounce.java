package dev.montymod.addon.modules;

import dev.montymod.addon.MontyModAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.movement.elytrafly.modes.Bounce;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.phys.Vec3;

public class ElytraPounce extends Module {
    private final Setting<Double> bounceStrength = settings.getDefaultGroup().add(new DoubleSetting.Builder()
        .name("bounce-strength")
        .description("Upward velocity applied once after landing from Elytra flight.")
        .defaultValue(0.65)
        .range(0.2, 1.6)
        .sliderRange(0.2, 1.6)
        .build()
    );

    private boolean wasGrounded;
    private boolean wasFallFlying;
    private boolean recastPending;
    private boolean bounceStarted;

    public ElytraPounce() {
        super(MontyModAddon.CATEGORY, "elytra-pounce", "One-shot: bounces on the next landing after Elytra flight, then disables.");
    }

    @Override
    public void onActivate() {
        wasGrounded = mc.player != null && mc.player.onGround();
        wasFallFlying = false;
        recastPending = false;
        bounceStarted = false;
    }

    @Override
    public void onDeactivate() {
        recastPending = false;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null) return;

        boolean grounded = mc.player.onGround();
        if (!bounceStarted && grounded && !wasGrounded && wasFallFlying) {
            bounceStarted = true;
            Vec3 velocity = mc.player.getDeltaMovement();
            mc.player.setDeltaMovement(velocity.x, bounceStrength.get(), velocity.z);
            recastPending = true;
        } else if (!grounded && recastPending) {
            recastPending = false;
            Bounce.recastElytra(mc.player);
            wasGrounded = grounded;
            wasFallFlying = mc.player.isFallFlying();
            toggle();
            return;
        }

        wasGrounded = grounded;
        wasFallFlying |= mc.player.isFallFlying();
    }
}
