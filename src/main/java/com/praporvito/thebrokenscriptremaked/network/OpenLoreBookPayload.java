package com.praporvito.thebrokenscriptremaked.network;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.client.LoreBookScreen;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public record OpenLoreBookPayload(String title, String author, List<String> pages) implements CustomPacketPayload {
    public static final Type<OpenLoreBookPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "open_lore_book")
    );

    public static final StreamCodec<ByteBuf, OpenLoreBookPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public void encode(ByteBuf buf, OpenLoreBookPayload payload) {
            writeString(buf, payload.title(), 256);
            writeString(buf, payload.author(), 256);
            buf.writeInt(payload.pages().size());
            for (String page : payload.pages()) {
                writeString(buf, page, 256);
            }
        }

        @Override
        public OpenLoreBookPayload decode(ByteBuf buf) {
            String title = readString(buf, 256);
            String author = readString(buf, 256);
            int count = Math.max(0, Math.min(buf.readInt(), 512));
            List<String> pages = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                pages.add(readString(buf, 256));
            }
            return new OpenLoreBookPayload(title, author, pages);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenLoreBookPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> Minecraft.getInstance().setScreen(
                new LoreBookScreen(payload.title(), payload.author(), payload.pages())));
    }

    private static void writeString(ByteBuf buf, String value, int maxLength) {
        String safe = value == null ? "" : value;
        byte[] bytes = safe.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > maxLength * 4) bytes = Arrays.copyOf(bytes, maxLength * 4);
        buf.writeInt(bytes.length);
        buf.writeBytes(bytes);
    }

    private static String readString(ByteBuf buf, int maxLength) {
        int length = buf.readInt();
        if (length < 0 || length > maxLength * 4) {
            length = Math.max(0, Math.min(length, maxLength * 4));
        }
        byte[] bytes = new byte[length];
        buf.readBytes(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
