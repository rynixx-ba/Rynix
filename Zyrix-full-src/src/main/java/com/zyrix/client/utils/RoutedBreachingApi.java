package com.zyrix.client.utils;
import com.zyrix.client.utils.AnchorRoutePlanner;
import com.zyrix.client.utils.PlayerCombatState;

public interface RoutedBreachingApi {
   float getRemainingRouteHp();

   double getEstimatedTicksRemaining();

   int getMaxDrop();

   AnchorRoutePlanner.Mode getRouteMode();

   int getTimeUnreachable();

   PlayerCombatState getImmuneFire();
}
