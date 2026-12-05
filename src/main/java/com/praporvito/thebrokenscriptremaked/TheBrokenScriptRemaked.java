package com.praporvito.thebrokenscriptremaked;

import com.mojang.blaze3d.platform.Window;
import com.praporvito.thebrokenscriptremaked.block.ModBlocks;
import com.praporvito.thebrokenscriptremaked.client.*;
import com.praporvito.thebrokenscriptremaked.entity.*;
import com.praporvito.thebrokenscriptremaked.network.BobickCrashPayload;
import com.praporvito.thebrokenscriptremaked.network.BobickSpawnScarePayload;
import com.praporvito.thebrokenscriptremaked.network.ClientLookAtPayload;
import com.praporvito.thebrokenscriptremaked.network.ClientWindowTitlePayload;
import com.praporvito.thebrokenscriptremaked.network.MikhailIntroPayload;
import com.praporvito.thebrokenscriptremaked.network.ShowCreditsPayload;
import com.praporvito.thebrokenscriptremaked.sound.ModSounds;
import com.praporvito.thebrokenscriptremaked.world.ModBiomeModifiers;
import com.praporvito.thebrokenscriptremaked.world.ModChunkGenerators;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.neoforged.neoforge.client.event.RenderGuiEvent.Post;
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
import org.lwjgl.glfw.GLFWImage.Buffer;
import org.lwjgl.system.MemoryUtil;

