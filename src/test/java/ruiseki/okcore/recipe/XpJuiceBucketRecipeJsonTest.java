package ruiseki.okcore.recipe;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

import org.junit.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Validates the bundled XP juice bucket compatibility recipe definitions.
 *
 * These tests intentionally validate the data-pack JSON contract without
 * bootstrapping Minecraft's item registries. Runtime item resolution and
 * crafting behavior still require an in-game integration test.
 */
public class XpJuiceBucketRecipeJsonTest {

    private static final String RECIPE_DIRECTORY = "/data/okcore/recipes/";

    @Test
    public void openBlocksRecipesAreConditionalAndUseTheXpBucketMeta() throws Exception {
        assertRecipe(
            "xpjuice_bucket_from_openblocks.json",
            "OpenBlocks:filledbucket",
            "okcore:bucket_xpjuice",
            "OpenBlocks",
            null);
        assertRecipe(
            "xpjuice_bucket_to_openblocks.json",
            "okcore:bucket_xpjuice",
            "OpenBlocks:filledbucket",
            "OpenBlocks",
            0);
    }

    @Test
    public void enderIoRecipesAreConditional() throws Exception {
        assertRecipe(
            "xpjuice_bucket_from_enderio.json",
            "EnderIO:bucketXpjuice",
            "okcore:bucket_xpjuice",
            "EnderIO",
            null);
        assertRecipe(
            "xpjuice_bucket_to_enderio.json",
            "okcore:bucket_xpjuice",
            "EnderIO:bucketXpjuice",
            "EnderIO",
            null);
    }

    private static void assertRecipe(String fileName, String inputItem, String outputItem, String requiredMod,
        Integer outputMeta) throws Exception {
        JsonObject recipe = readRecipe(fileName);

        assertEquals(
            "minecraft:crafting_shapeless",
            recipe.get("type")
                .getAsString());

        JsonArray conditions = recipe.getAsJsonArray("conditions");
        assertNotNull("Recipe must declare its optional-mod condition", conditions);
        assertEquals(1, conditions.size());

        JsonObject condition = conditions.get(0)
            .getAsJsonObject();
        assertEquals(
            "forge:mod_loaded",
            condition.get("type")
                .getAsString());
        assertEquals(
            requiredMod,
            condition.get("modid")
                .getAsString());

        JsonArray ingredients = recipe.getAsJsonArray("ingredients");
        assertNotNull(ingredients);
        assertEquals(1, ingredients.size());
        assertEquals(
            inputItem,
            ingredients.get(0)
                .getAsJsonObject()
                .get("item")
                .getAsString());

        JsonObject result = recipe.getAsJsonObject("result");
        assertNotNull(result);
        assertEquals(
            outputItem,
            result.get("item")
                .getAsString());

        if (outputMeta != null) {
            assertTrue("Expected explicit output metadata", result.has("data"));
            assertEquals(
                outputMeta.intValue(),
                result.get("data")
                    .getAsInt());
        } else {
            assertTrue("Unexpected output metadata", !result.has("data"));
        }
    }

    private static JsonObject readRecipe(String fileName) throws Exception {
        String resource = RECIPE_DIRECTORY + fileName;
        java.io.InputStream stream = XpJuiceBucketRecipeJsonTest.class.getResourceAsStream(resource);
        assertNotNull("Missing recipe resource: " + resource, stream);
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return new JsonParser().parse(reader)
                .getAsJsonObject();
        }
    }
}
