package dev.traskin;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.resources.ResourceLocation;
public final class Platform implements ModInitializer {
 public static final ResourceLocation ID=new ResourceLocation("traskin","skin");
 public static final ResourceLocation PROFILE_ID=new ResourceLocation("traskin","profile_skin");
 public void onInitialize(){
  SkinServer.profileTransport((p,packet,effect,startAt)->{if(ServerPlayNetworking.canSend(p,PROFILE_ID)){var b=PacketByteBufs.create();packet.write(b);for(int x:effect)b.writeInt(x);b.writeVarInt((int)Math.max(-5000,Math.min(1000,startAt-System.currentTimeMillis())));ServerPlayNetworking.send(p,PROFILE_ID,b);}else if(ServerPlayNetworking.canSend(p,ID)){var b=PacketByteBufs.create();packet.write(b);ServerPlayNetworking.send(p,ID,b);}});
  SkinServer.transport((p,packet)->{if(ServerPlayNetworking.canSend(p,ID)){var b=PacketByteBufs.create();packet.write(b);ServerPlayNetworking.send(p,ID,b);}});
  CommandRegistrationCallback.EVENT.register((d,r,e)->SkinServer.commands(d));
  ServerLifecycleEvents.SERVER_STARTED.register(SkinServer::start);
  ServerPlayConnectionEvents.JOIN.register((handler,sender,server)->SkinServer.join(handler.player));
 }
}
