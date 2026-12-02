#!/usr/bin/env python3
"""Validate a signed APK and prepare a versioned download plus atomic update feed."""
import hashlib,json,os,re,shutil,subprocess,sys,xml.etree.ElementTree as ET
from pathlib import Path
from datetime import datetime,timezone
root=Path(__file__).resolve().parents[1]
sdk=Path(os.environ['ANDROID_HOME'])/'build-tools/35.0.0'
source_version=ET.parse(root/'AndroidManifest.xml').getroot().get('{http://schemas.android.com/apk/res/android}versionName')
apk=Path(sys.argv[1]).resolve() if len(sys.argv)>1 else root/('dist/PeakWidget-'+source_version+'.apk')
notes=(root/'updates/release-notes.txt').read_text().strip()
assert len(notes)<=6000
certs=subprocess.check_output([str(sdk/'apksigner'),'verify','--print-certs',str(apk)],text=True)
expected='c4054b83e857f2c1eccb2a43d315917ee708b2dc74aee09a46ce02cc4b9ee7bb'
assert 'certificate SHA-256 digest: '+expected in certs,'Unexpected app signing certificate'
badging=subprocess.check_output([str(sdk/'aapt'),'dump','badging',str(apk)],text=True)
m=re.search(r"package: name='([^']+)' versionCode='(\d+)' versionName='([^']+)'",badging)
assert m and m[1]=='com.zeus.peakwidget'
name=m[3];assert re.fullmatch(r'[A-Za-z0-9._-]+',name)
code=int(m[2]);assert code>0
manifest=ET.parse(root/'AndroidManifest.xml').getroot();a='{http://schemas.android.com/apk/res/android}'
assert code==int(manifest.get(a+'versionCode')) and name==manifest.get(a+'versionName'),'APK does not match source version'
data=apk.read_bytes();assert 0<len(data)<=25*1024*1024
filename='PeakWidget-'+name+'.apk'
(root/'downloads').mkdir(exist_ok=True);shutil.copyfile(apk,root/'downloads'/filename)
feed={'schemaVersion':1,'packageName':m[1],'versionCode':code,'versionName':name,'minSdk':31,'apkUrl':'https://raw.githubusercontent.com/courtneyonbooty/Puffco-widget-/main/downloads/'+filename,'sha256':hashlib.sha256(data).hexdigest(),'sizeBytes':len(data),'releaseNotes':notes,'publishedAt':datetime.now(timezone.utc).isoformat()}
(root/'updates/latest.json').write_text(json.dumps(feed,indent=2)+'\n')
print('Prepared',filename,'and updates/latest.json')
