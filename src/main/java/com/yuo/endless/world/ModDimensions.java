package com.yuo.endless.world;

import com.mojang.datafixers.util.Pair;
import com.yuo.endless.EndlessUtils;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.SurfaceRules.RuleSource;
import net.minecraft.world.level.levelgen.placement.CaveSurface;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;

/**
 * 无尽维度。
 * <p>
 * 维度本体（浮空岛地形）由两个静态数据文件提供：
 * <ul>
 *   <li>{@code data/endless/dimension/endless_dimension.json}</li>
 *   <li>{@code data/endless/worldgen/noise_settings/endless_terrain.json}（原版浮空岛密度函数，高度 0~256）</li>
 * </ul>
 * 维度类型（{@link #MOD_DIM_TYPE}）由 datagen 生成。
 */
public class ModDimensions {

    /** 维度生成配置（静态 json） */
    public static final ResourceKey<LevelStem> MOD_LEVEL_STEM = ResourceKey.create(Registries.LEVEL_STEM, EndlessUtils.fa("endless_dimension"));
    /**
     * 维度基础配置（datagen：dimension_type/endless_type.json）
     */
    public static final ResourceKey<DimensionType> MOD_DIM_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE, EndlessUtils.fa("endless_type"));
    /**
     * 本维度对应的 Level（传送、判断用）
     */
    public static final ResourceKey<Level> ENDLESS_LEVEL = ResourceKey.create(Registries.DIMENSION, MOD_LEVEL_STEM.location());
    /**
     * 地形生成设置（静态 json：浮空岛）
     */
    public static final ResourceKey<NoiseGeneratorSettings> ENDLESS_TERRAIN = ResourceKey.create(Registries.NOISE_SETTINGS, EndlessUtils.fa("endless_terrain"));

    /** 最低高度：0 */
    public static final int MIN_Y = 0;
    /** 维度总高度：0 ~ 256 */
    public static final int HEIGHT = 256;

    /** 世界之塑的默认落点（会被床/重生点覆盖） */
    public static final int SPAWN_X = 0;
    public static final int SPAWN_Z = 0;

    /** 维度基础生成配置*/
    public static void bootstrapDimensionType(BootstapContext<DimensionType> context) {
        context.register(MOD_DIM_TYPE, new DimensionType(
                OptionalLong.of(18000),           // 固定时间（empty = 正常昼夜循环） 永夜
                true,                           // hasSkyLight：有天空光，白天亮、可以睡觉
                false,                          // hasCeiling：没有天花板
                false,                          // ultrawarm：不极热（水不会蒸发、床不会爆炸）
                true,                           // natural：自然维度（床、指南针、重生点都要它）
                1.0,                            // coordinateScale：与主世界 1:1
                true,                           // bedWorks：床可以睡、可以设重生点
                false,                          // respawnAnchorWorks：不用重生锚
                MIN_Y,                          // minY
                HEIGHT,                         // height
                HEIGHT,                         // logicalHeight（<=384）
                BlockTags.INFINIBURN_OVERWORLD, // 火焰不会熄灭的方块标签
                EndlessUtils.fa("endless_effects"), // 天空/云效果（客户端注册，云层抬到 y=256）
                0.0F,                           // ambientLight：0 = 和主世界一样靠天空光
                new DimensionType.MonsterSettings(false, true, UniformInt.of(0, 7), 0)
        ));
    }

    /** 维度群系和地形生成配置*/
    public static void bootstrapLevelStem(BootstapContext<LevelStem> context) {
        HolderGetter<DimensionType> dimensionTypes = context.lookup(Registries.DIMENSION_TYPE);
        Holder<DimensionType> dimType = dimensionTypes.getOrThrow(MOD_DIM_TYPE);

        HolderGetter<Biome> biomes = context.lookup(Registries.BIOME);

        Holder<Biome> endlessBiome = biomes.getOrThrow(ModBiomes.ENDLESS_BIOME);
        Holder<Biome> desert = biomes.getOrThrow(Biomes.DESERT);
        Holder<Biome> jungle = biomes.getOrThrow(Biomes.JUNGLE);
        Holder<Biome> snowy = biomes.getOrThrow(Biomes.SNOWY_PLAINS);
        Holder<Biome> lushCaves = biomes.getOrThrow(Biomes.LUSH_CAVES); // 【新增】获取繁茂洞穴

        List<Pair<Climate.ParameterPoint, Holder<Biome>>> entries = new ArrayList<>();

        // ================== 1. 地表群系 (限制深度在 -1.0 ~ 0.2) ==================

        // 无尽群系
        entries.add(Pair.of(Climate.parameters(
                Climate.Parameter.span(-0.4f, 0.4f),
                Climate.Parameter.span(-0.4f, 0.4f),
                Climate.Parameter.span(-1.0f, 1.0f),
                Climate.Parameter.span(-1.0f, 1.0f),
                Climate.Parameter.span(-1.0f, 0.2f), // 【修改】限制深度，给洞穴留出空间
                Climate.Parameter.span(-1.0f, 1.0f),
                0L), endlessBiome));

        // 雪原
        entries.add(Pair.of(Climate.parameters(
                Climate.Parameter.span(-1.0f, -0.6f),
                Climate.Parameter.span(-1.0f, 1.0f),
                Climate.Parameter.span(-1.0f, 1.0f),
                Climate.Parameter.span(-1.0f, 1.0f),
                Climate.Parameter.span(-1.0f, 0.2f), // 【修改】
                Climate.Parameter.span(-1.0f, 1.0f),
                0L), snowy));

        // 沙漠
        entries.add(Pair.of(Climate.parameters(
                Climate.Parameter.span(0.6f, 1.0f),
                Climate.Parameter.span(-1.0f, 0.0f),
                Climate.Parameter.span(-1.0f, 1.0f),
                Climate.Parameter.span(-1.0f, 1.0f),
                Climate.Parameter.span(-1.0f, 0.2f), // 【修改】
                Climate.Parameter.span(-1.0f, 1.0f),
                0L), desert));

        // 丛林
        entries.add(Pair.of(Climate.parameters(
                Climate.Parameter.span(0.6f, 1.0f),
                Climate.Parameter.span(0.0f, 1.0f),
                Climate.Parameter.span(-1.0f, 1.0f),
                Climate.Parameter.span(-1.0f, 1.0f),
                Climate.Parameter.span(-1.0f, 0.2f), // 【修改】
                Climate.Parameter.span(-1.0f, 1.0f),
                0L), jungle));

        // ================== 2. 地下群系：繁茂洞穴 (深度在 0.2 ~ 1.0) ==================
        entries.add(Pair.of(Climate.parameters(
                Climate.Parameter.span(-1.0f, 1.0f), // 温度不限
                Climate.Parameter.span(-1.0f, 1.0f), // 湿度不限
                Climate.Parameter.span(-1.0f, 1.0f), // 大陆度不限
                Climate.Parameter.span(-1.0f, 1.0f), // 侵蚀度不限
                Climate.Parameter.span(0.2f, 1.0f),  // 【新增】只在地下深层生成
                Climate.Parameter.span(-1.0f, 1.0f), // 怪异度不限
                0L), lushCaves));

        // 构建多群系源
        BiomeSource biomeSource = MultiNoiseBiomeSource.createFromList(new Climate.ParameterList<>(entries));

        HolderGetter<NoiseGeneratorSettings> noiseSettings = context.lookup(Registries.NOISE_SETTINGS);
        Holder<NoiseGeneratorSettings> noiseSetting = noiseSettings.getOrThrow(ENDLESS_TERRAIN);

        ChunkGenerator generator = new NoiseBasedChunkGenerator(biomeSource, noiseSetting);

        context.register(MOD_LEVEL_STEM, new LevelStem(dimType, generator));
    }
    /** 地形生成配置*/
    public static void bootstrapNoiseSettings(BootstapContext<NoiseGeneratorSettings> context) {
        // 1. 获取密度函数和噪声的查询器
        HolderGetter<DensityFunction> densityFunctions = context.lookup(Registries.DENSITY_FUNCTION);
        HolderGetter<NormalNoise.NoiseParameters> noises = context.lookup(Registries.NOISE);

        // 2. 调用原版的浮空岛噪声路由
        NoiseRouter router = NoiseRouterData.floatingIslands(densityFunctions, noises);

        SurfaceRules.RuleSource surfaceRule = SurfaceRules.sequence(
                // ================== 1. 繁茂洞穴专属方块 ==================
                SurfaceRules.ifTrue(SurfaceRules.isBiome(Biomes.LUSH_CAVES),
                        SurfaceRules.sequence(
                                getRuleSource(0, false, CaveSurface.FLOOR, Blocks.MOSS_BLOCK),   // 表层 1 格苔藓块
                                getRuleSource(1, true, CaveSurface.FLOOR, Blocks.CLAY),          // 下方几格黏土
                                getRuleSource(0, false, CaveSurface.CEILING, Blocks.STONE)       // 洞穴底部铺石头
                        )
                ),
                // ================== 2. 沙漠群系 ==================
                SurfaceRules.ifTrue(SurfaceRules.isBiome(Biomes.DESERT),
                        SurfaceRules.sequence(
                                getRuleSource(0, false, CaveSurface.FLOOR, Blocks.SAND),
                                getRuleSource(1, true, CaveSurface.FLOOR, Blocks.SANDSTONE),
                                getRuleSource(0, false, CaveSurface.CEILING, Blocks.SANDSTONE)
                        )
                ),
                // ================== 3. 雪原群系 ==================
                SurfaceRules.ifTrue(SurfaceRules.isBiome(Biomes.SNOWY_PLAINS),
                        SurfaceRules.sequence(
                                getRuleSource(0, false, CaveSurface.FLOOR, Blocks.SNOW_BLOCK),
                                getRuleSource(1, true, CaveSurface.FLOOR, Blocks.DIRT),
                                getRuleSource(0, false, CaveSurface.CEILING, Blocks.DIRT)
                        )
                ),
                // ================== 4. 其余群系（无尽/丛林等） ==================
                getRuleSource(0, false, CaveSurface.FLOOR, Blocks.GRASS_BLOCK),
                getRuleSource(1, true, CaveSurface.FLOOR, Blocks.DIRT),
                getRuleSource(0, false, CaveSurface.CEILING, Blocks.DIRT)
        );

        // 4. 注册 NoiseGeneratorSettings（噪声生成设置）
        // 这个类决定了维度的基础地形生成规则，相当于 JSON 里的 worldgen/noise_settings
        context.register(ENDLESS_TERRAIN, new NoiseGeneratorSettings(
                new NoiseSettings(0, 256, 2, 1),  // 维度的高度与噪声采样精度 作用：定义世界从 Y=0 到 Y=256。水平采样率 2，垂直采样率 1，决定了地形的平滑度与细节。
                Blocks.STONE.defaultBlockState(), //默认固体方块 作用：当密度函数计算大于 0（即陆地/岛屿内部）时，默认填充的方块。这里填石头。
                Blocks.WATER.defaultBlockState(), //默认流体方块 作用：当密度函数计算小于 0（即空气/海洋）且高度低于海平面时，填充的流体。这里填水。
                router,// 作用：使用原版末地的 floatingIslands（浮空岛）噪声路由。
                surfaceRule,//地表规则 作用：决定了岛屿表面的方块替换逻辑（例如把表层石头替换为草方块和泥土，底部替换为基岩）。
                List.of(), //出生点目标 作用：用于辅助计算世界出生点。留空（List.of()）则使用默认的出生点逻辑。
                0,//海平面高度 作用：低于该高度的空气会被水填充。由于是浮空岛，设置太高会导致下面全是水，这里设为 0。
                false, //禁用自然怪物生成 作用：false 表示不禁用。具体生成什么怪物由生物群系（ModBiomes）控制。
                false,//启用含水层 作用：false 表示关闭。如果开启，浮空岛内部的洞穴会随机生成液态水，容易导致水流破坏浮空岛结构。
                false,//启用大型矿脉 作用：false 表示关闭（如原版 1.18+ 的大型铜矿脉、铁矿脉）。我们的矿物由自己定义的 PlacedFeature 控制。
                false // 作用：false 表示使用新的随机数生成器，地形分布更现代。
        ));
    }

    /**
     * 快速生成一个地表方块替换规则（SurfaceRule）。
     * <p>
     * 作用：如果当前方块满足指定的深度和位置（地表/底部）条件，则将其替换为指定的方块。
     *
     * @param depth       深度偏移量。0 代表最表层；正数表示往下偏移（如 1 代表表层下方第 1 格）；负数表示往上。
     * @param flag        是否启用表面噪声深度干扰（addSurfaceDepth）。
     *                    - true：层厚度会根据噪声产生起伏，看起来更自然（适合泥土、石头等）。
     *                    - false：层厚度绝对平整，严格遵循深度限制（适合草方块、沙子等表层方块）。
     * @param caveSurface 目标表面类型：
     *                    - CaveSurface.FLOOR：岛屿的地面/表层。
     *                    - CaveSurface.CEILING：岛屿的底部/天花板。
     * @param block       要替换成的目标方块（如草方块、沙子、泥土等）。
     * @return 组合好的 SurfaceRules.RuleSource 规则。
     */
    private static RuleSource getRuleSource(int depth, boolean flag, CaveSurface caveSurface, Block block) {
        return SurfaceRules.ifTrue(
                // 1. 检查深度和表面条件
                SurfaceRules.stoneDepthCheck(depth, flag, caveSurface),
                // 2. 如果满足条件，则替换为指定的方块状态
                SurfaceRules.state(block.defaultBlockState())
        );
    }
}
