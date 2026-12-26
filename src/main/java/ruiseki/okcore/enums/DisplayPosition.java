package ruiseki.okcore.enums;

import java.util.Locale;

import net.minecraftforge.client.IItemRenderer;

import org.jetbrains.annotations.Nullable;

import ruiseki.okcore.datastructure.StringRepresentable;

public enum DisplayPosition implements StringRepresentable {

    NONE,
    THIRD_PERSON_LEFT_HAND,
    THIRD_PERSON_RIGHT_HAND,
    FIRST_PERSON_LEFT_HAND,
    FIRST_PERSON_RIGHT_HAND,
    HEAD,
    GUI,
    GROUND,
    FIXED;

    public static DisplayPosition fromRenderType(IItemRenderer.ItemRenderType type) {
        if (type == null) {
            return DisplayPosition.NONE;
        }

        return switch (type) {
            case ENTITY -> DisplayPosition.GROUND;
            case EQUIPPED -> DisplayPosition.THIRD_PERSON_RIGHT_HAND;
            case EQUIPPED_FIRST_PERSON -> DisplayPosition.FIRST_PERSON_RIGHT_HAND;
            case INVENTORY -> DisplayPosition.GUI;
            case FIRST_PERSON_MAP -> DisplayPosition.FIRST_PERSON_RIGHT_HAND;
        };
    }

    @Nullable
    public static IItemRenderer.ItemRenderType toRenderType(DisplayPosition position) {
        return switch (position) {
            case GROUND -> IItemRenderer.ItemRenderType.ENTITY;
            case THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> IItemRenderer.ItemRenderType.EQUIPPED;
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND -> IItemRenderer.ItemRenderType.EQUIPPED_FIRST_PERSON;
            case GUI -> IItemRenderer.ItemRenderType.INVENTORY;
            default -> null;
        };
    }

    @Override
    public String getSerializedName() {
        return this.name()
            .toLowerCase(Locale.ROOT);
    }
}
