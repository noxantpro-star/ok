package com.noxantgames.catastrophes.client;

import com.noxantgames.catastrophes.FxPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResultHolder;
import com.noxantgames.catastrophes.CatastrophesMod;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

public class CatastrophesClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CoreShaderRegistrationCallback.EVENT.register(ctx -> ctx.register(
                ResourceLocation.fromNamespaceAndPath("catastrophes", "fx"), DefaultVertexFormat.POSITION_TEX_COLOR, s -> Gfx.SHADER = s));
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (world.isClientSide && player.getItemInHand(hand).is(CatastrophesMod.WAND)) {
                Minecraft.getInstance().setScreen(new WandScreen());
                return InteractionResultHolder.success(player.getItemInHand(hand));
            }
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        });
        ClientPlayNetworking.registerGlobalReceiver(FxPayload.TYPE, (payload, ctx) -> ClientFx.spawn(payload));
        WorldRenderEvents.AFTER_TRANSLUCENT.register(ClientFx::render);
        HudRenderCallback.EVENT.register(ClientFx::hud);
        ClientTickEvents.END_CLIENT_TICK.register(ClientFx::tick);
    }
}
