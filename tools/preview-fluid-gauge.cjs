// Offline view of the same planar sample geometry used by FluidGaugeItemModel.
// Usage: node tools/preview-fluid-gauge.cjs <extracted Create reference>
const fs=require('fs'),path=require('path'),sharp=require('sharp');
const {mesh,model,render}=require('./preview-fluid-packager.cjs');
const reference=process.argv[2],output=path.resolve('outputs/fluid-gauge-preview');
const positions=[[6,2.01,6],[6,2.01,10],[10,2.01,10],[10,2.01,6]],uv=[[16,16],[16,0],[0,0],[0,16]];
function rotate(p,axis,degrees,point){const a=degrees*Math.PI/180,c=Math.cos(a),s=Math.sin(a),v=p.map(x=>x-(point?8:0)),q=[...v],[i,j]=axis==='x'?[1,2]:[2,0];q[i]=v[i]*c-v[j]*s;q[j]=v[i]*s+v[j]*c;return q.map(x=>x+(point?8:0));}
(async()=>{
 fs.mkdirSync(output,{recursive:true});const base=await mesh('ccd:item/fluid_gauge'),gui=model('ccd:item/fluid_gauge').display.gui,panels=[];
 for(const [i,name] of ['empty','water','lava'].entries()){
  let faces=[...base];
  if(name!=='empty'){
   const {data,info}=await sharp(path.join(reference,'assets/minecraft/textures/block/'+name+'_still.png')).ensureAlpha().raw().toBuffer({resolveWithObject:true});
   const pixels=Buffer.from(data.subarray(0,info.width*info.width*4));
   if(name==='water')for(let j=0;j<pixels.length;j+=4)for(let k=0;k<3;k++)pixels[j+k]=Math.round(pixels[j+k]*[63,118,228][k]/255);
   faces.push({vertices:positions,n:[0,1,0],uv,pixels:{data:pixels,info:{width:info.width,height:info.width,channels:4}}});
  }
  const r=gui.rotation;faces=faces.map(f=>({...f,vertices:f.vertices.map(p=>rotate(rotate(p,'y',r[1],true),'x',r[0],true)),n:rotate(rotate(f.n,'y',r[1],false),'x',r[0],false)}));
  const buffer=await render(faces,360,300,[0,0,1],{center:[8,2,8],scale:22});
  await sharp(buffer).png().toFile(path.join(output,name+'.png'));panels.push({input:buffer,left:i*360,top:60});
 }
 const svg=Buffer.from('<svg width="1080" height="410" xmlns="http://www.w3.org/2000/svg"><g font-family="Microsoft YaHei,sans-serif" text-anchor="middle" fill="#303535"><text x="540" y="34" font-size="23">流体仪表 · 显示面贴合预览</text>'+['未设置','水','熔岩'].map((s,i)=>'<text x="'+(180+360*i)+'" y="385" font-size="18">'+s+'</text>').join('')+'</g></svg>');
 await sharp({create:{width:1080,height:410,channels:4,background:'#e5e8e2'}}).composite([...panels,{input:svg,left:0,top:0}]).png().toFile(path.join(output,'preview.png'));
 fs.writeFileSync(path.join(output,'model.meta.json'),JSON.stringify({nativeModel:'create:block/factory_gauge/item',displayBounds:[5,2,5,11,2,11],sampleVertices:positions,uvRotation:180,guiTransform:gui,kind:'offline preview; not a game screenshot'},null,2)+'\n');
 console.log(path.join(output,'preview.png'));
})().catch(e=>{console.error(e);process.exitCode=1;});
