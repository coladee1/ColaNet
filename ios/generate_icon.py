# Génère l'icône ColaNet 1024x1024 : canette réseau rouge sur fond noir.
from PIL import Image, ImageDraw
S=4; W=1024*S
im=Image.new("RGB",(W,W),(0,0,0)); d=ImageDraw.Draw(im)
def rr(box,r,fill): d.rounded_rectangle([c*S for c in box],radius=r*S,fill=fill)
# canette
rr((312,150,712,874),90,(230,18,38))
rr((312,150,712,874),90,None)
d.rounded_rectangle([312*S,150*S,712*S,874*S],radius=90*S,outline=(255,90,100),width=6*S)
# haut argenté
rr((352,110,672,190),40,(205,210,218))
rr((452,128,572,168),20,(150,155,165))
# reflet
rr((350,220,405,800),28,(255,105,115))
# noeuds réseau blancs reliés
nodes=[(512,330),(405,500),(620,500),(512,665)]
for a in nodes:
 for b in nodes:
  if a<b: d.line([a[0]*S,a[1]*S,b[0]*S,b[1]*S],fill=(255,255,255),width=14*S)
for x,y in nodes:
 d.ellipse([(x-42)*S,(y-42)*S,(x+42)*S,(y+42)*S],fill=(255,255,255))
 d.ellipse([(x-18)*S,(y-18)*S,(x+18)*S,(y+18)*S],fill=(230,18,38))
im.resize((1024,1024),Image.LANCZOS).save("ColaNet/Assets.xcassets/AppIcon.appiconset/icon-1024.png")
print("icon-1024.png OK")
