"""CCD-authored horizontal shell geometry; no Connected model or code is copied."""
import json
from pathlib import Path

root=Path(__file__).resolve().parents[1]/'src/main/resources/assets/ccd'
panels=['closed','wide_single','wide_low','wide_middle','wide_high','narrow_single','narrow_low','narrow_middle','narrow_high','strip']
def save(path,data):
 path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(data,indent=2)+'\n')
variants={}
def opening(panel,negative_end,positive_end):
 """Local rectangle: length first, world height second; independent of axis."""
 narrow=panel.startswith('narrow')
 left=4 if narrow or negative_end else 0
 right=12 if narrow or positive_end else 16
 lower=4 if panel.endswith('single') else 8 if panel.endswith('low') else 0
 upper=12 if panel.endswith('single') else 8 if panel.endswith('high') else 16
 if panel=='strip':lower,upper=4,12
 return left,lower,right,upper

def glass_segments(start,end,lower_uv,upper_uv,center_uv):
 """Keep boundary texels one model unit wide, with a stretchable clear center."""
 result=[]
 if start>0:
  result.append((start,start+1,*lower_uv));start+=1
 middle_end=end-1 if end<16 else end
 if start<middle_end:result.append((start,middle_end,*center_uv))
 if end<16:result.append((end-1,end,*upper_uv))
 return result

