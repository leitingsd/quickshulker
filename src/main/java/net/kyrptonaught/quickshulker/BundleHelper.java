package net.kyrptonaught.quickshulker;

import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.kyrptonaught.quickshulker.api.QuickOpenableRegistry;
import net.kyrptonaught.quickshulker.api.QuickShulkerData;
import net.kyrptonaught.quickshulker.api.Util;
import net.kyrptonaught.shulkerutils.ShulkerUtils;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.MerchantScreenHandler;
import net.minecraft.screen.CrafterScreenHandler;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.screen.StonecutterScreenHandler;
import net.minecraft.screen.GrindstoneScreenHandler;
import net.minecraft.screen.SmithingScreenHandler;
import net.minecraft.screen.CartographyTableScreenHandler;
import net.minecraft.screen.LoomScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.ClickType;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public class BundleHelper {
    public static boolean shouldAttemptBundle(PlayerEntity player, ClickType clickType, ItemStack hostStack, ItemStack insertStack, boolean enabledInConfig) {
        return (enabledInConfig && clickType == ClickType.RIGHT && Util.isOpenableItem(hostStack) && isAcceptedInsertItem(insertStack) && Util.getQuickItemInventory(player, hostStack) != null);
    }

    public static boolean shouldAttemptUnBundle(PlayerEntity player, ClickType clickType, ItemStack hostStack, ItemStack insertStack, boolean enabledInConfig) {
        return (enabledInConfig && clickType == ClickType.RIGHT && hostStack.getCount() == 1 && insertStack.isEmpty() && Util.getQuickItemInventory(player, hostStack) != null);
    }

    private static boolean isAcceptedInsertItem(ItemStack insertStack) {
        return !insertStack.isEmpty() && !ShulkerUtils.isShulkerItem(insertStack);
    }

    public static void bundleItemIntoStack(PlayerEntity player, ItemStack hostStack, ItemStack insertStack, CallbackInfoReturnable<Boolean> cir) {
        // 默认来源为玩家背包
        bundleItemIntoStack(player, hostStack, insertStack, player.getInventory(), cir);
    }

    public static void bundleItemIntoStack(PlayerEntity player, ItemStack hostStack, ItemStack insertStack, Inventory sourceInventory, CallbackInfoReturnable<Boolean> cir) {
        if (bundleItem(player, hostStack, insertStack, sourceInventory) != null && cir != null) {
            cir.setReturnValue(true);
        }
    }

    public static void unbundleStackIntoSlot(PlayerEntity player, ItemStack hostStack, Slot unbundleSlot, CallbackInfoReturnable<Boolean> cir) {
        ItemStack output = unbundleItem(player, hostStack);
        if (output != null) {
            unbundleSlot.setStack(output);
            cir.setReturnValue(true);
        }
    }

    public static ItemStack unbundleItem(PlayerEntity player, ItemStack hostStack) {
        Inventory inv = Util.getQuickItemInventory(player, hostStack);
        for (int i = inv.size() - 1; i >= 0; i--) {
            if (!inv.getStack(i).isEmpty()) {
                ItemStack output = inv.removeStack(i);
                inv.onClose(player);
                return output;
            }
        }
        return null;
    }

    private static ItemStack bundleItem(PlayerEntity player, ItemStack hostStack, ItemStack insertStack, Inventory sourceInventory) {
    Inventory playerInv = player.getInventory();
    boolean restrictedScreen = player.currentScreenHandler instanceof CraftingScreenHandler
            || player.currentScreenHandler instanceof PlayerScreenHandler
            || player.currentScreenHandler instanceof MerchantScreenHandler
            || player.currentScreenHandler instanceof CrafterScreenHandler
            || player.currentScreenHandler instanceof AnvilScreenHandler
            || player.currentScreenHandler instanceof StonecutterScreenHandler
            || player.currentScreenHandler instanceof GrindstoneScreenHandler
            || player.currentScreenHandler instanceof SmithingScreenHandler
            || player.currentScreenHandler instanceof CartographyTableScreenHandler
            || player.currentScreenHandler instanceof LoomScreenHandler;
    boolean fromPlayerInventory = sourceInventory == playerInv;

    if (restrictedScreen && !fromPlayerInventory) {
        return null;
    }

    Inventory bundlingInv = Util.getQuickItemInventory(player, hostStack);
    QuickShulkerData qsdata = QuickOpenableRegistry.getQuickie(hostStack.getItem());
    if (bundlingInv != null && qsdata.canBundleInsertItem(player, bundlingInv, hostStack, insertStack)) {
        try (Transaction transaction = Transaction.openOuter()) {
            long amount = InventoryStorage.of(bundlingInv, null)
                    .insert(ItemVariant.of(insertStack), insertStack.getCount(), transaction);
            if (amount == 0) return null;
            transaction.commit();
            insertStack.decrement((int) amount);
            if (player.currentScreenHandler instanceof CraftingScreenHandler
                    || player.currentScreenHandler instanceof PlayerScreenHandler
                    || player.currentScreenHandler instanceof MerchantScreenHandler
                    || player.currentScreenHandler instanceof CrafterScreenHandler
                    || player.currentScreenHandler instanceof AnvilScreenHandler
                    || player.currentScreenHandler instanceof StonecutterScreenHandler
                    || player.currentScreenHandler instanceof GrindstoneScreenHandler
                    || player.currentScreenHandler instanceof SmithingScreenHandler
                    || player.currentScreenHandler instanceof CartographyTableScreenHandler
                    || player.currentScreenHandler instanceof LoomScreenHandler
                    ) {
                    player.currentScreenHandler.onContentChanged(null);
                };
            bundlingInv.onClose(player);
            return insertStack;
        }
    }
    return null;
}
    public static boolean isSlotLegalForUnbundle(ItemStack hostStack, Slot targetSlot) {
        Inventory inv = targetSlot.inventory;

        if (!targetSlot.canInsert(hostStack)) return false;

        if (inv instanceof CraftingScreenHandler
                || inv instanceof PlayerScreenHandler
                || inv instanceof MerchantScreenHandler
                || inv instanceof CrafterScreenHandler
                || inv instanceof AnvilScreenHandler
                || inv instanceof StonecutterScreenHandler
                || inv instanceof GrindstoneScreenHandler
                || inv instanceof SmithingScreenHandler
                || inv instanceof CartographyTableScreenHandler
                || inv instanceof LoomScreenHandler
        ) {
            return false;
        }
        return true;
    }

}

