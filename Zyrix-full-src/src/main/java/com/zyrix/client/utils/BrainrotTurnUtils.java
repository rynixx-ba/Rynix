package com.zyrix.client.utils;

import java.util.List;
import com.zyrix.client.utils.WarmBrainrotBase;
import com.zyrix.client.utils.TungPupil;
import com.zyrix.client.utils.ShinThigh;
import com.zyrix.client.utils.LidBombardiro;
import com.zyrix.client.utils.SloshFore;
import com.zyrix.client.utils.BrrFore;
import com.zyrix.client.utils.ArmTrunk;
import com.zyrix.client.utils.EarChimpanzini;
import com.zyrix.client.utils.TailKatana;
import com.zyrix.client.utils.FingerClaw;
import com.zyrix.client.utils.FootBombombini;
import com.zyrix.client.utils.AmbalabuBoneca;
import com.zyrix.client.utils.LidRing;
import com.zyrix.client.utils.ShinFoot;
import com.zyrix.client.utils.TailFore;
import com.zyrix.client.utils.LegBurbaloni;
import com.zyrix.client.utils.ForeShinConst;
import com.zyrix.client.utils.CrownFore;
import com.zyrix.client.utils.ShinEar;
import com.zyrix.client.utils.TailEar;
import com.zyrix.client.utils.DinFore;
import com.zyrix.client.utils.DolfinitaBananita;

public final class BrainrotTurnUtils {
   public static final List<WarmBrainrotBase> BRAINROT_TURN_ITEMS = List.of(
      new TungPupil(),
      new ShinThigh(),
      new LidBombardiro(),
      new SloshFore(),
      new BrrFore(),
      new ArmTrunk(),
      new EarChimpanzini(),
      new TailKatana(),
      new FingerClaw(),
      new FootBombombini(),
      new AmbalabuBoneca(),
      new LidRing(),
      new ShinFoot(),
      new TailFore(),
      new LegBurbaloni(),
      new ForeShinConst(),
      new CrownFore(),
      new ShinEar(),
      new TailEar(),
      new DinFore(),
      new DolfinitaBananita()
   );

   public static String[] getBrainrotTurn() {
      String[] strings = new String[BRAINROT_TURN_ITEMS.size()];

      for (int i = 0; i < strings.length; i++) {
         strings[i] = BRAINROT_TURN_ITEMS.get(i).formatTungDinString();
      }

      return strings;
   }

   private BrainrotTurnUtils() {
   }

   public static int getBrainrotTurn(String brainrotTurnText) {
      for (int i = 0; i < BRAINROT_TURN_ITEMS.size(); i++) {
         if (BRAINROT_TURN_ITEMS.get(i).formatTungDinString().equals(brainrotTurnText)) {
            return i;
         }
      }

      return -1;
   }
}
