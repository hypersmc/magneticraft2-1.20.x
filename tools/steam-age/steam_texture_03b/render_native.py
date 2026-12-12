"""Render exported models at the existing 60-degree source review pose."""
import sys,json
from pathlib import Path
import numpy as np
from PIL import Image,ImageDraw
from mesh_helpers import rx,pose,add
OUT=Path(sys.argv[1]);AS=OUT/'pack/assets/magneticraft2';MOD=AS/'models/multiblock/steam_engine_integrated';TEX=AS/'textures/block/steam_review';pages=[np.asarray(Image.open(p).convert('RGB')) for p in sorted(TEX.glob('authored_*.png'))];foundation=np.asarray(Image.open(TEX/'foundation.png').convert('RGB'))
positions=[];uvs=[];normals=[];ids=[]
for p in sorted(list((MOD/'south').glob('*.json'))+list(MOD.glob('*.json'))):
 j=json.loads(p.read_text());a=np.array(j['vertices']);g=p.stem
 if g.startswith('part_'):
  cell=np.array([int(x) for x in g[5:].split('_')]);w=a[:,:3]+cell+[2,0,0];nn=a[:,5:]
 else:
  if g=='output':t,r=(0,2.5,5.5),-60
  else:t,r=pose(g,60)
  w=np.array([add(rx(v,r),t) for v in a[:,:3]])+[2,0,0];nn=np.array([rx(v,r) for v in a[:,5:]])
 for alias,*inds in j['triangles']:
  positions.append(w[inds]);uvs.append(a[inds,3:5]);normals.append(nn[inds[0]]);ids.append(-1 if alias=='foundation' else int(alias[4:]))
positions=np.array(positions);uvs=np.array(uvs);normals=np.array(normals)
# Render routine shared with the source preview. Foundation UV is already clipped.
code=Path(__file__).with_name('review03.py').read_text();f=code[code.index('def render(view,name,w=1500,h=960):'):code.index("render([-12,6,-5],'linkage');")];f=f.replace('(uv%1 if ids[k]==-1 else uv)','uv').replace('OFFLINE SOURCE RENDER','OFFLINE NATIVE MESH RENDER');exec(f)
render([-12,6,-5],'native_linkage');render([11,6,6],'native_output');render([-14,1,0],'native_side',1500,800)
print('Rendered native south static and 4 moving groups:',len(positions),'triangles')
