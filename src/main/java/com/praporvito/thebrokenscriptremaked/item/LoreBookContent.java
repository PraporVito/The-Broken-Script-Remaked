package com.praporvito.thebrokenscriptremaked.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * Data stored on a lore book item: title, author and page texture names.
 * Page names refer to textures/books/<page>.png (without extension).
 */
public record LoreBookContent(String title, String author, List<String> pages) {
    public static final LoreBookContent EMPTY = new LoreBookContent("", "", List.of(LorePages.BASIC));

    public static final Codec<LoreBookContent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("title", "").forGetter(LoreBookContent::title),
            Codec.STRING.optionalFieldOf("author", "").forGetter(LoreBookContent::author),
            Codec.STRING.listOf().optionalFieldOf("pages", List.of()).forGetter(LoreBookContent::pages)
    ).apply(instance, LoreBookContent::new));

    public static final StreamCodec<ByteBuf, LoreBookContent> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public void encode(ByteBuf buf, LoreBookContent value) {
            writeString(buf, value.title(), 256);
            writeString(buf, value.author(), 256);
            buf.writeInt(value.pages().size());
            for (String page : value.pages()) {
                writeString(buf, page, 256);
            }
        }

        @Override
        public LoreBookContent decode(ByteBuf buf) {
            String title = readString(buf, 256);
            String author = readString(buf, 256);
            int count = Math.max(0, Math.min(buf.readInt(), 512));
            List<String> pages = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                pages.add(readString(buf, 256));
            }
            return new LoreBookContent(title, author, pages);
        }
    };

    public LoreBookContent {
        title = title == null ? "" : title;
        author = author == null ? "" : author;
        pages = pages == null ? List.of() : List.copyOf(pages);
    }

    private static void writeString(ByteBuf buf, String value, int maxLength) {
        String safe = value == null ? "" : value;
        if (safe.length() > maxLength) safe = safe.substring(0, maxLength);
        byte[] bytes = safe.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if (bytes.length > maxLength * 4) bytes = java.util.Arrays.copyOf(bytes, maxLength * 4);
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
        return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
    }
}
