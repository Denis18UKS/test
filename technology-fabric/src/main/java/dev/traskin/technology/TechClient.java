package dev.traskin.technology;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
public final class TechClient implements ClientModInitializer{
 public void onInitializeClient(){net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback.EVENT.register(c->c.register(new net.minecraft.resources.ResourceLocation("traskin_technology","surface"),com.mojang.blaze3d.vertex.DefaultVertexFormat.NEW_ENTITY,s->SurfaceScan.shader=s));BlockEntityRenderers.register(TechPlatform.entityType(),StationRenderer::new);ScreenRegistry.register(TechPlatform.reportType(),ReportScreen::new);ScreenRegistry.register(TechPlatform.settingsType(),SettingsScreen::new);}
}
