package com.yuo.endless.event;

import com.yuo.endless.Endless;
import com.yuo.endless.world.ModDimensions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/** 只处理新维度相关事件*/
@Mod.EventBusSubscriber(modid = Endless.MOD_ID)
public class DimensionEvent {

    // 为不同属性定义固定的 UUID，确保全局唯一
    private static final UUID HEALTH_MODIFIER_UUID = UUID.fromString("a1b2c3d4-e5f6-7890-1234-56789abcdef0");
    private static final UUID ATTACK_MODIFIER_UUID = UUID.fromString("b2c3d4e5-f6a7-8901-2345-6789abcdef01");
    private static final UUID ARMOR_MODIFIER_UUID  = UUID.fromString("c3d4e5f6-a7b8-9012-3456-789abcdef012");

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        // 只在服务端且 Tick 结束时执行
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            if (player.level().dimension() == ModDimensions.ENDLESS_LEVEL) {
                // 判断坐标低于 -64，并且处于掉落状态（Y轴速度为负）
                if (player.getY() < -64 && player.getDeltaMovement().y < 0) {

                    player.teleportTo(player.getX(), 256, player.getZ());

                    // 重置玩家的移动速度和坠落距离，防止受到摔落伤害
                    player.setDeltaMovement(0, 0, 0);
                    player.fallDistance = 0;
                    player.hasImpulse = true; // 强制同步位置给客户端

                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
                    player.displayClientMessage(Component.translatable("message.endless.void_protection"), true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity().level().dimension() == ModDimensions.ENDLESS_LEVEL) {
            if (event.getLevel().getBlockState(event.getPos()).is(BlockTags.BEDS)) {
                // 3. 在服务端执行重生点设置
                if (event.getEntity() instanceof ServerPlayer player) {
                    // 手动设置玩家的重生点 - - 朝向 是否强制（false 表示玩家可以再次睡其他床重置）发送原版提示消息
                    player.setRespawnPosition(ModDimensions.ENDLESS_LEVEL, event.getPos(), player.getYRot(), false, true);
                    player.displayClientMessage(Component.translatable("block.minecraft.set_spawn"), true);
                }

                // 4. 取消事件，直接打断原版的睡觉判定（防止玩家躺下、无视怪物检查）
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        }
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.getLevel().dimension() != ModDimensions.ENDLESS_LEVEL) {
            return;
        }
        if (event.getEntity() instanceof Player) return;

        if (event.getEntity() instanceof LivingEntity living) {
            // 判断倍率：动物 5 倍（加成 4.0），其他生物 10 倍（加成 9.0）
            double multiplier = (living instanceof Animal) ? 5.0D : 10.0D;
            double amount = multiplier - 1.0D;

            // --- 1. 修改最大生命值 ---
            AttributeInstance maxHealth = living.getAttribute(Attributes.MAX_HEALTH);
            if (maxHealth != null) {
                // 创建一个“乘算总加成”的修饰符
                AttributeModifier healthMod = new AttributeModifier(HEALTH_MODIFIER_UUID, "endless_dim_health", amount, Operation.MULTIPLY_TOTAL);
                // 如果还没有这个修饰符，则添加
                if (!maxHealth.hasModifier(healthMod)) {
                    maxHealth.addPermanentModifier(healthMod);
                    living.setHealth(living.getMaxHealth()); // 加完血量上限后立刻回满血
                }
            }

            // --- 2. 修改攻击伤害 ---
            AttributeInstance attackDamage = living.getAttribute(Attributes.ATTACK_DAMAGE);
            if (attackDamage != null && attackDamage.getBaseValue() > 0) {
                AttributeModifier attackMod = new AttributeModifier(ATTACK_MODIFIER_UUID, "endless_dim_attack", amount, Operation.MULTIPLY_TOTAL);
                if (!attackDamage.hasModifier(attackMod)) {
                    attackDamage.addPermanentModifier(attackMod);
                }
            }

            // --- 3. 修改护甲值 ---
            AttributeInstance armor = living.getAttribute(Attributes.ARMOR);
            if (armor != null && armor.getBaseValue() > 0) {
                AttributeModifier armorMod = new AttributeModifier(ARMOR_MODIFIER_UUID, "endless_dim_armor", amount, Operation.MULTIPLY_TOTAL);
                if (!armor.hasModifier(armorMod)) {
                    armor.addPermanentModifier(armorMod);
                }
            }
        }
    }

    /**
     * 放大经验掉落
     */
    @SubscribeEvent
    public static void onLivingExperienceDrop(LivingExperienceDropEvent event) {
        Level level = event.getEntity().level();
        if (level.isClientSide() || level.dimension() != ModDimensions.ENDLESS_LEVEL) {
            return;
        }

        // 倍率与属性放大保持一致：动物 5 倍，怪物 10 倍
        double multiplier = (event.getEntity() instanceof Animal) ? 5.0D : 10.0D;

        int originalXp = event.getDroppedExperience();
        // 直接修改事件中掉落的经验值
        event.setDroppedExperience((int) (originalXp * multiplier));
    }
}
