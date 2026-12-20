import struct
import xml.etree.ElementTree as E
from pathlib import Path
m=E.parse('AndroidManifest.xml').getroot(); a='{http://schemas.android.com/apk/res/android}'
p={v.get(a+'name') for v in m.findall('uses-permission')}
assert p=={'android.permission.RECEIVE_BOOT_COMPLETED','android.permission.INTERNET','android.permission.VIBRATE','android.permission.REQUEST_INSTALL_PACKAGES','android.permission.BLUETOOTH_SCAN','android.permission.BLUETOOTH_CONNECT','android.permission.FOREGROUND_SERVICE','android.permission.FOREGROUND_SERVICE_CONNECTED_DEVICE','android.permission.POST_NOTIFICATIONS','android.permission.WAKE_LOCK','android.permission.CAMERA','android.permission.RECORD_AUDIO','android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION'},p
app=m.find('application');assert app.get(a+'allowBackup')=='false'
assert app.get(a+'usesCleartextTraffic')=='false'
assert app.find('service').get(a+'exported')=='false'
assert app.find('receiver').get(a+'exported')=='false'
services={s.get(a+'name'):s for s in app.findall('service')}
assert services['.PeakService'].get(a+'foregroundServiceType')=='connectedDevice'
assert services['.MusicCaptureService'].get(a+'foregroundServiceType')=='mediaProjection'
assert set(services)=={'.PeakService','.MusicCaptureService','.PeakTile','.BackupJob'}
for name,service in services.items():
    required={'.PeakTile':'android.permission.BIND_QUICK_SETTINGS_TILE','.BackupJob':'android.permission.BIND_JOB_SERVICE'}.get(name)
    assert service.get(a+'exported')==('true' if required else 'false')
    if required: assert service.get(a+'permission')==required
assert services['.PeakTile'].find("intent-filter/action").get(a+'name')=='android.service.quicksettings.action.QS_TILE'
assert m.find('uses-sdk').get(a+'targetSdkVersion')=='35'
assert app.find('activity').get(a+'exported')=='true'
provider=app.find('provider');assert provider.get(a+'exported')=='false' and provider.get(a+'grantUriPermissions')=='true'
print('PASS: manifest permission and component checks')

assert all(x.get(a+"exported")=="false" for x in app.findall("activity") if x.get(a+"name")!=".MainActivity")

receivers=app.findall('receiver')
assert {r.get(a+'name') for r in receivers}=={'.PeakWidget','.PeakQuickWidget','.PeakVerticalWidget','.PeakCompactWidget'}
assert all(r.get(a+'exported')=='false' for r in receivers)
assert all(r.find('meta-data[@'+a+'name="android.appwidget.provider"]') is not None for r in receivers)
vertical=next(r for r in receivers if r.get(a+'name')=='.PeakVerticalWidget')
assert vertical.find('meta-data').get(a+'resource')=='@xml/widget_vertical_info'
info=E.parse('res/xml/widget_vertical_info.xml').getroot()
assert info.get(a+'targetCellWidth')==info.get(a+'targetCellHeight')=='1'
assert info.get(a+'resizeMode')=='vertical' and info.get(a+'updatePeriodMillis')=='0'
assert info.get(a+'initialLayout')=='@layout/widget_vertical'
assert info.get(a+'previewLayout')=='@layout/widget_vertical_preview'
pair=next(r for r in receivers if r.get(a+'name')=='.PeakCompactWidget')
assert pair.find('meta-data').get(a+'resource')=='@xml/widget_pair_info'
info=E.parse('res/xml/widget_pair_info.xml').getroot()
assert info.get(a+'targetCellWidth')=='2' and info.get(a+'targetCellHeight')=='1'
assert info.get(a+'resizeMode')=='vertical' and info.get(a+'updatePeriodMillis')=='0'
assert info.get(a+'initialLayout')=='@layout/widget_pair_short'
assert info.get(a+'previewLayout')=='@layout/widget_pair_preview'
print('PASS: four private widget providers with one- and two-column picker entries')

aliases=app.findall('activity-alias')
expected_icons={'.LauncherPure':'pure','.LauncherSpectrum':'spectrum','.LauncherThermal':'thermal','.LauncherSmokedGlass':'smoked_glass','.LauncherSplit':'split','.LauncherChristmas':'christmas'}
assert {x.get(a+'name') for x in aliases}==set(expected_icons)
assert [x.get(a+'name') for x in aliases if x.get(a+'enabled')=='true']==['.LauncherSplit']
main=app.find('activity[@'+a+'name=".MainActivity"]')
assert main is not None and main.get(a+'enabled','true')=='true' and len(main.findall('intent-filter'))==1
assert [tag.get(a+'name') for tag in main.findall('intent-filter/action')]==['android.service.quicksettings.action.QS_TILE_PREFERENCES']
assert [tag.get(a+'name') for tag in main.findall('intent-filter/category')]==['android.intent.category.DEFAULT']
for alias in aliases:
 assert alias.get(a+'targetActivity')=='.MainActivity' and alias.get(a+'exported')=='true'
 assert alias.get(a+'label')=='Puffco+'
 icon=expected_icons[alias.get(a+'name')]
 assert alias.get(a+'icon')=='@mipmap/ic_launcher_'+icon
 intent=alias.find('intent-filter')
 assert intent.find('action').get(a+'name')=='android.intent.action.MAIN'
 assert intent.find('category').get(a+'name')=='android.intent.category.LAUNCHER'
 resource=E.parse('res/mipmap-anydpi-v26/ic_launcher_'+icon+'.xml').getroot()
 assert resource.tag=='adaptive-icon'
 for tag in ['foreground','monochrome']:
  filename=resource.find(tag).get(a+'drawable').replace('@drawable/','')
  inset=E.parse(Path('res/drawable')/(filename+'.xml')).getroot()
  assert inset.tag=='inset' and inset.get(a+'inset')=='10%'
  filename=inset.get(a+'drawable').replace('@drawable/','')
  image=Path('res/drawable-nodpi')/(filename+'.png')
  data=image.read_bytes()
  assert data[:8]==b'\x89PNG\r\n\x1a\n' and struct.unpack('>II',data[16:24])==(512,512)
assert E.parse('res/mipmap-anydpi-v26/ic_launcher.xml').getroot().find('foreground').get(a+'drawable')=='@drawable/app_icon_split_foreground'
assert app.find('activity[@'+a+'name=".AppIconPickerActivity"]').get(a+'exported')=='false'
print('PASS: six adaptive launcher icons, monochrome layers, private picker and Split default')
