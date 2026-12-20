package com.zyrix.client.config;

import com.zyrix.client.ZyrixClient;
import com.zyrix.client.render.ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture;
import com.zyrix.client.render.TtfFont;
import com.zyrix.client.render.VertexTextureFont;
import com.zyrix.client.utils.AndroidCompat;
import java.io.InputStream;
import net.minecraft.client.util.math.MatrixStack;

public class ClientFonts {
   private final VertexTextureFont largeAltFallbackFont;
   private MatrixStack matrixStack = new MatrixStack();
   private VertexTextureFont smallTtfFont;
   private VertexTextureFont largeAltTtfFont;
   private final VertexTextureFont smallFont;
   private final VertexTextureFont largeFont;
   private VertexTextureFont largeTtfFont;
   /**
    * Android hardening: when AWT cannot rasterize fonts (headless-only mobile
    * JREs, e.g. Mojo/Pojav launchers), the legacy AWT glyph atlas is disabled
    * and the MSDF font (no AWT involved) becomes the only path.
    */
   private final boolean awtFontsOk;
   private boolean ttfFontsBroken;

   private void ensureTtfFontsLoaded() {
      if (this.largeTtfFont == null && !this.ttfFontsBroken) {
         try {
            this.largeTtfFont = new ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture(18.0F);
            this.largeAltTtfFont = new ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture(18.0F);
            this.smallTtfFont = new ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture(13.0F);
         } catch (Throwable t) {
            System.err.println("ZyrixClient: MSDF font unavailable (" + t + "), falling back to AWT atlas");
            this.ttfFontsBroken = true;
         }
      }
   }

   private InputStream openFontStream() {
      return ZyrixClient.class.getClassLoader().getResourceAsStream("assets/zyrixclient/font/font.ttf");
   }

   public VertexTextureFont getLargeFont() {
      if (TtfFont.TTF_ENABLED) {
         this.ensureTtfFontsLoaded();
         if (this.largeTtfFont != null) {
            return this.largeTtfFont;
         }
      }

      return this.largeFont != null ? this.largeFont : this.smallFont;
   }

   public MatrixStack getMatrixStack() {
      return this.matrixStack;
   }

   public VertexTextureFont getSmallFont() {
      if (TtfFont.TTF_ENABLED) {
         this.ensureTtfFontsLoaded();
         if (this.smallTtfFont != null) {
            return this.smallTtfFont;
         }
      }

      return this.smallFont != null ? this.smallFont : this.largeFont;
   }

   public VertexTextureFont getLargeAltFont() {
      if (TtfFont.TTF_ENABLED) {
         this.ensureTtfFontsLoaded();
         if (this.largeAltTtfFont != null) {
            return this.largeAltTtfFont;
         }
      }

      return this.largeAltFallbackFont != null ? this.largeAltFallbackFont : this.largeFont;
   }

   public void setMatrixStack(MatrixStack matrices) {
      this.matrixStack = matrices != null ? matrices : new MatrixStack();
   }

   private static VertexTextureFont newSafeFont(float size) {
      try {
         return new VertexTextureFont(null, size);
      } catch (Throwable t) {
         // Cannot happen: the constructor is fully guarded. Kept for safety.
         throw new IllegalStateException(t);
      }
   }

   public ClientFonts() {
      boolean ttfOk = false;
      VertexTextureFont large = null;
      VertexTextureFont largeAlt = null;
      VertexTextureFont small = null;

      // On Android launchers the MSDF font needs no AWT at all, so try it
      // first; the AWT atlas fonts are only used as a desktop fallback.
      if (TtfFont.TTF_ENABLED) {
         try {
            large = new ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture(18.0F);
            largeAlt = new ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture(18.0F);
            small = new ZyrixfontAbcdefghijklmnopqrstuvwxyzTexture(13.0F);
            ttfOk = true;
         } catch (Throwable t) {
            System.err.println("ZyrixClient: MSDF font init failed (" + t + "), falling back to AWT atlas");
         }
      }

      if (!ttfOk) {
         try {
            large = new VertexTextureFont(this.openFontStream(), 18.0F);
            largeAlt = new VertexTextureFont(this.openFontStream(), 18.0F, 1);
            small = new VertexTextureFont(this.openFontStream(), 13.0F, 1);
         } catch (Throwable t) {
            System.err.println("ZyrixClient: AWT font init failed (" + t + "), text rendering degraded");
         }
      }

      // Ultimate fallback: VertexTextureFont never throws once constructed, so
      // a null stream still yields a usable (estimated-metrics) font object.
      if (large == null) {
         large = newSafeFont(18.0F);
      }
      if (largeAlt == null) {
         largeAlt = newSafeFont(18.0F);
      }
      if (small == null) {
         small = newSafeFont(13.0F);
      }

      this.largeTtfFont = ttfOk ? large : null;
      this.largeAltTtfFont = ttfOk ? largeAlt : null;
      this.smallTtfFont = ttfOk ? small : null;
      this.largeFont = large;
      this.smallFont = small;
      this.largeAltFallbackFont = largeAlt;
      this.ttfFontsBroken = !ttfOk;
      this.awtFontsOk = AndroidCompat.isAwtFontsUsable();
      if (!this.awtFontsOk) {
         AndroidCompat.log("AWT fonts unavailable - using MSDF text rendering");
      }
   }
}
