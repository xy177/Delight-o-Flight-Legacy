package com.xy177.delightoflightlegacy;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIFollowParent;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAITempt;
import net.minecraft.entity.ai.EntityAIWanderAvoidWater;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldInfo;
import xy177.farmersfuturedelight.common.entity.EntityGoat;

public final class Aerolope extends EntityAnimal {
    private static final DataParameter<Integer> HORNS = EntityDataManager.createKey(Aerolope.class, DataSerializers.VARINT);
    private static final DataParameter<Boolean> SHAKING = EntityDataManager.createKey(Aerolope.class, DataSerializers.BOOLEAN);
    private static final String[] HORN_ITEMS = {"clear_horn", "rainy_horn", "thunder_horn"};
    private int shake;
    private int pendingHorn;
    private int regrow;

    public Aerolope(World world) {
        super(world);
        setSize(.85F, 1.25F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(HORNS, 3);
        dataManager.register(SHAKING, false);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(16);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(.2);
    }

    @Override
    protected void initEntityAI() {
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new EntityAIPanic(this, 1.4));
        tasks.addTask(2, new Ram());
        tasks.addTask(3, new EntityAIMate(this, 1));
        tasks.addTask(4, new EntityAITempt(this, 1.2, false, com.google.common.collect.Sets.newHashSet(Items.WHEAT, FlightContent.CLOUD_BERRIES)));
        tasks.addTask(5, new EntityAIFollowParent(this, 1.1));
        tasks.addTask(6, new EntityAIWanderAvoidWater(this, 1));
        tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 6));
        tasks.addTask(8, new EntityAILookIdle(this));
    }

    @Override
    public boolean getCanSpawnHere() {
        BlockPos pos = getPosition();
        net.minecraft.world.biome.Biome biome = world.getBiome(pos);
        return (FlightWorldgen.modernAerolopeBiome(biome)
            || (net.minecraftforge.common.BiomeDictionary.hasType(biome, net.minecraftforge.common.BiomeDictionary.Type.MOUNTAIN)
                && biome.getTemperature(pos) < .15F))
            && world.getLightFromNeighbors(pos) > 8 && super.getCanSpawnHere();
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack.getItem() == Items.WHEAT || stack.getItem() == FlightContent.CLOUD_BERRIES;
    }

    @Override
    public Aerolope createChild(EntityAgeable parent) {
        return new Aerolope(world);
    }

    boolean hasHorn(int mask) {
        return !isChild() && (dataManager.get(HORNS) & mask) != 0;
    }

    boolean shaking() {
        return dataManager.get(SHAKING);
    }

    @Override
    public boolean processInteract(EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!stack.isEmpty() && !isChild() && dataManager.get(HORNS) != 0 && !shaking()) {
            String item = stack.getItem().getRegistryName().toString();
            int kind = "delighto_flight:clear_cloudshroom".equals(item) ? 0 :
                "delighto_flight:rainy_cloudshroom".equals(item) ? 1 :
                "delighto_flight:thunder_cloudshroom".equals(item) || "delighto_flight:copper_thunder_fruit".equals(item) ? 2 : -1;
            if (kind >= 0) {
                if (!world.isRemote) {
                    shake = 40;
                    pendingHorn = kind;
                    dataManager.set(SHAKING, true);
                    playSound(SoundEvents.ENTITY_SHEEP_AMBIENT, 1, .8F + rand.nextFloat() * .4F);
                    if (!player.isCreative()) {
                        stack.shrink(1);
                    }
                }
                return true;
            }
        }
        return super.processInteract(player, hand);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!world.isRemote) {
            if (shake > 0 && --shake == 20) {
                int horns = dataManager.get(HORNS);
                int dropped = horns == 3 ? 1 << rand.nextInt(2) : horns;
                dataManager.set(HORNS, horns & ~dropped);
                entityDropItem(FlightContent.stack(HORN_ITEMS[pendingHorn]), .5F);
                regrow = 24000;
            }
            if (shake == 0 && shaking()) {
                dataManager.set(SHAKING, false);
            }
            if (regrow > 0 && --regrow == 0) {
                dataManager.set(HORNS, 3);
            }
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        return !(source.getTrueSource() instanceof EntityGoat) && super.attackEntityFrom(source, damage);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return FlightSounds.get("entity.aerolope.ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damage) {
        return FlightSounds.get("entity.aerolope.hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return FlightSounds.get("entity.aerolope.death");
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("Horns", dataManager.get(HORNS));
        tag.setInteger("Shake", shake);
        tag.setInteger("PendingHorn", pendingHorn);
        tag.setInteger("Regrow", regrow);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (tag.hasKey("Horns")) {
            dataManager.set(HORNS, tag.getInteger("Horns"));
        }
        shake = tag.getInteger("Shake");
        dataManager.set(SHAKING, shake > 0);
        pendingHorn = tag.getInteger("PendingHorn");
        regrow = tag.getInteger("Regrow");
    }

    private final class Ram extends EntityAIBase {
        private EntityGoat target;
        private int cooldown;
        private int prepare;

        Ram() {
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            if (isChild() || shaking() || rand.nextInt(50) != 0) {
                return false;
            }
            double distance = 100;
            for (EntityGoat goat : world.getEntitiesWithinAABB(EntityGoat.class, getEntityBoundingBox().grow(10))) {
                double candidate = getDistanceSq(goat);
                if (goat.isEntityAlive() && candidate < distance && getEntitySenses().canSee(goat)) {
                    target = goat;
                    distance = candidate;
                }
            }
            return target != null;
        }

        @Override
        public boolean shouldContinueExecuting() {
            return target != null && target.isEntityAlive() && getDistanceSq(target) < 144 && prepare > -45 && !shaking();
        }

        @Override
        public void startExecuting() {
            prepare = 20;
            getNavigator().clearPath();
        }

        @Override
        public void resetTask() {
            target = null;
            cooldown = 200 + rand.nextInt(400);
            getNavigator().clearPath();
        }

        @Override
        public void updateTask() {
            getLookHelper().setLookPositionWithEntity(target, 30, 30);
            if (--prepare > 0) {
                return;
            }
            getNavigator().tryMoveToEntityLiving(target, 2.2);
            if (getDistanceSq(target) < 1.8) {
                target.attackEntityFrom(DamageSource.causeMobDamage(Aerolope.this), 2);
                target.knockBack(Aerolope.this, 1.4F, posX - target.posX, posZ - target.posZ);
                prepare = -45;
            }
        }
    }

    static final class Horn extends Item {
        private final int weather;

        Horn(int weather) {
            this.weather = weather;
            setMaxStackSize(1);
        }

        @Override
        public EnumAction getItemUseAction(ItemStack stack) {
            return EnumAction.BOW;
        }

        @Override
        public int getMaxItemUseDuration(ItemStack stack) {
            return 32;
        }

        @Override
        public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
            player.setActiveHand(hand);
            if (!world.isRemote) {
                world.playSound(null, player.getPosition(), FlightSounds.get("item." + HORN_ITEMS[weather]), SoundCategory.PLAYERS, 1, 1);
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
        }

        @Override
        public ItemStack onItemUseFinish(ItemStack stack, World world, net.minecraft.entity.EntityLivingBase user) {
            if (!world.isRemote && user instanceof EntityPlayer) {
                WorldInfo info = world.getWorldInfo();
                info.setCleanWeatherTime(weather == 0 ? 12000 : 0);
                info.setRainTime(weather > 0 ? 12000 : 0);
                info.setThunderTime(weather == 2 ? 12000 : 0);
                info.setRaining(weather > 0);
                info.setThundering(weather == 2);
                FlightProgress.trigger((EntityPlayer) user, weather == 2 ? "thunder_horn" : weather == 1 ? "rainy_horn" : "clear_horn");
                if (!((EntityPlayer) user).isCreative()) {
                    stack.shrink(1);
                }
            }
            return stack;
        }
    }
}
