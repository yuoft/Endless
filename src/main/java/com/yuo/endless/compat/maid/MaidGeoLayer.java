package com.yuo.endless.compat.maid;

import com.github.tartaricacid.touhoulittlemaid.api.entity.IMaid;
import com.github.tartaricacid.touhoulittlemaid.client.entity.GeckoMaidEntity;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.GeckoEntityMaidRenderer;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.geckolib3.geo.GeoLayerRenderer;
import com.github.tartaricacid.touhoulittlemaid.geckolib3.geo.IGeoEntity;
import com.github.tartaricacid.touhoulittlemaid.geckolib3.geo.IGeoEntityRenderer;
import com.github.tartaricacid.touhoulittlemaid.geckolib3.geo.animated.AnimatedGeoModel;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.yuo.endless.client.AvaritiaShaders;
import com.yuo.endless.client.model.InfinityArmorModel;
import com.yuo.endless.client.render.EndlessRenderTypes;
import com.yuo.endless.event.EventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Mob;

import static net.minecraft.client.renderer.RenderStateShard.*;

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

                        RenderType COSMIC_ENTITY_RENDER_TYPE = EndlessRenderTypes.create("endless:cosmic_entity",
                                DefaultVertexFormat.NEW_ENTITY, Mode.QUADS, 10240,
                                CompositeState.builder().setShaderState(new ShaderStateShard(() -> AvaritiaShaders.cosmicShader))
                                        .setLightmapState(LIGHTMAP).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE)

                                        .setTextureState(BLOCK_SHEET_MIPPED).createCompositeState(true));
                        VertexConsumer cosmicConsumer = InfinityArmorModel.material(InfinityArmorModel.MASK).buffer(buffer, EndlessRenderTypes::mask2);

                        renderer.render(currentModel, entity, partialTick, EndlessRenderTypes.COSMIC_ENTITY_RENDER_TYPE,
                                poseStack, buffer, cosmicConsumer, packedLight, OverlayTexture.NO_OVERLAY,
                                0.84f, 1.0f, 0.95f, 0.15f);
                        poseStack.translate(0, 1.2f, 0.3f);
                        MaidLayer.renderWing(poseStack, buffer, maidEntity, cachedWingModel, packedLight);

                        poseStack.popPose();
                    }
                }
            }
        }
    }

}