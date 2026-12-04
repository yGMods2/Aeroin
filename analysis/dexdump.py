import struct,sys
d=open(sys.argv[1],'rb').read()
def u(o): return struct.unpack_from('<I',d,o)[0]
def uleb(o):
    r=s=0
    while True:
        b=d[o];o+=1;r|=(b&0x7f)<<s;s+=7
        if b<0x80: return r,o
sz,so=u(0x38),u(0x3c); tz,to=u(0x40),u(0x44); pz,po=u(0x48),u(0x4c); fz,fo=u(0x50),u(0x54); mz,mo=u(0x58),u(0x5c); cz,co=u(0x60),u(0x64)
def S(i):
    o=u(so+i*4); l,o=uleb(o); e=d.index(b'\0',o); return d[o:e].decode('utf8','replace')
def T(i): return S(u(to+i*4))
def proto(i):
    sh,rt,pa=struct.unpack_from('<III',d,po+i*12)
    ps=''
    if pa:
        n=u(pa); ps=''.join(T(struct.unpack_from('<H',d,pa+4+2*k)[0]) for k in range(n))
    return '(%s)%s'%(ps,T(rt))
def M(i):
    c,p,n=struct.unpack_from('<HHI',d,mo+i*8); return T(c),S(n),proto(p)
def F(i):
    c,t,n=struct.unpack_from('<HHI',d,fo+i*8); return T(c),S(n),T(t)
for ci in range(cz):
    cls,af,sup,ifs,src,ann,cd,sv=struct.unpack_from('<8I',d,co+ci*32)
    ifl=''
    if ifs: n=u(ifs); ifl=' implements '+','.join(T(struct.unpack_from('<H',d,ifs+4+2*k)[0]) for k in range(n))
    print('CLASS %s flags=%x extends %s%s'%(T(cls),af,T(sup) if sup!=0xffffffff else '-',ifl))
    if not cd: continue
    o=cd
    a,o=uleb(o);b,o=uleb(o);c,o=uleb(o);e,o=uleb(o)
    idx=0
    for _ in range(a):
        x,o=uleb(o);fl,o=uleb(o);idx+=x;print('  sfield %s %s fl=%x'%(F(idx)[1],F(idx)[2],fl))
    idx=0
    for _ in range(b):
        x,o=uleb(o);fl,o=uleb(o);idx+=x;print('  ifield %s %s fl=%x'%(F(idx)[1],F(idx)[2],fl))
    for kind,cnt in (('dmethod',c),('vmethod',e)):
        idx=0
        for _ in range(cnt):
            x,o=uleb(o);fl,o=uleb(o);co_,o=uleb(o);idx+=x
            _,n,p=M(idx)
            ins=u(co_+12) if co_ else 0
            print('  %s %s%s fl=%x %s'%(kind,n,p,fl,'NATIVE' if fl&0x100 else 'code=%d'%ins))
