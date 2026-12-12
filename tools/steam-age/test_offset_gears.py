import math,json,argparse
from pathlib import Path
from shapely.geometry import Polygon
from shapely.affinity import rotate,translate
D=math.hypot(.375,.25); R=D/2; N=12; M=2*R/N; A=math.radians(25)
RB=R*math.cos(A); RA=R+.8*M; RF=R-.875*M
B=.002 # circumferential backlash in blocks per mesh pair (split between gears)
inv=lambda a:math.tan(a)-a

def half(r):return math.pi/(2*N)+inv(A)-inv(math.acos(min(1,RB/max(r,RB))))-B/(4*R)
def polar(r,a):return (r*math.cos(a),r*math.sin(a))
def line(a,b,n):return [a+(b-a)*i/n for i in range(n+1)]
def gear():
 p=[]
 for k in range(N):
  c=k*2*math.pi/N
  for a in line(c-math.pi/N,c-half(RF),6):p.append(polar(RF,a))
  radii=([RF]+line(RB,RA,24)) if RF<RB else line(RF,RA,24)
  for r in radii[1:]:p.append(polar(r,c-half(r)))
  for a in line(c-half(RA),c+half(RA),12)[1:]:p.append(polar(RA,a))
  for r in list(reversed(radii))[1:]:p.append(polar(r,c+half(r)))
  for a in line(c+half(RF),c+math.pi/N,6)[1:]:p.append(polar(RF,a))
 return Polygon(p)
p=gear();assert p.is_valid
max_overlap=0;min_gap=1
for i in range(1201):
 a=30*i/1200
 g1=rotate(p,a,origin=(0,0));g2=translate(rotate(p,180-180/N-a,origin=(0,0)),D,0)
 max_overlap=max(max_overlap,g1.intersection(g2).area);min_gap=min(min_gap,g1.distance(g2))
cr=(2*math.sqrt(RA**2-RB**2)-D*math.sin(A))/(math.pi*M*math.cos(A))
report=dict(status='planar_candidate_not_runtime',center_distance_blocks=D,pitch_radius=R,root=RF,tip=RA,shaft_radius=.1875,root_margin=RF-.1875,tip_shaft_clearance=D-RA-.1875,contact_ratio=cr,max_sampled_overlap_area=max_overlap,min_sampled_gap=min_gap,axial_band=[4.9375,5.0],input_center_yz=[2.125,5.25],output_center_yz=[2.5,5.5],ratio=-1,teeth=N,pressure_angle_degrees=25,samples=1201,outline=list(p.exterior.coords))
assert max_overlap<1e-10 and cr>1 and RF>.1875 and D>RA+.1875
ap=argparse.ArgumentParser(description='Sample planar gear mesh for offset-output design candidate');ap.add_argument('output',type=Path);args=ap.parse_args()
args.output.parent.mkdir(parents=True,exist_ok=True);args.output.write_text(json.dumps(report,separators=(',',':'))+'\n')
print({k:v for k,v in report.items() if k!='outline'})
