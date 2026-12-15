package com.praporvito.thebrokenscriptremaked;

import com.praporvito.thebrokenscriptremaked.item.LoreBookItem;
import com.praporvito.thebrokenscriptremaked.item.LorePages;
import com.praporvito.thebrokenscriptremaked.world.WorldStartProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.List;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class ServerEvents {

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;

        MinecraftServer server = sp.getServer();
        if (server == null) return;

        // ИСПОЛЬЗУЕМ isBanned, так как contains - protected
        if (server.getPlayerList().getBans().isBanned(sp.getGameProfile())) {
            sp.connection.disconnect(Component.literal(
                    "§4You have been permanently banned by §cIntegrity§4.\n" +
                            "§7You will become one of us."));
            return;
        }

        spawnNoWayOutChestIfNeeded(sp);
    }

    private static void spawnNoWayOutChestIfNeeded(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        WorldStartProgress progress = WorldStartProgress.get(level);
        if (progress.noWayOutChestSpawned) return;

        Direction facing = player.getDirection();
        BlockPos behind = player.blockPosition().relative(facing.getOpposite(), 3);
        BlockPos chestPos = findStartChestPos(level, behind, facing);
        if (chestPos == null) return;

        BlockState chestState = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing);
        if (!level.setBlock(chestPos, chestState, 3)) return;

        if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setItem(0, LoreBookItem.createBook(
                    "NO WAY OUT", "", List.of(LorePages.INTEGRITY_HIA)));
            chest.setChanged();
        }

        placeNoWayOutSign(level, chestPos, facing);

        progress.noWayOutChestSpawned = true;
        progress.setDirty();
    }

    private static void placeNoWayOutSign(ServerLevel level, BlockPos chestPos, Direction facing) {
        BlockPos wallPos = chestPos.relative(facing);
        BlockState wallState = Blocks.OAK_WALL_SIGN.defaultBlockState()
                .setValue(WallSignBlock.FACING, facing);
        if (level.getBlockState(wallPos).canBeReplaced() && wallState.canSurvive(level, wallPos)) {
            level.setBlock(wallPos, wallState, 3);
            if (level.getBlockEntity(wallPos) instanceof SignBlockEntity sign) {
                writeNoWayOut(level, wallPos, sign, wallState);
                return;
            }
        }

        BlockPos topPos = chestPos.above();
        BlockState topState = Blocks.OAK_SIGN.defaultBlockState();
        if (level.getBlockState(topPos).canBeReplaced() && topState.canSurvive(level, topPos)) {
            level.setBlock(topPos, topState, 3);
            if (level.getBlockEntity(topPos) instanceof SignBlockEntity sign) {
                writeNoWayOut(level, topPos, sign, topState);
            }
        }
    }

    private static void writeNoWayOut(ServerLevel level, BlockPos pos, SignBlockEntity sign, BlockState state) {
        SignText text = new SignText().setMessage(0, Component.literal("NO WAY OUT"));
        sign.setText(text, true);
        sign.setText(text, false);
        sign.setChanged();
        level.sendBlockUpdated(pos, state, state, 3);
    }

    private static BlockPos findStartChestPos(ServerLevel level, BlockPos behind, Direction facing) {
        int baseY = behind.getY();
        for (int dy = 3; dy >= -8; dy--) {
            BlockPos chestPos = behind.atY(baseY + dy);
            if (isGoodChestSpot(level, chestPos, facing)) {
                return chestPos;
            }
        }

        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, behind.getX(), behind.getZ());
        BlockPos fallback = new BlockPos(behind.getX(), y, behind.getZ());
        if (level.isLoaded(fallback) && isGoodChestSpot(level, fallback, facing)) {
            return fallback;
        }
        return null;
    }

    private static boolean isGoodChestSpot(ServerLevel level, BlockPos chestPos, Direction facing) {
        BlockPos signPos = chestPos.relative(facing);
        if (!level.isLoaded(chestPos) || !level.isLoaded(signPos)) return false;
        if (!level.getBlockState(chestPos.below()).isSolidRender(level, chestPos.below())) return false;
        if (!level.getBlockState(chestPos).canBeReplaced()) return false;
        if (!level.getBlockState(chestPos.above()).canBeReplaced()) return false;
        if (!level.getBlockState(signPos).canBeReplaced()) return false;
        return true;
    }
}
