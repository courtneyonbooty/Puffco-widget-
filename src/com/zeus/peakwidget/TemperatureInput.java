package com.zeus.peakwidget;
import android.text.InputFilter;
import android.widget.EditText;
import java.util.Locale;
/** Display/input precision only: repeated unit changes never round stored curves. */
final class TemperatureInput {
 static String display(double value){return String.format(Locale.US,"%.1f",value);}
 static void apply(EditText field){
  field.setFilters(new InputFilter[]{(source,start,end,dest,dstart,dend)->{
   String inserted=source.subSequence(start,end).toString().replace(',','.');
   String result=dest.subSequence(0,dstart).toString()+inserted+dest.subSequence(dend,dest.length());
   if(!result.matches("[0-9]{0,3}(\\.[0-9]?)?"))return dest.subSequence(dstart,dend);
   return inserted.equals(source.subSequence(start,end).toString())?null:inserted;
  }});
 }
 private TemperatureInput(){}
}
