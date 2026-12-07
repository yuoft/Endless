package com.yuo.endless.compat.maid;

import com.github.tartaricacid.touhoulittlemaid.api.entity.IMaid;
import com.github.tartaricacid.touhoulittlemaid.client.model.bedrock.BedrockModel;
import com.github.tartaricacid.touhoulittlemaid.client.resource.CustomPackLoader;
import com.github.tartaricacid.touhoulittlemaid.entity.item.EntityBroom;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.yuo.endless.EndlessUtils;
import com.yuo.endless.client.AvaritiaShaders;
import com.yuo.endless.client.model.InfinityArmorModel;
import com.yuo.endless.client.render.EndlessRenderTypes;
import com.yuo.endless.compat.oculus.MaidLateRenderQueue;
import com.yuo.endless.compat.oculus.OculusCompat;
import com.yuo.endless.compat.oculus.RenderFrameState;
import com.yuo.endless.event.EventHandler;
import com.yuo.endless.items.armor.InfinityArmor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class MaidLayer extends RenderLayer<Mob, BedrockModel<Mob>> {
    private static final ResourceLocation wingTex = EndlessUtils.fa("textures/models/infinity_armor_wing.png");
    private static final ResourceLocation wingGlowTex = EndlessUtils.fa("textures/models/infinity_armor_wingglow.png");
    private BedrockModel<Mob> maidModel;
    private final InfinityArmorModel cachedWingModel;
    private final Minecraft mc = Minecraft.getInstance();

    public MaidLayer(LivingEntityRenderer<Mob, BedrockModel<Mob>> renderer) {
        super(renderer);
        cachedWingModel = new InfinityArmorModel(InfinityArmorModel.rebuildWings().bakeRoot(), 0);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, Mob entity, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (mc.level == null) return;

        boolean oculusActive = OculusCompat.isShaderPackActive();
        boolean shadowPass = oculusActive && RenderFrameState.isShadowPass();
        boolean deferPath = oculusActive && !shadowPass && MaidLateRenderQueue.shouldDefer();

        if (shadowPass) return;

        updateShaderParams(entity);

        IMaid maid = IMaid.convert(entity);
        if (maid != null) {
            EntityMaid maidEntity = maid.asStrictMaid();
            if (maidEntity == null) return;

            if (EventHandler.isAllInfinite(maidEntity)){
                // 渲染身体星空效果
                poseStack.pushPose();
                CustomPackLoader.MAID_MODELS.getModel(maidEntity.getModelId()).ifPresent((model) -> {
                    this.maidModel = model;
                });
                if (this.maidModel != null) {
                    poseStack.translate(0,0.50f,-0.25f);
                    if (deferPath) {
                        // 【光影模式】入队延迟渲染
                        MaidLateRenderQueue.enqueueStandard(this.maidModel, poseStack, maidEntity, packedLight);
                    } else {
                        VertexConsumer consumer = InfinityArmorModel.material(InfinityArmorModel.MASK_INV).buffer(buffer, EndlessRenderTypes::mask3);
                        this.getParentModel().renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY,
                                0.84f, 1.0f, 0.95f, 0.2f);
                    }
                    if (isMaidFly(maidEntity))
                        renderWing(poseStack, buffer, maidEntity, cachedWingModel, packedLight, deferPath);
                }
                poseStack.popPose();
            }
        }
    }

    /** 判断女仆是否装备无尽甲和处于滞空，飞行状态*/
    public static boolean isMaidFly(LivingEntity living){
        if (!(living instanceof EntityMaid maid)) return false;
        ItemStack chest = living.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.getItem() instanceof InfinityArmor){
            return isFlying(maid);
        }
        return false;
    }

    /**
     * 是否处于空中，下落或飞行状态（排除梯子、水中、岩浆、蛛网）
     */
    public static boolean isFlying(EntityMaid maid) {
        // 1. 排除特殊状态：着地、爬梯子/藤蔓、在水里、在岩浆里
        if (maid.onGround() || maid.onClimbable() || maid.isInWater() || maid.isInLava()) {
            return false;
        }

        // 2. 排除蛛网状态（原版没有直接的 isInWeb，通过检测碰撞箱所在方块判断）
        if (isInWeb(maid)) {
            return false;
        }

        // 3. 骑乘扫帚（如果是骑着扫帚，无论垂直速度如何，都算飞行）
        if (maid.getVehicle() instanceof EntityBroom) {
            return true;
        }

        // 4. 鞘翅滑翔状态
        if (maid.isFallFlying()) {
            return true;
        }

        // 5. 无重力状态（模组赋予的创造飞行等）
        if (maid.isNoGravity()) {
            return true;
        }

        // 6. 真正的空中“下落”（垂直速度小于 0，代表正在掉下去）
        // 注意：起跳瞬间 y > 0 不算下落；但如果是想判断“滞空”，可以把条件改为 y != 0
        double yVelocity = maid.getDeltaMovement().y;
        if (yVelocity < -0.05D) {
            return true;
        }

        return false;
    }

    /**
     * 检测实体是否位于蜘蛛网中
     */
    public static boolean isInWeb(EntityMaid maid) {
        // 获取实体碰撞箱，并稍微向内收缩一点，避免卡在边缘时误判
        AABB boundingBox = maid.getBoundingBox().deflate(0.05D);

        // 遍历碰撞箱覆盖的所有方块位置
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(boundingBox.minX), Mth.floor(boundingBox.minY), Mth.floor(boundingBox.minZ),
                Mth.floor(boundingBox.maxX), Mth.floor(boundingBox.maxY), Mth.floor(boundingBox.maxZ))) {

            BlockState state = maid.level().getBlockState(pos);
            if (state.is(Blocks.COBWEB)) {
                return true;
            }
        }
        return false;
    }

    public static RenderType glow(ResourceLocation tex) {
        return RenderType.create("glow", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 0, CompositeState.builder().setShaderState(RenderType.POSITION_COLOR_TEX_LIGHTMAP_SHADER).setTextureState(new TextureStateShard(tex, false, false)).setTransparencyState(RenderType.LIGHTNING_TRANSPARENCY).setCullState(RenderType.NO_CULL).setLayeringState(RenderType.VIEW_OFFSET_Z_LAYERING).createCompositeState(true));
    }

    public static RenderType mask(ResourceLocation tex) {
        return RenderType.create("mask", DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 0, CompositeState.builder().setShaderState(new ShaderStateShard(() -> AvaritiaShaders.cosmicShader)).setTextureState(new TextureStateShard(tex, false, false)).setTransparencyState(RenderType.TRANSLUCENT_TRANSPARENCY).setLightmapState(RenderType.LIGHTMAP).setWriteMaskState(RenderStateShard.COLOR_WRITE).setCullState(RenderType.NO_CULL).setLayeringState(RenderType.VIEW_OFFSET_Z_LAYERING).createCompositeState(true));
    }

    /**
     * 渲染女仆翅膀
     * @param entityMaid 女仆实体
     * @param model 女仆模型
     */
    public static void renderWing(PoseStack poseStack, MultiBufferSource buffer, EntityMaid entityMaid, InfinityArmorModel model, int packedLight, boolean deferPath){
        float f3 = entityMaid.getEyeHeight() * 0.5f;
        float f2 = entityMaid.getEyeHeight() * 0.5f;
        float r = 0.84f;
        float g = 1.0f;
        float b = 0.95f;
        float a = 0.5f;

        poseStack.pushPose();
        poseStack.scale(f2, f2, f2);
        poseStack.translate(0.0, f3, 0.0);
        model.renderToBufferWing(poseStack, buffer.getBuffer(RenderType.armorCutoutNoCull(wingTex)), packedLight, OverlayTexture.NO_OVERLAY, r, g, b, a);
        if (deferPath) {
            MaidLateRenderQueue.enqueueWing(model, entityMaid, poseStack, packedLight);
        } else {
            model.renderToBufferWing(poseStack, InfinityArmorModel.material(InfinityArmorModel.WING).buffer(buffer, MaidLayer::mask), packedLight, OverlayTexture.NO_OVERLAY, r, g, b, a);
        }
        model.renderToBufferWing(poseStack, buffer.getBuffer(MaidLayer.glow(wingGlowTex)), packedLight, OverlayTexture.NO_OVERLAY, r, g, b, a);
        poseStack.popPose();
    }

    /**
     * 星空参数更新
     */
    public static void updateShaderParams(Mob entity) {
        float yaw = (float) (entity.getYRot() * 2.0f * Math.PI / 360.0);
        float pitch = -(float) (entity.getXRot() * 2.0f * Math.PI / 360.0);
        float scale = AvaritiaShaders.inventoryRender ? 100.0F : 1.0F;

        AvaritiaShaders.applyCosmicUniforms(yaw, pitch, scale,  0.5f);
    }
}