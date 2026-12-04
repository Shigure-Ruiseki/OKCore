package ruiseki.okcore.client.model.unbaked;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import ruiseki.okcore.helper.SpriteAlphaHelpers;
import ruiseki.okcore.helper.SpriteAlphaHelpers.SpriteAnalysis;

public class ItemLayerModel {

    private static final ConcurrentMap<List<String>, List<Layer>> CACHE = new ConcurrentHashMap<>();

    private ItemLayerModel() {}

    public static void clearCache() {
        CACHE.clear();
    }

    public static int getCacheSize() {
        return CACHE.size();
    }

    public static List<Layer> getLayers(Map<String, String> textures) {
        List<String> textureNames = resolveTextureNames(textures);

        return CACHE.computeIfAbsent(textureNames, ItemLayerModel::loadLayers);
    }

    private static List<String> resolveTextureNames(Map<String, String> textures) {
        List<String> textureNames = new ArrayList<>();

        for (int index = 0;; index++) {
            String textureName = textures.get("#layer" + index);

            if (textureName == null) {
                textureName = textures.get("layer" + index);
            }

            if (textureName == null) {
                break;
            }

            // Unresolved texture reference.
            if (textureName.startsWith("#")) {
                textureName = "minecraft:missing";
            }

            textureNames.add(textureName);
        }

        return List.copyOf(textureNames);
    }

    private static List<Layer> loadLayers(List<String> textureNames) {
        var atlas = Minecraft.getMinecraft()
            .getTextureMapBlocks();

        List<Layer> layers = new ArrayList<>(textureNames.size());

        for (int index = 0; index < textureNames.size(); index++) {
            String textureName = textureNames.get(index);

            TextureAtlasSprite sprite = atlas.getAtlasSprite(textureName);

            SpriteAnalysis analysis = SpriteAlphaHelpers.analyze(textureName, sprite);

            layers.add(new Layer(index, textureName, sprite, analysis));
        }

        return List.copyOf(layers);
    }

    public record Layer(int tintIndex, String textureName, TextureAtlasSprite sprite, SpriteAnalysis analysis) {}
}
