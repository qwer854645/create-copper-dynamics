// Offline rendering of the installed user model, without altering artwork.
const fs=require('fs'),sharp=require('sharp');
const {mesh,render}=require('./preview-fluid-packager.cjs');
(async()=>{
 const out='outputs/source-vault-user-art';fs.mkdirSync(out,{recursive:true});
 const faces=await mesh('ccd:block/fluid_source_vault');
 const image=await render(faces,800,740,[1,.8,1],{center:[8,8,8],scale:8,alphaBlend:true});
 await sharp({create:{width:800,height:740,channels:4,background:'#e5e8e2'}}).composite([{input:image}]).png().toFile(out+'/preview.png');
 console.log(out+'/preview.png');
})().catch(e=>{console.error(e);process.exitCode=1;});
