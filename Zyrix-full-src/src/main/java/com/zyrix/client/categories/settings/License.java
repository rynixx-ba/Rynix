package com.zyrix.client.categories.settings;

import com.zyrix.client.config.ConfigSetting;
import com.zyrix.client.gui.ButtonBase;
import com.zyrix.client.gui.ZyrixLicense;
import net.minecraft.client.MinecraftClient;
import ai.auth.LicenseRuntime;
import ai.auth.Module;
import com.zyrix.client.utils.IconsPngType;

public class License extends Module {

   public License() {
      super("License", IconsPngType.SETTING);
      this.addSettings(new ConfigSetting[]{new ButtonBase("License status", "Open the license panel", "View License", () -> {
         MinecraftClient instance = MinecraftClient.getInstance();
         instance.setScreen(new ZyrixLicense(instance.currentScreen));
      }).getSupplier(LicenseRuntime::getLicenseOwnerLabel).getSupplierForSupplier(() -> -12922502)});
   }

   @Override
   public boolean isHiddenModule() {
      return true;
   }
}
