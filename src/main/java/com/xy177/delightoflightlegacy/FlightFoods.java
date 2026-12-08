package com.xy177.delightoflightlegacy;

import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;

final class FlightFoods {
    static void register(IForgeRegistry<Item> registry) {
        add(registry, "thunder_fruit", new FlightFood(3, 0.3F, null, false, 32, () -> new PotionEffect[] {new PotionEffect(FlightEffects.ARC, 600, 0)}), true);
        add(registry, "cloud_berry_steamed_bun", new FlightFood(6, 0.6F, null, false, 32, () -> new PotionEffect[] {}), true);
        add(registry, "lotus_seed_cake", new FlightFood(9, 0.6F, null, false, 32, () -> new PotionEffect[] {}), false);
        add(registry, "stuffed_lotus_root", new FlightFood(10, 0.7F, null, false, 32, () -> new PotionEffect[] {}), false);
        add(registry, "cloud_berry_pancake", new FlightFood(9, 0.8F, null, false, 32, () -> new PotionEffect[] {}), true);
        add(registry, "lotus_root", new FlightFood(2, 0.5F, null, false, 32, () -> new PotionEffect[] {}), false);
        add(registry, "lotus_root_slice", new FlightFood(1, 0.5F, null, false, 32, () -> new PotionEffect[] {}), false);
        add(registry, "waxing_crescent_silvermelon_slice", new FlightFood(2, 0.3F, null, false, 32, () -> new PotionEffect[] {new PotionEffect(FlightEffects.WAXING, 600, 0)}), true);
        add(registry, "waning_crescent_silvermelon_slice", new FlightFood(2, 0.3F, null, false, 32, () -> new PotionEffect[] {new PotionEffect(FlightEffects.WANING, 600, 0)}), true);
        add(registry, "stardrop", new FlightFood(10, 1.0F, null, false, 32, () -> new PotionEffect[] {}).setAlwaysEdible(), true);
        add(registry, "gaint_rabbish_moon_cake_slice", new FlightFood(4, 0.3F, null, false, 32, () -> new PotionEffect[] {new PotionEffect(FlightEffects.GRIND_HERBS, 2400, 0)}).setAlwaysEdible(), true);
        add(registry, "moonshade_nectar_bread", new FlightFood(11, 0.6F, null, false, 32, () -> new PotionEffect[] {new PotionEffect(FlightEffects.DIM, 4800, 2)}), true);
        add(registry, "moon_palace_platter", new FlightFood(14, 0.6F, Items.BOWL, false, 32, () -> new PotionEffect[] {new PotionEffect(FlightEffects.GRIND_HERBS, 2400, 0), new PotionEffect(nourishment(), 3600, 0)}), true);
        add(registry, "celestial_pudding_slice", new FlightFood(3, 0.5F, null, false, 16, () -> new PotionEffect[] {new PotionEffect(MobEffects.GLOWING, 600, 0), new PotionEffect(FlightEffects.DIM, 2400, 5), new PotionEffect(MobEffects.REGENERATION, 200, 0)}), true);
        add(registry, "astral_berry_smoothie", new FlightFood(5, 0.6F, Items.GLASS_BOTTLE, false, 32, () -> new PotionEffect[] {new PotionEffect(MobEffects.GLOWING, 600, 0), new PotionEffect(MobEffects.REGENERATION, 400, 0)}), true);
        add(registry, "apple_cotton_candy", new FlightContent.Candy(6, () -> new PotionEffect[] {new PotionEffect(FlightEffects.CLOUDWALKING, 200, 0)}), true);
        add(registry, "waning_crescent_jelly_slice", new FlightFood(2, 0.3F, null, false, 32, () -> new PotionEffect[] {new PotionEffect(FlightEffects.WANING, 3600, 0)}), true);
        add(registry, "chorus_fruit_cotton_candy", new FlightContent.Candy(6, () -> new PotionEffect[] {new PotionEffect(FlightEffects.CLOUDWALKING, 200, 0)}), true);
        add(registry, "cloud_berry_cotton_candy", new FlightContent.Candy(4, () -> new PotionEffect[] {new PotionEffect(FlightEffects.CLOUDWALKING, 200, 0)}), true);
        add(registry, "enchanted_golden_apple_cotton_candy", new FlightContent.Candy(6, () -> new PotionEffect[] {new PotionEffect(FlightEffects.CLOUDWALKING, 600, 0), new PotionEffect(MobEffects.REGENERATION, 400, 1), new PotionEffect(MobEffects.RESISTANCE, 6000, 0), new PotionEffect(MobEffects.FIRE_RESISTANCE, 6000, 0), new PotionEffect(MobEffects.ABSORPTION, 2400, 3)}), true);
        add(registry, "glow_berry_cotton_candy", new FlightContent.Candy(4, () -> new PotionEffect[] {new PotionEffect(FlightEffects.CLOUDWALKING, 200, 0)}), true);
        add(registry, "golden_apple_cotton_candy", new FlightContent.Candy(6, () -> new PotionEffect[] {new PotionEffect(FlightEffects.CLOUDWALKING, 400, 0), new PotionEffect(MobEffects.REGENERATION, 100, 1), new PotionEffect(MobEffects.ABSORPTION, 2400, 0)}), true);
        add(registry, "melon_cotton_candy", new FlightContent.Candy(4, () -> new PotionEffect[] {new PotionEffect(FlightEffects.CLOUDWALKING, 200, 0)}), true);
        add(registry, "sweet_berry_cotton_candy", new FlightContent.Candy(4, () -> new PotionEffect[] {new PotionEffect(FlightEffects.CLOUDWALKING, 200, 0)}), true);
        add(registry, "thunder_fruit_cotton_candy", new FlightContent.Candy(5, () -> new PotionEffect[] {new PotionEffect(FlightEffects.CLOUDWALKING, 600, 0), new PotionEffect(FlightEffects.ARC, 1200, 0)}), true);
        add(registry, "astral_berry_cotton_candy", new FlightContent.Candy(5, () -> new PotionEffect[] {new PotionEffect(FlightEffects.CLOUDWALKING, 600, 0), new PotionEffect(MobEffects.GLOWING, 600, 0)}), true);
        add(registry, "new_orleans_phantom_wing", new FlightFood(14, 0.6F, Items.BOWL, false, 32, () -> new PotionEffect[] {new PotionEffect(nourishment(), 6000, 0)}), true);
        add(registry, "cheese_cloud_berry_jam", new FlightFood(12, 0.7F, Items.BOWL, false, 32, () -> new PotionEffect[] {new PotionEffect(nourishment(), 3600, 0)}), true);
        add(registry, "ham_salad", new FlightFood(11, 0.6F, Items.BOWL, false, 32, () -> new PotionEffect[] {new PotionEffect(MobEffects.REGENERATION, 200, 0), new PotionEffect(FlightEffects.ARC, 1200, 0)}), true);
        add(registry, "thunder_fruit_stew", new FlightFood(13, 0.8F, Items.BOWL, false, 32, () -> new PotionEffect[] {new PotionEffect(nourishment(), 6000, 0), new PotionEffect(FlightEffects.ARC, 1200, 0)}), true);
        add(registry, "rain_stew", new FlightFood(9, 0.8F, Items.BOWL, false, 32, () -> new PotionEffect[] {new PotionEffect(nourishment(), 3600, 0), new PotionEffect(MobEffects.WATER_BREATHING, 3600, 0), new PotionEffect(FlightEffects.WEATHER, 1200, 0)}), true);
        add(registry, "mushroom_hotpot", new FlightFood(8, 1.1F, Items.BOWL, false, 32, () -> new PotionEffect[] {new PotionEffect(MobEffects.NAUSEA, 100, 0), new PotionEffect(MobEffects.LEVITATION, 100, 0), new PotionEffect(MobEffects.WATER_BREATHING, 1200, 0), new PotionEffect(nourishment(), 6000, 0), new PotionEffect(FlightEffects.ARC, 600, 0), new PotionEffect(FlightEffects.WEATHER, 3600, 0)}), true);
        add(registry, "lotus_leaf_rice", new FlightFood(14, 0.8F, Items.BOWL, false, 32, () -> new PotionEffect[] {new PotionEffect(nourishment(), 6000, 0)}), false);
        add(registry, "chicken_soup_with_lotus_seeds", new FlightFood(10, 0.8F, Items.BOWL, false, 32, () -> new PotionEffect[] {new PotionEffect(nourishment(), 3600, 0)}), false);
        add(registry, "lotus_root_salad", new FlightFood(6, 0.5F, Items.BOWL, false, 32, () -> new PotionEffect[] {}), false);
        add(registry, "lotus_root_soup_with_pork_ribs", new FlightFood(11, 0.9F, Items.BOWL, false, 32, () -> new PotionEffect[] {new PotionEffect(nourishment(), 3600, 0)}), false);
        add(registry, "lotus_seed_sweet_porridge", new FlightFood(8, 0.8F, Items.BOWL, false, 32, () -> new PotionEffect[] {new PotionEffect(nourishment(), 1200, 0)}), false);
        add(registry, "waning_crescent_pasta", new FlightFood(12, 0.9F, Items.BOWL, false, 32, () -> new PotionEffect[] {new PotionEffect(nourishment(), 3600, 0), new PotionEffect(FlightEffects.WANING, 6000, 0)}), true);
        add(registry, "waxing_crescent_cake", new FlightFood(12, 0.7F, null, false, 32, () -> new PotionEffect[] {new PotionEffect(FlightEffects.WAXING, 3600, 0)}), true);
        add(registry, "waxing_crescent_egg_soup", new FlightFood(12, 0.6F, Items.BOWL, false, 32, () -> new PotionEffect[] {new PotionEffect(nourishment(), 3600, 0), new PotionEffect(FlightEffects.WAXING, 6000, 0)}), true);
        add(registry, "cloud_bread", new FlightFood(5, 0.7F, null, false, 32, () -> new PotionEffect[] {new PotionEffect(MobEffects.LEVITATION, 200, 0), new PotionEffect(FlightEffects.WEATHER, 600, 0)}), true);
        add(registry, "moonshade_nectar", new FlightFood(6, 0.6F, Items.GLASS_BOTTLE, true, 40, () -> new PotionEffect[] {new PotionEffect(FlightEffects.DIM, 4800, 0)}), true);
        add(registry, "charged_rose_tea", new FlightFood(0, 0F, Items.GLASS_BOTTLE, true, 32, () -> new PotionEffect[] {new PotionEffect(FlightEffects.ARC, 600, 1)}).setAlwaysEdible(), true);
        add(registry, "sparktricity_soda", new FlightFood(0, 0F, Items.GLASS_BOTTLE, true, 32, () -> new PotionEffect[] {new PotionEffect(FlightEffects.ARC, 200, 0), new PotionEffect(FlightEffects.WEATHER, 600, 0)}).setAlwaysEdible(), true);
        add(registry, "rabbish_juice", new FlightFood(0, 0F, Items.GLASS_BOTTLE, true, 32, () -> new PotionEffect[] {new PotionEffect(FlightEffects.GRIND_HERBS, 2400, 0)}).setAlwaysEdible(), true);
    }

    private static void add(IForgeRegistry<Item> registry, String name, Item item, boolean independentOfLotus) {
        if (independentOfLotus || FlightLotus.enabled()) {
            registry.register(FlightContent.named(name, item));
        }
    }

    static Potion nourishment() {
        return ForgeRegistries.POTIONS.getValue(new ResourceLocation("farmersdelight", "nourishment"));
    }

    private FlightFoods() {
    }
}
