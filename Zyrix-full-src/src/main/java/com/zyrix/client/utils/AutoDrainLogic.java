package com.zyrix.client.utils;

import java.util.HashMap;
import java.util.Map;
import java.util.function.DoubleSupplier;

/**
 * Pure pieces of AutoDrain: the per-position attempt memory and the hotbar switch delay. No Minecraft classes, so it
 * runs on a plain JVM (see check/AutoDrainLogicCheck.java). Positions are {@code BlockPos.asLong()} values.
 *
 * The deobf module had no memory for a source that did not go away: after its retries it aborted and the next scan
 * picked the same source again, so one source the server keeps restoring (an infinite pool, a protected region) kept
 * the hotbar switching forever and nothing else was ever reached. The attempt memory bounds that.
 */
public final class AutoDrainLogic {
   /** Uses of one position inside MEMORY_TICKS after which the position is skipped for BACKOFF_TICKS. */
   public static final int MAX_ATTEMPTS = 3;
   public static final int BACKOFF_TICKS = 100;
   /** A position without a use for this long is forgotten. */
   public static final int MEMORY_TICKS = 200;
   /** Ticks between two uses of the same position: the world gets time to show whether the first one worked. */
   public static final int RETRY_GAP_TICKS = 2;

   private AutoDrainLogic() {
   }

   /** How often one position was used recently, and until when it is skipped. One instance per module. */
   public static final class AttemptMemory {
      private static final int COUNT = 0;
      private static final int LAST_AGE = 1;
      private static final int BLOCKED_UNTIL = 2;
      private final Map<Long, int[]> entries = new HashMap<>();

      /** True while the position is skipped after MAX_ATTEMPTS uses. */
      public boolean isBlocked(long key, int age) {
         int[] entry = this.entries.get(key);
         return entry != null && entry[BLOCKED_UNTIL] > age;
      }

      /** Counts one use of the position at the given tick; the third one starts the backoff. */
      public void record(long key, int age) {
         int[] entry = this.entries.get(key);
         if (entry == null || age - entry[LAST_AGE] > MEMORY_TICKS || age < entry[LAST_AGE]) {
            entry = new int[3];
         }

         entry[COUNT]++;
         entry[LAST_AGE] = age;
         if (entry[COUNT] >= MAX_ATTEMPTS) {
            entry[COUNT] = 0;
            entry[BLOCKED_UNTIL] = age + BACKOFF_TICKS;
         }

         this.entries.put(key, entry);
      }

      /** Drops the count of a position or slot after a use that worked. */
      public void forget(long key) {
         this.entries.remove(key);
      }

      /** Forgets positions whose backoff is over and that were not used for MEMORY_TICKS. Call once per tick. */
      public void prune(int age) {
         this.entries.values().removeIf(entry -> entry[BLOCKED_UNTIL] <= age && age - entry[LAST_AGE] > MEMORY_TICKS);
      }

      public void clear() {
         this.entries.clear();
      }

      public int size() {
         return this.entries.size();
      }
   }

   /** Random delay in milliseconds for a range setting {low, high}; a fixed value (or an empty range) is rounded, never negative. */
   public static long rollDelayMs(double low, double high, DoubleSupplier random) {
      if (!(low < high)) {
         return Math.max(0L, Math.round(low));
      }
      return Math.max(0L, Math.round(low + (high - low) * random.getAsDouble()));
   }
}
