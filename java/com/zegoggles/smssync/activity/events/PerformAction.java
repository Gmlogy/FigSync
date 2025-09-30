package com.zegoggles.smssync.activity.events;

// This is a simple event class to signal that a user wants to perform an action.
public class PerformAction {

    public enum Actions {
        Backup,
        BackupSkip,
        Restore
    }

    public final Actions action;

    // The new, simpler constructor only takes the action.
    public PerformAction(Actions action) {
        this.action = action;
    }
}