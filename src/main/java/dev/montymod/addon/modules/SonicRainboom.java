package dev.montymod.addon.modules;

import dev.montymod.addon.MontyModAddon;
import dev.montymod.addon.render.MontyPipelines;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.MeshBuilder;
import meteordevelopment.meteorclient.renderer.MeshRenderer;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class SonicRainboom extends Module {
    private static final int BOOM_SEGMENTS = 96;
    private static final double BOOM_RADIAL_EXTENT = 1.0 + 0.62 * 1.25;

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> length = sgGeneral.add(new IntSetting.Builder()
        .name("trail-length")
        .description("How long the trail lasts, in ticks.")
        .defaultValue(69)
        .range(10, 300)
        .sliderRange(10, 300)
        .build()
    );

    private final Setting<Double> width = sgGeneral.add(new DoubleSetting.Builder()
        .name("width")
        .description("Trail width in blocks.")
        .defaultValue(0.5)
        .range(0.5, 8.0)
        .sliderRange(0.5, 8.0)
        .build()
    );

    private final Setting<Integer> alpha = sgGeneral.add(new IntSetting.Builder()
        .name("alpha")
        .description("Opacity of the effect.")
        .defaultValue(220)
        .range(30, 255)
        .sliderRange(30, 255)
        .build()
    );

    private final Setting<Double> hueFlow = sgGeneral.add(new DoubleSetting.Builder()
        .name("hue-flow")
        .description("How fast the bands drift.")
        .defaultValue(0.03)
        .range(0.0, 0.15)
        .sliderRange(0.0, 0.15)
        .build()
    );

    private final Setting<Boolean> transPridePalette = sgGeneral.add(new BoolSetting.Builder()
        .name("trans-pride-palette")
        .description("Use light blue, pink, white, pink, and light blue trail bands instead of the rainbow.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> boom = sgGeneral.add(new BoolSetting.Builder()
        .name("boom")
        .description("Shockwave ring when you pass the speed threshold.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> boomSpeed = sgGeneral.add(new DoubleSetting.Builder()
        .name("boom-speed")
        .description("Speed in blocks per tick that triggers a boom.")
        .defaultValue(1.5)
        .range(0.4, 4.0)
        .sliderRange(0.4, 4.0)
        .visible(boom::get)
        .build()
    );

    private final Setting<Double> boomSize = sgGeneral.add(new DoubleSetting.Builder()
        .name("boom-size")
        .description("Radius of the ring.")
        .defaultValue(10.0)
        .range(3.0, 24.0)
        .sliderRange(3.0, 24.0)
        .visible(boom::get)
        .build()
    );

    private final Setting<Integer> boomLife = sgGeneral.add(new IntSetting.Builder()
        .name("boom-duration")
        .description("How long the ring lasts, in ticks.")
        .defaultValue(45)
        .range(10, 120)
        .sliderRange(10, 120)
        .visible(boom::get)
        .build()
    );

    private final Setting<Boolean> boomSound = sgGeneral.add(new BoolSetting.Builder()
        .name("boom-sound")
        .description("Plays a crack with each boom.")
        .defaultValue(false)
        .visible(boom::get)
        .build()
    );

    private final Setting<Double> boomVolume = sgGeneral.add(new DoubleSetting.Builder()
        .name("boom-volume")
        .description("Volume of the crack.")
        .defaultValue(1.0)
        .range(0.1, 2.0)
        .sliderRange(0.1, 2.0)
        .visible(() -> boom.get() && boomSound.get())
        .build()
    );

    private final List<Segment> trail = new ArrayList<>();
    private final List<Boom> booms = new ArrayList<>();
    private MeshBuilder trailMesh, boomMesh;
    private Vec3 lastSample;
    private float hue;
    private boolean wasAbove;

    public SonicRainboom() {
        super(MontyModAddon.CATEGORY, "sonic-rainboom", "Rainbow contrail while gliding, with a rainboom at high speed. Originally from Frogware by Spoop");
    }

    @Override
    public void onActivate() {
        reset();
    }

    @Override
    public void onDeactivate() {
        reset();
    }

    private void reset() {
        trail.clear();
        booms.clear();
        lastSample = null;
        wasAbove = false;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null) return;

        trail.removeIf(s -> ++s.age >= length.get());
        booms.removeIf(b -> ++b.age >= b.life);
        hue += hueFlow.get().floatValue();

        boolean flying = mc.player.isFallFlying();
        if (flying) {
            Vec3 pos = new Vec3(mc.player.xOld, mc.player.yOld + 0.4, mc.player.zOld);
            // A large jump means a teleport or dimension change
            if (lastSample != null && lastSample.distanceToSqr(pos) > 1.0E-4 && lastSample.distanceToSqr(pos) < 400) {
                trail.add(new Segment(lastSample, pos, hue));
            }
            lastSample = pos;
        } else {
            lastSample = null;
        }

        Vec3 velocity = mc.player.getDeltaMovement();
        boolean above = velocity.length() > boomSpeed.get();
        if (boom.get() && flying && above && !wasAbove) {
            booms.add(new Boom(mc.player.position().add(0, 0.9, 0), velocity.normalize(), hue, boomLife.get()));

            if (boomSound.get()) {
                mc.player.playSound(SoundEvents.GENERIC_EXPLODE.value(), boomVolume.get().floatValue(), 0.62f + (float) Math.random() * 0.12f);
            }
        }
        wasAbove = above;
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null) return;

        // Created lazily because the pipelines must exist first
        if (trailMesh == null) {
            trailMesh = new MeshBuilder(MontyPipelines.TRAIL);
            boomMesh = new MeshBuilder(MontyPipelines.BOOM);
        }

        drawTrail(event);
        drawBooms(event);
    }

    private void drawTrail(Render3DEvent event) {
        Vec3 camera = mc.gameRenderer.mainCamera().position();
        float opacity = alpha.get() / 255f;

        trailMesh.begin();

        for (int i = 0; i < trail.size(); i++) {
            Segment s = trail.get(i);
            float fade = (1 - (float) s.age / length.get()) * opacity;
            if (fade > 0.01f) ribbon(camera, s.from, s.to, fade, (float) i / trail.size(), s.hue);
        }

        // Join the trail to the player's current interpolated position
        if (mc.player.isFallFlying() && lastSample != null) {
            Vec3 head = new Vec3(
                Mth.lerp(event.tickDelta, mc.player.xOld, mc.player.getX()),
                Mth.lerp(event.tickDelta, mc.player.yOld, mc.player.getY()) + 0.4,
                Mth.lerp(event.tickDelta, mc.player.zOld, mc.player.getZ()));
            ribbon(camera, lastSample, head, opacity, 1, hue);
        }

        draw(event, trailMesh, MontyPipelines.TRAIL);
    }

    private void ribbon(Vec3 camera, Vec3 from, Vec3 to, float fade, float headness, float flow) {
        Vec3 side = to.subtract(from).cross(from.subtract(camera));
        if (side.lengthSqr() < 1.0E-9) return;
        side = side.normalize().scale(width.get() * 0.5);

        Color params = params(flow - Mth.floor(flow), headness, transPridePalette.get() ? 1 : 0, fade);
        trailMesh.ensureQuadCapacity();
        trailMesh.quad(
            vertex(trailMesh, from.subtract(side), 0, headness, params),
            vertex(trailMesh, to.subtract(side), 0, headness, params),
            vertex(trailMesh, to.add(side), 1, headness, params),
            vertex(trailMesh, from.add(side), 1, headness, params)
        );
    }

    private void drawBooms(Render3DEvent event) {
        boomMesh.begin();

        for (Boom b : booms) {
            float t = (b.age + event.tickDelta) / b.life;
            if (t >= 1) continue;

            float after = Math.max(0, t - 0.25f) / 0.75f;
            float fade = (1 - after) * (1 - after) * (alpha.get() / 255f);
            if (fade <= 0.01f) continue;

            Vec3 helper = Math.abs(b.axis.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
            Vec3 right = b.axis.cross(helper).normalize();
            Vec3 up = right.cross(b.axis).normalize();
            ring(b.origin, right, up, Math.pow(t, 0.55) * boomSize.get(), t, b.hue, fade, 1);

            // A second, fainter ring trailing behind
            float wake = t - 0.18f;
            if (wake > 0.02f) {
                Vec3 rolled = right.scale(Math.cos(0.6)).add(up.scale(Math.sin(0.6))).normalize();
                Vec3 rolledUp = rolled.cross(b.axis).normalize();
                ring(b.origin, rolled, rolledUp, Math.pow(wake, 0.55) * boomSize.get() * 1.15, Math.min(1, t + 0.18f), b.hue + 0.5f, fade * 0.6f, 0.75f);
            }
        }

        draw(event, boomMesh, MontyPipelines.BOOM);
    }

    private void ring(Vec3 origin, Vec3 right, Vec3 up, double radius, float progress, float ringHue, float fade, float intensity) {
        Color params = params(progress, ringHue - Mth.floor(ringHue), intensity, fade);

        boomMesh.ensureTriCapacity();
        int center = vertex(boomMesh, origin, 0.5f, 0.5f, params);

        for (int i = 0; i < BOOM_SEGMENTS; i++) {
            double angle0 = Math.PI * 2 * i / BOOM_SEGMENTS;
            double angle1 = Math.PI * 2 * (i + 1) / BOOM_SEGMENTS;
            double x0 = Math.cos(angle0) * BOOM_RADIAL_EXTENT;
            double y0 = Math.sin(angle0) * BOOM_RADIAL_EXTENT;
            double x1 = Math.cos(angle1) * BOOM_RADIAL_EXTENT;
            double y1 = Math.sin(angle1) * BOOM_RADIAL_EXTENT;
            Vec3 edge0 = origin
                .add(right.scale(x0 * radius * 1.35))
                .add(up.scale(y0 * radius * 1.35));
            Vec3 edge1 = origin
                .add(right.scale(x1 * radius * 1.35))
                .add(up.scale(y1 * radius * 1.35));

            boomMesh.ensureTriCapacity();
            int first = vertex(boomMesh, edge0, (float) ((x0 + 1) * 0.5), (float) ((y0 + 1) * 0.5), params);
            int second = vertex(boomMesh, edge1, (float) ((x1 + 1) * 0.5), (float) ((y1 + 1) * 0.5), params);
            boomMesh.triangle(center, first, second);
        }
    }

    private static Color params(float r, float g, float b, float a) {
        return new Color((int) (Math.clamp(r, 0, 1) * 255), (int) (Math.clamp(g, 0, 1) * 255), (int) (Math.clamp(b, 0, 1) * 255), (int) (Math.clamp(a, 0, 1) * 255));
    }

    private static int vertex(MeshBuilder mesh, Vec3 pos, float u, float v, Color params) {
        return mesh.vec3(pos.x, pos.y, pos.z).vec2(u, v).color(params).next();
    }

    private void draw(Render3DEvent event, MeshBuilder mesh, com.mojang.renderpearl.api.pipeline.RenderPipeline pipeline) {
        MeshRenderer.begin()
            .attachments(mc.gameRenderer.mainRenderTarget())
            .pipeline(pipeline)
            .mesh(mesh, event.matrices)
            .end();
    }

    private static final class Segment {
        final Vec3 from, to;
        final float hue;
        int age;

        Segment(Vec3 from, Vec3 to, float hue) {
            this.from = from;
            this.to = to;
            this.hue = hue;
        }
    }

    private static final class Boom {
        final Vec3 origin, axis;
        final float hue;
        final int life;
        int age;

        Boom(Vec3 origin, Vec3 axis, float hue, int life) {
            this.origin = origin;
            this.axis = axis;
            this.hue = hue;
            this.life = life;
        }
    }
}
