package com.yuo.endless.world;

import com.yuo.endless.EndlessUtils;
import com.yuo.endless.client.EndlessDimensionEffects;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BiomeDefaultFeatures;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * 无尽维度群系：平原风格——零散的树、花草，正常的主世界矿物，
 * 外加代码注册的额外矿物（水晶矩阵/中子/无尽块）。
 */
public class ModBiomes {

    public static final ResourceKey<Biome> ENDLESS_BIOME =
            ResourceKey.create(Registries.BIOME, EndlessUtils.fa("endless_biome"));

    public static void bootstrapBiomes(BootstapContext<Biome> context) {
        HolderGetter<PlacedFeature> placedFeatures = context.lookup(Registries.PLACED_FEATURE);
        HolderGetter<ConfiguredWorldCarver<?>> carvers = context.lookup(Registries.CONFIGURED_CARVER);

        BiomeGenerationSettings.Builder generation = new BiomeGenerationSettings.Builder(placedFeatures, carvers);

        // 洞穴、湖泊、地下水
        BiomeDefaultFeatures.addDefaultCarversAndLakes(generation);
        // 要塞/地牢类小结构（地牢）
        BiomeDefaultFeatures.addDefaultMonsterRoom(generation);
        // 地下矿物（煤、铁、金、钻石、红石、青金石、铜……）
        BiomeDefaultFeatures.addDefaultOres(generation);
        // 地下装饰：安山岩/闪长岩/花岗岩/泥土/沙砾等
        BiomeDefaultFeatures.addDefaultUndergroundVariety(generation);
        // 圆石、沙砾、黏土等软盘
        BiomeDefaultFeatures.addDefaultSoftDisks(generation);
        BiomeDefaultFeatures.addDefaultMushrooms(generation);
        BiomeDefaultFeatures.addDefaultSprings(generation);

        // 植被：只保留很稀疏的树 + 花草（原版平原那套太密，这里不用）
        generation.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION,
                placedFeatures.getOrThrow(ModFeatures.GRASS_SPARSE));
        generation.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION,
                placedFeatures.getOrThrow(ModFeatures.FLOWERS_SPARSE));
        generation.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION,
                placedFeatures.getOrThrow(ModFeatures.TREES_SPARSE));

        // ===== 额外矿物（代码添加） =====
        // 1. 原版基础矿石（定制高度 20~200）
        generation.addFeature(GenerationStep.Decoration.UNDERGROUND_ORES, placedFeatures.getOrThrow(ModFeatures.COAL_ORE_PLACED));
        generation.addFeature(GenerationStep.Decoration.UNDERGROUND_ORES, placedFeatures.getOrThrow(ModFeatures.IRON_ORE_PLACED));
        generation.addFeature(GenerationStep.Decoration.UNDERGROUND_ORES, placedFeatures.getOrThrow(ModFeatures.COPPER_ORE_PLACED));
        generation.addFeature(GenerationStep.Decoration.UNDERGROUND_ORES, placedFeatures.getOrThrow(ModFeatures.GOLD_ORE_PLACED));
        generation.addFeature(GenerationStep.Decoration.UNDERGROUND_ORES, placedFeatures.getOrThrow(ModFeatures.REDSTONE_ORE_PLACED));
        generation.addFeature(GenerationStep.Decoration.UNDERGROUND_ORES, placedFeatures.getOrThrow(ModFeatures.LAPIS_ORE_PLACED));
        generation.addFeature(GenerationStep.Decoration.UNDERGROUND_ORES, placedFeatures.getOrThrow(ModFeatures.DIAMOND_ORE_PLACED));
        generation.addFeature(GenerationStep.Decoration.UNDERGROUND_ORES, placedFeatures.getOrThrow(ModFeatures.NETHERITE_ORE_PLACED));

        // 2. 无尽模组自定义矿石
        generation.addFeature(GenerationStep.Decoration.UNDERGROUND_ORES, placedFeatures.getOrThrow(ModFeatures.CRYSTAL_MATRIX_ORE_PLACED));
        generation.addFeature(GenerationStep.Decoration.UNDERGROUND_ORES, placedFeatures.getOrThrow(ModFeatures.NEUTRONIUM_ORE_PLACED));
        generation.addFeature(GenerationStep.Decoration.UNDERGROUND_ORES, placedFeatures.getOrThrow(ModFeatures.INFINITY_ORE_PLACED));

        // 生物：平原动物 + 怪物
        MobSpawnSettings.Builder spawn = new MobSpawnSettings.Builder();
        BiomeDefaultFeatures.plainsSpawns(spawn);
        // 添加沙漠特色生物
        spawn.addSpawn(MobCategory.CREATURE, new MobSpawnSettings.SpawnerData(EntityType.RABBIT, 4, 2, 3));
        spawn.addSpawn(MobCategory.MONSTER, new MobSpawnSettings.SpawnerData(EntityType.HUSK, 80, 4, 4));

        // 添加丛林特色生物
        spawn.addSpawn(MobCategory.CREATURE, new MobSpawnSettings.SpawnerData(EntityType.OCELOT, 2, 1, 3));
        spawn.addSpawn(MobCategory.CREATURE, new MobSpawnSettings.SpawnerData(EntityType.PARROT, 40, 1, 2));

        // 添加沼泽特色生物
        spawn.addSpawn(MobCategory.MONSTER, new MobSpawnSettings.SpawnerData(EntityType.SLIME, 1, 1, 1));

        context.register(ENDLESS_BIOME, new Biome.BiomeBuilder()
                .hasPrecipitation(true)
                .temperature(0.8F)
                .downfall(0.4F)
                .specialEffects(EndlessDimensionEffects.getInstance0())
                .mobSpawnSettings(spawn.build())
                .generationSettings(generation.build())
                .build());
    }
}
