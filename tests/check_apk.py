"""Check the compiled manifest rather than trusting source declarations alone."""
import os, re, subprocess, zipfile, xml.etree.ElementTree as ET
from pathlib import Path
version=ET.parse('AndroidManifest.xml').getroot().get('{http://schemas.android.com/apk/res/android}versionName')
apk=Path('dist/PeakWidget-'+version+'.apk')
with zipfile.ZipFile(apk) as z:
 assert 'classes.dex' in z.namelist()
 assert 'assets/THIRD_PARTY_NOTICES.txt' in z.namelist()
 assert not any(n.startswith('lib/') for n in z.namelist())
 for icon in ['pure','spectrum','thermal','smoked_glass','split','christmas']:
  for suffix in ['', '_mono']:
   assert any(n.endswith('/app_icon_'+icon+suffix+'.png') for n in z.namelist())
aapt=Path(os.environ['ANDROID_HOME'])/'build-tools/35.0.0/aapt'
out=subprocess.check_output([str(aapt),'dump','badging',str(apk)],text=True)
assert "sdkVersion:'31'" in out and "targetSdkVersion:'35'" in out
assert "provides-component:'app-widget'" in out
permissions=[line.split("'")[1] for line in out.splitlines() if line.startswith('uses-permission:')]
assert len(permissions)==13 and "android.permission.RECEIVE_BOOT_COMPLETED" in permissions and 'android.permission.VIBRATE' in permissions and 'android.permission.INTERNET' in permissions and 'android.permission.REQUEST_INSTALL_PACKAGES' in permissions and not any('LOCATION' in x for x in permissions)
assert 'android.permission.RECORD_AUDIO' in permissions and 'android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION' in permissions
assert "name='com.zeus.peakwidget'" in out
compiled=subprocess.check_output([str(aapt),'dump','xmltree',str(apk),'AndroidManifest.xml'],text=True)
receivers=re.findall(r'^      E: receiver[^\n]*\n(.*?)(?=^      E: |\Z)',compiled,re.M|re.S)
assert len(receivers)==4
for name in ('.PeakWidget','.PeakQuickWidget','.PeakVerticalWidget','.PeakCompactWidget'):
 receiver=next(block for block in receivers if '"'+name+'"' in block)
 assert 'android.appwidget.provider' in receiver
 assert re.search(r'android:exported\([^)]*\)=\(type 0x12\)0x0\b',receiver)
for width,kind in [(1,'vertical'),(2,'pair')]:
 info=subprocess.check_output([str(aapt),'dump','xmltree',str(apk),'res/xml/widget_'+kind+'_info.xml'],text=True)
 for attr,value in [('targetCellWidth',width),('targetCellHeight',1),('resizeMode',2),('updatePeriodMillis',0)]:
  assert re.search(r'android:'+attr+r'\([^)]*\)=\(type 0x1[01]\)0x'+str(value)+r'\b',info),attr
print('PASS: compiled private widget providers and one- and two-column resize metadata')
aliases=re.findall(r'^      E: activity-alias[^\n]*\n(.*?)(?=^      E: |\Z)',compiled,re.M|re.S)
assert len(aliases)==6
enabled=[]
for alias in aliases:
 name=re.search(r'android:name\([^)]*\)="([^"]+)"',alias).group(1)
 assert 'android:targetActivity' in alias and '".MainActivity"' in alias
 state=re.search(r'android:enabled\([^)]*\)=\(type 0x12\)0x([0-9a-f]+)',alias).group(1)
 if int(state,16):enabled.append(name)
assert enabled==['.LauncherSplit'],enabled
print('PASS: compiled APK metadata, dex, assets, permissions and widget')
