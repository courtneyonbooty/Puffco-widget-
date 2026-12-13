package com.zeus.peakwidget;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.FrameLayout;

/** Only the scrollable panel moves. Both panels share a clock and the same pixel boundary. */
final class AnalyticsPager extends FrameLayout {
    private ValueAnimator slide;
    private View active;

    AnalyticsPager(Context context) {
        super(context);
        setClipChildren(true);
        setClipToPadding(true);
    }

    void show(View incoming, int from, int to) {
        settle();
        View outgoing=active;
        active=incoming;
        addView(incoming,new LayoutParams(LayoutParams.MATCH_PARENT,LayoutParams.MATCH_PARENT));
        int width=getWidth();
        if(outgoing==null||from<0||to<0||from==to||width==0||AppVisuals.reduced(getContext())){
            if(outgoing!=null)removeView(outgoing);
            return;
        }
        int distance=to>from?width:-width;
        if(getLayoutDirection()==View.LAYOUT_DIRECTION_RTL)distance=-distance;
        final int travel=distance;
        outgoing.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        incoming.setTranslationX(travel);
        // Start once the incoming view has been measured, so expensive layout cannot
        // eat the first frames or flash the destination at its final position.
        slide=ValueAnimator.ofFloat(0f,1f);
        slide.setDuration(210);
        slide.setInterpolator(AnimationUtils.loadInterpolator(getContext(),android.R.interpolator.fast_out_slow_in));
        slide.addUpdateListener(animation->{
            int offset=Math.round(travel*animation.getAnimatedFraction());
            outgoing.setTranslationX(-offset);
            incoming.setTranslationX(travel-offset);
        });
        slide.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator animation){
                if(animation==slide)finishSlide();
            }
        });
        final ValueAnimator start=slide;
        incoming.addOnLayoutChangeListener(new OnLayoutChangeListener(){
            @Override public void onLayoutChange(View v,int l,int t,int r,int b,int l0,int t0,int r0,int b0){
                v.removeOnLayoutChangeListener(this);
                if(start==slide)start.start();
            }
        });
    }

    private void finishSlide(){
        slide=null;
        active.setTranslationX(0);
        for(int i=getChildCount()-1;i>=0;i--){
            if(getChildAt(i)!=active)removeViewAt(i);
        }
    }
    void settle(){
        if(slide==null)return;
        ValueAnimator running=slide;
        finishSlide();
        running.cancel();
    }
    boolean sliding(){return slide!=null;}
    @Override public boolean dispatchTouchEvent(MotionEvent event){
        return sliding()||super.dispatchTouchEvent(event);
    }
    @Override protected void onDetachedFromWindow(){
        settle();
        super.onDetachedFromWindow();
    }
}
