package com.zeus.peakwidget;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

/** Natural text sizing, aligned text slots and equal card heights in each row. */
final class GalleryRow extends AppVisuals.Column {
    static final String CARD="gallery-card",TITLE="gallery-title",DETAIL="gallery-detail";
    GalleryRow(Context context){super(context);setOrientation(HORIZONTAL);setGravity(Gravity.TOP);setTag("gallery-row");}
    static <T extends View> T slot(T view,String role){view.setTag(role);return view;}
    private View findSlot(View card,String role){if(card instanceof ViewGroup){ViewGroup group=(ViewGroup)card;for(int i=0;i<group.getChildCount();i++){View child=group.getChildAt(i);if(role.equals(child.getTag()))return child;}}return null;}
    @Override protected void onMeasure(int widthSpec,int heightSpec){
        // Reset before measuring so a narrower or larger-font layout can also
        // return to its compact size. This does not request another layout pass.
        for(int i=0;i<getChildCount();i++){
            View card=getChildAt(i);if(!CARD.equals(card.getTag()))continue;
            for(String role:new String[]{TITLE,DETAIL}){View text=findSlot(card,role);if(text!=null){text.getLayoutParams().height=ViewGroup.LayoutParams.WRAP_CONTENT;text.forceLayout();}}
            card.forceLayout();
        }
        super.onMeasure(widthSpec,heightSpec);
        boolean aligned=false;
        for(String role:new String[]{TITLE,DETAIL}){
            int tallest=0;
            for(int i=0;i<getChildCount();i++){View text=findSlot(getChildAt(i),role);if(text!=null)tallest=Math.max(tallest,text.getMeasuredHeight());}
            for(int i=0;i<getChildCount();i++){View card=getChildAt(i),text=findSlot(card,role);if(text!=null&&text.getMeasuredHeight()!=tallest){text.getLayoutParams().height=tallest;text.forceLayout();card.forceLayout();aligned=true;}}
        }
        if(aligned)super.onMeasure(widthSpec,heightSpec);
        int rowHeight=getMeasuredHeight()-getPaddingTop()-getPaddingBottom();
        for(int i=0;i<getChildCount();i++){
            View card=getChildAt(i);if(!CARD.equals(card.getTag())||card.getVisibility()==GONE)continue;
            LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)card.getLayoutParams();
            int height=Math.max(0,rowHeight-lp.topMargin-lp.bottomMargin);
            card.measure(MeasureSpec.makeMeasureSpec(card.getMeasuredWidth(),MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(height,MeasureSpec.EXACTLY));
        }
    }
    static int columns(float availableDp,float fontScale,int maximum,float minimumCardDp){
        float minimum=minimumCardDp*Math.max(1,fontScale);
        return Math.max(1,Math.min(maximum,(int)(Math.max(1,availableDp)/(minimum+6))));
    }
}
