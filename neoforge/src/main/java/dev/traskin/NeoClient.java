package dev.traskin;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
public final class NeoClient {
 public static void receive(SkinPacket data){ClientSkins.receive(data);}
 public static void init(IEventBus bus){
  bus.addListener((RegisterShadersEvent e)->{try{e.registerShader(new ShaderInstance(e.getResourceProvider(),ResourceLocation.fromNamespaceAndPath("traskin","wave"),DefaultVertexFormat.NEW_ENTITY),s->SkinRenderType.shader=s);}catch(java.io.IOException ex){throw new RuntimeException(ex);}});
  NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e)->ClientSkins.tick());
  NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e)->ClientSkins.clear());
 }
}
