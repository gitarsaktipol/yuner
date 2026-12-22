import sys,glob,os
from PIL import Image,ImageDraw
d,out,cols,w=sys.argv[1],sys.argv[2],int(sys.argv[3]),int(sys.argv[4]); pat=sys.argv[5].split(',') if len(sys.argv)>5 else None
fs=[f for f in sorted(glob.glob(d+'/*.jpg')) if not pat or any(p in f for p in pat)]
ims=[]
for f in fs:
    im=Image.open(f).convert('RGB'); im=im.resize((w,int(im.height*w/im.width))); ImageDraw.Draw(im).text((3,3),os.path.basename(f)[:-4],fill=(255,0,0)); ims.append(im)
rows=[ims[i:i+cols] for i in range(0,len(ims),cols)]; H=sum(max(i.height for i in r)+4 for r in rows); S=Image.new('RGB',(cols*(w+4),H),'black'); y=0
for r in rows:
    for x,i in enumerate(r): S.paste(i,(x*(w+4),y))
    y+=max(i.height for i in r)+4
S.save(out,quality=80)
