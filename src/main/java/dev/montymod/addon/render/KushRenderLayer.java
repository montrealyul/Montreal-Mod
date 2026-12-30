package dev.montymod.addon.render;

import dev.montymod.addon.modules.Kush;
import meteordevelopment.meteorclient.systems.modules.Modules;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

public class KushRenderLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final double SIDE_OFFSET = 1.0 / 6.0;
    private static final double MOUTH_Y = -1.0 / 16.0;
    private static final double FACE_Z = -4.0 / 16.0 - 0.01;

    public KushRenderLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack matrices, SubmitNodeCollector collector, int light, AvatarRenderState state, float limbAngle, float limbDistance) {
        Kush module = Modules.get() == null ? null : Modules.get().get(Kush.class);
        if (module == null || !module.isActive() || !module.shouldRender(state)) return;

        matrices.pushPose();
        getParentModel().head.translateAndRotate(matrices);
        matrices.translate(SIDE_OFFSET, MOUTH_Y, FACE_Z - FatJointModel.axialHalfLength() * Kush.MODEL_SCALE);
        collector.submitCustomGeometry(
            matrices,
            RenderTypes.entityCutout(Kush.JOINT_TEXTURE),
            (pose, vertices) -> FatJointModel.renderAttached(pose, vertices, light, OverlayTexture.NO_OVERLAY, Kush.MODEL_SCALE)
        );
        matrices.popPose();
    }
}
