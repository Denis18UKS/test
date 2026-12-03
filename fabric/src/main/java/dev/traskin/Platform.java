package dev.traskin;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.player.AbstractClientPlayer;
public final class Platform implements ModInitializer {
 public static final ResourceLocation ID=new ResourceLocation("traskin","skin");
 public void onInitialize(){
  SkinServer.transport((p,packet)->{if(ServerPlayNetworking.canSend(p,ID)){var b=PacketByteBufs.create();packet.write(b);ServerPlayNetworking.send(p,ID,b);}});
  CommandRegistrationCallback.EVENT.register((d,r,e)->SkinServer.commands(d));
  ServerLifecycleEvents.SERVER_STARTED.register(SkinServer::start);
  ServerPlayConnectionEvents.JOIN.register((handler,sender,server)->SkinServer.join(handler.player));
 }
 public static ResourceLocation original(AbstractClientPlayer p){return p.getSkinTextureLocation();}
}
