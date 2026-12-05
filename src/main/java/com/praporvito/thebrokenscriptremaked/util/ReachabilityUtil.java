package com.praporvito.thebrokenscriptremaked.util;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Reachability analysis used by the chase AI of the horror entities.
 *
 * <p>The search runs backwards from the target (the player's feet): every discovered
 * position knows how many blocks would have to be destroyed to get from there to the
 * player. This allows the AI to distinguish three situations:</p>
 *
 * <ul>
 *   <li>{@link Result#WALK} – normal pathfinding works, the target is reachable on foot;</li>
 *   <li>{@link Result#BREAK} – the target is only reachable by tunnelling through blocks
 *       (sealed rooms, walls, 1-block ledges, ...);</li>
 *   <li>{@link Result#NONE} – even breaking blocks does not help (a tall 1x1 pillar,
 *       a floating platform, ...): the entity has to teleport.</li>
 * </ul>
 *
 * <p>The same search is used to pick a teleport destination: any free position near the
 * player that is present in the search result can reach the player afterwards.</p>
 */
public final class ReachabilityUtil {
   public enum Result {
      WALK,
      BREAK,
      NONE
   }

   /** More destroyed blocks than this means "effectively unreachable". */
   private static final int MAX_BREAKS = 96;

   private ReachabilityUtil() {
   }

   /**
    * Checks whether {@code from} can reach {@code goal}.
    * The caller is expected to have already tried vanilla pathfinding for the WALK case;
    * this method only answers "breakable?" / "impossible?".
    */
   public static Result evaluate(BlockGetter level, BlockPos from, BlockPos goal, int height, int maxStepUp, int maxFall) {
      if (from.equals(goal)) {
         return Result.WALK;
      }

      Bounds bounds = boundsBetween(from, goal);
      Map<BlockPos, Integer> costs = search(level, goal, bounds, height, maxStepUp, maxFall, 8000, true, from);
      return costs.containsKey(from) ? Result.BREAK : Result.NONE;
   }

   /**
    * Picks a free spot near the player from which the player can be reached.
    * Positions that need no block breaking are preferred, closest/front ones first.
    *
    * @return a free position or {@code null} when nothing suitable exists
    */
   public static BlockPos findTeleportSpot(BlockGetter level, BlockPos playerFeet, float playerYaw, int height, int maxStepUp, int maxFall) {
      Bounds bounds = boundsAround(playerFeet, 16, 12);

      Map<BlockPos, Integer> walk = search(level, playerFeet, bounds, height, maxStepUp, maxFall, 2000, false, null);
      BlockPos spot = pickCandidate(level, playerFeet, playerYaw, walk, height);
      if (spot != null) {
         return spot;
      }

      Map<BlockPos, Integer> breakable = search(level, playerFeet, bounds, height, maxStepUp, maxFall, 2500, true, null);
      return pickCandidate(level, playerFeet, playerYaw, breakable, height);
   }

   /**
    * True when the entity can stand inside this block position right now (the whole body
    * has room and a solid floor is below).
    */
   public static boolean isStandable(BlockGetter level, BlockPos feet, int height) {
      return occupancyCost(level, feet, height) == 0;
   }

   private static BlockPos pickCandidate(BlockGetter level, BlockPos playerFeet, float playerYaw, Map<BlockPos, Integer> reachable, int height) {
      if (reachable.isEmpty()) {
         return null;
      }

      double yaw = Math.toRadians(playerYaw);
      double forwardX = -Math.sin(yaw);
      double forwardZ = Math.cos(yaw);
      double[] radii = {2.0, 3.0, 4.5, 6.0};
      int[] samples = {8, 8, 12, 16};
      int[] yOffsets = {0, 1, -1, 2, -2};

      for (int ring = 0; ring < radii.length; ring++) {
         for (int i = 0; i < samples[ring]; i++) {
            double angle = Math.PI * 2.0 * i / samples[ring];
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double dirX = forwardX * cos - forwardZ * sin;
            double dirZ = forwardX * sin + forwardZ * cos;
            int x = (int)Math.floor(playerFeet.getX() + dirX * radii[ring]);
            int z = (int)Math.floor(playerFeet.getZ() + dirZ * radii[ring]);

            for (int yOffset : yOffsets) {
               BlockPos spot = new BlockPos(x, playerFeet.getY() + yOffset, z);
               if (spot.equals(playerFeet) || !reachable.containsKey(spot)) {
                  continue;
               }

               // Never teleport into a solid block: breaking is only allowed on the way,
               // not at the destination itself.
               if (isStandable(level, spot, height)) {
                  return spot;
               }
            }
         }
      }

      return null;
   }

   private static Map<BlockPos, Integer> search(
      BlockGetter level,
      BlockPos goal,
      Bounds bounds,
      int height,
      int maxStepUp,
      int maxFall,
      int maxNodes,
      boolean allowBreaking,
      BlockPos stopAt
   ) {
      Map<BlockPos, Integer> costs = new HashMap<>();
      ArrayDeque<Node> queue = new ArrayDeque<>();
      costs.put(goal, 0);
      queue.addFirst(new Node(goal, 0));

      int visited = 0;

      while (!queue.isEmpty() && visited < maxNodes) {
         Node node = queue.pollFirst();
         Integer current = costs.get(node.pos);
         if (current == null || current != node.cost) {
            continue;
         }

         visited++;

         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               if (dx == 0 && dz == 0) {
                  continue;
               }

               int x = node.pos.getX() + dx;
               int z = node.pos.getZ() + dz;
               if (x < bounds.minX || x > bounds.maxX || z < bounds.minZ || z > bounds.maxZ) {
                  continue;
               }

               for (int y = node.pos.getY() - maxStepUp; y <= node.pos.getY() + maxFall; y++) {
                  if (y < bounds.minY || y > bounds.maxY) {
                     continue;
                  }

                  BlockPos candidate = new BlockPos(x, y, z);
                  int extra = occupancyCost(level, candidate, height);
                  if (extra < 0 || (extra > 0 && !allowBreaking)) {
                     continue;
                  }

                  int newCost = node.cost + extra;
                  if (newCost > MAX_BREAKS) {
                     continue;
                  }

                  Integer known = costs.get(candidate);
                  if (known != null && known <= newCost) {
                     continue;
                  }

                  costs.put(candidate, newCost);
                  if (candidate.equals(stopAt)) {
                     return costs;
                  }
                  if (extra == 0) {
                     queue.addFirst(new Node(candidate, newCost));
                  } else {
                     queue.addLast(new Node(candidate, newCost));
                  }
               }
            }
         }
      }

      return costs;
   }

   /**
    * Returns 0 for a free position, 1 when the position can be carved out by destroying
    * blocks, or -1 when it can never be used (air/no floor, bedrock, ...).
    */
   private static int occupancyCost(BlockGetter level, BlockPos feet, int height) {
      BlockPos floor = feet.below();

      BlockState floorState = level.getBlockState(floor);
      if (floorState.getCollisionShape(level, floor).isEmpty()) {
         return -1;
      }

      int cost = 0;
      for (int i = 0; i < height; i++) {
         int blockCost = passCost(level, feet.above(i));
         if (blockCost < 0) {
            return -1;
         }
         cost += blockCost;
      }

      return cost;
   }

   private static int passCost(BlockGetter level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (state.getCollisionShape(level, pos).isEmpty()) {
         return 0;
      }

      return state.getDestroySpeed(level, pos) >= 0.0F ? 1 : -1;
   }

   private static Bounds boundsBetween(BlockPos a, BlockPos b) {
      int margin = 20;
      return new Bounds(
         Math.min(a.getX(), b.getX()) - margin,
         Math.max(a.getX(), b.getX()) + margin,
         Math.min(a.getY(), b.getY()) - 20,
         Math.max(a.getY(), b.getY()) + 32,
         Math.min(a.getZ(), b.getZ()) - margin,
         Math.max(a.getZ(), b.getZ()) + margin
      );
   }

   private static Bounds boundsAround(BlockPos center, int horizontal, int vertical) {
      return new Bounds(
         center.getX() - horizontal,
         center.getX() + horizontal,
         center.getY() - vertical,
         center.getY() + vertical,
         center.getZ() - horizontal,
         center.getZ() + horizontal
      );
   }

   private record Node(BlockPos pos, int cost) {
   }

   private record Bounds(int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
   }
}
