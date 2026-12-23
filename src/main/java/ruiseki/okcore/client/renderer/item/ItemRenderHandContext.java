package ruiseki.okcore.client.renderer.item;

import ruiseki.okcore.enums.EnumHand;

public class ItemRenderHandContext {

    public static final ItemRenderHandContext INSTANCE = new ItemRenderHandContext();

    protected IItemRendererWithHand renderer = null;
    protected EnumHand hand = null;

    private ItemRenderHandContext() {}

    public void set(IItemRendererWithHand renderer, EnumHand hand) {
        this.renderer = renderer;
        this.hand = hand;
    }

    public void reset() {
        this.renderer = null;
        this.hand = null;
    }

    public IItemRendererWithHand getRenderer() {
        return renderer;
    }

    public EnumHand getHand() {
        return hand;
    }
}
