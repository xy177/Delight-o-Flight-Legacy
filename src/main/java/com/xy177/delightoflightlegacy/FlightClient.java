package com.xy177.delightoflightlegacy;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.statemap.StateMap;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.opengl.GL11;

import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = DelightoFlightLegacy.ID, value = Side.CLIENT)
public final class FlightClient {
    private static boolean chargedStar;
    private static final Map<CottonCandyMachine.SpinningTile, MachineSound> MACHINE_SOUNDS = new WeakHashMap<>();
    private FlightClient() {
    }

    static void registerRenderers() {
        RenderingRegistry.registerEntityRenderingHandler(PhantomBalloon.class, BalloonRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(IslandDisplayFrame.class, DisplayFrameRenderer::new);
        ClientRegistry.bindTileEntitySpecialRenderer(CottonCandyMachine.SpinningTile.class, new CottonRenderer());
        FlightCreatureRenderers.register();
    }

    @SubscribeEvent
    public static void petalsOutline(DrawBlockHighlightEvent event) {
        RayTraceResult target = event.getTarget();
        if (target == null || target.typeOfHit != RayTraceResult.Type.BLOCK) {
            return;
        }
        EntityPlayer player = event.getPlayer();
        BlockPos pos = target.getBlockPos();
        IBlockState state = player.world.getBlockState(pos);
        if (state.getBlock() != FlightContent.MOONSHADE_PETALS || state.getValue(FlightCrops.Petals.AMOUNT) != 3
            || !player.world.getWorldBorder().contains(pos)) {
            return;
        }
        AxisAlignedBB missing = FlightCrops.Petals.quadrant(state, 3);
        double outerX = missing.minX == 0 ? 0 : 1;
        double outerZ = missing.minZ == 0 ? 0 : 1;
        double[] x = {1 - outerX, 1 - outerX, outerX, outerX, .5, .5};
        double[] z = {outerZ, 1 - outerZ, 1 - outerZ, .5, .5, outerZ};
        float partial = event.getPartialTicks();
        double originX = pos.getX() - (player.lastTickPosX + (player.posX - player.lastTickPosX) * partial);
        double originY = pos.getY() - (player.lastTickPosY + (player.posY - player.lastTickPosY) * partial);
        double originZ = pos.getZ() - (player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * partial);
        double bottom = originY + .002;
        double top = originY + missing.maxY;
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
            GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.glLineWidth(2);
        GlStateManager.disableTexture2D();
        GlStateManager.depthMask(false);
        buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < x.length; i++) {
            int next = (i + 1) % x.length;
            buffer.pos(originX + x[i], bottom, originZ + z[i]).color(0F, 0F, 0F, .4F).endVertex();
            buffer.pos(originX + x[next], bottom, originZ + z[next]).color(0F, 0F, 0F, .4F).endVertex();
            buffer.pos(originX + x[i], top, originZ + z[i]).color(0F, 0F, 0F, .4F).endVertex();
            buffer.pos(originX + x[next], top, originZ + z[next]).color(0F, 0F, 0F, .4F).endVertex();
            buffer.pos(originX + x[i], bottom, originZ + z[i]).color(0F, 0F, 0F, .4F).endVertex();
            buffer.pos(originX + x[i], top, originZ + z[i]).color(0F, 0F, 0F, .4F).endVertex();
        }
        tessellator.draw();
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void riseOnClouds(InputUpdateEvent event) {
        if (event.getMovementInput().jump && event.getEntityPlayer().isPotionActive(FlightEffects.CLOUDWALKING)
            && !event.getEntityPlayer().capabilities.isFlying && !event.getEntityPlayer().isRiding()) {
            event.getEntityPlayer().motionY = Math.max(event.getEntityPlayer().motionY, .05);
            event.getEntityPlayer().fallDistance = 0;
        }
    }

    @SubscribeEvent
    public static void machineProgress(RenderGameOverlayEvent.Post event) {
        Minecraft client = Minecraft.getMinecraft();
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || client.player == null || client.world == null
            || client.player.getHeldItemMainhand().getItem() != Items.STICK) {
            return;
        }
        RayTraceResult target = client.player.rayTrace(5, event.getPartialTicks());
        if (target == null || target.typeOfHit != RayTraceResult.Type.BLOCK) {
            return;
        }
        TileEntity tile = client.world.getTileEntity(target.getBlockPos());
        if (!(tile instanceof CottonCandyMachine.SpinningTile)) {
            return;
        }
        CottonCandyMachine.SpinningTile machine = (CottonCandyMachine.SpinningTile) tile;
        if (!machine.spinningFor(client.player)) {
            return;
        }
        ScaledResolution screen = event.getResolution();
        int x = screen.getScaledWidth() / 2 - 8;
        int y = screen.getScaledHeight() / 2 - 28;
        net.minecraft.client.renderer.RenderHelper.enableGUIStandardItemLighting();
        client.getRenderItem().renderItemAndEffectIntoGUI(new ItemStack(Items.STICK), x, y);
        int size = machine.progressSize(client.player);
        if (size > 0) {
            int scale = screen.getScaleFactor();
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(x * scale, client.displayHeight - (y + 16) * scale, size * scale, size * scale);
            GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
            client.getRenderItem().renderItemAndEffectIntoGUI(machine.output(), x, y);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }
        net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
    }

