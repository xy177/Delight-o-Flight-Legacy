package com.xy177.delightoflightlegacy;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.IGrowable;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.EnderTeleportEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@Mod.EventBusSubscriber(modid = DelightoFlightLegacy.ID)
public final class FlightCrops {
    private static final int ASTRAL_GLOW_INTERVAL = 20;

    private static boolean plantNight(World world) {
        return world.provider.hasSkyLight() && !world.isDaytime();
    }

    @SubscribeEvent
    public static void resumeAstralGlow(ChunkEvent.Load event) {
        World world = event.getWorld();
        if (world.isRemote) {
            return;
        }
        Chunk chunk = event.getChunk();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (ExtendedBlockStorage section : chunk.getBlockStorageArray()) {
            if (section == null || section.isEmpty()) {
                continue;
            }
            for (int index = 0; index < 4096; index++) {
                int x = index & 15;
                int y = index >> 8;
                int z = (index >> 4) & 15;
                Block block = section.get(x, y, z).getBlock();
                if (block instanceof AstralVine || block == FlightContent.ASTRAL_BAG) {
                    pos.setPos((chunk.x << 4) + x, section.getYLocation() + y, (chunk.z << 4) + z);
                    world.scheduleBlockUpdate(pos, block, ASTRAL_GLOW_INTERVAL, 0);
                }
            }
        }
    }

    static void teleportLikeChorus(EntityPlayer player) {
        World world = player.world;
        double x = player.posX;
        double y = player.posY;
        double z = player.posZ;
        for (int i = 0; i < 16; i++) {
            double nextX = x + (world.rand.nextDouble() - .5) * 16;
            double nextY = Math.max(0, Math.min(xy177.farmersfuturedelight.core.FFDHeightHooks.maxYExclusive(world) - 1, y + world.rand.nextInt(16) - 8));
            double nextZ = z + (world.rand.nextDouble() - .5) * 16;
            EnderTeleportEvent event = new EnderTeleportEvent(player, nextX, nextY, nextZ, 0);
            if (!MinecraftForge.EVENT_BUS.post(event) && player.attemptTeleport(event.getTargetX(), event.getTargetY(), event.getTargetZ())) {
                world.playSound(null, x, y, z, SoundEvents.ITEM_CHORUS_FRUIT_TELEPORT, SoundCategory.PLAYERS, 1, 1);
                player.playSound(SoundEvents.ITEM_CHORUS_FRUIT_TELEPORT, 1, 1);
                break;
            }
        }
    }

    static final class PlantFood extends ItemFood {
        private final Block plant;

        PlantFood(Block plant, int hunger, float saturation) {
            super(hunger, saturation, false);
            this.plant = plant;
        }

