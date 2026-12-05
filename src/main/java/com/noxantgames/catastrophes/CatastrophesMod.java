package com.noxantgames.catastrophes;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class CatastrophesMod implements ModInitializer {
    public static Item WAND;

    @Override
    public void onInitialize() {
        WAND = Registry.register(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath("catastrophes", "cataclysm_wand"),
                new WandItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(e -> e.accept(WAND));

        PayloadTypeRegistry.playS2C().register(FxPayload.TYPE, FxPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(WandPayload.TYPE, WandPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(WandPayload.TYPE, (payload, ctx) -> handleWand(ctx.player(), payload));

        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> CatCommand.register(dispatcher));
        ServerTickEvents.END_SERVER_TICK.register(server -> DisasterManager.tick());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> DisasterManager.stopAll());
    }

    private static void handleWand(ServerPlayer p, WandPayload pl) {
        CommandSourceStack s = p.createCommandSourceStack();
        if (!s.hasPermission(2)) {
            p.sendSystemMessage(Component.literal("§cYou need operator permissions (level 2) to use the Cataclysm Wand."));
            return;
        }
        if (!p.getMainHandItem().is(WAND) && !p.getOffhandItem().is(WAND)) return;
        switch (pl.action()) {
            case 0 -> {
                if (pl.kind() >= 0 && pl.kind() < CatCommand.NAMES.length)
                    CatCommand.launch(s, pl.kind(), Math.max(1, Math.min(5, pl.lvl())), null);
            }
            case 1 -> {
                int n = DisasterManager.stopAll();
                p.sendSystemMessage(Component.literal("§a" + n + " cataclysm(s) stopped."));
            }
            case 2 -> {
                DisasterManager.destruction = pl.lvl() == 1;
                p.sendSystemMessage(Component.literal("§aBlock destruction: " + DisasterManager.destruction));
            }
            default -> { }
        }
    }
}
