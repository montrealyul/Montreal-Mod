package dev.montymod.addon.modules;

import dev.montymod.addon.MontyModAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class NoTotem extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final Setting<Boolean> dropIfFull = sgGeneral.add(new BoolSetting.Builder()
        .name("drop-if-inventory-full")
        .description("Drop an offhand totem if there is no inventory slot to return it to.")
        .defaultValue(true)
        .build()
    );
    private boolean warnedFull;

    public NoTotem() {
        super(MontyModAddon.CATEGORY, "no-totem", "Prevents Totems of Undying from being equipped in the offhand.");
    }

    @Override
    public void onActivate() {
        warnedFull = false;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || !mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) return;

        FindItemResult empty = InvUtils.find(ItemStack::isEmpty, 0, 35);
        if (empty.found()) {
            InvUtils.move().fromOffhand().to(empty.slot());
            warnedFull = false;
        } else if (dropIfFull.get()) {
            InvUtils.drop().slotOffhand();
            if (!warnedFull) warning("Dropped the offhand totem because your inventory is full.");
            warnedFull = true;
        } else if (!warnedFull) {
            warning("Could not return the offhand totem because your inventory is full.");
            warnedFull = true;
        }
    }

    public static boolean blocksOffhandTotem(int slotId, int button, ContainerInput input, Player player) {
        if (player == null) return false;
        if (slotId == InventoryMenu.SHIELD_SLOT && player.containerMenu.getCarried().is(Items.TOTEM_OF_UNDYING)) return true;
        if (input != ContainerInput.SWAP) return false;
        if (button == net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND) {
            return slotId >= 0 && slotId < player.containerMenu.slots.size()
                && player.containerMenu.getSlot(slotId).getItem().is(Items.TOTEM_OF_UNDYING);
        }
        return false;
    }

    public static boolean blocksOffhandUse(Player player, net.minecraft.world.InteractionHand hand) {
        return player != null && hand == net.minecraft.world.InteractionHand.OFF_HAND
            && player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
    }
}