    @SubscribeEvent
    public static void machineSound(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft client = Minecraft.getMinecraft();
        MACHINE_SOUNDS.entrySet().removeIf(entry -> entry.getValue().isDonePlaying());
        if (client.world == null) {
            return;
        }
        for (TileEntity tile : client.world.tickableTileEntities) {
            if (tile instanceof CottonCandyMachine.SpinningTile) {
                CottonCandyMachine.SpinningTile machine = (CottonCandyMachine.SpinningTile) tile;
                if (machine.isSpinning() && !MACHINE_SOUNDS.containsKey(machine)) {
                    MachineSound sound = new MachineSound(machine);
                    MACHINE_SOUNDS.put(machine, sound);
                    client.getSoundHandler().playSound(sound);
                }
            }
        }
    }

    private static final class MachineSound extends MovingSound {
        private final CottonCandyMachine.SpinningTile machine;

        MachineSound(CottonCandyMachine.SpinningTile machine) {
            super(FlightSounds.get("block.cotton_candy_machine.work"), SoundCategory.BLOCKS);
            this.machine = machine;
            this.repeat = true;
            this.xPosF = machine.getPos().getX() + .5F;
            this.yPosF = machine.getPos().getY() + .5F;
            this.zPosF = machine.getPos().getZ() + .5F;
            this.volume = .05F;
        }

        @Override
        public void update() {
            donePlaying = machine.isInvalid() || machine.getWorld() != Minecraft.getMinecraft().world || !machine.isSpinning();
            volume = Math.min(1, volume + .05F);
        }
    }

    private static final class CottonRenderer extends TileEntitySpecialRenderer<CottonCandyMachine.SpinningTile> {
        private static final float[] X = {0, .28F, -.28F};
        private static final float[] Z = {.3F, -.3F, -.3F};

        @Override
        public void render(CottonCandyMachine.SpinningTile machine, double x, double y, double z, float ticks,
                           int destroyStage, float alpha) {
            EnumFacing facing = machine.getWorld().getBlockState(machine.getPos()).getValue(BlockHorizontal.FACING);
            for (int slot = 0; slot < X.length; slot++) {
                ItemStack stack = machine.stack(slot);
                if (!stack.isEmpty()) {
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(x + .5, y + 9.3 / 16, z + .5);
                    GlStateManager.rotate(-facing.getHorizontalAngle(), 0, 1, 0);
                    GlStateManager.translate(X[slot], 0, Z[slot]);
                    GlStateManager.rotate(90, 1, 0, 0);
                    GlStateManager.scale(.3, .3, .3);
                    Minecraft.getMinecraft().getRenderItem().renderItem(stack, ItemCameraTransforms.TransformType.FIXED);
                    GlStateManager.popMatrix();
                }
            }
        }
    }

    static void star(boolean charged, boolean playAnimation) {
        Minecraft client = Minecraft.getMinecraft();
        client.addScheduledTask(() -> {
            chargedStar = charged;
            if (playAnimation && client.world != null) {
                client.entityRenderer.displayItemActivation(FlightContent.stack(
                    client.world.getWorldInfo().isHardcoreModeEnabled() ? "hardcore_stardrop_heart" : "stardrop_heart"));
            }
        });
    }

