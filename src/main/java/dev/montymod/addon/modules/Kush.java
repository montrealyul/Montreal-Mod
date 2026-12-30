package dev.montymod.addon.modules;

import dev.montymod.addon.MontyModAddon;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class Kush extends Module {
    private static final float HEAD_HEIGHT = 1.5f;
    private static final double MOUTH_FORWARD_OFFSET = 0.1;
    private static final double JOINT_LENGTH = 0.32;
    private static final double JOINT_DROP = 0.035;
    private static final double JOINT_RADIUS = 0.035;

    private final Setting<Boolean> firstPerson = settings.getDefaultGroup().add(new BoolSetting.Builder()
        .name("first-person")
        .description("Show the joint in front of the camera in first person.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> thirdPerson = settings.getDefaultGroup().add(new BoolSetting.Builder()
        .name("third-person")
        .description("Render the joint attached to your head in third person.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> otherPlayers = settings.getDefaultGroup().add(new BoolSetting.Builder()
        .name("other-players")
        .description("Render the joint on other visible players.")
        .defaultValue(false)
        .build()
    );

    private static final Color PAPER = new Color(166, 119, 72);
    private static final Color TIP = new Color(86, 164, 73);
    private static final Vec3 WORLD_UP = new Vec3(0, 1, 0);

    public Kush() {
        super(MontyModAddon.CATEGORY, "kush", "Renders a small joint attached to the player's head.");
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || mc.level == null) return;

        boolean inFirstPerson = mc.options.getCameraType().isFirstPerson();
        if (inFirstPerson && firstPerson.get()) {
            Camera camera = mc.gameRenderer.mainCamera();
            Vec3 forward = Vec3.directionFromRotation(camera.xRot(), camera.yRot()).normalize();
            Vec3 side = forward.cross(WORLD_UP).normalize().scale(0.018);
            Vec3 up = WORLD_UP.scale(0.018);
            Vec3 start = camera.position().add(forward.scale(0.34)).add(0, -0.035, 0);
            Vec3 end = start.add(forward.scale(0.52)).add(0, -0.06, 0);
            drawTube(event, start, end, side, up);
        }

        for (Player player : mc.level.players()) {
            if (player.isInvisible()) continue;

            if (player == mc.player) {
                if (inFirstPerson || !thirdPerson.get()) continue;
            } else if (!otherPlayers.get()) {
                continue;
            }

            drawPlayerJoint(event, player);
        }
    }

    private static void drawPlayerJoint(Render3DEvent event, Player player) {
        Vec3 forward = player.getViewVector(event.tickDelta).normalize();
        Vec3 horizontalForward = new Vec3(forward.x, 0, forward.z);
        if (horizontalForward.lengthSqr() < 1.0e-6) {
            horizontalForward = Vec3.directionFromRotation(0, player.getYRot()).normalize();
        }

        Vec3 sideDirection = horizontalForward.cross(WORLD_UP).normalize();
        Vec3 upDirection = sideDirection.cross(forward).normalize();
        Vec3 side = sideDirection.scale(JOINT_RADIUS);
        Vec3 up = upDirection.scale(JOINT_RADIUS);
        Vec3 head = new Vec3(
            Mth.lerp(event.tickDelta, player.xOld, player.getX()),
            Mth.lerp(event.tickDelta, player.yOld, player.getY()) + HEAD_HEIGHT - (player.isCrouching() ? 0.12 : 0),
            Mth.lerp(event.tickDelta, player.zOld, player.getZ())
        );
        Vec3 start = head.add(forward.scale(MOUTH_FORWARD_OFFSET));
        Vec3 end = start.add(forward.scale(JOINT_LENGTH)).add(0, -JOINT_DROP, 0);

        drawTube(event, start, end, side, up);
    }

    private static void drawTube(Render3DEvent event, Vec3 start, Vec3 end, Vec3 side, Vec3 up) {
        Vec3[] from = {
            start.add(side).add(up), start.subtract(side).add(up),
            start.subtract(side).subtract(up), start.add(side).subtract(up)
        };
        Vec3[] to = {
            end.add(side).add(up), end.subtract(side).add(up),
            end.subtract(side).subtract(up), end.add(side).subtract(up)
        };

        for (int i = 0; i < 4; i++) {
            line(event, from[i], to[i], PAPER);
            line(event, from[i], from[(i + 1) % 4], PAPER);
            line(event, to[i], to[(i + 1) % 4], PAPER);
        }
        line(event, to[0], to[2], TIP);
        line(event, to[1], to[3], TIP);
    }

    private static void line(Render3DEvent event, Vec3 from, Vec3 to, Color color) {
        event.renderer.line(
            from.x - event.offsetX, from.y - event.offsetY, from.z - event.offsetZ,
            to.x - event.offsetX, to.y - event.offsetY, to.z - event.offsetZ,
            color
        );
    }
}
