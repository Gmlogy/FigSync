// src/main/java/com/zegoggles/smssync/activity/OnMenuKeyListener.java
package com.zegoggles.smssync.activity;

public interface OnMenuKeyListener {
    /**
     * Called by the hosting activity when the hardware menu key is pressed.
     * @return true if the event was handled, false otherwise.
     */
    boolean onMenuKeyPressed();
}