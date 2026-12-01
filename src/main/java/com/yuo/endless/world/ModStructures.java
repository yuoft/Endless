package com.yuo.endless.world;

import com.mojang.datafixers.util.Pair;
import com.yuo.endless.EndlessUtils;
import com.yuo.endless.entity.EndlessEntityTypes;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.heightproviders.ConstantHeight;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 模组结构
 */
public final class ModStructures {

    // 结构本体
    public static final ResourceKey<Structure> INFINITY_ROOM = ResourceKey.create(Registries.STRUCTURE, EndlessUtils.fa("infinity_room"));
    // 结构集（控制生成频率、间距）
    public static final ResourceKey<StructureSet> INFINITY_ROOM_SET = ResourceKey.create(Registries.STRUCTURE_SET, EndlessUtils.fa("infinity_room"));
    // 结构模板池（定义房间如何生成）
    public static final ResourceKey<StructureTemplatePool> INFINITY_ROOM_POOL = ResourceKey.create(Registries.TEMPLATE_POOL, EndlessUtils.fa("infinity_room"));
    /**
     * 自引用的空模板池，等价于 minecraft:empty。
     * 因为 datagen 里查不到原版动态注册表，所以自己建一个作为终止符。
     */
    public static final ResourceKey<StructureTemplatePool> EMPTY_POOL = ResourceKey.create(Registries.TEMPLATE_POOL, EndlessUtils.fa("empty"));

    private ModStructures() {
    }

    /**
     * 注册模板池：定义拼图结构由哪些 NBT 模板组成。
     */
    public static void bootstrapTemplatePools(BootstapContext<StructureTemplatePool> context) {
        HolderGetter<StructureTemplatePool> pools = context.lookup(Registries.TEMPLATE_POOL);
        // 获取刚注册的空池作为 fallback（原版要求 TemplatePool 必须有一个 fallback）
        Holder<StructureTemplatePool> empty = pools.getOrThrow(EMPTY_POOL);

        // 注册真正的空池：没有任何元素，作为 Jigsaw 拼接的终止符
        context.register(EMPTY_POOL, new StructureTemplatePool(empty, List.of(),
                StructureTemplatePool.Projection.RIGID));

        // 注册无限房间的模板池：
        // 只有一个元素 infinity_room.nbt，权重为 1，投影为 RIGID（固定投影，不随地形旋转）
        context.register(INFINITY_ROOM_POOL, new StructureTemplatePool(empty,
                List.of(Pair.of(StructurePoolElement.single(EndlessUtils.fa("infinity_room").toString()), 1)),
                StructureTemplatePool.Projection.RIGID));
    }

    /**
     * 注册结构本体：定义生成位置、群系、刷怪等。
     */
    public static void bootstrapStructures(BootstapContext<Structure> context) {
        HolderGetter<Biome> biomes = context.lookup(Registries.BIOME);
        HolderGetter<StructureTemplatePool> pools = context.lookup(Registries.TEMPLATE_POOL);

        // 结构范围内的刷怪：僵尸 + 无尽生物
        Map<MobCategory, StructureSpawnOverride> spawnOverrides = Map.of(
                MobCategory.CREATURE, new StructureSpawnOverride(
                        StructureSpawnOverride.BoundingBoxType.PIECE,
                        WeightedRandomList.create(
                                new MobSpawnSettings.SpawnerData(EntityType.ZOMBIE, 5, 1, 4),
                                new MobSpawnSettings.SpawnerData(EndlessEntityTypes.INFINITY_MOB.get(), 1, 1, 2))));

        // 结构生成设置：
        // - 生成于主世界生物群系
        // - 生成阶段为地表结构
        // - 地形适应为 BEARD_THIN（薄胡须，结构会贴合地形）
        Structure.StructureSettings settings = new Structure.StructureSettings(
                biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
                spawnOverrides,
                GenerationStep.Decoration.SURFACE_STRUCTURES,
                TerrainAdjustment.BEARD_THIN);

        context.register(INFINITY_ROOM, new JigsawStructure(
                settings,
                pools.getOrThrow(INFINITY_ROOM_POOL), // 使用的模板池
                Optional.empty(),                    // 起始高度：空（使用下方的 ConstantHeight 替代）
                1,                                   // 最大深度（拼图拼接的最大层数）
                ConstantHeight.of(VerticalAnchor.absolute(0)), // 起始 Y 高度：固定 Y=0
                false,                               // 是否生成于水面上
                Optional.of(Heightmap.Types.WORLD_SURFACE_WG), // 地表高度投影类型
                80));                                // 结构最大半径限制（区块）
    }

    /**
     * 注册结构集：控制该结构在世界中的生成频率、间距等。
     */
    public static void bootstrapStructureSets(BootstapContext<StructureSet> context) {
        HolderGetter<Structure> structures = context.lookup(Registries.STRUCTURE);

        context.register(INFINITY_ROOM_SET, new StructureSet(
                // 该结构集只包含一个结构：无限房间，权重为 1
                List.of(new StructureSet.StructureSelectionEntry(structures.getOrThrow(INFINITY_ROOM), 1)),
                // 随机分散放置：
                new RandomSpreadStructurePlacement(
                        Vec3i.ZERO,                               // 中心偏移
                        StructurePlacement.FrequencyReductionMethod.LEGACY_TYPE_3, // 频率减少算法
                        0.05F,                                    // 频率降低因子（越小越稀疏）
                        1695276474,                               // 随机种子（决定生成图案）
                        Optional.empty(),                         // 限制条件：无
                        16,                                       // 区块间距（16 个区块内最多生成一个）
                        6,                                        // 区块分离（距离最近的结构至少 6 个区块）
                        RandomSpreadType.LINEAR)));               // 线性随机分布
    }
}