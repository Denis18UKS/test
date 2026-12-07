package dev.traskin.effects;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;
public final class EffectsMod implements ClientModInitializer {
 public void onInitializeClient(){
  Bridge.init();ProfileClient.init();
  CoreShaderRegistrationCallback.EVENT.register(c->c.register(new ResourceLocation("traskin_effects","effects"),DefaultVertexFormat.NEW_ENTITY,s->Bridge.shader=s));
  KeyMapping key=KeyBindingHelper.registerKeyBinding(new KeyMapping("key.traskin_effects.open",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_F8,"key.categories.traskin_effects"));
  KeyMapping profiles=KeyBindingHelper.registerKeyBinding(new KeyMapping("key.traskin_effects.profiles",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_F9,"key.categories.traskin_effects"));
  ClientTickEvents.END_CLIENT_TICK.register(mc->{while(profiles.consumeClick())if(mc.screen==null&&mc.player!=null)Bridge.openProfiles.run();while(key.consumeClick())if(mc.screen==null&&mc.player!=null)mc.setScreen(new EffectScreen());});
 }
}
