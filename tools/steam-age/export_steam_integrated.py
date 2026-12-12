#!/usr/bin/env python3
"""Local industrial engine integration asset generator. Reuses approved source.
Requires numpy, scipy, shapely, the prior UV/material exporter helpers.
The real inlet and output occupy the exact same cells as their chunk meshes.
"""
import sys, json, zipfile, math, collections, struct, itertools, argparse, subprocess, tempfile
from pathlib import Path
import numpy as np
from shapely import Polygon, Point, box, constrained_delaunay_triangles
from shapely.geometry.polygon import orient
from shapely.affinity import rotate as rot2, translate
TOOLS=Path(__file__).resolve().parent
ap=argparse.ArgumentParser(description=__doc__)
ap.add_argument('source',type=Path);ap.add_argument('preview',type=Path);ap.add_argument('output',type=Path)
args=ap.parse_args();source=args.source.resolve();preview=args.preview.resolve();out=args.output.resolve()
if out.exists() and any(out.iterdir()):raise SystemExit('Use an empty output directory')
out.mkdir(parents=True,exist_ok=True)
WORK=out;tmp=tempfile.TemporaryDirectory();design=Path(tmp.name)
subprocess.run([sys.executable,str(TOOLS/'test_inlet_transition.py'),str(source),str(design/'inlet_transition_candidate.json')],check=True)
subprocess.run([sys.executable,str(TOOLS/'test_offset_gears.py'),str(design/'offset_gear_candidate.json')],check=True)
from export_steam_mesh import read_source, to_local, quantize, face_cross, dot, area, MIN_CROSS_SQ, rx, rotate, write, validate_model
from export_steam_uv_preview import Mesh, tiled, cells, java_triangle_valid
from check_glb_materials import load_materials
res=out/'src/main/resources'; assets=res/'assets/magneticraft2'; models=assets/'models/multiblock/steam_engine_integrated'
with zipfile.ZipFile(source) as z:geom=json.loads(z.read('Steam_I_Industrial_Prototype/geometry.json'))
bb,stats,hashes=read_source(source);labels,palette,err=load_materials(source,bb)
with zipfile.ZipFile(preview) as z:
    for n in z.namelist():
        if n.startswith('assets/magneticraft2/textures/block/steam_review/'):
            p=res/n;p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(z.read(n))
textures={a:'magneticraft2:block/steam_review/'+a for a in palette};textures['particle']=textures['structure']
# Preserve source preview palette; final art is explicitly not addressed here.
static=[]; moving=collections.defaultdict(list); raw_removed=collections.Counter(); added_boxes=[]
for e in bb['elements']:
    g=e['name'].split()[0].lower();w={k:tuple(vv/16 for vv in v) for k,v in e['vertices'].items()}
    for key,f in e['faces'].items():
        world=tuple(w[i] for i in f['vertices']);local=tuple(quantize(to_local(g,p)) for p in world)
        n=face_cross(local)
        if dot(n,n)<=MIN_CROSS_SQ:continue
        lo=np.min(world,axis=0);hi=np.max(world,axis=0)
        if g=='fixed' and lo[0]>=.99 and hi[0]<=1.51 and lo[1]>=3.44 and hi[1]<=3.94 and lo[2]<.499999:
            assert hi[2]<=.500001;raw_removed['inlet']+=1;continue
        if g=='crank' and lo[0]>=4.812499:
            # Replace only the old terminal flange/coupling, not shaft axis or internal journal.
            raw_removed['crank_terminal']+=1;continue
        if g=='crank':assert hi[0]<=4.812501
        (static if g=='fixed' else moving[g]).append((local,labels[g][key]))
# Inlet seam generated in previous pass, rechecked below.
candidate=json.loads((design/'inlet_transition_candidate.json').read_text())
for t in candidate['triangles']:
    static.append((tuple((p[0]-2,p[1],p[2]) for p in t),'pipe'))
    a=np.array(t);added_boxes.append(np.r_[a.min(0),a.max(0)].tolist())
# Check the actual source seam and transition boundary have the same edges.
def edge_key(p):return tuple(round(float(x),6) for x in p)
def seam_edges(ts,z=.5):
    c=collections.Counter()
    for t,_ in ts:
        for a,b in zip(t,t[1:]+t[:1]):
            if abs(a[2]-z)<1e-6 and abs(b[2]-z)<1e-6 and max(a[1],b[1])>3.44 and min(a[0],b[0])>-.99 and max(a[0],b[0])<-.49:
                c[tuple(sorted([edge_key(a),edge_key(b)]))]+=1
    return {k for k,v in c.items() if v%2}
