package ruiseki.okcore.event.input;

import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.client.event.GuiScreenEvent;

import cpw.mods.fml.common.eventhandler.Cancelable;

public class MouseInputEvent extends GuiScreenEvent {

    public MouseInputEvent(GuiScreen gui) {
        super(gui);
    }

    /**
     * This event fires when mouse input is detected by a GuiScreen.
     * Cancel this event to bypass {@link GuiScreen#handleMouseInput()}.
     */
    @Cancelable
    public static class Pre extends MouseInputEvent {

        public Pre(GuiScreen gui) {
            super(gui);
        }
    }

    /**
     * This event fires during the input handling chain (between Pre and Post).
     * Ideal for custom container element handlers (e.g., IContainerEventHandler)
     * to intercept mouse events before fallback post-processing.
     */
    @Cancelable
    @SuppressWarnings("JavaLangClash") // Process is the established event subtype name.
    public static class Process extends MouseInputEvent {

        public Process(GuiScreen gui) {
            super(gui);
        }
    }

    /**
     * This event fires after {@link GuiScreen#handleMouseInput()} provided that the active
     * screen has not been changed as a result of {@link GuiScreen#handleMouseInput()} and
     * the mouse handled flag has not been set via {@link IGuiInputHandle#setMouseHandled(boolean)}.
     * Cancel this event when you successfully use the mouse input to prevent other handlers from using the same input.
     */
    @Cancelable
    public static class Post extends MouseInputEvent {

        public Post(GuiScreen gui) {
            super(gui);
        }
    }
}
