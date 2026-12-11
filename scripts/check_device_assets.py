#!/usr/bin/env python3
"""Static portability/integrity checks; raster illustrations must remain approved originals."""
from pathlib import Path
import hashlib,json,struct,re
r=Path(__file__).resolve().parents[1];d=r/'shared/DeviceAppearanceKit/Sources/DeviceAppearanceKit/Resources/device-appearance';catalog=json.loads((d/'catalog.json').read_text());assert catalog['canvas']==[512,1024] and catalog['hardwareEditionRules']==[]
checks=0
for edition in catalog['editions']:
 p=d/edition['image'];data=p.read_bytes();assert hashlib.sha256(data).hexdigest()==edition['sha256'];assert data[:8]==b'\x89PNG\r\n\x1a\n' and struct.unpack('>II',data[16:24])==(512,1024) and data[25]==6;checks+=3
 icon=(d/edition['icon']).read_bytes();assert struct.unpack('>II',icon[16:24])==(192,192) and icon[25]==6;assert (d/edition['iconVector']).is_file();checks+=2
assert catalog['layers']['sculptedGlass']!=catalog['layers']['standardGlass'];checks+=1
java=(r/'src/com/zeus/peakwidget/DeviceAppearancePolicy.java').read_text();swift=(r/'shared/DeviceAppearanceKit/Sources/DeviceAppearanceKit/DeviceAppearance.swift').read_text();ids=['neutral']+[e['id'] for e in catalog['editions']]
assert re.search(r'IDS=\{([^}]+)',java).group(1).replace('"','').split(',')==ids;assert re.search(r'case (neutral[^\n]+)',swift).group(1).replace(' ','').split(',')==ids;checks+=2
source=(r/'src/com/zeus/peakwidget/DeviceEffectPreview.java').read_text();assert 'startForegroundService' not in source and 'sendLight' not in source and 'PeakService.request' not in source;checks+=1
print(f'PASS: {checks} approved-original, RGBA, dimensions, sculpted-glass, shared-identifier and local-renderer checks')
