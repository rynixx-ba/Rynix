package com.zyrix.kynex.render;

import com.zyrix.kynex.util.Colors;

/** Kynex render.Style port: fill + stroke + outline + edge mode. */
public record Style(int fill, int stroke, float strokeWidth, int outline, float outlineWidth, Edges edges) {
   public static final Style EMPTY = new Style(0, 0, 0.0F, 0, 0.0F, Edges.FULL);

   public static Style fill(int fill) {
      return new Style(fill, 0, 0.0F, 0, 0.0F, Edges.FULL);
   }

   public static Style stroke(int stroke, float strokeWidth) {
      return new Style(0, stroke, strokeWidth, 0, 0.0F, Edges.FULL);
   }

   public Style withFill(int fill) {
      return new Style(fill, this.stroke, this.strokeWidth, this.outline, this.outlineWidth, this.edges);
   }

   public Style withOutline(int outline, float outlineWidth) {
      return new Style(this.fill, this.stroke, this.strokeWidth, outline, outlineWidth, this.edges);
   }

   public Style withEdges(Edges edges) {
      return new Style(this.fill, this.stroke, this.strokeWidth, this.outline, this.outlineWidth, edges);
   }

   public Style scaled(float scale) {
      return new Style(this.fill, this.stroke, this.strokeWidth * scale, this.outline, this.outlineWidth * scale, this.edges);
   }

   public boolean hasFill() {
      return !Colors.transparent(this.fill);
   }

   public boolean hasStroke() {
      return !Colors.transparent(this.stroke) && this.strokeWidth > 0.0F;
   }

   public boolean hasOutline() {
      return this.hasStroke() && !Colors.transparent(this.outline) && this.outlineWidth > this.strokeWidth;
   }

   public float widestStroke() {
      return this.hasOutline() ? this.outlineWidth : (this.hasStroke() ? this.strokeWidth : 0.0F);
   }
}
