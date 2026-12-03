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
  ClientPlayConnectionEvents.DISCONNECT.register((h,c)->ClientSkins.clear());
  ClientTickEvents.END_CLIENT_TICK.register(c->ClientSkins.tick());
 }
}
