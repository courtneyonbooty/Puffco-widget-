package com.zeus.peakwidget;
/** Display labels only. Never guesses a colour/edition from a serial number or address. */
final class DeviceLabel {
 static String title(boolean connected,String reported){return connected?readable(reported):"Disconnected";}
 static String live(boolean connected,String reported){return identified(connected,reported)?readable(reported):"";}
 static boolean identified(boolean connected,String reported){return connected&&reported!=null&&!ConnectionIndicator.cleanName(reported).isEmpty()&&!readable(reported).equals("Puffco device");}
 static String readable(String reported){String name=ConnectionIndicator.cleanName(reported);if(name.matches("(?i)(?:[0-9a-f]{2}[:-]){5}[0-9a-f]{2}")||name.matches("[0-9]{5,}"))return "Puffco device";
  name=name.replaceFirst("(?i)[\\s_#-]+\\(?[0-9a-f]{5,12}\\)?$","").replaceFirst("(?i)(peak\\s*pro|peak|proxy|pivot)[_ -]*[0-9a-f]{5,12}$","$1").trim();
  name=name.replaceFirst("(?i)^(?:puffco\\s+)?peak\\s*pro\\b","Puffco Peak Pro").replaceFirst("(?i)^(?:puffco\\s+)?peak\\b(?! Pro)","Puffco Peak").replaceFirst("(?i)^(?:puffco\\s+)?proxy\\b","Puffco Proxy").replaceFirst("(?i)^(?:puffco\\s+)?pivot\\b","Puffco Pivot");
  return name.isEmpty()?"Puffco device":name;
 }
 private DeviceLabel(){}
}
