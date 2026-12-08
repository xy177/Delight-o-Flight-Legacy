package com.xy177.delightoflightlegacy;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Map;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.village.MerchantRecipe;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.VillagerRegistry.VillagerCareer;
import xy177.farmersfuturedelight.common.FFDConfig;
import xy177.farmersfuturedelight.common.registry.FFDVillagerHomes;
import xy177.farmersfuturedelight.common.registry.FFDVillagerRestocking;

@Mod.EventBusSubscriber(modid = DelightoFlightLegacy.ID)
public final class FlightVillagers {
    private static final String COMFORTABLE = "delighto_flight:comfortable";
    private static final String BOOK_TRADE = "delighto_flight:butcher/4/cook_book";

    static void registerClassicTrade() {
        if (FFDConfig.modernVillagerSystem) {
            return;
        }
        VillagerCareer butcher = ForgeRegistries.VILLAGER_PROFESSIONS.getValue(new ResourceLocation("butcher")).getCareer(0);
        int lastTier = 0;
        while (butcher.getTrades(lastTier) != null) {
            lastTier++;
        }
        butcher.addTrade(lastTier, (merchant, trades, random) -> trades.add(new MerchantRecipe(
            new ItemStack(Items.EMERALD, 10), ItemStack.EMPTY, FlightContent.stack("cook_book"), 0, 6)));
    }

    public static void addBookTrade(Map<String, JsonObject> levels) {
        JsonObject level = levels.get("butcher/level_4");
        if (level == null) {
            return;
        }
        for (JsonElement trade : level.getAsJsonArray("trades")) {
            if (BOOK_TRADE.equals(trade.getAsJsonObject().get("id").getAsString())) {
                return;
            }
        }
        JsonObject book = new JsonParser().parse("{\"id\":\"" + BOOK_TRADE + "\",\"definition\":{"
            + "\"wants\":{\"id\":\"minecraft:emerald\",\"count\":10},"
            + "\"gives\":{\"id\":\"delighto_flight:cook_book\"},"
            + "\"max_uses\":6,\"reputation_discount\":0.05,\"xp\":6}}").getAsJsonObject();
        level.getAsJsonArray("trades").add(book);
    }

    @SubscribeEvent
    public static void recordSleep(LivingUpdateEvent event) {
        if (!FFDConfig.modernVillagerSystem || event.getEntityLiving().world.isRemote
            || !(event.getEntityLiving() instanceof EntityVillager)) {
            return;
        }
        EntityVillager villager = (EntityVillager) event.getEntityLiving();
        if (!FFDVillagerHomes.isSleeping(villager) || villager.getEntityData().getBoolean(COMFORTABLE)) {
            return;
        }
        BlockPos bed = FFDVillagerHomes.getHome(villager);
        if (bed != null && villager.world.getBlockState(bed).getBlock() == FlightContent.SILK_BED) {
            villager.getEntityData().setBoolean(COMFORTABLE, true);
            FFDVillagerRestocking.refreshPrices(villager);
        }
    }

    public static int discount(int price, EntityVillager villager) {
        return villager.getEntityData().getBoolean(COMFORTABLE) ? price - 2 : price;
    }
}