@Mod("thebrokenscriptremaked")
public class TheBrokenScriptRemaked {
   public static final String MODID = "thebrokenscriptremaked";
   public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, "thebrokenscriptremaked");
   public static final Items ITEMS = DeferredRegister.createItems("thebrokenscriptremaked");
   public static final DeferredItem<BlockItem> CORRUPTION_ITEM = ITEMS.register(
      "corruption", () -> new BlockItem((Block)ModBlocks.CORRUPTION.get(), new Properties())
   );
   public static final DeferredHolder<EntityType<?>, EntityType<BobickEntity>> BOBICK = ENTITIES.register(
      "bobick", () -> Builder.of(BobickEntity::new, MobCategory.MONSTER).sized(0.6F, 2.5F).clientTrackingRange(32).build("bobick")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<DisruptEntity>> DISRUPT = ENTITIES.register(
           "disrupt", () -> Builder.of(DisruptEntity::new, MobCategory.MONSTER).sized(0.8F, 0.9F).clientTrackingRange(64).build("disrupt")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<IntegrityBossEntity>> INTEGRITY_BOSS = ENTITIES.register(
      "integrity_boss", () -> Builder.of(IntegrityBossEntity::new, MobCategory.MONSTER).sized(1.8F, 9.0F).clientTrackingRange(64).build("integrity_boss")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<IntegrityMonsterEntity>> INTEGRITY_MONSTER = ENTITIES.register(
      "integrity_monster",
      () -> Builder.of(IntegrityMonsterEntity::new, MobCategory.MONSTER).sized(1.0F, 3.5F).clientTrackingRange(64).build("integrity_monster")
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
      "mikhail_corrupted",
      () -> Builder.of(MikhailCorruptedEntity::new, MobCategory.CREATURE).sized(3.0F, 4.5F).clientTrackingRange(128).build("mikhail_corrupted")
   );

   public TheBrokenScriptRemaked(IEventBus modEventBus) {
      checkForForbiddenMods();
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
                  content = content + "\nearlyWindowProvider = \"none\"\n";
               }

               configWasModified = true;
            }

            if (configWasModified) {
               Files.writeString(configPath, content, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            }
         }
      } catch (Exception var5) {
      }

      if (configWasModified) {
         String crashMessage = "\n\n§c=========================================================\n§c [The Broken Script] ТРЕБУЕТСЯ ПЕРЕЗАПУСК ИГРЫ!\n§c=========================================================\n§e Мод автоматически изменил файл config/fml.toml,\n§e чтобы отключить уродливый красный экран загрузки NeoForge.\n\n§a Пожалуйста, запустите игру ЗАНОВО.\n§c=========================================================\n\n";
         System.err.println(crashMessage);
         throw new RuntimeException("Перезапустите игру для применения новых настроек загрузки.");
      } else {
         ENTITIES.register(modEventBus);
         ModSounds.SOUNDS.register(modEventBus);
         ModParticles.PARTICLE_TYPES.register(modEventBus);
         ModBlocks.BLOCKS.register(modEventBus);
         ITEMS.register(modEventBus);
         ModChunkGenerators.register(modEventBus);
         ModBiomeModifiers.BIOME_MODIFIERS.register(modEventBus);
         modEventBus.addListener(this::registerAttributes);
         modEventBus.addListener(this::registerPackets);
         modEventBus.addListener(this::buildContents);
      }
   }

   private static void checkForForbiddenMods() {
      for (IModInfo mod : ModList.get().getMods()) {
         String modId = mod.getModId();
         if (!modId.equals("minecraft")
            && !modId.equals("neoforge")
            && !modId.equals("geckolib")
            && !modId.equals("thebrokenscriptremaked")
            && !modId.equals("fml")
            && !modId.equals("mixinextras")
            && !modId.equals("java")
            && !modId.equals("forge")) {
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
      event.put((EntityType)BOBICK.get(), BobickEntity.createAttributes().build());
      event.put((EntityType)INTEGRITY_BOSS.get(), IntegrityBossEntity.createAttributes().build());
      event.put((EntityType)INTEGRITY_MONSTER.get(), IntegrityMonsterEntity.createAttributes().build());
      event.put((EntityType)TSE_OVERHAUL.get(), TseOverhaulEntity.createAttributes().build());
      event.put((EntityType)INTEGRITY_WEAK.get(), IntegrityWeakEntity.createAttributes().build());
      event.put((EntityType)MIKHAIL.get(), MikhailEntity.createAttributes().build());
      event.put((EntityType)MIKHAIL_DAMAGED.get(), MikhailDamagedEntity.createAttributes().build());
      event.put((EntityType)MIKHAIL_CORRUPTED.get(), MikhailCorruptedEntity.createAttributes().build());
      event.put((EntityType)DISRUPT.get(), DisruptEntity.createAttributes().build());
   }

   private void registerPackets(RegisterPayloadHandlersEvent event) {
      event.registrar("1").playToClient(BobickCrashPayload.TYPE, BobickCrashPayload.STREAM_CODEC, BobickCrashPayload::handleClient);
      event.registrar("1").playToClient(ClientWindowTitlePayload.TYPE, ClientWindowTitlePayload.STREAM_CODEC, ClientWindowTitlePayload::handleClient);
      event.registrar("1").playToClient(ShowCreditsPayload.TYPE, ShowCreditsPayload.STREAM_CODEC, ShowCreditsPayload::handleClient);
      event.registrar("1").playToClient(BobickSpawnScarePayload.TYPE, BobickSpawnScarePayload.CODEC, BobickSpawnScarePayload::handle);
      event.registrar("1").playToServer(ClientLookAtPayload.TYPE, ClientLookAtPayload.CODEC, ClientLookAtPayload::handle);
      event.registrar("1").playToClient(MikhailIntroPayload.TYPE, MikhailIntroPayload.CODEC, MikhailIntroPayload::handle);
   }

   private void buildContents(BuildCreativeModeTabContentsEvent event) {
      if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
         event.accept(CORRUPTION_ITEM);
      }
   }

   @EventBusSubscriber(
      modid = "thebrokenscriptremaked",
      value = {Dist.CLIENT}
   )
   public static class ClientEvents {
      @SubscribeEvent
      public static void onClientSetup(FMLClientSetupEvent event) {
         event.enqueueWork(() -> {
            try {
               Window window = Minecraft.getInstance().getWindow();
               long handle = window.getWindow();
               GLFW.glfwSetWindowTitle(handle, "Minecraft Alpha v1.0.15");
               setWindowIcons(handle);
            } catch (Exception var3) {
               System.err.println("[TBS] Ошибка при настройке окна: " + var3.getMessage());
            }
         });
      }

      private static void setWindowIcons(long handle) {
         int[] sizes = new int[]{16, 32, 48, 128, 256};
         List<ByteBuffer> pixelBuffers = new ArrayList<>();

         try {
            Buffer icons = GLFWImage.malloc(sizes.length);

            try {
               int loadedCount = 0;

               for (int size : sizes) {
                  ResourceLocation iconLoc = ResourceLocation.fromNamespaceAndPath("thebrokenscriptremaked", "textures/gui/icon_" + size + "x" + size + ".png");
                  Optional<Resource> resourceOpt = Minecraft.getInstance().getResourceManager().getResource(iconLoc);
                  if (resourceOpt.isPresent()) {
                     try (InputStream stream = resourceOpt.get().open()) {
                        BufferedImage image = ImageIO.read(stream);
                        if (image != null) {
                           int width = image.getWidth();
                           int height = image.getHeight();
                           ByteBuffer buffer = MemoryUtil.memAlloc(width * height * 4);

                           for (int y = 0; y < height; y++) {
                              for (int x = 0; x < width; x++) {
                                 int argb = image.getRGB(x, y);
                                 buffer.put((byte)(argb >> 16 & 0xFF));
                                 buffer.put((byte)(argb >> 8 & 0xFF));
                                 buffer.put((byte)(argb & 0xFF));
                                 buffer.put((byte)(argb >> 24 & 0xFF));
                              }
                           }

                           buffer.flip();
                           pixelBuffers.add(buffer);
                           GLFWImage iconImage = (GLFWImage)icons.get(loadedCount);
                           iconImage.set(width, height, buffer);
                           loadedCount++;
                        }
                     } catch (Exception var32) {
                        System.err.println("[TBS] Не удалось прочитать иконку " + size + "x" + size + ": " + var32.getMessage());
                     }
                  }
               }

               if (loadedCount > 0) {
                  icons.limit(loadedCount);
                  GLFW.glfwSetWindowIcon(handle, icons);
               }
            } catch (Throwable var33) {
               if (icons != null) {
                  try {
                     icons.close();
                  } catch (Throwable var29) {
                     var33.addSuppressed(var29);
                  }
               }

               throw var33;
            }

            if (icons != null) {
               icons.close();
            }
         } finally {
            for (ByteBuffer buffer : pixelBuffers) {
               MemoryUtil.memFree(buffer);
            }
         }
      }

      @SubscribeEvent
      public static void registerRenderers(RegisterRenderers event) {
         event.registerEntityRenderer((EntityType)TheBrokenScriptRemaked.BOBICK.get(), BobickRenderer::new);
         event.registerEntityRenderer((EntityType)TheBrokenScriptRemaked.INTEGRITY_BOSS.get(), IntegrityRenderer::new);
         event.registerEntityRenderer((EntityType)TheBrokenScriptRemaked.INTEGRITY_MONSTER.get(), IntegrityRenderer::new);
         event.registerEntityRenderer((EntityType)TheBrokenScriptRemaked.TSE_OVERHAUL.get(), TseOverhaulRenderer::new);
         event.registerEntityRenderer((EntityType)TheBrokenScriptRemaked.INTEGRITY_WEAK.get(), IntegrityWeakRenderer::new);
         event.registerEntityRenderer((EntityType)TheBrokenScriptRemaked.MIKHAIL.get(), MikhailPlayerRenderer::new);
         event.registerEntityRenderer((EntityType)TheBrokenScriptRemaked.MIKHAIL_DAMAGED.get(), MikhailDamagedRenderer::new);
         event.registerEntityRenderer((EntityType)TheBrokenScriptRemaked.MIKHAIL_CORRUPTED.get(), MikhailCorruptedRenderer::new);
         event.registerEntityRenderer((EntityType)TheBrokenScriptRemaked.DISRUPT.get(), DisruptRenderer::new);
      }

      @SubscribeEvent
      public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
         event.registerSpriteSet(
            (ParticleType)ModParticles.ERR2.get(),
            spriteSet -> (type, level, x, y, z, xSpeed, ySpeed, zSpeed) -> new ErrParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, spriteSet)
         );
      }

      public static boolean isBobickChasing() {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && mc.player != null) {
            for (Entity e : mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(64.0))) {
               if (e instanceof BobickEntity bobick && bobick.isChasing() && bobick.isSeeingPlayer()) {
                  return true;
               }
            }

            return false;
         } else {
            return false;
         }
      }

      public static boolean isIntegrityBossNear() {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && mc.player != null) {
            for (Entity e : mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(128.0))) {
               if (e instanceof IntegrityBossEntity) {
                  return true;
               }
            }

            return false;
         } else {
            return false;
         }
      }

      /**
       * The regular IntegrityMonster also locks the pause-menu exit button,
       * just like the IntegrityBoss and Bobick do.
       */
      public static boolean isIntegrityMonsterNear() {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && mc.player != null) {
            for (Entity e : mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(128.0))) {
               if (e instanceof IntegrityMonsterEntity) {
                  return true;
               }
            }

            return false;
         } else {
            return false;
         }
      }

      @SubscribeEvent
      public static void onRenderGui(Post event) {
         Minecraft mc = Minecraft.getInstance();
         if (isBobickChasing() && mc.level != null) {
            int frame = (int)(mc.level.getGameTime() / 10L % 4L) + 1;
            ResourceLocation tex = ResourceLocation.fromNamespaceAndPath("thebrokenscriptremaked", "textures/gui/dotscreenframe" + frame + ".png");
            int w = event.getGuiGraphics().guiWidth();
            int h = event.getGuiGraphics().guiHeight();
            event.getGuiGraphics().blit(tex, 0, 0, 0.0F, 0.0F, w, h, w, h);
         }
      }
   }
}
