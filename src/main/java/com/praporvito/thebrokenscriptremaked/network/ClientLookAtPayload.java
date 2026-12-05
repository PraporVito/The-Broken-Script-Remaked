package com.praporvito.thebrokenscriptremaked.network;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.ITbsLookable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ClientLookAtPayload(int entityId, boolean isDirectLook) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ClientLookAtPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "client_look_at"));

    public static final StreamCodec<FriendlyByteBuf, ClientLookAtPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ClientLookAtPayload::entityId,
            ByteBufCodecs.BOOL, ClientLookAtPayload::isDirectLook,
            ClientLookAtPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ClientLookAtPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player != null && player.level() != null) {
                Entity entity = player.level().getEntity(payload.entityId());
                if (entity instanceof ITbsLookable lookable) {
                    lookable.onPlayerLookedAt(player, payload.isDirectLook());
                }
            }
        });
    }
}