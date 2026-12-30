package dev.montymod.addon.render;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import dev.montymod.addon.mixin.MeteorRenderPipelinesAccessor;
import meteordevelopment.meteorclient.renderer.MeteorVertexFormats;
import net.minecraft.resources.Identifier;

public final class MontyPipelines {
    private static final VertexFormat POS_TEX_COLOR = VertexFormat.builder(0)
        .addAttribute("Position", GpuFormat.RGB32_FLOAT)
        .addAttribute("Texture", GpuFormat.RG32_FLOAT)
        .addAttribute("Color", GpuFormat.RGBA8_UNORM)
        .build();

    public static final RenderPipeline TRAIL = world("rainbow_trail");
    public static final RenderPipeline BOOM = world("rainboom");
    public static final RenderPipeline JOINT = joint();

    public static final RenderPipeline COPY = fullscreen("copy", BindGroupLayout.builder()
        .withUniform("u_Color", UniformType.COMBINED_IMAGE_SAMPLER)
        .build());

    public static final RenderPipeline ATMOSPHERE = fullscreen("atmosphere", BindGroupLayout.builder()
        .withUniform("u_Color", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("u_Depth", UniformType.COMBINED_IMAGE_SAMPLER)
        .withUniform("AtmosData", UniformType.UNIFORM_BUFFER)
        .build());

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("monty-mod", path);
    }

    private static RenderPipeline world(String name) {
        return MeteorRenderPipelinesAccessor.montymod$add(RenderPipeline.builder()
            .withBindGroupLayout(BindGroupLayout.builder().withUniform("MeshData", UniformType.UNIFORM_BUFFER).build())
            .withLocation(id("pipeline/" + name))
            .withVertexBinding(0, POS_TEX_COLOR).withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withVertexShader(id("shaders/world.vsh"))
            .withFragmentShader(id("shaders/" + name + ".fsh"))
            .withDepthStencilState(new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .build());
    }

    private static RenderPipeline fullscreen(String name, BindGroupLayout layout) {
        return MeteorRenderPipelinesAccessor.montymod$add(RenderPipeline.builder()
            .withBindGroupLayout(layout)
            .withLocation(id("pipeline/" + name))
            .withVertexBinding(0, MeteorVertexFormats.POS2).withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withVertexShader(id("shaders/fullscreen.vsh"))
            .withFragmentShader(id("shaders/" + name + ".fsh"))
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .build());
    }

    private static RenderPipeline joint() {
        BindGroupLayout layout = BindGroupLayout.builder()
            .withUniform("MeshData", UniformType.UNIFORM_BUFFER)
            .withUniform("JointTexture", UniformType.COMBINED_IMAGE_SAMPLER)
            .build();

        return MeteorRenderPipelinesAccessor.montymod$add(RenderPipeline.builder()
            .withBindGroupLayout(layout)
            .withLocation(id("pipeline/joint"))
            .withVertexBinding(0, POS_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withVertexShader(id("shaders/world.vsh"))
            .withFragmentShader(id("shaders/joint.fsh"))
            .withDepthStencilState(new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .build());
    }

    /** Loads this class, which registers the pipelines. */
    public static void init() {
    }
}
