package dev.montymod.addon.modules;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.montymod.addon.MontyModAddon;
import dev.montymod.addon.render.MontyPipelines;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.FixedUniformStorage;
import meteordevelopment.meteorclient.renderer.MeshRenderer;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.world.Dimension;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.client.renderer.DynamicGpuDataStorage;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.nio.ByteBuffer;

public class Atmospherics extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> haze = sgGeneral.add(new BoolSetting.Builder()
        .name("haze")
        .description("Fades distant terrain into a tint.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> hazeStrength = sgGeneral.add(new DoubleSetting.Builder()
        .name("haze-strength")
        .description("How thick the haze is.")
        .defaultValue(0.5)
        .range(0.05, 3.0)
        .sliderRange(0.05, 3.0)
        .visible(haze::get)
        .build()
    );

    private final Setting<SettingColor> hazeColor = sgGeneral.add(new ColorSetting.Builder()
        .name("haze-color")
        .description("Color of the effect.")
        .defaultValue(new SettingColor(168, 189, 214))
        .visible(haze::get)
        .build()
    );

    private final Setting<Boolean> ao = sgGeneral.add(new BoolSetting.Builder()
        .name("ambient-occlusion")
        .description("Darkens creases.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> aoStrength = sgGeneral.add(new DoubleSetting.Builder()
        .name("ao-strength")
        .description("How dark the creases are.")
        .defaultValue(0.6)
        .range(0.1, 1.0)
        .sliderRange(0.1, 1.0)
        .visible(ao::get)
        .build()
    );

    private final Setting<Boolean> bloom = sgGeneral.add(new BoolSetting.Builder()
        .name("bloom")
        .description("Makes bright areas glow.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> bloomStrength = sgGeneral.add(new DoubleSetting.Builder()
        .name("bloom-strength")
        .description("How strong the glow is.")
        .defaultValue(0.5)
        .range(0.05, 1.0)
        .sliderRange(0.05, 1.0)
        .visible(bloom::get)
        .build()
    );

    private final Setting<Boolean> sunlight = sgGeneral.add(new BoolSetting.Builder()
        .name("directional-light")
        .description("Shades surfaces by their angle to the sun.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> sunStrength = sgGeneral.add(new DoubleSetting.Builder()
        .name("sunlight-strength")
        .description("How strong the shading is.")
        .defaultValue(0.5)
        .range(0.1, 1.0)
        .sliderRange(0.1, 1.0)
        .visible(sunlight::get)
        .build()
    );

    private final Setting<Boolean> shadows = sgGeneral.add(new BoolSetting.Builder()
        .name("contact-shadows")
        .description("Short screen-space shadows.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> shadowStrength = sgGeneral.add(new DoubleSetting.Builder()
        .name("shadow-strength")
        .description("How dark the shadows are.")
        .defaultValue(0.6)
        .range(0.1, 1.0)
        .sliderRange(0.1, 1.0)
        .visible(shadows::get)
        .build()
    );

    private final Setting<Boolean> rays = sgGeneral.add(new BoolSetting.Builder()
        .name("god-rays")
        .description("Light shafts around the sun.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Double> rayStrength = sgGeneral.add(new DoubleSetting.Builder()
        .name("ray-strength")
        .description("How bright the shafts are.")
        .defaultValue(0.6)
        .range(0.05, 2.0)
        .sliderRange(0.05, 2.0)
        .visible(rays::get)
        .build()
    );

    private final Setting<SettingColor> rayColor = sgGeneral.add(new ColorSetting.Builder()
        .name("ray-color")
        .description("Color of the effect.")
        .defaultValue(new SettingColor(255, 224, 168))
        .visible(rays::get)
        .build()
    );

    private static final int UNIFORM_SIZE = new Std140SizeCalculator()
        .putMat4f().putMat4f()
        .putVec4().putVec4().putVec4().putVec4().putVec4().putVec4()
        .get();

    private FixedUniformStorage<Data> uniforms;
    private GpuTextureView copy;

    public Atmospherics() {
        super(MontyModAddon.CATEGORY, "atmospherics", "Haze, ambient occlusion, bloom, god rays and contact shadows. Originally from Frogware by Spoop");
    }

    @Override
    public void onDeactivate() {
        closeCopy();
    }

    // High priority so that other 3D rendering is drawn on top of the effect
    @EventHandler(priority = EventPriority.HIGH)
    private void onRender(Render3DEvent event) {
        var target = mc.gameRenderer.mainRenderTarget();
        GpuTextureView color = target.getColorTextureView();
        resizeCopy(color.getWidth(0), color.getHeight(0));

        MeshRenderer.begin()
            .attachments(copy, null)
            .pipeline(MontyPipelines.COPY)
            .fullscreen()
            .sampler("u_Color", color, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR))
            .end();

        if (uniforms == null) uniforms = new FixedUniformStorage<>("Monty Mod - Atmosphere UBO", UNIFORM_SIZE, 1);
        uniforms.clear();
        GpuBufferSlice ubo = uniforms.write(buildData(event));

        MeshRenderer.begin()
            .attachments(color, null)
            .pipeline(MontyPipelines.ATMOSPHERE)
            .fullscreen()
            .uniform("AtmosData", ubo)
            .sampler("u_Color", copy, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR))
            .sampler("u_Depth", target.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST))
            .end();
    }

    private Data buildData(Render3DEvent event) {
        Matrix4f projection = new Matrix4f(RenderUtils.projection);
        Matrix4f view = new Matrix4f(RenderSystem.getModelViewStack()).mul(event.matrices.last().pose());

        // Work out the depth convention from the projection matrix itself
        float near = ndcZ(projection, -0.05f);
        boolean reversed = near > ndcZ(projection, -100f);
        boolean glRange = !reversed && near < -0.5f;

        // Sun position, following the vanilla day cycle
        double frac = Math.floorMod(mc.level.getDefaultClockTime(), 24000L) / 24000.0 - 0.25;
        if (frac < 0) frac++;
        double eased = 1 - (Math.cos(frac * Math.PI) + 1) / 2;
        double angle = (frac + (eased - frac) / 3) * Math.PI * 2;
        Vector3f sun = new Vector3f((float) -Math.sin(angle), (float) Math.cos(angle), 0);

        boolean overworld = PlayerUtils.getDimension() == Dimension.Overworld;
        float dayFade = overworld ? Math.clamp(sun.y * 4 + 0.1f, 0, 1) : 0;

        Vector3f sunView = view.transformDirection(new Vector3f(sun)).normalize();

        // Where the sun lands on screen, for the god rays
        float u = 0, v = 0, rayFade = 0;
        Vector4f clip = new Matrix4f(projection).mul(view).transform(new Vector4f(sun.x, sun.y, sun.z, 0));
        if (overworld && rays.get() && clip.w > 0.001f) {
            u = clip.x / clip.w * 0.5f + 0.5f;
            v = clip.y / clip.w * 0.5f + 0.5f;
            float edge = Math.min(Math.min(u + 0.6f, 1.6f - u), Math.min(v + 0.6f, 1.6f - v));
            rayFade = Math.clamp(edge * 1.6f, 0, 1);
        }

        return new Data(
            projection,
            new Matrix4f(projection).invert(),
            new Vector4f(value(haze, hazeStrength), value(ao, aoStrength), value(bloom, bloomStrength), Math.min(1, value(rays, rayStrength) * rayFade)),
            new Vector4f(sunView.x, sunView.y, sunView.z, value(sunlight, sunStrength) * dayFade),
            new Vector4f(value(shadows, shadowStrength) * dayFade, reversed ? 1 : 0, glRange ? 1 : 0, 0),
            rgb(hazeColor.get()),
            rgb(rayColor.get()),
            new Vector4f(u, v, 0, 0)
        );
    }

    private static float ndcZ(Matrix4f projection, float viewZ) {
        Vector4f p = projection.transform(new Vector4f(0, 0, viewZ, 1));
        return p.z / p.w;
    }

    private static float value(Setting<Boolean> enabled, Setting<Double> strength) {
        return enabled.get() ? strength.get().floatValue() : 0;
    }

    private static Vector4f rgb(SettingColor c) {
        return new Vector4f(c.r / 255f, c.g / 255f, c.b / 255f, 1);
    }

    private void resizeCopy(int width, int height) {
        if (copy != null && copy.getWidth(0) == width && copy.getHeight(0) == height) return;

        closeCopy();
        var device = RenderSystem.getDevice();
        copy = device.createTextureView(device.createTexture("Monty Mod - Atmosphere", 15, GpuFormat.RGBA8_UNORM, width, height, 1, 1));
    }

    private void closeCopy() {
        if (copy == null) return;

        GpuTexture texture = copy.texture();
        copy.close();
        texture.close();
        copy = null;
    }

    private record Data(Matrix4f projection, Matrix4f inverse, Vector4f scene, Vector4f sun, Vector4f misc,
                        Vector4f hazeColor, Vector4f rayColor, Vector4f sunScreen) implements DynamicGpuDataStorage.DynamicGpuData {
        @Override
        public void write(ByteBuffer buffer) {
            Std140Builder builder = Std140Builder.intoBuffer(buffer).putMat4f(projection).putMat4f(inverse);

            for (Vector4f v : new Vector4f[] { scene, sun, misc, hazeColor, rayColor, sunScreen }) {
                builder.putVec4(v.x, v.y, v.z, v.w);
            }
        }
    }
}
