import xml.etree.ElementTree as E
from pathlib import Path
m=E.parse('AndroidManifest.xml').getroot(); a='{http://schemas.android.com/apk/res/android}'
p={v.get(a+'name') for v in m.findall('uses-permission')}
assert p=={'android.permission.INTERNET','android.permission.VIBRATE','android.permission.REQUEST_INSTALL_PACKAGES','android.permission.BLUETOOTH_SCAN','android.permission.BLUETOOTH_CONNECT','android.permission.FOREGROUND_SERVICE','android.permission.FOREGROUND_SERVICE_CONNECTED_DEVICE','android.permission.POST_NOTIFICATIONS','android.permission.WAKE_LOCK','android.permission.CAMERA','android.permission.RECORD_AUDIO','android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION'},p
app=m.find('application');assert app.get(a+'allowBackup')=='false'
assert app.get(a+'usesCleartextTraffic')=='false'
assert app.find('service').get(a+'exported')=='false'
assert app.find('receiver').get(a+'exported')=='false'
services={s.get(a+'name'):s for s in app.findall('service')}
assert services['.PeakService'].get(a+'foregroundServiceType')=='connectedDevice'
assert services['.MusicCaptureService'].get(a+'foregroundServiceType')=='mediaProjection'
assert all(s.get(a+'exported')=='false' for s in services.values())
assert m.find('uses-sdk').get(a+'targetSdkVersion')=='35'
assert app.find('activity').get(a+'exported')=='true'
provider=app.find('provider');assert provider.get(a+'exported')=='false' and provider.get(a+'grantUriPermissions')=='true'
print('PASS: manifest permission and component checks')

assert all(x.get(a+"exported")=="false" for x in app.findall("activity") if x.get(a+"name")!=".MainActivity")

receivers=app.findall('receiver')
assert {r.get(a+'name') for r in receivers}=={'.PeakWidget','.PeakQuickWidget'}
assert all(r.get(a+'exported')=='false' for r in receivers)
assert all(r.find('meta-data[@'+a+'name="android.appwidget.provider"]') is not None for r in receivers)
print('PASS: both widget receivers are private and declare provider metadata')
