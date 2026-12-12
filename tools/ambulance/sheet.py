import os
import sys; sys.argv=['x',os.environ.get('AMB_OUT', '/tmp/amb')]
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import render as R, paint as P
from PIL import Image, ImageDraw, ImageFont
c={}
q=R.load_quads('ambulance',c)
lit=R.load_quads('ambulance_lights_a',c,True)+R.load_quads('ambulance_lights_b',c,True)
for zc in (29,-11):
    for s in (-1,1): q+=R.wheel_quads(zc,s)
allq=q+lit
W,H=520,330
V=[(38,22,7.0,(8,11,9)),(0,0,8.4,(8,14,8)),(180,0,8.4,(8,14,8)),(90,89.9,7.2,(8,14,8)),(90,0,7.2,(8,14,8)),(-90,0,7.2,(8,14,8))]
sheet=Image.new('RGB',(W*3+40,H*2+30+170),(26,31,44))
for i,(yaw,p,sc,ctr) in enumerate(V):
    t=R.panel(allq,yaw,p,W,H,sc,ctr)
    sheet.paste(t,(10+(i%3)*(W+10),10+(i//3)*(H+10)))
d=ImageDraw.Draw(sheet)
y0=H*2+30
d.rounded_rectangle([10,y0,sheet.width-10,sheet.height-10],14,fill=(33,39,54),outline=(60,70,92),width=2)
sheet.paste(P.star_of_life(120),(40,y0+20),P.star_of_life(120))
fb=ImageFont.truetype(P.FONT_B,33); fr=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',17); fs=ImageFont.truetype(P.FONT_B,20)
d.text((185,y0+38),'AMBULANȚĂ FLOWCITY',font=fb,fill=(235,238,244))
d.text((187,y0+92),'FC-MED-001 · fVehicle în FlowCityCore',font=fs,fill=(210,216,226))
d.line([(705,y0+22),(705,y0+140)],fill=(70,80,104),width=2)
for k,s in enumerate(['Model Blockbench editabil (94 elemente)','Texturi PNG: caroserie, față, spate, geamuri, lumini, interior','Girofar roșu/albastru + sirenă proprie','Interior: bord, scaune, compartiment medical']):
    d.text((722,y0+26+k*30),'✓  '+s,font=fr,fill=(220,225,233))
cols=[P.WHITE,P.RED,P.NAVY,(70,150,255)]
for k,cc in enumerate(cols):
    d.rectangle([1352+k*50,y0+34,1352+k*50+48,y0+84],fill=cc)
lg=P.flow_logo(46); sheet.paste(lg,(1352,y0+100),lg)
d.text((1404,y0+112),'FlowCity / Solar Studios',font=fr,fill=(210,216,226))
sheet.save(''+os.environ.get('AMB_OUT','/tmp/amb')+'/FlowCity_Ambulance_6_vederi.png')
