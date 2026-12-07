package dev.traskin;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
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
 private static java.util.function.Supplier<Collection<String>> profileNames=List::of;
 private static java.util.function.BiFunction<String,ServerPlayer,String> profileSkin=(n,p)->null;
 private static java.util.function.BiFunction<String,ServerPlayer,int[]> profileEffect=(n,p)->null;
 public interface ProfileSender{void send(ServerPlayer viewer,SkinPacket data,int[] effect,long startAt);}
 private static ProfileSender profileSender;
 public static void installProfiles(java.util.function.Supplier<Collection<String>> names,java.util.function.BiFunction<String,ServerPlayer,String> skin,java.util.function.BiFunction<String,ServerPlayer,int[]> effect){profileNames=names;profileSkin=skin;profileEffect=effect;}
 public static void profileTransport(ProfileSender s){profileSender=s;}
 public static List<String> skinNames(){return List.copyOf(library.keySet());}
 public static byte[] skinBytes(String name){byte[] b=library.get(name);return b==null?null:b.clone();}
 private static boolean isProfile(String name){return name!=null&&!library.containsKey(name)&&profileNames.get().contains(name);}
 private static final String EMBEDDED="/assets/traskin/traskins/";
 private static boolean validSkin(byte[] bytes)throws IOException{
  if(bytes.length>65536)return false;
  try(ImageInputStream in=ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))){
   if(in==null)return false;Iterator<ImageReader> it=ImageIO.getImageReaders(in);if(!it.hasNext())return false;
   ImageReader reader=it.next();try{reader.setInput(in);return reader.getFormatName().equalsIgnoreCase("png")&&reader.getWidth(0)==64&&reader.getHeight(0)==64&&reader.read(0)!=null;}finally{reader.dispose();}
  }
 }
 private static boolean loadEmbedded(){
  try(InputStream index=SkinServer.class.getResourceAsStream(EMBEDDED+"index.txt")){
   if(index==null)return false;
   byte[] list=index.readNBytes(262145);if(list.length>262144)throw new IOException("Embedded index too large");
   for(String n:new String(list,java.nio.charset.StandardCharsets.UTF_8).split("\\R")){
    if(!n.matches("[A-Za-z0-9_-]{1,64}"))continue;
    try(InputStream in=SkinServer.class.getResourceAsStream(EMBEDDED+n+".png")){
     if(in==null)continue;byte[] image=in.readNBytes(65537);if(validSkin(image))library.put(n,image);
    }catch(Exception e){System.err.println("[TRASkin] Invalid embedded skin "+n);}
   }
   return true;
  }catch(IOException e){System.err.println("[TRASkin] embedded library: "+e);return true;}
 }
 private static Config cfg=new Config();
 public static class Config { public int duration=1500; public float glow=.8f,electric=.85f,gold=.6f; public String direction="up"; public boolean soundEnabled=true; }
 public static void transport(BiConsumer<ServerPlayer,SkinPacket> s){ sender=s; }
 private static int channel(float f){return Math.round(Math.max(0,Math.min(1,Float.isFinite(f)?f:0))*255);}
 private static int duration(){return Math.max(500,Math.min(5000,cfg.duration));}
 public static void reload(){
  library.clear();
  try {
   Files.createDirectories(CFG.getParent());
   if(Files.exists(CFG)){try(var r=Files.newBufferedReader(CFG)){Config c=GSON.fromJson(r,Config.class); if(c!=null)cfg=c;}}
   else Files.writeString(CFG,GSON.toJson(cfg));
  }catch(Exception e){System.err.println("[TRASkin] config: "+e);}
  if(loadEmbedded())return;
  try{Files.createDirectories(DIR);}catch(IOException e){System.err.println("[TRASkin] library: "+e);return;}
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
  int changed=0;long now=System.currentTimeMillis();long startAt=now+350;boolean group=!reset&&isProfile(skin);
  for(ServerPlayer p:targets){
   UUID id=p.getUUID(); String n=reset?null:group?profileSkin.apply(skin,p):skin;
   if(group&&n==null)continue;
   if(!reset&&!library.containsKey(n)){src.sendFailure(Component.literal("Missing skin: "+n));continue;}
   if(now<cooldown.getOrDefault(id,0L)){src.sendFailure(Component.literal("Transformation already active: "+p.getGameProfile().getName()));continue;}
   if(reset&&!assigned.containsKey(id))continue;
   if(!reset&&Objects.equals(assigned.get(id),n))continue;
   if(reset)assigned.remove(id);else assigned.put(id,n);
   int[] effect=profileEffect.apply(group?skin:null,p);int ms=duration();
   if(effect!=null&&effect.length==8&&effect[6]>0)ms=Math.max(500,Math.min(5000,effect[6]));
   cooldown.put(id,(effect==null?now:startAt)+ms);
   SkinPacket data=packet(id,n,ms);
   for(ServerPlayer viewer:src.getServer().getPlayerList().getPlayers()){
    if(effect!=null&&effect.length==8&&profileSender!=null)profileSender.send(viewer,data,effect,startAt);else sender.accept(viewer,data);
   }
   if(cfg.soundEnabled)p.level().playSound(null,p.getX(),p.getY(),p.getZ(),net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE,net.minecraft.sounds.SoundSource.PLAYERS,.42f,1.35f);
   changed++;
  }
  save(src.getServer()); final int count=changed;src.sendSuccess(()->Component.literal("TRASkin: "+count+" player(s)"),true);return changed;
 }
 private static final SimpleCommandExceptionType PLAYER_REQUIRED=new SimpleCommandExceptionType(Component.literal("TRASkin: specify a player or selector when executing from console."));
 private static final com.mojang.brigadier.exceptions.DynamicCommandExceptionType SKIN_NOT_FOUND=
  new com.mojang.brigadier.exceptions.DynamicCommandExceptionType(name->Component.literal("TRASkin: unknown skin: "+name));
 private static final Set<String> RESERVED=Set.of("reset","reload","list","profiles");
 private static List<ServerPlayer> self(CommandSourceStack src)throws CommandSyntaxException{
  if(!(src.getEntity() instanceof ServerPlayer player))throw PLAYER_REQUIRED.create();
  return List.of(player);
 }
 private static String requireSkin(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c)throws CommandSyntaxException{
  String name=StringArgumentType.getString(c,"skin");
  if((!library.containsKey(name)&&!isProfile(name))||RESERVED.contains(name))throw SKIN_NOT_FOUND.create(name);
  return name;
 }
 public static void commands(CommandDispatcher<CommandSourceStack> d){
  d.register(Commands.literal("traskin").requires(s->s.hasPermission(2))
   .then(Commands.literal("reload").executes(c->{reload();c.getSource().sendSuccess(()->Component.literal("TRASkin: "+library.size()+" skins"),false);return 1;}))
   .then(Commands.literal("list").executes(c->{c.getSource().sendSuccess(()->Component.literal(String.join(", ",library.keySet())),false);return library.size();}))
   .then(Commands.literal("reset")
    .executes(c->apply(c.getSource(),self(c.getSource()),null,true))
    .then(Commands.argument("targets",EntityArgument.players()).executes(c->apply(c.getSource(),EntityArgument.getPlayers(c,"targets"),null,true))))
   .then(Commands.argument("skin",StringArgumentType.word())
    .suggests((c,b)->SharedSuggestionProvider.suggest(java.util.stream.Stream.concat(library.keySet().stream(),profileNames.get().stream()).distinct().filter(n->!RESERVED.contains(n)),b))
    .executes(c->{String skin=requireSkin(c);return apply(c.getSource(),self(c.getSource()),skin,false);})
    .then(Commands.argument("targets",EntityArgument.players())
     .executes(c->{String skin=requireSkin(c);return apply(c.getSource(),EntityArgument.getPlayers(c,"targets"),skin,false);}))));
 }
}
