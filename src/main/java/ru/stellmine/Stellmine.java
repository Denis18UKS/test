package ru.stellmine;
import com.google.gson.Gson;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.*;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.server.*;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;
import net.minecraft.nbt.NbtCompound;
import java.util.*;
import static net.minecraft.server.command.CommandManager.*;
public class Stellmine implements ModInitializer {
 public static final Gson GSON=new Gson();
 public static final Identifier SELECT=new Identifier("stellmine","select"), OPEN=new Identifier("stellmine","open");
 public static final Map<String,Item> ITEMS=new LinkedHashMap<>();
 public static final Map<String,Block> PANELS=new LinkedHashMap<>();
 public static final String[] ACTIONS={"start","stop","pause","resume","slow","fast","galaxy","system","planet","normal","empire","lobby","ai","dlc","save"};
 public static final String[] LABELS={"Старт","Завершение","Пауза","Продолжить","Замедление","Ускорение","Галактика","Система","Планета","Обычный вид","Государство","Лобби","ИИ","Дополнения","Сохранить"};
 public static class Party extends PersistentState {
  public String phase="LOBBY"; public int speed=1,bots=3,stars=400; public long days=0; public Map<String,Empire> players=new HashMap<>(); public Set<String> modules=new HashSet<>();
  public static Party read(NbtCompound n){try{return GSON.fromJson(n.getString("party"),Party.class);}catch(Exception e){return new Party();}}
  public NbtCompound writeNbt(NbtCompound n){n.putString("party",GSON.toJson(this));return n;}
 }
 public static Party state(MinecraftServer s){return s.getOverworld().getPersistentStateManager().getOrCreate(Party::read,Party::new,"stellmine_party");}
 public static int act(ServerCommandSource s,String a){Party p=state(s.getServer());if(Set.of("empire","lobby","ai","dlc","galaxy","system","planet","normal").contains(a)){if(s.getEntity() instanceof ServerPlayerEntity player){var b=net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();b.writeString(a);b.writeString(p.phase+" | День "+p.days+" | ИИ "+p.bots+" | Систем "+p.stars);ServerPlayNetworking.send(player,OPEN,b);}return 1;}if(!s.hasPermissionLevel(2)){s.sendError(Text.literal("Недостаточно прав"));return 0;}
 switch(a){case "start"->{if(!p.phase.equals("LOBBY"))return 0;p.phase="RUNNING";p.days=0;}case "stop"->p.phase="LOBBY";case "pause"->{if(!p.phase.equals("RUNNING"))return 0;p.phase="PAUSED";}case "resume"->{if(!p.phase.equals("PAUSED"))return 0;p.phase="RUNNING";}case "slow"->p.speed=Math.max(1,p.speed-1);case "fast"->p.speed=Math.min(5,p.speed+1);case "save"->{}default->{return 0;}}
 p.markDirty();s.sendFeedback(()->Text.literal("STELLMINE: "+p.phase+" | скорость "+p.speed),true);return 1;}
 public void onInitialize(){
  for(String a:ACTIONS){Item i=new Item(new Item.Settings().maxCount(1)){@Override public TypedActionResult<ItemStack> use(World w,PlayerEntity u,Hand h){if(!w.isClient&&u instanceof ServerPlayerEntity p)act(p.getCommandSource(),a);return TypedActionResult.success(u.getStackInHand(h),w.isClient);}};ITEMS.put(a,Registry.register(Registries.ITEM,new Identifier("stellmine",a),i));}
  for(String a:List.of("empire","lobby","ai","dlc","galaxy","start")){String id="panel_"+a;Block block=new Block(AbstractBlock.Settings.create().strength(2f)){@Override public ActionResult onUse(BlockState st,World w,BlockPos pos,PlayerEntity u,Hand hand,BlockHitResult hit){if(!w.isClient&&u instanceof ServerPlayerEntity p)act(p.getCommandSource(),a);return ActionResult.success(w.isClient);}};PANELS.put(a,Registry.register(Registries.BLOCK,new Identifier("stellmine",id),block));ITEMS.put(id,Registry.register(Registries.ITEM,new Identifier("stellmine",id),new BlockItem(block,new Item.Settings())));}
  Registry.register(Registries.ITEM_GROUP,new Identifier("stellmine","main"),FabricItemGroup.builder().displayName(Text.literal("STELLMINE")).icon(()->new ItemStack(ITEMS.get("galaxy"))).entries((ctx,e)->ITEMS.values().forEach(e::add)).build());
  CommandRegistrationCallback.EVENT.register((d,r,e)->{var root=literal("stellmine");root.then(literal("help").executes(c->{c.getSource().sendFeedback(()->Text.literal("STELLMINE: "+String.join(", ",ACTIONS)+", view, bots, stars, module"),false);return 1;}));for(String a:ACTIONS)root.then(literal(a).executes(c->act(c.getSource(),a)));root.then(literal("view").then(argument("type",StringArgumentType.word()).suggests((c,b)->net.minecraft.command.CommandSource.suggestMatching(List.of("galaxy","system","planet","normal"),b)).executes(c->{String v=StringArgumentType.getString(c,"type");return List.of("galaxy","system","planet","normal").contains(v)?act(c.getSource(),v):0;})));root.then(literal("bots").requires(s->s.hasPermissionLevel(2)).then(argument("count",IntegerArgumentType.integer(0,32)).executes(c->{Party p=state(c.getSource().getServer());if(!p.phase.equals("LOBBY"))return 0;p.bots=IntegerArgumentType.getInteger(c,"count");p.markDirty();return 1;})));root.then(literal("stars").requires(s->s.hasPermissionLevel(2)).then(argument("count",IntegerArgumentType.integer(50,2000)).executes(c->{Party p=state(c.getSource().getServer());if(!p.phase.equals("LOBBY"))return 0;p.stars=IntegerArgumentType.getInteger(c,"count");p.markDirty();return 1;})));root.then(literal("module").requires(s->s.hasPermissionLevel(2)).then(argument("id",StringArgumentType.word()).executes(c->{Party p=state(c.getSource().getServer());if(!p.phase.equals("LOBBY"))return 0;String id=StringArgumentType.getString(c,"id");if(!p.modules.add(id))p.modules.remove(id);p.markDirty();return 1;})));d.register(root);});
  ServerPlayNetworking.registerGlobalReceiver(SELECT,(s,p,h,b,r)->{String json=b.readString(8192);s.execute(()->{try{Empire emp=GSON.fromJson(json,Empire.class);Party party=state(s);if(emp==null||!emp.valid()||!party.phase.equals("LOBBY")){p.sendMessage(Text.literal("Государство недоступно или не прошло проверку"),false);return;}party.players.put(p.getUuidAsString(),emp);party.markDirty();p.sendMessage(Text.literal("Выбрано государство: "+emp.name),false);}catch(Exception ex){p.sendMessage(Text.literal("Некорректные данные государства"),false);}});});
  ServerTickEvents.END_SERVER_TICK.register(s->{if(s.getTicks()%20==0){Party p=state(s);if(p.phase.equals("RUNNING")){p.days+=p.speed;p.markDirty();}}});
 }
}
