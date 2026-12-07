package dev.traskin.effects;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
final class ProfileClient{
 static ProfileData.View view=new ProfileData.View();
 private static Settings local;
 static boolean connected(){return Minecraft.getInstance().getConnection()!=null&&ClientPlayNetworking.canSend(EffectsServer.REQUEST);}
 static void init(){
  local=Settings.active.copy();
  Bridge.serverSave=s->{if(!connected())return false;var q=new ProfileData.Request();q.action="personal";q.effect=s.snapshot();send(q);return true;};
  Bridge.serverConnected=ProfileClient::connected;
  Bridge.openProfiles=()->{if(connected()){var q=new ProfileData.Request();q.action="open";send(q);}};
  ClientPlayConnectionEvents.JOIN.register((h,s,mc)->{local=Settings.active.copy();view=new ProfileData.View();if(connected()){var q=new ProfileData.Request();q.action="hello";send(q);}});
  ClientPlayConnectionEvents.DISCONNECT.register((h,mc)->{view=new ProfileData.View();if(local!=null)Settings.active=local.copy();});
  ClientPlayNetworking.registerGlobalReceiver(EffectsServer.STATE,(mc,h,b,sender)->{
   boolean full=b.readBoolean();String json=b.readUtf(950000);
   mc.execute(()->{try{var v=ProfileData.JSON.fromJson(json,ProfileData.View.class);if(v==null)return;Settings.active=ProfileData.settings(v.personal);if(full){view=v;if(mc.screen instanceof ProfileScreen screen)screen.update(v);else if("Открыть настройщик".equals(v.message))mc.setScreen(new ProfileScreen(mc.screen,v));}else{view.admin=v.admin;view.personalAllowed=v.personalAllowed;view.personal=v.personal;if(mc.player!=null&&!v.message.isEmpty())mc.player.displayClientMessage(Component.literal(v.message),true);}}catch(Exception e){System.err.println("[TRASkin Profiles] "+e);}});
  });
  ClientPlayNetworking.registerGlobalReceiver(EffectsServer.PREVIEW,(mc,h,b,sender)->{String skin=b.readUtf(64);byte[] png=b.readByteArray(65536);mc.execute(()->{if(mc.screen instanceof ProfileScreen screen)screen.preview(skin,png);});});
 }
 static void send(ProfileData.Request q){if(!connected())return;String json=ProfileData.JSON.toJson(q);if(json.length()>4096)return;var b=PacketByteBufs.create();b.writeUtf(json,4096);ClientPlayNetworking.send(EffectsServer.REQUEST,b);}
}
