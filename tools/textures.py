from pathlib import Path
import zlib,struct
root=Path('src/main/resources/assets/stellmine/textures')
names=["start","stop","pause","resume","slow","fast","galaxy","system","planet","normal","empire","lobby","ai","dlc","save"]
def png(path,idx,panel=False):
 n=32 if panel else 16
 color=((41+idx*37)%140+90,(88+idx*19)%120+100,(110+idx*27)%100+120)
 rows=[]
 for y in range(n):
  row=bytearray([0])
  for x in range(n):
   edge=x in (1,n-2) or y in (1,n-2)
   center=(x-n//2)**2+(y-n//2)**2 < (n//3)**2
   icon= (x==n//2 or y==n//2 or (x+y+idx)%7==0) and center
   if x==0 or y==0 or x==n-1 or y==n-1: rgba=(0,0,0,0) if not panel else (16,30,34,255)
   elif edge: rgba=(*color,255)
   elif icon: rgba=(*color,255)
   else: rgba=(15,35,40,255)
   row.extend(rgba)
  rows.append(row)
 def chunk(t,d):return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
 path.parent.mkdir(parents=True,exist_ok=True)
 path.write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',n,n,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(b''.join(rows)))+chunk(b'IEND',b''))
for i,name in enumerate(names):png(root/'item'/f'{name}.png',i)
for name in ['empire','lobby','ai','dlc','galaxy','start']:png(root/'block'/f'panel_{name}.png',names.index(name),True)
