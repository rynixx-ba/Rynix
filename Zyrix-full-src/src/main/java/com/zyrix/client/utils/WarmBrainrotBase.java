package com.zyrix.client.utils;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import com.zyrix.client.utils.ZyrixclientWarm;
import com.zyrix.client.utils.LatheLoft;
import com.zyrix.client.utils.PoseProgress;
import com.zyrix.client.utils.ForeShinScale;

public abstract class WarmBrainrotBase {
   private volatile ZyrixclientWarm classZyrixclientWarm;
   private final AtomicBoolean atomicBoolean = new AtomicBoolean();
   private volatile ZyrixclientWarm classZyrixclient;
   private volatile ZyrixclientWarm classThrowableThread;
   private volatile Throwable throwable;
   private static final ExecutorService threadExecutor = Executors.newSingleThreadExecutor(runnable -> {
      Thread thread = new Thread(runnable, "zyrix-brainrot-warm");
      thread.setDaemon(true);
      thread.setPriority(1);
      return thread;
   });

   public abstract String formatTungDinString();

   public float getAmount(ZyrixclientWarm zyrixclientWarm) {
      return zyrixclientWarm.zyrixclientWarmAmount + 0.42F * (zyrixclientWarm.boundsMaxY - zyrixclientWarm.zyrixclientWarmAmount);
   }

   public String formatNoteBlock() {
      return null;
   }

   public final ZyrixclientWarm getClassThrowableThread() {
      return this.classThrowableThread;
   }

   public final Throwable getThrowable() {
      return this.throwable;
   }

   public abstract String formatTungDin();

   public final synchronized ZyrixclientWarm getClassClassZyrixclientWarm() {
      if (this.classZyrixclientWarm == null) {
         this.classZyrixclientWarm = this.getClassForFloatIntArray(1.0F, null);
      }

      return this.classZyrixclientWarm;
   }

   public int getValue() {
      return 1;
   }

   protected abstract void handleShinFoot(LatheLoft latheLoft);

   public final synchronized ZyrixclientWarm getZyrixclient() {
      if (this.classZyrixclient == null) {
         this.classZyrixclient = this.getClassForFloatIntArray(0.5F, this.getClassClassZyrixclientWarm().zyrixclientValues);
      }

      return this.classZyrixclient;
   }

   public final ZyrixclientWarm getClassZyrixclient() {
      return this.classZyrixclient;
   }

   public float getAmountFloat() {
      return 1.0F;
   }

   public abstract void handleShinProgress(PoseProgress poseProgress, ForeShinScale ifAbsent);

   protected int getValueInt() {
      return 512;
   }

   private ZyrixclientWarm getClassForFloatIntArray(float classValue, int[] classValues) {
      LatheLoft latheLoft = new LatheLoft(this.getValueInt(), this.getValueInt(), classValue, classValues != null);
      this.handleShinFoot(latheLoft);
      return latheLoft.getMax(this.formatTungDin(), classValues);
   }

   public final void updateThrowableThread() {
      if (this.classThrowableThread == null && this.throwable == null && this.atomicBoolean.compareAndSet(false, true)) {
         threadExecutor.execute(() -> {
            try {
               this.getZyrixclientClassThrowableThread();
            } catch (Throwable e) {
               this.throwable = e;
            }
         });
      }
   }

   public final synchronized ZyrixclientWarm getZyrixclientClassThrowableThread() {
      if (this.classThrowableThread == null) {
         this.getZyrixclient();
         this.classThrowableThread = this.getClassForFloatIntArray(0.25F, this.getClassClassZyrixclientWarm().zyrixclientValues);
      }

      return this.classThrowableThread;
   }

   public final ZyrixclientWarm getClassZyrixclientWarm() {
      return this.classZyrixclientWarm;
   }
}
