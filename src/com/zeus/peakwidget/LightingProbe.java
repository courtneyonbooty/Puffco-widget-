package com.zeus.peakwidget;
/** Classifies only the beginning of a read-only lighting response; never admits writes. */
final class LightingProbe {
 static String describe(byte[] prefix) {
  if(prefix==null||prefix.length==0)return "Empty lighting response; device LED control unavailable";
  if(DeviceLights.supported(prefix))return "8-byte lighting format; live LED writes remain unverified";
  // A map header identifies a structured CBOR candidate, not a decoded or writable program.
  int first=prefix[0]&255;
  if((first>=0xa0&&first<=0xbb)||first==0xbf)return "Structured lighting program; live LED writes remain unverified";
  return "Unrecognised lighting format; device LED control unavailable";
 }
 private LightingProbe(){}
}
