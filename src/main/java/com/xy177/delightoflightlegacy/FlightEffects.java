package com.xy177.delightoflightlegacy;

import java.util.UUID;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = DelightoFlightLegacy.ID)
public final class FlightEffects {
    static final DamageSource SHOCK = new DamageSource(DelightoFlightLegacy.ID + ".shock").setDamageBypassesArmor();
    static final DamageSource MOONLIGHT = new DamageSource(DelightoFlightLegacy.ID + ".moonlight_attack").setDamageBypassesArmor();
    static final Potion TURBULENCE = effect("turbulence", new FlightPotion(16776960))
        .registerPotionAttributeModifier(SharedMonsterAttributes.FLYING_SPEED, "a7f8c2f8-4c7b-4c30-91f6-8718d1d3f3fa", 1, 1)
        .registerPotionAttributeModifier(SharedMonsterAttributes.MOVEMENT_SPEED, "9d004f6b-204f-4d15-b84c-3882f64e9a5c", 1, 1);
    static final Potion ARC = effect("arc", new FlightPotion(14591935) {
        @Override
        public boolean isReady(int duration, int amplifier) {
            return true;
        }

        @Override
        public void performEffect(EntityLivingBase entity, int amplifier) {
            FlightCombat.ensureArc(entity);
        }
    });
    static final Potion WEATHER = effect("weather_sensing", new WeatherPotion());
    static final Potion CLOUDWALKING = effect("cloudwalking", new FlightPotion(14809596));
    static final Potion WAXING = effect("waxing_crescent", new FlightPotion(0xF9F2B6));
    static final Potion WANING = effect("waning_crescent", new FlightPotion(0xD9E4FF));
    static final Potion FULL_MOON = effect("full_moon", new FlightPotion(0xFFF7DB));
    static final Potion DIM = effect("dim", new FlightPotion(0xB18BB1));
    static final Potion GRIND_HERBS = effect("grind_herbs", new FlightPotion(0xE9EBFF));

    private static Potion effect(String id, Potion potion) {
        potion.setRegistryName(DelightoFlightLegacy.id(id));
        return potion.setPotionName("effect.delighto_flight." + id);
    }

    @SubscribeEvent
    public static void register(RegistryEvent.Register<Potion> event) {
        event.getRegistry().registerAll(TURBULENCE, ARC, WEATHER, CLOUDWALKING, WAXING, WANING, FULL_MOON, DIM, GRIND_HERBS);
    }

    @SubscribeEvent
    public static void allowCloudwalking(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof EntityPlayerMP
            && event.player.isPotionActive(CLOUDWALKING)) {
            EntityPlayerMP player = (EntityPlayerMP) event.player;
            ObfuscationReflectionHelper.setPrivateValue(net.minecraft.network.NetHandlerPlayServer.class,
                player.connection, false, "field_184344_B");
        }
    }

    static class FlightPotion extends Potion {
        FlightPotion(int color) {
            super(false, color);
        }

        @Override
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        public void renderInventoryEffect(net.minecraft.potion.PotionEffect effect, net.minecraft.client.gui.Gui gui,
                                          int x, int y, float z) {
            drawIcon(x + 6, y + 7);
        }

        @Override
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        public void renderHUDEffect(net.minecraft.potion.PotionEffect effect, net.minecraft.client.gui.Gui gui,
                                    int x, int y, float z, float alpha) {
            drawIcon(x + 3, y + 3);
        }

        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        private void drawIcon(int x, int y) {
            net.minecraft.client.Minecraft.getMinecraft().getTextureManager()
                .bindTexture(DelightoFlightLegacy.id("textures/mob_effect/" + getRegistryName().getResourcePath() + ".png"));
            net.minecraft.client.gui.Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, 18, 18, 18, 18);
        }
    }

    private static final class WeatherPotion extends FlightPotion {
        private static final IAttribute[] ATTRIBUTES = {SharedMonsterAttributes.ATTACK_SPEED, SharedMonsterAttributes.MOVEMENT_SPEED, SharedMonsterAttributes.ATTACK_DAMAGE};
        private static final UUID[] IDS = {
            UUID.fromString("a2b7dfe4-7fdd-4555-af54-d00ee8c5d732"),
            UUID.fromString("db1a09fc-896e-4a2e-bd35-371c94a40bf0"),
            UUID.fromString("b1c2d3e4-f5f6-47a8-b9c0-d1e2f3040506")
        };
        private static final double[] AMOUNTS = {.1, .2, 3};
        private static final int[] OPERATIONS = {2, 1, 0};

        WeatherPotion() {
            super(2003199);
        }

        @Override
        public boolean isReady(int duration, int amplifier) {
            return true;
        }

        @Override
        public void performEffect(EntityLivingBase entity, int amplifier) {
            if (entity.world.isRemote) {
                return;
            }
            int active = entity.world.isThundering() ? 2 : entity.world.isRaining() ? 1 : 0;
            for (int i = 0; i < ATTRIBUTES.length; i++) {
                IAttributeInstance attribute = entity.getEntityAttribute(ATTRIBUTES[i]);
                if (attribute == null) {
                    continue;
                }
                AttributeModifier old = attribute.getModifier(IDS[i]);
                double amount = AMOUNTS[i] * (amplifier + 1);
                if (old != null && (i != active || old.getAmount() != amount)) {
                    attribute.removeModifier(old);
                    old = null;
                }
                if (i == active && old == null) {
                    attribute.applyModifier(new AttributeModifier(IDS[i], "Weather Sensing", amount, OPERATIONS[i]).setSaved(false));
                }
            }
        }

        @Override
        public void removeAttributesModifiersFromEntity(EntityLivingBase entity, AbstractAttributeMap map, int amplifier) {
            for (int i = 0; i < ATTRIBUTES.length; i++) {
                IAttributeInstance attribute = map.getAttributeInstance(ATTRIBUTES[i]);
                if (attribute != null) {
                    attribute.removeModifier(IDS[i]);
                }
            }
        }
    }

    private FlightEffects() {
    }
}
