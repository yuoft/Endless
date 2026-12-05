package com.yuo.endless.blocks;

import com.yuo.endless.Endless;
import com.yuo.endless.blocks.Fluid.EndlessFluids;
import com.yuo.endless.blocks.Fluid.InfinityFluidBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

//方块注册
public class EndlessBlocks {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Endless.MOD_ID);

    public static RegistryObject<Block> crystalMatrixBlock = BLOCKS.register("crystal_matrix_block",
            () -> new OrdinaryToolBlock(MapColor.METAL, 4, ToolActions.PICKAXE_DIG, 9999, 99999));
    public static RegistryObject<Block> neutroniumBlock = BLOCKS.register("neutronium_block",
            () -> new OrdinaryToolBlock(MapColor.METAL, 5, ToolActions.PICKAXE_DIG, 99999, 999999));
    public static RegistryObject<Block> infinityBlock = BLOCKS.register("infinity_block",
            () -> new OrdinaryToolBlock(MapColor.METAL, 6, ToolActions.PICKAXE_DIG, Integer.MAX_VALUE, Float.MAX_VALUE));
    public static RegistryObject<Block> compressedCraftingTable = BLOCKS.register("compressed_crafting_table",
            () -> new OrdinaryBlock(MapColor.WOOD, 0, ToolActions.AXE_DIG, 5, 5));
    public static RegistryObject<Block> doubleCompressedCraftingTable = BLOCKS.register("double_compressed_crafting_table",
            () -> new OrdinaryToolBlock(MapColor.WOOD, 1, ToolActions.AXE_DIG, 5, 5));
    public static RegistryObject<Block> extremeCraftingTable = BLOCKS.register("extreme_crafting_table", ExtremeCraft::new);
    public static RegistryObject<Block> neutroniumCollector = BLOCKS.register("neutronium_collector", NeutronCollector::new);
    public static RegistryObject<Block> denseNeutroniumCollector = BLOCKS.register("dense_neutronium_collector", DenseNeutronCollector::new);
    public static RegistryObject<Block> denserNeutroniumCollector = BLOCKS.register("denser_neutronium_collector", DoubleNeutronCollector::new);
    public static RegistryObject<Block> densestNeutroniumCollector = BLOCKS.register("densest_neutronium_collector", TripleNeutronCollector::new);
    public static RegistryObject<Block> neutronCompressor = BLOCKS.register("neutron_compressor", NeutroniumCompressor::new);
    public static RegistryObject<Block> compressedChest = BLOCKS.register("compressed_chest", CompressorChest::new);
    public static RegistryObject<Block> infinityBox = BLOCKS.register("infinity_chest", InfinityBox::new);
    public static RegistryObject<Block> cosmicBlock = BLOCKS.register("cosmic_block", CosmicBlock::new);

    public static RegistryObject<InfinityFluidBlock> infinityFluid = BLOCKS.register("infinity_fluid",
            () -> new InfinityFluidBlock(EndlessFluids.infinityFluid));

}
