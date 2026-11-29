package com.yuo.endless.items;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.List;

public class WorldGenItem extends Item {
    public WorldGenItem() {
        super(new Properties().stacksTo(1).defaultDurability(999).fireResistant());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !(context.getLevel() instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }
        if (serverLevel.isClientSide) return InteractionResult.SUCCESS;

        RandomSource random = serverLevel.getRandom();

        //随机挑选结构
        Registry<Structure> structureRegistry = serverLevel.registryAccess().registryOrThrow(Registries.STRUCTURE);
        List<ResourceKey<Structure>> allStructures = structureRegistry.registryKeySet().stream()
                .filter(key -> structureRegistry.get(key) != null)
                .toList();

        if (allStructures.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.endless.world_gen.no_structures"), true);
            return InteractionResult.FAIL;
        }

        ResourceKey<Structure> randomKey = allStructures.get(random.nextInt(allStructures.size()));
        Structure structure = structureRegistry.get(randomKey);
        if (structure == null) return InteractionResult.FAIL;

        StructureStart structureStart = getStructure(serverLevel, player, structure);
        if (!structureStart.isValid()) {
            player.displayClientMessage(Component.translatable("message.endless.world_gen.generate_fail", randomKey.location().toString()), true);
            return InteractionResult.FAIL;
        }

        placeStructure(serverLevel, player, structureStart, randomKey);

        if (!player.getAbilities().instabuild) {
            context.getItemInHand().hurtAndBreak(1, player, p -> p.broadcastBreakEvent(context.getHand()));
        }

        return InteractionResult.SUCCESS;
    }

    /**
     * 获取生成参数，返回结构蓝图
     * @param structure 要生成的结构
     */
    private StructureStart getStructure(ServerLevel serverLevel, Player player, Structure structure){
        ChunkGenerator chunkGenerator = serverLevel.getChunkSource().getGenerator();
        BiomeSource biomeSource = chunkGenerator.getBiomeSource();
        RandomState randomState = serverLevel.getChunkSource().randomState();
        StructureTemplateManager templateManager = serverLevel.getStructureManager();

        // 玩家水平朝向向量
        float yaw = player.getYRot();
        double dirX = -Math.sin(Math.toRadians(yaw));
        double dirZ = Math.cos(Math.toRadians(yaw));

        // --- 3. 预生成蓝图以获取结构大小 ---
        ChunkPos playerChunk = new ChunkPos(player.blockPosition());
        StructureStart testStart = structure.generate(
                serverLevel.registryAccess(), chunkGenerator, biomeSource, randomState,
                templateManager, serverLevel.getSeed(), playerChunk, 0, serverLevel,
                biome -> true //取消群系限制
        );

        // --- 4. 动态计算生成距离 ---
        double distance = 4d; // 默认最小安全距离
        if (testStart.isValid()) {
            BoundingBox box = testStart.getBoundingBox();
            // 计算结构在 X 和 Z 轴的最大跨度，取其一半作为半径
            int widthX = box.maxX() - box.minX();
            int widthZ = box.maxZ() - box.minZ();
            int maxRadius = Math.max(widthX, widthZ) / 2;

            // 安全距离 = 结构半径 + 20格缓冲 (确保玩家不会卡在结构里)
            distance = Math.max(128d, maxRadius + 4.0D);
        }

        // --- 5. 计算前方最终位置 ---
        BlockPos targetPos = BlockPos.containing(player.getX() + dirX * distance, player.getY(), player.getZ() + dirZ * distance);
        ChunkPos finalChunkPos = new ChunkPos(targetPos);

        // --- 6. 在最终位置生成真正的蓝图 ---
        return structure.generate(
                serverLevel.registryAccess(), chunkGenerator, biomeSource, randomState,
                templateManager, serverLevel.getSeed(), finalChunkPos, 0, serverLevel, biome -> true
        );
    }

    /** 遍历并放置结构*/
    private void placeStructure(ServerLevel serverLevel, Player player, StructureStart structureStart, ResourceKey<Structure> randomKey){
        BoundingBox structureBox = structureStart.getBoundingBox();
        ChunkPos minPos = new ChunkPos(SectionPos.blockToSectionCoord(structureBox.minX()), SectionPos.blockToSectionCoord(structureBox.minZ()));
        ChunkPos maxPos = new ChunkPos(SectionPos.blockToSectionCoord(structureBox.maxX()), SectionPos.blockToSectionCoord(structureBox.maxZ()));

        int chunksPlaced = 0;
        for (int cx = minPos.x; cx <= maxPos.x; cx++) {
            for (int cz = minPos.z; cz <= maxPos.z; cz++) {
                ChunkPos currentChunk = new ChunkPos(cx, cz);
                serverLevel.getChunk(currentChunk.x, currentChunk.z, ChunkStatus.FULL, true);

                BoundingBox chunkBox = new BoundingBox(
                        currentChunk.getMinBlockX(), serverLevel.getMinBuildHeight(), currentChunk.getMinBlockZ(),
                        currentChunk.getMaxBlockX(), serverLevel.getMaxBuildHeight(), currentChunk.getMaxBlockZ()
                );

                structureStart.placeInChunk(
                        serverLevel, serverLevel.structureManager(), serverLevel.getChunkSource().getGenerator(),
                        serverLevel.getRandom(), chunkBox, currentChunk
                );
                chunksPlaced++;
            }
        }

        String structureKey = randomKey.location().toString();
        player.displayClientMessage(Component.translatable("message.endless.world_gen.success", structureKey, chunksPlaced), true);
    }
}