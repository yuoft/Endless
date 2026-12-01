package com.yuo.endless.world;

import com.yuo.endless.EndlessUtils;
import com.yuo.endless.blocks.EndlessBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.data.worldgen.features.OreFeatures;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.data.worldgen.features.VegetationFeatures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks; // 【新增】
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;

import java.util.List;

public final class ModFeatures {

    public static final ResourceKey<ConfiguredFeature<?, ?>> CRYSTAL_MATRIX_ORE = configured("crystal_matrix_ore");
    public static final ResourceKey<PlacedFeature> CRYSTAL_MATRIX_ORE_PLACED = placed("crystal_matrix_ore");

    public static final ResourceKey<ConfiguredFeature<?, ?>> NEUTRONIUM_ORE = configured("neutronium_ore");
    public static final ResourceKey<PlacedFeature> NEUTRONIUM_ORE_PLACED = placed("neutronium_ore");

    public static final ResourceKey<ConfiguredFeature<?, ?>> INFINITY_ORE = configured("infinity_ore");
    public static final ResourceKey<PlacedFeature> INFINITY_ORE_PLACED = placed("infinity_ore");

    public static final ResourceKey<ConfiguredFeature<?, ?>> NETHERITE_ORE = configured("netherite_ore");
    public static final ResourceKey<PlacedFeature> NETHERITE_ORE_PLACED = placed("netherite_ore");

    // 原版矿石
    public static final ResourceKey<PlacedFeature> COAL_ORE_PLACED = placed("coal_ore");
    public static final ResourceKey<PlacedFeature> IRON_ORE_PLACED = placed("iron_ore");
    public static final ResourceKey<PlacedFeature> COPPER_ORE_PLACED = placed("copper_ore");
    public static final ResourceKey<PlacedFeature> GOLD_ORE_PLACED = placed("gold_ore");
    public static final ResourceKey<PlacedFeature> REDSTONE_ORE_PLACED = placed("redstone_ore");
    public static final ResourceKey<PlacedFeature> LAPIS_ORE_PLACED = placed("lapis_ore");
    public static final ResourceKey<PlacedFeature> DIAMOND_ORE_PLACED = placed("diamond_ore");

    // 植被
    public static final ResourceKey<PlacedFeature> TREES_SPARSE = placed("trees_sparse");
    public static final ResourceKey<PlacedFeature> FLOWERS_SPARSE = placed("flowers_sparse");
    public static final ResourceKey<PlacedFeature> GRASS_SPARSE = placed("grass_sparse");

    private ModFeatures() {
    }

