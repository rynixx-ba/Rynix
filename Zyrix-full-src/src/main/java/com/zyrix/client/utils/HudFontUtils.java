package com.zyrix.client.utils;

import com.zyrix.client.ZyrixClient;
import com.zyrix.client.render.VertexTextureFont;

public final class HudFontUtils {
   private HudFontUtils() {
   }

   public static VertexTextureFont getLargeFont() {
      return ZyrixClient.fontManager.getLargeFont();
   }

   public static VertexTextureFont getLargeAltFont() {
      return ZyrixClient.fontManager.getLargeAltFont();
   }

   public static VertexTextureFont getSmallFont() {
      return ZyrixClient.fontManager.getSmallFont();
   }
}
