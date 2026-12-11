#!/usr/bin/env python3
"""Export the cleaned Steam I industrial review package to Magneticraft2 mesh v1.

Uses the triangulated JSON Blockbench export, not OBJ and not the intersecting
convex construction pieces. Output is a staging bundle, not a live resource
pack: physical port/blueprint ownership and production UVs are separate work.
"""
import argparse
import collections
import hashlib
import itertools
import json
import math
from pathlib import Path
import struct
import zipfile

EPS = 1e-9
MIN_CROSS_SQ = 1e-20  # Same post-float guard as JsonMeshLoader.
REF = 60.0
ORIGIN_X = 2.0
GROUPS = ('fixed', 'crank', 'rod', 'slider')
TEXTURES = {
    'dark': 'magneticraft2:block/material/dark_work_iron',
    'iron': 'minecraft:block/iron_block',
    'particle': 'magneticraft2:block/material/dark_work_iron',
}


def add(a, b): return tuple(x+y for x, y in zip(a, b))
def sub(a, b): return tuple(x-y for x, y in zip(a, b))
def mul(a, f): return tuple(x*f for x in a)
def dot(a, b): return sum(x*y for x, y in zip(a, b))
def cross(a, b): return (a[1]*b[2]-a[2]*b[1], a[2]*b[0]-a[0]*b[2], a[0]*b[1]-a[1]*b[0])
def face_cross(t): return cross(sub(t[1], t[0]), sub(t[2], t[0]))
def area(t): return math.sqrt(dot(face_cross(t), face_cross(t))) / 2

def rx(p, degrees):
    a = math.radians(degrees)
    x, y, z = p
    return x, math.cos(a)*y-math.sin(a)*z, math.sin(a)*y+math.cos(a)*z


def pose(group, angle):
    # Same engine contract and SliderCrankSolver roles as the in-game JSON.
    a = math.radians(angle-90)
    lateral = .5*math.cos(a)
    pin_y = 2.125+lateral
    pin_z = 5.25+.5*math.sin(a)
    shoe = pin_z-math.sqrt(2.5**2-lateral*lateral)
    if group == 'crank': return (-.5, 2.125, 5.25), angle-90
    if group == 'rod': return (-.5, pin_y, pin_z), 180-math.degrees(math.asin(lateral/2.5))
    if group == 'slider': return (-.5, 2.125, shoe), 0
    return (0.,0.,0.), 0


def source_pose(group, p, angle):
    # Independent equation from the accepted package's geometry.py. p is
    # the unposed SOURCE vertex (not controller-relative or role-local).
    t = math.radians(angle)
    cy = 2.125+.5*math.sin(t)
    cz = 5.25-.5*math.cos(t)
    sz = cz-math.sqrt(2.5**2-(cy-2.125)**2)
    if group == 'fixed': q = p
    elif group == 'crank': q = add(rx(sub(p, (0,2.125,5.25)), angle), (0,2.125,5.25))
    elif group == 'slider': q = add(p, (0,0,sz))
    else:
        alpha = math.degrees(math.atan2(cy-2.125,cz-sz))
        q = add(rx(sub(p,(0,2.125,0)), -alpha), (0,2.125,sz))
    return sub(q,(ORIGIN_X,0,0))


def to_local(group, world):
    translation, rotation = pose(group, REF)
    return rx(sub(sub(world,(ORIGIN_X,0,0)),translation),-rotation)


def from_local(group, p, angle):
    translation, rotation = pose(group, angle)
    return add(rx(p,rotation),translation)


def f32(n): return struct.unpack('<f',struct.pack('<f',n))[0]
def quantize(p): return tuple(f32(v) for v in p)


def snap(p):
    # Stabilize the exact integer planes of the Blender float export. No
    # off-grid detail is rounded to a grid cell or resized.
    return tuple(float(round(v)) if abs(v-round(v)) < EPS else v for v in p)


def rotate(p, facing):
    x,y,z = p
    if facing == 'south': return x,y,z
    if facing == 'west': return 1-z,y,x
    if facing == 'north': return 1-x,y,1-z
    if facing == 'east': return z,y,1-x
    raise ValueError(facing)


def clip(poly, axis, bound, greater):
    """Clip original surface only; never generate internal closure faces."""
    if not poly: return []
    out = []
    def dist(p): return (p[axis]-bound) * (1 if greater else -1)
    prev = poly[-1]
    dp = dist(prev)
    for cur in poly:
        dc = dist(cur)
        if (dp >= 0) != (dc >= 0):
            v = list(add(prev,mul(sub(cur,prev),dp/(dp-dc))))
            v[axis] = float(bound)
            out.append(tuple(v))
        if dc >= 0: out.append(cur)
        prev,dp = cur,dc
    # Remove repeated adjacent corners produced by on-plane vertices.
    dedup = []
    for p in out:
        if not dedup or p != dedup[-1]: dedup.append(p)
    if len(dedup)>1 and dedup[0] == dedup[-1]: dedup.pop()
    return dedup


