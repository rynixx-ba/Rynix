package com.zyrix.client.render;

import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

final class SchemZyrix implements AutoCloseable {
   BufferGpu zyrixSchemOverlay;
   int visitedChunkCount;
   final int matrixStackValue;
   int bufferCloseValue;
   int[] intArray;
   BufferGpu zyrixSchemGhostChest;
   BufferGpu zyrixSchemOutline;
   double distanceSq;
   final long longValue;
   private static final int[] schemZyrixTable = new int[0];
   long[] longArray;
   int chunkArrayCount;
   final int arrayHashValue;
   int[] hashOpenTable;
   final int schemZyrixValue;
   boolean fmsRebuildActive;
   byte[] unpackExtraTable;
   private static final byte[] table = new byte[0];
   int fmsRebuildCount;
   boolean chunkArrayActive;
   boolean hashOpenActive;
   final Box box;
   final BufferGpu[] transformsDynamicBufferGpus;
   int schemZyrixCount;
   static final long[] chunkArrayTable = new long[0];
   int chunkArrayRebuiltCount;
   int arrayHashCount;

   BufferGpu getSchemOverlay() {
      if (this.zyrixSchemOverlay == null) {
         this.zyrixSchemOverlay = new BufferGpu("zyrix_schem_overlay");
      }

      return this.zyrixSchemOverlay;
   }

   double getAmount(double schemZyrixValue, double schemZyrixValue2, double schemZyrixValue3) {
      double schemZyrixFactor = this.schemZyrixValue + 8.0 - schemZyrixValue;
      double schemZyrixFactor2 = this.matrixStackValue + 8.0 - schemZyrixValue2;
      double schemZyrixFactor3 = this.arrayHashValue + 8.0 - schemZyrixValue3;
      return schemZyrixFactor * schemZyrixFactor + schemZyrixFactor2 * schemZyrixFactor2 + schemZyrixFactor3 * schemZyrixFactor3;
   }

   @Override
   public void close() {
      for (int i = 0; i < this.transformsDynamicBufferGpus.length; i++) {
         if (this.transformsDynamicBufferGpus[i] != null) {
            this.transformsDynamicBufferGpus[i].close();
            this.transformsDynamicBufferGpus[i] = null;
         }
      }

      if (this.zyrixSchemGhostChest != null) {
         this.zyrixSchemGhostChest.close();
         this.zyrixSchemGhostChest = null;
      }

      if (this.zyrixSchemOverlay != null) {
         this.zyrixSchemOverlay.close();
         this.zyrixSchemOverlay = null;
      }

      if (this.zyrixSchemOutline != null) {
         this.zyrixSchemOutline.close();
         this.zyrixSchemOutline = null;
      }
   }

   BufferGpu getGhostSchem() {
      if (this.zyrixSchemGhostChest == null) {
         this.zyrixSchemGhostChest = new BufferGpu("zyrix_schem_ghost_chest");
      }

      return this.zyrixSchemGhostChest;
   }

   BufferGpu getGpusTransforms(BlockRenderLayer blockRenderLayer) {
      int ordinal = blockRenderLayer.ordinal();
      BufferGpu gpusTransforms = this.transformsDynamicBufferGpus[ordinal];
      if (gpusTransforms == null) {
         gpusTransforms = new BufferGpu("zyrix_schem_ghost_" + blockRenderLayer.getName());
         this.transformsDynamicBufferGpus[ordinal] = gpusTransforms;
      }

      return gpusTransforms;
   }

   SchemZyrix(long longValue, int value, int value2, int value3) {
      this.hashOpenTable = schemZyrixTable;
      this.unpackExtraTable = table;
      this.intArray = schemZyrixTable;
      this.longArray = chunkArrayTable;
      this.hashOpenActive = true;
      this.transformsDynamicBufferGpus = new BufferGpu[BlockRenderLayer.values().length];
      this.longValue = longValue;
      this.schemZyrixValue = value;
      this.matrixStackValue = value2;
      this.arrayHashValue = value3;
      this.box = new Box(value, value2, value3, value + 16, value2 + 16, value3 + 16);
   }

   static long getTime(int schemZyrixValue, int schemZyrixValue2, int schemZyrixValue3) {
      return BlockPos.asLong(schemZyrixValue >> 4, schemZyrixValue2 >> 4, schemZyrixValue3 >> 4);
   }

   boolean isSchemZyrix() {
      for (BufferGpu bufferGpu : this.transformsDynamicBufferGpus) {
         if (bufferGpu != null && !bufferGpu.isBuffer()) {
            return false;
         }
      }

      return this.zyrixSchemGhostChest != null && !this.zyrixSchemGhostChest.isBuffer()
         ? false
         : (this.zyrixSchemOverlay == null || this.zyrixSchemOverlay.isBuffer()) && (this.zyrixSchemOutline == null || this.zyrixSchemOutline.isBuffer());
   }

   BufferGpu getSchemOutline() {
      if (this.zyrixSchemOutline == null) {
         this.zyrixSchemOutline = new BufferGpu("zyrix_schem_outline");
      }

      return this.zyrixSchemOutline;
   }
}
