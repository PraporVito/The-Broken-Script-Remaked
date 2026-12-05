package com.praporvito.thebrokenscriptremaked.network;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.client.MikhailClientController;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Сообщает клиенту id corrupted Михаила. Пока сущность находится в состоянии
 * атаки (intro/angry/chase), клиент блокирует движение и держит камеру на ней.
 */
public record MikhailIntroPayload(int entityId) implements CustomPacketPayload {
    public static final Type<MikhailIntroPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "mikhail_intro")
    );

    public static final StreamCodec<FriendlyByteBuf, MikhailIntroPayload> CODEC = CustomPacketPayload.codec(
            (payload, buf) -> buf.writeVarInt(payload.entityId()),
            buf -> new MikhailIntroPayload(buf.readVarInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(MikhailIntroPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> MikhailClientController.start(payload.entityId()));
    }
}
