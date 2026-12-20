package com.zyrix.client.utils;

import com.zyrix.client.config.ConfigSetting;
import com.zyrix.client.config.FriendNameStore;
import java.util.List;
import com.zyrix.client.utils.MinmaxEnumType;

public class FriendListBase extends ConfigSetting {
   public FriendListBase(String friendText, String description) {
      super(friendText, description);
   }

   public void handle(String friendText) {
      FriendNameStore.toggleFriend(friendText);
   }

   public void handleForString(String friendText) {
      FriendNameStore.removeFriend(friendText);
   }

   @Override
   public MinmaxEnumType getSettingType() {
      return MinmaxEnumType.FRIEND_LIST;
   }

   public boolean canFlag(String friendText) {
      return FriendNameStore.containsFriendIgnoreCase(friendText);
   }

   public List<String> getItems() {
      return FriendNameStore.getFriendNames();
   }

   public void handle3(String friendText) {
      FriendNameStore.addFriend(friendText);
   }

   public void update() {
      FriendNameStore.clearFriends();
   }
}
