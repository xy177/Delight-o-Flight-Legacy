package com.xy177.delightoflightlegacy;

import com.wdcftgg.farmersdelightlegacy.common.block.BlockRichSoil;
import com.wdcftgg.farmersdelightlegacy.common.block.BlockRichSoilFarmland;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.IGrowable;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.passive.EntityParrot;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.stats.StatList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.oredict.OreDictionary;
import xy177.farmersfuturedelight.common.block.BlockFutureCauldron;
import xy177.farmersfuturedelight.core.FFDHeightHooks;

@Mod.EventBusSubscriber(modid = DelightoFlightLegacy.ID)
public final class FlightClimate {
    private static final String SOIL_STRUCK = "FlightSoilStruck";
    private static final ResourceLocation PITCHER = new ResourceLocation("farmers_future_delight", "pitcher_pod");

    static Block dependencyBlock(String mod, String id) {
        return Block.REGISTRY.getObject(new ResourceLocation(mod, id));
    }

    static boolean isShears(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() == Items.SHEARS) {
            return true;
        }
        for (int id : OreDictionary.getOreIDs(stack)) {
            if ("toolShears".equals(OreDictionary.getOreName(id))) {
                return true;
            }
        }
        return false;
    }

    public static void cauldron(World world, BlockPos pos, IBlockState state, Random random) {
        if (world.isRemote || pos.getY() <= 192 || pos.getY() >= FFDHeightHooks.maxYExclusive(world) - 1
            || !world.isAirBlock(pos.up()) || !world.canSeeSky(pos)) {
            return;
        }
        int level = state.getValue(BlockCauldron.LEVEL);
        if (level == 0) {
            return;
        }
        Block dripstone = dependencyBlock("farmers_future_delight", "pointed_dripstone");
        for (int height = 2; height <= 11; height++) {
            IBlockState above = world.getBlockState(pos.up(height));
            if (above.getBlock() == dripstone && dripstone != Blocks.AIR) {
                return;
            }
            if (above.isFullCube()) {
                break;
            }
        }
        world.setBlockState(pos.up(), FlightContent.CLOUD.getDefaultState(), 3);
        if (random.nextInt(10) == 0) {
            if (state.getBlock() instanceof BlockFutureCauldron && level == 1) {
                world.setBlockState(pos, Blocks.CAULDRON.getDefaultState(), 3);
            } else {
                ((BlockCauldron) state.getBlock()).setWaterLevel(world, pos, state, level - 1);
            }
        }
    }

    @SubscribeEvent
    public static void lightning(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) {
            return;
        }
        for (Entity entity : event.world.weatherEffects) {
            if (entity instanceof EntityLightningBolt && !entity.getEntityData().getBoolean(SOIL_STRUCK)) {
                entity.getEntityData().setBoolean(SOIL_STRUCK, true);
                Block rich = dependencyBlock("farmersdelight", "rich_soil");
                Block farmland = dependencyBlock("farmersdelight", "rich_soil_farmland");
                for (BlockPos.MutableBlockPos pos : BlockPos.getAllInBoxMutable(entity.getPosition().add(-3, -1, -3),
                    entity.getPosition().add(3, 1, 3))) {
                    IBlockState state = event.world.getBlockState(pos);
                    if (state.getBlock() == rich) {
                        event.world.setBlockState(pos, FlightContent.WEATHER_SOIL.getDefaultState(), 3);
                    } else if (state.getBlock() == farmland) {
                        event.world.setBlockState(pos, FlightContent.WEATHER_FARMLAND.getDefaultState(), 3);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void struck(EntityStruckByLightningEvent event) {
        if (event.getEntity() instanceof EntityPlayer && !event.getEntity().world.isRemote) {
            EntityPlayer player = (EntityPlayer) event.getEntity();
            int seeds = 0;
            for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
                ItemStack stack = player.inventory.getStackInSlot(slot);
                if (!stack.isEmpty() && PITCHER.equals(stack.getItem().getRegistryName())) {
                    stack.shrink(1);
                    seeds++;
                }
            }
            while (seeds-- > 0) {
                ItemHandlerHelper.giveItemToPlayer(player, FlightContent.stack("thunder_fruit_seeds"));
            }
        }
    }

    @SubscribeEvent
    public static void feed(PlayerInteractEvent.EntityInteract event) {
        ItemStack held = event.getItemStack();
        Entity target = event.getTarget();
        if (held.isEmpty()) {
            return;
        }
        String item = held.getItem().getRegistryName().toString();
        if ("delighto_flight:copper_thunder_fruit".equals(item)
            && (target instanceof EntityCreeper || target instanceof EntityVillager)
            && target.world.canSeeSky(target.getPosition())) {
            if (!target.world.isRemote) {
                target.world.addWeatherEffect(new EntityLightningBolt(target.world, target.posX, target.posY, target.posZ, false));
                held.shrink(1);
            }
        } else if (held.getItem() instanceof BirdFeed && target instanceof EntityParrot
            && ((EntityParrot) target).isTamed() && target.isEntityAlive()) {
            if (!target.world.isRemote) {
                EntityParrot bird = (EntityParrot) target;
                bird.setHealth(bird.getMaxHealth());
                bird.addPotionEffect(new PotionEffect(FlightEffects.TURBULENCE, 6000));
                target.world.playSound(null, target.getPosition(), SoundEvents.ENTITY_PARROT_EAT, SoundCategory.PLAYERS, .8F, .8F);
                if (!event.getEntityPlayer().isCreative()) {
                    held.shrink(1);
                }
            }
        } else {
            return;
        }
        event.setCancellationResult(EnumActionResult.SUCCESS);
        event.setCanceled(true);
    }

    static final class Cloud extends Block {
        private static final AxisAlignedBB COLLISION = new AxisAlignedBB(0, 0, 0, 1, .75, 1);

        Cloud() {
            super(Material.CLOTH);
            setHardness(.2F);
            setLightOpacity(0);
            setSoundType(SoundType.CLOTH);
        }

        @Override
        public boolean isOpaqueCube(IBlockState state) {
            return false;
        }

        @Override
        public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
            return world.getBlockState(pos.offset(side)).getBlock() != this && super.shouldSideBeRendered(state, world, pos, side);
        }

        @Override
        public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
            return COLLISION;
        }

        @Override
        public void onFallenUpon(World world, BlockPos pos, Entity entity, float distance) {
            entity.fall(distance, .1F);
        }

        @Override
        public void onEntityCollidedWithBlock(World world, BlockPos pos, IBlockState state, Entity entity) {
            if (entity instanceof EntityLivingBase) {
                entity.fallDistance = 0;
                if (entity.motionY < 0) {
                    entity.motionY *= .001;
                }
            }
        }
    }

    static final class WeatherSoil extends BlockRichSoil {
        @Override
        public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                        EnumFacing face, float x, float y, float z) {
            ItemStack held = player.getHeldItem(hand);
            if (face != EnumFacing.DOWN && world.isAirBlock(pos.up())
                && (held.getItem() instanceof net.minecraft.item.ItemHoe || held.getItem().getToolClasses(held).contains("hoe"))) {
                if (!world.isRemote) {
                    world.setBlockState(pos, FlightContent.WEATHER_FARMLAND.getDefaultState(), 3);
                    held.damageItem(1, player);
                }
                world.playSound(player, pos, SoundEvents.ITEM_HOE_TILL, SoundCategory.BLOCKS, 1, 1);
                return true;
            }
            return super.onBlockActivated(world, pos, state, player, hand, face, x, y, z);
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            Block above = world.getBlockState(pos.up()).getBlock();
            if (above == Blocks.RED_MUSHROOM || above == Blocks.BROWN_MUSHROOM) {
                world.setBlockState(pos.up(), FlightContent.COLONY.getDefaultState(), 3);
                return;
            }
            super.updateTick(world, pos, state, random);
        }
    }

    static final class WeatherFarmland extends BlockRichSoilFarmland {
        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            BlockPos cropPos = pos.up();
            IBlockState crop = world.getBlockState(cropPos);
            if (crop.getBlock() instanceof ThunderVine && crop.getValue(ThunderVine.STAGE) < 3
                && ForgeHooks.onCropsGrowPre(world, cropPos, crop, random.nextInt(10) == 0)) {
                world.setBlockState(cropPos, crop.withProperty(ThunderVine.STAGE, crop.getValue(ThunderVine.STAGE) + 1), 2);
                Block ordinary = dependencyBlock("farmersdelight", "rich_soil_farmland");
                world.setBlockState(pos, ordinary.getDefaultState(), 3);
                ForgeHooks.onCropsGrowPost(world, cropPos, crop, world.getBlockState(cropPos));
            }
            super.updateTick(world, pos, world.getBlockState(pos), random);
        }
    }

    static final class ThunderVine extends BlockCrops {
        static final PropertyInteger STAGE = PropertyInteger.create("age", 0, 3);

        @Override
        protected PropertyInteger getAgeProperty() {
            return STAGE;
        }

        @Override
        public int getMaxAge() {
            return 3;
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, STAGE);
        }

        @Override
        protected boolean canSustainBush(IBlockState state) {
            return state.getBlock() == FlightContent.WEATHER_FARMLAND || state.getBlock() == dependencyBlock("farmersdelight", "rich_soil_farmland");
        }

        @Override
        protected Item getSeed() {
            return FlightContent.stack("thunder_fruit_seeds").getItem();
        }

        @Override
        protected Item getCrop() {
            return FlightContent.stack("thunder_fruit").getItem();
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            if (!canBlockStay(world, pos, state)) {
                checkAndDropBlock(world, pos, state);
                return;
            }
            int age = getAge(state);
            if (age < 3 && world.isThundering() && world.canSeeSky(pos) && ForgeHooks.onCropsGrowPre(world, pos, state, random.nextInt(4) == 0)) {
                world.setBlockState(pos, withAge(age + 1), 2);
                ForgeHooks.onCropsGrowPost(world, pos, state, world.getBlockState(pos));
            }
        }

        @Override
        public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean client) {
            return false;
        }

        @Override
        public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                        EnumFacing face, float x, float y, float z) {
            if (getAge(state) < 3) {
                return false;
            }
            if (!world.isRemote) {
                spawnAsEntity(world, pos, FlightContent.stack("thunder_fruit"));
                world.setBlockState(pos, withAge(0), 2);
            }
            return true;
        }

        @Override
        public void onEntityCollidedWithBlock(World world, BlockPos pos, IBlockState state, Entity entity) {
            if (!world.isRemote && getAge(state) == 3 && entity instanceof EntityLivingBase && !((EntityLivingBase) entity).isPotionActive(FlightEffects.ARC)) {
                entity.attackEntityFrom(FlightEffects.SHOCK, 1);
            }
        }
    }

    static final class Cloudshroom extends BlockBush {
        Cloudshroom() {
            setSoundType(SoundType.PLANT);
        }

        @Override
        public BlockRenderLayer getBlockLayer() {
            return BlockRenderLayer.CUTOUT;
        }
    }

    static final class Colony extends BlockBush implements IGrowable {
        static final PropertyInteger AGE = PropertyInteger.create("age", 0, 3);
        static final PropertyInteger WEATHER = PropertyInteger.create("weather", 0, 2);

        Colony() {
            setTickRandomly(true);
            setDefaultState(blockState.getBaseState().withProperty(AGE, 0).withProperty(WEATHER, 0));
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, AGE, WEATHER);
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(AGE) | state.getValue(WEATHER) << 2;
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(AGE, meta & 3).withProperty(WEATHER, Math.min(meta >> 2, 2));
        }

        @Override
        protected boolean canSustainBush(IBlockState state) {
            return state.getBlock() == FlightContent.WEATHER_SOIL || super.canSustainBush(state);
        }

        @Override
        public BlockRenderLayer getBlockLayer() {
            return BlockRenderLayer.CUTOUT;
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            super.updateTick(world, pos, state, random);
            if (world.getBlockState(pos).getBlock() == this) {
                int age = state.getValue(AGE);
                if (age < 3 && ForgeHooks.onCropsGrowPre(world, pos, state, random.nextInt(5) == 0)) {
                    IBlockState next = state.withProperty(AGE, age + 1);
                    world.setBlockState(pos, next, 2);
                    ForgeHooks.onCropsGrowPost(world, pos, state, next);
                }
            }
        }

        @Override
        public boolean hasTileEntity(IBlockState state) {
            return true;
        }

        @Override
        public TileEntity createTileEntity(World world, IBlockState state) {
            return new ColonyTile();
        }

        @Override
        public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                        EnumFacing face, float x, float y, float z) {
            ItemStack held = player.getHeldItem(hand);
            int age = state.getValue(AGE);
            if (age == 0 || !isShears(held)) {
                return false;
            }
            if (!world.isRemote) {
                spawnAsEntity(world, pos, mushrooms(state, 1));
                world.playSound(null, pos, SoundEvents.ENTITY_MOOSHROOM_SHEAR, SoundCategory.BLOCKS, 1, 1);
                world.setBlockState(pos, state.withProperty(AGE, age - 1), 2);
                held.damageItem(1, player);
            }
            return true;
        }

        @Override
        public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
            return FlightContent.stack("clear_cloudshroom");
        }

        @Override
        public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
            drops.add(mushrooms(state, state.getValue(AGE) + 2));
        }

        @Override
        public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state, TileEntity tile, ItemStack tool) {
            if (state.getValue(AGE) != 3 || !isShears(tool)) {
                super.harvestBlock(world, player, pos, state, tile, tool);
                return;
            }

            player.addStat(StatList.getBlockStats(this));
            player.addExhaustion(.005F);
            NonNullList<ItemStack> drops = NonNullList.create();
            drops.add(new ItemStack(this));
            int fortune = EnchantmentHelper.getEnchantmentLevel(Enchantments.FORTUNE, tool);
            float chance = ForgeEventFactory.fireBlockHarvesting(drops, world, pos, state, fortune, 1, false, player);
            for (ItemStack drop : drops) {
                if (world.rand.nextFloat() <= chance) {
                    spawnAsEntity(world, pos, drop);
                }
            }
        }

        private ItemStack mushrooms(IBlockState state, int count) {
            int weather = state.getValue(WEATHER);
            String type = weather == 2 ? "thunder" : weather == 1 ? "rainy" : "clear";
            ItemStack stack = FlightContent.stack(type + "_cloudshroom");
            stack.setCount(count);
            return stack;
        }

        @Override
        public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean client) {
            return state.getValue(AGE) < 3;
        }

        @Override
        public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
            return true;
        }

        @Override
        public void grow(World world, Random random, BlockPos pos, IBlockState state) {
            if (canGrow(world, pos, state, false)) {
                world.setBlockState(pos, state.cycleProperty(AGE), 2);
            }
        }
    }

    public static final class ColonyTile extends TileEntity implements ITickable {
        @Override
        public void update() {
            if (world.isRemote) {
                return;
            }
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() == FlightContent.COLONY) {
                int weather = world.isThundering() ? 2 : world.isRaining() ? 1 : 0;
                if (state.getValue(Colony.WEATHER) != weather) {
                    world.setBlockState(pos, state.withProperty(Colony.WEATHER, weather), 2);
                }
            }
        }

        @Override
        public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
            return oldState.getBlock() != newState.getBlock();
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
            if (world != null && world.getBlockState(pos).getBlock() == FlightContent.COLONY) {
                tag.setInteger("Weather", world.getBlockState(pos).getValue(Colony.WEATHER));
            }
            return tag;
        }
    }

    static final class BirdFeed extends Item {
        BirdFeed() {
            setMaxStackSize(16);
        }
    }

    private FlightClimate() {
    }
}
