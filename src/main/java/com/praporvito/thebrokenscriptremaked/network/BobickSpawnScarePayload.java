package com.praporvito.thebrokenscriptremaked.network; // Проверь свой путь к пакету network

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.client.EntityScareHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BobickSpawnScarePayload() implements CustomPacketPayload {
    public static final Type<BobickSpawnScarePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "bobick_spawn_scare"));

    public static final StreamCodec<FriendlyByteBuf, BobickSpawnScarePayload> CODEC = StreamCodec.unit(new BobickSpawnScarePayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    // Этот метод выполнится НА КЛИЕНТЕ, когда пакет прилетит с сервера
    public static void handle(final BobickSpawnScarePayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            EntityScareHandler.triggerScare();
        });
    }
}
