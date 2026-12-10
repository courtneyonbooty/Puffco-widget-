"""Check the compiled manifest rather than trusting source declarations alone."""
import os, subprocess, zipfile, xml.etree.ElementTree as ET
from pathlib import Path
version=ET.parse('AndroidManifest.xml').getroot().get('{http://schemas.android.com/apk/res/android}versionName')
apk=Path('dist/PeakWidget-'+version+'.apk')
with zipfile.ZipFile(apk) as z:
 assert 'classes.dex' in z.namelist()
 assert 'assets/THIRD_PARTY_NOTICES.txt' in z.namelist()
 assert not any(n.startswith('lib/') for n in z.namelist())
aapt=Path(os.environ['ANDROID_HOME'])/'build-tools/35.0.0/aapt'
out=subprocess.check_output([str(aapt),'dump','badging',str(apk)],text=True)
assert "sdkVersion:'31'" in out and "targetSdkVersion:'35'" in out
assert "provides-component:'app-widget'" in out
permissions=[line.split("'")[1] for line in out.splitlines() if line.startswith('uses-permission:')]
assert len(permissions)==12 and 'android.permission.VIBRATE' in permissions and 'android.permission.INTERNET' in permissions and 'android.permission.REQUEST_INSTALL_PACKAGES' in permissions and not any('LOCATION' in x for x in permissions)
assert 'android.permission.RECORD_AUDIO' in permissions and 'android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION' in permissions
assert "name='com.zeus.peakwidget'" in out
print('PASS: compiled APK metadata, dex, assets, permissions and widget')
