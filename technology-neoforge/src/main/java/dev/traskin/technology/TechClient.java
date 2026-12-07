package dev.traskin.technology;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
final class TechClient{
 static void init(IEventBus bus){bus.addListener((EntityRenderersEvent.RegisterRenderers e)->e.registerBlockEntityRenderer(TechPlatform.entityType(),StationRenderer::new));bus.addListener((RegisterMenuScreensEvent e)->e.register(TechPlatform.reportType(),ReportScreen::new));}
}
