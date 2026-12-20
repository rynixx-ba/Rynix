package com.zyrix.client.utils;

import com.zyrix.client.config.ConfigSetting;
import com.zyrix.client.utils.MinmaxEnumType;

public class PaletteBase extends ConfigSetting {
   @Override
   public MinmaxEnumType getSettingType() {
      return MinmaxEnumType.PALETTE;
   }

   public PaletteBase(String settingName, String description) {
      super(settingName, description);
   }
}
