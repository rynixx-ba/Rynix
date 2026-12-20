package com.zyrix.client.mixins;

import io.netty.channel.Channel;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.listener.PacketListener;
import net.minecraft.network.packet.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({ClientConnection.class})
public interface AccessorClientConnection {
   @Accessor("channel")
   Channel zyrixChannel();

   @Invoker("handlePacket")
   static void zyrixHandlePacket(Packet<?> packet, PacketListener packetListener) {
      throw new AssertionError();
   }
}
