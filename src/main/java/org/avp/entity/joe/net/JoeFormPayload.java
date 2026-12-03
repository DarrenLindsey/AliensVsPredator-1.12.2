package org.avp.entity.joe.net;

import java.util.UUID;

import org.avp.AliensVsPredator;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server -> client: this player is (or is no longer) wearing a Working Joe's body, so draw them as one. */
public record JoeFormPayload(UUID player, boolean joe) implements CustomPacketPayload
{
    public static final Type<JoeFormPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(AliensVsPredator.MOD_ID, "joe_form"));
    public static final StreamCodec<ByteBuf, JoeFormPayload> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, JoeFormPayload::player,
            ByteBufCodecs.BOOL, JoeFormPayload::joe, JoeFormPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type()
    {
        return TYPE;
    }
}
