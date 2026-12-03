"""Generates the Daily pack (F15): python3 tools/levelgen/daily.py -> levels/daily.json (730 days from 2027-01-01, seed 2001)."""
import os, sys
HERE=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,HERE)
import sys,json,random,time,datetime
from multiprocessing import Pool
import levelgen as LG
from mixgen import gen_mix_level, level_json
START=datetime.date(2027,1,1)
CFG={0:(6,5,7,0),1:(6,5,7,0),2:(7,7,9,0),3:(7,7,9,0),4:(8,9,10,0),5:(8,8,8,2),6:(9,9,10,0)}  # weekday -> R,lo,hi,mixers
DAYNAME=['MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY','SUNDAY']
def job(a):
    i,seed=a; d=START+datetime.timedelta(days=i); R,lo,hi,nm=CFG[d.weekday()]
    if nm:
        ap,mc,combos,conf,_=gen_mix_level((R,R,lo,hi,nm,True,seed)); L=level_json(ap,mc,combos,conf,R,R,DAYNAME[d.weekday()])
    else:
        segs,conf,_=LG.gen_level((R,R,lo,hi,4,seed))
        cols=LG.COLORS[:]; random.Random(seed).shuffle(cols); pairs=[];sol=[]
        for k,s in enumerate(segs):
            c=cols[k]; pid=f"{c.lower()}_{k+1}"
            pairs.append({"id":pid,"color":c,"shape":LG.SHAPE[c],"start":{"row":s[0][0],"col":s[0][1]},"end":{"row":s[-1][0],"col":s[-1][1]}})
            sol.append({"pairId":pid,"path":[{"row":r,"col":cc} for r,cc in s]})
        L={"difficulty":DAYNAME[d.weekday()],"gridSize":{"rows":R,"columns":R},"pairs":pairs,"solution":sol,"difficultyRating":LG.rating(len(segs),R,R,conf)}
    L["id"]=f"daily_{i+1:04d}"; L["number"]=i+1; L["date"]=d.isoformat()
    return L
if __name__=="__main__":
    t0=time.time(); rng=random.Random(2001); jobs=[(i,rng.randrange(1<<30)) for i in range(730)]
    with Pool(2) as pool: levels=pool.map(job,jobs,chunksize=8)
    order=["id","number","date","difficulty","gridSize","pairs","mixers","solution","difficultyRating"]
    levels=[{k:l[k] for k in order if k in l} for l in levels]
    pack={"schemaVersion":2,"packId":"daily","title":"Daily Puzzle","description":"One puzzle a day, the same for everyone","startDate":START.isoformat(),"levels":levels}
    os.makedirs(LG.OUT_DIR,exist_ok=True)
    json.dump(pack,open(os.path.join(LG.OUT_DIR,"daily.json"),"w"),separators=(",",":"))
    import os; print(f"730 daily puzzles in {time.time()-t0:.0f}s, {os.path.getsize(os.path.join(LG.OUT_DIR,'daily.json'))/1e6:.1f} MB")
