package com.xy177.delightoflightlegacy;

import java.lang.reflect.Constructor;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import sereneseasons.init.ModFertility;

final class FlightCompat {
    static final String GROWTH = "delighto_flight.tooltip.crop_growth";

    static int growth(IBlockState state) {
        return Math.round(state.getValue(CloudberryBush.AGE) * 100F / 3);
    }

    static void register() {
        if (Loader.isModLoaded("sereneseasons")) {
            seasons();
        }
        if (Loader.isModLoaded("toughasnails")) {
            thirst();
        }
    }

    private static void seasons() {
        Set<String> listed = ObfuscationReflectionHelper.getPrivateValue(ModFertility.class, null, "allListedPlants");
        Map<String, Integer> seeds = ObfuscationReflectionHelper.getPrivateValue(ModFertility.class, null, "seedSeasons");
        seasonal(listed, seeds, "cloud_berry_bush", "cloud_berries", 12);
        seasonal(listed, seeds, "moon_rabbish", "moon_rabbish", 6);
        seasonal(listed, seeds, "crescent_stem", "crescent_seeds", 12);
        seasonal(listed, seeds, "lotus_rhizome", "lotus_seeds", 3);
        seasonal(listed, seeds, "lotus_bud", "lotus_seeds", 3);
        seasonal(listed, seeds, "lotus_flower", "lotus_seeds", 3);
        seasonal(listed, seeds, "thunder_vine", "thunder_fruit_seeds", 15);
        seasonal(listed, seeds, "astral_berry_vines", "astral_berries", 15);
        seasonal(listed, seeds, "astral_berry_vines_plant", "astral_berries", 15);
    }

    private static void seasonal(Set<String> listed, Map<String, Integer> seeds, String plant, String seed, int mask) {
        String blockId = DelightoFlightLegacy.id(plant).toString();
        if (!net.minecraftforge.fml.common.registry.ForgeRegistries.BLOCKS.containsKey(DelightoFlightLegacy.id(plant))
            || !listed.add(blockId)) {
            return;
        }
        String[] fields = {"springPlants", "summerPlants", "autumnPlants", "winterPlants"};
        for (int i = 0; i < fields.length; i++) {
            if ((mask & (1 << i)) != 0) {
                Set<String> plants = ObfuscationReflectionHelper.getPrivateValue(ModFertility.class, null, fields[i]);
                plants.add(blockId);
            }
        }
        seeds.putIfAbsent(DelightoFlightLegacy.id(seed).toString(), mask);
    }

    @SuppressWarnings("unchecked")
    private static void thirst() {
        String[] items = {"cloud_berries", "thunder_fruit", "ham_salad", "thunder_fruit_stew", "rain_stew",
            "mushroom_hotpot", "chicken_soup_with_lotus_seeds", "lotus_root_soup_with_pork_ribs",
            "lotus_seed_sweet_porridge", "charged_rose_tea", "sparktricity_soda", "stardrop", "astral_berries",
            "waxing_crescent_silvermelon_slice", "waning_crescent_silvermelon_slice", "rabbish_juice",
            "astral_berry_smoothie", "waxing_crescent_egg_soup"};
        int[][] amounts = {{2, 2}, {4, 3}, {4, 3}, {4, 3}, {6, 6}, {4, 2}, {4, 5}, {4, 5}, {2, 3}, {10, 14},
            {8, 10}, {10, 20}, {2, 3}, {3, 4}, {3, 4}, {6, 8}, {7, 7}, {5, 6}};
        try {
            Class<?> config = Class.forName("toughasnails.init.ModConfig");
            Class<?> predicate = Class.forName("toughasnails.config.json.ItemPredicate");
            Class<?> data = Class.forName("toughasnails.config.json.DrinkData");
            Constructor<?> match = predicate.getConstructor(Item.class);
            Constructor<?> drink = data.getConstructor(predicate, int.class, float.class, float.class);
            Map<String, ?> drinks = (Map<String, ?>) config.getField("drinkData").get(null);
            Map<String, Object> entries = (Map<String, Object>) drinks;
            for (int i = 0; i < items.length; i++) {
                ItemStack item = FlightContent.stack(items[i]);
                if (!item.isEmpty()) {
                    int thirst = amounts[i][0];
                    float hydration = amounts[i][1] / (2F * thirst);
                    entries.putIfAbsent(item.getItem().getRegistryName().toString(), Collections.singletonList(
                        drink.newInstance(match.newInstance(item.getItem()), thirst, hydration, 0F)));
                }
            }
        } catch (ReflectiveOperationException error) {
            DelightoFlightLegacy.LOGGER.error("Cannot register Tough As Nails values", error);
        }
    }
}
