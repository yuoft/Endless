package com.yuo.endless.compat.maid;

import com.github.tartaricacid.touhoulittlemaid.api.entity.IMaid;
import com.github.tartaricacid.touhoulittlemaid.client.entity.GeckoMaidEntity;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.GeckoEntityMaidRenderer;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.geckolib3.geo.GeoLayerRenderer;
import com.github.tartaricacid.touhoulittlemaid.geckolib3.geo.IGeoEntity;
import com.github.tartaricacid.touhoulittlemaid.geckolib3.geo.IGeoEntityRenderer;
import com.github.tartaricacid.touhoulittlemaid.geckolib3.geo.animated.AnimatedGeoModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yuo.endless.client.model.InfinityArmorModel;
import com.yuo.endless.client.render.EndlessRenderTypes;
import com.yuo.endless.compat.oculus.MaidLateRenderQueue;
import com.yuo.endless.compat.oculus.OculusCompat;
import com.yuo.endless.compat.oculus.RenderFrameState;
import com.yuo.endless.event.EventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Mob;

public class MaidGeoLayer<T extends Mob, R extends IGeoEntityRenderer<T>> extends GeoLayerRenderer<T, R> {
    private final InfinityArmorModel cachedWingModel;
    private final Minecraft mc = Minecraft.getInstance();
    private final R geoEntityRenderer;

    public MaidGeoLayer(R renderer) {
        super(renderer);
        this.geoEntityRenderer = renderer;
        this.cachedWingModel = new InfinityArmorModel(InfinityArmorModel.rebuildWings().bakeRoot(), 0);
    }

    @Override
    public GeoLayerRenderer<T, R> copy(IGeoEntityRenderer iGeoEntityRenderer) {
        return new MaidGeoLayer(iGeoEntityRenderer);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T entity, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (mc.level == null) return;
        boolean oculusActive = OculusCompat.isShaderPackActive();
        boolean shadowPass = oculusActive && RenderFrameState.isShadowPass();
        boolean deferPath = oculusActive && !shadowPass && MaidLateRenderQueue.shouldDefer();

        if (shadowPass) return;

        MaidLayer.updateShaderParams(entity);

        IMaid maid = IMaid.convert(entity);
        if (maid != null) {
            EntityMaid maidEntity = maid.asStrictMaid();
            if (maidEntity == null) return;

            IGeoEntity geoEntity = this.getGeoEntity(entity);
            if (geoEntity instanceof GeckoMaidEntity<?> geckoMaid){
                if (this.geoEntityRenderer instanceof GeckoEntityMaidRenderer){
                    GeckoEntityMaidRenderer<T> renderer = (GeckoEntityMaidRenderer<T>)this.geoEntityRenderer;
                    AnimatedGeoModel currentModel = renderer.getAnimatableEntity(entity).getCurrentModel();

                    if (currentModel != null && EventHandler.isAllInfinite(maidEntity)){
                        poseStack.pushPose();

                        if (deferPath) {
                            // 【光影模式】入队延迟渲染
                            MaidLateRenderQueue.enqueueGeo(renderer, currentModel, entity, partialTick, poseStack, packedLight);
                        } else {
                            VertexConsumer cosmicConsumer = InfinityArmorModel.material(InfinityArmorModel.MASK).buffer(buffer, EndlessRenderTypes::mask2);
                            renderer.render(currentModel, entity, partialTick, EndlessRenderTypes.COSMIC_ENTITY_RENDER_TYPE,
                                    poseStack, buffer, cosmicConsumer, packedLight, OverlayTexture.NO_OVERLAY,
                                    0.42f, 0.5f, 0.48f, 0.05f);
                        }
                        if (!maidEntity.isPassenger())
                            poseStack.translate(0, 1.2f, 0.3f);
                        if (MaidLayer.isMaidFly(maidEntity))
                            MaidLayer.renderWing(poseStack, buffer, maidEntity, cachedWingModel, packedLight, deferPath);

                        poseStack.popPose();
                    }
                }
            }
        }
    }

}