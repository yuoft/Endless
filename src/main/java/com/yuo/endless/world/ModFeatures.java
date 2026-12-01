package com.yuo.endless.world;

import com.yuo.endless.EndlessUtils;
import com.yuo.endless.blocks.EndlessBlocks;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.data.worldgen.features.VegetationFeatures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;

import java.util.List;

public class ModFeatures {

    public static final ResourceKey<ConfiguredFeature<?, ?>> CRYSTAL_MATRIX_ORE = configured("crystal_matrix_ore");
    public static final ResourceKey<PlacedFeature> CRYSTAL_MATRIX_ORE_PLACED = placed("crystal_matrix_ore");
    public static final ResourceKey<ConfiguredFeature<?, ?>> NEUTRONIUM_ORE = configured("neutronium_ore");
    public static final ResourceKey<PlacedFeature> NEUTRONIUM_ORE_PLACED = placed("neutronium_ore");
    public static final ResourceKey<ConfiguredFeature<?, ?>> INFINITY_ORE = configured("infinity_ore");
    public static final ResourceKey<PlacedFeature> INFINITY_ORE_PLACED = placed("infinity_ore");

    // ==================== 原版矿石(改为自定义生成) ====================
    public static final ResourceKey<ConfiguredFeature<?, ?>> COAL_ORE = configured("coal_ore");
    public static final ResourceKey<PlacedFeature> COAL_ORE_PLACED = placed("coal_ore");
    public static final ResourceKey<ConfiguredFeature<?, ?>> IRON_ORE = configured("iron_ore");
    public static final ResourceKey<PlacedFeature> IRON_ORE_PLACED = placed("iron_ore");
    public static final ResourceKey<ConfiguredFeature<?, ?>> COPPER_ORE = configured("copper_ore");
    public static final ResourceKey<PlacedFeature> COPPER_ORE_PLACED = placed("copper_ore");
    public static final ResourceKey<ConfiguredFeature<?, ?>> GOLD_ORE = configured("gold_ore");
    public static final ResourceKey<PlacedFeature> GOLD_ORE_PLACED = placed("gold_ore");
    public static final ResourceKey<ConfiguredFeature<?, ?>> REDSTONE_ORE = configured("redstone_ore");
    public static final ResourceKey<PlacedFeature> REDSTONE_ORE_PLACED = placed("redstone_ore");
    public static final ResourceKey<ConfiguredFeature<?, ?>> LAPIS_ORE = configured("lapis_ore");
    public static final ResourceKey<PlacedFeature> LAPIS_ORE_PLACED = placed("lapis_ore");
    public static final ResourceKey<ConfiguredFeature<?, ?>> DIAMOND_ORE = configured("diamond_ore");
    public static final ResourceKey<PlacedFeature> DIAMOND_ORE_PLACED = placed("diamond_ore");
    public static final ResourceKey<ConfiguredFeature<?, ?>> NETHERITE_ORE = configured("netherite_ore");
    public static final ResourceKey<PlacedFeature> NETHERITE_ORE_PLACED = placed("netherite_ore");

    // 植被
    public static final ResourceKey<PlacedFeature> TREES_SPARSE = placed("trees_sparse");
    public static final ResourceKey<PlacedFeature> FLOWERS_SPARSE = placed("flowers_sparse");
    public static final ResourceKey<PlacedFeature> GRASS_SPARSE = placed("grass_sparse");

