"""CCD-authored horizontal shell geometry; no Connected model or code is copied."""
import json
from pathlib import Path

root=Path(__file__).resolve().parents[1]/'src/main/resources/assets/ccd'
panels=['closed','wide_single','wide_low','wide_middle','wide_high','narrow_single','narrow_low','narrow_middle','narrow_high','strip']
def save(path,data):
 path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(data,indent=2)+'\n')
variants={}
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
      horizontal=[(along0,along1,2,6)]
      vertical=[(height0,height1,2,5)]
      if along0>0:
       horizontal=[(along0,along0+1,0,1),(along0+1,along1,2,6)]
      if along1<16:
       start=horizontal.pop()
       horizontal.extend([(start[0],along1-1,start[2],start[3]),(along1-1,along1,7,8)])
      if height0>0:
       vertical=[(height0,height0+1,7,8),(height0+1,height1,2,5)]
      if height1<16:
       start=vertical.pop()
       vertical.extend([(start[0],height1-1,start[2],start[3]),(height1-1,height1,0,1)])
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
      # Interior walls use the dedicated inner material, without exterior CT seams.
      material=texture if direction==face else '#inner'
      faces[direction]={'texture':material,'uv':uv,'cullface':face}
      if not glass and texture=='#side' and face not in ('up','down'):
       # Preserve the sideways orientation of the original tank material.
       u,v,U,V=uv
       faces[direction]['uv']=[v,16-U,V,16-u]
       faces[direction]['rotation']=90
     # A wall is a one-pixel slab. Its front/back alone leave the reveal
     # between recessed glass and the outer frame invisible at oblique angles.
     for dimension in axes:
      negative,positive={0:('west','east'),1:('down','up'),2:('north','south')}[dimension]
      for direction,coordinate in [(negative,a[dimension]),(positive,b[dimension])]:
       if coordinate<=0 or coordinate>=16:continue
       faces[direction]={'texture':'#inner','uv':face_uv(direction),'cullface':face}
     assert 1 <= len(faces) <= 6
     elements.append({'from':a,'to':b,'faces':faces})
    sides=['north','south'] if axis=='x' else ['west','east']
    for face in ['up','down',*sides]:
     if face not in sides or panel=='closed':wall(face,0,0,16,16);continue
     # Wide panels join along length; narrow panels retain upright rails.
     narrow=panel.startswith('narrow')
     lo=4 if narrow or (bottom if axis=='x' else top) else 0
     hi=12 if narrow or (top if axis=='x' else bottom) else 16
     low=4 if panel.endswith('single') else 8 if panel.endswith('low') else 0
     high=12 if panel.endswith('single') else 8 if panel.endswith('high') else 16
     if panel=='strip':low,high=4,12
     # X side faces use (along,height); Z side faces use (height,along).
     if axis=='z':lo,low,hi,high=low,lo,high,hi
     wall(face,0,0,lo,16);wall(face,hi,0,16,16)
     wall(face,lo,0,hi,low);wall(face,lo,high,hi,16);wall(face,lo,low,hi,high,True)
    if bottom:wall('west' if axis=='x' else 'south',0,0,16,16)
    if top:wall('east' if axis=='x' else 'north',0,0,16,16)
    name=f'{axis}_{int(bottom)}{int(top)}_{panel}'
    save(root/f'models/block/horizontal_smart_fluid_tank/{name}.json',{'parent':'minecraft:block/block','render_type':'minecraft:cutout_mipped','textures':{'side':'ccd:block/smart_fluid_tank/fluid_tank','inner':'ccd:block/smart_fluid_tank/fluid_tank_inner','top':'ccd:block/smart_fluid_tank/fluid_tank_top','window':'ccd:block/smart_fluid_tank/fluid_tank_window_single','particle':'ccd:block/smart_fluid_tank/fluid_tank'},'elements':elements})
    variants[f'axis={axis},bottom={str(bottom).lower()},panel={panel},top={str(top).lower()}']={'model':'ccd:block/horizontal_smart_fluid_tank/'+name}
save(root/'blockstates/horizontal_smart_fluid_tank.json',{'variants':variants})
print('Generated 80 independently authored shell/window models')
