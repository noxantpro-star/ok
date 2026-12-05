package com.noxantgames.catastrophes;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** La Cataclysm Wand : un clic droit ouvre le menu (géré côté client). */
public class WandItem extends Item {
    public WandItem(Properties properties) { super(properties); }

    @Override
    public boolean isFoil(ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Right-click to open the Cataclysm menu"));
        tooltip.add(Component.literal("§8Operators only (permission level 2)"));
    }
}
