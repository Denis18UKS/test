package dev.traskin;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
public record SkinPacket(UUID player, byte[] png, String model, int duration, int glow, int electric, int gold, int direction) {
 public void write(FriendlyByteBuf b) { b.writeUUID(player); b.writeByteArray(png); b.writeUtf(model,8); b.writeVarInt(duration); b.writeByte(glow); b.writeByte(electric); b.writeByte(gold); b.writeByte(direction); }
 public static SkinPacket read(FriendlyByteBuf b) { return new SkinPacket(b.readUUID(),b.readByteArray(65536),b.readUtf(8),b.readVarInt(),b.readUnsignedByte(),b.readUnsignedByte(),b.readUnsignedByte(),b.readUnsignedByte()); }
}
