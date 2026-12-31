package perekup;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public final class Net {
    public record State(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("perekup", "state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC =
            StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, State::tag, State::new);
        public Type<State> type() { return TYPE; }
    }
    public record Act(String action, int index, String text, int price) implements CustomPacketPayload {
        public static final Type<Act> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("perekup", "act"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Act> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Act::action, ByteBufCodecs.VAR_INT, Act::index,
            ByteBufCodecs.STRING_UTF8, Act::text, ByteBufCodecs.VAR_INT, Act::price, Act::new);
        public Type<Act> type() { return TYPE; }
    }
}
