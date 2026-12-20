package com.zyrix.kynex.render.font;

import com.google.gson.Gson;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.util.Identifier;

/**
 * Kynex render.font.Font port: MSDF atlas font (metrics from the Kynex JSONs,
 * texture via Minecraft's ResourceManager). yOrigin must be "top" exactly like
 * Kynex's atlases.
 */
public final class Font {
   private final Identifier texture;
   private final Atlas atlas;
   private final Int2ObjectOpenHashMap<Glyph> glyphs = new Int2ObjectOpenHashMap<>();
   private final Int2ObjectOpenHashMap<Bounds> uvs = new Int2ObjectOpenHashMap<>();
   private final Long2FloatOpenHashMap kerning = new Long2FloatOpenHashMap();

   private Font(Metrics metrics, Identifier texture, int fallbackCodepoint) {
      this.texture = texture;
      this.atlas = metrics.atlas;
      String type = this.atlas.type;
      if (("msdf".equals(type) || "mtsdf".equals(type)) && "top".equals(this.atlas.yOrigin)) {
         for (Glyph glyph : metrics.glyphs) {
            this.glyphs.put(glyph.unicode, glyph);
            if (glyph.atlasBounds != null) {
               this.uvs.put(glyph.unicode, this.normalized(glyph.atlasBounds));
            }
         }

         if (metrics.glyphs == null || metrics.glyphs.length == 0) {
            throw new IllegalStateException("Missing fallback glyph in " + texture);
         } else {
            // Icon atlases have no '?' (63); fall back to the first atlas glyph.
            this.glyphs.defaultReturnValue(this.glyphs.containsKey(fallbackCodepoint) ? this.glyphs.get(fallbackCodepoint) : metrics.glyphs[0]);
            if (metrics.kerning != null) {
               for (KerningPair pair : metrics.kerning) {
                  this.kerning.put(pairKey(pair.unicode1, pair.unicode2), pair.advance);
               }
            }
         }
      } else {
         throw new IllegalStateException("Expected a top-origin MSDF font atlas for " + texture);
      }
   }

   /** Loads a Kynex font ("fonts/comfortaa-bold", "icons/adin", ...) from the mod jar. */
   public static Font load(String name, int fallbackCodepoint) {
      String path = "/assets/packetfixer/" + name + ".json";
      Identifier texture = Identifier.of("packetfixer", name + ".png");

      try (InputStream stream = Font.class.getResourceAsStream(path)) {
         if (stream == null) {
            throw new IllegalStateException("Missing font metrics: " + path);
         } else {
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
               return new Font(new Gson().fromJson(reader, Metrics.class), texture, fallbackCodepoint);
            }
         }
      } catch (Exception exception) {
         throw new IllegalStateException("Cannot load font metrics: " + path, exception);
      }
   }

   /**
    * Loads a ported bottom-origin MSDF/MTSDF atlas from the zyrixclient
    * namespace (the icon fonts whose Kynex atlas PNGs are locked inside the
    * encrypted assets.bin). Bottom-origin plane/atlas bounds are flipped to
    * the top-origin convention this engine draws with.
    */
   public static Font loadAtlas(String name, int fallbackCodepoint) {
      String path = "/assets/zyrixclient/" + name + "/font.json";
      String fileName = name.substring(name.lastIndexOf('/') + 1);
      Identifier texture = Identifier.of("zyrixclient", "fonts/hud/" + fileName + "/font.png");

      try (InputStream stream = Font.class.getResourceAsStream(path)) {
         if (stream == null) {
            throw new IllegalStateException("Missing atlas metrics: " + path);
         } else {
            Metrics metrics;
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
               metrics = new Gson().fromJson(reader, Metrics.class);
            }

            if (!"bottom".equals(metrics.atlas.yOrigin)) {
               throw new IllegalStateException("Expected a bottom-origin atlas for " + path);
            } else {
               Font flipped = new Font(metrics.flip("packetfixer-flipped"), texture, fallbackCodepoint);
               return flipped;
            }
         }
      } catch (Exception exception) {
         throw new IllegalStateException("Cannot load atlas metrics: " + path, exception);
      }
   }

   /** Kynex font, or the ported atlas when the Kynex PNG is assets.bin-locked. */
   public static Font loadOr(String name, int fallbackCodepoint, String atlasName, int atlasFallbackCodepoint) {
      try {
         return load(name, fallbackCodepoint);
      } catch (IllegalStateException locked) {
         return loadAtlas(atlasName, atlasFallbackCodepoint);
      }
   }

   public Identifier texture() {
      return this.texture;
   }

   public float distanceRange() {
      return this.atlas.distanceRange;
   }

   public Glyph glyph(int codepoint) {
      return this.glyphs.get(codepoint);
   }

   /** True when the atlas actually contains this codepoint (not the fallback). */
   public boolean has(int codepoint) {
      return this.glyphs.containsKey(codepoint);
   }

   public float kerning(int previous, int current) {
      return this.kerning.isEmpty() ? 0.0F : this.kerning.get(pairKey(previous, current));
   }

   public Bounds uv(Glyph glyph) {
      return this.uvs.get(glyph.unicode());
   }

   private Bounds normalized(Bounds area) {
      return new Bounds(area.left / (float)this.atlas.width, area.top / (float)this.atlas.height, area.right / (float)this.atlas.width, area.bottom / (float)this.atlas.height);
   }

   private static long pairKey(int first, int second) {
      return (long)first << 32 | (long)second & 4294967295L;
   }

   public record Bounds(float left, float top, float right, float bottom) {
   }

   public record Glyph(int unicode, float advance, Bounds planeBounds, Bounds atlasBounds) {
   }

   private record Atlas(String type, float distanceRange, int width, int height, String yOrigin) {
   }

   private record KerningPair(int unicode1, int unicode2, float advance) {
   }

   private record Metrics(Atlas atlas, Glyph[] glyphs, KerningPair[] kerning) {
      /** Flips a bottom-origin atlas into top-origin plane + UV space. */
      Metrics flip(String namespace) {
         Atlas flippedAtlas = new Atlas(atlas.type, atlas.distanceRange, atlas.width, atlas.height, "top");
         Glyph[] flippedGlyphs = new Glyph[glyphs == null ? 0 : glyphs.length];

         for (int i = 0; i < flippedGlyphs.length; i++) {
            Glyph glyph = glyphs[i];
            Bounds plane = glyph.planeBounds == null
               ? null
               : new Bounds(glyph.planeBounds.left, -glyph.planeBounds.top, glyph.planeBounds.right, -glyph.planeBounds.bottom);
            Bounds atlasArea = glyph.atlasBounds == null
               ? null
               : new Bounds(
                  glyph.atlasBounds.left,
                  (float)atlas.height - glyph.atlasBounds.top,
                  glyph.atlasBounds.right,
                  (float)atlas.height - glyph.atlasBounds.bottom);
            flippedGlyphs[i] = new Glyph(glyph.unicode, glyph.advance, plane, atlasArea);
         }

         return new Metrics(flippedAtlas, flippedGlyphs, kerning);
      }
   }
}
