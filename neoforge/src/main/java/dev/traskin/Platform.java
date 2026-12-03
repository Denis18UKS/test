package dev.traskin;
import net.neoforged.fml.common.Mod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.api.distmarker.Dist;
@Mod("traskin")
public final class Platform {
 public Platform(IEventBus bus){
  SkinServer.transport((p,packet)->PacketDistributor.sendToPlayer(p,new Payload(packet)));
  NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e)->SkinServer.commands(e.getDispatcher()));
  NeoForge.EVENT_BUS.addListener((ServerStartedEvent e)->SkinServer.start(e.getServer()));
  NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e)->{if(e.getEntity() instanceof ServerPlayer p)SkinServer.join(p);});
  bus.addListener((RegisterPayloadHandlersEvent e)->e.registrar("1").playToClient(Payload.TYPE,Payload.CODEC,(p,ctx)->ctx.enqueueWork(()->NeoClient.receive(p.data()))));
  if(FMLEnvironment.dist==Dist.CLIENT)NeoClient.init(bus);
 }
 public static ResourceLocation original(AbstractClientPlayer p){return p.getSkin().texture();}
}
