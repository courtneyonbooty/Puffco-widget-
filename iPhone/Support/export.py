"""Snapshot the authorised Android build's palettes, curve templates and protocol identifiers."""
from pathlib import Path
import json, re
root=Path(__file__).resolve().parents[1]
src=root.parent/'src/com/zeus/peakwidget'
s=(src/'ThemeLibrary.java').read_text()
def array(key):
    return json.loads(re.search(r'\[\] '+key+' = (\{[^\n]+\})',s)[1].replace('{','[').replace('}',']'))
colours={}
for i,k in enumerate(array('NAMES')):
    colours[k]=['#%06x'%(array(t)[i]&0xffffff) for t in ('BG','SURFACE','FIELD','TEXT','SECONDARY','ACCENT')]
s=(src/'CurveProgram.java').read_text().split('static ArrayList<CurveProgram> presets()')[1]
def data(key):
    return json.loads(re.search(key+r'=(\{.*?\})(?=[,;][a-zA-Z])',s)[1].replace('{','[').replace('}',']'))
curves=[{'id':'builtin-'+id,'name':name,'points':[[t,round((n-32)*5/9,1)] for t,n in zip(ts,fs)],'hold':False} for name,id,ts,fs in zip(data('names'),data('keys'),data('times'),data('f'))]
s=(src/'Protocol.java').read_text()
service=dict(re.findall(r'(SERVICE|CMD|REPLY)="([a-f0-9-]+)"',s))
key=[int(x,16) for x in re.findall(r'0x([0-9a-fA-F]+)',s.split('byte[] key={')[1].split('};')[0])]
assert len(key)==16 and len(service)==3 and len(curves)==5 and len(colours)==28
(root/'Web/catalog.js').write_text('const catalog = '+json.dumps(dict(themes=colours,curves=curves,uuids=service,lorax=key),indent=2)+';\n')
