package com.xy177.delightoflightlegacy;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IDrawableAnimated;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeCategory;
import mezz.jei.api.recipe.IRecipeCategoryRegistration;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

@JEIPlugin
public final class FlightJei implements IModPlugin {
    private static final String SPINNING = DelightoFlightLegacy.ID + ":spinning";
    private static final String TEXT = DelightoFlightLegacy.ID + ".jei.";

    @Override
    public void registerCategories(IRecipeCategoryRegistration registry) {
        registry.addRecipeCategories(new Spinning(registry.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void register(IModRegistry registry) {
        registry.addRecipeCatalyst(machine(), SPINNING);
        registry.addRecipes(FlightRecipes.spinning().stream().map(SpinningRecipe::new).collect(Collectors.toList()), SPINNING);
        for (String name : new String[] {"thunder_fruit_seeds", "copper_thunder_fruit", "magic_chef_hat", "cook_book",
            "cloud_berries", "lotus_root", "crescent_seeds", "moonshade", "moon_rabbish", "stardrop", "astral_berries",
            "phantom_membrane_balloon", "gaint_rabbish_moon_cake"}) {
            information(registry, name.equals("thunder_fruit_seeds") ? "thunder_fruit_seed" : name, name);
        }
        information(registry, "wild_lotus", "lotus_seeds", "wild_lotus", "lotus_flower");
    }

    private static void information(IModRegistry registry, String explanation, String... items) {
        List<ItemStack> stacks = Arrays.stream(items).map(FlightContent::stack).filter(stack -> !stack.isEmpty())
            .collect(Collectors.toList());
        if (!stacks.isEmpty()) {
            registry.addIngredientInfo(stacks, VanillaTypes.ITEM, TEXT + "info." + explanation);
        }
    }

    private static ItemStack machine() {
        return FlightContent.stack("cotton_candy_machine");
    }

    private static final class Spinning implements IRecipeCategory<SpinningRecipe> {
        private final IDrawable background;
        private final IDrawable icon;
        private final IDrawable time;
        private final IDrawableAnimated arrow;

        Spinning(IGuiHelper gui) {
            ResourceLocation texture = DelightoFlightLegacy.id("textures/gui/jei/cotton_candy_machine.png");
            background = gui.createDrawable(texture, 0, 0, 116, 56);
            icon = gui.createDrawableIngredient(machine());
            time = gui.createDrawable(texture, 116, 16, 8, 11);
            arrow = gui.createAnimatedDrawable(gui.createDrawable(texture, 117, 0, 24, 16),
                200, IDrawableAnimated.StartDirection.LEFT, false);
        }

        @Override
        public String getUid() {
            return SPINNING;
        }

        @Override
        public String getTitle() {
            return I18n.format(TEXT + "title.spinning");
        }

        @Override
        public String getModName() {
            return "Delight o' Flight Legacy";
        }

        @Override
        public IDrawable getBackground() {
            return background;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void drawExtras(Minecraft client) {
            arrow.draw(client, 43, 9);
            time.draw(client, 46, 1);
        }

        @Override
        public void setRecipe(IRecipeLayout layout, SpinningRecipe recipe, IIngredients ingredients) {
            IGuiItemStackGroup stacks = layout.getItemStacks();
            stacks.init(0, true, 9, 0);
            stacks.init(1, true, 0, 18);
            stacks.init(2, true, 18, 18);
            stacks.init(3, false, 76, 9);
            stacks.set(ingredients);
        }
    }

    private static final class SpinningRecipe implements IRecipeWrapper {
        private final FlightRecipes.Recipe recipe;

        SpinningRecipe(FlightRecipes.Recipe recipe) {
            this.recipe = recipe;
        }

        @Override
        public void getIngredients(IIngredients ingredients) {
            ingredients.setInputLists(VanillaTypes.ITEM, recipe.ingredients().stream()
                .map(input -> Arrays.asList(input.getMatchingStacks())).collect(Collectors.toList()));
            ingredients.setOutput(VanillaTypes.ITEM, recipe.output());
        }

        @Override
        public List<String> getTooltipStrings(int x, int y) {
            if (x >= 43 && x < 65 && y >= 1 && y < 21) {
                return Collections.singletonList(I18n.format(TEXT + "tooltip.time", recipe.time / 20));
            }
            return Collections.emptyList();
        }
    }
}
