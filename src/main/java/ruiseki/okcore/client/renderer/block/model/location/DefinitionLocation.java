package ruiseki.okcore.client.renderer.block.model.location;

import java.util.Objects;

import net.minecraft.util.ResourceLocation;

import com.gtnewhorizon.gtnhlib.client.model.loading.ResourceLoc;

import ruiseki.okcore.client.renderer.block.model.item.definition.IDefinitionList;

public class DefinitionLocation implements ResourceLoc<IDefinitionList> {

    private final String owner;
    private final String path;

    public DefinitionLocation(ResourceLocation location) {
        this(location.getResourceDomain(), location.getResourcePath());
    }

    public DefinitionLocation(String owner, String path) {
        this.owner = owner;
        this.path = path;
    }

    @Override
    public String prefix() {
        return "items/";
    }

    @Override
    public String ext() {
        return ".json";
    }

    @Override
    public String owner() {
        return owner;
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    @SuppressWarnings("EqualsGetClass") // Resource locations of different concrete types are not equal.
    public boolean equals(Object obj) {
        if (obj == this) return true;
        if (obj == null || obj.getClass() != this.getClass()) return false;
        DefinitionLocation that = (DefinitionLocation) obj;
        return Objects.equals(this.owner(), that.owner()) && Objects.equals(this.path(), that.path());
    }

    @Override
    public int hashCode() {
        return Objects.hash(owner, path);
    }

    @Override
    public Class<IDefinitionList> clazz() {
        return IDefinitionList.class;
    }
}
