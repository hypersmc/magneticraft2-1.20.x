#!/usr/bin/env python3
"""Industrial Steam I UV preview. Uses the reviewed cleaned mesh and existing
exporter's canonical transforms. Not a runtime activation or final material pass.
One texture repeat per block, independent of triangle size or facing. Original
faces are clipped at atlas tile boundaries, then at block boundaries. No new
closure faces, no scaling of geometry, no assumed authored UVs.
"""
import argparse
from collections import defaultdict
from itertools import product
import math
from pathlib import Path
from export_steam_mesh import (GROUPS, TEXTURES, MIN_CROSS_SQ, REF, add, sub, mul,
    dot, cross, face_cross, area, quantize, f32, snap, rotate, ranges, read_source,
    to_local, from_local, validate_model, write)


def unit(v):
    return mul(v, 1/math.sqrt(dot(v,v)))


def clip(poly, axis, bound, greater):
    """Vertices carry xyz and continuous UV; interpolate every channel."""
    if not poly: return []
    out=[]
    prev=poly[-1]; dp=(prev[axis]-bound)*(1 if greater else -1)
    for cur in poly:
        dc=(cur[axis]-bound)*(1 if greater else -1)
        if (dp>=0)!=(dc>=0):
            v=list(add(prev,mul(sub(cur,prev),dp/(dp-dc)))); v[axis]=float(bound)
            out.append(tuple(v))
        if dc>=0: out.append(cur)
        prev,dp=cur,dc
    clean=[]
    for p in out:
        if not clean or p!=clean[-1]: clean.append(p)
    if len(clean)>1 and clean[0]==clean[-1]: clean.pop()
    return clean


def fan(poly):
    return ((poly[0],poly[i],poly[i+1]) for i in range(1,len(poly)-1))


def tiled(t):
    n=unit(face_cross(t))
    # Deterministic face-plane frame. Prefer horizontal texture U on vertical
    # faces; use X on near-horizontal faces. Orthogonal, equal scale on both axes.
    ref=(0.,1.,0.) if abs(n[1])<.9 else (0.,0.,1.)
    u=unit(cross(ref,n)); v=cross(n,u)
    poly=[p+(dot(p,u),-dot(p,v)) for p in t]
    for i,j in product(*(range(math.floor(min(p[a] for p in poly)),
                           max(math.floor(min(p[a] for p in poly))+1,math.ceil(max(p[a] for p in poly)))) for a in (3,4))):
        q=poly
        for a,k in ((3,i),(4,j)):
            q=clip(q,a,k,True); q=clip(q,a,k+1,False)
        for tri in fan(q):
            yield tuple(p[:3]+(p[3]-i,p[4]-j) for p in tri),n


def rotate_vertex(p,facing):
    return snap(rotate(p[:3],facing))+p[3:]


def rotate_normal(n,facing):
    return sub(rotate(n,facing),rotate((0.,0.,0.),facing))


def cells(tri,n,facing):
    t=tuple(rotate_vertex(p,facing) for p in tri); n=rotate_normal(n,facing)
    for cell in ranges(tuple(p[:3] for p in t),n):
        q=list(t)
        for a,k in enumerate(cell):
            q=clip(q,a,k,True); q=clip(q,a,k+1,False)
        for part in fan(q):
            yield cell,tuple(sub(p[:3],cell)+p[3:] for p in part),n


def java_triangle_valid(vs):
    """Match Java float subtraction before widening to double, and float bake.
    JsonMeshLoader uses float[] coordinates, so q[0]-p[0] is rounded
    before assignment to double. JsonMeshGeometry also rounds cross products.
    This checks the identity bake used by the exported facing-specific meshes.
    """
    p,q,r=vs
    u=tuple(f32(q[k]-p[k]) for k in range(3))
    v=tuple(f32(r[k]-p[k]) for k in range(3))
    n=cross(u,v)
    nf=tuple(f32(f32(u[a]*v[b])-f32(u[b]*v[a])) for a,b in ((1,2),(2,0),(0,1)))
    bake_sq=f32(f32(f32(nf[0]*nf[0])+f32(nf[1]*nf[1]))+f32(nf[2]*nf[2]))
    return (dot(n,n)>MIN_CROSS_SQ and bake_sq>f32(MIN_CROSS_SQ)
            and all(dot(n,w[5:])>0 for w in vs))


