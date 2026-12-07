package dev.traskin.effects;
import java.util.*;
import java.util.function.*;
import java.nio.file.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
public final class EffectsServer implements ModInitializer {
 static final ResourceLocation REQUEST=id("profile_request"),STATE=id("profile_state"),PREVIEW=id("profile_preview");
 static ResourceLocation id(String p){return new ResourceLocation("traskin_effects",p);}
 private static ProfileData.Store data=new ProfileData.Store();
 private static long revision;
 private static Path file;
 private static java.lang.reflect.Method skins,bytes;
 private static final Map<UUID,Long> requests=new HashMap<>();
 private static final Set<String> RESERVED=Set.of("reset","reload","list","profiles");
 @Override public void onInitialize(){
  try{
   Class<?> api=Class.forName("dev.traskin.SkinServer");skins=api.getMethod("skinNames");bytes=api.getMethod("skinBytes",String.class);
   api.getMethod("installProfiles",Supplier.class,BiFunction.class,BiFunction.class).invoke(null,(Supplier<Collection<String>>)()->data.profiles.keySet(),(BiFunction<String,ServerPlayer,String>)EffectsServer::resolveSkin,(BiFunction<String,ServerPlayer,int[]>)EffectsServer::resolveEffect);
  }catch(ReflectiveOperationException e){throw new IllegalStateException("TRASkin 1.0.8 required",e);}
  ServerLifecycleEvents.SERVER_STARTED.register(EffectsServer::load);
  ServerLifecycleEvents.SERVER_STOPPED.register(s->{file=null;data=new ProfileData.Store();requests.clear();revision=0;});
  ServerPlayConnectionEvents.JOIN.register((h,sender,server)->send(h.player,false,""));
  ServerPlayConnectionEvents.DISCONNECT.register((h,s)->requests.remove(h.player.getUUID()));
  CommandRegistrationCallback.EVENT.register((d,r,e)->d.register(Commands.literal("traskin").requires(s->s.hasPermission(2)).then(Commands.literal("profiles").executes(c->{ServerPlayer p=c.getSource().getPlayerOrException();if(!ServerPlayNetworking.canSend(p,STATE)){c.getSource().sendFailure(Component.literal("Нужен TRASkin Effects 1.4.0"));return 0;}send(p,true,"Открыть настройщик");return 1;}))));
  ServerPlayNetworking.registerGlobalReceiver(REQUEST,(server,p,h,b,sender)->{
   String json;try{json=b.readUtf(4096);}catch(RuntimeException e){return;}
   server.execute(()->{try{long now=System.nanoTime();if(now-requests.getOrDefault(p.getUUID(),0L)<100000000L)return;requests.put(p.getUUID(),now);ProfileData.Request q=ProfileData.JSON.fromJson(json,ProfileData.Request.class);if(q!=null)handle(p,q);}catch(Exception e){send(p,p.hasPermissions(2),"Ошибка запроса");}});
  });
 }
 @SuppressWarnings("unchecked") static List<String> skinNames(){try{return (List<String>)skins.invoke(null);}catch(Exception e){return List.of();}}
 static ProfileData.Binding binding(ProfileData.Profile pr,ServerPlayer p){return ProfileData.findBinding(pr,p.getUUID().toString(),p.getGameProfile().getName());}
 static String resolveSkin(String profile,ServerPlayer p){var b=binding(data.profiles.get(profile),p);return b==null?null:b.skin;}
 static int[] resolveEffect(String profile,ServerPlayer p){var pr=profile==null?null:data.profiles.get(profile);if(pr!=null){var b=binding(pr,p);return ProfileData.clean(b!=null&&b.effect!=null?b.effect:pr.effect);}return ProfileData.clean((data.personalAllowed||p.hasPermissions(2))?data.personal.get(p.getUUID().toString()):null);}
 static void load(MinecraftServer s){data=new ProfileData.Store();revision=0;requests.clear();file=s.getWorldPath(LevelResource.ROOT).resolve("traskin-profiles.json");
  try{if(Files.isRegularFile(file)&&Files.size(file)<=1048576){var read=ProfileData.JSON.fromJson(Files.readString(file),ProfileData.Store.class);if(read!=null&&read.profiles!=null&&read.personal!=null)data=read;}}catch(Exception e){System.err.println("[TRASkin Profiles] "+e);}
  data.profiles.entrySet().removeIf(e->!ProfileData.name(e.getKey())||RESERVED.contains(e.getKey())||e.getValue()==null||e.getValue().bindings==null);for(var pr:data.profiles.values()){pr.effect=ProfileData.clean(pr.effect);pr.bindings.entrySet().removeIf(e->e.getValue()==null||!ProfileData.player(e.getValue().player)||!ProfileData.name(e.getValue().skin));}
 }
 static void save()throws java.io.IOException{if(file==null)throw new java.io.IOException("No world");String json=ProfileData.JSON.toJson(data);if(json.length()>900000)throw new java.io.IOException("Too many profiles");Path tmp=file.resolveSibling(file.getFileName()+".tmp");Files.writeString(tmp,json);try{Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}}
 static int bindingCount(){return data.profiles.values().stream().mapToInt(p->p.bindings.size()).sum();}
 static void send(ServerPlayer p,boolean full,String message){
  if(!ServerPlayNetworking.canSend(p,STATE))return;var v=new ProfileData.View();v.admin=p.hasPermissions(2);v.personalAllowed=data.personalAllowed;v.revision=revision;v.message=message;v.personal=resolveEffect(null,p);
  if(full&&v.admin){v.profiles=data.profiles;v.skins=skinNames().stream().limit(2048).toList();v.players=p.getServer().getPlayerList().getPlayers().stream().map(x->x.getGameProfile().getName()).sorted().limit(512).toList();}
  String json=ProfileData.JSON.toJson(v);if(json.length()>950000){v.profiles=new TreeMap<>();v.message="Слишком большая библиотека";json=ProfileData.JSON.toJson(v);}
  var b=PacketByteBufs.create();b.writeBoolean(full&&v.admin);b.writeUtf(json,950000);ServerPlayNetworking.send(p,STATE,b);
 }
 static void handle(ServerPlayer p,ProfileData.Request q)throws Exception{
  if("hello".equals(q.action)){send(p,false,"");return;}
  if("open".equals(q.action)){if(p.hasPermissions(2))send(p,true,"Открыть настройщик");else send(p,false,"Нет прав");return;}
  if("personal".equals(q.action)){if(!data.personalAllowed&&!p.hasPermissions(2)){send(p,false,"Изменение личных эффектов запрещено");return;}var old=data.personal.put(p.getUUID().toString(),ProfileData.clean(q.effect));try{save();}catch(Exception e){if(old==null)data.personal.remove(p.getUUID().toString());else data.personal.put(p.getUUID().toString(),old);throw e;}send(p,false,"Эффект сохранён на сервере");return;}
  if(!p.hasPermissions(2)){send(p,false,"Нет прав администратора");return;}
  if("preview".equals(q.action)){if(!ProfileData.name(q.skin))return;byte[] image=(byte[])bytes.invoke(null,q.skin);if(image!=null&&image.length<=65536&&ServerPlayNetworking.canSend(p,PREVIEW)){var b=PacketByteBufs.create();b.writeUtf(q.skin,64);b.writeByteArray(image);ServerPlayNetworking.send(p,PREVIEW,b);}return;}
  if(q.revision!=revision){send(p,true,"Профили изменены другим администратором; обновлено");return;}
  var before=ProfileData.JSON.toJson(data);
  try{
   var pr=data.profiles.get(q.profile);
   switch(q.action){
    case "create","copy" -> {if(!ProfileData.name(q.other)||RESERVED.contains(q.other)||data.profiles.containsKey(q.other)||skinNames().contains(q.other)||data.profiles.size()>=ProfileData.MAX_PROFILES)throw new IllegalArgumentException("Недопустимое или занятое имя");if("copy".equals(q.action)&&pr==null)throw new IllegalArgumentException("Профиль не найден");if(pr!=null&&"copy".equals(q.action)&&bindingCount()+pr.bindings.size()>ProfileData.MAX_BINDINGS)throw new IllegalArgumentException("Лимит привязок");data.profiles.put(q.other,"copy".equals(q.action)?ProfileData.JSON.fromJson(ProfileData.JSON.toJson(pr),ProfileData.Profile.class):new ProfileData.Profile());}
    case "delete" -> {if(pr==null)throw new IllegalArgumentException("Профиль не найден");data.profiles.remove(q.profile);}
    case "effect" -> {if(pr==null)throw new IllegalArgumentException("Профиль не найден");pr.effect=ProfileData.clean(q.effect);}
    case "bind" -> {if(pr==null||!ProfileData.player(q.player)||!ProfileData.name(q.skin)||!skinNames().contains(q.skin))throw new IllegalArgumentException("Проверьте игрока и скин");String key=ProfileData.key(q.player);var existing=pr.bindings.get(key);if(existing==null&&bindingCount()>=ProfileData.MAX_BINDINGS)throw new IllegalArgumentException("Лимит привязок");var b=new ProfileData.Binding();b.player=q.player;b.skin=q.skin;b.effect=existing==null?null:existing.effect;var online=p.getServer().getPlayerList().getPlayerByName(q.player);b.uuid=online==null?(existing==null?"":existing.uuid):online.getUUID().toString();if(!b.uuid.isEmpty())pr.bindings.entrySet().removeIf(e->!e.getKey().equals(key)&&b.uuid.equals(e.getValue().uuid));pr.bindings.put(key,b);}
    case "unbind" -> {if(pr==null||!ProfileData.player(q.player))throw new IllegalArgumentException("Привязка не найдена");pr.bindings.remove(ProfileData.key(q.player));}
    case "individual" -> {if(pr==null||!ProfileData.player(q.player)||!pr.bindings.containsKey(ProfileData.key(q.player)))throw new IllegalArgumentException("Сначала сохраните привязку");pr.bindings.get(ProfileData.key(q.player)).effect=q.effect==null?null:ProfileData.clean(q.effect);}
    case "permission" -> data.personalAllowed=q.enabled;
    default -> throw new IllegalArgumentException("Неизвестное действие");
   }
   save();revision++;send(p,true,"Сохранено на сервере");if("permission".equals(q.action))for(ServerPlayer viewer:p.getServer().getPlayerList().getPlayers())if(viewer!=p)send(viewer,false,"Права на личные эффекты обновлены");
  }catch(Exception e){data=ProfileData.JSON.fromJson(before,ProfileData.Store.class);send(p,true,e instanceof IllegalArgumentException?e.getMessage():"Не удалось сохранить");}
 }
}
