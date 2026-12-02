package com.yuo.endless.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * 无尽维度的天空/云表现。
 */
public class EndlessDimensionEffects extends DimensionSpecialEffects {
    /** 云层高度：高于维度上限 (256)，不会和地形/树相交 */
    public static final float CLOUD_HEIGHT = 256.0F;

    public EndlessDimensionEffects() {
        super(CLOUD_HEIGHT, true, SkyType.NORMAL, false, false);
    }

    /** 平原天空*/
    public static BiomeSpecialEffects getInstance() {
        return new BiomeSpecialEffects.Builder()
                .waterColor(4159204)
                .waterFogColor(329011)
                .fogColor(12638463)
                .skyColor(8103167)
                .build();
    }

    @Override
    public @NotNull Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        return fogColor.multiply(brightness * 0.94F + 0.06F, brightness * 0.94F + 0.06F, brightness * 0.91F + 0.09F);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    @Override
    public float getCloudHeight() {
        return CLOUD_HEIGHT;
    }
}
