package com.zyrix.client.utils;

public final class AmountsUtils {
   private static final double MOVEMENT_THRESHOLD = 0.4;

   private AmountsUtils() {
   }

   public static int[] getValues(int strafe, int forward, float cameraYaw, float serverYaw) {
      if (strafe == 0 && forward == 0) {
         return new int[]{0, 0};
      }

      double[] desired = getAmounts(strafe, forward, cameraYaw);
      double len = Math.hypot(desired[0], desired[1]);
      if (len < 1.0E-9) {
         return new int[]{0, 0};
      }

      double dx = desired[0] / len;
      double dz = desired[1] / len;

      double srvRad = Math.toRadians(serverYaw);
      double sinS = Math.sin(srvRad);
      double cosS = Math.cos(srvRad);

      double forwardProjection = dx * (-sinS) + dz * cosS;
      double leftProjection = dx * cosS + dz * sinS;

      int outForward = (forwardProjection >= MOVEMENT_THRESHOLD ? 1 : 0) - (forwardProjection <= -MOVEMENT_THRESHOLD ? 1 : 0);
      int outStrafe = (leftProjection >= MOVEMENT_THRESHOLD ? 1 : 0) - (leftProjection <= -MOVEMENT_THRESHOLD ? 1 : 0);
      return new int[]{outStrafe, outForward};
   }

   static double[] getAmounts(double strafe, double forward, float degrees) {
      double angle = Math.toRadians(degrees);
      double sin = Math.sin(angle);
      double cos = Math.cos(angle);
      return new double[]{strafe * cos - forward * sin, forward * cos + strafe * sin};
   }
}
