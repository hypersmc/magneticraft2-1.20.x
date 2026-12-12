import math, struct, itertools
import numpy as np
EPS=1e-9; MIN_CROSS_SQ=1e-20
add=lambda a,b:tuple(x+y for x,y in zip(a,b))
sub=lambda a,b:tuple(x-y for x,y in zip(a,b))
mul=lambda a,f:tuple(x*f for x in a)
dot=lambda a,b:sum(x*y for x,y in zip(a,b))
def cross(a,b):return (a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0])
def face_cross(t):return cross(sub(t[1],t[0]),sub(t[2],t[0]))
def area(t):return math.sqrt(dot(face_cross(t),face_cross(t)))/2
def rx(p,deg):
 a=math.radians(deg);x,y,z=p;return x,math.cos(a)*y-math.sin(a)*z,math.sin(a)*y+math.cos(a)*z
def pose(group,angle):
 a=math.radians(angle-90);lateral=.5*math.cos(a);pin_y=2.125+lateral;pin_z=5.25+.5*math.sin(a);shoe=pin_z-math.sqrt(2.5**2-lateral*lateral)
 if group=='crank':return (-.5,2.125,5.25),angle-90
 if group=='rod':return (-.5,pin_y,pin_z),180-math.degrees(math.asin(lateral/2.5))
 if group=='slider':return (-.5,2.125,shoe),0
 return (0.,0.,0.),0
def to_local(g,p):
 t,r=pose(g,60);return rx(sub(sub(p,(2.,0,0)),t),-r)
def f32(n):return struct.unpack('<f',struct.pack('<f',n))[0]
def quantize(p):return tuple(f32(v) for v in p)
def snap(p):return tuple(float(round(v)) if abs(v-round(v))<EPS else v for v in p)
def rotate(p,f):
 x,y,z=p
 return {'south':(x,y,z),'west':(1-z,y,x),'north':(1-x,y,1-z),'east':(z,y,1-x)}[f]
def ranges(t,n):
 result=[]
 for axis in range(3):
  lo,hi=min(p[axis] for p in t),max(p[axis] for p in t)
  if lo==hi and lo==round(lo):
   k=int(lo)-(1 if n[axis]>0 else 0);result.append(range(k,k+1))
  else:result.append(range(math.floor(lo),max(math.floor(lo)+1,math.ceil(hi))))
 return itertools.product(*result)
def unit(v):return mul(v,1/math.sqrt(dot(v,v)))
def clip(poly,axis,bound,greater):
 if not poly:return []
 out=[];prev=poly[-1];dp=(prev[axis]-bound)*(1 if greater else -1)
 for cur in poly:
  dc=(cur[axis]-bound)*(1 if greater else -1)
  if (dp>=0)!=(dc>=0):
   v=list(add(prev,mul(sub(cur,prev),dp/(dp-dc))));v[axis]=float(bound);out.append(tuple(v))
  if dc>=0:out.append(cur)
  prev,dp=cur,dc
 clean=[]
 for p in out:
  if not clean or p!=clean[-1]:clean.append(p)
 if len(clean)>1 and clean[0]==clean[-1]:clean.pop()
 return clean
def fan(p):return ((p[0],p[i],p[i+1]) for i in range(1,len(p)-1))
def basis(n):
 ref=(0.,1.,0.) if abs(n[1])<.9 else (0.,0.,1.);u=unit(cross(ref,n));v=cross(n,u);return u,mul(v,-1)
def tiled(t,g):
 n=unit(face_cross(t));u=unit(cross((0.,1.,0.) if abs(n[1])<.9 else (0.,0.,1.),n));v=cross(n,u)
 poly=[p+(dot(p,u),-dot(p,v)) for p in t] if g=='fixed' else [p+(dot(p,u)+.371,-dot(p,v)+.419) for p in t]
 for i,j in itertools.product(*(range(math.floor(min(p[a] for p in poly)),max(math.floor(min(p[a] for p in poly))+1,math.ceil(max(p[a] for p in poly)))) for a in (3,4))):
  q=poly
  for a,k in ((3,i),(4,j)):q=clip(q,a,k,True);q=clip(q,a,k+1,False)
  for tri in fan(q):yield tuple(p[:3]+(p[3]-i,p[4]-j) for p in tri),n

def cells(tri,n,facing):
 t=tuple(snap(rotate(p[:3],facing))+p[3:] for p in tri);n=sub(rotate(n,facing),rotate((0.,0.,0.),facing))
 for cell in ranges(tuple(p[:3] for p in t),n):
  q=list(t)
  for a,k in enumerate(cell):q=clip(q,a,k,True);q=clip(q,a,k+1,False)
  for part in fan(q):yield cell,tuple(sub(p[:3],cell)+p[3:] for p in part),n

def java_triangle_valid(vs):
 p,q,r=vs;u=tuple(f32(q[k]-p[k]) for k in range(3));v=tuple(f32(r[k]-p[k]) for k in range(3));n=cross(u,v)
 nf=tuple(f32(f32(u[a]*v[b])-f32(u[b]*v[a])) for a,b in ((1,2),(2,0),(0,1)));bake_sq=f32(f32(f32(nf[0]*nf[0])+f32(nf[1]*nf[1]))+f32(nf[2]*nf[2]))
 return dot(n,n)>MIN_CROSS_SQ and bake_sq>f32(MIN_CROSS_SQ) and all(dot(n,w[5:])>0 for w in vs)
def valid_vertices(tri,n,space):
 original=tuple(p[:3] for p in tri)
 def vertex(p):
  xyz=tuple(min(1.,max(0.,x)) for x in p[:3]) if space=='block' else p[:3]
  return quantize(xyz+tuple(min(1.,max(0.,x)) for x in p[3:])+n)
 vs=tuple(vertex(p) for p in tri);xyz=tuple(p[:3] for p in vs);normal=face_cross(xyz)
 if dot(normal,normal)<=MIN_CROSS_SQ:return None
 if dot(normal,n)<=0 or not java_triangle_valid(vs):
  assert area(original)<=1e-8;return None
 return vs
