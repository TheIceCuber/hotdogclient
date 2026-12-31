package dev.hotdog.mixin;

import dev.hotdog.HotdogClient;
import dev.hotdog.SecretWatch;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Only reads packets; nothing is changed, added or cancelled.
 * Hypixel sends one ping per server tick. Both chat and ticks are queued in arrival order.
 */
@Mixin(value = Connection.class, priority = 400)
public abstract class ConnectionMixin {
    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;genericsFtw(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;)V"))
    private void hotdog$read(ChannelHandlerContext context, Packet<?> packet, CallbackInfo ci) {
        if (packet instanceof ClientboundPingPacket ping && ping.getId() != 0) {
            Minecraft.getInstance().execute(HotdogClient::onServerTick);
        } else if (packet instanceof ClientboundSystemChatPacket chat && !chat.overlay()) {
            long received = System.nanoTime();
            String text = chat.content().getString().replaceAll("§.", "");
            Minecraft.getInstance().execute(() -> HotdogClient.onChat(text, received));
        } else if (packet instanceof ClientboundTakeItemEntityPacket take) {
            SecretWatch.onTake(take.getItemId());
        } else if (packet instanceof ClientboundSoundPacket sound) {
            SecretWatch.onSound(sound);
        }
    }

    @Inject(method = "sendPacket", at = @At("HEAD"))
    private void hotdog$send(Packet<?> packet, ChannelFutureListener listener, boolean flush, CallbackInfo ci) {
        if (packet instanceof ServerboundUseItemOnPacket use) SecretWatch.onUse(use.getHitResult().getBlockPos());
    }
}
