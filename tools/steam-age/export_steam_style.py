#!/usr/bin/env python3
"""Export the accepted Minecraft-style source, preserving the corrected physical interfaces.
Usage: python tools/steam-age/export_steam_corrected.py <extracted source directory> <empty output directory>
Requires numpy; reuses existing mesh-v1 UV clipping and Java arithmetic guards.
"""
import argparse, collections, hashlib, itertools, json, math, struct
from pathlib import Path
import numpy as np
from export_steam_mesh import to_local, from_local, rx, sub, add, area, quantize, validate_model, write, face_cross, dot, MIN_CROSS_SQ
from export_steam_uv_preview import Mesh, cells, java_triangle_valid, clip, fan, unit, tiled as original_tiled
from export_steam_mesh import cross

def tiled(t):
    n=unit(face_cross(t));ref=(0.,1.,0.) if abs(n[1])<.9 else (0.,0.,1.)
    u=unit(cross(ref,n));v=cross(n,u)
    # Offset UV lattice, not geometry: avoid coincident UV cuts at source vertices.
    poly=[p+(dot(p,u)+.371,-dot(p,v)+.419) for p in t]
    for i,j in itertools.product(*(range(math.floor(min(p[a] for p in poly)),max(math.floor(min(p[a] for p in poly))+1,math.ceil(max(p[a] for p in poly)))) for a in (3,4))):
        q=poly
        for a,k in ((3,i),(4,j)):
            q=clip(q,a,k,True);q=clip(q,a,k+1,False)
        for tri in fan(q):yield tuple(p[:3]+(p[3]-i,p[4]-j) for p in tri),n