def ranges(t, n):
    result=[]
    for axis in range(3):
        lo,hi=min(p[axis] for p in t),max(p[axis] for p in t)
        if lo == hi and lo == round(lo):
            # Surface exactly on a cell plane belongs to the solid side,
            # not both neighboring cells or the outside of the machine.
            k=int(lo)-(1 if n[axis]>0 else 0)
            result.append(range(k,k+1))
        else:
            result.append(range(math.floor(lo), max(math.floor(lo)+1, math.ceil(hi))))
    return itertools.product(*result)


def split_static(triangles, facing):
    cells=collections.defaultdict(list)
    source_area=output_area=discard_area=0.
    rejected=0
    for triangle in triangles:
        t=tuple(snap(rotate(p,facing)) for p in triangle)
        n=face_cross(t)
        normal=mul(n,1/math.sqrt(dot(n,n)))
        source_area+=area(t)
        for cell in ranges(t,n):
            poly=list(t)
            for axis,k in enumerate(cell):
                poly=clip(poly,axis,k,True)
                poly=clip(poly,axis,k+1,False)
            for i in range(1,len(poly)-1):
                original=(poly[0],poly[i],poly[i+1])
                offsets=tuple(sub(p,cell) for p in original)
                if any(v < -EPS or v > 1+EPS for p in offsets for v in p):
                    raise ValueError('Clipped face escaped its cell')
                local=tuple(quantize(tuple(min(1.,max(0.,v)) for v in p)) for p in offsets)
                n2=face_cross(local)
                if dot(n2,n2)<=MIN_CROSS_SQ:
                    rejected+=1; discard_area+=area(original); continue
                if dot(n,n2)<=0: raise ValueError('Clipping reversed triangle winding')
                output_area+=area(local)
                # Preserve the source face normal across all cell fragments.
                cells[cell].append((local,normal))
    if abs(source_area-output_area-discard_area)>max(1e-5,source_area*2e-6):
        raise ValueError(f'Clipping area mismatch {source_area} -> {output_area}')
    return cells, dict(source_area_blocks2=source_area,output_area_blocks2=output_area,
                       discarded_slivers=rejected,discarded_area_blocks2=discard_area,
                       surface_area_error_blocks2=output_area-source_area)


def model(triangles, space, material):
    vertices=[]; faces=[]; index={}
    for item in triangles:
        if space == 'block': t,n=item
        else:
            t=item
            n=face_cross(t); length=math.sqrt(dot(n,n))
            if length*length<=MIN_CROSS_SQ: raise ValueError('Degenerate mesh triangle')
            n=mul(n,1/length)
        ids=[]
        for p in t:
            # Explicit provisional center sample. The supplied clean JSON
            # has NO authored UV/material assignments; do not pretend to
            # unwrap it, stretch textures or import posed UV islands.
            key=tuple(quantize(p)) + (.5,.5) + tuple(quantize(n))
            if key not in index:
                index[key]=len(vertices); vertices.append(key)
            ids.append(index[key])
        faces.append([material,*ids])
    result=dict(loader='magneticraft2:mesh',mesh_format=1,units='blocks',space=space,
                ambientocclusion=False,textures=TEXTURES,vertices=vertices,triangles=faces)
    validate_model(result)
    return result


def validate_model(m):
    vs=m['vertices']; fs=m['triangles']
    assert 0<len(vs)<=65536 and 0<len(fs)<=32768
    for v in vs:
        assert len(v)==8 and all(math.isfinite(x) for x in v)
        assert all((0<=x<=1) if m['space']=='block' else (-64<=x<=64) for x in v[:3])
        assert all(0<=x<=1 for x in v[3:5]) and all(-1<=x<=1 for x in v[5:])
        assert abs(dot(v[5:],v[5:])-1)<=.002
    for alias,*inds in fs:
        assert alias in m['textures'] and len(inds)==3 and all(0<=i<len(vs) for i in inds)
        t=[vs[i][:3] for i in inds]; n=face_cross(t)
        assert dot(n,n)>MIN_CROSS_SQ and all(dot(n,vs[i][5:])>0 for i in inds)


def read_source(source):
    names=('geometry.json','Steam_I_Industrial.bbmodel','mesh_statistics.json','SHA256_MANIFEST.json')
    if source.is_dir(): data={n:(source/n).read_bytes() for n in names}
    else:
        with zipfile.ZipFile(source) as z:
            data={}
            for n in names:
                entries=[x for x in z.infolist() if x.filename.split('/')[-1]==n and not x.is_dir()]
                if len(entries)!=1 or entries[0].file_size>16_000_000: raise ValueError('Missing/oversized '+n)
                data[n]=z.read(entries[0])
    manifest=json.loads(data['SHA256_MANIFEST.json'])
    hashes={n:hashlib.sha256(data[n]).hexdigest() for n in names if n!='SHA256_MANIFEST.json'}
    if any(manifest.get(n)!=h for n,h in hashes.items()): raise ValueError('Source manifest mismatch')
    geom,bb,stats=[json.loads(data[n]) for n in names[:3]]
    if geom['units']!='blocks' or geom['envelope']!=[5,4,7] or len(geom['parts'])!=461:
        raise ValueError('Not the reviewed industrial baseline')
    if bb['resolution']!={'width':16,'height':16} or len(bb['elements'])!=4:
        raise ValueError('Unexpected review export')
    return bb,stats,hashes


