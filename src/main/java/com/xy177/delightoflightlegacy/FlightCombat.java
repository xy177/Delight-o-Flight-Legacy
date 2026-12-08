package com.xy177.delightoflightlegacy;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.items.ItemHandlerHelper;
import xy177.farmersfuturedelight.api.WaterloggedBlockApi;

@Mod.EventBusSubscriber(modid = DelightoFlightLegacy.ID)
public final class FlightCombat {
    private static final String STAR = "FlightStardrop";
    private static final String CHARGED = "FlightStardropCharged";
    private static final String RECOVERY = "FlightStardropRecovery";
    private static final String MOON_PROGRESS = "FlightMoonlightProgress";

    static boolean night(World world) {
        long time = Math.floorMod(world.getWorldTime(), 24000);
        return time >= 13000 && time < 23000;
    }

    static boolean fullMoon(World world) {
        return night(world) && world.getMoonPhase() == 0;
    }

    static boolean grindHerbs(EntityLivingBase entity) {
        return entity.isPotionActive(FlightEffects.GRIND_HERBS)
            && (fullMoon(entity.world) || entity.isPotionActive(FlightEffects.FULL_MOON));
    }

    static void eatStardrop(EntityPlayer player) {
        NBTTagCompound data = persistent(player);
        if (!data.getBoolean(STAR)) {
            data.setBoolean(STAR, true);
            data.setBoolean(CHARGED, true);
            FlightNetwork.star(player, true, false);
        }
    }

    private static NBTTagCompound persistent(EntityPlayer player) {
        NBTTagCompound tag = player.getEntityData();
        if (!tag.hasKey(EntityPlayer.PERSISTED_NBT_TAG, 10)) {
            tag.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        return tag.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    @SubscribeEvent
    public static void join(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent event) {
        FlightNetwork.star(event.player, persistent(event.player).getBoolean(CHARGED), false);
    }

    @SubscribeEvent
    public static void dimension(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent event) {
        FlightNetwork.star(event.player, persistent(event.player).getBoolean(CHARGED), false);
    }

    @SubscribeEvent
    public static void respawn(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent event) {
        FlightNetwork.star(event.player, persistent(event.player).getBoolean(CHARGED), false);
    }

    @SubscribeEvent
    public static void protect(LivingDamageEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayerMP) || event.getSource().canHarmInCreative()) {
            return;
        }
        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        NBTTagCompound tag = persistent(player);
        if (tag.getBoolean(CHARGED) && event.getAmount() >= player.getMaxHealth() * .5F) {
            event.setAmount(0);
            tag.setBoolean(CHARGED, false);
            tag.setInteger(RECOVERY, 0);
            sound(player.world, player.getPosition(), SoundEvents.ITEM_TOTEM_USE);
            FlightNetwork.star(player, false, true);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || player.world.isRemote || !player.isEntityAlive()) {
            return;
        }
        PotionEffect waxing = player.getActivePotionEffect(FlightEffects.WAXING);
        PotionEffect waning = player.getActivePotionEffect(FlightEffects.WANING);
        if (waxing != null && waning != null && !player.isPotionActive(FlightEffects.FULL_MOON)) {
            player.addPotionEffect(new PotionEffect(FlightEffects.FULL_MOON, Math.max(waxing.getDuration(), waning.getDuration())));
        }
        if (player.isPotionActive(FlightEffects.FULL_MOON)) {
            player.removePotionEffect(FlightEffects.WAXING);
            player.removePotionEffect(FlightEffects.WANING);
        }
        boolean sky = player.world.provider.isSurfaceWorld() && night(player.world) && player.world.getRainStrength(1) <= 0
            && player.world.canSeeSky(player.getPosition());
        NBTTagCompound tag = persistent(player);
        if (sky && tag.getBoolean(STAR) && !tag.getBoolean(CHARGED)) {
            int progress = tag.getInteger(RECOVERY) + 1;
            if (progress >= FlightConfig.stardropRecoveryTicks) {
                tag.setBoolean(CHARGED, true);
                tag.setInteger(RECOVERY, 0);
                FlightNetwork.star(player, true, false);
            } else {
                tag.setInteger(RECOVERY, progress);
            }
        }
        transform(player, sky);
    }

