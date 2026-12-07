package dev.traskin.technology;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.screenhandler.v1.ScreenHandlerRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
public final class TechPlatform implements ModInitializer{
 static Block SCAN,EQUIP;static BlockEntityType<ScannerEntity> ENTITY;static MenuType<ReportMenu> REPORT;
 static ResourceLocation id(String s){return new ResourceLocation("traskin_technology",s);}
 static Block equipment(){return EQUIP;}static BlockEntityType<ScannerEntity> entityType(){return ENTITY;}static MenuType<ReportMenu> reportType(){return REPORT;}
 static BlockBehaviour.Properties props(){return BlockBehaviour.Properties.of().strength(3f).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.BLOCK).lightLevel(s->3);}
 public void onInitialize(){
  SCAN=Registry.register(BuiltInRegistries.BLOCK,id("digital_scanner"),new ScannerBlock(props()));
  EQUIP=Registry.register(BuiltInRegistries.BLOCK,id("equipment_scanner"),new ScannerBlock(props()));
  Registry.register(BuiltInRegistries.ITEM,id("digital_scanner"),new BlockItem(SCAN,new Item.Properties()));Registry.register(BuiltInRegistries.ITEM,id("equipment_scanner"),new BlockItem(EQUIP,new Item.Properties()));
  ENTITY=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,id("station"),BlockEntityType.Builder.of(ScannerEntity::new,SCAN,EQUIP).build(null));
  REPORT=ScreenHandlerRegistry.registerSimple(id("report"),ReportMenu::new);
  ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(e->{e.accept(SCAN);e.accept(EQUIP);});
  CommandRegistrationCallback.EVENT.register((d,r,e)->TechCommands.register(d));
 }
 static boolean fits(ServerPlayer p,ItemStack s,EquipmentSlot slot){return LivingEntity.getEquipmentSlotForItem(s)==slot;}
 static boolean bound(ItemStack s){return EnchantmentHelper.hasBindingCurse(s);}
 static void vertex(VertexConsumer b,Matrix4f m,float x,float y,float z,int r,int g,int blue,int a){b.vertex(m,x,y,z).color(r,g,blue,a).endVertex();}
}
