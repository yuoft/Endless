package com.yuo.endless;

import com.yuo.endless.blocks.EndlessBlocks;
import com.yuo.endless.blocks.Fluid.EndlessFluidTypes;
import com.yuo.endless.client.sound.EndlessSounds;
import com.yuo.endless.config.ModConfig;
import com.yuo.endless.container.EndlessMenuTypes;
import com.yuo.endless.entity.EndlessEntityTypes;
import com.yuo.endless.blocks.Fluid.EndlessFluids;
import com.yuo.endless.entity.spawn.EndlessBiomeModifiers;
import com.yuo.endless.items.EndlessItems;
import com.yuo.endless.proxy.ClientProxy;
import com.yuo.endless.proxy.CommonProxy;
import com.yuo.endless.proxy.IProxy;
import com.yuo.endless.recipe.EndlessRecipes;
import com.yuo.endless.tiles.EndlessTileTypes;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod("endless")
public class Endless {
	public static final String MOD_ID = "endless";
    public static final IProxy proxy = DistExecutor.safeRunForDist(() -> ClientProxy::new, () -> CommonProxy::new);
    @SuppressWarnings("removal")  //禁用过期警告
    public Endless() {
        ModLoadingContext.get().registerConfig(Type.COMMON, ModConfig.SERVER_CONFIG); //配置文件
        final IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        EndlessUtils.checkMods();
        //注册物品至mod总线
        EndlessItems.ITEMS.register(modEventBus);
        EndlessUtils.registerModCompat();
        EndlessBlocks.BLOCKS.register(modEventBus);
        EndlessTabs.TABS.register(modEventBus);
        EndlessEntityTypes.ENTITY_TYPES.register(modEventBus);
        EndlessFluidTypes.FLUID_TYPES.register(modEventBus);
        EndlessFluids.FLUIDS.register(modEventBus);
        EndlessTileTypes.TILE_ENTITIES.register(modEventBus);
        EndlessMenuTypes.CONTAINERS.register(modEventBus);
        EndlessRecipes.register(modEventBus);
        EndlessSounds.SOUNDS.register(modEventBus);
        EndlessBiomeModifiers.BIOME_MODIFIER_SERIALIZERS.register(modEventBus);
        proxy.registerHandlers(modEventBus);

        /**
         * 新维度完善:/execute in endless:endless_dimension run tp @s 0 100 0
         * 星空块加合成
         */
    }
}
