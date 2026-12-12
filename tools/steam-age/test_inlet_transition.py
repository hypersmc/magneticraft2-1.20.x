import json,zipfile,math
from pathlib import Path
import numpy as np
from scipy.spatial import ConvexHull
from scipy.optimize import linprog
import argparse
ap=argparse.ArgumentParser(description='Stage a grid-centred inlet transition without modifying the source mesh')
ap.add_argument('source',type=Path);ap.add_argument('output',type=Path);args=ap.parse_args()
src=args.source
with zipfile.ZipFile(src) as z:
 root='Steam_I_Industrial_Prototype/'; geom=json.loads(z.read(root+'geometry.json')); bb=json.loads(z.read(root+'Steam_I_Industrial.bbmodel'))
R=.1875; alpha=math.radians(75); d=.3125; outer=.15625; inner=.09375
L=(d-2*R*(1-math.cos(alpha)))/math.sin(alpha)
e=np.array([.8,-.6,0.]); w=np.array([0.,0.,-1.]); k=np.cross(w,e); start=np.array([1.25,3.6875,.5])
poses=[]
for a in np.linspace(0,alpha,6):poses.append((start+R*math.sin(a)*w+R*(1-math.cos(a))*e,a))
c=poses[-1][0]+L*(math.cos(alpha)*w+math.sin(alpha)*e)
poses.append((c,alpha))
for a in np.linspace(alpha,0,6)[1:]:poses.append((c+R*(math.sin(alpha)-math.sin(a))*w+R*(math.cos(a)-math.cos(alpha))*e,a))
assert np.allclose(poses[-1][0][:2],[1.5,3.5]) and poses[-1][0][2]>.125

def ring(c,a,r):
 out=[]
 for i in range(8):
  t=math.pi/8+i*math.pi/4;p=np.array([r*math.cos(t),r*math.sin(t),0.])
  out.append(c+p*math.cos(a)+np.cross(k,p)*math.sin(a)+k*np.dot(k,p)*(1-math.cos(a)))
 return np.array(out)
outer_rings=[ring(c,a,outer) for c,a in poses]
inner_rings=[ring(c,a,inner) for c,a in poses]
for z,r in [(.125,outer),(.125,.25),(.0625,.25),(.0625,outer),(0,outer)]:outer_rings.append(ring(np.array([1.5,3.5,z]),0,r))
for z in [.125,.0625,0]:inner_rings.append(ring(np.array([1.5,3.5,z]),0,inner))
# Match exact float-exported 16 seam coordinates (do not move any retained face).
fixed=next(e for e in bb['elements'] if e['name'].startswith('FIXED'))
verts={k:np.array(p)/16 for k,p in fixed['vertices'].items()}
seam=[v for v in verts.values() if abs(v[2]-.5)<1e-6 and v[1]>3.44 and .9<v[0]<1.6]
assert len(seam)==16
err=0
for rings in (outer_rings,inner_rings):
 for i,p in enumerate(rings[0]):
  q=min(seam,key=lambda q:np.linalg.norm(q-p));err=max(err,float(np.linalg.norm(q-p)));rings[0][i]=q
assert err<2e-6
# Surface triangles. Open start, annular end, connected pipe and flange steps.
tri=[]
def sides(rings,reverse=False):
 for a,b in zip(rings,rings[1:]):
  for i in range(8):
   j=(i+1)%8
   for t in [(a[i],b[i],b[j]),(a[i],b[j],a[j])]:tri.append(t[::-1] if reverse else t)
sides(outer_rings);sides(inner_rings,True)
for i in range(8):
 j=(i+1)%8;a,b=outer_rings[-1],inner_rings[-1]
 tri.extend([(a[i],b[i],b[j]),(a[i],b[j],a[j])])
# Check collision conservatively using outer convex segment hulls. Flange is
# tested as a solid hull (a stricter condition than the actual hollow ring).
def hull(p):
 p=np.array(p);return (p.min(0),p.max(0),ConvexHull(p).equations)
segments=[]
for a,b in zip(outer_rings,outer_rings[1:]):
 p=np.vstack([a,b]);
 if np.linalg.matrix_rank(p-p[0])==3:segments.append(hull(p))
old=[p for p in geom['parts'] if p['group']=='fixed' and not p['name'].startswith(('steam_inlet_pipe_','steam_inlet_boundary_flange_','inlet_boundary_flange_bolt_'))]
# In the original package the named rings are split into convex sectors.
excluded=[p['name'] for p in geom['parts'] if p['group']=='fixed' and p not in old]
print('excluded',len(excluded),excluded[:3],excluded[-3:])
others=[(p['name'],hull(p['vertices'])) for p in old]
collisions=[]; candidates=0
for idx,(lo,hi,eq) in enumerate(segments):
 assert np.all(lo>=-1e-6) and np.all(hi<=np.array([5,4,7])+1e-6)
 for name,(lo2,hi2,eq2) in others:
  if np.any(np.minimum(hi,hi2)-np.maximum(lo,lo2)<=1e-7):continue
  candidates+=1;both=np.vstack([eq,eq2]);A=np.column_stack([both[:,:3],np.ones(len(both))]);b=-both[:,3]
  res=linprog([0,0,0,-1],A_ub=A,b_ub=b,bounds=[(None,None)]*4,method='highs')
  if res.success and res.x[3]>1e-7:collisions.append((idx,name,float(res.x[3])))
print('seam error',err,'arc length axial endpoint',poses[-1][0], 'broadphase pairs',candidates,'overlaps',collisions[:20], 'count',len(collisions))
print('triangles',len(tri),'bounds',np.min(np.array(tri).reshape(-1,3),0),np.max(np.array(tri).reshape(-1,3),0))
# Export as design candidate only; the fixed union mesh and module model still need integration.
assert not collisions
out=args.output;out.parent.mkdir(parents=True,exist_ok=True)
out.write_text(json.dumps({'status':'geometry_candidate_not_runtime','source_center':[1.25,3.6875,.5],'port_center':[1.5,3.5,0],'outer_radius':outer,'bore_radius':inner,'bend_radius':R,'bend_degrees':75,'seam_error_blocks':err,'triangles':[np.array(t).tolist() for t in tri],'source_hull_overlap_count':len(collisions),'tested_hull_pairs':candidates},separators=(',',':'))+'\n')
