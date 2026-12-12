"""Texture Review 03: surface chart artwork; baseline tessellation retained.
Run: python review03.py SOURCE FOUNDATION_PNG_OR_REVIEW02_ZIP OUTPUT (numpy/scipy/shapely/Pillow).
"""
import collections, hashlib, json, math, sys, struct, zipfile
from pathlib import Path
import numpy as np
import shapely
from shapely.geometry import Polygon
from scipy.spatial import ConvexHull
from scipy.ndimage import distance_transform_edt
from PIL import Image, ImageDraw
from mesh_helpers import *
SRC=Path(sys.argv[1]); REVIEW02=Path(sys.argv[2]); OUT=Path(sys.argv[3]); OUT.mkdir(parents=True,exist_ok=True)
PACK=OUT/'pack'; AS=PACK/'assets/magneticraft2'; TEX=AS/'textures/block/steam_review'; MOD=AS/'models/multiblock/steam_engine_integrated'; TEX.mkdir(parents=True,exist_ok=True)
read=lambda p:json.loads(p.read_text())
manifest={n:h for h,n in (l.split(None,1) for l in (SRC/'SHA256SUMS.txt').read_text().splitlines())}
assert all(hashlib.sha256((SRC/n).read_bytes()).hexdigest()==h for n,h in manifest.items())
assert manifest['Steam_I_Minecraft_Style.bbmodel']=='450f61640ef45d57b82d0dbac7c13c744447f100df3da44b4114a73b7dd69fea'
assert manifest['geometry.json']=='54840c7f1e7d70cad995b311d9ae83e3db73cde0a7ccb8af7d43239a6e08a347'
bb=read(SRC/'Steam_I_Minecraft_Style.bbmodel');geom=read(SRC/'geometry.json')
# Preserve actual accepted foundation, not a new tile.
if REVIEW02.suffix.lower()=='.png':
 oldfoundation=REVIEW02.read_bytes()
else:
 with zipfile.ZipFile(REVIEW02) as z:
  oldfoundation=z.read('assets/magneticraft2/textures/block/steam_review/foundation.png')
assert hashlib.sha256(oldfoundation).hexdigest()=='6d4a73a3803c969366fee27c7084cf4bd252ad843d82df29e5d02a073175720e'
(TEX/'foundation.png').write_bytes(oldfoundation)
# Existing source part identities, used only to assign material variants.
# Map unposed convex solids to reference pose then to canonical runtime coordinates.
import importlib.util
sys.path.insert(0,str(SRC));from physical_geometry import pose as physical_pose
transforms,_=physical_pose(60)
parts=collections.defaultdict(list)
for p in geom['parts']:
 g=p['group'];cat=p['category'];name=p['name']
 if cat not in ('flywheel','fastener','industrial_steel'):continue
 a=np.array(p['vertices']);r,t=transforms[g];w=a@np.array(r).T+np.array(t)
 local=np.array([quantize(to_local(g,q)) if g=='fixed' else rx(sub(q,(2,2.5,5.5)),60) if g=='output' else to_local(g,q) for q in w]);eq=ConvexHull(local).equations
 parts[g,cat].append((name,local.min(0),local.max(0),eq))
class_counts=collections.Counter();fallback=collections.Counter()
def classify(g,mat,t):
 if mat not in ('flywheel','fastener','industrial_steel'):return mat
 c=np.mean(t,axis=0);cand=[]
 for name,lo,hi,eq in parts[g,mat]:
  if np.any(c<lo-2e-5) or np.any(c>hi+2e-5):continue
  dist=np.max(eq[:,:3]@c+eq[:,3]);
  if abs(dist)<2e-5:cand.append((abs(dist),name))
 if not cand:
  fallback[g,mat]+=1;return mat
 name=min(cand)[1]
 if mat=='flywheel':out='wheel_rim' if 'rim' in name else 'wheel_spoke' if 'spoke' in name else 'wheel_hub'
 elif mat=='fastener':out='fastener_warm' if any(k in name for k in ('chest','valve','gland','hub_bolt','bed_anchor')) else 'fastener_steel'
 elif any(k in name for k in ('steam_pipe_mating_flange','inlet_chest_square_flange','exhaust_chest_flange','exhaust_boundary_flange')):out='pipe_flange'
 elif 'bed_top_flange' in name:out='frame_flange'
 else:out=mat
 class_counts[out]+=1;return out
