"""Builds the formation in Blender from design.py and the mod's textures.

blender -b --factory-startup -P blender_scene.py -- blend    saves formations.blend (animated)
blender -b --factory-startup -P blender_scene.py -- sheet    renders both blocks, off and on, into out/
blender -b --factory-startup -P blender_scene.py -- anim     renders the running formation into out/
"""
import bpy,math,sys,os
D=os.path.dirname(os.path.abspath(__file__)); mode=sys.argv[-1]; sys.path.insert(0,D)
from design import *
T=D+'/../../src/main/resources/assets/ctdmod/textures'
def texture(name):
    return next(os.path.abspath(p) for p in (f'{T}/block/formation/{name}.png',f'{T}/entity/formation/{name}.png') if os.path.exists(p))
bpy.ops.wm.read_factory_settings(use_empty=True); sc=bpy.context.scene
print('BLENDER',bpy.app.version_string)
mats={}
def mat(tex,emit=0,alpha=False,tint=None):
    k=(tex,emit)
    if k in mats: return mats[k]
    m=bpy.data.materials.new(f'{tex}{emit}'); m.use_nodes=True; n=m.node_tree.nodes; l=m.node_tree.links; b=n['Principled BSDF']
    t=n.new('ShaderNodeTexImage'); t.image=bpy.data.images.load(texture(tex),check_existing=True); t.interpolation='Closest'
    l.new(t.outputs[0],b.inputs['Base Color']); b.inputs['Roughness'].default_value=.45 if tex=='gold' else .85
    if tex=='gold': b.inputs['Metallic'].default_value=.35
    l.new(t.outputs[1],b.inputs['Alpha'])
    if emit: l.new(t.outputs[0],b.inputs['Emission Color']); b.inputs['Emission Strength'].default_value=emit
    try: m.surface_render_method='DITHERED'
    except Exception: m.blend_method='CLIP'
    mats[k]=m; return m
def mesh(name,vs,fs,uvs,ms,par=None):
    me=bpy.data.meshes.new(name); me.from_pydata(vs,[],fs); uv=me.uv_layers.new(); i=0
    for f in uvs:
        for c in f: uv.data[i].uv=c; i+=1
    used=[]
    for p,mm in zip(me.polygons,ms):
        if mm not in used: used.append(mm); me.materials.append(mm)
        p.material_index=used.index(mm)
    o=bpy.data.objects.new(name,me); sc.collection.objects.link(o)
    if par: o.parent=par
    return o
# model space: px, x east, y up, z south -> blender (x,-z,y)/16
def V(x,y,z): return ((x-8)/16,-(z-8)/16,y/16)
def box(par,a,b,m):
    (x0,y0,z0),(x1,y1,z1)=a,b
    q=[[(x0,y1,z1),(x0,y0,z1),(x1,y0,z1),(x1,y1,z1)],[(x1,y1,z0),(x1,y0,z0),(x0,y0,z0),(x0,y1,z0)],
       [(x1,y1,z1),(x1,y0,z1),(x1,y0,z0),(x1,y1,z0)],[(x0,y1,z0),(x0,y0,z0),(x0,y0,z1),(x0,y1,z1)],
       [(x0,y1,z0),(x0,y1,z1),(x1,y1,z1),(x1,y1,z0)],[(x0,y0,z1),(x0,y0,z0),(x1,y0,z0),(x1,y0,z1)]]
    vs=[];fs=[];uv=[]
    for i,f in enumerate(q):
        fs.append(tuple(range(len(vs),len(vs)+4))); vs+=[V(*p) for p in f]
        uv.append([((p[2] if i in(2,3) else p[0])/16,(p[2] if i>3 else p[1])/16) for p in f])
    return mesh('box',vs,fs,uv,[mat(m) if isinstance(m,str) else m]*6,par)
def plane(par,h,size,m,name):
    s=size/2/16
    o=mesh(name,[(-s,-s,0),(s,-s,0),(s,s,0),(-s,s,0)],[(0,1,2,3)],[[(0,0),(1,0),(1,1),(0,1)]],[m],par); o.location=(0,0,h/16); return o
def empty(loc):
    e=bpy.data.objects.new('e',None); sc.collection.objects.link(e); e.location=loc; return e
anim=[]
def core(loc,on):
    e=empty(loc)
    for a,b,m in CORE: box(e,a,b,m)
    t=plane(e,TAIJI_HEIGHT,TAIJI_SIZE,mat('taiji_on',.55) if on else mat('taiji_off'),'taiji')
    if on:
        r=plane(e,RING_HEIGHT,RING_SIZE,mat('ring',.8),'ring'); anim.append(('spin',t,1)); r.visible_shadow=False; anim.append(('spin',r,-1))
        L=bpy.data.lights.new('l','POINT'); L.energy=22; L.color=(.45,1,.78); L.shadow_soft_size=.3; o=bpy.data.objects.new('l',L); sc.collection.objects.link(o); o.location=(loc[0],loc[1],loc[2]+1.5)