    private static ResourceKey<ConfiguredFeature<?, ?>> configured(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, EndlessUtils.fa(name));
    }

    private static ResourceKey<PlacedFeature> placed(String name) {
        return ResourceKey.create(Registries.PLACED_FEATURE, EndlessUtils.fa(name));
    }

    public static void bootstrapConfigured(BootstapContext<ConfiguredFeature<?, ?>> context) {
        TagMatchTest stone = new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES);

        context.register(CRYSTAL_MATRIX_ORE, new ConfiguredFeature<>(Feature.ORE,
                new OreConfiguration(List.of(OreConfiguration.target(stone, EndlessBlocks.crystalMatrixBlock.get().defaultBlockState())),
                        5, 0.0F)));

        context.register(NEUTRONIUM_ORE, new ConfiguredFeature<>(Feature.ORE,
                new OreConfiguration(List.of(OreConfiguration.target(stone, EndlessBlocks.neutroniumBlock.get().defaultBlockState())),
                        4, 0.0F)));

        context.register(INFINITY_ORE, new ConfiguredFeature<>(Feature.ORE,
                new OreConfiguration(List.of(OreConfiguration.target(stone, EndlessBlocks.infinityBlock.get().defaultBlockState())),
                        3, 0.0F)));

        context.register(NETHERITE_ORE, new ConfiguredFeature<>(Feature.ORE,
                new OreConfiguration(List.of(OreConfiguration.target(stone, Blocks.NETHERITE_BLOCK.defaultBlockState())),
                        6, 0.0f))); //每堆数量，空气暴露消失概率
    }

    public static void bootstrapPlaced(BootstapContext<PlacedFeature> context) {
        var configured = context.lookup(Registries.CONFIGURED_FEATURE);

        // 你的自定义矿石
        context.register(CRYSTAL_MATRIX_ORE_PLACED, new PlacedFeature(configured.getOrThrow(CRYSTAL_MATRIX_ORE),
                List.of(CountPlacement.of(6), InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(VerticalAnchor.absolute(50), VerticalAnchor.absolute(200)), BiomeFilter.biome())));

        context.register(NEUTRONIUM_ORE_PLACED, new PlacedFeature(configured.getOrThrow(NEUTRONIUM_ORE),
                List.of(CountPlacement.of(10), InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(VerticalAnchor.absolute(20), VerticalAnchor.absolute(100)), BiomeFilter.biome())));

        context.register(INFINITY_ORE_PLACED, new PlacedFeature(configured.getOrThrow(INFINITY_ORE),
                List.of(RarityFilter.onAverageOnceEvery(10), InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(VerticalAnchor.absolute(20), VerticalAnchor.absolute(50)), BiomeFilter.biome())));

        context.register(NETHERITE_ORE_PLACED, new PlacedFeature(configured.getOrThrow(NETHERITE_ORE),
                List.of(RarityFilter.onAverageOnceEvery(3), InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(VerticalAnchor.absolute(20), VerticalAnchor.absolute(200)), BiomeFilter.biome())));

        // 原版矿石注入（高度限制在浮空岛的 20~200 层）
        context.register(COAL_ORE_PLACED, new PlacedFeature(configured.getOrThrow(OreFeatures.ORE_COAL),
                List.of(CountPlacement.of(20), InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(VerticalAnchor.absolute(64), VerticalAnchor.absolute(200)), BiomeFilter.biome())));

        context.register(IRON_ORE_PLACED, new PlacedFeature(configured.getOrThrow(OreFeatures.ORE_IRON),
                List.of(CountPlacement.of(20), InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(VerticalAnchor.absolute(20), VerticalAnchor.absolute(200)), BiomeFilter.biome())));

        context.register(COPPER_ORE_PLACED, new PlacedFeature(configured.getOrThrow(OreFeatures.ORE_COPPER_LARGE),
                List.of(CountPlacement.of(16), InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(VerticalAnchor.absolute(20), VerticalAnchor.absolute(200)), BiomeFilter.biome())));

        context.register(GOLD_ORE_PLACED, new PlacedFeature(configured.getOrThrow(OreFeatures.ORE_GOLD),
                List.of(CountPlacement.of(4), InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(VerticalAnchor.absolute(0), VerticalAnchor.absolute(64)), BiomeFilter.biome())));

        context.register(REDSTONE_ORE_PLACED, new PlacedFeature(configured.getOrThrow(OreFeatures.ORE_REDSTONE),
                List.of(CountPlacement.of(8), InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(VerticalAnchor.absolute(20), VerticalAnchor.absolute(96)), BiomeFilter.biome())));

        context.register(LAPIS_ORE_PLACED, new PlacedFeature(configured.getOrThrow(OreFeatures.ORE_LAPIS),
                List.of(CountPlacement.of(2), InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(VerticalAnchor.absolute(20), VerticalAnchor.absolute(96)), BiomeFilter.biome())));

        context.register(DIAMOND_ORE_PLACED, new PlacedFeature(configured.getOrThrow(OreFeatures.ORE_DIAMOND_LARGE),
                List.of(CountPlacement.of(1), InSquarePlacement.spread(),
                        HeightRangePlacement.uniform(VerticalAnchor.absolute(20), VerticalAnchor.absolute(64)), BiomeFilter.biome())));

        // 植被
        context.register(TREES_SPARSE, new PlacedFeature(configured.getOrThrow(TreeFeatures.OAK),
                List.of(RarityFilter.onAverageOnceEvery(3), InSquarePlacement.spread(),
                        HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING), BiomeFilter.biome())));

        context.register(FLOWERS_SPARSE, new PlacedFeature(configured.getOrThrow(VegetationFeatures.FOREST_FLOWERS),
                List.of(RarityFilter.onAverageOnceEvery(4), InSquarePlacement.spread(),
                        HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING), BiomeFilter.biome())));

        context.register(GRASS_SPARSE, new PlacedFeature(configured.getOrThrow(VegetationFeatures.PATCH_GRASS),
                List.of(RarityFilter.onAverageOnceEvery(2), InSquarePlacement.spread(),
                        HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING), BiomeFilter.biome())));
    }
}