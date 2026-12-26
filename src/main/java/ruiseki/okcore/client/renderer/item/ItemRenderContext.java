
package ruiseki.okcore.client.renderer.item;

import ruiseki.okcore.enums.DisplayPosition;

public final class ItemRenderContext {

    public static final ItemRenderContext INSTANCE = new ItemRenderContext();

    private IItemRendererExtended renderer;
    private DisplayPosition position;

    private ItemRenderContext() {}

    public void set(IItemRendererExtended renderer, DisplayPosition position) {
        this.renderer = renderer;
        this.position = position;
    }

    public void reset() {
        this.renderer = null;
        this.position = null;
    }

    public IItemRendererExtended getRenderer() {
        return renderer;
    }

    public DisplayPosition getPosition() {
        return position;
    }

    public boolean isActive() {
        return renderer != null && position != null;
    }

    public State push(IItemRendererExtended renderer, DisplayPosition position) {
        State previous = new State(this.renderer, this.position);
        set(renderer, position);
        return previous;
    }

    public void restore(State state) {
        this.renderer = state.renderer;
        this.position = state.position;
    }

    public static final class State {

        private final IItemRendererExtended renderer;
        private final DisplayPosition position;

        private State(IItemRendererExtended renderer, DisplayPosition position) {
            this.renderer = renderer;
            this.position = position;
        }
    }
}