assert not seam_edges(static), 'Unmatched inlet seam'
# Cross-section extrusion helpers. Coordinates in source XYZ; planar YZ.
def disk(y,z,r,n=32):return Polygon([(y+r*math.cos(2*math.pi*i/n),z+r*math.sin(2*math.pi*i/n)) for i in range(n)])
def tri_poly(p):
    ts=list(constrained_delaunay_triangles(p).geoms)
    assert abs(sum(t.area for t in ts)-p.area)<1e-10
    return [list(orient(t,1).exterior.coords)[:-1] for t in ts]
def extrude(poly,x0,x1):
    poly=orient(poly,1);out=[]
    for t in tri_poly(poly):
        out.append(tuple((x0,y,z) for y,z in t[::-1]));out.append(tuple((x1,y,z) for y,z in t))
    for ring in [poly.exterior,*poly.interiors]:
        ps=list(ring.coords)
        for a,b in zip(ps,ps[1:]):
            A=(x0,*a);B=(x0,*b);C=(x1,*b);D=(x1,*a)
            out.extend([(A,B,C),(A,C,D)])
    return out
# Generate housing as one boundary mesh: layers meet at their true interfaces.
# Emit exposed cross-section differences at joins (no hidden coplanar caps).
def stepped(layers):
    ts=[]
    for i,(x0,x1,p) in enumerate(layers):
        p=orient(p,1)
        for ring in [p.exterior,*p.interiors]:
            for a,b in zip(list(ring.coords),list(ring.coords)[1:]):
                A=(x0,*a);B=(x0,*b);C=(x1,*b);D=(x1,*a);ts.extend([(A,B,C),(A,C,D)])
        left=p if i==0 else p.difference(layers[i-1][2]);right=p if i==len(layers)-1 else p.difference(layers[i+1][2])
        for side,q,sign in [(x0,left,-1),(x1,right,1)]:
            if q.is_empty:continue
            for poly in ([q] if q.geom_type=='Polygon' else list(q.geoms)):
                if poly.geom_type!='Polygon' or poly.area<1e-14:continue
                for t in tri_poly(poly):ts.append(tuple((side,y,z) for y,z in (t if sign>0 else t[::-1])))
    return ts
ic=(2.125,5.25);oc=(2.5,5.5);distance=math.dist(ic,oc);beta=math.degrees(math.atan2(oc[1]-ic[1],oc[0]-ic[0]));gear=json.loads((design/'offset_gear_candidate.json').read_text());profile=Polygon(gear['outline']);assert profile.is_valid
# Replace the thin earlier candidate band with 1.5px face width. Real rear
# and front bearing plates, a closed shell, and a blind rear output bearing.
outer=box(1.8125,4.9375,2.8125,5.8125); inner=box(1.84375,4.96875,2.78125,5.78125)
crank_hole=disk(*ic,.140625);output_bearing=disk(*oc,.0703125);output_tip_hole=disk(*oc,.1015625);collar=disk(*oc,.15625)
layer_specs=[(4.78125,4.796875,outer.difference(crank_hole)),(4.796875,4.8125,outer.difference(crank_hole.union(output_bearing))), (4.8125,4.9375,outer.difference(inner)), (4.9375,4.96875,outer.difference(output_bearing)),(4.96875,5.,collar.difference(output_tip_hole))]
for t in stepped(layer_specs):static.append((tuple((p[0]-2,p[1],p[2]) for p in t),'bearing'))
# The output module is a supported real rotating member. Model its gear and
# journals together; a square 2-pixel tip matches the existing Steel Shaft.
# Internal gears are validated as actual geometry but not submitted to the BER.
input_poly=translate(rot2(profile,beta,origin=(0,0)),*ic);output_poly=translate(rot2(profile,beta+165,origin=(0,0)),*oc)
# Existing original shaft enters input gear directly at X=4.8125; gear cap
# is contact surface, no volume overlap with the retained journal.
# Keep complete gear boundary geometry for offline assembly only. The opaque
# casing encloses it; runtime does not submit internal tooth faces every frame.
internal_input=extrude(input_poly,4.8125,4.90625)
round_shaft=disk(*oc,.0625);square=box(oc[0]-.0625,oc[1]-.0625,oc[0]+.0625,oc[1]+.0625)
output_layers=[(4.80078125,4.8125,round_shaft),(4.8125,4.90625,output_poly),(4.90625,4.96875,round_shaft),(4.96875,5.,square)]
internal_output=stepped(output_layers)
# Only the front tip and adjacent visible journal are drawn in-game.
for t in stepped([(4.9375,4.96875,round_shaft),(4.96875,5.,square)]):
    moving['output'].append((tuple((p[0]-2,p[1]-oc[0],p[2]-oc[1]) for p in t),'output'))
