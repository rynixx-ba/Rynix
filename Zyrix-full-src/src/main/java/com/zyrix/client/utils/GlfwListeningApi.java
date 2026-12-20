package com.zyrix.client.utils;

import com.zyrix.client.render.ListeningGlfw;

public interface GlfwListeningApi {
   boolean canGlfwListening(ListeningGlfw listeningGlfw);

   void handleListeningGlfw(ListeningGlfw listeningGlfw);
}
