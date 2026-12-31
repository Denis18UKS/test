package ru.stellmine.client;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(TitleScreen.class)
public class TitleMixin{
 @Inject(method="init",at=@At("TAIL")) private void stellmine$menu(CallbackInfo ci){MinecraftClient c=MinecraftClient.getInstance();c.send(()->{if(c.currentScreen instanceof TitleScreen)c.setScreen(new Client.Menu());});}
}
