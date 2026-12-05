package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID, value = Dist.CLIENT)
public class WindowIconHandler {

    @SubscribeEvent
    public static void onClientLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        try {
            long handle = Minecraft.getInstance().getWindow().getWindow();
            ResourceLocation iconLoc = ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "textures/gui/icon.png");

            try (InputStream stream = Minecraft.getInstance().getResourceManager()
                    .getResource(iconLoc).orElseThrow().open()) {
                byte[] bytes = stream.readAllBytes();

                try (MemoryStack stack = MemoryStack.stackPush()) {
                    IntBuffer w = stack.mallocInt(1);
                    IntBuffer h = stack.mallocInt(1);
                    IntBuffer channels = stack.mallocInt(1);

                    ByteBuffer icon = STBImage.stbi_load_from_memory(ByteBuffer.wrap(bytes), w, h, channels, 4);

                    if (icon != null) {
                        try (GLFWImage.Buffer icons = GLFWImage.malloc(1)) {
                            GLFWImage iconImage = icons.get(0);
                            iconImage.set(w.get(0), h.get(0), icon);
                            GLFW.glfwSetWindowIcon(handle, icons);
                        } finally {
                            STBImage.stbi_image_free(icon);
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[TBS] Не удалось установить иконку окна: " + e.getMessage());
        }
    }
}