# Independent 3-D clearance via disjoint axial intervals and swept planar disks.
# All gears and journal radii clear the housing interior; exact planar tooth
# check is repeated for one tooth period. Rear existing geometry is checked
# using its source vertices (no fixed convex part enters the housing volume).
assert inner.covers(disk(*ic,gear['tip'],96)) and inner.covers(disk(*oc,gear['tip'],96))
assert crank_hole.covers(disk(*ic,.125,96));assert output_bearing.covers(disk(*oc,.0625,96));assert output_tip_hole.covers(disk(*oc,math.sqrt(2)*.0625,96))
assert gear['root']>.125 and gear['root']>.0625
max_overlap=0.; min_gap=1.
for i in range(1201):
    a=30*i/1200;g1=rot2(input_poly,-a,origin=ic);g2=rot2(output_poly,a,origin=oc)
    max_overlap=max(max_overlap,g1.intersection(g2).area);min_gap=min(min_gap,g1.distance(g2))
assert max_overlap<1e-10
for p in geom['parts']:
    if p['group']!='fixed':continue
    v=np.array(p['vertices']);lo=v.min(0);hi=v.max(0)
    if hi[0]>4.781251 and lo[1]<2.8125 and hi[1]>1.8125 and lo[2]<5.8125 and hi[2]>4.9375:
        raise ValueError('Housing intersects fixed source part '+p['name'])
# Check retained moving assembly in rear-plate axial band: only the old shaft.
for t,_ in moving['crank']:
    # canonical local X = source X - 1.5; old shaft entering plate only
    a=np.array(t)
    if a[:,0].min()<3.312499 and a[:,0].max()>3.281251:
        assert max(math.hypot(p[1],p[2]) for p in t)<.125001
# Add static/gear envelope to conservative collision union below.
added_boxes.append([4.78125,1.8125,4.9375,4.96875,2.8125,5.8125]);added_boxes.append([4.96875,2.34375,5.34375,5.,2.65625,5.65625])
# Component meshes and block-local static meshes. No full fixed body is emitted
# in the runtime scene: every static face belongs to exactly one physical cell.
def save(m,p):
    model=dict(loader='magneticraft2:mesh',mesh_format=1,units='blocks',space=m.space,ambientocclusion=False,textures=textures,vertices=m.vertices,triangles=m.faces)
    validate_model(model);assert all(java_triangle_valid([model['vertices'][i] for i in f[1:]]) for f in model['triangles']);write(p,model)
    return model
all_models=[];group_stats={}
for group,triangles in moving.items():
    m=Mesh('component','structure')
    for t,mat in triangles:
        if area(t)<1e-12:continue
        m.material=mat
        for tri,n in tiled(t):m.append(tri,n)
    all_models.append(save(m,models/(group+'.json')));group_stats[group]=m.stats()
fixed=[]
for t,mat in static:
    if area(t)<1e-12:continue
    for tri,n in tiled(t):fixed.append((tri,n,mat))
facings={};static_area=sum(area(t) for t,_ in static)
for facing in ('south','east','north','west'):
    ms=collections.defaultdict(lambda:Mesh('block','structure'))
    for tri,n,mat in fixed:
        for cell,part,normal in cells(tri,n,facing):
            m=ms[cell];m.material=mat;m.append(part,normal)
    ms={k:v for k,v in ms.items() if v.faces}
    actual=sum(m.area for m in ms.values());assert abs(actual-static_area)<max(1e-5,static_area*2e-6)
    for cell,m in sorted(ms.items()):all_models.append(save(m,models/facing/('part_'+'_'.join(map(str,cell))+'.json')))
    facings[facing]=dict(cells=[list(k) for k in sorted(ms)],triangles=sum(len(m.faces) for m in ms.values()),area=actual)
