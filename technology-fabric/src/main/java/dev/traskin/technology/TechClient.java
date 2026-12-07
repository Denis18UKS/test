package dev.traskin.technology;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
public final class TechClient implements ClientModInitializer{
 public void onInitializeClient(){BlockEntityRenderers.register(TechPlatform.entityType(),StationRenderer::new);ScreenRegistry.register(TechPlatform.reportType(),ReportScreen::new);}
}
