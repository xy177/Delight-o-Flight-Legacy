package com.xy177.delightoflightlegacy;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.wdcftgg.farmersdelightlegacy.api.recipe.CookingPotRecipeApi;
import com.wdcftgg.farmersdelightlegacy.api.recipe.CuttingBoardRecipeApi;
import com.wdcftgg.farmersdelightlegacy.common.recipe.CookingPotRecipe.IngredientEntry;
import com.wdcftgg.farmersdelightlegacy.common.recipe.CookingPotRecipeBuilder;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;
import java.util.function.BooleanSupplier;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.crafting.IConditionFactory;
import net.minecraftforge.common.crafting.IIngredientFactory;
import net.minecraftforge.common.crafting.JsonContext;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;

final class FlightRecipeHooks {
    static void register() {
        registerOre("cropWheat", new ItemStack(Items.WHEAT));
        registerOre("listAllgrain", new ItemStack(Items.WHEAT));
        for (Item seed : new Item[] {Items.WHEAT_SEEDS, Items.MELON_SEEDS, Items.PUMPKIN_SEEDS, Items.BEETROOT_SEEDS}) {
            registerOre("listAllseed", new ItemStack(seed));
        }
        registerOre("listAllEgg", new ItemStack(Items.EGG));
        registerOre("listAllmilk", new ItemStack(Items.MILK_BUCKET));
        registerOre("listAllchickenraw", new ItemStack(Items.CHICKEN));
        registerOre("listAllporkraw", new ItemStack(Items.PORKCHOP));
        registerOre("rawOrSlicedCod", new ItemStack(Items.FISH, 1, 0));
        for (int fish = 0; fish < 4; fish++) {
            registerOre("listAllfishraw", new ItemStack(Items.FISH, 1, fish));
        }
        registerOre("string", new ItemStack(Items.STRING));
        registerOre("toolShears", new ItemStack(Items.SHEARS, 1, OreDictionary.WILDCARD_VALUE));
        registerFlightOre("listAllberry", "cloud_berries", "astral_berries");
        registerFlightOre("listAllfruit", "cloud_berries", "astral_berries", "thunder_fruit");
        registerFlightOre("listAllveggie", "moon_rabbish", "lotus_root");
        registerFlightOre("listAllmushroom", "clear_cloudshroom", "rainy_cloudshroom", "thunder_cloudshroom");
        registerFlightOre("listAllseed", "thunder_fruit_seeds", "lotus_seeds", "crescent_seeds");
        try (Scanner files = new Scanner(FlightRecipeHooks.class.getResourceAsStream("/flight_recipes/fdl_index.txt"), "UTF-8")) {
            int cooked = 0;
            int cut = 0;
            while (files.hasNextLine()) {
                String file = files.nextLine();
                String id = file.substring(0, file.length() - 5);
                JsonObject json = new JsonParser().parse(new InputStreamReader(FlightRecipeHooks.class
                    .getResourceAsStream("/flight_recipes/" + file), StandardCharsets.UTF_8)).getAsJsonObject();
                if (id.startsWith("cooking/")) {
                    if (cooking(id, json)) {
                        cooked++;
                    }
                } else if (cutting(id, json)) {
                    cut++;
                }
            }
            DelightoFlightLegacy.LOGGER.info("Loaded {} cooking pot and {} cutting board recipes", cooked, cut);
        }
    }

    private static boolean cooking(String id, JsonObject data) {
        if (id.contains("cheese_cloud_berry_jam_from_")
            && (id.endsWith("_from_cheese") == OreDictionary.getOres("foodCheese").isEmpty())) {
            return false;
        }
        ItemStack output = stack(data.getAsJsonObject("result"));
        if (output.isEmpty()) {
            return false;
        }
        CookingPotRecipeBuilder builder = new CookingPotRecipeBuilder(output, JsonUtils.getInt(data, "cookingtime", 200),
            JsonUtils.getFloat(data, "experience", 0)).setNamespace(DelightoFlightLegacy.ID);
        if (data.has("recipe_book_tab")) {
            builder.group(data.get("recipe_book_tab").getAsString());
        }
        if (data.has("container")) {
            ItemStack container = stack(data.getAsJsonObject("container"));
            if (container.isEmpty()) {
                return false;
            }
            builder.container(container);
        }
        for (JsonElement input : data.getAsJsonArray("ingredients")) {
            IngredientEntry ingredient = ingredient(input);
            if (ingredient == null) {
                return false;
            }
            builder.addIngredient(ingredient);
        }
        return CookingPotRecipeApi.registerRecipe(builder.build(DelightoFlightLegacy.id(id)));
    }

    private static IngredientEntry ingredient(JsonElement input) {
        if (input.isJsonArray()) {
            List<IngredientEntry> entries = new ArrayList<>();
            for (JsonElement child : input.getAsJsonArray()) {
                IngredientEntry entry = ingredient(child);
                if (entry != null) {
                    entries.add(entry);
                }
            }
            return entries.isEmpty() ? null : IngredientEntry.forAlternatives(entries);
        }
        JsonObject data = input.getAsJsonObject();
        if (data.has("ore")) {
            return IngredientEntry.forOreDict(data.get("ore").getAsString());
        }
        ItemStack item = stack(data);
        return item.isEmpty() ? null : IngredientEntry.forItem(item.getItem(), item.getMetadata());
    }

    private static boolean cutting(String id, JsonObject data) {
        JsonArray outputs = data.getAsJsonArray("result");
        ItemStack[] result = new ItemStack[outputs.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = stack(outputs.get(i).getAsJsonObject());
            if (result[i].isEmpty()) {
                return false;
            }
        }
        ItemStack in = stack(data.getAsJsonArray("ingredients").get(0).getAsJsonObject());
        if (in.isEmpty()) {
            return false;
        }
        float[] chances = new float[result.length];
        Arrays.fill(chances, 1F);
        return CuttingBoardRecipeApi.registerRecipe(DelightoFlightLegacy.id(id).toString(),
            new ItemStack[] {in}, OreDictionary.getOres(data.getAsJsonObject("tool").get("ore").getAsString()).toArray(new ItemStack[0]),
            result, chances);
    }

    private static ItemStack stack(JsonObject data) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(data.get("item").getAsString()));
        return item == null || item == Items.AIR ? ItemStack.EMPTY
            : new ItemStack(item, JsonUtils.getInt(data, "count", 1), JsonUtils.getInt(data, "data", 0));
    }

    private static void registerFlightOre(String key, String... items) {
        for (String item : items) {
            registerOre(key, FlightContent.stack(item));
        }
    }

    private static void registerOre(String key, ItemStack stack) {
        if (!stack.isEmpty() && OreDictionary.getOres(key).stream().noneMatch(existing -> OreDictionary.itemMatches(existing, stack, true))) {
            OreDictionary.registerOre(key, stack);
        }
    }

    public static final class PotionInput implements IIngredientFactory {
        @Override
        public Ingredient parse(JsonContext context, JsonObject json) {
            return Ingredient.fromItem(Items.POTIONITEM);
        }
    }

    public static final class RequiredItems implements IConditionFactory {
        @Override
        public BooleanSupplier parse(JsonContext context, JsonObject json) {
            return () -> {
                for (JsonElement item : json.getAsJsonArray("items")) {
                    if (!ForgeRegistries.ITEMS.containsKey(new ResourceLocation(item.getAsString()))) {
                        return false;
                    }
                }
                return true;
            };
        }
    }

    private FlightRecipeHooks() {
    }
}