    private static void transform(EntityPlayer player, boolean sky) {
        World world = player.world;
        NBTTagCompound data = player.getEntityData();
        ItemStack hand = player.getHeldItemMainhand();
        int phase = world.getMoonPhase();
        String output = null;
        if (phase == 0 && hand.getItem() == Items.GOLDEN_CARROT) {
            output = "moon_rabbish";
        } else if (phase == 4 && !hand.isEmpty()
            && new net.minecraft.util.ResourceLocation("farmers_future_delight", "wither_rose").equals(hand.getItem().getRegistryName())) {
            output = "moonshade";
        } else if ((phase == 2 || phase == 6) && hand.getItem() == Items.MELON_SEEDS) {
            output = "crescent_seeds";
        }
        float theta = world.getCelestialAngle(1) * (float) (Math.PI * 2);
        Vec3d moon = new Vec3d(MathHelper.sin(theta), -MathHelper.cos(theta), 0);
        if (output == null || !sky || player.getLookVec().dotProduct(moon) < .998D) {
            data.removeTag(MOON_PROGRESS);
            return;
        }
        int progress = data.getInteger(MOON_PROGRESS) + 1;
        if (progress < 20) {
            data.setInteger(MOON_PROGRESS, progress);
            return;
        }
        data.removeTag(MOON_PROGRESS);
        ItemHandlerHelper.giveItemToPlayer(player, FlightContent.stack(output));
        hand.shrink(1);
        player.attackEntityFrom(FlightEffects.MOONLIGHT, 4);
        sound(world, player.getPosition(), FlightSounds.get("misc.moonlight_transformation.craft"));
    }

