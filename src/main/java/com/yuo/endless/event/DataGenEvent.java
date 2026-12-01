package com.yuo.endless.event;

import com.yuo.endless.Endless;
import com.yuo.endless.items.tool.InfinityDamageTypes;
import com.yuo.endless.recipe.ModDataRecipes;
import com.yuo.endless.world.ModBiomes;
import com.yuo.endless.world.ModDimensions;
import com.yuo.endless.world.ModFeatures;
import com.yuo.endless.world.ModStructures;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraftforge.common.data.DatapackBuiltinEntriesProvider;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

@Mod.EventBusSubscriber(modid = Endless.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class DataGenEvent {

    @SubscribeEvent
    public static void addLoot(GatherDataEvent event){
        boolean b = event.includeServer();
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        CompletableFuture<Provider> lookupProvider = event.getLookupProvider();
        generator.addProvider(event.includeServer(), new ModDataRecipes(output));

        // 1. 专门为 Datagen 创建一个新的 Builder，避免污染 InfinityDamageTypes.DAMAGE_BUILDER
        RegistrySetBuilder datagenBuilder = new RegistrySetBuilder()
                .add(Registries.DAMAGE_TYPE, InfinityDamageTypes::bootstrap)
                .add(Registries.CONFIGURED_FEATURE, ModFeatures::bootstrapConfigured)  // 额外矿物
                .add(Registries.PLACED_FEATURE, ModFeatures::bootstrapPlaced)
                // 结构：infinity_room（模板池 → 结构 → 结构集）
                .add(Registries.TEMPLATE_POOL, ModStructures::bootstrapTemplatePools)
                .add(Registries.STRUCTURE, ModStructures::bootstrapStructures)
                .add(Registries.STRUCTURE_SET, ModStructures::bootstrapStructureSets)
                .add(Registries.NOISE_SETTINGS, ModDimensions::bootstrapNoiseSettings)
                .add(Registries.LEVEL_STEM, ModDimensions::bootstrapLevelStem) //维度
                .add(Registries.BIOME, ModBiomes::bootstrapBiomes) //群系
                .add(Registries.DIMENSION_TYPE, ModDimensions::bootstrapDimensionType); //维度配置

        // 2. 只添加一次统一的 DatapackBuiltinEntriesProvider
        generator.addProvider(event.includeServer(), new DatapackBuiltinEntriesProvider(
                output, lookupProvider,
                datagenBuilder, // 使用专用的 Builder
                Set.of("minecraft", Endless.MOD_ID)
        ));
    }

}