    @SubscribeEvent
    public static void starHeart(RenderGameOverlayEvent.Post event) {
        Minecraft client = Minecraft.getMinecraft();
        if (event.getType() != RenderGameOverlayEvent.ElementType.HEALTH || !chargedStar
            || client.world == null || client.player == null) {
            return;
        }
        String icon = client.world.getWorldInfo().isHardcoreModeEnabled() ? "hardcore_stardrop_full" : "stardrop_full";
        int x = event.getResolution().getScaledWidth() / 2 - 91;
        int y = event.getResolution().getScaledHeight() - 39;
        client.getTextureManager().bindTexture(DelightoFlightLegacy.id("textures/gui/" + icon + ".png"));
        GlStateManager.color(1, 1, 1, 1);
        net.minecraft.client.gui.Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, 9, 9, 9, 9);
        client.getTextureManager().bindTexture(net.minecraft.client.gui.Gui.ICONS);
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        ModelLoader.setCustomStateMapper(FlightContent.SILK_BED,
            new StateMap.Builder().ignore(BlockBed.FACING, BlockBed.OCCUPIED, BlockBed.PART).build());
        ModelLoader.setCustomStateMapper(FlightContent.WEATHER_FARMLAND,
            new StateMap.Builder().ignore(net.minecraft.block.BlockFarmland.MOISTURE).build());
        for (Item item : ForgeRegistries.ITEMS) {
            ResourceLocation id = item.getRegistryName();
            if (id != null && DelightoFlightLegacy.ID.equals(id.getResourceDomain())) {
                ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(id, "inventory"));
            }
        }
    }

    private static final class DisplayFrameRenderer extends Render<IslandDisplayFrame> {
        DisplayFrameRenderer(RenderManager manager) {
            super(manager);
        }

        @Override
        public void doRender(IslandDisplayFrame frame, double x, double y, double z, float yaw, float partialTicks) {
            if (frame.getDisplayedItem().isEmpty()) {
                return;
            }
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + frame.facingDirection.getFrontOffsetX() * .0125,
                y + frame.facingDirection.getFrontOffsetY() * .0125, z + frame.facingDirection.getFrontOffsetZ() * .0125);
            if (frame.facingDirection.getAxis().isHorizontal()) {
                GlStateManager.rotate(180 - yaw, 0, 1, 0);
            } else {
                GlStateManager.rotate(frame.facingDirection == EnumFacing.UP ? -90 : 90, 1, 0, 0);
            }
            GlStateManager.rotate(frame.getRotation() * 45, 0, 0, 1);
            GlStateManager.scale(.5F, .5F, .5F);
            Minecraft.getMinecraft().getRenderItem().renderItem(frame.getDisplayedItem(), ItemCameraTransforms.TransformType.FIXED);
            GlStateManager.popMatrix();
        }

        @Override
        protected ResourceLocation getEntityTexture(IslandDisplayFrame frame) {
            return TextureMap.LOCATION_BLOCKS_TEXTURE;
        }
    }

    private static final class BalloonRenderer extends Render<PhantomBalloon> {
        private static final ResourceLocation TEXTURE = DelightoFlightLegacy.id("textures/entity/phantom_membrane_balloon.png");
        private static final ResourceLocation ROPE = DelightoFlightLegacy.id("textures/entity/rope.png");
        private static final float TIE_HEIGHT = 1.6875F;
        private final ModelRenderer balloon;

        BalloonRenderer(RenderManager manager) {
            super(manager);
            ModelBase model = new ModelBase() { };
            model.textureWidth = 64;
            model.textureHeight = 64;
            balloon = new ModelRenderer(model, 0, 0);
            balloon.addBox(-5, -13, -5, 10, 10, 10);
            addTie(model, 2, 0, 0, -.7854F);
            addTie(model, -2, 0, 0, .7854F);
            addTie(model, 0, 2, .7854F, 0);
            addTie(model, 0, -2, -.7854F, 0);
        }

        private void addTie(ModelBase model, int x, int z, float pitch, float roll) {
            ModelRenderer tie = new ModelRenderer(model, x == 0 ? 8 : 0, 20);
            tie.setRotationPoint(x, -3, z);
            tie.rotateAngleX = pitch;
            tie.rotateAngleZ = roll;
            if (x == 0) {
                tie.addBox(-2, 0, 0, 4, 2, 0);
            } else {
                tie.addBox(0, 0, -2, 0, 2, 4);
            }
            balloon.addChild(tie);
        }

        @Override
        public void doRender(PhantomBalloon entity, double x, double y, double z, float yaw, float partialTicks) {
            Block basket = ForgeRegistries.BLOCKS.getValue(entity.hasBambooBasket() ? PhantomBalloon.BAMBOO : PhantomBalloon.WOODEN);
            float age = Math.max(0, entity.ticksExisted + partialTicks - 10);
            float fade = Math.min(1, age / 20);
            float balloonSway = MathHelper.sin(age * .15F) * 10 * fade;
            float basketSway = MathHelper.sin(age * .15F - .45F) * 9 * fade;
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            if (basket != null) {
                IBlockState state = basket.getDefaultState();
                BlockRendererDispatcher dispatcher = Minecraft.getMinecraft().getBlockRendererDispatcher();
                GlStateManager.pushMatrix();
                bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
                GlStateManager.translate(0, TIE_HEIGHT, 0);
                GlStateManager.rotate(basketSway, 0, 0, 1);
                GlStateManager.translate(0, -TIE_HEIGHT, 0);
                GlStateManager.translate(-.5F, 0, -.5F);
                dispatcher.getBlockModelRenderer().renderModelBrightnessColor(state, dispatcher.getModelForState(state), 1, 1, 1, 1);
                GlStateManager.popMatrix();
                AxisAlignedBB bounds = state.getBoundingBox(entity.world, entity.getPosition());
                renderRopes(bounds, new Vec3d(renderManager.viewerPosX - entity.posX,
                    renderManager.viewerPosY - entity.posY, renderManager.viewerPosZ - entity.posZ), balloonSway, basketSway);
            }
            GlStateManager.pushMatrix();
            bindEntityTexture(entity);
            GlStateManager.translate(0, 2, 0);
            GlStateManager.rotate(balloonSway, 0, 0, 1);
            GlStateManager.translate(0, -.5F, 0);
            GlStateManager.rotate(180, 0, 0, 1);
            balloon.render(.0625F);
            GlStateManager.popMatrix();
            GlStateManager.popMatrix();
            super.doRender(entity, x, y, z, yaw, partialTicks);
        }

        private void renderRopes(AxisAlignedBB bounds, Vec3d camera, float balloonSway, float basketSway) {
            Vec3d start = sway(0, TIE_HEIGHT, 0, 2, balloonSway);
            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder buffer = tessellator.getBuffer();
            bindTexture(ROPE);
            GlStateManager.disableCull();
            GlStateManager.disableLighting();
            GlStateManager.color(1, 1, 1, 1);
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
            for (double cornerX : new double[] {bounds.minX - .4375, bounds.maxX - .5625}) {
                for (double cornerZ : new double[] {bounds.minZ - .4375, bounds.maxZ - .5625}) {
                    Vec3d end = sway(cornerX, bounds.maxY, cornerZ, TIE_HEIGHT, basketSway);
                    Vec3d direction = end.subtract(start);
                    Vec3d side = camera.subtract(start).crossProduct(direction).normalize().scale(.03);
                    ropeVertex(buffer, start.subtract(side), 0, 0);
                    ropeVertex(buffer, start.add(side), 1, 0);
                    ropeVertex(buffer, end.add(side), 1, 1);
                    ropeVertex(buffer, end.subtract(side), 0, 1);
                }
            }
            tessellator.draw();
            GlStateManager.enableLighting();
            GlStateManager.enableCull();
        }

        private static Vec3d sway(double x, double y, double z, double pivot, float angle) {
            double radians = Math.toRadians(angle);
            double cos = Math.cos(radians);
            double sin = Math.sin(radians);
            double height = y - pivot;
            return new Vec3d(x * cos - height * sin, pivot + x * sin + height * cos, z);
        }

        private static void ropeVertex(BufferBuilder buffer, Vec3d point, double u, double v) {
            buffer.pos(point.x, point.y, point.z).tex(u, v).endVertex();
        }

        @Override
        protected ResourceLocation getEntityTexture(PhantomBalloon entity) {
            return TEXTURE;
        }
    }
}