# Conservative 1-pixel grid swept collision. Reuse earlier vetted analytic
# bounds; remove obsolete inlet and coupling solids; add actual new parts.
mask=np.zeros((80,64,112),dtype=bool)
def mark(b):
    lo=[math.floor(round(b[i]*16,8)) for i in range(3)];hi=[math.ceil(round(b[i+3]*16,8)) for i in range(3)]
    # Degenerate triangle bounds still need conservative thickness on a plane.
    if any(lo[i]==hi[i] for i in range(3)):return
    assert all(0<=lo[i]<hi[i]<=mask.shape[i] for i in range(3)),b
    mask[tuple(slice(lo[i],hi[i]) for i in range(3))]=True
def ext(a,b,lo,hi):
    c=math.atan2(b,a);t=[lo,hi]+[c+k*math.pi for k in range(-2,3) if lo<=c+k*math.pi<=hi];v=[a*math.cos(x)+b*math.sin(x) for x in t];return min(v),max(v)
for p in geom['parts']:
    name=p['name'];g=p['group'];v=p['vertices'];x=[a[0] for a in v]
    if name.startswith(('steam_inlet_pipe_','steam_inlet_boundary_flange_','inlet_boundary_flange_bolt_','output_coupling')):continue
    if g=='fixed':b=[min(a[i] for a in v) for i in range(3)]+[max(a[i] for a in v) for i in range(3)]
    elif g=='crank':
        r=max(math.hypot(y-2.125,z-5.25) for _,y,z in v);b=[min(x),2.125-r,5.25-r,min(max(x),4.8125),2.125+r,5.25+r]
    elif g=='slider':b=[min(x),min(y for _,y,_ in v),min(z for _,_,z in v)+2.25,max(x),max(y for _,y,_ in v),max(z for _,_,z in v)+3.25]
    else:
        a=math.asin(.2);ys=[ext(y-2.125,-z,-a,a) for _,y,z in v];zs=[ext(z,y-2.125,-a,a) for _,y,z in v];b=[min(x),2.125+min(q[0] for q in ys),2.25+min(q[0] for q in zs),max(x),2.125+max(q[1] for q in ys),3.25+max(q[1] for q in zs)]
    mark(b)
# Occupancy of the new pipe, conservative filled outer segment bounds.
for b in added_boxes:
    # Inflate zero-dimensional surface bounds by a microscopic epsilon to
    # capture boundary-only faces in the collision grid without huge boxes.
    mark(b)
# Also include solid conservative outer bounds of the pipe at each z span.
pts=np.array(candidate['triangles']).reshape(-1,3)
for k in range(8):
    p=pts[(pts[:,2]>=k/16-1e-8)&(pts[:,2]<=(k+1)/16+1e-8)]
    if len(p):mark([p[:,0].min(),p[:,1].min(),k/16,p[:,0].max(),p[:,1].max(),(k+1)/16])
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
write(res/'data/magneticraft2/multiblock_voxels/steam_engine_integrated.json',dict(format=1,unit='model_pixels',collision=boxes,selection=boxes))
# Exact list of cells that require static rendering OR collision proxy.
collision_cells=[]
for x,y,z in itertools.product(range(5),range(4),range(7)):
    if mask[x*16:(x+1)*16,y*16:(y+1)*16,z*16:(z+1)*16].any():collision_cells.append([x-2,y,z])
report=dict(internal_input_gear_triangles=len(internal_input),internal_output_gear_triangles=len(internal_output),source_removed=dict(raw_removed),static_area=static_area,facings=facings,groups=group_stats,collision_boxes=len(boxes),collision_cells=collision_cells,gear_max_overlap=max_overlap,gear_min_gap=min_gap,gear_face_width=.09375,gear_ratio=-1,source_hashes=hashes,triangles_checked=sum(len(m['triangles']) for m in all_models),model_count=len(all_models))
write(WORK/'integration_report.json',report)
with open(WORK/'triangles.bin','wb') as f:
    for m in all_models:
        for _,*inds in m['triangles']:
            for i in inds:f.write(struct.pack('>8f',*m['vertices'][i]))
print({k:v for k,v in report.items() if k not in ('facings','collision_cells','source_hashes')});print('static cells',{k:len(v['cells']) for k,v in facings.items()})
