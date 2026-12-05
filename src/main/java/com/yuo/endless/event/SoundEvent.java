package com.yuo.endless.event;

import com.yuo.endless.client.gui.InfinityBoxScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(Dist.CLIENT)
public class SoundEvent {
    public static long lastPlayedLog = 0;
    public static long lastPlayedLeaf = 0;
    public static boolean IS_INFINITY_CHEST;

    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent
    public static void screenPre(ScreenEvent.Opening e) {
        if (e.getScreen() instanceof InfinityBoxScreen){
            IS_INFINITY_CHEST = true;
        }
    }

    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent
    public static void screenPost(ScreenEvent.Closing e) {
        if (e.getScreen() instanceof InfinityBoxScreen){
            IS_INFINITY_CHEST = false;
        }
    }

    @SubscribeEvent
    public static void sound(PlaySoundEvent event){
        String name = event.getName().trim();
        
        // 在连锁破坏时 以下声音设置最小播放间隔
        if (name.equals("block.grass.break") || name.equals("block.wood.break")) {
            //获取当前毫秒时间戳
            long now = System.currentTimeMillis();
            long then;

            if (name.equals("block.grass.break")) {
                then = lastPlayedLeaf;
                lastPlayedLeaf = now;
            } else {
                then = lastPlayedLog;
                lastPlayedLog = now;
            }

            // 如果距离上次播放不到 10 毫秒，直接拦截声音
            if (then != 0 && (now - then) < 10) {
                event.setSound(null);
            }
        }
    }
}