package com.yuo.endless.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yuo.endless.client.AvaritiaShaders;
import com.yuo.endless.client.lib.PerspectiveModelState;
import com.yuo.endless.client.lib.TransformUtils;
import com.yuo.endless.client.render.EndlessRenderTypes;
import com.yuo.endless.compat.oculus.CosmicItemLateRenderQueue;
import com.yuo.endless.compat.oculus.OculusCompat;
import com.yuo.endless.compat.oculus.RenderFrameState;
import com.yuo.endless.config.ModConfig;
import com.yuo.endless.items.EndlessItems;
import com.yuo.endless.items.MatterCluster;
import com.yuo.endless.items.tool.InfinityBow;
import com.yuo.endless.items.tool.InfinityCrossBow;
import com.yuo.endless.items.tool.InfinitySword;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class CosmicBakedModel extends WrappedItemModel implements IItemRenderer {
    private final List<ResourceLocation> maskSprite;

    public CosmicBakedModel(BakedModel wrapped, List<ResourceLocation> maskSprite) {
        super(wrapped);
        this.maskSprite = maskSprite;
    }

    @Override
    public void renderItem(ItemStack stack, ItemDisplayContext transformType, PoseStack pStack, MultiBufferSource source, int light, int overlay) {
        boolean isGuiContext = (transformType == ItemDisplayContext.GUI) || AvaritiaShaders.inventoryRender;
        boolean oculusActive = OculusCompat.isShaderPackActive();
        boolean shadowPass   = oculusActive && RenderFrameState.isShadowPass();
        boolean deferPath    = oculusActive && !shadowPass && CosmicItemLateRenderQueue.shouldDefer();

        if (stack.getItem() instanceof InfinitySword) {
            this.parentState = TransformUtils.DEFAULT_TOOL;
        } else if (stack.getItem() instanceof InfinityBow) {
            this.parentState = TransformUtils.DEFAULT_BOW;
        } else if (stack.getItem() instanceof InfinityCrossBow) {
            this.parentState = TransformUtils.DEFAULT_CROSSBOW;
        } else if (stack.getItem() instanceof BlockItem){
            this.parentState = TransformUtils.DEFAULT_BLOCK;
        }else this.parentState = TransformUtils.DEFAULT_ITEM;

        if (shadowPass) {
            this.renderWrapped(stack, pStack, source, light, overlay, true);
            return;
        }

        // 【关键拦截】如果 Shader 尚未就绪（例如 F3+T 瞬间），直接渲染原版模型并返回
        if (AvaritiaShaders.getCosmicShader() == null) {
            this.renderWrapped(stack, pStack, source, light, overlay, true);
            return;
        }

        this.renderWrapped(stack, pStack, source, light, overlay, true);
        if (source instanceof MultiBufferSource.BufferSource bs) {
            bs.endBatch();
        }

        Minecraft mc = Minecraft.getInstance();
        float yaw = 0.0F;
        float pitch = 0.0F;
        float scale = 1.0F;
        if (isGuiContext) {
            scale = 100.0F;
        } else {
            yaw = (float)(mc.player == null ? 1.0f : mc.player.getYRot() * 2.0f * Math.PI / 360.0);
            pitch = -(float)(mc.player == null ? 1.0f : mc.player.getXRot() * 2.0f * Math.PI / 360.0);
        }

        float opacity = stack.getItem() instanceof BlockItem ? 1.0F :
                (stack.getItem() == EndlessItems.matterCluster.get()) ? this.getMatterClusterOpacity(stack) :
                ModConfig.SERVER.isOldCosmicRender.get() ? 2.0F : 4.0F;

        // 星空 UV + uniform 统一由 AvaritiaShaders 维护（含重载后重新解析图集并强制上传）
        if (!AvaritiaShaders.applyCosmicUniforms(yaw, pitch, scale, opacity)) {
            return;
        }

        if (deferPath) {
            renderOculus(mc, pStack, stack, deferPath, light, overlay, yaw, pitch, scale, opacity);
        }else {
            renderCosmic(mc, pStack, source, stack, light, overlay);
        }
    }

    /**
     * 有光影兼容渲染逻辑
     */
    private void renderOculus(Minecraft mc, PoseStack pStack, ItemStack stack, boolean flag, int light, int overlay, float yaw, float pitch, float scale, float opacity){
        CosmicItemLateRenderQueue.CosmicUniforms uniforms =
                new CosmicItemLateRenderQueue.CosmicUniforms(yaw, pitch, scale, opacity, AvaritiaShaders.COSMIC_UVS);

        BakedModel model = this.wrapped.getOverrides().resolve(this.wrapped, stack, this.world, this.entity, 0);

        if (model != null && model.isGui3d() && stack.getItem() instanceof BlockItem) {
            CosmicItemLateRenderQueue.enqueue(pStack, getBlockItemQuads(model), stack, light, overlay, uniforms);
        } else {
            List<TextureAtlasSprite> atlasSprite = new ArrayList<>();
            for (ResourceLocation res : this.maskSprite) {
                atlasSprite.add(mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(res));
            }
            CosmicItemLateRenderQueue.enqueue(pStack, WrappedItemModel.bakeItem(atlasSprite), stack, light, overlay, uniforms);
        }
    }

    /**
     * 无光影渲染逻辑
     */
    private void renderCosmic(Minecraft mc, PoseStack pStack, MultiBufferSource source, ItemStack stack, int light, int overlay){
        VertexConsumer cons = source.getBuffer(EndlessRenderTypes.COSMIC_RENDER_TYPE);
        BakedModel model = this.wrapped.getOverrides().resolve(this.wrapped, stack, this.world, this.entity, 0);
        if (model != null && model.isGui3d() && stack.getItem() instanceof BlockItem) { //是否是方块
            mc.getItemRenderer().renderQuadList(pStack, cons, getBlockItemQuads(model), stack, light, overlay);
        } else {
            List<TextureAtlasSprite> atlasSprite = new ArrayList<>();

            for (ResourceLocation res : this.maskSprite) {
                atlasSprite.add(mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(res));
            }
            mc.getItemRenderer().renderQuadList(pStack, cons, bakeItem(atlasSprite), stack, light, overlay);
        }
    }

    private List<BakedQuad> getBlockItemQuads(BakedModel model) {
        List<BakedQuad> blockLayer = new ArrayList<>();
        RandomSource random = RandomSource.create();
        for (Direction direction : Direction.values()) //获取六面
            blockLayer.addAll(model.getQuads(null, direction, random));
        List<TextureAtlasSprite> maskSprites = new ArrayList<>();
        for (ResourceLocation res : this.maskSprite)
            maskSprites.add(Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(res));
        List<BakedQuad> overlayQuads = new ArrayList<>();
        for (BakedQuad base : blockLayer) { //添加纹理
            for (TextureAtlasSprite sprite : maskSprites) {
                BakedQuad masked = new BakedQuad(base.getVertices(), base.getTintIndex(), base.getDirection(), sprite, base.isShade());
                overlayQuads.add(masked);
            }
        }
        return overlayQuads;
    }

    public float getMatterClusterOpacity(ItemStack itemStack){
        float i = MatterCluster.getItemTag(itemStack).size() / (ModConfig.SERVER.matterClusterMaxTerm.get() * 1.0f);
        return (float) (Math.floor(i * 100) / 100.f) * 2;
    }

    public @Nullable PerspectiveModelState getModelState() {
        return (PerspectiveModelState)this.parentState;
    }

    public boolean isCosmic() {
        return true;
    }

    @Override
    public boolean useAmbientOcclusion() {
        return this.wrapped.useAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return this.wrapped.isGui3d();
    }

    @Override
    public boolean usesBlockLight() {
        return this.wrapped.usesBlockLight();
    }
}
