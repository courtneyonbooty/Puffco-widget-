package com.zeus.peakwidget;
import android.app.Activity;import android.content.Intent;import android.view.View;
final class TabMotion {
 static int index(String page){return "curves".equals(page)?1:"profiles".equals(page)?2:"analytics".equals(page)?3:"settings".equals(page)?4:0;}
 static void open(Activity a,Intent i,int from,int to,boolean finish){i.putExtra("_tab_from",from);a.startActivity(i);if(finish)a.finish();transition(a,from,to);}
 static void transition(Activity a,int from,int to){if(from==to||Store.prefs(a).getBoolean("reduced_motion",false)){a.overridePendingTransition(0,0);return;}a.overridePendingTransition(to>from?R.anim.tab_enter_right:R.anim.tab_enter_left,to>from?R.anim.tab_exit_left:R.anim.tab_exit_right);}
 static void page(Activity a,View outgoing,View incoming,int from,int to){if(from==to||Store.prefs(a).getBoolean("reduced_motion",false))return;int direction=to>from?1:-1;float distance=Math.max(incoming.getWidth(),a.getResources().getDisplayMetrics().widthPixels);incoming.setTranslationX(direction*distance);incoming.animate().translationX(0).setDuration(210).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();}
 private TabMotion(){}
}
