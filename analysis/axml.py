import struct,sys
def parse(data):
    out=[];strings=[];ns={};depth=0
    off=8
    while off<len(data):
        t,hs,sz=struct.unpack_from('<HHI',data,off)
        if t==1:
            sc,stc,fl,ss,sts=struct.unpack_from('<IIIII',data,off+8)
            utf8=fl&0x100
            for i in range(sc):
                so=struct.unpack_from('<I',data,off+hs+i*4)[0]+off+ss
                if utf8:
                    l=data[so];so+=1
                    if l&0x80: so+=1
                    l=data[so];so+=1
                    if l&0x80: l=((l&0x7f)<<8)|data[so];so+=1
                    strings.append(data[so:so+l].decode('utf8','replace'))
                else:
                    l=struct.unpack_from('<H',data,so)[0];strings.append(data[so+2:so+2+l*2].decode('utf16','replace'))
        elif t==0x102:
            _,_,nsi,ni,ast,asz,ac=struct.unpack_from('<IIiiHHH',data,off+8)
            attrs=[]
            for i in range(ac):
                a=off+16+20+i*20
                ans,an,araw,_,_,dt,dv=struct.unpack_from('<iiiHBBI',data,a)
                name=strings[an]
                if araw>=0: v=strings[araw]
                elif dt==1: v='@0x%08x'%dv
                elif dt==3: v=strings[dv]
                elif dt==0x12: v='true' if dv else 'false'
                elif dt==0x1c or dt==0x1d: v='#%08x'%dv
                elif dt==5: v='dim:0x%x'%dv
                else: v='(%d)0x%x'%(dt,dv)
                attrs.append('%s="%s"'%(name,v))
            out.append('  '*depth+'<'+strings[ni]+' '+' '.join(attrs)+'>');depth+=1
        elif t==0x103: depth-=1
        off+=sz
    return '\n'.join(out)
print(parse(open(sys.argv[1],'rb').read()))
