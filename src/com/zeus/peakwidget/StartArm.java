package com.zeus.peakwidget;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Optional two-tap state is scoped to one widget and its displayed device/selection. */
final class StartArm {
    static final long WINDOW_MS=3000;
    static long until(long now){return now+WINDOW_MS;}
    static boolean active(long now,long deadline){return deadline>0&&now<deadline&&deadline-now<=WINDOW_MS;}
    private final HashMap<Integer,Ticket> tickets=new HashMap<>();
    private static final class Ticket {final String selection;final long deadline;Ticket(String selection,long deadline){this.selection=selection;this.deadline=deadline;}}
    synchronized boolean active(int widget,String selection,long now){Ticket ticket=tickets.get(widget);return ticket!=null&&ticket.selection.equals(selection)&&active(now,ticket.deadline);}
    synchronized boolean tap(int widget,String selection,long now){
        boolean start=active(widget,selection,now);tickets.remove(widget);
        for(Iterator<Map.Entry<Integer,Ticket>> it=tickets.entrySet().iterator();it.hasNext();)if(!active(now,it.next().getValue().deadline))it.remove();
        if(!start){if(tickets.size()>=64)tickets.clear();tickets.put(widget,new Ticket(selection,until(now)));}return start;
    }
    synchronized void clear(int widget){tickets.remove(widget);}
    synchronized void clear(){tickets.clear();}
}
