package dev.traskin.effects;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;
@Mod(value="traskin_effects",dist=Dist.CLIENT)
public final class EffectsMod {
 private final KeyMapping key=new KeyMapping("key.traskin_effects.open",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_F8,"key.categories.traskin_effects");
 public EffectsMod(IEventBus bus){
  Bridge.init();
  bus.addListener((RegisterShadersEvent e)->{try{e.registerShader(new ShaderInstance(e.getResourceProvider(),ResourceLocation.fromNamespaceAndPath("traskin_effects","effects"),DefaultVertexFormat.NEW_ENTITY),s->Bridge.shader=s);}catch(java.io.IOException ex){throw new RuntimeException(ex);}});
  bus.addListener((RegisterKeyMappingsEvent e)->e.register(key));
  NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e)->{var mc=Minecraft.getInstance();while(key.consumeClick())if(mc.screen==null&&mc.player!=null)mc.setScreen(new EffectScreen());});
 }
}
