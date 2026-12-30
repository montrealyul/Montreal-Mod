package dev.montymod.addon.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import meteordevelopment.meteorclient.renderer.MeteorRenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets our pipelines be compiled along with Meteor's on every resource reload. */
@Mixin(value = MeteorRenderPipelines.class, remap = false)
public interface MeteorRenderPipelinesAccessor {
    @Invoker("add")
    static RenderPipeline montymod$add(RenderPipeline pipeline) {
        throw new AssertionError();
    }
}