    private static ResourceKey<ConfiguredFeature<?, ?>> configured(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, EndlessUtils.fa(name));
    }

    private static ResourceKey<PlacedFeature> placed(String name) {
        return ResourceKey.create(Registries.PLACED_FEATURE, EndlessUtils.fa(name));
    }

    public static void bootstrapConfigured(BootstapContext<ConfiguredFeature<?, ?>> context) {
        TagMatchTest stone = new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES);
        TagMatchTest deepSlate = new TagMatchTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES);

        context.register(CRYSTAL_MATRIX_ORE, createOre(EndlessBlocks.crystalMatrixBlock.get().defaultBlockState(),
                stone, deepSlate, 5, 0.0f));
        context.register(NEUTRONIUM_ORE, createOre(EndlessBlocks.neutroniumBlock.get().defaultBlockState(),
                stone, deepSlate, 4, 0.0f));
        context.register(INFINITY_ORE, createOre(EndlessBlocks.infinityBlock.get().defaultBlockState(),
                stone, deepSlate, 3, 0.0f));

        // --- 原版矿石 (自己构建，打破原版高度限制) ---
        context.register(COAL_ORE, createOre(Blocks.COAL_BLOCK.defaultBlockState(), stone, deepSlate, 17, 0.0f));
        context.register(IRON_ORE, createOre(Blocks.IRON_BLOCK.defaultBlockState(), stone, deepSlate, 9, 0.0f));
        context.register(COPPER_ORE, createOre(Blocks.COPPER_BLOCK.defaultBlockState(), stone, deepSlate, 9, 0.0f));
        context.register(GOLD_ORE, createOre(Blocks.GOLD_BLOCK.defaultBlockState(), stone, deepSlate, 9, 0.0f));
        context.register(REDSTONE_ORE, createOre(Blocks.REDSTONE_BLOCK.defaultBlockState(), stone, deepSlate, 8, 0.0f));
        context.register(LAPIS_ORE, createOre(Blocks.LAPIS_BLOCK.defaultBlockState(), stone, deepSlate, 7, 0.0f));
        context.register(DIAMOND_ORE, createOre(Blocks.DIAMOND_BLOCK.defaultBlockState(), stone, deepSlate, 8, 0.1f));
        context.register(NETHERITE_ORE, createOre(Blocks.NETHERITE_BLOCK.defaultBlockState(), stone, deepSlate, 6, 0.1f));
    }

    /**
     * 快速生成 OreConfiguration
     * @param state 生成方块
     * @param stone 替换方块
     * @param size 每堆数量
     * @param airChane 空气暴露消失概率
     */
    private static ConfiguredFeature<?, ?> createOre(BlockState state, TagMatchTest stone, TagMatchTest deepSlate, int size, float airChane) {
        return new ConfiguredFeature<>(Feature.ORE, new OreConfiguration(List.of(OreConfiguration.target(stone, state)
                , OreConfiguration.target(deepSlate, state)), size, airChane));
    }

    public static void bootstrapPlaced(BootstapContext<PlacedFeature> context) {
        var configured = context.lookup(Registries.CONFIGURED_FEATURE);

        // 自定义矿石
        context.register(CRYSTAL_MATRIX_ORE_PLACED, createOrePlaced(configured.getOrThrow(CRYSTAL_MATRIX_ORE), 10, 64, 192));
        context.register(NEUTRONIUM_ORE_PLACED, createOrePlaced(configured.getOrThrow(NEUTRONIUM_ORE), 6, 0, 96));
        context.register(INFINITY_ORE_PLACED, new PlacedFeature(configured.getOrThrow(INFINITY_ORE),
                List.of(RarityFilter.onAverageOnceEvery(10), InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(VerticalAnchor.absolute(20), VerticalAnchor.absolute(50)), BiomeFilter.biome())));

        // ==================== 原版矿石 ====================
        context.register(COAL_ORE_PLACED, createOrePlaced(configured.getOrThrow(COAL_ORE), 16, 64, 192));
        context.register(IRON_ORE_PLACED, createOrePlaced(configured.getOrThrow(IRON_ORE), 14, 32, 160));
        context.register(COPPER_ORE_PLACED, createOrePlaced(configured.getOrThrow(COPPER_ORE), 14, 16, 128));
        context.register(GOLD_ORE_PLACED, createOrePlaced(configured.getOrThrow(GOLD_ORE), 8, 16, 96));
        context.register(REDSTONE_ORE_PLACED, createOrePlaced(configured.getOrThrow(REDSTONE_ORE), 10, 0, 64));
        context.register(LAPIS_ORE_PLACED, createOrePlaced(configured.getOrThrow(LAPIS_ORE), 10, 0, 64));
        context.register(DIAMOND_ORE_PLACED, createOrePlaced(configured.getOrThrow(DIAMOND_ORE), 4, 16, 48));
        context.register(NETHERITE_ORE_PLACED, createOrePlaced(configured.getOrThrow(NETHERITE_ORE), 3, 16, 32));

        // 植被
        context.register(TREES_SPARSE, createPlantPlaced(configured.getOrThrow(TreeFeatures.OAK), 3));
        context.register(FLOWERS_SPARSE, createPlantPlaced(configured.getOrThrow(VegetationFeatures.FLOWER_PLAIN), 1));
        context.register(GRASS_SPARSE, createPlantPlaced(configured.getOrThrow(VegetationFeatures.PATCH_GRASS), 2));
    }

    /**
     * 快速生成矿石高度和频率配置
     * @param feature 生成配置
     * @param rarity 生成次数
     * @param minY 最低生成高度
     * @param maxY 最高生成高度
     */
    private static PlacedFeature createOrePlaced(Holder<ConfiguredFeature<?, ?>> feature, int rarity, int minY, int maxY) {
        return new PlacedFeature(feature, List.of(CountPlacement.of(rarity), InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(VerticalAnchor.absolute(minY), VerticalAnchor.absolute(maxY)), BiomeFilter.biome()));
    }

    /**
     * 快速生成植物高度和频率配置
     * @param configured 生成配置
     * @param rarity 生成次数
     */
    private static PlacedFeature createPlantPlaced(Holder<ConfiguredFeature<?, ?>> configured, int rarity) {
        return new PlacedFeature(configured, List.of(RarityFilter.onAverageOnceEvery(rarity), InSquarePlacement.spread(),
                        HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING), BiomeFilter.biome()));
    }
}