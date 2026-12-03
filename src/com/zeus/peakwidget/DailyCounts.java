package com.zeus.peakwidget;
import java.time.*;import java.time.temporal.ChronoUnit;import java.util.*;
final class DailyCounts {
 static int[] count(List<SessionLedger.Entry> entries,int days,ZoneId zone,LocalDate today){if(days<1||days>366)throw new IllegalArgumentException("Invalid day range");int[] out=new int[days];for(SessionLedger.Entry e:entries)if(e.counted&&e.ready>0){long age=ChronoUnit.DAYS.between(Instant.ofEpochMilli(e.ready).atZone(zone).toLocalDate(),today);if(age>=0&&age<days)out[days-1-(int)age]++;}return out;}
 private DailyCounts(){}
}
