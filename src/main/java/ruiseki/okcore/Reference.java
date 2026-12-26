package ruiseki.okcore;

public class Reference {

    public static final String MOD_ID = Tags.MOD_ID;
    public static final String MOD_NAME = Tags.MOD_NAME;
    public static final String MOD_VERSION = Tags.VERSION;
    public static final String MOD_MC_VERSION = Tags.MC_VERSION;
    public static final String MOD_DEPENDENCIES = "required-after:gtnhlib@[0.11.58,);" + "required-after:chunkapi;"
        + "after:modularui2@[2.3.94-1.7.10,);"
        + "after:Baubles|Expanded;"
        + "after:Baubles;"
        + "after:backhand;"
        + "after:controlling@[2.1.0,);"
        + "after:NotEnoughItems;"
        + "after:Waila;"
        + "after:Botania;"
        + "after:TConstruct;"
        + "after:EnderIO;"
        + "after:ThermalFoundation;"
        + "after:MinefactoryReloaded;"
        + "after:Mekanism;"
        + "after:BigReactors;"
        + "after:ActuallyAdditions;"
        + "after:DraconicEvolution;";

    // Mod ID's
    public static final String MOD_VANILLA = "Minecraft";
    public static final String MOD_VERSION_CHECKER = "VersionChecker";

    public static final String VERSION_URL = "https://raw.githubusercontent.com/Shigure-Ruiseki/OKCore/master/version/version.json";
    public static final String PROXY_COMMON = Tags.MOD_GROUP + ".proxy.CommonProxy";
    public static final String PROXY_CLIENT = Tags.MOD_GROUP + ".proxy.ClientProxy";
    public static final String GUI_FACTORY = Tags.MOD_GROUP + ".GuiConfigOverview$ExtendedConfigGuiFactory";

    public static final String PREFIX_MOD = MOD_ID + ":";
    public static final String PREFIX_GUI = PREFIX_MOD + "textures/gui/";
    public static final String PREFIX_BLOCK = PREFIX_MOD + "textures/blocks/";
    public static final String PREFIX_ITEM = PREFIX_MOD + "textures/items/";
    public static final String TEXTURE_PATH_PARTICLES = "textures/particles/";
    public static final String PREFIX_MODEL = PREFIX_MOD + "models/";
    public static final String GUI_NEI_BLANK = PREFIX_GUI + "nei/neiBlank.png";
    public static final String GUI_SLOT = PREFIX_GUI + "nei/slot.png";
}
