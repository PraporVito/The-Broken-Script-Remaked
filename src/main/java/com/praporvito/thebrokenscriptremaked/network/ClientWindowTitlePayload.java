package com.praporvito.thebrokenscriptremaked.network;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.lwjgl.glfw.GLFW;

public record ClientWindowTitlePayload(String title) implements CustomPacketPayload {

    private static String cachedOriginalTitle = null;

    public static final Type<ClientWindowTitlePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "client_window_title")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, ClientWindowTitlePayload> STREAM_CODEC =
            CustomPacketPayload.codec(
                    (payload, buf) -> buf.writeUtf(payload.title(), 256),
                    buf -> new ClientWindowTitlePayload(buf.readUtf(256))
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(ClientWindowTitlePayload payload, IPayloadContext context) {
        Minecraft.getInstance().execute(() -> {
            try {
                long window = Minecraft.getInstance().getWindow().getWindow();
                if (cachedOriginalTitle == null) {
                    // В 1.21.1 у Window нет публичного getTitle(),
                    // поэтому используем стандартный заголовок NeoForge
                    cachedOriginalTitle = "Minecraft NeoForge* 1.21.1";
                }
                String t = payload.title().isEmpty()
                        ? (cachedOriginalTitle != null ? cachedOriginalTitle : "Minecraft NeoForge* 1.21.1")
                        : payload.title();
                GLFW.glfwSetWindowTitle(window, t);
            } catch (Throwable ignored) {}
        });
    }
}