    @SubscribeEvent
    public static void evade(ProjectileImpactEvent event) {
        Entity target = event.getRayTraceResult() == null ? null : event.getRayTraceResult().entityHit;
        if (target instanceof EntityLivingBase && !target.world.isRemote) {
            EntityLivingBase living = (EntityLivingBase) target;
            PotionEffect dim = living.getActivePotionEffect(FlightEffects.DIM);
            if (dim != null && (night(target.world) || grindHerbs(living))
                && target.world.rand.nextFloat() < .1F * (dim.getAmplifier() + 1)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void attack(AttackEntityEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        if (player.world.isRemote || player.getCooledAttackStrength(0) < 1) {
            return;
        }
        PotionEffect effect = player.getActivePotionEffect(FlightEffects.FULL_MOON);
        int shape = 0;
        if (effect == null) {
            shape = 1;
            effect = player.getActivePotionEffect(FlightEffects.WAXING);
        }
        if (effect == null) {
            shape = 2;
            effect = player.getActivePotionEffect(FlightEffects.WANING);
        }
        if (effect != null) {
            player.world.spawnEntity(new MoonSlash(player, shape, effect.getAmplifier() + 1));
            event.getTarget().hurtResistantTime = 0;
            sound(player.world, player.getPosition(), FlightSounds.get("entity.moon_slash.slash"));
        }
    }

    static void ensureArc(EntityLivingBase owner) {
        if (!owner.world.isRemote && owner.isEntityAlive() &&
            owner.world.getEntitiesWithinAABB(Arc.class, owner.getEntityBoundingBox().grow(20),
                arc -> arc.owner == owner).isEmpty()) {
            owner.world.spawnEntity(new Arc(owner));
        }
    }

    private static void sound(World world, BlockPos pos, net.minecraft.util.SoundEvent sound) {
        world.playSound(null, pos, sound, SoundCategory.PLAYERS, 1, 1);
    }

    public static final class Arc extends Entity {
        private static final DataParameter<Integer> OWNER = EntityDataManager.createKey(Arc.class, DataSerializers.VARINT);
        private EntityLivingBase owner;
        private int lastSound = -20;

        public Arc(World world) {
            super(world);
            setSize(.15F, .15F);
            setNoGravity(true);
        }

        Arc(EntityLivingBase owner) {
            this(owner.world);
            this.owner = owner;
            dataManager.set(OWNER, owner.getEntityId());
            followOwner();
        }

        @Override
        protected void entityInit() {
            dataManager.register(OWNER, -1);
        }

        EntityLivingBase owner() {
            Entity entity = world.getEntityByID(dataManager.get(OWNER));
            return entity instanceof EntityLivingBase ? (EntityLivingBase) entity : null;
        }

        private void followOwner() {
            setPosition(owner.posX, owner.posY + owner.getEyeHeight() - .8, owner.posZ);
        }

        @Override
        public void onUpdate() {
            super.onUpdate();
            if (world.isRemote) {
                return;
            }
            PotionEffect arc = owner == null ? null : owner.getActivePotionEffect(FlightEffects.ARC);
            if (arc == null || !owner.isEntityAlive()) {
                setDead();
                return;
            }
            followOwner();
            for (EntityLivingBase target : world.getEntitiesWithinAABB(EntityLivingBase.class, getEntityBoundingBox().grow(10))) {
                if (hits(target)) {
                    target.attackEntityFrom(FlightEffects.SHOCK, FlightConfig.thunderDamage + arc.getAmplifier());
                    if (ticksExisted - lastSound >= 20) {
                        sound(world, getPosition(), FlightSounds.get("entity.electric_current.discharge"));
                        lastSound = ticksExisted;
                    }
                }
            }
        }

        boolean hits(EntityLivingBase target) {
            return target == owner()
                ? world.isRainingAt(target.getPosition()) || WaterloggedBlockApi.containsWater(world, target.getPosition())
                : (FlightConfig.hurtPassiveMobs || target instanceof IMob) && target.getDistance(this) - target.width / 2 < 7;
        }

        @Override
        protected void readEntityFromNBT(NBTTagCompound tag) {
            setDead();
        }

        @Override
        protected void writeEntityToNBT(NBTTagCompound tag) {
        }
    }

    public static final class MoonSlash extends Entity {
        private static final DataParameter<Integer> SHAPE = EntityDataManager.createKey(MoonSlash.class, DataSerializers.VARINT);
        private static final DataParameter<Boolean> HERBS = EntityDataManager.createKey(MoonSlash.class, DataSerializers.BOOLEAN);
        private EntityPlayer attacker;
        private Vec3d direction;
        private float damage;

        public MoonSlash(World world) {
            super(world);
            setSize(.1F, .1F);
            setNoGravity(true);
        }

        MoonSlash(EntityPlayer attacker, int shape, int amplifier) {
            this(attacker.world);
            this.attacker = attacker;
            this.direction = attacker.getLookVec();
            this.damage = (shape == 0 ? 4 : 3) * amplifier;
            setLocationAndAngles(attacker.posX, attacker.posY + .5, attacker.posZ, attacker.rotationYaw, 0);
            dataManager.set(SHAPE, shape);
            dataManager.set(HERBS, grindHerbs(attacker));
        }

        @Override
        protected void entityInit() {
            dataManager.register(SHAPE, 0);
            dataManager.register(HERBS, false);
        }

        int shape() {
            return dataManager.get(SHAPE);
        }

        boolean herbs() {
            return dataManager.get(HERBS);
        }

        @Override
        public void onUpdate() {
            super.onUpdate();
            if (ticksExisted == 8 && attacker != null && !world.isRemote) {
                hitTargets();
            }
            if (ticksExisted >= 12) {
                setDead();
            }
        }

        private void hitTargets() {
            int shape = shape();
            double radius = shape == 0 ? 3 : 2;
            for (EntityLivingBase target : world.getEntitiesWithinAABB(EntityLivingBase.class, getEntityBoundingBox().grow(radius))) {
                double x = target.posX - posX;
                double z = target.posZ - posZ;
                double cross = direction.x * z - direction.z * x;
                if (target != attacker && x * x + z * z <= radius * radius
                    && (shape == 0 || (shape == 1 ? cross >= 0 : cross <= 0))) {
                    target.attackEntityFrom(herbs() ? FlightEffects.MOONLIGHT : DamageSource.causePlayerDamage(attacker), damage);
                }
            }
        }

        @Override
        protected void readEntityFromNBT(NBTTagCompound tag) {
            setDead();
        }

        @Override
        protected void writeEntityToNBT(NBTTagCompound tag) {
        }
    }

    private FlightCombat() {
    }
}
