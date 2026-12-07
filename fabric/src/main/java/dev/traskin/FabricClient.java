package dev.traskin;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.minecraft.resources.ResourceLocation;
public final class FabricClient implements ClientModInitializer {
 public void onInitializeClient(){
  CoreShaderRegistrationCallback.EVENT.register(c->c.register(new ResourceLocation("traskin","wave"),DefaultVertexFormat.NEW_ENTITY,s->SkinRenderType.shader=s));
  ClientPlayNetworking.registerGlobalReceiver(Platform.ID,(client,handler,b,sender)->{SkinPacket p=SkinPacket.read(b);client.execute(()->ClientSkins.receive(p));});
  ClientPlayNetworking.registerGlobalReceiver(Platform.PROFILE_ID,(client,handler,b,sender)->{SkinPacket p=SkinPacket.read(b);int[] a=new int[8];for(int i=0;i<8;i++)a[i]=b.readInt();int delay=b.readVarInt();long received=System.nanoTime();client.execute(()->ClientSkins.receiveProfile(p,a,delay-(System.nanoTime()-received)/1000000));});
  ClientPlayConnectionEvents.DISCONNECT.register((h,c)->ClientSkins.clear());
  ClientTickEvents.END_CLIENT_TICK.register(c->ClientSkins.tick());
 }
}
