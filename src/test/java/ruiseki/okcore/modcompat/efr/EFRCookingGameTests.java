package ruiseki.okcore.modcompat.efr;

import java.util.List;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

import ruiseki.okcore.recipe.ingredient.Ingredient;

/**
 * Regression coverage for EFR cooking recipes imported alongside vanilla furnace fallbacks.
 */
@GameTestHolder("okcore")
public final class EFRCookingGameTests {

    private EFRCookingGameTests() {}

    @GameTest(timeoutTicks = 40)
    public static void wildcardExplicitInputIsExcludedFromCookingFallback(GameTestHelper helper) {
        ItemStack vanillaInput = new ItemStack(Items.iron_ingot, 1, 0);
        ItemStack efrWildcardInput = new ItemStack(Items.iron_ingot, 1, OreDictionary.WILDCARD_VALUE);

        Ingredient fallback = EFRCookingHelpers.createFallbackIngredient(
            vanillaInput,
            List.of(efrWildcardInput));

        helper.assertFalse(fallback.test(vanillaInput));
        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void specificExplicitInputDoesNotExcludeOtherMetadata(GameTestHelper helper) {
        ItemStack vanillaInput = new ItemStack(Items.iron_ingot, 1, 0);
        ItemStack efrSpecificInput = new ItemStack(Items.iron_ingot, 1, 2);

        Ingredient fallback = EFRCookingHelpers.createFallbackIngredient(
            vanillaInput,
            List.of(efrSpecificInput));

        helper.assertTrue(fallback.test(vanillaInput));
        helper.succeed();
    }

    @GameTest(timeoutTicks = 40)
    public static void emptyExplicitInputSetKeepsVanillaFallbackMatchable(GameTestHelper helper) {
        ItemStack vanillaInput = new ItemStack(Items.iron_ingot, 1, 0);

        Ingredient fallback = EFRCookingHelpers.createFallbackIngredient(vanillaInput, List.of());

        helper.assertTrue(fallback.test(vanillaInput));
        helper.succeed();
    }
}
