package com.yuo.endless.event;

import com.yuo.endless.Endless;
import com.yuo.endless.entity.EndlessEntityTypes;
import com.yuo.endless.entity.InfinityMobEntity;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Endless.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class EndlessMobEvent {

    //实体属性
    @SubscribeEvent
    public static void onRegisterEntitiesAttr(EntityAttributeCreationEvent event) {
        event.put(EndlessEntityTypes.INFINITY_MOB.get(), InfinityMobEntity.createAttributes().build());
    }
}
