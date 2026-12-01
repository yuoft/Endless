package com.yuo.endless.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.biome.AmbientParticleSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.phys.Vec3;

/**
 * 无尽维度的天空/云表现。
 * <p>
 * 浮空岛最高到 y≈190，而原版云层固定在 y=192，云会正好"切"在岛和树林中间，
 * 看起来就是一片片的平面。这里把云层抬到 320（维度顶 256 之上），天空表现其余照抄主世界。
 */
public class EndlessDimensionEffects extends DimensionSpecialEffects {

    /** 云层高度：高于维度上限 (256)，不会和地形/树相交 */
    public static final float CLOUD_HEIGHT = 320.0F;

    public EndlessDimensionEffects() {
        super(CLOUD_HEIGHT, true, SkyType.NORMAL, false, false);
    }

    public static BiomeSpecialEffects getInstance() {
        return new BiomeSpecialEffects.Builder()
                .waterColor(4159204)
                .waterFogColor(329011)
                .fogColor(12638463)
                .skyColor(8103167)
                .build();
    }

    public static BiomeSpecialEffects getInstance0() {
        return new BiomeSpecialEffects.Builder()
                // 水的颜色改成偏暗的青蓝色
                .waterColor(0x1A2B4C)
                // 水下迷雾改成极暗的深色
                .waterFogColor(0x050510)
                // 地平线雾气改成深蓝色
                .fogColor(0x1A1A2E)
                // 天空颜色改成深邃的星空蓝
                .skyColor(0x2B1B4D)

                // 【新增】添加环境粒子效果：像末地那样飘落的紫色星尘
                .ambientParticle(new AmbientParticleSettings(ParticleTypes.END_ROD, 0.002F))

                // 【新增】环境音效：偶尔听到空灵的洞穴声或末地风声
                .ambientLoopSound(SoundEvents.AMBIENT_SOUL_SAND_VALLEY_LOOP)
                // .ambientLoopSound(SoundEvents.AMBIENT_CAVE) // 也可以换成洞穴音效

                .build();
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        return fogColor.multiply(brightness * 0.94F + 0.06F,
                brightness * 0.94F + 0.06F,
                brightness * 0.91F + 0.09F);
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