def main():
    ap=argparse.ArgumentParser(description=__doc__);ap.add_argument('source',type=Path);ap.add_argument('output',type=Path);args=ap.parse_args()
    root=args.source;out=args.output
    if out.exists() and any(out.iterdir()):raise ValueError('Output must be empty')
    manifest={name:h for h,name in (line.split(None,1) for line in (root/'SHA256SUMS.txt').read_text().splitlines())}
    for name,h in manifest.items():
        if hashlib.sha256((root/name).read_bytes()).hexdigest()!=h:raise ValueError('Source hash mismatch '+name)
    read=lambda p:json.loads((root/p).read_text())
    contract=read('connection_manifest.json');bb=read('Steam_I_Minecraft_Style.bbmodel');geom=read('geometry.json');stats=read('mesh_statistics.json')
    assert contract['envelope']==[5,4,7] and contract['controller_cell']==[2,0,0]
    assert contract['crank_axis_yz']==[2.125,5.25] and contract['output']['face_center']==[5,2.5,5.5] and contract['inlet']['face_center']==[1.5,3.5,0]
    assert contract['transmission']['ratio']==-1 and contract['transmission']['face_width']==.25
    palette={f['material_category'] for e in bb['elements'] for f in e['faces'].values()};assert len(palette)==22
    textures={k:'magneticraft2:block/steam_review/'+k for k in sorted(palette)};textures['particle']=textures['structure']
    models=out/'src/main/resources/assets/magneticraft2/models/multiblock/steam_engine_integrated'
    fixed=[];stats_by_group={};all_models=[];count=0;ref_error=0.;static_area=0.;source_loss=0.;inlet_faces=[];output_faces=[]
    def save(m,p):
        model=dict(loader='magneticraft2:mesh',mesh_format=1,units='blocks',space=m.space,ambientocclusion=False,textures=textures,vertices=m.vertices,triangles=m.faces)
        validate_model(model);assert all(java_triangle_valid([model['vertices'][i] for i in f[1:]]) for f in model['triangles'])
        # Short decimal representations round-trip to the exact same Java float32.
        original=model['vertices'];compact=[[float(str(np.float32(x))) for x in v] for v in original]
        assert all(quantize(v)==tuple(w) for v,w in zip(compact,original))
        model['vertices']=compact;write(p,model);model['vertices']=original;all_models.append(model)
    # Codex's BBModel is exactly the cleaned reference pose, 60 degrees.
    # Crank/rod/slider reuse the existing SliderCrankSolver role transforms.
    # Output is an independent counter-rotating assembly with a local X axis.
    for e in bb['elements']:
        g=e['name'].split()[0].lower();assert g not in stats_by_group and g in ('fixed','crank','rod','slider','output')
        world={k:tuple(vv/16 for vv in v) for k,v in e['vertices'].items()}
        local={k:(quantize(to_local(g,p)) if g=='fixed' else rx(sub(p,(2,2.5,5.5)),60) if g=='output' else to_local(g,p)) for k,p in world.items()}
        for k,p in world.items():
            q=add(rx(local[k],-60),(0,2.5,5.5)) if g=='output' else from_local(g,local[k],60)
            ref_error=max(ref_error,math.dist(q,sub(p,(2,0,0))))
        m=Mesh('component','structure');source_area=0.;valid=0;lost=0.
        for f in e['faces'].values():
            ids=f['vertices'];assert len(ids)==3;count+=1
            mat=f['material_category'];assert mat in palette and bb['textures'][f['texture']]['name']==mat
            w=tuple(world[k] for k in ids)
            if g=='fixed' and all(abs(p[2])<1e-6 and 1.2<p[0]<1.8 and p[1]>3.2 for p in w):inlet_faces.append(w)
            if g=='output' and all(abs(p[0]-5)<1e-6 for p in w):output_faces.append(tuple(local[k] for k in ids))
            t=tuple(local[k] for k in ids);a=area(t)
            if a<1e-12 or dot(face_cross(t),face_cross(t))<=MIN_CROSS_SQ:
                lost+=a;continue
            source_area+=a;valid+=1;m.material=mat
            for tri,n in (original_tiled(t) if g=='fixed' else tiled(t)):
                if g=='fixed':fixed.append((tri,n,mat))
                else:m.append(tri,n)
        if g=='fixed':static_area=source_area
        else:
            assert abs(m.area-source_area)<max(1e-5,source_area*2e-6),(g,m.area,source_area)
            save(m,models/(g+'.json'))
        source_loss+=lost;stats_by_group[g]=dict(source_triangles=len(e['faces']),valid_source_triangles=valid,source_area=source_area,source_discarded_area=lost,**(m.stats() if g!='fixed' else {}))
    assert count==stats['total_triangles']==9262 and ref_error<2e-6
    iv=np.array(inlet_faces).reshape(-1,3);ov=np.array(output_faces).reshape(-1,3)
    assert np.allclose(iv.min(0),[1.25,3.25,0],atol=1e-6,rtol=0) and np.allclose(iv.max(0),[1.75,3.75,0],atol=1e-6,rtol=0)
    assert abs(sum(map(area,inlet_faces))-(.5**2-.375**2))<1e-6
    assert np.allclose(ov.min(0),[3,-.0625,-.0625],atol=1e-6,rtol=0) and np.allclose(ov.max(0),[3,.0625,.0625],atol=1e-6,rtol=0)
    assert abs(sum(map(area,output_faces))-.125**2)<1e-6
    # Independent source analytic equations, vs role-local transformations.
    def source_pose(g,p,a):
        t=math.radians(a);cy=2.125+.5*math.sin(t);cz=5.25-.5*math.cos(t);sz=cz-math.sqrt(2.5**2-(cy-2.125)**2)
        if g=='fixed':q=p
        elif g=='crank':q=add(rx(sub(p,(0,2.125,5.25)),a),(0,2.125,5.25))
        elif g=='output':q=add(rx(sub(p,(0,2.5,5.5)),-a),(0,2.5,5.5))
        elif g=='slider':q=add(p,(0,0,sz))
        else:q=add(rx(sub(p,(0,2.125,0)),-math.degrees(math.atan2(cy-2.125,cz-sz))),(0,2.125,sz))
        return sub(q,(2,0,0))
    pose_error=0.;pose_checks=0
    for g in stats_by_group:
        for p in ((0,0,0),(1,0,0),(0,1,0),(0,0,1)):
            ref=add(source_pose(g,p,60),(2,0,0));loc=rx(sub(ref,(2,2.5,5.5)),60) if g=='output' else to_local(g,ref)
            for i in range(3601):
                a=i/10;q=add(rx(loc,-a),(0,2.5,5.5)) if g=='output' else from_local(g,loc,a)
                pose_error=max(pose_error,math.dist(q,source_pose(g,p,a)));pose_checks+=1
    assert pose_error<1e-10
    facings={}
    for facing in ('south','east','north','west'):
        ms=collections.defaultdict(lambda:Mesh('block','structure'))
        for tri,n,mat in fixed:
            for cell,part,normal in cells(tri,n,facing):
                m=ms[cell];m.material=mat;m.append(part,normal)
        ms={k:v for k,v in ms.items() if v.faces}
        actual=sum(m.area for m in ms.values());assert abs(actual-static_area)<max(1e-5,static_area*2e-6),(facing,actual,static_area)
        for cell,m in sorted(ms.items()):save(m,models/facing/('part_'+'_'.join(map(str,cell))+'.json'))
        facings[facing]=dict(cells=[list(k) for k in sorted(ms)],triangles=sum(len(m.faces) for m in ms.values()),area=actual,discarded_area=sum(m.lost for m in ms.values()),max_uv_error=max(m.max_edge_error for m in ms.values()))
    # Conservative per-convex-piece swept bounds, same one-pixel occupancy approach
    # as the preceding integration. Fixed parts are sourced directly, not rebuilt.
    mask=np.zeros((80,64,112),dtype=bool)
    def mark(b):
        lo=[math.floor(round(b[i]*16,8)) for i in range(3)];hi=[math.ceil(round(b[i+3]*16,8)) for i in range(3)]
        assert all(0<=lo[i]<hi[i]<=mask.shape[i] for i in range(3)),b
        mask[tuple(slice(lo[i],hi[i]) for i in range(3))]=True
    def ext(a,b,lo,hi):
        c=math.atan2(b,a);t=[lo,hi]+[c+k*math.pi for k in range(-2,3) if lo<=c+k*math.pi<=hi];v=[a*math.cos(x)+b*math.sin(x) for x in t];return min(v),max(v)
    for p in geom['parts']:
        g=p['group'];v=p['vertices'];x=[a[0] for a in v]
        if g=='fixed':b=[min(a[i] for a in v) for i in range(3)]+[max(a[i] for a in v) for i in range(3)]
        elif g in ('crank','output'):
            cy,cz=(2.125,5.25) if g=='crank' else (2.5,5.5);r=max(math.hypot(y-cy,z-cz) for _,y,z in v);b=[min(x),cy-r,cz-r,max(x),cy+r,cz+r]
        elif g=='slider':b=[min(x),min(y for _,y,_ in v),min(z for _,_,z in v)+2.25,max(x),max(y for _,y,_ in v),max(z for _,_,z in v)+3.25]
        else:
            a=math.asin(.2);ys=[ext(y-2.125,-z,-a,a) for _,y,z in v];zs=[ext(z,y-2.125,-a,a) for _,y,z in v];b=[min(x),2.125+min(q[0] for q in ys),2.25+min(q[0] for q in zs),max(x),2.125+max(q[1] for q in ys),3.25+max(q[1] for q in zs)]
        mark(b)
    def merge(order):
        a=mask.transpose(order).copy();result=[]
        for x in range(a.shape[0]):
            for y in range(a.shape[1]):
                while np.any(a[x,y]):
                    z=int(np.flatnonzero(a[x,y])[0]);ze=z+1
                    while ze<a.shape[2] and a[x,y,ze]:ze+=1
                    ye=y+1
                    while ye<a.shape[1] and np.all(a[x,ye,z:ze]):ye+=1
                    xe=x+1
                    while xe<a.shape[0] and np.all(a[xe,y:ye,z:ze]):xe+=1
                    a[x:xe,y:ye,z:ze]=False;start=[0]*3;end=[0]*3
                    for i,axis in enumerate(order):start[axis]=(x,y,z)[i];end[axis]=(xe,ye,ze)[i]
                    result.append(start+end)
        return result
    boxes=min((merge(o) for o in itertools.permutations(range(3))),key=len);check=np.zeros_like(mask)
    for b in boxes:
        sl=tuple(slice(b[i],b[i+3]) for i in range(3));assert not np.any(check[sl]);check[sl]=True
    assert np.array_equal(check,mask) and len(boxes)<=512
    for b in boxes:b[0]-=32;b[3]-=32
    write(out/'src/main/resources/data/magneticraft2/multiblock_voxels/steam_engine_integrated.json',dict(format=1,unit='model_pixels',collision=boxes,selection=boxes))
    collision_cells=[[x-2,y,z] for x,y,z in itertools.product(range(5),range(4),range(7)) if mask[x*16:(x+1)*16,y*16:(y+1)*16,z*16:(z+1)*16].any()]
    report=dict(source_manifest_files=len(manifest),source_sha256={k:manifest[k] for k in ('Steam_I_Minecraft_Style.bbmodel','geometry.json','connection_manifest.json')},source_triangles=count,source_parts=len(geom['parts']),source_discarded_area=source_loss,reference_pose_error=ref_error,analytic_pose_checks=pose_checks,analytic_pose_error=pose_error,inlet_face_area=sum(map(area,inlet_faces)),output_face_area=sum(map(area,output_faces)),facings=facings,groups=stats_by_group,collision_boxes=len(boxes),collision_cells=collision_cells,triangles_checked=sum(len(m['triangles']) for m in all_models),model_count=len(all_models))
    write(out/'integration_report.json',report)
    with open(out/'triangles.bin','wb') as f:
        for m in all_models:
            for _,*inds in m['triangles']:
                for i in inds:f.write(struct.pack('>8f',*m['vertices'][i]))
    print({k:v for k,v in report.items() if k not in ('facings','collision_cells','groups')});print('static cells',{k:len(v['cells']) for k,v in facings.items()});print('moving triangles',{k:v['triangles'] for k,v in stats_by_group.items() if k!='fixed'})
if __name__=='__main__':main()
