package com.zyrix.client.utils;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import com.zyrix.client.utils.WarmBrainrotBase;
import com.zyrix.client.utils.ZyrixclientWarm;

public final class TextureZyrixclientUtils {
   private static final Map<String, Identifier> ZYRIXCLIENT_MAP = new HashMap<>();

   public static Identifier getZyrixclientTexture(WarmBrainrotBase warmBrainrotBase, ZyrixclientWarm zyrixclientWarm) {
      Identifier zyrixclient_map = ZYRIXCLIENT_MAP.get(warmBrainrotBase.formatTungDin());
      if (zyrixclient_map != null) {
         return zyrixclient_map;
      } else {
         Identifier zyrixclientTexture = Identifier.of("zyrixclient", "brainrot/" + warmBrainrotBase.formatTungDin());
         NativeImage nativeImage = new NativeImage(zyrixclientWarm.zyrixclientValue, zyrixclientWarm.zyrixclientTextureValue, false);
         int[] zyrixclientValues = zyrixclientWarm.zyrixclientValues;

         for (int i = 0; i < zyrixclientWarm.zyrixclientTextureValue; i++) {
            for (int j = 0; j < zyrixclientWarm.zyrixclientValue; j++) {
               nativeImage.setColorArgb(j, i, zyrixclientValues[i * zyrixclientWarm.zyrixclientValue + j]);
            }
         }

         String zyrixclientTextureText = "zyrix_brainrot_" + warmBrainrotBase.formatTungDin();
         MinecraftClient.getInstance().getTextureManager().registerTexture(zyrixclientTexture, new NativeImageBackedTexture(() -> zyrixclientTextureText, nativeImage));
         ZYRIXCLIENT_MAP.put(warmBrainrotBase.formatTungDin(), zyrixclientTexture);
         return zyrixclientTexture;
      }
   }

   private TextureZyrixclientUtils() {
   }
}