# Colors are albedo, not baked world lighting. One physical block = 16 texels.
PALETTE={
 'bearing':(77,77,82),'big_end':(87,84,86),'cheek':(75,75,80),'cover':(75,74,79),'crankpin':(169,166,163),'crosshead':(85,82,86),'crosshead_pin':(177,115,68),'cylinder':(170,165,165),'fastener':(151,139,125),'fastener_warm':(177,120,73),'fastener_steel':(165,161,155),'flywheel':(73,72,77),'wheel_rim':(76,75,81),'wheel_spoke':(68,68,73),'wheel_hub':(88,86,90),'guide':(158,153,151),'industrial_steel':(78,77,82),'frame_flange':(83,82,86),'journal':(165,161,159),'output':(165,162,160),'pipe':(174,109,66),'pipe_flange':(155,99,61),'piston':(158,155,153),'piston_rod':(184,180,178),'rod_shank':(173,169,168),'small_end':(87,84,86),'steam_chest':(70,69,74),'structure':(70,69,73)}
METAL={'crankpin','cylinder','guide','journal','output','piston','piston_rod','rod_shank','fastener_steel'}
COPPER={'crosshead_pin','pipe','pipe_flange','fastener_warm'}
# Collect faces in their original order, but select chart planes largest-first.
# Small slivers otherwise seed unstable normals and fragment a single face.
charts={}; faces=[]; records=[]; chart_by_material=collections.defaultdict(list)
for e in bb['elements']:
 g=e['name'].split()[0].lower();w={k:tuple(vv/16 for vv in v) for k,v in e['vertices'].items()}
 loc={k:quantize(to_local(g,p)) if g=='fixed' else rx(sub(p,(2,2.5,5.5)),60) if g=='output' else to_local(g,p) for k,p in w.items()}
 for f in e['faces'].values():
  ids=f['vertices']; t=tuple(loc[k] for k in ids); mat=f['material_category']
  if area(t)<1e-12 or dot(face_cross(t),face_cross(t))<=MIN_CROSS_SQ:continue
  n=unit(face_cross(t)); art=classify(g,mat,t)
  records.append((g,mat,art,t,tuple(w[k] for k in ids),n))
keys=[None]*len(records); merged=collections.Counter(); max_plane_delta=0.; max_projection_error=0.
for idx in sorted(range(len(records)),key=lambda i:-area(records[i][3])):
 g,mat,art,t,w,n=records[idx]
 if mat=='foundation':continue
 arr=np.asarray(t);nv=np.array(n); candidates=[]
 for key in chart_by_material[g,art]:
  ch=charts[key]; cn=ch['normal_array']; nd=float(np.linalg.norm(nv-cn))
  if nd>0.001:continue
  plane=float(np.max(np.abs((arr-ch['origin'])@cn)))
  if plane>0.000012:continue
  uv=np.column_stack((arr@ch['u']*16,arr@ch['v']*16))
  err=max(abs(math.dist(t[i],t[j])*16-math.dist(uv[i],uv[j])) for i,j in [(0,1),(1,2),(2,0)])
  if err>3.2e-5:continue
  candidates.append((plane,nd,key,uv,err))
 if candidates:
  plane,nd,key,uv,err=min(candidates,key=lambda k:(k[0],k[1],k[2]));merged[g,art]+=1
  max_plane_delta=max(max_plane_delta,plane);max_projection_error=max(max_projection_error,err)
 else:
  key=len(charts);u,v=basis(n);charts[key]={'u':u,'v':v,'n':n,'art':art,'polys':[],'g':g,'normal_array':nv,'origin':arr[0]};chart_by_material[g,art].append(key)
  uv=np.column_stack((arr@u*16,arr@v*16))
 charts[key]['polys'].append(Polygon(uv));keys[idx]=key
