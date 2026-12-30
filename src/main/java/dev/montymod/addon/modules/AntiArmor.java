package dev.montymod.addon.modules;

import dev.montymod.addon.MontyModAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;

public class AntiArmor extends Module {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
        EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };

    private boolean warnedFull;

    public AntiArmor() {
        super(MontyModAddon.CATEGORY, "anti-armor", "Prevents equipping armor or Elytra and moves worn items into available inventory slots.");
    }

    @Override
    public void onActivate() {
        warnedFull = false;
        unequip();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        unequip();
    }

    private void unequip() {
        if (mc.player == null) return;

        for (int i = 0; i < ARMOR_SLOTS.length; i++) {
            if (mc.player.getItemBySlot(ARMOR_SLOTS[i]).isEmpty()) continue;

            FindItemResult empty = InvUtils.find(ItemStack::isEmpty, 0, 35);
            if (!empty.found() && mc.player.getOffhandItem().isEmpty()) {
                empty = new FindItemResult(40, 0);
            }
            if (!empty.found()) {
                if (!warnedFull) {
                    warning("Inventory full; equipped armor stays in place until an inventory slot is free.");
                    warnedFull = true;
                }
                continue;
            }

            InvUtils.move().fromArmor(i).to(empty.slot());
            warnedFull = false;
        }
    }

    public static boolean blocksArmorClick(int slotId, int button, ContainerInput input, Player player) {
        if (player == null || slotId < 0 || slotId >= player.containerMenu.slots.size()) return false;

        boolean armorSlot = player.containerMenu instanceof InventoryMenu
            && slotId >= InventoryMenu.ARMOR_SLOT_START
            && slotId < InventoryMenu.ARMOR_SLOT_END;
        ItemStack incoming = switch (input) {
            case PICKUP, QUICK_CRAFT -> player.containerMenu.getCarried();
            case SWAP -> swapStack(button, player);
            case QUICK_MOVE -> player.containerMenu.getSlot(slotId).getItem();
            default -> ItemStack.EMPTY;
        };
        if (!isArmor(incoming, player)) return false;

        if (armorSlot) return input == ContainerInput.PICKUP
            || input == ContainerInput.QUICK_CRAFT
            || input == ContainerInput.SWAP;

        if (input == ContainerInput.QUICK_MOVE && player.containerMenu instanceof InventoryMenu) {
            EquipmentSlot slot = player.getEquipmentSlotForItem(incoming);
            return slot != null && slot.isArmor() && player.getItemBySlot(slot).isEmpty();
        }
        return false;
    }

    private static ItemStack swapStack(int button, Player player) {
        if (button == net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND) return player.getOffhandItem();
        return button >= 0 && button < 9 ? player.getInventory().getItem(button) : ItemStack.EMPTY;
    }

    private static boolean isArmor(ItemStack stack, Player player) {
        if (stack.isEmpty()) return false;
        EquipmentSlot slot = player.getEquipmentSlotForItem(stack);
        return slot != null && slot.isArmor();
    }

    public static boolean blocksArmorUse(Player player, InteractionHand hand) {
        return player != null && isArmor(player.getItemInHand(hand), player);
    }
}