for axis in ['x','z']:
 for bottom in [False,True]:
  for top in [False,True]:
   for panel in panels:
    elements=[]
    def wall(face,u0,v0,u1,v1,glass=False):
     if u0>=u1 or v0>=v1:return
     normal={'north':(2,0),'south':(2,16),'west':(0,0),'east':(0,16),'down':(1,0),'up':(1,16)}[face]
     n,edge=normal;axes=[i for i in range(3) if i!=n]
     a=[0.,0.,0.];b=[0.,0.,0.]
     a[n]=edge if edge==0 else (15.05 if glass else 15);b[n]=(.95 if glass else 1) if edge==0 else 16
     if glass:a[n]=b[n]=.95 if edge==0 else 15.05
     a[axes[0]],a[axes[1]]=u0,v0;b[axes[0]],b[axes[1]]=u1,v1
     opposite={'north':'south','south':'north','west':'east','east':'west','up':'down','down':'up'}[face]
     texture='#window' if glass else '#side'
     if face in (['west','east'] if axis=='x' else ['north','south']):texture='#top'
     def face_uv(direction):
      # Crop by physical coordinates, exactly one texel per model unit.
      # Opposite inner faces retain their own viewing orientation.
      x,y,z=a;X,Y,Z=b
      return {'north':[16-X,16-Y,16-x,16-y],
              'south':[x,16-Y,X,16-y],
              'west':[z,16-Y,Z,16-y],
              'east':[16-Z,16-Y,16-z,16-y],
              'up':[x,z,X,Z], 'down':[x,16-Z,X,16-z]}[direction]
     faces={}
     if glass:
      # Keep the source rim one model unit thick. Split the glass into
      # boundary strips instead of stretching an entire eight-pixel tile.
      along0,along1=(u0,u1) if axis=='x' else (v0,v1)
      height0,height1=(v0,v1) if axis=='x' else (u0,u1)
      horizontal=glass_segments(along0,along1,(0,1),(7,8),(2,6))
      vertical=glass_segments(height0,height1,(7,8),(0,1),(2,5))
      for l,r,U,V in horizontal:
       for low,high,v,Vv in vertical:
        if l>=r or low>=high:continue
        lower=a.copy();upper=b.copy()
        lower[axes[0]],lower[axes[1]]=(l,low) if axis=='x' else (low,l)
        upper[axes[0]],upper[axes[1]]=(r,high) if axis=='x' else (high,r)
        elements.append({'from':lower,'to':upper,'faces':{
         direction:{'texture':'#window','uv':[U,v,V,Vv],'cullface':face}
         for direction in [face,opposite]}})
      return
     for direction in [face,opposite]:
      uv=face_uv(direction)
      # Long inner walls, floor and ceiling share the side material.
      # Only the two inward end caps retain the user's dedicated inner texture.
      long_side=face in (['north','south'] if axis=='x' else ['west','east'])
      material=('#side' if long_side or face in ('up','down') else '#inner') if direction==opposite else texture
      faces[direction]={'texture':material,'uv':uv,'cullface':face}
      if material=='#side' and face not in ('up','down'):
       # Preserve the sideways orientation of the original tank material.
       u,v,U,V=uv
       faces[direction]['uv']=[v,16-U,V,16-u]
       faces[direction]['rotation']=90
      if direction==opposite and long_side:
       # Match floor/ceiling texel coverage in the local (cross-section,length)
       # frame, rather than rotating every vertical wall as if its axis were X.
       x,y,z=a;X,Y,Z=b
       if axis=='x':
        faces[direction]['uv']=[16-Y,16-X,16-y,16-x]
        faces[direction]['rotation']=90
       else:
        faces[direction]['uv']=[16-Y,z,16-y,Z]
        faces[direction].pop('rotation',None)
     # A wall is a one-pixel slab. Its front/back alone leave the reveal
     # between recessed glass and the outer frame invisible at oblique angles.
     for dimension in axes:
      negative,positive={0:('west','east'),1:('down','up'),2:('north','south')}[dimension]
      for direction,coordinate in [(negative,a[dimension]),(positive,b[dimension])]:
       if coordinate<=0 or coordinate>=16:continue
       faces[direction]={'texture':'#side','uv':face_uv(direction),'cullface':face}
      # Match the closed side walls' material orientation on both axes.
      # Derive cropped UVs from geometry so window reveals are not rotated twice.
      for direction,spec in faces.items():
       if direction in ('up','down') and spec['texture']=='#side':
        u,v,U,V=face_uv(direction)
        if axis=='x':
         spec['uv']=[v,16-U,V,16-u]
         spec['rotation']=90
        else:
         spec['uv']=[u,v,U,V]
         spec.pop('rotation',None)
      # Apply after all UV rotations, including window reveals visible inside.
      # Both base and every connected tile reserve rows 2..13 for gray metal.
      for direction,spec in faces.items():
       if direction!=face and spec['texture']=='#side':
        u,v,U,V=spec['uv']
        spec['uv']=[u,2.25+v*11.5/16,U,2.25+V*11.5/16]
        assert 2.25<=spec['uv'][1]<=spec['uv'][3]<=13.75
      assert 1 <= len(faces) <= 6
     elements.append({'from':a,'to':b,'faces':faces})
    sides=['north','south'] if axis=='x' else ['west','east']
    for face in ['up','down',*sides]:
     if face not in sides or panel=='closed':wall(face,0,0,16,16);continue
     lo,low,hi,high=opening(panel,bottom,top)
     # X side faces use (along,height); Z side faces use (height,along).
     if axis=='z':lo,low,hi,high=low,lo,high,hi
     wall(face,0,0,lo,16);wall(face,hi,0,16,16)
     wall(face,lo,0,hi,low);wall(face,lo,high,hi,16);wall(face,lo,low,hi,high,True)
    if bottom:wall('west' if axis=='x' else 'north',0,0,16,16)
    if top:wall('east' if axis=='x' else 'south',0,0,16,16)
    name=f'{axis}_{int(bottom)}{int(top)}_{panel}'
    save(root/f'models/block/horizontal_smart_fluid_tank/{name}.json',{'parent':'minecraft:block/block','render_type':'minecraft:cutout_mipped','textures':{'side':'ccd:block/smart_fluid_tank/fluid_tank','inner':'ccd:block/smart_fluid_tank/fluid_tank_inner','top':'ccd:block/smart_fluid_tank/fluid_tank_top','window':'ccd:block/smart_fluid_tank/fluid_tank_window_single','particle':'ccd:block/smart_fluid_tank/fluid_tank'},'elements':elements})
    variants[f'axis={axis},bottom={str(bottom).lower()},panel={panel},top={str(top).lower()}']={'model':'ccd:block/horizontal_smart_fluid_tank/'+name}
save(root/'blockstates/horizontal_smart_fluid_tank.json',{'variants':variants})
for path in (root/'models/block/horizontal_smart_fluid_tank').glob('*.json'):
 model=json.loads(path.read_text())
 for element in model['elements']:
  assert 1<=len(element['faces'])<=6,path
  assert all(0<=a<=b<=16 for a,b in zip(element['from'],element['to'])),path
  for face in element['faces'].values():
   assert len(face['uv'])==4 and all(0<=v<=16 for v in face['uv']),path
print('Generated and validated 80 independently authored shell/window models')
