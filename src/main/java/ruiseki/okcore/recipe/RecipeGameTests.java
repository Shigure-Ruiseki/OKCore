package ruiseki.okcore.recipe;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

import ruiseki.okcore.recipe.ingredient.Ingredient;
import ruiseki.okcore.recipe.ingredient.NBTIngredient;
import ruiseki.okcore.recipe.type.cooking.furnace.FurnaceRecipe;
import ruiseki.okcore.recipe.type.crafting.shaped.ShapedRecipe;
import ruiseki.okcore.recipe.type.crafting.shapless.ShapelessRecipe;

/**
 * In-game coverage for OKCore recipe JSON deserialization and ingredient matching.
 */
@GameTestHolder("okcore")
public final class RecipeGameTests {

    private RecipeGameTests() {}

    @GameTest(timeoutTicks = 40)
    public static void deserializesAndMatchesShapedCraftingRecipe(GameTestHelper helper) {
        JsonObject json = parse(
            "{" + "\"type\":\"minecraft:crafting_shaped\","
                + "\"pattern\":[\"I\"],"
                + "\"key\":{\"I\":{\"item\":\"minecraft:iron_ingot\"}},"
                + "\"result\":{\"item\":\"minecraft:gold_ingot\"}"
                + "}");

        IRecipeOK<?> decoded = RecipeRegistry.deserialize(new ResourceLocation("okcore", "gametest/shaped"), json);

        helper.assertTrue(decoded instanceof ShapedRecipe);
        ShapedRecipe recipe = (ShapedRecipe) decoded;
        helper.assertEquals(
            1,
            recipe.getIngredients()
                .size());
        helper.assertTrue(
            recipe.getIngredients()
                .get(0)
                .test(new ItemStack(Items.iron_ingot)));
        helper.assertEquals(
            Items.gold_ingot,
            recipe.getResultItem()
                .getItem());
        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void deserializesAndMatchesShapelessCraftingRecipe(GameTestHelper helper) {
        JsonObject json = parse(
            "{" + "\"type\":\"minecraft:crafting_shapeless\","
                + "\"ingredients\":["
                + "{\"item\":\"minecraft:iron_ingot\"},"
                + "{\"item\":\"minecraft:gold_ingot\"}"
                + "],"
                + "\"result\":{\"item\":\"minecraft:diamond\"}"
                + "}");

        IRecipeOK<?> decoded = RecipeRegistry.deserialize(new ResourceLocation("okcore", "gametest/shapeless"), json);

        helper.assertTrue(decoded instanceof ShapelessRecipe);
        ShapelessRecipe recipe = (ShapelessRecipe) decoded;
        helper.assertEquals(
            2,
            recipe.getIngredients()
                .size());
        helper.assertTrue(
            recipe.getIngredients()
                .get(0)
                .test(new ItemStack(Items.iron_ingot)));
        helper.assertTrue(
            recipe.getIngredients()
                .get(1)
                .test(new ItemStack(Items.gold_ingot)));
        helper.assertEquals(
            Items.diamond,
            recipe.getResultItem()
                .getItem());
        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void deserializesAndMatchesSmeltingRecipe(GameTestHelper helper) {
        JsonObject json = parse(
            "{" + "\"type\":\"minecraft:smelting\","
                + "\"ingredient\":{\"item\":\"minecraft:iron_ingot\"},"
                + "\"result\":\"minecraft:gold_ingot\","
                + "\"experience\":0.7,"
                + "\"cookingtime\":200"
                + "}");

        IRecipeOK<?> decoded = RecipeRegistry.deserialize(new ResourceLocation("okcore", "gametest/smelting"), json);

        helper.assertTrue(decoded instanceof FurnaceRecipe);
        FurnaceRecipe recipe = (FurnaceRecipe) decoded;
        helper.assertTrue(
            recipe.getIngredient()
                .test(new ItemStack(Items.iron_ingot)));
        helper.assertFalse(
            recipe.getIngredient()
                .test(new ItemStack(Items.gold_ingot)));
        helper.assertEquals(
            Items.gold_ingot,
            recipe.getResultItem()
                .getItem());
        helper.assertEquals(200, recipe.getCookingTime());
        helper.assertEquals(0.7F, recipe.getExperience(), 0.0001F);
        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void vanillaIngredientMatchesNbtBearingStacks(GameTestHelper helper) {
        ItemStack plainIron = new ItemStack(Items.iron_ingot);
        ItemStack taggedIron = plainIron.copy();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("CustomData", "upgrade");
        taggedIron.setTagCompound(tag);

        helper.assertTrue(
            Ingredient.of(plainIron)
                .test(taggedIron));
        helper.assertFalse(
            NBTIngredient.of(plainIron)
                .test(taggedIron));
        helper.assertTrue(
            NBTIngredient.of(taggedIron.copy())
                .test(taggedIron));
        helper.succeed();
    }

    private static JsonObject parse(String json) {
        return new JsonParser().parse(json)
            .getAsJsonObject();
    }
}