for (g,mat,art,t,w,n),key in zip(records,keys):faces.append((g,mat,key,t,w,n))
print('source valid',len(faces),'charts',len(charts),'hub charts',len(chart_by_material['crank','wheel_hub']),'bearing charts',len(chart_by_material['fixed','bearing']),'max plane separation',max_plane_delta,'max chart projection error px',max_projection_error,flush=True)
# Pack charts in power-of-two 512px sprites with 16 texels of nearest-edge
# extrusion, so mip4 cannot pick up a neighboring chart directly.
SIZE=512;PAD=16;pages=[];shelves=[]
for key,ch in charts.items():
 poly=shapely.union_all(ch['polys'],grid_size=0.0001)
 if poly.is_empty:poly=shapely.union_all(ch['polys'])
 if poly.is_empty:poly=ch['polys'][0]
 # Close microscopic numerical gaps between adjacent chart triangles, for paint only.
 # 0.001 texel is far below the artwork resolution. Never use this for geometry.
 closed=poly.buffer(0.001,join_style=2).buffer(-0.001,join_style=2)
 if not closed.is_empty and abs(closed.area-poly.area)<max(0.01,poly.area*0.001):poly=closed
 minx,miny,maxx,maxy=poly.bounds
 x0=math.floor(min(p.bounds[0] for p in ch['polys']));y0=math.floor(min(p.bounds[1] for p in ch['polys']));x1=math.ceil(max(p.bounds[2] for p in ch['polys']));y1=math.ceil(max(p.bounds[3] for p in ch['polys']))
 width=max(1,x1-x0);height=max(1,y1-y0);ch.update(poly=poly,x0=x0,y0=y0,w=width,h=height)
 assert width+2*PAD<=SIZE and height+2*PAD<=SIZE
