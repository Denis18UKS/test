package dev.traskin.technology;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.*;
/** Block model itself is static; no floating rings or planes. */
final class StationRenderer implements BlockEntityRenderer<ScannerEntity>{
 StationRenderer(BlockEntityRendererProvider.Context ctx){}
 @Override public void render(ScannerEntity e,float delta,PoseStack pose,MultiBufferSource buffers,int light,int overlay){}
}
