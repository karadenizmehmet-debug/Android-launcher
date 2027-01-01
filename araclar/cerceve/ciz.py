import sys,bpy,numpy as np,time
from cerceve import *
ol=float(sys.argv[1]);spp=int(sys.argv[2])
def img(ad,a,renk):
    a=np.asarray(a,float);a=np.broadcast_to(a,(H,W)) if a.ndim<2 else a
    if a.ndim==2:a=np.repeat(a[...,None],3,2)
    i=bpy.data.images.new(ad,W,H,float_buffer=True,is_data=not renk);b=np.ones((H,W,4),np.float32);b[...,:3]=a[::-1]
    if not renk or True: i.colorspace_settings.name='Non-Color'
    i.pixels.foreach_set(b.ravel());i.update();return i
for ad in sys.argv[3:]:
    t0=time.time();bpy.ops.wm.read_factory_settings(use_empty=True);sc=bpy.context.scene
    f,z,c,r,m,bump=LISTE[ad]();z=np.asarray(z);U=120.
    # ağ: yalnız çerçeve bölgesi, kenarda dikey duvar
    ms=D<=f;ids=-np.ones((H,W),int);ids[ms]=np.arange(ms.sum())
    co=np.stack([X[ms]/U-8,4.5-Y[ms]/U,z[ms]/U],1).astype(np.float32)
    q=ms[:-1,:-1]&ms[1:,:-1]&ms[1:,1:]&ms[:-1,1:]
    fa=np.stack([ids[:-1,:-1][q],ids[1:,:-1][q],ids[1:,1:][q],ids[:-1,1:][q]],1).astype(np.int32)
    me=bpy.data.meshes.new('c');me.vertices.add(len(co));me.vertices.foreach_set('co',co.ravel())
    me.loops.add(fa.size);me.loops.foreach_set('vertex_index',fa.ravel());me.polygons.add(len(fa))
    me.polygons.foreach_set('loop_start',np.arange(0,fa.size,4,dtype=np.int32));me.polygons.foreach_set('use_smooth',np.ones(len(fa),bool))
    me.update(calc_edges=True);ob=bpy.data.objects.new('c',me);sc.collection.objects.link(ob)
    # iç dudağın altı kapalı görünsün diye iç kenara duvar
    ma=bpy.data.materials.new('m');ma.use_nodes=True;nt=ma.node_tree;N=nt.nodes;L=nt.links;b=N['Principled BSDF'] if 'Principled BSDF' in N else N.new('ShaderNodeBsdfPrincipled')
    g=N.new('ShaderNodeNewGeometry');mp=N.new('ShaderNodeMapping');mp.inputs['Location'].default_value=(.5,.5,0);mp.inputs['Scale'].default_value=(1/16,1/9,1);L.new(g.outputs['Position'],mp.inputs['Vector'])
    def tex(n_,a,renk):
        t=N.new('ShaderNodeTexImage');t.image=img(n_,a,renk);L.new(mp.outputs[0],t.inputs[0]);return t.outputs['Color']
    L.new(tex('c',np.clip(c,0,1),True),b.inputs['Base Color']);L.new(tex('r',r,False),b.inputs['Roughness']);L.new(tex('m',m,False),b.inputs['Metallic'])
    bu=N.new('ShaderNodeBump');bu.inputs['Distance'].default_value=.008;bu.inputs['Strength'].default_value=.7;L.new(tex('b',np.asarray(bump)*.5+.5,False),bu.inputs['Height']);L.new(bu.outputs[0],b.inputs['Normal'])
    if ad in('maun','siyahaltin','beyaz'):b.inputs['Coat Weight'].default_value=.5;b.inputs['Coat Roughness'].default_value=.12
    me.materials.append(ma)
    bpy.ops.mesh.primitive_plane_add(size=40,location=(0,0,.04));bpy.context.object.is_shadow_catcher=True
    wo=bpy.data.worlds.new('w');sc.world=wo;wo.use_nodes=True;wn=wo.node_tree;bg=wn.nodes.get('Background') or wn.nodes.new('ShaderNodeBackground')
    tc=wn.nodes.new('ShaderNodeTexCoord');sp=wn.nodes.new('ShaderNodeSeparateXYZ');wn.links.new(tc.outputs['Generated'],sp.inputs[0])
    mr=wn.nodes.new('ShaderNodeMapRange');mr.inputs['From Min'].default_value=-.7;mr.inputs['From Max'].default_value=.8;mr.inputs['To Min'].default_value=.05;mr.inputs['To Max'].default_value=.42;wn.links.new(sp.outputs['Y'],mr.inputs['Value'])
    bg.inputs['Color'].default_value=(1,.97,.92,1);wn.links.new(mr.outputs[0],bg.inputs['Strength'])
    def isik(x,y,zz,s,e,renk,sx=1):
        l=bpy.data.lights.new('l','AREA');l.shape='RECTANGLE';l.size=s*sx;l.size_y=s;l.energy=e;l.color=renk;o=bpy.data.objects.new('l',l);o.location=(x,y,zz)
        from mathutils import Vector
        o.rotation_euler=(Vector((0,0,0))-Vector((x,y,zz))).to_track_quat('-Z','Y').to_euler();sc.collection.objects.link(o)
    isik(-5,13,13,4,3300,(1,.95,.87),2.2);isik(15,-3,9,3,420,(.85,.92,1))
    cam=bpy.data.cameras.new('k');cam.type='ORTHO';cam.ortho_scale=16;co_=bpy.data.objects.new('k',cam);co_.location=(0,0,30);sc.collection.objects.link(co_);sc.camera=co_
    sc.render.engine='CYCLES';cy=sc.cycles;cy.samples=spp;cy.use_denoising=True;cy.max_bounces=5;cy.use_adaptive_sampling=True;cy.adaptive_threshold=.03
    sc.render.film_transparent=True;sc.render.resolution_x=W;sc.render.resolution_y=H;sc.render.resolution_percentage=int(ol*100)
    sc.view_settings.view_transform='Khronos PBR Neutral';sc.render.image_settings.file_format='PNG';sc.render.image_settings.color_mode='RGBA'
    sc.render.filepath=f'/tmp/cer/{ad}.png';bpy.ops.render.render(write_still=True);print('BITTI',ad,round(time.time()-t0),flush=True)
