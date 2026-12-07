package dev.traskin.technology;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
final class TechClient{
 static void init(IEventBus bus){bus.addListener((net.neoforged.neoforge.client.event.RegisterShadersEvent e)->{try{e.registerShader(new net.minecraft.client.renderer.ShaderInstance(e.getResourceProvider(),net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("traskin_technology","surface"),com.mojang.blaze3d.vertex.DefaultVertexFormat.NEW_ENTITY),s->SurfaceScan.shader=s);}catch(java.io.IOException ex){throw new RuntimeException(ex);}});bus.addListener((EntityRenderersEvent.RegisterRenderers e)->e.registerBlockEntityRenderer(TechPlatform.entityType(),StationRenderer::new));bus.addListener((RegisterMenuScreensEvent e)->{e.register(TechPlatform.reportType(),ReportScreen::new);e.register(TechPlatform.settingsType(),SettingsScreen::new);});}
}
