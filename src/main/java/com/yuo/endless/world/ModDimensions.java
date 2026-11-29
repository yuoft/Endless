package com.yuo.endless.world;

import com.yuo.endless.EndlessUtils;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;

import java.util.OptionalLong;

public class ModDimensions {
    public static final ResourceKey<LevelStem> TEST_LEVEL_STEM = ResourceKey.create(Registries.LEVEL_STEM, EndlessUtils.fa("test_dimension"));
    public static final ResourceKey<DimensionType> TEST_DIM_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE,EndlessUtils.fa("test_type"));

    // 这个方法将被 Datagen 调用
    public static void bootstrapDimensionType(BootstapContext<DimensionType> context) {
        context.register(TEST_DIM_TYPE, new DimensionType(
                OptionalLong.empty(), // 固定时间（empty 为正常昼夜循环）
                true,  // hasSkyLight: 是否有天空光
                false, // hasCeiling: 是否有天花板（如下界基岩顶）
                false, // ultrawarm: 是否极热（如下界）
                true,  // natural: 是否是自然维度（影响指南针等）
                1.0,   // coordinateScale: 坐标缩放（下界为 8.0）
                true,  // bedWorks: 床是否正常工作
                false, // respawnAnchorWorks: 重生锚是否工作
                0,     // minY: 最小高度
                256,   // height: 总高度
                256,   // logicalHeight: 逻辑高度
                BlockTags.INFINIBURN_OVERWORLD, // 火焰在此维度不会熄灭的方块标签
                BuiltinDimensionTypes.OVERWORLD_EFFECTS, // 天空效果（可自定义）
                1.0f,  // ambientLight: 环境光亮度
                new DimensionType.MonsterSettings(false, false, ConstantInt.of(0), 0) // 怪物生成设置
        ));
    }

    public static void bootstrapLevelStem(BootstapContext<LevelStem> context) {
        // 获取已注册的维度类型
        HolderGetter<DimensionType> dimensionTypes = context.lookup(Registries.DIMENSION_TYPE);
        Holder<DimensionType> dimType = dimensionTypes.getOrThrow(TEST_DIM_TYPE);

        // 选择生物群系源，这里复用主世界的生物群系
        BiomeSource biomeSource = new FixedBiomeSource(context.lookup(Registries.BIOME).getOrThrow(Biomes.PLAINS));

        // 选择噪声生成设置，这里复用主世界的"amplified"（放大化）地形
        HolderGetter<NoiseGeneratorSettings> noiseSettings = context.lookup(Registries.NOISE_SETTINGS);
        Holder<NoiseGeneratorSettings> noiseSetting = noiseSettings.getOrThrow(NoiseGeneratorSettings.FLOATING_ISLANDS);

        // 创建噪声区块生成器
        ChunkGenerator generator = new NoiseBasedChunkGenerator(biomeSource, noiseSetting);

        // 将维度类型和生成器组合成 LevelStem
        context.register(TEST_LEVEL_STEM, new LevelStem(dimType, generator));
    }
}