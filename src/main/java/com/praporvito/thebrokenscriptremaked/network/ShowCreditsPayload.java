package com.praporvito.thebrokenscriptremaked.network;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.client.EndCreditsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ShowCreditsPayload() implements CustomPacketPayload {

    public static final Type<ShowCreditsPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "show_credits")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, ShowCreditsPayload> STREAM_CODEC =
            CustomPacketPayload.codec(
                    (payload, buf) -> {}, // Пакет пустой
                    buf -> new ShowCreditsPayload()
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(ShowCreditsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft.getInstance().setScreen(new EndCreditsScreen());
        });
    }
}