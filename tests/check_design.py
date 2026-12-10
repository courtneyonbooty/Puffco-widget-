from pathlib import Path
import re,xml.etree.ElementTree as ET
source=Path('src/com/zeus/peakwidget/ThemeSpec.java').read_text()
def luminance(rgb):
 values=[]
 for shift in (16,8,0):
  c=((rgb>>shift)&255)/255
  values.append(c/12.92 if c<=0.04045 else ((c+0.055)/1.055)**2.4)
 return sum(a*b for a,b in zip(values,(.2126,.7152,.0722)))
def ratio(a,b):
 x,y=sorted((luminance(a),luminance(b)))
 return (y+.05)/(x+.05)
checks=0
for name in ('DARK','LIGHT'):
 colors=[int(h,16) for h in re.search(name+r'=new Palette\(([^;]+)\)',source)[1].split(',')]
 bg,surface,well,ink,secondary,muted,line,action,action_ink,disabled=colors
 for fg in (ink,secondary,muted):
  for background in (bg,surface,well):
   assert ratio(fg,background)>=4.5,(name,hex(fg),hex(background),ratio(fg,background));checks+=1
 assert ratio(action,action_ink)>=4.5;checks+=1
 for fg in (bg,surface,well,ink,secondary,muted,line,action,action_ink,disabled):
  assert abs(((fg>>16)&255)-((fg>>8)&255))<=2 and abs(((fg>>8)&255)-(fg&255))<=4,'Non-neutral colour';checks+=1
for file in Path('res/layout').glob('widget*.xml'):ET.parse(file)
large=ET.parse('res/layout/widget.xml').getroot();medium=ET.parse('res/layout/widget_compact.xml').getroot();a='{http://schemas.android.com/apk/res/android}'
for root in (large,medium,ET.parse('res/layout/widget_medium.xml').getroot(),ET.parse('res/layout/widget_tall.xml').getroot()):
 assert not root.findall('ListView')
 tiles=[x for x in root.iter('TextView') if x.get(a+'id') in ('@+id/fav0','@+id/fav1','@+id/fav2')]
 assert len(tiles)==3 and all(x.get(a+'layout_weight')=='1' for x in tiles);checks+=1
 assert not any(x.get(a+'id')=='@+id/end' for x in root.iter());checks+=1
 assert all(int(x.get(a+'layout_height').removesuffix('dp'))>=48 for x in tiles);checks+=1
 ring=next(x for x in root.iter() if x.get(a+'id')=='@+id/ring');assert ring.tag=='ImageView';checks+=1
print('PASS:',checks,'neutral-theme contrast, favourite tiles and single-control checks')

widget=Path('src/com/zeus/peakwidget/PeakWidget.java').read_text()
assert 'command(c,PeakService.START,s.selected,200+s.selected,widget)' in widget
assert 'command(c,PeakService.END,-1,31,widget)' in widget
assert 'FLAG_MUTABLE' not in widget
print('PASS: direct widget Start/End, selected-slot binding and immutable intents')

assert 'live?"favourites":"connect"' not in widget
print('PASS: unavailable connected profile tiles do not open an app activity')

assert 'guardStart(c,widget,s,command(c,PeakService.START,s.selected,200+s.selected,widget))' in widget
assert 'FLAG_MUTABLE' not in widget
assert 'getBoolean("widget_confirm_start",false)' in widget
print('PASS: optional widget Start arming preserves direct controls and immutable intents')
