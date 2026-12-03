"""Colour-mixer puzzles (Mix Lab, Saturday dailies). Needs python-sat. Used by mixlab.py and daily.py."""
import sys, json, math, random, time, itertools, os, datetime
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import levelgen as LG
from pysat.solvers import Cadical153
from pysat.card import CardEnc, EncType

MIXES={('RED','BLUE'):'PURPLE',('RED','YELLOW'):'ORANGE',('BLUE','YELLOW'):'GREEN',('RED','WHITE'):'PINK',('BLUE','WHITE'):'CYAN'}
TWO_MIX_SETS=[[('RED','YELLOW'),('BLUE','WHITE')],[('BLUE','YELLOW'),('RED','WHITE')]]

def sat_count_mix(R,C,pairs,mixers,limit=2,max_iters=800):
    """pairs: list of (a,b) cells; a pair whose b is a mixer cell ends in the mixer.
       mixers: list of (cell, kA, kB) — pair indices of the two input paths."""
    K=len(pairs); mx={m[0]:m for m in mixers}
    cells=[(r,c) for r in range(R) for c in range(C)]
    top=[0]
    def nv(): top[0]+=1; return top[0]
    X={(cell,k):nv() for cell in cells if cell not in mx for k in range(K)}
    E={}
    for (r,c) in cells:
        for dr,dc in ((0,1),(1,0)):
            n=(r+dr,c+dc)
            if n[0]<R and n[1]<C: E[((r,c),n)]=nv()
    inc={cell:[] for cell in cells}
    for (a,b),v in E.items(): inc[a].append((v,b)); inc[b].append((v,a))
    ends={}
    for k,(a,b) in enumerate(pairs):
        ends[a]=k
        if b not in mx: ends[b]=k
    cl=[]
    def card_eq(lits,bound):
        enc=CardEnc.equals(lits=lits,bound=bound,top_id=top[0],encoding=EncType.seqcounter); top[0]=max(top[0],enc.nv); cl.extend(enc.clauses)
    for cell in cells:
        if cell in mx:
            m,kA,kB=mx[cell]
            for k_in in (kA,kB):
                ys=[]
                for e,n in inc[cell]:
                    if n in mx: cl.append([-e]); continue
                    y=nv(); ys.append(y)
                    cl += [[-y,e],[-y,X[(n,k_in)]],[y,-e,-X[(n,k_in)]]]
                card_eq(ys,1)
            for e,n in inc[cell]:
                if n not in mx: cl.append([-e,X[(n,kA)],X[(n,kB)]])
            card_eq([e for e,_ in inc[cell]],2)
            continue
        cl.append([X[(cell,k)] for k in range(K)])
        for k1,k2 in itertools.combinations(range(K),2): cl.append([-X[(cell,k1)],-X[(cell,k2)]])
        if cell in ends: cl.append([X[(cell,ends[cell])]])
        card_eq([e for e,_ in inc[cell]],1 if cell in ends else 2)
    for (a,b),e in E.items():
        if a in mx or b in mx: continue
        for k in range(K): cl.append([-e,-X[(a,k)],X[(b,k)]]); cl.append([-e,-X[(b,k)],X[(a,k)]])
    s=Cadical153(bootstrap_with=cl)
    found=0; it=0; sols=[]; conflicts=None
    anchors=set(ends)|set(mx)
    while found<limit:
        it+=1
        if it>max_iters: s.delete(); return None
        if not s.solve(): break
        if conflicts is None: conflicts=s.accum_stats().get('conflicts',0)
        m=set(l for l in s.get_model() if l>0)
        on=[e for e,v in E.items() if v in m]
        adj={cell:[] for cell in cells}
        for a,b in on: adj[a].append(b); adj[b].append(a)
        seen=set(); cyc=False
        for st in cells:
            if st in seen: continue
            comp=[]; stack=[st]; seen.add(st)
            while stack:
                u=stack.pop(); comp.append(u)
                for w in adj[u]:
                    if w not in seen: seen.add(w); stack.append(w)
            if not any(c in anchors for c in comp):
                cyc=True; cs=set(comp); s.add_clause([-E[(a,b)] for (a,b) in on if a in cs and b in cs])
        if cyc: continue
        found+=1; sols.append(set(on)); s.add_clause([-E[e] for e in on])
    s.delete()
    return found,(conflicts or 0),sols