class Mesh:
    def __init__(self,space,material):
        self.space=space; self.material=material; self.vertices=[]; self.faces=[]; self.index={}
        self.area=0.; self.lost=0.; self.max_edge_error=0.; self.dropped=0
    def append(self,tri,n):
        original=tuple(p[:3] for p in tri)
        if self.space=='block' and any(x < -1e-8 or x>1+1e-8 for p in original for x in p):
            raise ValueError('Cell clipping escaped bounds')
        if any(x < -1e-8 or x>1+1e-8 for p in tri for x in p[3:]):
            raise ValueError('UV clipping escaped atlas tile')
        def vertex(p):
            xyz=tuple(min(1.,max(0.,x)) for x in p[:3]) if self.space=='block' else p[:3]
            return quantize(xyz+tuple(min(1.,max(0.,x)) for x in p[3:])+n)
        vs=tuple(vertex(p) for p in tri); xyz=tuple(p[:3] for p in vs); normal=face_cross(xyz)
        if dot(normal,normal)<=MIN_CROSS_SQ:
            self.lost+=area(original); self.dropped+=1; return
        if dot(normal,n)<=0:
            # Float32 rounding can invert only microscopic fragments. Account
            # for their actual area; reject any meaningful winding change.
            if area(original)>1e-8: raise ValueError('Winding reversal: '+repr((area(original),area(xyz),original,n,normal)))
            self.lost+=area(original); self.dropped+=1; return
        if not java_triangle_valid(vs):
            if area(original)>1e-8:
                raise ValueError('Non-microscopic triangle fails Java loader/bake arithmetic')
            self.lost+=area(original); self.dropped+=1; return
        self.area+=area(xyz)
        for i,j in ((0,1),(1,2),(2,0)):
            length=math.dist(xyz[i],xyz[j]); uv=math.dist(vs[i][3:5],vs[j][3:5])
            error=abs(length-uv); self.max_edge_error=max(self.max_edge_error,error)
            if error>2e-6: raise ValueError('UV density error: '+str(error))
        ids=[]
        for p in vs:
            if p not in self.index: self.index[p]=len(self.vertices); self.vertices.append(p)
            ids.append(self.index[p])
        self.faces.append([self.material,*ids])
    def save(self,path):
        m=dict(loader='magneticraft2:mesh',mesh_format=1,units='blocks',space=self.space,
            ambientocclusion=False,textures=TEXTURES,vertices=self.vertices,triangles=self.faces)
        validate_model(m)
        if not all(java_triangle_valid([m['vertices'][i] for i in f[1:]]) for f in m['triangles']):
            raise ValueError('Java arithmetic validation failed: '+str(path))
        write(path,m)
    def stats(self):
        return dict(triangles=len(self.faces),vertices=len(self.vertices),area=self.area,
            discarded_area=self.lost,discarded_fragments=self.dropped,max_uv_edge_error_blocks=self.max_edge_error)


def main():
    ap=argparse.ArgumentParser(description=__doc__); ap.add_argument('source',type=Path); ap.add_argument('output',type=Path); a=ap.parse_args()
    bb,stats,hashes=read_source(a.source)
    root=a.output/'assets/magneticraft2/models/multiblock/steam_engine_industrial'
    if root.exists(): raise ValueError('Use an empty output directory')
    report=dict(source_sha256=hashes,source_parts=461,reference_angle_degrees=REF,controller_origin_source=[2,0,0],
        activation='staging_only_preview_uv_unmapped_ports',uv='orthonormal face-plane projection, one sprite repeat per block',groups={},facings={},
        ports={'inlet':[1.25,3.6875,0],'exhaust':[2.75,1.25,0],'output':[5,2.125,5.25]})
    source_count=valid_count=0; fixed=[]; max_ref=0.
    for element in bb['elements']:
        group=element['name'].split()[0].lower()
        if group not in GROUPS or group in report['groups'] or element['type']!='mesh' or any(element['rotation']) or any(element['origin']): raise ValueError('Unexpected rigid group')
        if any(f['texture'] is not False for f in element['faces'].values()): raise ValueError('Refusing to overwrite authored UVs')
        world={k:tuple(v/16 for v in p) for k,p in element['vertices'].items()}
        local={k:quantize(to_local(group,p)) for k,p in world.items()}
        for k,p in world.items(): max_ref=max(max_ref,math.dist(from_local(group,local[k],REF),sub(p,(2,0,0))))
        m=Mesh('component','iron' if group in ('rod','slider') else 'dark'); original_area=0.; count=0
        for face in element['faces'].values():
            ids=face['vertices']; source_count+=1
            if len(ids)!=3: raise ValueError('Expected triangulated source')
            t=tuple(local[k] for k in ids); n=face_cross(t)
            if dot(n,n)<=MIN_CROSS_SQ: continue
            count+=1; valid_count+=1; original_area+=area(t)
            for tri,normal in tiled(t):
                m.append(tri,normal)
                if group=='fixed': fixed.append((tri,normal))
        if abs(m.area-original_area)>max(1e-5,original_area*2e-6): raise ValueError('Component area drift: '+group)
        m.save(root/(group+'.json')); report['groups'][group]=dict(source_valid_triangles=count,source_area=original_area,**m.stats())
    if set(report['groups'])!=set(GROUPS) or source_count!=8510 or source_count!=stats['total_triangles'] or valid_count!=8314 or max_ref>2e-6: raise ValueError('Source or transform contract mismatch')
    report['maximum_reference_pose_error_blocks']=max_ref
    for facing in ('south','east','north','west'):
        meshes=defaultdict(lambda:Mesh('block','dark'))
        for tri,n in fixed:
            for cell,part,normal in cells(tri,n,facing): meshes[cell].append(part,normal)
        meshes={k:m for k,m in meshes.items() if m.faces}
        if len(meshes)!=77: raise ValueError('Unexpected render-cell coverage: '+facing+' '+str(len(meshes)))
        total=sum(m.area for m in meshes.values()); expected=report['groups']['fixed']['source_area']
        if abs(total-expected)>max(1e-5,expected*2e-6): raise ValueError('Block split area drift: '+facing)
        for cell,m in sorted(meshes.items()): m.save(root/facing/('part_'+'_'.join(map(str,cell))+'.json'))
        report['facings'][facing]=dict(parts=len(meshes),triangles=sum(len(m.faces) for m in meshes.values()),
            source_area_blocks2=expected,output_area_blocks2=total,discarded_area_blocks2=sum(m.lost for m in meshes.values()),
            max_uv_edge_error_blocks=max(m.max_edge_error for m in meshes.values()),required_render_cells=[list(k) for k in sorted(meshes)])
    write(a.output/'mesh_export_report.json',report)
    print('Wrote 312 validated model JSONs; preview only.'); print('Groups:',{k:{'triangles':v['triangles'],'max_uv_edge_error_blocks':v['max_uv_edge_error_blocks']} for k,v in report['groups'].items()})
    print('Facings:',{k:{x:y for x,y in v.items() if x!='required_render_cells'} for k,v in report['facings'].items()})

if __name__=='__main__': main()
