"""Generates Mix Lab (F17): python3 tools/levelgen/mixlab.py -> levels/mixlab.json (deterministic, seed 1007)."""
import os, sys
HERE=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,HERE)
import sys,json,random,time
from multiprocessing import Pool
from mixgen import *
import levelgen as LG
def job(a):
    R,C,lo,hi,nmix,ess,seed=a
    r=gen_mix_level(a); return r,R,C
if __name__=="__main__":
    t0=time.time(); rng=random.Random(1007); jobs=[]
    for n in range(1,31):
        if n<=10: R,lo,hi,nm=6,5,7,1
        elif n<=20: R,lo,hi,nm=7,7,9,(1 if n<=15 else 2)
        else: R,lo,hi,nm=8,8,8,2
        jobs.append((R,R,lo,hi,nm,n>5,rng.randrange(1<<30)))
    with Pool(2) as pool: res=pool.map(job,jobs)
    levels=[]
    for i,((ap,mc,combos,conf,tries),R,C) in enumerate(res):
        L=level_json(ap,mc,combos,conf,R,C,"MIX LAB"); L["_n"]=i; levels.append(L)
        print(f"#{i+1} {R}x{R} mixers={len(mc)} links={len(ap)} candidates={tries}",flush=True)
    # keep size progression (6x6 -> 7x7 -> 8x8); sort by rating inside each size block
    blocks=[sorted(levels[0:10],key=lambda l:l["difficultyRating"]),sorted(levels[10:20],key=lambda l:(len(l["mixers"]),l["difficultyRating"])),sorted(levels[20:30],key=lambda l:l["difficultyRating"])]
    out=[]
    for l in blocks[0]+blocks[1]+blocks[2]:
        l.pop("_n"); out.append(l)
    for n,l in enumerate(out,1):
        l["id"]=f"mixlab_{n:03d}"; l["number"]=n
    out=[{k:l[k] for k in ["id","number","difficulty","gridSize","pairs","mixers","solution","difficultyRating"]} for l in out]
    pack={"schemaVersion":2,"packId":"mixlab","title":"Mix Lab","description":"Blend two colors into a third","unlockAfter":"easy","levels":out}
    os.makedirs(LG.OUT_DIR,exist_ok=True)
    json.dump(pack,open(os.path.join(LG.OUT_DIR,"mixlab.json"),"w"),indent=2)
    print(f"done in {time.time()-t0:.0f}s")
