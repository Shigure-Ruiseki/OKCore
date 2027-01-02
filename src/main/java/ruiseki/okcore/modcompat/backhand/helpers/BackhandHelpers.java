package ruiseki.okcore.modcompat.backhand.helpers;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import ruiseki.okcore.modcompat.backhand.BackHandModCompat;
import xonin.backhand.api.core.BackhandUtils;

public class BackhandHelpers {

    private BackhandHelpers() {}

    public static boolean isAvailable() {
        return BackHandModCompat.canBeUsed;
    }

    public static void setOffhandItem(EntityPlayer player, @Nullable ItemStack stack) {
        if (!isAvailable()) return;

        BackhandUtils.setPlayerOffhandItem(player, stack);
    }

    @Nullable
    public static ItemStack getOffhandItem(EntityPlayer player) {
        if (!isAvailable()) return null;

        return BackhandUtils.getOffhandItem(player);
    }

    public static boolean isUsingOffhand(EntityPlayer player) {
        if (!isAvailable()) return false;

        return BackhandUtils.isUsingOffhand(player);
    }

    public static int getOffhandSlot(EntityPlayer player) {
        if (!isAvailable()) return -1;

        return BackhandUtils.getOffhandSlot(player);
    }

    public static int swapToOffhand(EntityPlayer player) {
        if (!isAvailable()) return -1;

        return BackhandUtils.swapToOffhand(player);
    }

    public static void swapBack(EntityPlayer player, int heldItemTemp) {
        if (!isAvailable() || heldItemTemp < 0) return;

        BackhandUtils.swapBack(player, heldItemTemp);
    }
}
