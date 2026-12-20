package com.zyrix.client.categories.misc;

import com.zyrix.client.config.ConfigSetting;
import com.zyrix.client.config.RadioSetting;
import ai.auth.Module;
import com.zyrix.client.utils.IconsPngType;
public class ZyrixRadio extends Module {
   private final RadioSetting radioBase = new RadioSetting("Stations", "Staff playlists. Pick a station to open it.");

   @Override
   public void syncSettingHandlers() {
      this.radioBase.setSelectedStationKey("");
      super.syncSettingHandlers();
   }

   public ZyrixRadio() {
      super("Zyrix Radio", IconsPngType.MISC);
      this.addSettings(new ConfigSetting[]{this.radioBase});
   }
}
