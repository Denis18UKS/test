package dev.traskin;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.arguments.selector.EntitySelector;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.*;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import java.nio.file.*;
import java.util.*;
import java.io.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.util.function.BiConsumer;
public final class SkinServer {
 private static final Path DIR=Path.of("traskins"), CFG=Path.of("config/traskin.json");
 private static final Gson GSON=new GsonBuilder().setPrettyPrinting().create();
 private static final Map<UUID,String> assigned=new HashMap<>();
 private static final Map<UUID,Long> cooldown=new HashMap<>();
 private static final Map<String,byte[]> library=new TreeMap<>();
 private static BiConsumer<ServerPlayer,SkinPacket> sender;
 private static Config cfg=new Config();
 public static class Config { public int duration=1500; public float glow=.8f,electric=.85f,gold=.6f; public String direction="up"; public boolean soundEnabled=true; }
 public static void transport(BiConsumer<ServerPlayer,SkinPacket> s){ sender=s; }
 private static int channel(float f){return Math.round(Math.max(0,Math.min(1,Float.isFinite(f)?f:0))*255);}
 private static int duration(){return Math.max(500,Math.min(5000,cfg.duration));}
 public static void reload(){
  library.clear();
  try {
   Files.createDirectories(DIR); Files.createDirectories(CFG.getParent());
   if(Files.exists(CFG)){try(var r=Files.newBufferedReader(CFG)){Config c=GSON.fromJson(r,Config.class); if(c!=null)cfg=c;}}
   else Files.writeString(CFG,GSON.toJson(cfg));
  }catch(Exception e){System.err.println("[TRASkin] config: "+e);}
  try(var stream=Files.list(DIR)){
   stream.filter(p->Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)).forEach(p->{
    String n=p.getFileName().toString();
    if(!n.matches("[A-Za-z0-9_-]{1,64}\\.png"))return;
    try{
     if(Files.size(p)>65536)return;
     byte[] bytes=Files.readAllBytes(p);
     try(ImageInputStream in=ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))){
      Iterator<ImageReader> it=ImageIO.getImageReaders(in);
      if(!it.hasNext())return;
      ImageReader reader=it.next();
      try{reader.setInput(in);if(!reader.getFormatName().equalsIgnoreCase("png")||reader.getWidth(0)!=64||reader.getHeight(0)!=64)return; BufferedImage image=reader.read(0);if(image==null)return; library.put(n.substring(0,n.length()-4),bytes);}finally{reader.dispose();}
     }
    }catch(Exception e){System.err.println("[TRASkin] invalid skin "+n);}
   });
  }catch(IOException e){System.err.println("[TRASkin] library: "+e);}
 }
 private static Path savePath(MinecraftServer s){return s.getWorldPath(LevelResource.ROOT).resolve("traskin.properties");}
 public static void start(MinecraftServer s){
  assigned.clear();cooldown.clear();reload();Properties p=new Properties();
  try(var in=Files.newInputStream(savePath(s))){p.load(in);for(String k:p.stringPropertyNames())try{if(library.containsKey(p.getProperty(k)))assigned.put(UUID.fromString(k),p.getProperty(k));}catch(IllegalArgumentException ignored){}}
  catch(IOException ignored){}
 }
 private static void save(MinecraftServer s){
  Properties p=new Properties();assigned.forEach((id,name)->p.setProperty(id.toString(),name));
  try(var out=Files.newOutputStream(savePath(s))){p.store(out,"TRASkin");}catch(IOException e){System.err.println("[TRASkin] save: "+e);}
 }
 private static SkinPacket packet(UUID id,String name,int ms){
  byte[] png=name==null?new byte[0]:library.getOrDefault(name,new byte[0]);
  String model=name==null?"keep":name.endsWith("_slim")?"slim":name.endsWith("_wide")?"wide":"keep";
  int dir="down".equals(cfg.direction)?1:"center".equals(cfg.direction)?2:0;
  return new SkinPacket(id,png,model,ms,channel(cfg.glow),channel(cfg.electric),channel(cfg.gold),dir);
 }
 public static void join(ServerPlayer player){assigned.forEach((id,name)->sender.accept(player,packet(id,name,0)));}
 private static int apply(CommandSourceStack src,Collection<ServerPlayer> targets,String skin,boolean reset){
  int changed=0;long now=System.currentTimeMillis();
  for(ServerPlayer p:targets){
   UUID id=p.getUUID(); String n=reset?null:skin==null?p.getGameProfile().getName():skin;
   if(!reset&&!library.containsKey(n)){src.sendFailure(Component.literal("Missing skin: "+n));continue;}
   if(now<cooldown.getOrDefault(id,0L)){src.sendFailure(Component.literal("Transformation already active: "+p.getGameProfile().getName()));continue;}
   if(reset&&!assigned.containsKey(id))continue;
   if(!reset&&Objects.equals(assigned.get(id),n))continue;
   if(reset)assigned.remove(id);else assigned.put(id,n);
   cooldown.put(id,now+duration());
   SkinPacket data=packet(id,n,duration());
   for(ServerPlayer viewer:src.getServer().getPlayerList().getPlayers())sender.accept(viewer,data);
   if(cfg.soundEnabled)p.level().playSound(null,p.getX(),p.getY(),p.getZ(),net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE,net.minecraft.sounds.SoundSource.PLAYERS,.42f,1.35f);
   changed++;
  }
  save(src.getServer()); final int count=changed;src.sendSuccess(()->Component.literal("TRASkin: "+count+" player(s)"),true);return changed;
 }
 private static final SimpleCommandExceptionType USAGE=new SimpleCommandExceptionType(Component.literal("Usage: /traskin <skin> [player|selector] or /traskin <player|selector> <skin>"));
 private static final SimpleCommandExceptionType PLAYER_REQUIRED=new SimpleCommandExceptionType(Component.literal("TRASkin: specify a player or selector when executing from console."));
 private static List<ServerPlayer> self(CommandSourceStack src)throws CommandSyntaxException{
  if(!(src.getEntity() instanceof ServerPlayer player))throw PLAYER_REQUIRED.create();
  return List.of(player);
 }
 private static String token(StringReader r)throws CommandSyntaxException{
  String name=r.readUnquotedString();
  if(name.isEmpty()||!name.matches("[A-Za-z0-9_-]{1,64}"))throw USAGE.createWithContext(r);
  return name;
 }
 private static EntitySelector selector(StringReader r)throws CommandSyntaxException{
  return EntityArgument.players().parse(r);
 }
 private static void end(StringReader r)throws CommandSyntaxException{
  r.skipWhitespace();if(r.canRead())throw USAGE.createWithContext(r);
 }
 /** A single greedy Brigadier node avoids ambiguous sibling argument branches.
  * Both orders retain the native selector grammar, including bracket options.
  */
 private static int executeArguments(CommandSourceStack src,String raw)throws CommandSyntaxException{
  StringReader r=new StringReader(raw);r.skipWhitespace();int start=r.getCursor();
  if(!r.canRead())throw USAGE.createWithContext(r);
  if(r.peek()=='@'){
   EntitySelector targets=selector(r);r.skipWhitespace();
   String skin=r.canRead()?token(r):null;end(r);
   return apply(src,targets.findPlayers(src),skin,false);
  }
  String first=token(r);r.skipWhitespace();
  if(!r.canRead()){
   if(library.containsKey(first))return apply(src,self(src),first,false);
   // Preserve the legacy /traskin <player> if no skin has this name.
   r.setCursor(start);EntitySelector targets=selector(r);end(r);
   return apply(src,targets.findPlayers(src),null,false);
  }
  int second=r.getCursor();
  if(library.containsKey(first)){
   // Prefer skin-first for collisions, but permit legacy order if the
   // second token is a skin and cannot identify any online player.
   try{
    EntitySelector targets=selector(r);end(r);
    List<ServerPlayer> players=targets.findPlayers(src);
    if(!players.isEmpty())return apply(src,players,first,false);
   }catch(CommandSyntaxException ex){
    r.setCursor(second);
    if(r.peek()=='@')throw ex;
   }
   r.setCursor(second);String other=token(r);end(r);
   if(library.containsKey(other)){
    r.setCursor(start);EntitySelector targets=selector(r);
    return apply(src,targets.findPlayers(src),other,false);
   }
   src.sendFailure(Component.literal("TRASkin: no matching player: "+other));return 0;
  }
  r.setCursor(start);EntitySelector targets=selector(r);r.skipWhitespace();
  String skin=token(r);end(r);
  return apply(src,targets.findPlayers(src),skin,false);
 }
 private static CompletableFuture<Suggestions> targetSuggestions(CommandContext<CommandSourceStack> c,SuggestionsBuilder b){
  return EntityArgument.players().listSuggestions(c,b);
 }
 private static CompletableFuture<Suggestions> skinSuggestions(SuggestionsBuilder b){
  return SharedSuggestionProvider.suggest(library.keySet(),b);
 }
 private static CompletableFuture<Suggestions> combined(CommandContext<CommandSourceStack> c,SuggestionsBuilder b){
  var skins=skinSuggestions(b.createOffset(b.getStart()));
  var players=targetSuggestions(c,b.createOffset(b.getStart()));
  return skins.thenCombine(players,(a,z)->Suggestions.merge(b.getInput(),List.of(a,z)));
 }
 private static CompletableFuture<Suggestions> suggestions(CommandContext<CommandSourceStack> c,SuggestionsBuilder b){
  StringReader r=new StringReader(b.getRemaining());r.skipWhitespace();
  int start=r.getCursor();
  if(!r.canRead())return combined(c,b.createOffset(b.getStart()+start));
  boolean selectorFirst=r.peek()=='@';String first="";
  try{if(selectorFirst)selector(r);else first=token(r);}
  catch(CommandSyntaxException ex){return selectorFirst?targetSuggestions(c,b):combined(c,b);}
  if(!r.canRead())return selectorFirst?targetSuggestions(c,b):combined(c,b);
  if(!Character.isWhitespace(r.peek()))return selectorFirst?targetSuggestions(c,b):combined(c,b);
  r.skipWhitespace();
  SuggestionsBuilder second=b.createOffset(b.getStart()+r.getCursor());
  if(selectorFirst)return skinSuggestions(second);
  if(library.containsKey(first))return combined(c,second);
  return skinSuggestions(second);
 }
 public static void commands(CommandDispatcher<CommandSourceStack> d){
  d.register(Commands.literal("traskin").requires(s->s.hasPermission(2))
   .then(Commands.literal("reload").executes(c->{reload();c.getSource().sendSuccess(()->Component.literal("TRASkin: "+library.size()+" skins"),false);return 1;}))
   .then(Commands.literal("list").executes(c->{c.getSource().sendSuccess(()->Component.literal(String.join(", ",library.keySet())),false);return library.size();}))
   .then(Commands.literal("reset")
    .executes(c->apply(c.getSource(),self(c.getSource()),null,true))
    .then(Commands.argument("targets",EntityArgument.players()).executes(c->apply(c.getSource(),EntityArgument.getPlayers(c,"targets"),null,true))))
   .then(Commands.argument("arguments",StringArgumentType.greedyString()).suggests(SkinServer::suggestions)
    .executes(c->executeArguments(c.getSource(),StringArgumentType.getString(c,"arguments")))));
 }
}
