package dev.traskin.importer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import java.nio.file.*;
public final class ImporterMod implements ModInitializer {
 @Override public void onInitialize(){
  CommandRegistrationCallback.EVENT.register((d,r,e)->d.register(Commands.literal("traskinimport").requires(s->s.hasPermission(2)).executes(c->{
   var src=c.getSource();
   try{
    var loader=FabricLoader.getInstance();var mod=loader.getModContainer("traskin").orElseThrow();
    var paths=mod.getOrigin().getPaths();if(paths.size()!=1)throw new IllegalStateException("Нужен обычный JAR TRASkin");
    Path original=paths.get(0);Path root=loader.getGameDir();
    Path output=root.resolve("traskin-export").resolve("TRASkin-1.0.9-Embedded-Fabric.jar");
    var result=SkinPacker.pack(original,root.resolve("traskins"),output);
    src.sendSuccess(()->Component.literal("Встроено скинов: "+result.count()+". Файл: "+output.toAbsolutePath()+". Остановите игру/сервер, замените TRASkin и удалите импортёр. Исходная папка сохранена."),false);return result.count();
   }catch(Exception ex){src.sendFailure(Component.literal("Импорт отменён: "+ex.getMessage()));return 0;}
  })));
 }
}
