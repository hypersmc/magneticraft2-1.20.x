import json,zipfile,struct,math,hashlib,collections
from pathlib import Path
import numpy as np
from scipy.spatial import cKDTree
from export_steam_mesh import to_local, quantize, REF, face_cross, dot, MIN_CROSS_SQ

def load_materials(source,bb):
    with zipfile.ZipFile(source) as z:
        names={Path(p).name:p for p in z.namelist() if not p.endswith('/')}
        b=z.read(names['Steam_I_Industrial.glb']); manifest=json.loads(z.read(names['SHA256_MANIFEST.json']))
        if hashlib.sha256(b).hexdigest()!=manifest['Steam_I_Industrial.glb']:raise ValueError('GLB hash mismatch')
    l,t=struct.unpack_from('<II',b,12); assert t==0x4e4f534a
    j=json.loads(b[20:20+l]); bl,bt=struct.unpack_from('<II',b,20+l);assert bt==0x004e4942
    data=b[28+l:28+l+bl]
    def read(i):
        a=j['accessors'][i];v=j['bufferViews'][a['bufferView']];dtype={5126:'<f4',5125:'<u4',5123:'<u2',5121:'u1'}[a['componentType']];n={'SCALAR':1,'VEC3':3}[a['type']];dt=np.dtype(dtype);return np.ndarray((a['count'],n),dtype=dt,buffer=data,offset=v.get('byteOffset',0)+a.get('byteOffset',0),strides=(v.get('byteStride',dt.itemsize*n),dt.itemsize)).copy()
    mat_names=[m['name'].split(' —')[0] for m in j['materials']]; palette={k:float(m['pbrMetallicRoughness']['baseColorFactor'][0]) for k,m in zip(mat_names,j['materials'])}
    def pose_source(g,p):
        x,y,z=p; t=math.radians(REF); cy=2.125+.5*math.sin(t);cz=5.25-.5*math.cos(t);sz=cz-math.sqrt(2.5**2-(cy-2.125)**2);a=math.atan2(cy-2.125,cz-sz)
        # glTF coordinates are Blender X, Z, -Y. Mesh coordinates relative to parent.
        if g=='fixed': return (x,y,z)
        if g=='crank':return (x,2.125+math.cos(t)*y-math.sin(t)*z,5.25+math.sin(t)*y+math.cos(t)*z)
        if g=='slider':return (x,y,z+sz)
        return (x,2.125+math.cos(a)*y+math.sin(a)*z,sz-math.sin(a)*y+math.cos(a)*z)
    results={}; counts={}; maxerr=0
    for e in bb['elements']:
        g=e['name'].split()[0].lower();node=next(n for n in j['nodes'] if n['name'].split()[0].lower()==g and 'mesh' in n);mesh=j['meshes'][node['mesh']]
        ref=[];labels=[]
        for p in mesh['primitives']:
            xyz=read(p['attributes']['POSITION']); world=np.array([pose_source(g,(-float(z),float(y),float(x))) for x,y,z in xyz]); tri=world[read(p['indices']).reshape(-1,3)];ref.extend(tri);labels.extend([mat_names[p['material']]]*len(tri))
        ref=np.array(ref); assert len(ref)==len(e['faces']); tree=cKDTree(ref.mean(axis=1)); world={k:np.array(v)/16 for k,v in e['vertices'].items()}; matches={}; c=collections.Counter();amb=0
        for key,f in e['faces'].items():
            t=np.array([world[k] for k in f['vertices']]); local=[quantize(to_local(g,p)) for p in t];n=face_cross(local)
            if dot(n,n)<=MIN_CROSS_SQ: continue
            near=tree.query_ball_point(t.mean(axis=0),2e-6); candidates=[]
            for i in near:
                # compare unordered corners; valid faces are nondegenerate.
                d=np.linalg.norm(t[:,None,:]-ref[i][None,:,:],axis=2);err=max(d.min(axis=0).max(),d.min(axis=1).max());
                if err<2e-6:candidates.append((err,labels[i],i))
            if not candidates: raise ValueError(f'No GLB material match {g} {key} {t}')
            candidates.sort();err,label,_=candidates[0];maxerr=max(maxerr,err)
            if len({l for er,l,i in candidates})>1:amb+=1
            matches[key]=label;c[label]+=1
        results[g]=matches;counts[g]=dict(c);print(g,'matched',len(matches),'ambiguous',amb,'materials',dict(c));
        if amb:raise ValueError('Ambiguous material mapping')
    print('max material triangle match error blocks:',maxerr)
    return results,palette,maxerr