def edges_of(segs):
    return {(min(a,b),max(a,b)) for s in segs for a,b in zip(s,s[1:])}

def gen_mix_level(args):
    R,C,lo,hi,nmix,essential,seed=args
    rng=random.Random(seed); tries=0
    while True:
        tries+=1
        segs=LG.build_smart(R,C,lo-nmix,rng,4)
        if not (lo-nmix<=len(segs)<=hi-nmix) or min(map(len,segs))<4: continue
        long_idx=[i for i,s in enumerate(segs) if len(s)>=5]
        if len(long_idx)<nmix: continue
        pick=rng.sample(long_idx,nmix)
        combos=[rng.choice(list(MIXES))] if nmix==1 else rng.choice(TWO_MIX_SETS)
        halves=[]; mixers_cells=[]; plain=[s for i,s in enumerate(segs) if i not in pick]
        for i,(cA,cB) in zip(pick,combos):
            s=segs[i]; cut=rng.randrange(2,len(s)-2); m=s[cut]
            halves.append((s[:cut+1],cA,m)); halves.append((s[cut:][::-1],cB,m)); mixers_cells.append((m,cA,cB,i))
        used={c for _,c,_ in halves}|{MIXES[(a,b)] for (a,b) in combos}
        free=[c for c in LG.COLORS if c not in used]; rng.shuffle(free)
        if len(plain)>len(free): continue
        allpaths=[(h,c) for h,c,_ in halves]+[(p,free[j]) for j,p in enumerate(plain)]
        pairs=[(p[0],p[-1]) for p,_ in allpaths]
        mix_spec=[]
        for (m,cA,cB,_) in mixers_cells:
            kA=next(k for k,(p,c) in enumerate(allpaths) if c==cA and p[-1]==m)
            kB=next(k for k,(p,c) in enumerate(allpaths) if c==cB and p[-1]==m)
            mix_spec.append((m,kA,kB))
        res=sat_count_mix(R,C,pairs,mix_spec)
        if res is None or res[0]!=1: continue
        assert res[2][0]==edges_of([p for p,_ in allpaths])
        if essential:
            merged=[(p[0],p[-1]) for p in plain]+[(segs[i][0],segs[i][-1]) for i in pick]
            r2=LG.sat_count(R,C,merged)
            if r2 is None or r2[0]<2: continue
        return allpaths,mixers_cells,combos,res[1],tries

def level_json(allpaths,mixers_cells,combos,conf,R,C,diff_label):
    pairs=[];sol=[]
    for k,(p,col) in enumerate(allpaths):
        pid=f"{col.lower()}_{k+1}"
        pairs.append({"id":pid,"color":col,"shape":LG.SHAPE[col],"start":{"row":p[0][0],"col":p[0][1]},"end":{"row":p[-1][0],"col":p[-1][1]}})
        sol.append({"pairId":pid,"path":[{"row":r,"col":c} for r,c in p]})
    mixers=[{"id":f"mixer_{j+1}","output":MIXES[(cA,cB)],"inputs":[cA,cB],"position":{"row":m[0],"col":m[1]}} for j,(m,cA,cB,_) in enumerate(mixers_cells)]
    rating=LG.rating(len(allpaths),R,C,conf)+4*len(mixers)
    return {"difficulty":diff_label,"gridSize":{"rows":R,"columns":C},"pairs":pairs,"mixers":mixers,"solution":sol,"difficultyRating":rating}
