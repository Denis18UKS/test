package dev.traskin;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
public record Payload(SkinPacket data) implements CustomPacketPayload {
 public static final Type<Payload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("traskin","skin"));
 public static final StreamCodec<RegistryFriendlyByteBuf,Payload> CODEC=new StreamCodec<>(){
  public Payload decode(RegistryFriendlyByteBuf b){return new Payload(SkinPacket.read(b));}
  public void encode(RegistryFriendlyByteBuf b,Payload p){p.data.write(b);}
 };
 public Type<Payload> type(){return TYPE;}
}
