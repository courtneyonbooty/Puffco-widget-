package com.zeus.peakwidget;
import android.content.Context;
import android.graphics.*;

/** Edition art only from current identity/manual choice, never from a Bluetooth nickname. */
final class DeviceGlyph {
    static Bitmap bitmap(Context c,Store.Snapshot snapshot){int size=Ui.dp(c,32);Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);if(!snapshot.connected)return b;Canvas canvas=new Canvas(b);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);ThemeSpec.Palette theme=Ui.colors(c);p.setColor(theme.bg);canvas.drawCircle(size/2f,size/2f,size*.49f,p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Ui.dp(c,1));p.setColor(theme.line);canvas.drawCircle(size/2f,size/2f,size*.48f,p);p.setStyle(Paint.Style.FILL);
        String edition=DeviceAppearance.edition(c,snapshot);if(!edition.equals("neutral")||snapshot.hardwareFamily.equals("peak_pro")){Bitmap icon=DeviceArt.bitmap(c,edition,true);p.setColorFilter(new PorterDuffColorFilter(theme.ink,PorterDuff.Mode.SRC_IN));float edge=Ui.dp(c,.65f);for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)if(dx!=0||dy!=0)canvas.drawBitmap(icon,null,new RectF(dx*edge,dy*edge,size+dx*edge,size+dy*edge),p);p.setColorFilter(null);canvas.drawBitmap(icon,null,new RectF(0,0,size,size),p);}else{p.setColor(theme.ink);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Ui.dp(c,1.5f));RectF device=new RectF(size*.35f,size*.18f,size*.65f,size*.82f);canvas.drawRoundRect(device,size*.08f,size*.08f,p);canvas.drawCircle(size*.5f,size*.68f,size*.025f,p);}return b;}
}
