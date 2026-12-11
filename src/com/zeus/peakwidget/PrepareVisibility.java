package com.zeus.peakwidget;

/** Keep the action discoverable while a connected profile is still loading. */
final class PrepareVisibility {
    static boolean show(boolean connected,boolean validDraft,boolean running,boolean preparing,boolean readable,boolean validProfile,boolean idle,boolean needed){
        if(!connected||!validDraft||running)return false;
        return preparing||!readable||!validProfile||!idle||needed;
    }
    private PrepareVisibility(){}
}
