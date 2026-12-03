#!/usr/bin/env python3
"""
Color Link level generator (developer tool — NOT part of the app build).

Generates the bundled level packs with EXACTLY ONE solution per level.
  1. random Hamiltonian path over the grid (backbite moves)
  2. cut into 2–3-cell pieces, then merge pieces SHORTEST-FIRST into shortcut-free paths
  3. keep candidates whose pair count is in the pack's range and every path is long enough
  4. count solutions with a SAT solver (game rules: paths may touch themselves; spurious
     closed loops are removed lazily); keep only levels with exactly 1 solution, and
     assert that solution equals the generated one.

Requires: Python 3.9+, `pip install python-sat`
Usage:    python3 tools/levelgen/levelgen.py [pack ...]          (default: all six packs)
Output:   data/src/commonMain/composeResources/files/levels/<pack>.json
Deterministic: same seeds -> same files.  Written 2026-12-03 (replaces the Kotlin :tools:levelgen).
"""
import sys, os, json, math, random, time, itertools
from multiprocessing import Pool
from pysat.solvers import Cadical153
from pysat.card import CardEnc, EncType

DIRS = [(1, 0), (-1, 0), (0, 1), (0, -1)]

def neighbours(rows, cols, r, c):
    for dr, dc in DIRS:
        rr, cc = r + dr, c + dc
        if 0 <= rr < rows and 0 <= cc < cols:
            yield rr, cc


def adjacent(a, b):
    return abs(a[0] - b[0]) + abs(a[1] - b[1]) == 1


def hamiltonian_path(rows, cols, rng, moves):
    """Boustrophedon start, then `moves` backbite steps -> random Hamiltonian path."""
    path = []
    for r in range(rows):
        row = [(r, c) for c in range(cols)]
        path += row if r % 2 == 0 else row[::-1]
    for _ in range(moves):
        if rng.random() < 0.5:
            path.reverse()
        end = path[-1]
        q = rng.choice(list(neighbours(rows, cols, *end)))
        i = path.index(q)
        if i == len(path) - 2:      # q is already the previous cell
            continue
        path = path[:i + 1] + path[i + 1:][::-1]
    return path


def has_shortcut(seg):
    index = {cell: i for i, cell in enumerate(seg)}
    for i, (r, c) in enumerate(seg):
        for dr, dc in DIRS:
            j = index.get((r + dr, c + dc))
            if j is not None and abs(j - i) > 1:
                return True
    return False


def build_smart(R,C,target,rng,minlen=4):
    p=hamiltonian_path(R,C,rng,R*C*20)
    segs=[];i=0
    while i<len(p):
        n=rng.choice([2,3]); segs.append(p[i:i+n]); i+=n
    if len(segs[-1])==1: segs[-2]+=segs[-1]; segs.pop()
    while len(segs)>target:
        order=sorted(range(len(segs)),key=lambda j:(len(segs[j]),rng.random()))
        merged=False
        for a in order:
            opts=[]
            for b in range(len(segs)):
                if b==a: continue
                for x in (segs[a],segs[a][::-1]):
                    for y in (segs[b],segs[b][::-1]):
                        if adjacent(x[-1],y[0]):
                            j=x+y
                            if not has_shortcut(j): opts.append((b,j))
            if opts:
                b,j=rng.choice(opts)
                segs=[s for k,s in enumerate(segs) if k not in(a,b)]+[j]; merged=True; break
        if not merged: break
    return segs



COLORS=['RED','BLUE','YELLOW','GREEN','CYAN','ORANGE','PINK','PURPLE','WHITE','BROWN']
SHAPE={'RED':'CIRCLE','BLUE':'SQUARE','YELLOW':'DIAMOND','GREEN':'TRIANGLE','CYAN':'STAR','ORANGE':'HEXAGON','PINK':'PLUS','PURPLE':'HEART','WHITE':'RING','BROWN':'CROSS'}
PACKS=[('warmup','Warm-up','5×5 puzzles to learn the basics',None,5,5,4,5,1001),
       ('easy','Easy','6×6 puzzles',      'warmup',6,6,5,7,1002),
       ('medium','Medium','7×7 puzzles',  'easy',7,7,7,9,1003),
       ('hard','Hard','8×8 puzzles',      'medium',8,8,9,10,1004),
       ('expert','Expert','9×9 puzzles',  'hard',9,9,9,10,1005),
       ('master','Master','10×10 puzzles','expert',10,10,10,10,1006)]

