package dev.montymod.addon.modules;

import dev.montymod.addon.MontyModAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;

import java.util.List;

public class Footsteps extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<List<Block>> blocks = sgGeneral.add(new BlockListSetting.Builder()
        .name("blocks")
        .description("Blocks to use. Leave empty to use any block in your hotbar.")
        .build()
    );

    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay")
        .description("Ticks between placements.")
        .defaultValue(3)
        .range(1, 20)
        .sliderRange(1, 20)
        .build()
    );

    private final Setting<Boolean> airPlace = sgGeneral.add(new BoolSetting.Builder()
        .name("air-place")
        .description("Place blocks with no neighbouring block to click.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> rotate = sgGeneral.add(new BoolSetting.Builder()
        .name("rotate")
        .description("Face the block while placing it.")
        .defaultValue(true)
        .build()
    );

    private BlockPos standing, trailing;
    private int cooldown;

    public Footsteps() {
        super(MontyModAddon.CATEGORY, "footsteps", "Leaves a trail of blocks as you walk or fly. Originally from Frogware by Spoop");
    }

    @Override
    public void onActivate() {
        standing = null;
        trailing = null;
        cooldown = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.level == null) return;
        if (cooldown > 0) cooldown--;

        FindItemResult item = InvUtils.findInHotbar(stack -> stack.getItem() instanceof BlockItem blockItem
            && (blocks.get().isEmpty() || blocks.get().contains(blockItem.getBlock())));

        if (!item.found()) {
            standing = null;
            trailing = null;
            return;
        }

        BlockPos here = mc.player.blockPosition();
        if (standing == null) {
            standing = here;
            return;
        }
        if (here.equals(standing)) return;

        // Fill the position from two steps back, so we never place inside ourselves
        BlockPos target = trailing;
        trailing = standing;
        standing = here;

        if (target == null || cooldown > 0) return;
        if (!airPlace.get() && BlockUtils.getPlaceSide(target) == null) return;

        if (BlockUtils.place(target, item, rotate.get(), 0)) cooldown = delay.get();
    }
}
