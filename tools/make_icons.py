#!/usr/bin/env python3
import json,pathlib,math
from PIL import Image,ImageDraw,ImageFilter,ImageFont
ROOT=pathlib.Path(__file__).resolve().parent.parent
APPS=json.loads((ROOT/'apps.json').read_text())
W=(255,255,255,255)
def font(s):
 for p in ['/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf']:
  try:return ImageFont.truetype(p,s)
  except:pass
 return ImageFont.load_default()
def glyph(d,g,S=1024):
 u=S/1024
 def rr(box,r,fill=W,outline=None,width=1):d.rounded_rectangle([x*u for x in box],r*u,fill=fill,outline=outline,width=max(1,int(width*u)))
 def el(box,fill=W,outline=None,width=1):d.ellipse([x*u for x in box],fill=fill,outline=outline,width=max(1,int(width*u)))
 def ln(pts,fill=W,width=60):d.line([(x*u,y*u) for x,y in pts],fill=fill,width=int(width*u),joint='curve')
 def poly(pts,fill=W):d.polygon([(x*u,y*u) for x,y in pts],fill=fill)
 if g=='people': # Orbli social: due persone + cuore
  el([250,300,470,520]); rr([190,560,530,820],120)
  el([560,300,780,520],fill=(255,255,255,210)); rr([500,560,840,820],120,fill=(255,255,255,210))
  # cuore centrale
  el([452,430,572,550],fill=(236,72,153,255)); el([452,430,572,550],fill=(236,72,153,255))
  el([430,415,540,525],fill=(255,209,102,255)); el([490,415,600,525],fill=(255,209,102,255)); poly([(438,490),(592,490),(515,640)],fill=(255,209,102,255))
 elif g=='tv':
  ln([(360,300),(512,170),(664,300)],width=46); el([478,140,546,208])
  rr([170,300,854,790],90,fill=None,outline=W,width=64)
  poly([(450,440),(450,660),(650,550)])
 elif g=='chat':
  rr([190,250,834,700],150); poly([(330,690),(330,850),(560,690)])
  for x in (360,512,664):el([x-48,430,x+48,526],fill=(37,99,235,255))
 elif g=='cloud':
  el([250,430,560,700]);el([460,340,790,700]);rr([250,560,790,720],80)
 elif g=='spark':
  rr([190,270,834,720],150);poly([(340,710),(340,860),(560,710)])
  poly([(700,180),(745,320),(885,365),(745,410),(700,550),(655,410),(515,365),(655,320)],fill=(251,191,36,255))
  for x in (360,512):el([x-45,450,x+45,540],fill=(124,58,237,255))
 elif g=='music':
  ln([(620,240),(620,680)],width=54);poly([(620,240),(820,300),(820,430),(620,370)])
  el([400,620,660,820]);ln([(420,700),(420,330)],width=0) if False else None
 elif g=='mail':
  rr([170,300,854,740],70,fill=None,outline=W,width=60);ln([(190,340),(512,580),(834,340)],width=54)
 elif g=='pin':
  el([300,200,724,624]);poly([(360,540),(664,540),(512,860)]);el([442,370,582,510],fill=(22,163,74,255))
 elif g=='video':
  rr([170,330,640,720],80);poly([(640,460),(860,340),(860,720),(640,600)])
 elif g=='sun':
  el([380,380,644,644],fill=(250,204,21,255))
  for a in range(0,360,45):
   x1=512+190*math.cos(math.radians(a));y1=512+190*math.sin(math.radians(a));x2=512+300*math.cos(math.radians(a));y2=512+300*math.sin(math.radians(a));ln([(x1,y1),(x2,y2)],width=54)
  el([300,600,620,790]);rr([300,680,760,800],60)
 elif g=='code':
  ln([(400,330),(250,512),(400,694)],width=70);ln([(624,330),(774,512),(624,694)],width=70);ln([(570,300),(454,724)],width=60)
 elif g=='doc':
  rr([300,190,724,834],60);ln([(390,380),(634,380)],fill=(37,99,235,255),width=48);ln([(390,510),(634,510)],fill=(37,99,235,255),width=48);ln([(390,640),(560,640)],fill=(37,99,235,255),width=48)
 elif g=='n':
  d.text((512*u,512*u),'N',font=font(int(560*u)),fill=W,anchor='mm')
def icon(app,size=512):
 S=1024;im=Image.new('RGBA',(S,S),(0,0,0,0))
 # gradiente diagonale
 grad=Image.new('RGB',(S,S))
 px=grad.load();c1,c2=app['c1'],app['c2']
 for y in range(S):
  for x in range(0,S,4):
   t=(x+y)/(2*S);col=tuple(int(c1[i]+(c2[i]-c1[i])*t) for i in range(3))
   for dx in range(4):px[x+dx,y]=col
 mask=Image.new('L',(S,S),0);ImageDraw.Draw(mask).rounded_rectangle([8,8,S-8,S-8],230,fill=255)
 im.paste(grad,(0,0),mask)
 d=ImageDraw.Draw(im,'RGBA');glyph(d,app['glyph'])
 # liquid glass: riflesso speculare, bordo luminoso, luce basso
 hl=Image.new('RGBA',(S,S),(0,0,0,0));hd=ImageDraw.Draw(hl)
 hd.ellipse([-200,-420,760,260],fill=(255,255,255,90));hd.ellipse([420,760,1250,1250],fill=(255,255,255,45))
 hl=hl.filter(ImageFilter.GaussianBlur(60));im.alpha_composite(Image.composite(hl,Image.new('RGBA',(S,S),(0,0,0,0)),mask))
 d=ImageDraw.Draw(im,'RGBA');d.rounded_rectangle([14,14,S-14,S-14],224,outline=(255,255,255,200),width=10)
 d.rounded_rectangle([30,30,S-30,S-30],210,outline=(255,255,255,70),width=4)
 return im.resize((size,size),Image.LANCZOS)
def base(app):
 im=Image.new('RGBA',(1024,1024),(0,0,0,0));glyph(ImageDraw.Draw(im,'RGBA'),app['glyph']);return im
if __name__=='__main__':
 (ROOT/'assets').mkdir(exist_ok=True);(ROOT/'basi').mkdir(exist_ok=True)
 out=pathlib.Path.home()/'workspace'/'your_files'/'loghi-orbli-tv-liquid-composer'/'basi';out.mkdir(parents=True,exist_ok=True)
 for a in APPS:
  icon(a).save(ROOT/'assets'/(a['slug']+'.png'))
  if a['slug'] in ('orbli','tv'):
   base(a).save(ROOT/'basi'/(a['slug']+'-base.png'));base(a).save(out/(a['slug']+'-base.png'))
 # anteprima
 cols=5;rows=(len(APPS)+cols-1)//cols;prev=Image.new('RGB',(cols*220,rows*260),(88,28,135));pd=ImageDraw.Draw(prev)
 for i,a in enumerate(APPS):
  x=(i%cols)*220+20;y=(i//cols)*260+15;prev.paste(icon(a,180),(x,y),icon(a,180));pd.text((x+90,y+205),a['name'],font=font(24),fill=(255,255,255),anchor='mm')
 prev.save(pathlib.Path.home()/'workspace'/'your_files'/'nexiquar-web-apps'/'anteprima-app-web.jpg',quality=90)
 print('icone',len(APPS))
