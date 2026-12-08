package com.xy177.delightoflightlegacy;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.Random;
import net.minecraft.entity.EntityList;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.LootEntry;
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraft.world.storage.loot.functions.SetCount;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = DelightoFlightLegacy.ID)
public final class FlightLoot {
    private static final ResourceLocation PHANTOM = future("phantom");
    private static final ResourceLocation MEMBRANE = future("phantom_membrane");
    private static final Set<ResourceLocation> THUNDER_FRUIT_CHESTS = new HashSet<>(Arrays.asList(
        LootTableList.CHESTS_ABANDONED_MINESHAFT, future("chests/shipwreck_supply"),
        future("chests/village/village_snowy_house"), future("chests/village/village_taiga_house")));

    @SubscribeEvent
    public static void thunderFruit(LootTableLoadEvent event) {
        if (THUNDER_FRUIT_CHESTS.contains(event.getName())) {
            LootCondition[] conditions = new LootCondition[0];
            String name = DelightoFlightLegacy.ID + ":copper_thunder_fruit";
            LootFunction count = new SetCount(conditions, new RandomValueRange(1, 3));
            LootEntry fruit = new LootEntryItem(FlightContent.stack("copper_thunder_fruit").getItem(), 1, 0,
                new LootFunction[] {count}, conditions, name);
            event.getTable().addPool(new LootPool(new LootEntry[] {fruit}, conditions,
                new RandomValueRange(1), new RandomValueRange(0), name));
        }
    }

    @SubscribeEvent
    public static void phantomWing(LivingDropsEvent event) {
        if (!PHANTOM.equals(EntityList.getKey(event.getEntityLiving()))) {
            return;
        }
        event.getDrops().removeIf(drop -> MEMBRANE.equals(drop.getItem().getItem().getRegistryName()));
        Random random = event.getEntityLiving().getRNG();
        int count = random.nextInt(2) + random.nextInt(event.getLootingLevel() + 1);
        if (count > 0) {
            ItemStack wing = FlightContent.stack("phantom_wing");
            wing.setCount(count);
            event.getDrops().add(new net.minecraft.entity.item.EntityItem(event.getEntityLiving().world,
                event.getEntityLiving().posX, event.getEntityLiving().posY, event.getEntityLiving().posZ, wing));
        }
    }

    public static boolean piglinLikes(ItemStack item) {
        ResourceLocation id = item.getItem().getRegistryName();
        return id != null && DelightoFlightLegacy.ID.equals(id.getResourceDomain())
            && ("golden_apple_cotton_candy".equals(id.getResourcePath())
                || "enchanted_golden_apple_cotton_candy".equals(id.getResourcePath()));
    }

    private static ResourceLocation future(String path) {
        return new ResourceLocation("farmers_future_delight", path);
    }
}
