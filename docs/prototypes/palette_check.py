"""
Color Link — game palette checker (reference tool, Python 3, no dependencies).
Written 2026-12-02 for D8/F16 in docs/game-improvement-plan.md.

For each vision type (normal, protan, deutan, tritan — Machado et al. 2009, severity 1.0) it prints the
smallest OKLab distance between any two game colors (bigger = easier to tell apart) and each color's
contrast ratio against the app background #0B1326 (must stay >= 4.5).
Run:  python3 palette_check.py
"""
import itertools, math
def srgb2lin(c):
    c/=255; return c/12.92 if c<=0.04045 else ((c+0.055)/1.055)**2.4
def lin2srgb(x):
    x=min(max(x,0),1); return 255*(12.92*x if x<=0.0031308 else 1.055*x**(1/2.4)-0.055)
def hexrgb(h): h=h.lstrip('#'); return [int(h[i:i+2],16) for i in (0,2,4)]
# Machado 2009 severity 1.0 (linear RGB)
M={'normal':None,
'protan':[[0.152286,1.052583,-0.204868],[0.114503,0.786281,0.099216],[-0.003882,-0.048116,1.051998]],
'deutan':[[0.367322,0.860646,-0.227968],[0.280085,0.672501,0.047413],[-0.011820,0.042940,0.968881]],
'tritan':[[1.255528,-0.076749,-0.178779],[-0.078411,0.930809,0.147602],[0.004733,0.691367,0.303900]]}
def sim(rgb,m):
    l=[srgb2lin(c) for c in rgb]
    if m: l=[sum(m[i][j]*l[j] for j in range(3)) for i in range(3)]
    return [min(max(x,0),1) for x in l]
def oklab(l):
    r,g,b=l
    L=0.4122214708*r+0.5363325363*g+0.0514459929*b
    M_=0.2119034982*r+0.6806995451*g+0.1073969566*b
    S=0.0883024619*r+0.2817188376*g+0.6299787005*b
    L,M_,S=[x**(1/3) for x in (L,M_,S)]
    return (0.2104542553*L+0.7936177850*M_-0.0040720468*S,1.9779984951*L-2.4285922050*M_+0.4505937099*S,0.0259040371*L+0.7827717662*M_-0.8086757660*S)
def lum(l): return 0.2126*l[0]+0.7152*l[1]+0.0722*l[2]
def contrast(a,b):
    la,lb=lum(a),lum(b); return (max(la,lb)+.05)/(min(la,lb)+.05)
BG=sim(hexrgb('#0B1326'),None)
def report(name,pal):
    print('==',name)
    for k,m in M.items():
        labs={c:oklab(sim(hexrgb(h),m)) for c,h in pal.items()}
        ds=sorted(((math.dist(labs[a],labs[b]),a,b) for a,b in itertools.combinations(pal,2)))
        print(f"  {k:7s} min dE(OKLab)={ds[0][0]:.3f} worst: "+", ".join(f"{a}/{b} {d:.3f}" for d,a,b in ds[:4]))
    print('  contrast vs bg:',' '.join(f"{c}:{contrast(sim(hexrgb(h),None),BG):.1f}" for c,h in pal.items()))
OLD={'Red':'#FFB4AB','Blue':'#ADC6FF','Cyan':'#4CD7F6','Purple':'#DDB7FF','Green':'#7EE7B8','Yellow':'#FFE082','Orange':'#FF9E4F','Pink':'#FF7AC6','White':'#F2F4FF','Brown':'#C48A5A'}

PALETTE={'Red':'#FD1E16','Orange':'#FC982C','Yellow':'#FEDC34','Green':'#70CC75','Cyan':'#50DFFC',
         'Blue':'#5172FA','Purple':'#B57CE7','Pink':'#F952B5','White':'#F2F3F7','Brown':'#9B765B'}

if __name__ == "__main__":
    report('OLD (pastel, before F16)', OLD)
    report('PALETTE (F16)', PALETTE)
