package com.xy177.delightoflightlegacy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityBedRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import xy177.farmersfuturedelight.client.model.ModelAllay;
import xy177.farmersfuturedelight.client.render.RenderAllay;
import xy177.farmersfuturedelight.common.entity.EntityAllay;

final class FlightCreatureRenderers {
    private static final ResourceLocation AEROLOPE = DelightoFlightLegacy.id("textures/entity/aerolope.png");

    static void register() {
        RenderingRegistry.registerEntityRenderingHandler(Aerolope.class, manager -> new RenderLiving<Aerolope>(manager, new AerolopeModel(), .55F) {
            @Override
            protected ResourceLocation getEntityTexture(Aerolope animal) {
                return AEROLOPE;
            }
        });
        RenderingRegistry.registerEntityRenderingHandler(FlightCombat.MoonSlash.class, SlashRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(FlightCombat.Arc.class, ArcRenderer::new);
        ClientRegistry.bindTileEntitySpecialRenderer(CloudSilkBed.CloudBedTile.class, new CloudBedRenderer());
        MinecraftForge.EVENT_BUS.register(new AllayLayers());
    }

    public static final class AllayLayers {
        private RenderAllay registered;

        @SubscribeEvent
        public void attach(RenderLivingEvent.Pre<?> event) {
            if (event.getRenderer() instanceof RenderAllay && event.getRenderer() != registered) {
                registered = (RenderAllay) event.getRenderer();
                registered.addLayer(new AllayOutfit(registered));
            }
        }
    }

    private static final class AllayOutfit implements LayerRenderer<EntityAllay> {
        private static final ResourceLocation HAT = DelightoFlightLegacy.id("textures/entity/magic_chef_hat.png");
        private static final ResourceLocation BOOK = DelightoFlightLegacy.id("textures/entity/cook_book.png");
        private final RenderAllay renderer;
        private final ModelRenderer root;
        private final ModelRenderer head;
        private final ModelRenderer body;
        private final ModelRenderer hat;
        private final ModelRenderer book;

        AllayOutfit(RenderAllay renderer) {
            this.renderer = renderer;
            ModelAllay model = (ModelAllay) renderer.getMainModel();
            root = ObfuscationReflectionHelper.getPrivateValue(ModelAllay.class, model, "root");
            head = ObfuscationReflectionHelper.getPrivateValue(ModelAllay.class, model, "head");
            body = ObfuscationReflectionHelper.getPrivateValue(ModelAllay.class, model, "body");
            ModelBase outfit = new ModelBase() {};
            outfit.textureWidth = 32;
            outfit.textureHeight = 32;
            hat = new ModelRenderer(outfit, 0, 0);
            hat.addBox(-2.5F, -11, -2.5F, 5, 6, 5);
            hat.setTextureOffset(0, 11).addBox(-2.5F, -5, -2.5F, 5, 5, 5, .01F);
            book = new ModelRenderer(outfit, 0, 27);
            book.setRotationPoint(-1.5F, 3, -.25F);
            book.rotateAngleX = .5F;
            book.addBox(-1, 0, -1, 1, 3, 2);
        }

        @Override
        public void doRenderLayer(EntityAllay allay, float swing, float amount, float partialTicks, float age,
                                  float yaw, float pitch, float scale) {
            if (allay.getItemStackFromSlot(EntityEquipmentSlot.HEAD).getItem() == FlightContent.MAGIC_CHEF_HAT) {
                GlStateManager.pushMatrix();
                renderer.bindTexture(HAT);
                root.postRender(scale);
                head.postRender(scale);
                hat.render(scale);
                GlStateManager.popMatrix();
            }
            if (allay.getItemStackFromSlot(EntityEquipmentSlot.CHEST).getItem() == FlightContent.COOK_BOOK) {
                GlStateManager.pushMatrix();
                renderer.bindTexture(BOOK);
                root.postRender(scale);
                body.postRender(scale);
                book.render(scale);
                GlStateManager.popMatrix();
            }
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }

    private static final class CloudBedRenderer extends TileEntityBedRenderer {
        private static final ResourceLocation TEXTURE = DelightoFlightLegacy.id("textures/entity/bed/cloud_silk_bed.png");

        @Override
        protected void bindTexture(ResourceLocation texture) {
            super.bindTexture(texture.getResourcePath().startsWith("textures/entity/bed/") ? TEXTURE : texture);
        }
    }

    private static final class AerolopeModel extends ModelBase {
        private final ModelRenderer root;
        private final ModelRenderer neck;
        private final ModelRenderer head;
        private final ModelRenderer leftHorn;
        private final ModelRenderer rightHorn;
        private final ModelRenderer[] legs;

        AerolopeModel() {
            textureWidth = 64;
            textureHeight = 64;
            root = new ModelRenderer(this);
            root.setRotationPoint(0, 24, 0);
            ModelRenderer body = part(root, 0, 20, 0, -9.8333F, -1.6667F, -3.5F, -9.1667F, 1.6667F, 7, 9, 10);
            body.setTextureOffset(0, 0).addBox(-4.5F, -10.1667F, -8.3333F, 9, 10, 10);
            part(body, 20, 47, 0, -9.1667F, 11.6667F, -1.5F, 0, 0, 3, 4, 0).rotateAngleX = .2138F;
            neck = part(root, 34, 35, 0, -20, -9, -2, -3, -2, 4, 10, 4);
            neck.rotateAngleX = .3927F;
            head = part(neck, 34, 20, 0, -3, -2, -3, -7, -4, 6, 7, 8);
            head.setTextureOffset(12, 39).addBox(-1.5F, -4, -8, 3, 4, 4);
            leftHorn = horn(2);
            rightHorn = horn(-2);
            ModelRenderer leftEar = part(head, 38, 17, 3, -6, 3, 0, 2, 0, 2, 1, 1);
            leftEar.setTextureOffset(38, 13).addBox(0, -1, 0, 4, 3, 1);
            ModelRenderer rightEar = part(head, 38, 17, -3, -6, 3, -2, 2, 0, 2, 1, 1);
            rightEar.setTextureOffset(38, 13).addBox(-4, -1, 0, 4, 3, 1);
            legs = new ModelRenderer[]{
                part(root, 38, 0, 2.5F, -10, 8, -2, 0, -1, 3, 10, 3),
                part(root, 38, 0, -2.5F, -10, 8, -1, 0, -1, 3, 10, 3),
                part(root, 0, 39, -2.5F, -10, -7.5F, -1.5F, 0, -1.5F, 3, 10, 3),
                part(root, 0, 39, 2.5F, -10, -7.5F, -1.5F, 0, -1.5F, 3, 10, 3)
            };
        }

        private ModelRenderer horn(int x) {
            ModelRenderer horn = part(head, 26, 39, x, -7, 1, -1, -6, 0, 2, 6, 2);
            horn.setTextureOffset(12, 47).addBox(-1, -10, 2, 2, 6, 2);
            horn.rotateAngleX = -.7854F;
            return horn;
        }

        private ModelRenderer part(ModelRenderer parent, int u, int v, float x, float y, float z,
                                   float bx, float by, float bz, int w, int h, int d) {
            ModelRenderer part = new ModelRenderer(this, u, v);
            part.setRotationPoint(x, y, z);
            part.addBox(bx, by, bz, w, h, d);
            parent.addChild(part);
            return part;
        }

        @Override
        public void render(Entity entity, float limb, float amount, float age, float yaw, float pitch, float scale) {
            Aerolope animal = (Aerolope) entity;
            leftHorn.showModel = animal.hasHorn(1);
            rightHorn.showModel = animal.hasHorn(2);
            head.rotateAngleY = yaw * .0174533F + (animal.shaking() ? MathHelper.sin(age * 1.4F) * .38F : 0);
            head.rotateAngleX = -.3927F + pitch * .0174533F;
            for (int i = 0; i < legs.length; i++) {
                legs[i].rotateAngleX = MathHelper.cos(limb * .6662F + (i % 2 == 0 ? 0 : (float) Math.PI)) * amount * 1.4F;
            }
            GlStateManager.pushMatrix();
            if (animal.isChild()) {
                GlStateManager.translate(0, .75, 0);
                GlStateManager.scale(.5F, .5F, .5F);
            }
            root.render(scale);
            GlStateManager.popMatrix();
        }
    }

    private static final class SlashRenderer extends Render<FlightCombat.MoonSlash> {
        SlashRenderer(RenderManager manager) {
            super(manager);
        }

        @Override
        public void doRender(FlightCombat.MoonSlash slash, double x, double y, double z, float yaw, float ticks) {
            double radius = slash.shape() == 0 ? 3 : 2;
            bindEntityTexture(slash);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            GlStateManager.rotate(180 - yaw, 0, 1, 0);
            if (slash.shape() == 2) {
                GlStateManager.scale(-1, 1, 1);
            }
            GlStateManager.rotate(90, 1, 0, 0);
            GlStateManager.disableCull();
            GlStateManager.enableBlend();
            GlStateManager.disableLighting();
            GlStateManager.color(1, slash.herbs() ? .85F : 1, 1, 1);
            quad(radius);
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.enableLighting();
            GlStateManager.disableBlend();
            GlStateManager.enableCull();
            GlStateManager.popMatrix();
        }

        @Override
        protected ResourceLocation getEntityTexture(FlightCombat.MoonSlash slash) {
            return DelightoFlightLegacy.id("textures/entity/moon_slash_" + (slash.shape() == 0 ? "full" : "half")
                + MathHelper.clamp(slash.ticksExisted + 1, 1, 12) + ".png");
        }
    }

    private static final class ArcRenderer extends Render<FlightCombat.Arc> {
        ArcRenderer(RenderManager manager) {
            super(manager);
        }

        @Override
        public void doRender(FlightCombat.Arc arc, double x, double y, double z, float yaw, float ticks) {
            EntityLivingBase owner = arc.owner();
            if (owner == null) {
                return;
            }
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.enableBlend();
            GlStateManager.glLineWidth(2.0F);
            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder buffer = tessellator.getBuffer();
            buffer.begin(org.lwjgl.opengl.GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
            for (EntityLivingBase target : arc.world.getEntitiesWithinAABB(EntityLivingBase.class, arc.getEntityBoundingBox().grow(8))) {
                if (target == owner || !arc.hits(target)) {
                    continue;
                }
                double dx = target.posX - arc.posX;
                double dy = target.posY + target.height * .6 - arc.posY;
                double dz = target.posZ - arc.posZ;
                double lastX = 0;
                double lastY = 0;
                double lastZ = 0;
                for (int i = 1; i <= 8; i++) {
                    double fraction = i / 8.0;
                    double shift = i == 8 ? 0 : Math.sin((arc.ticksExisted + ticks) * 1.9 + i * 13) * .22;
                    double nextX = dx * fraction + shift;
                    double nextY = dy * fraction + shift;
                    double nextZ = dz * fraction - shift;
                    buffer.pos(lastX, lastY, lastZ).color(.86F, .65F, 1, .85F).endVertex();
                    buffer.pos(nextX, nextY, nextZ).color(.95F, .8F, 1, .85F).endVertex();
                    lastX = nextX;
                    lastY = nextY;
                    lastZ = nextZ;
                }
            }
            tessellator.draw();
            GlStateManager.glLineWidth(1);
            GlStateManager.disableBlend();
            GlStateManager.enableLighting();
            GlStateManager.enableTexture2D();
            GlStateManager.popMatrix();
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            GlStateManager.rotate(-renderManager.playerViewY, 0, 1, 0);
            GlStateManager.rotate(renderManager.playerViewX, 1, 0, 0);
            bindEntityTexture(arc);
            quad(.19);
            GlStateManager.popMatrix();
        }

        @Override
        protected ResourceLocation getEntityTexture(FlightCombat.Arc arc) {
            return DelightoFlightLegacy.id("textures/entity/center.png");
        }
    }

    private static void quad(double radius) {
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(org.lwjgl.opengl.GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(-radius, -radius, 0).tex(0, 1).endVertex();
        buffer.pos(radius, -radius, 0).tex(1, 1).endVertex();
        buffer.pos(radius, radius, 0).tex(1, 0).endVertex();
        buffer.pos(-radius, radius, 0).tex(0, 0).endVertex();
        tessellator.draw();
    }

    private FlightCreatureRenderers() {
    }
}
