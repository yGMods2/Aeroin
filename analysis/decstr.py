import re,struct,sys
so=open(sys.argv[1],'rb').read(); buf=bytearray(so)
# program headers
e_phoff=struct.unpack_from('<I',so,0x1c)[0]; n=struct.unpack_from('<H',so,0x2c)[0]
segs=[]
for i in range(n):
    t,off,va,pa,fs,ms,fl,al=struct.unpack_from('<8I',so,e_phoff+i*32)
    if t==1: segs.append((va,off,fs))
def v2o(v):
    for va,off,fs in segs:
        if va<=v<va+fs: return v-va+off
    return None
lines=open(sys.argv[2]).read().splitlines()
pat=re.compile(r'^\s*([0-9a-f]+):\s+(?:[0-9a-f]{4} ?){1,2}\s+(\S+)\s*(.*)$')
ins=[]
for l in lines:
    m=pat.match(l)
    if m: ins.append((int(m.group(1),16),m.group(2),m.group(3)))
regions=[];miss=0
for i,(a,op,args) in enumerate(ins):
    m=re.match(r'(r\d+), pc$',args)
    if op=='add' and m:
        reg=m.group(1); base=None
        for j in range(i-1,max(i-6,0),-1):
            mm=re.match(reg+r', \[pc, #(0x[0-9a-f]+|\d+)\]\s+@ (0x[0-9a-f]+)',ins[j][2])
            if ins[j][1].startswith('ldr') and mm:
                lit=int(mm.group(2),16); o=v2o(lit)
                base=(struct.unpack_from('<I',so,o)[0]+a+4)&0xffffffff;break
        if base is None: continue
        key=ln=None
        for k in range(i+1,min(i+10,len(ins))):
            o2,a2=ins[k][1],ins[k][2]
            me=re.match(r'r\d+, r\d+, #(0x[0-9a-f]+|\d+)',a2)
            if o2.startswith('eor') and me and key is None: key=int(me.group(1),0)
            mc=re.match(r'r\d+, #(0x[0-9a-f]+|\d+)',a2)
            if o2.startswith('cmp') and mc and key is not None: ln=int(mc.group(1),0);break
            if o2.startswith('cmp') and key is not None:
                # length in register: search movw before
                for q in range(i-8,k):
                    mw=re.match(r'r\d+, #(0x[0-9a-f]+|\d+)',ins[q][2])
                    if ins[q][1].startswith('movw') and mw: ln=int(mw.group(1),0)
                break
        if key is not None and ln:
            o=v2o(base)
            if o is None: miss+=1;continue
            for z in range(ln): buf[o+z]^=key
            regions.append((base,o,ln))
open(sys.argv[3],'wb').write(buf)
sys.stderr.write('regions %d miss %d\n'%(len(regions),miss))
with open(sys.argv[4],'w') as f:
    for b,o,l in sorted(regions):
        f.write('%08x %r\n'%(b,bytes(buf[o:o+l])))
