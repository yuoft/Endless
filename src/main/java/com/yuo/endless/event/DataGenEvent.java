package com.yuo.endless.event;

import com.yuo.endless.Endless;
import com.yuo.endless.items.tool.InfinityDamageTypes;
import com.yuo.endless.recipe.ModDataRecipes;
import com.yuo.endless.world.ModDimensions;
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
                .add(Registries.DIMENSION_TYPE, ModDimensions::bootstrapDimensionType)
                .add(Registries.LEVEL_STEM, ModDimensions::bootstrapLevelStem);

        // 2. 只添加一次统一的 DatapackBuiltinEntriesProvider
        generator.addProvider(event.includeServer(), new DatapackBuiltinEntriesProvider(
                output, lookupProvider,
                datagenBuilder, // 使用专用的 Builder
                Set.of("minecraft", Endless.MOD_ID)
        ));
    }
}
