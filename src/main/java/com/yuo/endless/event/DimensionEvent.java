package com.yuo.endless.event;

import com.yuo.endless.Endless;
import com.yuo.endless.world.ModDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 只处理新维度相关事件*/
@Mod.EventBusSubscriber(modid = Endless.MOD_ID)
public class DimensionEvent {

    // 为不同属性定义固定的 UUID，确保全局唯一
    private static final UUID HEALTH_MODIFIER_UUID = UUID.fromString("a1b2c3d4-e5f6-7890-1234-56789abcdef0");
    private static final UUID ATTACK_MODIFIER_UUID = UUID.fromString("b2c3d4e5-f6a7-8901-2345-6789abcdef01");
    private static final UUID ARMOR_MODIFIER_UUID  = UUID.fromString("c3d4e5f6-a7b8-9012-3456-789abcdef012");

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.getLevel().dimension() != ModDimensions.ENDLESS_LEVEL) {
            return;
        }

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
        if (event.getEntity().level().isClientSide() || event.getEntity().level().dimension() != ModDimensions.ENDLESS_LEVEL) {
            return;
        }

        // 倍率与属性放大保持一致：动物 5 倍，怪物 10 倍
        double multiplier = (event.getEntity() instanceof Animal) ? 5.0D : 10.0D;

        int originalXp = event.getDroppedExperience();
        // 直接修改事件中掉落的经验值
        event.setDroppedExperience((int) (originalXp * multiplier));
    }

    /**
     * 放大掉落物数量
     */
    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (event.getEntity().level().isClientSide() || event.getEntity().level().dimension() != ModDimensions.ENDLESS_LEVEL) {
            return;
        }

        double multiplier = (event.getEntity() instanceof Animal) ? 5.0D : 10.0D;

        // 用来存放因超出单组堆叠上限而分裂出来的新掉落物
        List<ItemEntity> newDrops = new ArrayList<>();

        // 遍历原有的所有掉落物实体
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.isEmpty() || !stack.isStackable()) {
                // 如果是不可堆叠的物品（比如附魔书、无尽剑），保持原样，防止出现 10 把无尽剑
                continue;
            }

            int totalCount = stack.getCount() * (int) multiplier;
            int maxStack = stack.getMaxStackSize();

            if (totalCount <= maxStack) {
                // 如果翻倍后没超过最大堆叠数（如原本掉 2 个苹果，翻 10 倍是 20 个），直接修改数量
                stack.setCount(totalCount);
            } else {
                // 如果超过了最大堆叠数（如原本掉 8 个骨头，翻 10 倍是 80 个）
                // 先把当前掉落物塞满
                stack.setCount(maxStack);
                int remaining = totalCount - maxStack;

                // 剩下的数量分裂成新的掉落物实体
                while (remaining > 0) {
                    int count = Math.min(maxStack, remaining);
                    ItemStack newStack = stack.copy();
                    newStack.setCount(count);

                    ItemEntity newDrop = new ItemEntity(
                            event.getEntity().level(),
                            drop.getX(), drop.getY(), drop.getZ(),
                            newStack
                    );

                    // 给新分裂的掉落物加一点随机弹跳速度，防止它们全部重叠在一个点卡顿
                    newDrop.setDeltaMovement(
                            (event.getEntity().getRandom().nextDouble() - 0.5) * 0.2,
                            event.getEntity().getRandom().nextDouble() * 0.2 + 0.1,
                            (event.getEntity().getRandom().nextDouble() - 0.5) * 0.2
                    );

                    newDrops.add(newDrop);
                    remaining -= count;
                }
            }
        }

        // 将新生成的掉落物实体加入事件返回列表中
        event.getDrops().addAll(newDrops);
    }
}
