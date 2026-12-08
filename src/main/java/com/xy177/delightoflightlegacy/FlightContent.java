package com.xy177.delightoflightlegacy;

import com.wdcftgg.farmersdelightlegacy.common.block.BlockPie;
import java.util.Scanner;
import java.util.function.Supplier;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.GameRegistry;

@Mod.EventBusSubscriber(modid = DelightoFlightLegacy.ID)
public final class FlightContent {
    private static final ResourceLocation AEROLOPE_ID = DelightoFlightLegacy.id("aerolope");
    private static final CreativeTabs TAB = new CreativeTabs(DelightoFlightLegacy.ID) {
        @Override
        public ItemStack getTabIconItem() {
            return stack("cloud_silk");
        }

        @Override
        public void displayAllRelevantItems(NonNullList<ItemStack> stacks) {
            try (Scanner order = new Scanner(FlightContent.class.getResourceAsStream("/flight_creative_order.txt"), "UTF-8")) {
                while (order.hasNextLine()) {
                    String entry = order.nextLine();
                    ItemStack stack = "minecraft:spawn_egg".equals(entry) ? aerolopeEgg() : stack(entry);
                    if (!stack.isEmpty()) {
                        stacks.add(stack);
                    }
                }
            }
        }
    };

    public static final Block MACHINE = named("cotton_candy_machine", new CottonCandyMachine());
    static final Block MOONCAKE_SKIN = named("raw_moon_cake_skin", new Mooncake(Mooncake.Stage.SKIN));
    static final Block RAW_MOONCAKE = named("raw_gaint_rabbish_moon_cake", new Mooncake(Mooncake.Stage.RAW));
    static final Block COOKED_MOONCAKE = named("gaint_rabbish_moon_cake", new Mooncake(Mooncake.Stage.COOKED));
    static final Block CLOUD = named("cloud", new FlightClimate.Cloud());
    public static final CloudberryBush CLOUD_BUSH = named("cloud_berry_bush", new CloudberryBush());
    static final Block SILK_BED = named("cloud_silk_bed", new CloudSilkBed());
    static final Block WEATHER_SOIL = named("weather_soil", new FlightClimate.WeatherSoil());
    static final Block WEATHER_FARMLAND = named("weather_soil_farmland", new FlightClimate.WeatherFarmland());
    static final Block COLONY = named("cloudshroom_colony", new FlightClimate.Colony());
    static final Block THUNDER_VINE = named("thunder_vine", new FlightClimate.ThunderVine());
    static final Block CLEAR_SHROOM = named("clear_cloudshroom", new FlightClimate.Cloudshroom());
    static final Block RAINY_SHROOM = named("rainy_cloudshroom", new FlightClimate.Cloudshroom());
    static final Block THUNDER_SHROOM = named("thunder_cloudshroom", new FlightClimate.Cloudshroom());
    static final Block MOON_CROP = named("moon_rabbish", new FlightCrops.MoonCarrot());
    static final Block MOONSHADE = named("moonshade", new FlightCrops.Moonshade());
    static final Block MOONSHADE_PETALS = named("moonshade_petals", new FlightCrops.Petals());
    static final Block CRESCENT_STEM = named("crescent_stem", new FlightCrops.CrescentStem());
    static final Block WAXING_MELON = named("waxing_crescent_silvermelon", new FlightCrops.Melon("waxing"));
    static final Block WANING_MELON = named("waning_crescent_silvermelon", new FlightCrops.Melon("waning"));
    static final Block MIXING_MELON = named("mixing_crescent_silvermelon", new FlightCrops.Melon("mixing"));
    static final Block VINE = named("astral_berry_vines", new FlightCrops.AstralVine(true));
    static final Block VINE_PLANT = named("astral_berry_vines_plant", new FlightCrops.AstralVine(false));
    static final Block ASTRAL_BAG = named("astral_berry_bag", new FlightCrops.AstralBag());
    static final Block PUDDING = named("celestial_pudding_block", new BlockPie("celestial_pudding_slice") {
        @Override
        public ItemStack getPieSlice() {
            return stack("celestial_pudding_slice");
        }
    });
    private static final Block[] BLOCKS = {
        MACHINE, MOONCAKE_SKIN, RAW_MOONCAKE, COOKED_MOONCAKE, CLOUD, CLOUD_BUSH, SILK_BED,
        WEATHER_SOIL, WEATHER_FARMLAND, COLONY, THUNDER_VINE, CLEAR_SHROOM, RAINY_SHROOM, THUNDER_SHROOM,
        MOON_CROP, MOONSHADE, MOONSHADE_PETALS, CRESCENT_STEM, WAXING_MELON, WANING_MELON, MIXING_MELON, VINE, VINE_PLANT, ASTRAL_BAG,
        PUDDING, named("cloud_silk_block", solid(Material.CLOTH, .8F, SoundType.CLOTH)),
        named("cloud_berry_bag", solid(Material.CLOTH, .8F, SoundType.CLOTH)),
        named("thunder_fruit_crate", solid(Material.WOOD, 2, SoundType.WOOD)),
        named("moon_rabbish_crate", solid(Material.WOOD, 2, SoundType.WOOD)),
        named("cloud_berry_pancake_tower", new FlightFeast("cloud_berry_pancake", null, .7F)),
        named("thunder_fruit_stew_block", new FlightFeast("thunder_fruit_stew", "minecraft:bowl", .6F,
            () -> new ItemStack(Items.BUCKET))),
        named("mushroom_hotpot_block", new FlightFeast("mushroom_hotpot", "minecraft:bowl", .6F,
            () -> new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("farmers_future_delight", "copper_ingot")), 4))),
        named("waning_crescent_jelly_block", new FlightFeast("waning_crescent_jelly_slice", null, .375F)),
        named("waxing_crescent_egg_soup_block", new FlightFeast("waxing_crescent_egg_soup", "minecraft:bowl", .625F,
            () -> ItemStack.EMPTY))
    };

    public static final Item CLOUD_BERRIES = named("cloud_berries", new CloudberryBush.Berries());
    static final Item MAGIC_CHEF_HAT = named("magic_chef_hat", new Item().setMaxStackSize(1));
    static final Item COOK_BOOK = named("cook_book", new CookBook());
    private static final Item[] ITEMS = {
        CLOUD_BERRIES, MAGIC_CHEF_HAT, COOK_BOOK,
        named("phantom_membrane_balloon", new PhantomBalloon.BalloonItem()),
        named("moon_rabbish", new FlightCrops.PlantFood(MOON_CROP, 4, .7F)),
        named("astral_berries", new FlightCrops.PlantFood(VINE, 2, .3F)),
        named("thunder_fruit_seeds", new net.minecraft.item.ItemSeeds(THUNDER_VINE, WEATHER_FARMLAND)),
        named("crescent_seeds", new FlightCrops.CrescentSeeds()),
        named("rabbish_mooncake_filling", new Item()),
        named("cloud_silk", new Item()),
        named("phantom_wing", new Item()),
        named("copper_thunder_fruit", new Item()),
        named("bird_feed", new FlightClimate.BirdFeed()),
        named("clear_horn", new Aerolope.Horn(0)),
        named("rainy_horn", new Aerolope.Horn(1)),
        named("thunder_horn", new Aerolope.Horn(2)),
        named("stardrop_heart", new Item()),
        named("hardcore_stardrop_heart", new Item())
    };

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        event.getRegistry().registerAll(BLOCKS);
        FlightLotus.registerBlocks(event.getRegistry());
        GameRegistry.registerTileEntity(CottonCandyMachine.SpinningTile.class, DelightoFlightLegacy.id("cotton_candy_machine"));
        GameRegistry.registerTileEntity(Mooncake.BakingTile.class, DelightoFlightLegacy.id("raw_gaint_rabbish_moon_cake"));
        GameRegistry.registerTileEntity(CloudSilkBed.CloudBedTile.class, DelightoFlightLegacy.id("cloud_silk_bed"));
        GameRegistry.registerTileEntity(FlightClimate.ColonyTile.class, DelightoFlightLegacy.id("cloudshroom_colony"));
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().registerAll(ITEMS);
        FlightFoods.register(event.getRegistry());
        FlightLotus.registerItems(event.getRegistry());
        for (Block block : BLOCKS) {
            if (block == CLOUD_BUSH || block == THUNDER_VINE || block == MOON_CROP || block == CRESCENT_STEM
                || block == VINE || block == VINE_PLANT) {
                continue;
            }
            String path = block == PUDDING ? "celestial_pudding" : block.getRegistryName().getResourcePath();
            Item item;
            if (block == SILK_BED) {
                item = new CloudSilkBed.BedItem();
            } else if (block == MOONSHADE_PETALS) {
                item = new FlightCrops.PetalItem();
            } else {
                item = new ItemBlock(block) {
                    @Override
                    public String getUnlocalizedName(ItemStack stack) {
                        return "item.delighto_flight." + path;
                    }
                };
            }
            if (block instanceof FlightFeast || block == PUDDING || block == COOKED_MOONCAKE) {
                item.setMaxStackSize(1);
            }
            event.getRegistry().register(named(path, item));
        }
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        event.getRegistry().registerAll(
            EntityEntryBuilder.create().entity(PhantomBalloon.class).id(DelightoFlightLegacy.id("phantom_membrane_balloon"), 0)
                .name("delighto_flight.phantom_membrane_balloon").tracker(64, 2, false).build(),
            EntityEntryBuilder.create().entity(Aerolope.class).id(AEROLOPE_ID, 1)
                .name("delighto_flight.aerolope").tracker(80, 3, true).egg(0xb7a6ba, 0x4a486f).build(),
            EntityEntryBuilder.create().entity(FlightCombat.MoonSlash.class).id(DelightoFlightLegacy.id("moon_slash"), 2)
                .name("delighto_flight.moon_slash").tracker(48, 1, false).build(),
            EntityEntryBuilder.create().entity(FlightCombat.Arc.class).id(DelightoFlightLegacy.id("electric_current"), 3)
                .name("delighto_flight.electric_current").tracker(64, 1, true).build(),
            EntityEntryBuilder.create().entity(IslandDisplayFrame.class).id(DelightoFlightLegacy.id("island_display_frame"), 4)
                .name("delighto_flight.island_display_frame").tracker(80, 10, false).build());
    }

    private static ItemStack aerolopeEgg() {
        ItemStack stack = new ItemStack(Items.SPAWN_EGG);
        ItemMonsterPlacer.applyEntityIdToItemStack(stack, AEROLOPE_ID);
        return stack;
    }

    static Block solid(Material material, float hardness, SoundType sound) {
        return new Block(material) {
            {
                setHardness(hardness);
                setSoundType(sound);
            }
        };
    }

    static <T extends Block> T named(String path, T block) {
        block.setRegistryName(DelightoFlightLegacy.id(path));
        block.setUnlocalizedName(DelightoFlightLegacy.ID + "." + path);
        return block;
    }

    static <T extends Item> T named(String path, T item) {
        item.setRegistryName(DelightoFlightLegacy.id(path));
        item.setUnlocalizedName(DelightoFlightLegacy.ID + "." + path);
        return item;
    }

    static ItemStack stack(String path) {
        ResourceLocation id = path.indexOf(':') < 0 ? DelightoFlightLegacy.id(path) : new ResourceLocation(path);
        Item item = ForgeRegistries.ITEMS.getValue(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    static final class Candy extends FlightFood {
        Candy(int hunger, Supplier<PotionEffect[]> effects) {
            super(hunger, .4F, Items.STICK, false, 32, effects);
            setAlwaysEdible();
        }

        @Override
        public EnumRarity getRarity(ItemStack stack) {
            return "enchanted_golden_apple_cotton_candy".equals(getRegistryName().getResourcePath()) ? EnumRarity.EPIC : super.getRarity(stack);
        }

        @Override
        public boolean hasEffect(ItemStack stack) {
            return getRarity(stack) == EnumRarity.EPIC || super.hasEffect(stack);
        }

        @Override
        protected void onFoodEaten(ItemStack stack, World world, EntityPlayer player) {
            super.onFoodEaten(stack, world, player);
            if (!world.isRemote && "chorus_fruit_cotton_candy".equals(getRegistryName().getResourcePath())) {
                FlightCrops.teleportLikeChorus(player);
            }
        }

        @Override
        public boolean onEntityItemUpdate(net.minecraft.entity.item.EntityItem entity) {
            if (!entity.world.isRemote && entity.isInWater() && !"astral_berry_cotton_candy".equals(getRegistryName().getResourcePath())) {
                entity.setItem(new ItemStack(Items.STICK, entity.getItem().getCount()));
            }
            return false;
        }
    }

    private FlightContent() {
    }
}
