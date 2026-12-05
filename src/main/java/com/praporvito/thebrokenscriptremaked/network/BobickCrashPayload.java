package com.praporvito.thebrokenscriptremaked.network;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.client.CrashUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BobickCrashPayload(
        String title,
        String message,
        String iconResource,
        String soundResource,
        int windowCount,
        boolean randomPos,
        int delayMs,
        boolean keepOpen,
        boolean shouldCrash
) implements CustomPacketPayload {

    public static final Type<BobickCrashPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "bobick_crash")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, BobickCrashPayload> STREAM_CODEC =
            CustomPacketPayload.codec(
                    (payload, buf) -> {
                        buf.writeUtf(payload.title(), 128);
                        buf.writeUtf(payload.message(), 1024);
                        buf.writeUtf(payload.iconResource(), 256);
                        buf.writeUtf(payload.soundResource(), 256);
                        buf.writeInt(payload.windowCount());
                        buf.writeBoolean(payload.randomPos());
                        buf.writeInt(payload.delayMs());
                        buf.writeBoolean(payload.keepOpen());
                        buf.writeBoolean(payload.shouldCrash());
                    },
                    buf -> new BobickCrashPayload(
                            buf.readUtf(128),
                            buf.readUtf(1024),
                            buf.readUtf(256),
                            buf.readUtf(256),
                            buf.readInt(),
                            buf.readBoolean(),
                            buf.readInt(),
                            buf.readBoolean(),
                            buf.readBoolean()
                    )
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(BobickCrashPayload payload, IPayloadContext context) {
        CrashUtil.execute(
                payload.title(),
                payload.message(),
                payload.iconResource(),
                payload.soundResource(),
                payload.windowCount(),
                payload.randomPos(),
                payload.delayMs(),
                payload.keepOpen(),
                payload.shouldCrash()
        );
    }
}