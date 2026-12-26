package ruiseki.okcore.mixins;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhmixins.builders.ITargetMod;
import com.gtnewhorizon.gtnhmixins.builders.TargetModBuilder;

import ruiseki.okcore.enums.Mods;

public enum TargetMods implements ITargetMod {

    JFMUY(Mods.JFMUY),
    Baubles(Mods.Baubles),
    BaublesExpanded(Mods.BaublesExpanded),
    BogoSorter(Mods.BogoSorter),
    Backhand("xonin.backhand.coremod.BackhandLoadingPlugin", Mods.Backhand),
    StructureLib(Mods.StructureLib),
    EtFuturum(Mods.EtFuturum),
    TConstruct(Mods.TConstruct),
    LogisticsPipes(Mods.LogisticsPipes),
    Thaumcraft(Mods.Thaumcraft),
    FindIt(Mods.FindIt),
    MUI2("com.cleanroommc.modularui.core.ModularUICore", Mods.MUI2),
    NotEnoughItems(Mods.NotEnoughItems);

    private final TargetModBuilder builder;

    TargetMods(@NotNull Mods libMod) {
        this.builder = new TargetModBuilder().setModId(libMod.modid);
    }

    TargetMods(String coreModClass, @NotNull Mods libMod) {
        this.builder = new TargetModBuilder().setCoreModClass(coreModClass)
            .setModId(libMod.modid);
    }

    @NotNull
    @Override
    public TargetModBuilder getBuilder() {
        return builder;
    }
}
