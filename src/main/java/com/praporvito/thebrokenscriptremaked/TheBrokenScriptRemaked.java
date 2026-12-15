package com.praporvito.thebrokenscriptremaked;

import com.mojang.blaze3d.platform.Window;
import com.praporvito.thebrokenscriptremaked.block.ModBlocks;
import com.praporvito.thebrokenscriptremaked.client.*;
import com.praporvito.thebrokenscriptremaked.entity.*;
import com.praporvito.thebrokenscriptremaked.item.LoreBookItem;
import com.praporvito.thebrokenscriptremaked.item.LorePageItem;
import com.praporvito.thebrokenscriptremaked.item.ModDataComponents;
import com.praporvito.thebrokenscriptremaked.network.*;
import com.praporvito.thebrokenscriptremaked.sound.ModSounds;
import com.praporvito.thebrokenscriptremaked.world.ModBiomeModifiers;
import com.praporvito.thebrokenscriptremaked.world.ModChunkGenerators;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item.Properties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Items;
import net.neoforged.neoforgespi.language.IModInfo;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.system.MemoryUtil;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

@Mod(TheBrokenScriptRemaked.MODID)
public class TheBrokenScriptRemaked {
   public static final String MODID = "thebrokenscriptremaked";

   // Поставь true, если захочешь запустить мод вместе с JEI / Sodium / Oculus для тестов
   public static final boolean ALLOW_OTHER_MODS = false;

   private static final Set<String> ALLOWED_MODS = Set.of(
           "minecraft", "neoforge", "geckolib", MODID, "fml", "mixinextras", "java", "forge"
   );

   public static final DeferredRegister<EntityType<?>> ENTITIES =
           DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
   public static final Items ITEMS = DeferredRegister.createItems(MODID);

   public static final DeferredItem<BlockItem> CORRUPTION_ITEM = ITEMS.register(
           "corruption", () -> new BlockItem(ModBlocks.CORRUPTION.get(), new Properties())
   );

   public static final DeferredItem<LoreBookItem> LORE_BOOK = ITEMS.register(
           "lore_book", () -> new LoreBookItem(new Properties().stacksTo(16))
   );

   public static final DeferredItem<LorePageItem> LORE_PAGE = ITEMS.register(
           "lore_page", () -> new LorePageItem(new Properties().stacksTo(16))
   );