def sat_count(R,C,pairs,limit=2,max_iters=600):
    K=len(pairs); cells=[(r,c) for r in range(R) for c in range(C)]
    top=[0]
    def nv(): top[0]+=1; return top[0]
    X={(cell,k):nv() for cell in cells for k in range(K)}
    E={}
    for (r,c) in cells:
        for dr,dc in ((0,1),(1,0)):
            n=(r+dr,c+dc)
            if n[0]<R and n[1]<C: E[((r,c),n)]=nv()
    inc={cell:[] for cell in cells}
    for (a,b),v in E.items(): inc[a].append(v); inc[b].append(v)
    ends={}; cl=[]
    for k,(a,b) in enumerate(pairs): ends[a]=k; ends[b]=k
    for cell in cells:
        cl.append([X[(cell,k)] for k in range(K)])
        for k1,k2 in itertools.combinations(range(K),2): cl.append([-X[(cell,k1)],-X[(cell,k2)]])
        if cell in ends: cl.append([X[(cell,ends[cell])]])
        enc=CardEnc.equals(lits=inc[cell],bound=1 if cell in ends else 2,top_id=top[0],encoding=EncType.seqcounter)
        top[0]=max(top[0],enc.nv); cl.extend(enc.clauses)
    for (a,b),e in E.items():
        for k in range(K): cl.append([-e,-X[(a,k)],X[(b,k)]]); cl.append([-e,-X[(b,k)],X[(a,k)]])
    s=Cadical153(bootstrap_with=cl)
    found=0; it=0; first=None; conflicts=None; sols=[]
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
            if not any(c in ends for c in comp):
                cyc=True; cs=set(comp); s.add_clause([-E[(a,b)] for (a,b) in on if a in cs and b in cs])
        if cyc: continue
        found+=1; sols.append(set(on)); s.add_clause([-E[e] for e in on])
    s.delete()
    return found, (conflicts or 0), sols

def edges_of(segs):
    out=set()
    for s in segs:
        for a,b in zip(s,s[1:]): out.add((min(a,b),max(a,b)))
    return out

def gen_level(args):
    R,C,lo,hi,minlen,seed=args
    rng=random.Random(seed); tries=0
    while True:
        tries+=1
        segs=build_smart(R,C,lo,rng,minlen)
        if not (lo<=len(segs)<=hi) or min(map(len,segs))<minlen: continue
        segs.sort(key=len)
        res=sat_count(R,C,[(s[0],s[-1]) for s in segs])
        if res is None or res[0]!=1: continue
        found,conf,sols=res
        assert sols[0]==edges_of(segs), "unique solution must equal generated one"
        return segs,conf,tries

def rating(pairs,R,C,conf):
    return 70+3*pairs+(R*C)//5+min(20,int(4*math.log2(1+conf)))

def make_pack(p):
    pid,title,desc,unlock,R,C,lo,hi,seed=p
    minlen=3 if R<=5 else 4
    t0=time.time()
    rng=random.Random(seed)
    jobs=[(R,C,lo,hi,minlen,rng.randrange(1<<30)) for _ in range(30)]
    with Pool(4) as pool: results=pool.map(gen_level,jobs)
    levels=[]
    for i,(segs,conf,tries) in enumerate(results):
        lr=random.Random(seed*1000+i); cols=COLORS[:]; lr.shuffle(cols)
        pairs=[]; sol=[]
        for k,s in enumerate(segs):
            col=cols[k]; pidk=f"{col.lower()}_{k+1}"
            pairs.append({"id":pidk,"color":col,"shape":SHAPE[col],"start":{"row":s[0][0],"col":s[0][1]},"end":{"row":s[-1][0],"col":s[-1][1]}})
            sol.append({"pairId":pidk,"path":[{"row":r,"col":c} for r,c in s]})
        levels.append({"difficulty":title.upper(),"gridSize":{"rows":R,"columns":C},"pairs":pairs,"solution":sol,"difficultyRating":rating(len(segs),R,C,conf),"_tries":tries})
    levels.sort(key=lambda l:l["difficultyRating"])
    for n,l in enumerate(levels,1):
        l["id"]=f"{pid}_{n:03d}"; l["number"]=n
    tries=[l.pop("_tries") for l in levels]
    levels=[{k:l[k] for k in ["id","number","difficulty","gridSize","pairs","solution","difficultyRating"]} for l in levels]
    pack={"schemaVersion":2,"packId":pid,"title":title,"description":desc}
    if unlock: pack["unlockAfter"]=unlock
    pack["levels"]=levels
    json.dump(pack,open(os.path.join(OUT_DIR,f"{pid}.json"),"w"),indent=2,ensure_ascii=False)
    print(f"{pid}: 30 levels in {time.time()-t0:.0f}s, candidates/level avg {sum(tries)/30:.0f}, ratings {levels[0]['difficultyRating']}–{levels[-1]['difficultyRating']}, pairs {sorted(set(len(l['pairs']) for l in levels))}",flush=True)

ROOT=os.path.abspath(os.path.join(os.path.dirname(__file__),"..",".."))
OUT_DIR=os.path.join(ROOT,"data","src","commonMain","composeResources","files","levels")

if __name__=="__main__":
    os.makedirs(OUT_DIR,exist_ok=True)
    only=sys.argv[1:] 
    for p in PACKS:
        if not only or p[0] in only: make_pack(p)
