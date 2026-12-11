#!/usr/bin/env python3
"""Export code-native simplified icons. Approved detailed PNGs are never re-encoded."""
from pathlib import Path
import json,subprocess,cairosvg
root=Path(__file__).resolve().parents[1]
folder=root/'shared/DeviceAppearanceKit/Sources/DeviceAppearanceKit/Resources/device-appearance'
catalog=json.loads((folder/'catalog.json').read_text())
colours={'onyx':('#28292b','#484a4c','#393b3d','#c5cbd0','#d1dce2'),'white':('#ebedf0','#fafbfc','#e6e9ed','#bcc5ce','#c6d3db'),'plasma':('#4d2584','#d75577','#6f37a1','#d17847','#a55cc2'),'glacier':('#079eab','#d0e9ec','#b4d3dc','#428aaf','#95ced9'),'neutral':('#7c858e','#a8b0b6','#939ca5','#bbc3ca','#b9c7d0')}
for key,(body,upper,cap,metal,glass) in colours.items():
    gp=catalog['layers']['sculptedGlass' if key=='glacier' else 'standardGlass']
    svg=f'''<svg xmlns="http://www.w3.org/2000/svg" width="512" height="1024" viewBox="0 0 512 1024">
<path d="{gp}" fill="{glass}" fill-opacity=".28" stroke="{glass}" stroke-width="15" stroke-linejoin="round"/>
<path d="M285 537 L321 281 L352 557" fill="none" stroke="{glass}" stroke-width="13" opacity=".8"/>
<path d="M96 576 Q235 538 397 626 Q436 740 430 923 Q422 957 105 941 Q87 883 113 744 Q92 705 96 576Z" fill="{body}" stroke="{metal}" stroke-width="9"/>
<path d="M96 590 Q242 569 405 660 L417 715 Q245 631 108 669Z" fill="{upper}"/>
<path d="M112 733 Q252 665 421 790 M109 806 Q241 736 425 859" fill="none" stroke="{upper}" stroke-width="12" opacity=".45"/>
<path d="M115 505 H221 V576 H115Z" fill="{metal}"/>
<rect x="99" y="457" width="143" height="69" rx="20" fill="{cap}" stroke="{metal}" stroke-width="9"/>
<rect x="127" y="420" width="85" height="25" rx="12" fill="{cap}"/>
<path d="M145 442 H199 V460 H145Z" fill="{metal}"/>
<ellipse cx="173" cy="779" rx="19" ry="25" fill="none" stroke="{metal}" stroke-width="9"/>
<path d="M109 933 Q270 956 426 931" fill="none" stroke="{metal}" stroke-width="10"/>
</svg>'''
    (folder/f'icon_{key}.svg').write_text(svg)
    cairosvg.svg2png(bytestring=svg.replace('width="512" height="1024"','width="192" height="192" preserveAspectRatio="xMidYMid meet"').encode(),write_to=str(folder/f'icon_{key}.png'))
    if key=='neutral':cairosvg.svg2png(bytestring=svg.encode(),write_to=str(folder/'neutral.png'))
print('Five SVG/PNG icon pairs and neutral detailed illustration exported.')
