package com.yuo.endless.compat.oculus;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.yuo.endless.client.AvaritiaShaders;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

import java.util.function.Supplier;

public final class LateRenderTypes extends RenderStateShard {

    // 多边形偏移，防止与原模型 Z-Fighting
    private static final LayeringStateShard OVERLAY_BIAS = new LayeringStateShard("late_overlay_bias", () -> {
        RenderSystem.polygonOffset(-1.0F, -16.0F);
        RenderSystem.enablePolygonOffset();
    }, () -> {
        RenderSystem.polygonOffset(0.0F, 0.0F);
        RenderSystem.disablePolygonOffset();
    });

    // 物品和实体使用较小的初始缓冲区 (1536 足够应对绝大多数模型)
    public static final RenderType COSMIC_ITEM = cosmic("late_cosmic_item", DefaultVertexFormat.BLOCK, 1536,
            InventoryMenu.BLOCK_ATLAS, () -> AvaritiaShaders.cosmicShader, LEQUAL_DEPTH_TEST);

    public static final RenderType COSMIC_ENTITY = cosmic("late_cosmic_entity", DefaultVertexFormat.NEW_ENTITY, 1536,
            InventoryMenu.BLOCK_ATLAS, () -> AvaritiaShaders.cosmicShader, LEQUAL_DEPTH_TEST);

    // 方块可能涉及大范围渲染，保留 2MB
    public static final RenderType COSMIC_BLOCK = cosmic("late_cosmic_block", DefaultVertexFormat.BLOCK, 2097152,
            InventoryMenu.BLOCK_ATLAS, () -> AvaritiaShaders.cosmicShader, LEQUAL_DEPTH_TEST); 
    // 注意：把 NO_DEPTH_TEST 改回了 LEQUAL_DEPTH_TEST，防止方块星空穿墙。

    /**
     * 统一的星空 RenderType 生成方法
     */
    private static RenderType cosmic(String name, VertexFormat format, int bufferSize, ResourceLocation texture,
                                     Supplier<ShaderInstance> shader, DepthTestStateShard depthTest) {
        return RenderType.create(name, format, VertexFormat.Mode.QUADS, bufferSize, true, false,
                RenderType.CompositeState.builder()
                        .setShaderState(new ShaderStateShard(shader))
                        .setDepthTestState(depthTest)
                        .setLayeringState(OVERLAY_BIAS)
                        .setLightmapState(LIGHTMAP)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setCullState(CULL) // 【修改】开启背面剔除，防止实体内部面乱糊
                        .setWriteMaskState(COLOR_WRITE)
                        .setOutputState(MAIN_TARGET)
                        // 【修改】设为 true 有助于在光影环境下锁定完整的状态，防止被光影干扰
                        .createCompositeState(true)); 
    }

    private LateRenderTypes() { super("endless_late_types", () -> {}, () -> {}); }
}