        @Override
        public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing side,
                                          float x, float y, float z) {
            BlockPos target = pos.offset(side);
            ItemStack held = player.getHeldItem(hand);
            boolean correctFace = plant == FlightContent.VINE ? side == EnumFacing.DOWN : side == EnumFacing.UP;
            if (!correctFace || !player.canPlayerEdit(target, side, held) || !world.isAirBlock(target)
                || !plant.canPlaceBlockAt(world, target)) {
                return EnumActionResult.PASS;
            }
            if (!world.isRemote) {
                world.setBlockState(target, plant.getDefaultState(), 3);
                if (!player.isCreative()) {
                    held.shrink(1);
                }
            }
            return EnumActionResult.SUCCESS;
        }
    }

    static final class MoonCarrot extends BlockCrops {
        private static final AxisAlignedBB[] BOXES = {box(.125), box(.25), box(.375), box(.5), box(.5625), box(.625), box(.6875), box(.75)};

        @Override
        protected Item getSeed() {
            return FlightContent.stack("moon_rabbish").getItem();
        }

        @Override
        protected Item getCrop() {
            return getSeed();
        }

        @Override
        public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
            return BOXES[getAge(state)];
        }

        @Override
        public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean client) {
            return FlightCombat.night(world) && super.canGrow(world, pos, state, client);
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            if (FlightCombat.night(world) && world.isAreaLoaded(pos, 1)) {
                int age = getAge(state);
                if (age < getMaxAge() && ForgeHooks.onCropsGrowPre(world, pos, state, random.nextInt(4) == 0)) {
                    world.setBlockState(pos, withAge(age + 1), 2);
                    ForgeHooks.onCropsGrowPost(world, pos, state, world.getBlockState(pos));
                }
            }
            checkAndDropBlock(world, pos, state);
        }
    }

    private static AxisAlignedBB box(double height) {
        return new AxisAlignedBB(0, 0, 0, 1, height, 1);
    }

    static final class Moonshade extends BlockBush {
        Moonshade() {
            setTickRandomly(true);
            setSoundType(SoundType.PLANT);
        }

        @Override
        protected boolean canSustainBush(IBlockState state) {
            return state.getBlock() == Blocks.NETHERRACK || super.canSustainBush(state);
        }

        @Override
        public BlockRenderLayer getBlockLayer() {
            return BlockRenderLayer.CUTOUT;
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            super.updateTick(world, pos, state, random);
            if (!plantNight(world) || random.nextInt(6) != 0) {
                return;
            }
            for (int attempt = 0; attempt < 4; attempt++) {
                BlockPos target = pos.add(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
                IBlockState current = world.getBlockState(target);
                if (current.getBlock() == FlightContent.MOONSHADE_PETALS) {
                    int amount = current.getValue(Petals.AMOUNT);
                    if (amount < Petals.MAX_AMOUNT) {
                        world.setBlockState(target, current.withProperty(Petals.AMOUNT, amount + 1), 2);
                        return;
                    }
                } else if (world.isAirBlock(target) && FlightContent.MOONSHADE_PETALS.canPlaceBlockAt(world, target)) {
                    world.setBlockState(target, FlightContent.MOONSHADE_PETALS.getDefaultState()
                        .withProperty(BlockHorizontal.FACING, EnumFacing.getHorizontal(random.nextInt(4))), 2);
                    return;
                }
            }
        }
    }

    static final class Petals extends BlockBush {
        static final int MAX_AMOUNT = 4;
        static final PropertyInteger AMOUNT = PropertyInteger.create("flower_amount", 1, MAX_AMOUNT);
        private static final double HEIGHT = 3.0 / 16;
        private static final AxisAlignedBB[] QUADRANTS = {
            new AxisAlignedBB(.5, 0, .5, 1, HEIGHT, 1),
            new AxisAlignedBB(.5, 0, 0, 1, HEIGHT, .5),
            new AxisAlignedBB(0, 0, 0, .5, HEIGHT, .5),
            new AxisAlignedBB(0, 0, .5, .5, HEIGHT, 1)
        };
        private static final AxisAlignedBB FULL_SHAPE = box(HEIGHT);

        Petals() {
            setDefaultState(blockState.getBaseState().withProperty(AMOUNT, 1).withProperty(BlockHorizontal.FACING, EnumFacing.NORTH));
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, AMOUNT, BlockHorizontal.FACING);
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(AMOUNT) - 1 | state.getValue(BlockHorizontal.FACING).getHorizontalIndex() << 2;
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(AMOUNT, (meta & 3) + 1).withProperty(BlockHorizontal.FACING, EnumFacing.getHorizontal(meta >> 2));
        }

        @Override
        public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing side, float hitX, float hitY,
                                                float hitZ, int meta, EntityLivingBase placer, EnumHand hand) {
            return getDefaultState().withProperty(BlockHorizontal.FACING, placer.getHorizontalFacing().getOpposite());
        }

        static AxisAlignedBB quadrant(IBlockState state, int offset) {
            int facing = state.getValue(BlockHorizontal.FACING).getHorizontalIndex();
            return QUADRANTS[Math.floorMod(offset - facing, QUADRANTS.length)];
        }

        @Override
        public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
            int amount = state.getValue(AMOUNT);
            if (amount == 1) {
                return quadrant(state, 0);
            }
            return amount == 2 ? quadrant(state, 0).union(quadrant(state, 1)) : FULL_SHAPE;
        }

        @Override
        public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start, Vec3d end) {
            if (state.getValue(AMOUNT) != 3) {
                return super.collisionRayTrace(state, world, pos, start, end);
            }
            RayTraceResult first = rayTrace(pos, start, end, quadrant(state, 0).union(quadrant(state, 1)));
            RayTraceResult second = rayTrace(pos, start, end, quadrant(state, 2));
            if (first == null) {
                return second;
            }
            return second == null || start.squareDistanceTo(first.hitVec) <= start.squareDistanceTo(second.hitVec) ? first : second;
        }

        @Override
        public int quantityDropped(IBlockState state, int fortune, Random random) {
            return state.getValue(AMOUNT);
        }

        @Override
        public BlockRenderLayer getBlockLayer() {
            return BlockRenderLayer.CUTOUT;
        }
    }

    static final class PetalItem extends ItemBlock {
        PetalItem() {
            super(FlightContent.MOONSHADE_PETALS);
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            return "item.delighto_flight.moonshade_petals";
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side, EntityPlayer player, ItemStack stack) {
            BlockPos target = stackingTarget(world, pos, side, player);
            return target == null ? super.canPlaceBlockOnSide(world, pos, side, player, stack)
                : player.canPlayerEdit(target, side, stack);
        }

        @Override
        public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing side,
                                          float x, float y, float z) {
            BlockPos target = stackingTarget(world, pos, side, player);
            if (target == null) {
                return super.onItemUse(player, world, pos, hand, side, x, y, z);
            }
            ItemStack held = player.getHeldItem(hand);
            if (held.isEmpty() || !player.canPlayerEdit(target, side, held)) {
                return EnumActionResult.FAIL;
            }
            IBlockState state = world.getBlockState(target);
            IBlockState next = state.withProperty(Petals.AMOUNT, state.getValue(Petals.AMOUNT) + 1);
            if (!placeBlockAt(held, player, world, target, side, x, y, z, next)) {
                return EnumActionResult.FAIL;
            }
            SoundType sound = getBlock().getSoundType(next, world, target, player);
            world.playSound(player, target, sound.getPlaceSound(), SoundCategory.BLOCKS,
                (sound.getVolume() + 1) / 2, sound.getPitch() * .8F);
            if (!player.isCreative()) {
                held.shrink(1);
            }
            return EnumActionResult.SUCCESS;
        }

        private BlockPos stackingTarget(World world, BlockPos pos, EnumFacing side, EntityPlayer player) {
            if (player.isSneaking()) {
                return null;
            }
            IBlockState clicked = world.getBlockState(pos);
            if (canStack(clicked)) {
                return pos;
            }
            if (clicked.getBlock().isReplaceable(world, pos)) {
                return null;
            }
            BlockPos adjacent = pos.offset(side);
            return canStack(world.getBlockState(adjacent)) ? adjacent : null;
        }

        private boolean canStack(IBlockState state) {
            return state.getBlock() == getBlock() && state.getValue(Petals.AMOUNT) < Petals.MAX_AMOUNT;
        }
    }

    enum Connection implements IStringSerializable {
        NONE("none"), UP("up"), DOWN("down"), BOTH("both");

        private final String name;

        Connection(String name) {
            this.name = name;
        }

        @Override
        public String getName() {
            return name;
        }
    }

    static final class CrescentStem extends BlockBush implements IGrowable {
        private static final PropertyInteger STAGE = PropertyInteger.create("age", 0, 3);
        private static final PropertyEnum<Connection> CONNECTION = PropertyEnum.create("connection", Connection.class);

        CrescentStem() {
            setTickRandomly(true);
            setDefaultState(blockState.getBaseState().withProperty(STAGE, 0)
                .withProperty(BlockHorizontal.FACING, EnumFacing.NORTH).withProperty(CONNECTION, Connection.NONE));
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, STAGE, BlockHorizontal.FACING, CONNECTION);
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(STAGE) | state.getValue(BlockHorizontal.FACING).getHorizontalIndex() << 2;
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(STAGE, meta & 3).withProperty(BlockHorizontal.FACING, EnumFacing.getHorizontal(meta >> 2));
        }

        @Override
        public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
            boolean up = fruitAbove(world.getBlockState(pos.up()).getBlock());
            boolean down = fruitBelow(world.getBlockState(pos.down()).getBlock());
            return state.withProperty(CONNECTION, Connection.values()[(up ? 1 : 0) + (down ? 2 : 0)]);
        }

        private boolean fruitAbove(Block block) {
            return block == FlightContent.WAXING_MELON || block == FlightContent.MIXING_MELON;
        }

        private boolean fruitBelow(Block block) {
            return block == FlightContent.WANING_MELON || block == FlightContent.MIXING_MELON;
        }

        boolean attaches(World world, BlockPos pos, EnumFacing direction) {
            IBlockState soil = world.getBlockState(pos.offset(direction.getOpposite()));
            return soil.getBlock() == Blocks.DIRT || soil.getBlock() == Blocks.GRASS || soil.getBlock() == Blocks.FARMLAND
                || soil.getBlock() == FlightContent.WEATHER_SOIL || soil.getBlock() == FlightContent.WEATHER_FARMLAND
                || soil.getBlock() instanceof com.wdcftgg.farmersdelightlegacy.common.block.BlockRichSoil
                || soil.getBlock() instanceof com.wdcftgg.farmersdelightlegacy.common.block.BlockRichSoilFarmland;
        }

        @Override
        public boolean canBlockStay(World world, BlockPos pos, IBlockState state) {
            return attaches(world, pos, state.getValue(BlockHorizontal.FACING));
        }

        @Override
        public Item getItemDropped(IBlockState state, Random random, int fortune) {
            return FlightContent.stack("crescent_seeds").getItem();
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            if (!canBlockStay(world, pos, state)) {
                checkAndDropBlock(world, pos, state);
                return;
            }
            if (!(FlightCombat.night(world) && ForgeHooks.onCropsGrowPre(world, pos, state, random.nextInt(4) == 0))) {
                return;
            }
            int age = state.getValue(STAGE);
            if (age < 3) {
                world.setBlockState(pos, state.withProperty(STAGE, age + 1), 2);
            } else {
                boolean up = fruitAbove(world.getBlockState(pos.up()).getBlock());
                boolean down = fruitBelow(world.getBlockState(pos.down()).getBlock());
                if (up && down) {
                    return;
                }
                boolean growUp = !up && (down || random.nextBoolean());
                BlockPos target = growUp ? pos.up() : pos.down();
                if (world.isAirBlock(target)) {
                    Block fruit = growUp ? FlightContent.WAXING_MELON : FlightContent.WANING_MELON;
                    world.setBlockState(target, fruit.getDefaultState(), 3);
                } else if (world.getBlockState(target).getBlock() == (growUp ? FlightContent.WANING_MELON : FlightContent.WAXING_MELON)) {
                    world.setBlockState(target, FlightContent.MIXING_MELON.getDefaultState(), 3);
                }
            }
            ForgeHooks.onCropsGrowPost(world, pos, state, world.getBlockState(pos));
        }

        @Override
        public BlockRenderLayer getBlockLayer() {
            return BlockRenderLayer.CUTOUT;
        }

        @Override
        public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean client) {
            return state.getValue(STAGE) < 3;
        }

        @Override
        public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
            return true;
        }

        @Override
        public void grow(World world, Random random, BlockPos pos, IBlockState state) {
            world.setBlockState(pos, state.withProperty(STAGE, Math.min(3, state.getValue(STAGE) + 1 + random.nextInt(2))), 2);
        }
    }

    static final class CrescentSeeds extends Item {
        @Override
        public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos soil, EnumHand hand,
                                          EnumFacing face, float x, float y, float z) {
            if (face.getAxis() == EnumFacing.Axis.Y) {
                return EnumActionResult.PASS;
            }
            CrescentStem stem = (CrescentStem) FlightContent.CRESCENT_STEM;
            BlockPos pos = soil.offset(face);
            ItemStack stack = player.getHeldItem(hand);
            if (!world.isAirBlock(pos) || !player.canPlayerEdit(pos, face, stack) || !stem.attaches(world, pos, face)) {
                return EnumActionResult.FAIL;
            }
            if (!world.isRemote) {
                world.setBlockState(pos, stem.getDefaultState().withProperty(BlockHorizontal.FACING, face), 3);
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
            }
            return EnumActionResult.SUCCESS;
        }
    }

    static final class Melon extends Block {
        private final String phase;

        Melon(String phase) {
            super(Material.GOURD);
            this.phase = phase;
            setHardness(1);
            setSoundType(SoundType.WOOD);
        }

        @Override
        public void getDrops(net.minecraft.util.NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
            Random random = world instanceof World ? ((World) world).rand : RANDOM;
            int amount = Math.min(9, 3 + random.nextInt(5) + random.nextInt(fortune + 1));
            if ("mixing".equals(phase)) {
                ItemStack waxing = FlightContent.stack("waxing_crescent_silvermelon_slice");
                ItemStack waning = FlightContent.stack("waning_crescent_silvermelon_slice");
                waxing.setCount(amount / 2);
                waning.setCount(amount - amount / 2);
                drops.add(waxing);
                drops.add(waning);
            } else {
                ItemStack slice = FlightContent.stack(phase + "_crescent_silvermelon_slice");
                slice.setCount(amount);
                drops.add(slice);
            }
        }

        @Override
        protected boolean canSilkHarvest() {
            return true;
        }
    }

    static final class AstralVine extends BlockBush implements IGrowable {
        private static final PropertyBool BERRIES = PropertyBool.create("berries");
        private static final PropertyBool GLOW = PropertyBool.create("glow");
        private static final PropertyBool TIP = PropertyBool.create("tip");
        private final boolean grows;

        AstralVine(boolean grows) {
            this.grows = grows;
            setDefaultState(blockState.getBaseState().withProperty(BERRIES, false).withProperty(GLOW, false).withProperty(TIP, grows));
            setTickRandomly(grows);
            setSoundType(SoundType.PLANT);
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, BERRIES, GLOW, TIP);
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return (state.getValue(BERRIES) ? 1 : 0) | (state.getValue(GLOW) ? 2 : 0);
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(BERRIES, (meta & 1) != 0).withProperty(GLOW, (meta & 2) != 0);
        }

        @Override
        public boolean canPlaceBlockAt(World world, BlockPos pos) {
            return canBlockStay(world, pos, getDefaultState());
        }

        @Override
        public boolean canBlockStay(World world, BlockPos pos, IBlockState state) {
            BlockPos above = pos.up();
            IBlockState support = world.getBlockState(above);
            return support.getBlock() instanceof AstralVine || support.isSideSolid(world, above, EnumFacing.DOWN);
        }

        @Override
        public BlockRenderLayer getBlockLayer() {
            return BlockRenderLayer.CUTOUT;
        }

        @Override
        public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
            return state.getValue(BERRIES) && state.getValue(GLOW) ? 14 : 0;
        }

        @Override
        public Item getItemDropped(IBlockState state, Random random, int fortune) {
            return state.getValue(BERRIES) ? FlightContent.stack("astral_berries").getItem() : net.minecraft.init.Items.AIR;
        }

        @Override
        public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
            super.onBlockAdded(world, pos, state);
            world.scheduleBlockUpdate(pos, this, ASTRAL_GLOW_INTERVAL, 0);
        }

        @Override
        public void randomTick(World world, BlockPos pos, IBlockState state, Random random) {
            if (!canBlockStay(world, pos, state)) {
                checkAndDropBlock(world, pos, state);
                return;
            }
            if (grows && world.isAirBlock(pos.down()) && random.nextFloat() < .1F && canExtend(world, pos)) {
                IBlockState tip = getDefaultState().withProperty(BERRIES, random.nextFloat() < .11F);
                IBlockState body = FlightContent.VINE_PLANT.getDefaultState().withProperty(BERRIES, state.getValue(BERRIES))
                    .withProperty(GLOW, state.getValue(GLOW));
                world.setBlockState(pos, body, 2);
                world.setBlockState(pos.down(), tip, 3);
            }
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            if (!canBlockStay(world, pos, state)) {
                checkAndDropBlock(world, pos, state);
                return;
            }
            boolean glow = state.getValue(BERRIES) && plantNight(world);
            if (state.getValue(GLOW) != glow) {
                world.setBlockState(pos, state.withProperty(GLOW, glow), 2);
            }
            world.scheduleBlockUpdate(pos, this, ASTRAL_GLOW_INTERVAL, 0);
        }

        private boolean canExtend(World world, BlockPos pos) {
            int count = 1;
            while (count < 26 && world.getBlockState(pos.up(count)).getBlock() instanceof AstralVine) {
                count++;
            }
            return count < 26;
        }

        @Override
        public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                        EnumFacing face, float x, float y, float z) {
            if (!state.getValue(BERRIES)) {
                return false;
            }
            if (!world.isRemote) {
                spawnAsEntity(world, pos, FlightContent.stack("astral_berries"));
                world.setBlockState(pos, state.withProperty(BERRIES, false).withProperty(GLOW, false), 2);
            }
            return true;
        }

        @Override
        public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean client) {
            return !state.getValue(BERRIES);
        }

        @Override
        public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
            return true;
        }

        @Override
        public void grow(World world, Random random, BlockPos pos, IBlockState state) {
            world.setBlockState(pos, state.withProperty(BERRIES, true), 2);
        }
    }

    static final class AstralBag extends Block {
        private static final PropertyBool GLOW = PropertyBool.create("glow");

        AstralBag() {
            super(Material.CLOTH);
            setHardness(.8F);
            setSoundType(SoundType.CLOTH);
            setDefaultState(blockState.getBaseState().withProperty(GLOW, false));
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, GLOW);
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(GLOW) ? 1 : 0;
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(GLOW, meta != 0);
        }

        @Override
        public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
            return state.getValue(GLOW) ? 14 : 0;
        }

        @Override
        public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
            super.onBlockAdded(world, pos, state);
            world.scheduleBlockUpdate(pos, this, ASTRAL_GLOW_INTERVAL, 0);
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            boolean glow = plantNight(world);
            if (state.getValue(GLOW) != glow) {
                world.setBlockState(pos, state.withProperty(GLOW, glow), 2);
            }
            world.scheduleBlockUpdate(pos, this, ASTRAL_GLOW_INTERVAL, 0);
        }
    }

    private FlightCrops() {
    }
}