   public static final DeferredHolder<EntityType<?>, EntityType<BobickEntity>> BOBICK = ENTITIES.register(
           "bobick", () -> Builder.of(BobickEntity::new, MobCategory.MONSTER).sized(0.6F, 2.5F).clientTrackingRange(32).build("bobick")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<DisruptEntity>> DISRUPT = ENTITIES.register(
           "disrupt", () -> Builder.of(DisruptEntity::new, MobCategory.MONSTER).sized(0.8F, 0.9F).clientTrackingRange(128).build("disrupt")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<DownloadEntity>> DOWNLOAD = ENTITIES.register(
           "download", () -> Builder.of(DownloadEntity::new, MobCategory.MONSTER).sized(1.2F, 4.5F).clientTrackingRange(64).build("download")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<CircuitEntity>> CIRCUIT = ENTITIES.register(
           "circuit", () -> Builder.of(CircuitEntity::new, MobCategory.MONSTER).sized(0.9F, 5.5F).clientTrackingRange(128).build("circuit")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<IntegrityBossEntity>> INTEGRITY_BOSS = ENTITIES.register(
           "integrity_boss", () -> Builder.of(IntegrityBossEntity::new, MobCategory.MONSTER).sized(1.8F, 9.0F).clientTrackingRange(64).build("integrity_boss")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<IntegrityMonsterEntity>> INTEGRITY_MONSTER = ENTITIES.register(
           "integrity_monster", () -> Builder.of(IntegrityMonsterEntity::new, MobCategory.MONSTER).sized(1.0F, 3.5F).clientTrackingRange(64).build("integrity_monster")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<TseOverhaulEntity>> TSE_OVERHAUL = ENTITIES.register(
           "tse_overhaul", () -> Builder.of(TseOverhaulEntity::new, MobCategory.MONSTER).sized(2.0F, 25.0F).clientTrackingRange(128).build("tse_overhaul")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<IntegrityWeakEntity>> INTEGRITY_WEAK = ENTITIES.register(
           "integrity_weak", () -> Builder.of(IntegrityWeakEntity::new, MobCategory.MONSTER).sized(1.0F, 3.5F).clientTrackingRange(64).build("integrity_weak")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<MikhailEntity>> MIKHAIL = ENTITIES.register(
           "mikhail", () -> Builder.of(MikhailEntity::new, MobCategory.CREATURE).sized(0.6F, 1.8F).clientTrackingRange(128).build("mikhail")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<MikhailDamagedEntity>> MIKHAIL_DAMAGED = ENTITIES.register(
           "mikhail_damaged", () -> Builder.of(MikhailDamagedEntity::new, MobCategory.CREATURE).sized(2.0F, 3.5F).clientTrackingRange(128).build("mikhail_damaged")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<MikhailCorruptedEntity>> MIKHAIL_CORRUPTED = ENTITIES.register(
           "mikhail_corrupted", () -> Builder.of(MikhailCorruptedEntity::new, MobCategory.CREATURE).sized(3.0F, 4.5F).clientTrackingRange(128).build("mikhail_corrupted")
   );
   public TheBrokenScriptRemaked(IEventBus modEventBus) {
      if (!ALLOW_OTHER_MODS) {
         checkForForbiddenMods();
      }
      patchNeoForgeEarlyWindow();

      ENTITIES.register(modEventBus);
      ModSounds.SOUNDS.register(modEventBus);
      ModParticles.PARTICLE_TYPES.register(modEventBus);
      ModBlocks.BLOCKS.register(modEventBus);
      ModDataComponents.DATA_COMPONENTS.register(modEventBus);
      ITEMS.register(modEventBus);
      ModChunkGenerators.register(modEventBus);
      ModBiomeModifiers.BIOME_MODIFIERS.register(modEventBus);

      modEventBus.addListener(this::registerAttributes);
      modEventBus.addListener(this::registerPackets);
      modEventBus.addListener(this::buildContents);
   }

   private static void patchNeoForgeEarlyWindow() {
      boolean configWasModified = false;
      try {
         Path configPath = Path.of("config", "fml.toml");
         if (Files.exists(configPath)) {
            String content = Files.readString(configPath);
            if (content.contains("earlyWindowControl = true")) {
               content = content.replace("earlyWindowControl = true", "earlyWindowControl = false");
               configWasModified = true;
            }
            if (!content.contains("earlyWindowProvider = \"none\"")) {
               content = content.replaceAll("earlyWindowProvider\\s*=\\s*\"[^\"]*\"", "earlyWindowProvider = \"none\"");
               if (!content.contains("earlyWindowProvider")) {
                  content += "\nearlyWindowProvider = \"none\"\n";
               }
               configWasModified = true;
            }
            if (configWasModified) {
               Files.writeString(configPath, content, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            }
         }
      } catch (Exception ignored) {
      }

      if (configWasModified) {
         System.err.println("""
                    
                    §c=========================================================
                    §c [The Broken Script] ТРЕБУЕТСЯ ПЕРЕЗАПУСК ИГРЫ!
                    §c=========================================================
                    §e Мод автоматически изменил файл config/fml.toml,
                    §e чтобы отключить красный экран загрузки NeoForge.
                    §a Пожалуйста, запустите игру ЗАНОВО.
                    §c=========================================================
                    """);
         throw new RuntimeException("Перезапустите игру для применения новых настроек загрузки.");
      }
   }

   private static void checkForForbiddenMods() {
      for (IModInfo mod : ModList.get().getMods()) {
         String modId = mod.getModId();
         if (!ALLOWED_MODS.contains(modId)) {
            System.err.println("=====================================================");
            System.err.println(" ОБНАРУЖЕН НЕДОПУСТИМЫЙ МОД: " + modId);
            System.err.println(" Этот мод (The Broken Script) можно запускать ТОЛЬКО с GeckoLib.");
            System.err.println("=====================================================");
            throw new RuntimeException(
                    "§4Обнаружен недопустимый мод: " + modId + " (" + mod.getDisplayName() + ").\n§cУдалите его для запуска The Broken Script Remaked."
            );
         }
      }
   }

   private void registerAttributes(EntityAttributeCreationEvent event) {
      event.put(BOBICK.get(), BobickEntity.createAttributes().build());
      event.put(INTEGRITY_BOSS.get(), IntegrityBossEntity.createAttributes().build());
      event.put(INTEGRITY_MONSTER.get(), IntegrityMonsterEntity.createAttributes().build());
      event.put(TSE_OVERHAUL.get(), TseOverhaulEntity.createAttributes().build());
      event.put(INTEGRITY_WEAK.get(), IntegrityWeakEntity.createAttributes().build());
      event.put(MIKHAIL.get(), MikhailEntity.createAttributes().build());
      event.put(MIKHAIL_DAMAGED.get(), MikhailDamagedEntity.createAttributes().build());
      event.put(MIKHAIL_CORRUPTED.get(), MikhailCorruptedEntity.createAttributes().build());
      event.put(DISRUPT.get(), DisruptEntity.createAttributes().build());
      event.put(DOWNLOAD.get(), DownloadEntity.createAttributes().build());
      event.put(CIRCUIT.get(), CircuitEntity.createAttributes().build());
   }

   private void registerPackets(RegisterPayloadHandlersEvent event) {
      var registrar = event.registrar("1");
      registrar.playToClient(BobickCrashPayload.TYPE, BobickCrashPayload.STREAM_CODEC, BobickCrashPayload::handleClient);
      registrar.playToClient(ClientWindowTitlePayload.TYPE, ClientWindowTitlePayload.STREAM_CODEC, ClientWindowTitlePayload::handleClient);
      registrar.playToClient(ShowCreditsPayload.TYPE, ShowCreditsPayload.STREAM_CODEC, ShowCreditsPayload::handleClient);
      registrar.playToClient(BobickSpawnScarePayload.TYPE, BobickSpawnScarePayload.CODEC, BobickSpawnScarePayload::handle);
      registrar.playToServer(ClientLookAtPayload.TYPE, ClientLookAtPayload.CODEC, ClientLookAtPayload::handle);
      registrar.playToClient(MikhailIntroPayload.TYPE, MikhailIntroPayload.CODEC, MikhailIntroPayload::handle);
      registrar.playToClient(OpenLoreBookPayload.TYPE, OpenLoreBookPayload.STREAM_CODEC, OpenLoreBookPayload::handle);
   }

   private void buildContents(BuildCreativeModeTabContentsEvent event) {
      if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
         event.accept(CORRUPTION_ITEM);
      }
      if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
         event.accept(LORE_BOOK);
         event.accept(LORE_PAGE);
      }
   }
   @EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
   public static class ClientEvents {
      private static final int[] ICON_SIZES = {16, 32, 48, 128, 256};
      private static Component pendingDisconnectReason = null;

      @SubscribeEvent
      public static void onClientSetup(FMLClientSetupEvent event) {
         event.enqueueWork(() -> {
            try {
               Window window = Minecraft.getInstance().getWindow();
               long handle = window.getWindow();
               GLFW.glfwSetWindowTitle(handle, "Minecraft Alpha v1.0.15");
               setWindowIcons(handle);
            } catch (Exception e) {
               System.err.println("[TBS] Ошибка при настройке окна: " + e.getMessage());
            }
         });
      }

      private static void setWindowIcons(long handle) {
         List<ByteBuffer> pixelBuffers = new ArrayList<>();

         try (GLFWImage.Buffer icons = GLFWImage.malloc(ICON_SIZES.length)) {
            int loadedCount = 0;

            for (int size : ICON_SIZES) {
               ResourceLocation iconLoc = ResourceLocation.fromNamespaceAndPath(MODID, "textures/gui/icon_" + size + "x" + size + ".png");
               Optional<Resource> resourceOpt = Minecraft.getInstance().getResourceManager().getResource(iconLoc);
               if (resourceOpt.isEmpty()) continue;

               try (InputStream stream = resourceOpt.get().open()) {
                  BufferedImage image = ImageIO.read(stream);
                  if (image == null) continue;

                  int width = image.getWidth();
                  int height = image.getHeight();
                  ByteBuffer buffer = MemoryUtil.memAlloc(width * height * 4);

                  for (int y = 0; y < height; y++) {
                     for (int x = 0; x < width; x++) {
                        int argb = image.getRGB(x, y);
                        buffer.put((byte) ((argb >> 16) & 0xFF));
                        buffer.put((byte) ((argb >> 8) & 0xFF));
                        buffer.put((byte) (argb & 0xFF));
                        buffer.put((byte) ((argb >> 24) & 0xFF));
                     }
                  }

                  buffer.flip();
                  pixelBuffers.add(buffer);
                  icons.get(loadedCount).set(width, height, buffer);
                  loadedCount++;
               } catch (Exception e) {
                  System.err.println("[TBS] Не удалось прочитать иконку " + size + "x" + size + ": " + e.getMessage());
               }
            }

            if (loadedCount > 0) {
               icons.limit(loadedCount);
               GLFW.glfwSetWindowIcon(handle, icons);
            }
         } finally {
            for (ByteBuffer buffer : pixelBuffers) {
               MemoryUtil.memFree(buffer);
            }
         }
      }

      @SubscribeEvent
      public static void registerRenderers(RegisterRenderers event) {
         event.registerEntityRenderer(BOBICK.get(), BobickRenderer::new);
         event.registerEntityRenderer(INTEGRITY_BOSS.get(), IntegrityRenderer::new);
         event.registerEntityRenderer(INTEGRITY_MONSTER.get(), IntegrityRenderer::new);
         event.registerEntityRenderer(TSE_OVERHAUL.get(), TseOverhaulRenderer::new);
         event.registerEntityRenderer(INTEGRITY_WEAK.get(), IntegrityWeakRenderer::new);
         event.registerEntityRenderer(MIKHAIL.get(), MikhailPlayerRenderer::new);
         event.registerEntityRenderer(MIKHAIL_DAMAGED.get(), MikhailDamagedRenderer::new);
         event.registerEntityRenderer(MIKHAIL_CORRUPTED.get(), MikhailCorruptedRenderer::new);
         event.registerEntityRenderer(DISRUPT.get(), DisruptRenderer::new);
         event.registerEntityRenderer(DOWNLOAD.get(), DownloadRenderer::new);
         event.registerEntityRenderer(CIRCUIT.get(), CircuitRenderer::new);
      }

      @SubscribeEvent
      public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
         event.registerSpriteSet(
                 ModParticles.ERR2.get(),
                 spriteSet -> (type, level, x, y, z, xSpeed, ySpeed, zSpeed) ->
                         new ErrParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, spriteSet)
         );
      }

      public static boolean isBobickChasing() {
         return hasEntityNearby(64.0, e -> e instanceof BobickEntity bobick && bobick.isChasing() && bobick.isSeeingPlayer());
      }

      public static boolean isDisruptChasing() {
         return hasEntityNearby(128.0, e -> e instanceof DisruptEntity disrupt && disrupt.isChasing());
      }

      public static boolean isIntegrityBossNear() {
         return hasEntityNearby(128.0, e -> e instanceof IntegrityBossEntity);
      }

      public static boolean isIntegrityMonsterNear() {
         return hasEntityNearby(128.0, e -> e instanceof IntegrityMonsterEntity);
      }

      private static boolean hasEntityNearby(double radius, Predicate<Entity> condition) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null || mc.player == null) return false;

         for (Entity entity : mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(radius))) {
            if (condition.test(entity)) {
               return true;
            }
         }
         return false;
      }

      @SubscribeEvent
      public static void onClientTickCheckDisrupt(ClientTickEvent.Post event) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            if (isDisruptChasing()) {
               pendingDisconnectReason = Component.literal("§cD%sr#p? i# n%t fr#en&&-&&\n§4NO WAY OUT");
            } else {
               pendingDisconnectReason = null;
            }
         }
      }

      @SubscribeEvent
      public static void onScreenOpen(ScreenEvent.Opening event) {
         if (pendingDisconnectReason != null && event.getNewScreen() instanceof DisconnectedScreen) {
            Component reason = pendingDisconnectReason;
            pendingDisconnectReason = null;
            event.setNewScreen(new DisconnectedScreen(
                    new TitleScreen(),
                    Component.translatable("disconnect.lost"),
                    reason
            ));
         }
      }

      @SubscribeEvent
      public static void onRenderGui(RenderGuiEvent.Post event) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) return;

         int w = event.getGuiGraphics().guiWidth();
         int h = event.getGuiGraphics().guiHeight();

         if (isBobickChasing()) {
            int frame = (int) (mc.level.getGameTime() / 10L % 4L) + 1;
            ResourceLocation tex = ResourceLocation.fromNamespaceAndPath(MODID, "textures/gui/dotscreenframe" + frame + ".png");
            event.getGuiGraphics().blit(tex, 0, 0, 0.0F, 0.0F, w, h, w, h);
         }

         if (isDisruptChasing()) {
            renderNoWayOutOverlay(event, mc, w, h);
         }
      }

      private static void renderNoWayOutOverlay(RenderGuiEvent.Post event, Minecraft mc, int w, int h) {
         var gui = event.getGuiGraphics();
         var font = mc.font;
         String text = "NO WAY OUT";
         double time = mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);

         int count = 18;
         for (int i = 0; i < count; i++) {
            double speedX = 0.03 + (i % 5) * 0.009;
            double speedY = 0.025 + ((i * 3) % 4) * 0.008;
            double phaseX = i * 1.73;
            double phaseY = i * 2.41;

            float normX = (float) ((Math.sin(time * speedX + phaseX) + 1.0) * 0.5);
            float normY = (float) ((Math.cos(time * speedY + phaseY) + 1.0) * 0.5);

            float shakeX = (mc.level.random.nextFloat() - 0.5F) * 14.0F;
            float shakeY = (mc.level.random.nextFloat() - 0.5F) * 14.0F;

            float scale = 1.0F + (i % 3) * 0.65F;
            float x = normX * Math.max(20, w - 90 * scale) + shakeX;
            float y = normY * Math.max(20, h - 20 * scale) + shakeY;

            int red = 200 + mc.level.random.nextInt(56);
            int color = (0xFF << 24) | (red << 16);

            gui.pose().pushPose();
            gui.pose().translate(x, y, 0.0F);
            gui.pose().scale(scale, scale, 1.0F);
            gui.drawString(font, text, 0, 0, color, true);
            gui.pose().popPose();
         }
      }
   }
}
