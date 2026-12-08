package com.xy177.delightoflightlegacy;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.JsonContext;
import net.minecraftforge.common.util.RecipeMatcher;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

public final class FlightRecipes {
    private static final String RESOURCES = "/flight_recipes/";
    private static final JsonContext CONTEXT = new JsonContext(DelightoFlightLegacy.ID);
    private static List<Recipe> spinning = Collections.emptyList();
    private static List<Recipe> filling = Collections.emptyList();
    private static List<Recipe> spaceConversion = Collections.emptyList();

    private FlightRecipes() {
    }

    static void load(Path config) {
        Path marker = config.resolve("recipes_initialized");
        boolean installDefaults = Files.notExists(marker);
        spinning = loadCategory(config, "spinning", "spinning", installDefaults,
            "apple_cotton_candy", "astral_berry_cotton_candy", "chorus_fruit_cotton_candy",
            "cloud_berry_cotton_candy", "enchanted_golden_apple_cotton_candy", "glow_berry_cotton_candy",
            "golden_apple_cotton_candy", "melon_cotton_candy", "sweet_berry_cotton_candy",
            "thunder_fruit_cotton_candy");
        filling = loadCategory(config, "filling", "raw_moon_cake_filling", installDefaults,
            "raw_gaint_rabbish_moon_cake");
        spaceConversion = loadCategory(config, "space_conversion", "space_conversion", installDefaults,
            "astral_berries", "stardrop");
        try {
            copyDefault(config, "recipe_example.json");
            if (installDefaults) {
                Files.createFile(marker);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot initialize " + config, e);
        }
        DelightoFlightLegacy.LOGGER.info("Loaded {} spinning, {} mooncake filling and {} space conversion recipes",
            spinning.size(), filling.size(), spaceConversion.size());
    }

    private static List<Recipe> loadCategory(Path config, String directory, String type,
                                             boolean installDefaults, String... defaults) {
        Path path = config.resolve(directory);
        List<Recipe> recipes = new ArrayList<>();
        try {
            Files.createDirectories(path);
            if (installDefaults) {
                for (String name : defaults) {
                    copyDefault(config, directory + "/" + name + ".json");
                }
            }
            List<Path> files;
            try (Stream<Path> entries = Files.list(path)) {
                files = entries.filter(Files::isRegularFile)
                    .filter(entry -> entry.getFileName().toString().endsWith(".json"))
                    .sorted().collect(Collectors.toList());
            }
            for (Path file : files) {
                try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    reader.mark(1);
                    if (reader.read() != '\ufeff') {
                        reader.reset();
                    }
                    JsonObject json = JsonUtils.getJsonObject(new JsonParser().parse(reader), "recipe");
                    recipes.add(parse(type, json));
                } catch (IOException | RuntimeException e) {
                    DelightoFlightLegacy.LOGGER.warn("Skipping recipe {}: {}", file, e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load recipes from " + path, e);
        }
        return Collections.unmodifiableList(recipes);
    }

    private static void copyDefault(Path config, String name) throws IOException {
        Path target = config.resolve(name);
        if (Files.exists(target)) {
            return;
        }
        try (InputStream stream = FlightRecipes.class.getResourceAsStream(RESOURCES + name)) {
            if (stream == null) {
                throw new IOException("Missing bundled recipe file " + name);
            }
            Files.copy(stream, target);
        }
    }

    private static Recipe parse(String type, JsonObject json) {
        String expectedType = DelightoFlightLegacy.ID + ":" + type;
        if (!expectedType.equals(JsonUtils.getString(json, "type", expectedType))) {
            throw new JsonSyntaxException("Expected recipe type " + expectedType);
        }
        List<Ingredient> ingredients = new ArrayList<>();
        if ("spinning".equals(type)) {
            for (JsonElement entry : JsonUtils.getJsonArray(json, "ingredients")) {
                ingredients.add(readIngredient(entry));
            }
            int time = JsonUtils.getInt(json, "spinningtime", 200);
            int color = JsonUtils.getInt(json, "color", 0xffffff);
            if (ingredients.isEmpty() || ingredients.size() > 3 || time < 1 || color < 0 || color > 0xffffff) {
                throw new JsonSyntaxException("Spinning requires 1–3 ingredients, positive time and a 24-bit RGB color");
            }
            return new Recipe(ingredients, readResult(json), null, time, color);
        }
        ingredients.add(readIngredient(json.get("ingredient")));
        if ("raw_moon_cake_filling".equals(type)) {
            Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(JsonUtils.getString(json, "result")));
            if (block == null || block == Blocks.AIR) {
                throw new JsonSyntaxException("Unknown filling result block " + json.get("result"));
            }
            return new Recipe(ingredients, ItemStack.EMPTY, block, 0, 0);
        }
        return new Recipe(ingredients, readResult(json), null, 0, 0);
    }

    private static Ingredient readIngredient(JsonElement json) {
        Ingredient ingredient = CraftingHelper.getIngredient(json, CONTEXT);
        if (ingredient == Ingredient.EMPTY) {
            throw new JsonSyntaxException("Recipe inputs cannot be empty");
        }
        return ingredient;
    }

    private static ItemStack readResult(JsonObject json) {
        ItemStack output = CraftingHelper.getItemStack(JsonUtils.getJsonObject(json, "result"), CONTEXT);
        if (output.isEmpty() || output.getCount() > output.getMaxStackSize()) {
            throw new JsonSyntaxException("Result must contain between one item and one full stack");
        }
        return output;
    }

    public static List<Recipe> spinning() {
        return spinning;
    }

    static Recipe spinningFor(List<ItemStack> inputs) {
        for (Recipe recipe : spinning) {
            if (inputs.size() == recipe.ingredients.size()
                && RecipeMatcher.findMatches(inputs, recipe.ingredients) != null) {
                return recipe;
            }
        }
        return null;
    }

    static Block fillingResult(ItemStack fillingStack) {
        Recipe match = find(filling, fillingStack);
        return match == null ? null : match.block;
    }

    static ItemStack conversionResult(ItemStack input) {
        Recipe match = find(spaceConversion, input);
        return match == null ? ItemStack.EMPTY : match.output();
    }

    private static Recipe find(List<Recipe> recipes, ItemStack input) {
        if (!input.isEmpty()) {
            for (Recipe recipe : recipes) {
                if (recipe.ingredients.get(0).apply(input)) {
                    return recipe;
                }
            }
        }
        return null;
    }

    public static final class Recipe {
        private final List<Ingredient> ingredients;
        private final ItemStack result;
        private final Block block;
        public final int time;
        public final int color;

        private Recipe(List<Ingredient> ingredients, ItemStack result, Block block, int time, int color) {
            this.ingredients = Collections.unmodifiableList(ingredients);
            this.result = result;
            this.block = block;
            this.time = time;
            this.color = color;
        }

        public List<Ingredient> ingredients() {
            return ingredients;
        }

        public ItemStack output() {
            return result.copy();
        }
    }
}
