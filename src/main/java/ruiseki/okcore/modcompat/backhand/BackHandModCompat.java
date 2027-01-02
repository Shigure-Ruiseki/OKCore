package ruiseki.okcore.modcompat.backhand;

import ruiseki.okcore.OKCore;
import ruiseki.okcore.enums.Mods;
import ruiseki.okcore.helper.MinecraftHelpers;
import ruiseki.okcore.modcompat.IModCompat;
import ruiseki.okcore.modcompat.backhand.event.BackhandEventHandler;

public class BackHandModCompat implements IModCompat {

    /**
     * If the modcompat can be used.
     */
    public static boolean canBeUsed = false;

    @Override
    public String getModID() {
        return Mods.Backhand.getID();
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public String getComment() {
        return "Integration with Backhand";
    }

    @Override
    public void onInit(Step initStep) {
        if (initStep == Step.PREINIT) {
            canBeUsed = OKCore._instance.getModCompatLoader()
                .shouldLoadModCompat(this);

            if (canBeUsed && MinecraftHelpers.isClientSide()) {
                BackhandEventHandler.register();
            }
        }
    }
}
