package com.yuo.endless.items.tool;

import com.yuo.endless.compat.curios.CuriosCapProvider;
import com.yuo.endless.EndlessUtils;
import com.yuo.endless.entity.EndlessItemEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ICapabilityProvider;

import javax.annotation.Nullable;

public class InfinityTotem extends Item {
    public InfinityTotem() {
        super(new Properties().stacksTo(1).durability(10).fireResistant());
    }

    @Nullable
    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        if (EndlessUtils.isCurios){
            return new CuriosCapProvider(stack);
        }
        return super.initCapabilities(stack, nbt);
    }

    @Nullable
    @Override
    public Entity createEntity(Level level, Entity location, ItemStack stack) {
        return new EndlessItemEntity(level, location, stack);
    }

    //允许创建自定义物品实体
    @Override
    public boolean hasCustomEntity(ItemStack stack) {
        return true;
    }
}
