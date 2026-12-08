package dev.traskin.technology;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.*;
import net.minecraft.commands.*;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
final class TechCommands{
 static void register(CommandDispatcher<CommandSourceStack> d){
  var root=Commands.literal("tratech");var config=Commands.literal("configure").requires(s->s.hasPermission(2));var pos=Commands.argument("pos",BlockPosArgument.blockPos());var sec=Commands.argument("seconds",IntegerArgumentType.integer(1,30));var first=Commands.argument("primary",StringArgumentType.word());var second=Commands.argument("secondary",StringArgumentType.word());var intensity=Commands.argument("intensity",IntegerArgumentType.integer(0,100));
  var red=Commands.argument("redstone",BoolArgumentType.bool()).executes(c->{var s=c.getSource();var bp=BlockPosArgument.getLoadedBlockPos(c,"pos");if(!(s.getLevel().getBlockEntity(bp) instanceof Station e)||e.active){s.sendFailure(Component.literal("Станция не найдена или занята"));return 0;}
   try{int a=color(StringArgumentType.getString(c,"primary")),b=color(StringArgumentType.getString(c,"secondary"));e.duration=IntegerArgumentType.getInteger(c,"seconds")*20;e.primary=a;e.secondary=b;e.intensity=IntegerArgumentType.getInteger(c,"intensity")*255/100;e.redstone=BoolArgumentType.getBool(c,"redstone");e.sync();s.sendSuccess(()->Component.literal("Настройки сохранены"),true);return 1;}catch(IllegalArgumentException ex){s.sendFailure(Component.literal("Цвет должен быть RRGGBB"));return 0;}});
  intensity.then(red);second.then(intensity);first.then(second);sec.then(first);pos.then(sec);config.then(pos);root.then(config);
  root.then(Commands.literal("release").then(Commands.argument("pos",BlockPosArgument.blockPos()).executes(c->{var s=c.getSource();var bp=BlockPosArgument.getLoadedBlockPos(c,"pos");ServerPlayer p=s.getPlayerOrException();
   if(!(s.getLevel().getBlockEntity(bp) instanceof Station e)||!e.equip()||e.active||p.distanceToSqr(bp.getX()+.5,bp.getY()+.5,bp.getZ()+.5)>64||!p.getUUID().equals(e.returnOwner)){s.sendFailure(Component.literal("Нет вашего сохранённого комплекта рядом"));return 0;}
   for(int i=4;i<8;i++)if(!e.items.get(i).isEmpty()){s.sendFailure(Component.literal("Сначала заберите снятые предметы"));return 0;}e.returnOwner=null;e.returnMask=0;e.returnPresent=0;e.reverse=false;e.sync();s.sendSuccess(()->Component.literal("Обмен завершён"),false);return 1;})));
  root.then(Commands.literal("status").requires(s->s.hasPermission(2)).then(Commands.argument("pos",BlockPosArgument.blockPos()).executes(c->{var src=c.getSource();var pos2=BlockPosArgument.getLoadedBlockPos(c,"pos");if(!(src.getLevel().getBlockEntity(pos2) instanceof Station e)){src.sendFailure(Component.literal("Станция не найдена"));return 0;}src.sendSuccess(()->Component.literal("TRASkin: "+TechPlatform.compatStatus()+" | RPM: "+TechPlatform.rpm(e)+" | Режим: "+(e.cosmeticMode?"косметический":"хранилище")+" | Create: "+e.kineticPower+" | сохранённый комплект: "+(e.returnMask!=0)),false);return 1;})));
  root.then(Commands.literal("mode").requires(s->s.hasPermission(2)).then(Commands.argument("pos",BlockPosArgument.blockPos()).then(Commands.argument("cosmetic",BoolArgumentType.bool()).executes(c->{var src=c.getSource();var pos2=BlockPosArgument.getLoadedBlockPos(c,"pos");boolean mode=BoolArgumentType.getBool(c,"cosmetic");if(!(src.getLevel().getBlockEntity(pos2) instanceof Station e)||!e.equip()||e.active||e.returnMask!=0||mode&&!TechPlatform.cosmeticAvailable()){src.sendFailure(Component.literal("Режим недоступен: проверьте станцию, сохранённый комплект и /tratech status"));return 0;}e.cosmeticMode=mode;e.sync();src.sendSuccess(()->Component.literal("Режим сохранён"),false);return 1;}))));
  d.register(root);
 }
 private static int color(String s){if(!s.matches("[0-9a-fA-F]{6}"))throw new IllegalArgumentException();return Integer.parseInt(s,16);}
}