def write(path, value):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(value,separators=(',',':'),allow_nan=False)+'\n',encoding='utf-8')


def main():
    ap=argparse.ArgumentParser(description=__doc__)
    ap.add_argument('source',type=Path); ap.add_argument('output',type=Path)
    args=ap.parse_args()
    bb,stats,hashes=read_source(args.source)
    root=args.output/'assets/magneticraft2/models/multiblock/steam_engine_industrial'
    if root.exists(): raise ValueError('Output model directory already exists; choose an empty staging directory')
    report={'source_sha256':hashes,'reference_angle_degrees':REF,'controller_origin_source':[2,0,0],
            'source_parts':461,'groups':{},'facings':{},'activation':'staging_only_untextured_unmapped_ports',
            'ports':{'inlet':[1.25,3.6875,0],'exhaust':[2.75,1.25,0],'output':[5,2.125,5.25]}}
    groups={}; max_ref_error=0.; source_triangles=0
    for element in bb['elements']:
        group=element['name'].split()[0].lower()
        if group not in GROUPS or group in groups or element['type']!='mesh' or any(element['rotation']) or any(element['origin']):
            raise ValueError('Unexpected rigid group')
        if any(f['texture'] is not False for f in element['faces'].values()):
            raise ValueError('This preview converter must not discard authored texture assignments')
        world={k:tuple(v/16 for v in p) for k,p in element['vertices'].items()}
        local={k:quantize(to_local(group,p)) for k,p in world.items()}
        for k,p in world.items():
            q=from_local(group,local[k],REF)
            max_ref_error=max(max_ref_error,math.dist(q,sub(p,(2,0,0))))
        triangles=[]; dropped=0; dropped_area=0.
        for face in element['faces'].values():
            ids=face['vertices']; source_triangles+=1
            if len(ids)!=3: raise ValueError('Expected triangulated clean mesh')
            t=tuple(local[k] for k in ids); n=face_cross(t)
            if dot(n,n)<=MIN_CROSS_SQ:
                dropped+=1; dropped_area+=area(tuple(world[k] for k in ids)); continue
            triangles.append(t)
        groups[group]=triangles
        material='iron' if group in ('rod','slider') else 'dark'
        m=model(triangles,'component',material)
        # Whole static body is included for visual comparison only; final
        # runtime must select either the split parts OR this model, not both.
        write(root/(group+'.json'),m)
        report['groups'][group]={'source_triangles':len(element['faces']),'exported_triangles':len(triangles),
                                 'discarded_degenerate_triangles':dropped,'discarded_source_area_blocks2':dropped_area,
                                 'indexed_vertices':len(m['vertices'])}
    if set(groups)!=set(GROUPS) or source_triangles!=stats['total_triangles'] or source_triangles!=8510:
        raise ValueError('Source mesh count mismatch')
    if max_ref_error>2e-6: raise ValueError('Pose round-trip drift: '+str(max_ref_error))
    report['maximum_reference_pose_error_blocks']=max_ref_error
    # Four independent basis points prove each rigid transform agrees with
    # the source motion at each sampled angle, not just at its rest pose.
    max_pose_error=0.
    for step in range(3601):
        angle=step/10
        for group in GROUPS:
            for p in ((0,0,0),(1,0,0),(0,1,0),(0,0,1)):
                ref=add(source_pose(group,p,REF),(2,0,0))
                actual=from_local(group,to_local(group,ref),angle)
                expected=source_pose(group,p,angle)
                max_pose_error=max(max_pose_error,math.dist(actual,expected))
    if max_pose_error>1e-10: raise ValueError('Mechanical transform drift')
    report['pose_checks']=3601*4*4
    report['maximum_analytic_transform_error_blocks']=max_pose_error
    for facing in ('south','east','north','west'):
        cells,counts=split_static(groups['fixed'],facing)
        for cell,triangles in sorted(cells.items()):
            x,y,z=cell
            write(root/facing/f'part_{x}_{y}_{z}.json',model(triangles,'block','dark'))
        report['facings'][facing]=dict(counts,parts=len(cells),triangles=sum(map(len,cells.values())),
                                        required_render_cells=[list(k) for k in sorted(cells)])
    report['notes']=['No new runtime port or ownership rules; use report to update V2 filler/real-module/air-anchor ownership.',
                     'Cleaned review JSON contains no authored UVs. Preview samples existing textures at their center only.',
                     'No OBJ input or output. Static source surfaces clipped without creating closure faces; original face normals retained across fragments.',
                     'Degenerate triangles discarded explicitly; source area loss reported. No FCL or Minecraft runtime test.']
    write(args.output/'mesh_export_report.json',report)
    print(json.dumps({k:v for k,v in report.items() if k!='facings'},indent=2))
    print(json.dumps({k:{a:b for a,b in v.items() if a!='required_render_cells'} for k,v in report['facings'].items()},indent=2))


if __name__=='__main__': main()
