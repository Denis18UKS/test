package dev.traskin.technology;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
@Mod("traskin_technology")
public final class TechPlatform{
 static final String MOD="traskin_technology";
 static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(Registries.BLOCK,MOD);
 static final DeferredRegister<Item> ITEMS=DeferredRegister.create(Registries.ITEM,MOD);
 static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,MOD);
 static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,MOD);
 static final java.util.function.Supplier<Block> SCAN=BLOCKS.register("digital_scanner",()->new ScannerBlock(props()));
 static final java.util.function.Supplier<Block> EQUIP=BLOCKS.register("equipment_scanner",()->new ScannerBlock(props()));
 static final java.util.function.Supplier<Item> SCAN_ITEM=ITEMS.register("digital_scanner",()->new BlockItem(SCAN.get(),new Item.Properties()));
 static final java.util.function.Supplier<Item> EQUIP_ITEM=ITEMS.register("equipment_scanner",()->new BlockItem(EQUIP.get(),new Item.Properties()));
 static final java.util.function.Supplier<BlockEntityType<ScannerEntity>> ENTITY=ENTITIES.register("station",()->BlockEntityType.Builder.of(ScannerEntity::new,SCAN.get(),EQUIP.get()).build(null));
 static final java.util.function.Supplier<MenuType<ReportMenu>> REPORT=MENUS.register("report",()->IMenuTypeExtension.create((id,inv,buf)->new ReportMenu(id,inv)));
 static final java.util.function.Supplier<MenuType<SettingsMenu>> SETTINGS=MENUS.register("settings",()->IMenuTypeExtension.create((id,inv,buf)->new SettingsMenu(id,inv)));
 static MenuType<SettingsMenu> settingsType(){return SETTINGS.get();}
 static String compatStatus(){return OptionalCompat.status();}
 static boolean cosmeticAvailable(){return OptionalCompat.cosmeticAvailable();}static boolean createAvailable(){return OptionalCompat.createAvailable();}
 static CosmeticSlots cosmetics(net.minecraft.world.entity.player.Player p,boolean client){return OptionalCompat.cosmetics(p,client);}
 static float rpm(Station s){return OptionalCompat.rpm(s);}
 static ItemStack visible(net.minecraft.world.entity.player.Player p,int slot,ItemStack normal){var c=cosmetics(p,false);if(c==null)return normal;ItemStack st=c.get(slot);return c.hidden(slot)?ItemStack.EMPTY:st==null||st.isEmpty()?normal:st;}
 static Block equipment(){return EQUIP.get();}static BlockEntityType<ScannerEntity> entityType(){return ENTITY.get();}static MenuType<ReportMenu> reportType(){return REPORT.get();}
 static BlockBehaviour.Properties props(){return BlockBehaviour.Properties.of().strength(3f).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.BLOCK).lightLevel(s->3);}
 public TechPlatform(IEventBus bus){
  BLOCKS.register(bus);ITEMS.register(bus);ENTITIES.register(bus);MENUS.register(bus);
  NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e)->TechCommands.register(e.getDispatcher()));
  bus.addListener((BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(CreativeModeTabs.REDSTONE_BLOCKS)){e.accept(SCAN_ITEM.get());e.accept(EQUIP_ITEM.get());}});
  if(FMLEnvironment.dist==Dist.CLIENT)TechClient.init(bus);
 }
 static boolean fits(ServerPlayer p,ItemStack s,EquipmentSlot slot){return p.getEquipmentSlotForItem(s)==slot;}
 static boolean bound(ItemStack s){return EnchantmentHelper.has(s,EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE);}
 static void vertex(VertexConsumer b,Matrix4f m,float x,float y,float z,int r,int g,int blue,int a){b.addVertex(m,x,y,z).setColor(r,g,blue,a);}
}
