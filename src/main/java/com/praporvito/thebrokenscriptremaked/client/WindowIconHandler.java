package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID, value = Dist.CLIENT)
public class WindowIconHandler {
    private static final String[] ICON_FILES = {
            "textures/gui/icon_16x16.png",
            "textures/gui/icon_32x32.png",
            "textures/gui/icon_48x48.png",
            "textures/gui/icon_128x128.png",
            "textures/gui/icon_256x256.png"
    };

    @SubscribeEvent
    public static void onClientLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        Minecraft mc = Minecraft.getInstance();
        long handle = mc.getWindow().getWindow();
        List<ByteBuffer> decodedPixels = new ArrayList<>();

        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            IntBuffer channels = stack.mallocInt(1);

            List<GLFWImage> validImages = new ArrayList<>();
            GLFWImage.Buffer iconsBuffer = GLFWImage.malloc(ICON_FILES.length, stack);

            for (String path : ICON_FILES) {
                ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, path);
                Optional<Resource> res = mc.getResourceManager().getResource(loc);
                if (res.isEmpty()) continue;

                byte[] bytes;
                try (InputStream stream = res.get().open()) {
                    bytes = stream.readAllBytes();
                }

                ByteBuffer directBytes = MemoryUtil.memAlloc(bytes.length);
                try {
                    directBytes.put(bytes).flip();
                    ByteBuffer pixels = STBImage.stbi_load_from_memory(directBytes, w, h, channels, 4);
                    if (pixels != null) {
                        decodedPixels.add(pixels);
                        GLFWImage img = iconsBuffer.get(validImages.size());
                        img.set(w.get(0), h.get(0), pixels);
                        validImages.add(img);
                    }
                } finally {
                    MemoryUtil.memFree(directBytes);
                }
            }

            if (!validImages.isEmpty()) {
                iconsBuffer.limit(validImages.size());
                GLFW.glfwSetWindowIcon(handle, iconsBuffer);
            }
        } catch (Exception e) {
            System.err.println("[TBS] Не удалось установить иконку окна: " + e.getMessage());
        } finally {
            for (ByteBuffer pixels : decodedPixels) {
                STBImage.stbi_image_free(pixels);
            }
        }
    }
}
