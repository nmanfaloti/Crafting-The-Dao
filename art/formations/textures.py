"""Paints the textures of the formation blocks into the mod's resources. Needs Pillow, NumPy and the SimSun font."""
import math
import os

import numpy as np

from design import CLOTH_PICTURE, CLOTH_TEXTURE

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/ctdmod/textures')
BLOCK = f'{ASSETS}/block/formation'      # in the block atlas, used by the models
ENTITY = f'{ASSETS}/entity/formation'    # drawn by the block entity renderers
os.makedirs(BLOCK, exist_ok=True)
os.makedirs(ENTITY, exist_ok=True)

from PIL import Image, ImageDraw, ImageFont
rng=np.random.default_rng(7)
def noise(name,base,var,edge=None,n=32):
    a=np.zeros((n,n,4),np.uint8); a[...,3]=255
    k=rng.choice([-1,-.4,0,0,.4,1],size=(n,n))[...,None]*var
    a[...,:3]=np.clip(np.array(base)+k,0,255); Image.fromarray(a).save(f'{BLOCK}/{name}.png')
noise('stone',(66,70,80),9); noise('stone_light',(98,103,114),9); noise('gold',(214,164,66),20)
noise('wood',(92,36,30),10); noise('jade',(62,150,118),12)
# taiji 32x32
def taiji(path,yin,yang,rim):
    im=Image.new('RGBA',(32,32)); p=im.load()
    for y in range(32):
        for x in range(32):
            dx,dy=x-15.5,y-15.5; r=math.hypot(dx,dy)
            if r>15.6: continue
            if r>13.4: p[x,y]=rim; continue
            light=dx>0
            if math.hypot(dx,dy+6.7)<6.7: light=True
            if math.hypot(dx,dy-6.7)<6.7: light=False
            if math.hypot(dx,dy+6.7)<2.2: light=False
            if math.hypot(dx,dy-6.7)<2.2: light=True
            p[x,y]=yang if light else yin
    im.save(path)
taiji(f'{ENTITY}/taiji_on.png',(16,84,74,255),(190,255,226,255),(255,214,110,255))
taiji(f'{BLOCK}/taiji_off.png',(44,48,56,255),(132,138,146,255),(150,118,58,255))
# ring of 8 trigrams 96x96 = 6x6 blocks-of-16
im=Image.new('RGBA',(96,96)); d=ImageDraw.Draw(im); G=(255,214,110,255); J=(150,255,214,255)
for r,c in((46,G),(30,G)):
    for a in range(1440):
        t=math.radians(a/4); im.putpixel((int(47.5+r*math.cos(t)+.5),int(47.5+r*math.sin(t)+.5)),c)
tri=[0b111,0b110,0b101,0b100,0b000,0b001,0b010,0b011]
for i,v in enumerate(tri):
    g=Image.new('RGBA',(96,96)); gd=ImageDraw.Draw(g)
    for l in range(3):
        y=6+l*4
        if v>>l&1: gd.rectangle((41,y,54,y+1),fill=J)
        else: gd.rectangle((41,y,46,y+1),fill=J); gd.rectangle((49,y,54,y+1),fill=J)
    im.alpha_composite(g.rotate(-45*i,resample=Image.NEAREST,center=(47.5,47.5)))
im.save(f'{ENTITY}/ring.png')
# pennant 32x24 (2 px per model px)
W,H=CLOTH_PICTURE; a=np.zeros((H,W,4),np.uint8)
for x in range(W):
    half=12*(1-(x/ (W+3))**1.5); 
    for y in range(H):
        e=half-abs(y-11.5)
        if e<=0: continue
        v=int(rng.choice([-8,0,0,8])); c=(168+v,30+v//2,34+v//2)
        if e<=2 or x<2: c=(226,176,72)
        a[y,x]=(*c,255)
im=Image.fromarray(a); m=Image.new('1',(16,16)); 
f=ImageFont.truetype('C:/Windows/Fonts/simsun.ttc',14); dd=ImageDraw.Draw(m); dd.fontmode='1'; dd.text((1,1),'陣',font=f,fill=1)
g=np.zeros((H,W,4),np.uint8); ma=np.array(m)
for y in range(16):
    for x in range(16):
        if ma[y,x]: im.putpixel((x+4,y+4),(255,224,140,255)); g[y+4,x+4]=(255,224,140,255)
def save_cloth(picture,path):
    canvas=Image.new('RGBA',CLOTH_TEXTURE); canvas.paste(picture,(0,0)); canvas.save(path)
save_cloth(im,f'{BLOCK}/cloth.png'); save_cloth(Image.fromarray(g),f'{ENTITY}/cloth_glow.png')
noise('bristle',(232,222,200),10); noise('ink',(150,40,34),12)
