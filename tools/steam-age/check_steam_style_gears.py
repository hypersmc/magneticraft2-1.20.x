#!/usr/bin/env python3
"""Recheck the reviewed source spur pair from the actual convex pieces.
Requires shapely. Sampled planar non-intersection, not 3D FCL or a stress test.
"""
import argparse, hashlib, json
from pathlib import Path
from shapely.geometry import MultiPoint
from shapely.ops import unary_union
from shapely.affinity import rotate


def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('source',type=Path);args=p.parse_args()
    root=args.source
    hashes={name:h for h,name in (line.split(None,1) for line in (root/'SHA256SUMS.txt').read_text().splitlines())}
    def read(name):
        data=(root/name).read_bytes()
        if hashlib.sha256(data).hexdigest()!=hashes[name]:raise ValueError('Source hash mismatch '+name)
        return json.loads(data)
    parts=read('geometry.json')['parts'];old=read('accepted_physical_geometry.json')['parts'];contract=read('connection_manifest.json')
    new={q['name']:q for q in parts};invariant=0
    for q in old:
        k=q['name']
        if q['group'] in ('slider','rod') or q['category']=='guide' or k.startswith(('crank_cheek','crankpin','bearing_housing','guide_support')):
            if new[k]!=q:raise ValueError('Accepted invariant changed: '+k)
            invariant+=1
    def profile(prefix):
        return unary_union([MultiPoint([(v[1],v[2]) for v in q['vertices']]).convex_hull for q in parts if q['name'].startswith(prefix) and ('root' in q['name'] or 'tooth' in q['name'])])
    g1=profile('transfer_input');g2=profile('transfer_output')
    assert g1.is_valid and g2.is_valid
    c1,c2=contract['transmission']['centres_yz'];max_overlap=0.;gaps=[]
    for i in range(3601):
        a=i/10;p=rotate(g1,a,origin=c1);q=rotate(g2,-a,origin=c2)
        max_overlap=max(max_overlap,p.intersection(q).area);gaps.append(p.distance(q))
    assert max_overlap<1e-10 and min(gaps)>0
    result=dict(samples=3601,max_overlap_area=max_overlap,min_gap_blocks=min(gaps),max_gap_blocks=max(gaps),invariant_parts=invariant)
    print(json.dumps(result,indent=2))
if __name__=='__main__':main()