def flag(loc,on,yaw=0,ph=0):
    e=empty(loc); e.rotation_euler.z=yaw
    for a,b,m in FLAG: box(e,a,b,m)
    N=9; CU,CV=(CLOTH_PICTURE[k]/CLOTH_TEXTURE[k] for k in(0,1))
    def cloth(m,off):
        vs=[];fs=[];uv=[]
        for i in range(N+1):
            for y in CLOTH_Y: vs.append(V(9+i*2,y,8+off))
        for i in range(N): fs.append((2*i,2*i+2,2*i+3,2*i+1)); uv.append([(i/N*CU,1-CV),((i+1)/N*CU,1-CV),((i+1)/N*CU,1),(i/N*CU,1)])
        o=mesh('cloth',vs,fs,uv,[m]*N,e); anim.append(('wave',o,(off,ph,N)))
    cloth(mat('cloth'),0)
    if on: cloth(mat('cloth_glow',1.2),.12); cloth(mat('cloth_glow',1.2),-.12)
def pose(t):
    for k,o,p in anim:
        if k=='spin': o.rotation_euler.z=2*math.pi*t*p
        else:
            off,ph,N=p
            for i in range(N+1):
                w=math.sin(2*math.pi*(4*t-i/7+ph))*2.4*(i/N)
                for j,y in enumerate(CLOTH_Y): o.data.vertices[2*i+j].co=V(9+i*2-.35*i/N*abs(w),y-1.2*(i/N)**2,8+off+w)
            o.data.update()
g=bpy.data.materials.new('ground'); g.use_nodes=True; g.node_tree.nodes['Principled BSDF'].inputs['Base Color'].default_value=(.045,.06,.05,1); g.node_tree.nodes['Principled BSDF'].inputs['Roughness'].default_value=1
ck=g.node_tree.nodes.new('ShaderNodeTexChecker'); ck.inputs['Scale'].default_value=40; ck.inputs[1].default_value=(.06,.085,.06,1); ck.inputs[2].default_value=(.05,.07,.052,1); g.node_tree.links.new(ck.outputs[0],g.node_tree.nodes['Principled BSDF'].inputs['Base Color'])
mesh('ground',[(-20,-20,0),(20,-20,0),(20,20,0),(-20,20,0)],[(0,1,2,3)],[[(0,0),(1,0),(1,1),(0,1)]],[g]).location=(.5,.5,0)
cam=bpy.data.cameras.new('c'); co=bpy.data.objects.new('c',cam); sc.collection.objects.link(co); sc.camera=co
def look(p,t,lens):
    from mathutils import Vector
    co.location=p; co.rotation_euler=(Vector(t)-Vector(p)).to_track_quat('-Z','Y').to_euler(); cam.lens=lens
if mode=='sheet':
    core((-1.9,0,0),False); core((1.9,0,0),True); flag((-3.9,0,0),False,0,.1); flag((4.1,0,0),True,0,.4); look((.5,-10.5,4.6),(.5,0,.8),36)
else:
    core((0,0,0),True)
    for i,(x,y) in enumerate(((-3,-3),(3,-3),(3,3),(-3,3))): flag((x,y,0),True,0,i*.23)
    look((2.6,-10.5,5.6),(.2,0,.55),42)
sun=bpy.data.lights.new('s','SUN'); sun.energy=2.6; sun.color=(1,.93,.82); so=bpy.data.objects.new('s',sun); sc.collection.objects.link(so); so.rotation_euler=(.75,.15,-.5)
w=bpy.data.worlds.new('w'); sc.world=w; w.use_nodes=True; w.node_tree.nodes['Background'].inputs[0].default_value=(.10,.14,.22,1); w.node_tree.nodes['Background'].inputs[1].default_value=1
for e in('BLENDER_EEVEE_NEXT','BLENDER_EEVEE'):
    try: sc.render.engine=e; break
    except Exception: pass
sc.view_settings.view_transform='Standard'; sc.eevee.taa_render_samples=32 if mode!='anim' else 12
sc.render.image_settings.file_format='PNG'
if mode=='blend':
    # Spins as keyframes and the waves as shape keys, so that the file plays without this script
    F=192; sc.frame_end=F; sc.render.fps=24
    for f in range(0,F,4):
        pose(f/F)
        for k,o,p in anim:
            if k=='wave':
                if not o.data.shape_keys: o.shape_key_add(name='Basis')
                s=o.shape_key_add(name=f'f{f}')
                for v,q in zip(o.data.vertices,s.data): q.co=v.co
                for g,a in((f-4,0),(f,1),(f+4,0)): s.value=a; s.keyframe_insert('value',frame=g+1)
    for k,o,p in anim:
        if k=='spin':
            for f in(0,F): o.rotation_euler.z=2*math.pi*f/F*p; o.keyframe_insert('rotation_euler',frame=f+1)
    bpy.context.preferences.filepaths.save_version=0
    bpy.ops.file.pack_all(); bpy.ops.wm.save_as_mainfile(filepath=f'{D}/formations.blend',compress=True)
elif mode=='anim':
    sc.render.resolution_x,sc.render.resolution_y=640,400
    for f in range(72): pose(f/72); sc.render.filepath=f'{D}/out/a{f:03d}.png'; bpy.ops.render.render(write_still=True)
else:
    sc.render.resolution_x,sc.render.resolution_y=1280,680; pose(.05); sc.render.filepath=f'{D}/out/{mode}.png'; bpy.ops.render.render(write_still=True)
