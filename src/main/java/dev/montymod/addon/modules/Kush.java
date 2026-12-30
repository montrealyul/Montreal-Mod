package dev.montymod.addon.modules;

import dev.montymod.addon.MontyModAddon;
import dev.montymod.addon.render.FatJointModel;
import dev.montymod.addon.render.MontyPipelines;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.MeshBuilder;
import meteordevelopment.meteorclient.renderer.MeshRenderer;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public class Kush extends Module {
    public static final Identifier JOINT_TEXTURE = Identifier.fromNamespaceAndPath("monty-mod", "textures/joint.png");
    private static final Vec3 WORLD_UP = new Vec3(0, 1, 0);
    public static final double MODEL_SCALE = 8.0;
    private static final double MOUTH_DROP = 0.14;
    private static final double FIRST_PERSON_FORWARD_OFFSET = MODEL_SCALE * FatJointModel.axialHalfLength() + 0.12;

    private final Setting<Boolean> firstPerson = settings.getDefaultGroup().add(new BoolSetting.Builder()
        .name("first-person")
        .description("Show the textured model in front of the camera in first person.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> thirdPerson = settings.getDefaultGroup().add(new BoolSetting.Builder()
        .name("third-person")
        .description("Render the textured model at your mouth in third person.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> otherPlayers = settings.getDefaultGroup().add(new BoolSetting.Builder()
        .name("other-players")
        .description("Render the textured model at other visible players' mouths.")
        .defaultValue(false)
        .build()
    );

    private MeshBuilder modelMesh;

    public Kush() {
        super(MontyModAddon.CATEGORY, "kush", "Renders the licensed Fat Joint model at the player's mouth.");
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || mc.level == null) return;

        boolean inFirstPerson = mc.options.getCameraType().isFirstPerson();
        boolean renderFirstPerson = inFirstPerson && firstPerson.get();
        if (!renderFirstPerson) return;
        if (modelMesh == null) modelMesh = new MeshBuilder(MontyPipelines.JOINT);

        modelMesh.begin();
        appendFirstPersonModel(event);

        AbstractTexture texture = mc.getTextureManager().getTexture(JOINT_TEXTURE);
        MeshRenderer.begin()
            .attachments(mc.gameRenderer.mainRenderTarget())
            .pipeline(MontyPipelines.JOINT)
            .mesh(modelMesh, event.matrices)
            .sampler("JointTexture", texture.getTextureView(), texture.getSampler())
            .end();
    }

    public boolean shouldRender(AvatarRenderState state) {
        if (mc.player == null || state.isInvisible) return false;
        if (state.id == mc.player.getId()) return !mc.options.getCameraType().isFirstPerson() && thirdPerson.get();
        return otherPlayers.get();
    }

    private void appendFirstPersonModel(Render3DEvent event) {
        Camera camera = mc.gameRenderer.mainCamera();
        Vec3 forward = Vec3.directionFromRotation(camera.xRot(), camera.yRot()).normalize();
        Vec3[] basis = basis(forward, camera.yRot());
        Vec3 origin = camera.position()
            .add(0, -MOUTH_DROP, 0)
            .add(forward.scale(FIRST_PERSON_FORWARD_OFFSET));
        FatJointModel.appendTo(modelMesh, origin, basis[0], basis[1], forward, MODEL_SCALE);
    }

    private static Vec3[] basis(Vec3 forward, float yaw) {
        Vec3 horizontal = new Vec3(forward.x, 0, forward.z);
        if (horizontal.lengthSqr() < 1.0e-6) horizontal = Vec3.directionFromRotation(0, yaw);
        Vec3 right = WORLD_UP.cross(horizontal).normalize();
        Vec3 up = forward.cross(right).normalize();
        return new Vec3[] { right, up };
    }

}
