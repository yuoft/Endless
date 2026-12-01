package com.yuo.endless.items;

import com.yuo.endless.world.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.List;

/**
 * 世界之塑：
 * <ul>
 *   <li>潜行 + 右键：在无尽维度与主世界之间传送（回主世界会回到离开时的位置）；</li>
 *   <li>普通右键方块：在面前生成一个随机结构。</li>
 * </ul>
 */
public class WorldGenItem extends Item {

    /** 记录“离开主世界时的位置”，回主世界时用它 */
    private static final String TAG_LAST_OVERWORLD = "endless:last_overworld_pos";

    public WorldGenItem() {
        super(new Properties().stacksTo(1).defaultDurability(999).fireResistant());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // 传送（只在服务端执行）
        if (player.isShiftKeyDown()){
            if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
                return tryTeleport(serverLevel, player) ? InteractionResultHolder.success(stack)
                        : InteractionResultHolder.fail(stack);
            }
            return InteractionResultHolder.success(stack);
        }

        return super.use(level, player, hand);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !(context.getLevel() instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }
        if (serverLevel.isClientSide) return InteractionResult.SUCCESS;

        if (player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }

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

    // ==================== 传送 ====================

    /**
     * 主世界 &lt;-&gt; 无尽维度。
     * 去无尽维度：优先用床/重生点，否则用默认落点；
     * 回主世界：回到离开时的位置（没记录时退回床/世界出生点）。
     */
    private static boolean tryTeleport(ServerLevel fromLevel, Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return false;

        MinecraftServer server = fromLevel.getServer();
        boolean inEndless = fromLevel.dimension() == ModDimensions.ENDLESS_LEVEL;
        ResourceKey<Level> targetKey = inEndless ? Level.OVERWORLD : ModDimensions.ENDLESS_LEVEL;
        ServerLevel targetLevel = server.getLevel(targetKey);
        if (targetLevel == null) {
            player.displayClientMessage(Component.translatable("message.endless.world_gen.no_dimension"), true);
            return false;
        }

        BlockPos destination;
        if (targetKey == ModDimensions.ENDLESS_LEVEL) {
            // 离开主世界前把位置记下来，回来时用
            if (fromLevel.dimension() == Level.OVERWORLD) {
                player.getPersistentData().putLong(TAG_LAST_OVERWORLD, player.blockPosition().asLong());
            }
            destination = getEntryPos(serverPlayer, targetLevel);
        } else {
            destination = getReturnPos(serverPlayer, targetLevel);
        }

        serverPlayer.teleportTo(targetLevel, destination.getX() + 0.5D, destination.getY(),
                destination.getZ() + 0.5D, serverPlayer.getYRot(), serverPlayer.getXRot());

        fromLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
        playArriveSound(targetLevel, destination);

        player.displayClientMessage(Component.translatable("message.endless.world_gen.teleport",
                Component.translatable(targetLevel.dimension().location().toLanguageKey("dimension")),
                destination.getX(), destination.getY(), destination.getZ()), true);
        return true;
    }

    private static void playArriveSound(ServerLevel targetLevel, BlockPos pos) {
        targetLevel.playSound(null, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** 进入无尽维度的落点：床 &gt; 默认点（浮空岛之间是虚空，默认点会就近找一块岛） */
    private static BlockPos getEntryPos(ServerPlayer player, ServerLevel endless) {
        BlockPos respawn = player.getRespawnPosition();
        if (respawn != null && player.getRespawnDimension() == endless.dimension()) {
            return respawn;
        }
        return findGroundPos(endless, ModDimensions.SPAWN_X, ModDimensions.SPAWN_Z);
    }

    /** 在 (x,z) 附近找一个有地面的列（浮空岛地形里 (0,0) 很可能是虚空） */
    private static BlockPos findGroundPos(ServerLevel level, int x, int z) {
        for (int r = 0; r <= 32; r += 16) {
            for (int dx = -r; dx <= r; dx += 16) {
                for (int dz = -r; dz <= r; dz += 16) {
                    if (r > 0 && Math.abs(dx) != r && Math.abs(dz) != r) continue; // 只查这一圈
                    BlockPos pos = standPos(level, x + dx, z + dz);
                    if (pos != null) {
                        return pos;
                    }
                }
            }
        }
        // 兜底：真的找不到地面就用高度图（可能在空中，但至少不会掉进虚空）
        level.getChunk(x >> 4, z >> 4);
        int fallback = Math.min(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z),
                level.getMaxBuildHeight() - 2);
        return new BlockPos(x, fallback, z);
    }

    /** 回主世界的落点：上次离开的位置 &gt; 床 &gt; 世界出生点 */
    private static BlockPos getReturnPos(ServerPlayer player, ServerLevel overworld) {
        CompoundTag data = player.getPersistentData();
        if (data.contains(TAG_LAST_OVERWORLD)) {
            BlockPos saved = BlockPos.of(data.getLong(TAG_LAST_OVERWORLD));
            if (hasRoomToStand(overworld, saved)) {
                return saved;
            }
            // 记录的位置不能站了（上方被堵），就回到同一 x/z 的地表
            BlockPos stand = standPos(overworld, saved.getX(), saved.getZ());
            return stand != null ? stand : saved;
        }

        BlockPos respawn = player.getRespawnPosition();
        if (respawn != null && player.getRespawnDimension() == Level.OVERWORLD) {
            return respawn;
        }
        BlockPos spawn = overworld.getSharedSpawnPos();
        // 世界出生点有时候不在地表（比如被设在地下），落下去会卡住，这里兜底到地表
        if (hasRoomToStand(overworld, spawn)) return spawn;
        BlockPos stand = standPos(overworld, spawn.getX(), spawn.getZ());
        return stand != null ? stand : spawn;
    }

    /**
     * 从世界顶部往下找一块"脚下是实心方块、头顶两格空气"的位置。
     * <p>
     * 不用高度图：维度改过高度（-64→0）后，老区块的高度图会和新区间错位，
     * 用 getHeight 会返回空中的错误高度，直接扫方块最可靠；浮空岛也是这么找岛面的。
     */
    private static BlockPos standPos(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        int top = level.getMaxBuildHeight() - 3;
        for (int y = top; y > level.getMinBuildHeight(); y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())) continue; // 需要两格空间
            if (level.getBlockState(pos.below()).canOcclude()) {
                return pos;
            }
        }
        return null;
    }

    private static boolean hasRoomToStand(ServerLevel level, BlockPos pos) {
        level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        return level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above())
                && level.getBlockState(pos.below()).canOcclude();
    }

    // ==================== 结构生成 ====================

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

            // 安全距离 = 结构半径 + 4格缓冲 (确保玩家不会卡在结构里)
            distance = Math.min(128d, maxRadius + 4.0D);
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
