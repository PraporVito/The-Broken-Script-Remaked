package com.praporvito.thebrokenscriptremaked.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.nio.charset.StandardCharsets;

/**
 * Page texture stored on a lore page item (textures/books/<page>.png).
 */
public record LorePageContent(String page) {
    public static final LorePageContent EMPTY = new LorePageContent(LorePages.BASIC);

    public static final Codec<LorePageContent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("page", LorePages.BASIC).forGetter(LorePageContent::page)
    ).apply(instance, LorePageContent::new));

    public static final StreamCodec<ByteBuf, LorePageContent> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public void encode(ByteBuf buf, LorePageContent value) {
            byte[] bytes = value.page().getBytes(StandardCharsets.UTF_8);
            if (bytes.length > 1024) bytes = java.util.Arrays.copyOf(bytes, 1024);
            buf.writeInt(bytes.length);
            buf.writeBytes(bytes);
        }

        @Override
        public LorePageContent decode(ByteBuf buf) {
            int length = Math.max(0, Math.min(buf.readInt(), 1024));
            byte[] bytes = new byte[length];
            buf.readBytes(bytes);
            return new LorePageContent(new String(bytes, StandardCharsets.UTF_8));
        }
    };

    public LorePageContent {
        page = page == null || page.isBlank() ? LorePages.BASIC : page;
    }
}
