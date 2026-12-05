package com.yuo.endless.blocks;

import com.yuo.endless.tiles.CosmicTile;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.Nullable;

public class CosmicBlock extends Block implements EntityBlock {
    public CosmicBlock() {
        super(Properties.of().mapColor(MapColor.METAL).strength(9999999, 99999999).requiresCorrectToolForDrops());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return new CosmicTile(blockPos, blockState);
    }
}