for key,ch in sorted(charts.items(),key=lambda kv:(-kv[1]['h'],-kv[1]['w'],str(kv[0]))):
 w,h=ch['w']+2*PAD,ch['h']+2*PAD;placed=False
 for pi,sh in enumerate(shelves):
  for shelf in sh:
   yy,hh,xx=shelf
   if h<=hh and xx+w<=SIZE:ch.update(page=pi,x=xx+PAD,y=yy+PAD);shelf[2]+=w;placed=True;break
  if placed:break
  yy=sum(s[1] for s in sh)
  if yy+h<=SIZE:sh.append([yy,h,w]);ch.update(page=pi,x=PAD,y=yy+PAD);placed=True;break
 if not placed:shelves.append([[0,h,w]]);pages.append(np.zeros((SIZE,SIZE,3),np.uint8));ch.update(page=len(pages)-1,x=PAD,y=PAD)
 # Paint actual projected surface, no lines at the former UV tile boundaries.
 yy,xx=np.indices((ch['h'],ch['w']));px=xx+ch['x0']+.5;py=yy+ch['y0']+.5;pts=shapely.points(px,py)
 poly=ch['poly'];inside=shapely.covers(poly,pts);boundary=poly.boundary;distance=shapely.distance(boundary,pts)
 # Real boundary shading: inward one-pixel highlight/edge, with direction
 # taken in the chart plane; not a repeated rectangle on every block.
 art=ch['art'];base=np.array(PALETTE[art],dtype=float);tone=np.zeros_like(px)
 xxw=xx+ch['x0'];yyw=yy+ch['y0'];
 tone+=((xxw*19+yyw*37+(xxw//2)*7+(yyw//3)*3)%9)-4
 if art in METAL:tone+=((yyw%4)==0)*3-((yyw%7)==2)*2
 elif art in COPPER:tone+=((xxw//2+yyw//3)%3-1)*3
 else:tone+=((xxw//3+yyw//2)%3-1)*3
 # Use signed distances just outside the island to infer the outward edge.
 # No fake borders on internal triangles. Subpixel faces get a restrained
 # normal-dependent material accent instead of an overdrawn outline.
 dtop=shapely.distance(boundary,shapely.points(px,py-.38));dleft=shapely.distance(boundary,shapely.points(px-.38,py));dbot=shapely.distance(boundary,shapely.points(px,py+.38));dright=shapely.distance(boundary,shapely.points(px+.38,py))
 grad=(dbot+dright-dtop-dleft)
 amp=17 if art in METAL else 23 if art in COPPER else 19
 if art=='cylinder':amp=9 # broad shell without heavy facet outlines
 edge=(distance<.86)&inside; tone+=np.where(edge,np.where(grad>.08,amp,np.where(grad<-.08,-amp*.55,amp*.35)),0)
 tone+=np.where((distance>=.86)&(distance<1.6)&inside,2,0)
 if art=='cylinder':
  # Faceted shell: restrained material response, continuous axial grain.
  tone+=8*abs(ch['n'][1])+3*abs(ch['n'][0])
 if art=='wheel_rim':tone+=4
 if art in ('frame_flange','pipe_flange'):tone+=5
 rgb=np.clip(base+tone[...,None],0,255).astype(np.uint8)
 if inside.any():
  nearest=distance_transform_edt(~inside,return_distances=False,return_indices=True);rgb=rgb[nearest[0],nearest[1]]
 else:
  rgb[:]=np.clip(base+4,0,255).astype(np.uint8)
 rgb=np.pad(rgb,((PAD,PAD),(PAD,PAD),(0,0)),mode='edge');pi=ch['page'];x=ch['x']-PAD;y=ch['y']-PAD;pages[pi][y:y+h,x:x+w]=rgb
for i,p in enumerate(pages):Image.fromarray(p).save(TEX/f'authored_{i:02}.png')
print('atlas pages',len(pages),flush=True)
# Preserve the existing tessellation including its UV clipping cuts. New
# chart UVs are attached only AFTER baseline geometry validation.
oldtex={k:'magneticraft2:block/steam_review/'+k for k in sorted({f[1] for f in faces})};oldtex['particle']=oldtex['structure']
newtex={f'art_{i:02}':f'magneticraft2:block/steam_review/authored_{i:02}' for i in range(len(pages))};newtex['foundation']='magneticraft2:block/steam_review/foundation';newtex['particle']=oldtex['structure']
# Particle is scoped to the engine model and must resolve without relying on Review 02.
Image.new('RGB',(16,16),PALETTE['structure']).save(TEX/'structure.png')
def unrotate(p,f):
 x,y,z=p
 return {'south':(x,y,z),'west':(z,y,1-x),'north':(1-x,y,1-z),'east':(1-z,y,x)}[f]
def atlas_uv(p,ch):return ((dot(p,ch['u'])*16-ch['x0']+ch['x'])/SIZE,(dot(p,ch['v'])*16-ch['y0']+ch['y'])/SIZE)
class Mesh:
 def __init__(self,space):self.space=space;self.ov=[];self.of=[];self.oi={};self.nv=[];self.nf=[];self.ni={};self.err=0
 def append(self,tri,n,mat,key,cell=None,facing=None):
  vs=valid_vertices(tri,n,self.space)
  if vs is None:return
  new=[];alias=mat
  for v in vs:
   if key is None:nv=v
   else:
    p=unrotate(add(v[:3],cell),facing) if cell is not None else v[:3];ch=charts[key];uv=atlas_uv(p,ch);nv=quantize(v[:3]+uv+v[5:]);alias=f'art_{ch["page"]:02}'
   assert 0<=nv[3]<=1 and 0<=nv[4]<=1
   new.append(nv)
  scale=1 if key is None else SIZE/16
  for i,j in [(0,1),(1,2),(2,0)]:self.err=max(self.err,abs(math.dist(vs[i][:3],vs[j][:3])-math.dist(new[i][3:5],new[j][3:5])*scale))
  for vl,ind,fl,vertices,ma in [(self.ov,self.oi,self.of,vs,mat),(self.nv,self.ni,self.nf,new,alias)]:
   ids=[]
   for v in vertices:
    if v not in ind:ind[v]=len(vl);vl.append(v)
    ids.append(ind[v])
   fl.append([ma,*ids])
 def model(self,new):
  v,f=(self.nv,self.nf) if new else (self.ov,self.of);tx=newtex if new else oldtex
  if new:tx={k:val for k,val in tx.items() if k in {a[0] for a in f}|{'particle'}}
  return dict(loader='magneticraft2:mesh',mesh_format=1,units='blocks',space=self.space,ambientocclusion=False,textures=tx,vertices=[[float(str(np.float32(x))) for x in a] for a in v],triangles=f)
meshes={}; fixed=[]
for g,mat,key,t,w,n in faces:
 for tri,nn in tiled(t,g):
  if g=='fixed':fixed.append((tri,nn,mat,key))
  else:meshes.setdefault(g+'.json',Mesh('component')).append(tri,nn,mat,key)
for f in ['south','east','north','west']:
 ms={}
 for tri,n,mat,key in fixed:
  for cell,part,nn in cells(tri,n,f):ms.setdefault(cell,Mesh('block')).append(part,nn,mat,key,cell,f)
 for cell,m in ms.items():
  if m.nf:meshes[f+'/part_'+'_'.join(map(str,cell))+'.json']=m
# Compare reconstructed original byte hashes against known Git blob IDs.
checks={'crank.json':'148ff9b685797a543680486465e17d92a87dbbf7','rod.json':'fe03e95cfaf5f4ba3b4fe0763732e5bdf309e92d','slider.json':'5d53499f163b1fea7d6b7f23fdab171bf47470ea','output.json':'971fc3ee0c546d0eca87f6431155463f534ba359','south/part_-2_0_0.json':'d23892ea36573c1e4ede59f8e08ff3909bf1d2e1','east/part_0_0_-1.json':'df1bf400fd362099b939a6bdbd7e610496e1e142','north/part_0_0_0.json':'177e919f67e52fa42dc628822992b7de917237d5','west/part_0_0_0.json':'eb119d326f2deffb7ba18d0644688aa00d485131'}
encode=lambda j:(json.dumps(j,separators=(',',':'),allow_nan=False)+'\n').encode()
verified={};mismatch={};counts=collections.Counter();vc=collections.Counter();maxerr=0
with (OUT/'triangles.bin').open('wb') as stream:
 for name,m in meshes.items():
  old=m.model(False);new=m.model(True);blob=encode(old);sha=hashlib.sha1(b'blob '+str(len(blob)).encode()+b'\0'+blob).hexdigest()
  if name in checks:
   (verified if sha==checks[name] else mismatch)[name]=sha
  assert len(m.of)==len(m.nf) and len(m.nv)<=65536 and len(m.nf)<=32768
  for of,nf in zip(m.of,m.nf):
   ov=[m.ov[i] for i in of[1:]];nv=[m.nv[i] for i in nf[1:]]
   assert all(a[:3]+a[5:]==b[:3]+b[5:] for a,b in zip(ov,nv)) and java_triangle_valid(nv)
   if of[0]=='foundation':assert ov==nv and nf[0]=='foundation'
   for v in nv:stream.write(struct.pack('>8f',*v))
  maxerr=max(maxerr,m.err);group=name.split('/')[0] if '/' in name else 'moving';counts[group]+=len(m.nf);vc[group]+=1
  p=MOD/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(encode(new))
print('counts',counts,vc,'max uv edge error',maxerr,'git matched',verified,'mismatch',mismatch,flush=True)
assert counts=={'moving':4397,'south':11675,'east':11673,'north':11663,'west':11664} and vc=={'moving':4,'south':79,'east':79,'north':79,'west':79}
assert maxerr<3e-6,maxerr
(PACK/'pack.mcmeta').write_text(json.dumps({'pack':{'pack_format':15,'description':'Magneticraft2 Steam Engine I | Review 03b | coplanar UV seam correction'}},indent=2)+'\n')
report={'base_commit':'1325ec68bfc9eaeb3f739c022182e489906e1659','manifest_entries_verified':len(manifest),'model_counts':dict(vc),'triangle_counts':dict(counts),'baseline_git_blob_matches':verified,'baseline_git_blob_mismatches':mismatch,'max_uv_edge_error_blocks':maxerr,'geometry_and_normals_equal_to_reconstructed_baseline':True,'foundation_texture_sha256':hashlib.sha256(oldfoundation).hexdigest(),'foundation_uv_unchanged':True,'atlas_pages':len(pages),'atlas_size':SIZE,'gutter_texels':PAD,'texels_per_block':16,'charts':len(charts),'hub_charts':len(chart_by_material['crank','wheel_hub']),'fixed_bearing_charts':len(chart_by_material['fixed','bearing']),'maximum_merged_plane_distance_blocks':max_plane_delta,'maximum_merged_projection_error_pixels':max_projection_error,'classified_source_faces':dict(class_counts),'classification_fallbacks':{str(k):v for k,v in fallback.items()},'runtime_verified':False}
(OUT/'report.json').write_text(json.dumps(report,indent=2)+'\n')
# Render actual authored chart sampling on source geometry, with same camera
# and directional light as Review 02; foundation uses original projection.
pos=[];uvs=[];normals=[];ids=[]
for g,mat,key,t,w,n in faces:
 if area(w)<1e-10:continue
 if key is None:
  u,v=basis(n);uv=[(dot(p,u),dot(p,v)) for p in t];idx=-1
 else:
  ch=charts[key];uv=[atlas_uv(p,ch) for p in t];idx=ch['page']
 pos.append(w);uvs.append(uv);normals.append(unit(face_cross(w)));ids.append(idx)
positions=np.array(pos);uvs=np.array(uvs);normals=np.array(normals);foundation=np.asarray(Image.open(TEX/'foundation.png').convert('RGB'))
def render(view,name,w=1500,h=960):
 target=np.array([2.5,1.9,3.5]);back=np.array(view,dtype=float);back/=np.linalg.norm(back);right=np.cross([0,1,0],back);right/=np.linalg.norm(right);up=np.cross(back,right);xy=np.stack([(positions-target)@right,(positions-target)@up],axis=-1);depth=(positions-target)@back
 lo=xy.reshape(-1,2).min(0);hi=xy.reshape(-1,2).max(0);mid=(lo+hi)/2;scale=min((w-130)/(hi[0]-lo[0]),(h-135)/(hi[1]-lo[1]));proj=(xy-mid)*[scale,-scale]+[w/2,h/2];canvas=np.full((h,w,3),[218,215,211],np.uint8);zbuf=np.full((h,w),-np.inf);light=np.array([-.5,.9,-.4]);light/=np.linalg.norm(light);shades=.78+.22*np.maximum(0,normals@light)
 for k,t in enumerate(proj):
  a,b,c=t;den=(b[1]-c[1])*(a[0]-c[0])+(c[0]-b[0])*(a[1]-c[1]);
  if abs(den)<1e-9:continue
  x0=max(0,int(np.floor(t[:,0].min())));x1=min(w,int(np.ceil(t[:,0].max()))+1);y0=max(0,int(np.floor(t[:,1].min())));y1=min(h,int(np.ceil(t[:,1].max()))+1)
  if x1<=x0 or y1<=y0:continue
  yy,xx=np.ogrid[y0:y1,x0:x1];xx=xx+.5;yy=yy+.5;u=((b[1]-c[1])*(xx-c[0])+(c[0]-b[0])*(yy-c[1]))/den;v=((c[1]-a[1])*(xx-c[0])+(a[0]-c[0])*(yy-c[1]))/den;q=1-u-v;z=u*depth[k,0]+v*depth[k,1]+q*depth[k,2];zb=zbuf[y0:y1,x0:x1];keep=(u>=-1e-8)&(v>=-1e-8)&(q>=-1e-8)&(z>zb)
  if not keep.any():continue
  uv=u[keep,None]*uvs[k,0]+v[keep,None]*uvs[k,1]+q[keep,None]*uvs[k,2];tex=foundation if ids[k]==-1 else pages[ids[k]];sz=tex.shape[0];ij=np.floor((uv%1 if ids[k]==-1 else uv)*sz).astype(int).clip(0,sz-1);canvas[y0:y1,x0:x1][keep]=np.clip(tex[ij[:,1],ij[:,0]]*shades[k],0,255).astype(np.uint8);zb[keep]=z[keep]
 im=Image.fromarray(canvas);ImageDraw.Draw(im).text((26,h-35),'STEAM ENGINE I / REVIEW 03B / SURFACE UV SEAM CORRECTION / OFFLINE SOURCE RENDER',fill=(80,77,75));im.save(OUT/(name+'.png'))
render([-12,6,-5],'linkage');render([11,6,6],'output');render([-14,1,0],'side',1500,800)
print('DONE',flush=True)
