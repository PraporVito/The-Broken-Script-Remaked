package com.praporvito.thebrokenscriptremaked.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.BobickEntity;
import com.praporvito.thebrokenscriptremaked.entity.DisruptEntity;
import com.praporvito.thebrokenscriptremaked.entity.IntegrityBossEntity;
import com.praporvito.thebrokenscriptremaked.entity.MikhailCorruptedEntity;
import com.praporvito.thebrokenscriptremaked.event.CircuitSkinwalkerHandler;
import com.praporvito.thebrokenscriptremaked.event.TbsrEntitySpawner;
import com.praporvito.thebrokenscriptremaked.item.LoreBookItem;
import com.praporvito.thebrokenscriptremaked.item.LorePageItem;
import com.praporvito.thebrokenscriptremaked.item.LorePages;
import com.praporvito.thebrokenscriptremaked.mixin.LevelSettingsAccessor;
import com.praporvito.thebrokenscriptremaked.network.BobickSpawnScarePayload;
import com.praporvito.thebrokenscriptremaked.sound.ModSounds;
import com.praporvito.thebrokenscriptremaked.world.StructureSpawner;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class TbsrCommands {
    private static final Random RANDOM = new Random();

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        LiteralArgumentBuilder<CommandSourceStack> tbsrRoot = Commands.literal("tbsr")
                .then(buildBobick())
                .then(buildIntegrity())
                .then(buildCheats())
                .then(buildLan())
                .then(buildRollStructure())
                .then(buildSpawnWeak())
                .then(buildSpawnTse())
                .then(buildSpawnMikhail())
                .then(buildSpawnDisrupt())
                .then(buildSpawnDownload())
                .then(buildSpawnCircuit())
                .then(buildLoreBook())
                .then(buildLorePage());

        dispatcher.register(tbsrRoot);
        dispatcher.register(buildWood());
        dispatcher.register(buildIron());
    }

    private static final long ALPHA_GIFT_COOLDOWN_TICKS = 5L * 60L * 20L;
    private static final String WOOD_COOLDOWN_TAG = "tbsr_alpha_wood_cooldown";
    private static final String IRON_COOLDOWN_TAG = "tbsr_alpha_iron_cooldown";

    private static LiteralArgumentBuilder<CommandSourceStack> buildWood() {
        return Commands.literal("wood")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> giveAlphaGift(ctx.getSource(), "Дерево", WOOD_COOLDOWN_TAG, Items.OAK_SAPLING, 4));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildIron() {
        return Commands.literal("iron")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> giveAlphaGift(ctx.getSource(), "Железо", IRON_COOLDOWN_TAG, Items.IRON_INGOT, 4));
    }

    private static int giveAlphaGift(CommandSourceStack source, String name, String cooldownTag, Item item, int count) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Команда доступна только игроку."));
            return 0;
        }

        CompoundTag data = player.getPersistentData();
        long now = player.serverLevel().getGameTime();
        long readyAt = data.getLong(cooldownTag);
        if (readyAt > now) {
            long seconds = (readyAt - now + 19L) / 20L;
            source.sendFailure(Component.literal("§c" + name + " будет доступно снова через " + seconds + " сек."));
            return 0;
        }

        data.putLong(cooldownTag, now + ALPHA_GIFT_COOLDOWN_TICKS);
        ItemStack stack = new ItemStack(item, count);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        source.sendSuccess(() -> Component.literal("§aВыдано: " + name + " x" + count + " (следующий раз через 5 минут)"), false);
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildBobick() {
        return Commands.literal("bobick")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> spawnBobick(ctx.getSource()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildLoreBook() {
        return Commands.literal("lorebook")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("list").executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal("Доступные страницы: " + String.join(", ", LorePages.ALL)), false);
                    return 1;
                }))
                .then(Commands.argument("pages", StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            for (String page : LorePages.ALL) {
                                builder.suggest(page);
                            }
                            return builder.buildFuture();
                        })
                        .executes(ctx -> giveLoreBook(ctx.getSource(), StringArgumentType.getString(ctx, "pages"), null))
                        .then(Commands.argument("title", StringArgumentType.greedyString())
                                .executes(ctx -> giveLoreBook(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "pages"),
                                        StringArgumentType.getString(ctx, "title")))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildLorePage() {
        return Commands.literal("lorepage")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("page", StringArgumentType.word())
                        .suggests((ctx, builder) -> {
                            for (String page : LorePages.ALL) {
                                builder.suggest(page);
                            }
                            return builder.buildFuture();
                        })
                        .executes(ctx -> giveLorePage(ctx.getSource(), StringArgumentType.getString(ctx, "page"))));
    }

    private static int giveLorePage(CommandSourceStack source, String pageArg) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Команда доступна только игроку."));
            return 0;
        }

        String page = LorePages.normalize(pageArg);
        if (!LorePages.isValidName(page)) {
            source.sendFailure(Component.literal("Неверное имя страницы: " + pageArg
                    + ". Используй строчные буквы, цифры и _ (например: dt_page)."));
            return 0;
        }

        ItemStack stack = LorePageItem.createPage(page);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        source.sendSuccess(() -> Component.literal("Выдана страница: " + page), false);
        return 1;
    }

    private static int giveLoreBook(CommandSourceStack source, String pagesArg, String titleArg) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Команда доступна только игроку."));
            return 0;
        }

        List<String> pages = new ArrayList<>();
        for (String part : pagesArg.split(",")) {
            String name = LorePages.normalize(part);
            if (name.isEmpty()) continue;
            if (!LorePages.isValidName(name)) {
                source.sendFailure(Component.literal("Неверное имя страницы: " + part
                        + ". Используй строчные буквы, цифры и _ (например: dt_page,moon_page)."));
                return 0;
            }
            pages.add(name);
        }
        if (pages.isEmpty()) {
            pages.add(LorePages.BASIC);
        }

        String title = titleArg == null ? "" : titleArg.trim();
        if (title.isEmpty()) {
            title = "Lore";
        }

        ItemStack stack = LoreBookItem.createBook(title, "", pages);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        final String finalTitle = title;
        source.sendSuccess(() -> Component.literal("Выдана лорная книга \"" + finalTitle + "\" (" + pages.size() + " стр.)"), false);
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildSpawnDownload() {
        return Commands.literal("spawndownload")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> spawnDownload(ctx.getSource()));
    }

    private static int spawnDownload(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("§cТолько для игроков!"));
            return 0;
        }

        if (TbsrEntitySpawner.spawnDownloadBehind(player.serverLevel(), player)) {
            source.sendSuccess(() -> Component.literal("§8Обернись..."), false);
            return 1;
        }

        source.sendFailure(Component.literal("§cНе удалось заспавнить Download."));
        return 0;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildSpawnCircuit() {
        return Commands.literal("spawncircuit")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> spawnCircuitCmd(ctx.getSource(), "normal"))
                .then(Commands.literal("cave").executes(ctx -> spawnCircuitCmd(ctx.getSource(), "cave")))
                .then(Commands.literal("skinwalker").executes(ctx -> spawnCircuitCmd(ctx.getSource(), "skinwalker")));
    }

    private static int spawnCircuitCmd(CommandSourceStack source, String mode) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        ServerLevel level = player.serverLevel();

        if ("skinwalker".equals(mode)) {
            var cow = EntityType.COW.create(level);
            if (cow != null) {
                cow.moveTo(player.getX() + 3.0, player.getY(), player.getZ(), 0, 0);
                cow.getPersistentData().putBoolean(CircuitSkinwalkerHandler.INFECTED_TAG, true);
                level.addFreshEntity(cow);
                source.sendSuccess(() -> Component.literal("§aЗаражённая корова (скинвалкер) заспавнена рядом. Убей её!"), false);
                return 1;
            }
        } else if ("cave".equals(mode)) {
            BlockPos pos = TbsrEntitySpawner.findValidPos(level, player, 10.0, 20.0, 2, false, false);
            if (pos != null) {
                var circuit = TheBrokenScriptRemaked.CIRCUIT.get().create(level);
                if (circuit != null) {
                    circuit.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
                    circuit.setCaveMode();
                    level.addFreshEntity(circuit);
                    source.sendSuccess(() -> Component.literal("§aCircuit (шахтный режим) заспавнен."), false);
                    return 1;
                }
            }
        } else {
            BlockPos pos = TbsrEntitySpawner.findValidPos(level, player, 15.0, 30.0, 5, false, false);
            if (pos != null) {
                var circuit = TheBrokenScriptRemaked.CIRCUIT.get().create(level);
                if (circuit != null) {
                    circuit.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
                    level.addFreshEntity(circuit);
                    source.sendSuccess(() -> Component.literal("§aCircuit (обычный режим) заспавнен."), false);
                    return 1;
                }
            }
        }
        source.sendFailure(Component.literal("§cНе удалось заспавнить Circuit."));
        return 0;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildIntegrity() {
        return Commands.literal("integrity")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("2").executes(ctx -> setBossPhase(ctx.getSource(), 2)))
                .then(Commands.literal("3").executes(ctx -> setBossPhase(ctx.getSource(), 3)))
                .then(Commands.literal("4").executes(ctx -> setBossPhase(ctx.getSource(), 4)))
                .then(Commands.literal("5").executes(ctx -> setBossPhase(ctx.getSource(), 5)))
                .then(Commands.literal("skill1").executes(ctx -> testBossSkill(ctx.getSource(), 1)))
                .then(Commands.literal("skill2").executes(ctx -> testBossSkill(ctx.getSource(), 2)))
                .then(Commands.literal("skill3").executes(ctx -> testBossSkill(ctx.getSource(), 3)));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildCheats() {
        return Commands.literal("cheats")
                .executes(ctx -> enableCheats(ctx.getSource()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildLan() {
        return Commands.literal("lan")
                .executes(ctx -> openToLan(ctx.getSource()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildRollStructure() {
        return Commands.literal("rollstructure")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> rollStructure(ctx.getSource()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildSpawnWeak() {
        return Commands.literal("spawnweak")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> spawnSimple(ctx.getSource(), TheBrokenScriptRemaked.INTEGRITY_WEAK.get(),
                        10.0, 25.0, 3, true, "Integrity Weak"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildSpawnTse() {
        return Commands.literal("spawntse")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> spawnSimple(ctx.getSource(), TheBrokenScriptRemaked.TSE_OVERHAUL.get(),
                        150.0, 200.0, 3, false, "TSE Overhaul"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildSpawnMikhail() {
        return Commands.literal("spawnmikhail")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("normal").executes(ctx -> spawnMikhail(ctx.getSource(),
                        TheBrokenScriptRemaked.MIKHAIL.get(), 60.0, 90.0, 2, 0)))
                .then(Commands.literal("damaged").executes(ctx -> spawnMikhail(ctx.getSource(),
                        TheBrokenScriptRemaked.MIKHAIL_DAMAGED.get(), 70.0, 100.0, 4, 1)))
                .then(Commands.literal("corrupted").executes(ctx -> spawnMikhail(ctx.getSource(),
                        TheBrokenScriptRemaked.MIKHAIL_CORRUPTED.get(), 35.0, 50.0, 5, 2)));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildSpawnDisrupt() {
        return Commands.literal("spawndisrupt")
                .requires(s -> s.hasPermission(2))
                .executes(ctx -> spawnDisrupt(ctx.getSource(), null))
                .then(Commands.literal("stalk").executes(ctx -> spawnDisrupt(ctx.getSource(), false)))
                .then(Commands.literal("hello").executes(ctx -> spawnDisrupt(ctx.getSource(), true)));
    }
    private static int spawnBobick(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("§cЭту команду можно использовать только игроку!"));
            return 0;
        }

        ServerLevel level = player.serverLevel();
        BlockPos pos = TbsrEntitySpawner.findValidPos(level, player, 45.0, 60.0, 3, false, false);
        if (pos == null) {
            source.sendFailure(Component.literal("§cНе удалось найти свободное место в радиусе 45-60 блоков."));
            return 0;
        }

        BobickEntity bobick = TheBrokenScriptRemaked.BOBICK.get().create(level);
        if (bobick == null) return 0;

        bobick.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, RANDOM.nextFloat() * 360F, 0.0F);
        level.addFreshEntity(bobick);
        PacketDistributor.sendToPlayer(player, new BobickSpawnScarePayload());
        level.playSound(null, pos, ModSounds.BOBICK_SPAWN.get(), SoundSource.HOSTILE, 1.0F, 1.0F);

        source.sendSuccess(() -> Component.literal("§4Бобик призван на расстоянии..."), false);
        return 1;
    }

    private static int spawnDisrupt(CommandSourceStack source, Boolean forceHello) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("§cТолько для игроков!"));
            return 0;
        }

        ServerLevel level = player.serverLevel();
        BlockPos pos = TbsrEntitySpawner.findValidPos(level, player, 15.0, 30.0, 4, false, false);
        if (pos == null) {
            source.sendFailure(Component.literal("§cНе удалось найти свободное место высотой 4 блока."));
            return 0;
        }

        DisruptEntity disrupt = TheBrokenScriptRemaked.DISRUPT.get().create(level);
        if (disrupt == null) return 0;

        disrupt.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
        boolean helloMode = forceHello != null ? forceHello : RANDOM.nextFloat() < 0.35F;
        disrupt.setHelloMode(helloMode);
        level.addFreshEntity(disrupt);

        String modeLabel = helloMode ? "hello" : "stalk";
        source.sendSuccess(() -> Component.literal("§aDisrupt заспавнен в режиме: " + modeLabel), false);
        return 1;
    }

    private static int spawnSimple(CommandSourceStack source, EntityType<? extends Mob> type,
                                   double minDist, double maxDist, int height, boolean randomYaw, String displayName) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("§cТолько для игроков!"));
            return 0;
        }

        if (TbsrEntitySpawner.spawnEntity(player.serverLevel(), player, type, minDist, maxDist, height, false, false, randomYaw)) {
            source.sendSuccess(() -> Component.literal("§a" + displayName + " заспавнен."), false);
            return 1;
        }

        source.sendFailure(Component.literal("§cНе удалось найти место для спавна."));
        return 0;
    }

    private static int spawnMikhail(CommandSourceStack source, EntityType<? extends Mob> type,
                                    double minDist, double maxDist, int heightBlocks, int variant) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("§cТолько для игроков!"));
            return 0;
        }

        ServerLevel level = player.serverLevel();
        BlockPos pos = TbsrEntitySpawner.findValidPos(level, player, minDist, maxDist, heightBlocks, false, false);
        if (pos == null) {
            source.sendFailure(Component.literal("§cНе удалось найти место для спавна."));
            return 0;
        }

        Mob entity = type.create(level);
        if (entity == null) return 0;

        entity.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, RANDOM.nextFloat() * 360F, 0.0F);
        if (entity instanceof MikhailCorruptedEntity corrupted) {
            corrupted.setVariant(variant % 2);
        }
        level.addFreshEntity(entity);

        String name = switch (variant) {
            case 1 -> "Mikhail Damaged";
            case 2 -> "Mikhail Corrupted";
            default -> "Mikhail";
        };
        source.sendSuccess(() -> Component.literal("§a" + name + " заспавнен."), false);
        return 1;
    }

    private static int setBossPhase(CommandSourceStack source, int phase) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;

        List<IntegrityBossEntity> bosses = player.level().getEntitiesOfClass(IntegrityBossEntity.class, player.getBoundingBox().inflate(100.0));
        if (bosses.isEmpty()) {
            source.sendFailure(Component.literal("Босс Integrity не найден."));
            return 0;
        }

        bosses.get(0).forcePhase(phase);
        source.sendSuccess(() -> Component.literal("Integrity переведён в фазу " + phase), false);
        return 1;
    }

    private static int testBossSkill(CommandSourceStack source, int skill) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;

        List<IntegrityBossEntity> bosses = player.level().getEntitiesOfClass(IntegrityBossEntity.class, player.getBoundingBox().inflate(100.0));
        if (bosses.isEmpty()) {
            source.sendFailure(Component.literal("Босс Integrity не найден."));
            return 0;
        }

        bosses.get(0).forceSkill(skill);
        source.sendSuccess(() -> Component.literal("Запущена способность " + skill), false);
        return 1;
    }

    private static int enableCheats(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        if (server.isDedicatedServer()) {
            source.sendFailure(Component.literal("§cЭту команду можно использовать только в одиночной игре!"));
            return 0;
        }

        if (server.getWorldData().isAllowCommands()) {
            source.sendSuccess(() -> Component.literal("§eЧиты уже включены!"), false);
            return 1;
        }

        try {
            if (server.getWorldData() instanceof PrimaryLevelData primaryLevelData) {
                LevelSettings settings = primaryLevelData.getLevelSettings();
                ((LevelSettingsAccessor) (Object) settings).setAllowCommands(true);
            }

            ServerPlayer player = source.getPlayer();
            if (player != null) {
                server.getPlayerList().op(player.getGameProfile());
                server.getPlayerList().sendPlayerPermissionLevel(player);
            }

            source.sendSuccess(() -> Component.literal("§aЧиты успешно включены! Вам выданы права оператора."), false);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.literal("§cОшибка при включении читов: " + e.getMessage()));
            return 0;
        }
    }

    private static int openToLan(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        if (server.isDedicatedServer()) {
            source.sendFailure(Component.literal("§cЭту команду можно использовать только в одиночной игре!"));
            return 0;
        }

        server.setUsesAuthentication(false);
        boolean success = server.publishServer(GameType.SURVIVAL, false, 25565);

        if (success) {
            source.sendSuccess(() -> Component.literal("§aМир открыт для сети. Порт: 25565"), false);
            return 1;
        } else {
            source.sendFailure(Component.literal("§cНе удалось открыть мир. Порт 25565 занят?"));
            return 0;
        }
    }

    private static int rollStructure(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;

        boolean success = StructureSpawner.spawnRandomStructure(player.serverLevel(), player.blockPosition());
        if (success) {
            source.sendSuccess(() -> Component.literal("§aСтруктура встроена в ландшафт (радиус 100 блоков)."), false);
        } else {
            source.sendFailure(Component.literal("§cНе удалось найти ровную площадку. Попробуйте уйти с гор."));
        }
        return 1;
    }
}
