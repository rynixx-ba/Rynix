package com.zyrix.client.utils;

import com.zyrix.client.gui.VertexGuiUtils;
import com.zyrix.client.render.ZyrixRoundedUtils;
import com.zyrix.client.render.FlameZyrixUtils;
import com.zyrix.client.render.GhostBuilderUtils;
import com.zyrix.client.render.SamplerBuilderUtils;
import com.zyrix.client.render.TexBuilderUtils;
import com.zyrix.client.render.VertexBuilderUtils;

public class Utils170 {
   public static void update() {
      ZyrixRoundedUtils.updateRegisterBuild();
      VertexGuiUtils.updateTriangleFan();
      VertexBuilderUtils.updateRegisterBuild();
      FlameZyrixUtils.updateRegisterBuild();
      TexBuilderUtils.update();
      SamplerBuilderUtils.update();
      GhostBuilderUtils.update();
   }
}
