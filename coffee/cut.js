const $=s=>document.querySelector(s)
function cv(w,h=w){const c=document.createElement('canvas');c.width=w;c.height=h;return c}
function ctx(c){return c.getContext('2d',{willReadFrequently:true})}
function image(src){return new Promise((ok,fail)=>{const im=new Image;im.onload=()=>ok(im);im.onerror=()=>fail(Error('图片打不开，请换用 JPG、PNG 或 WebP'));im.src=src})}
function bytes(id){return Uint8Array.from(atob(document.getElementById(id).textContent),c=>c.charCodeAt(0))}
let session
async function net(){
 if(!session){
  ort.env.wasm.numThreads=1;ort.env.wasm.simd=true
  const url=URL.createObjectURL(new Blob([bytes('wasm')],{type:'application/wasm'}))
  ort.env.wasm.wasmPaths={'ort-wasm-simd.wasm':url}
  session=await ort.InferenceSession.create(bytes('model'),{executionProviders:['wasm'],graphOptimizationLevel:'all'})
  URL.revokeObjectURL(url)
 }
 return session
}
async function sample(i){
 const im=await image('data:image/png;base64,'+$('#examples').textContent)
 const half=im.width/2,c=cv(half)
 ctx(c).drawImage(im,(i%2)*half,Math.floor(i/2)*half,half,half,0,0,half,half)
 return c
}
function resized(im){
 const ratio=Math.min(1,960/Math.max(im.width,im.height))
 const c=cv(Math.round(im.width*ratio),Math.round(im.height*ratio))
 ctx(c).drawImage(im,0,0,c.width,c.height);return c
}
async function segment(src){
 const model=await net(),side=320,n=side*side,c=cv(side),g=ctx(c)
 g.drawImage(src,0,0,side,side)
 const pix=g.getImageData(0,0,side,side),p=pix.data,t=new Float32Array(n*3)
 let max=1
 for(let i=0;i<n;i++)max=Math.max(max,p[i*4],p[i*4+1],p[i*4+2])
 for(let i=0;i<n;i++){
  t[i]=(p[4*i]/max-.485)/.229;t[i+n]=(p[4*i+1]/max-.456)/.224;t[i+2*n]=(p[4*i+2]/max-.406)/.225
 }
 const out=await model.run({[model.inputNames[0]]:new ort.Tensor('float32',t,[1,3,side,side])})
 const v=out[model.outputNames[0]].data
 let lo=1,hi=0
 for(let i=0;i<n;i++){lo=Math.min(lo,v[i]);hi=Math.max(hi,v[i])}
 if(hi-lo<.12)throw Error('没看清主体，试试背景更简单的照片')
 for(let i=0;i<n;i++){
  const level=(v[i]-lo)/(hi-lo)
  p[i*4]=p[i*4+1]=p[i*4+2]=255
  p[i*4+3]=255*Math.min(1,Math.max(0,(level-.28)/.44))
 }
 g.putImageData(pix,0,0)
 const mask=cv(src.width,src.height);ctx(mask).drawImage(c,0,0,mask.width,mask.height)
 return mask
}
function sticker(src,mask,border=3){
 const w=src.width,h=src.height,cut=cv(w,h),g=ctx(cut)
 g.drawImage(src,0,0);g.globalCompositeOperation='destination-in';g.drawImage(mask,0,0)
 const pixels=g.getImageData(0,0,w,h).data
 let l=w,t=h,r=-1,b=-1
 for(let y=0;y<h;y++)for(let x=0;x<w;x++)if(pixels[(y*w+x)*4+3]>110){
 l=Math.min(x,l);r=Math.max(x,r);b=Math.max(b,y);t=Math.min(t,y)
 }
 if(r<=l||b<=t)return null
 const scale=440/Math.max(r-l+1,b-t+1),a=Math.round((r-l+1)*scale),d=Math.round((b-t+1)*scale),radius=Math.round(border*4.4),pad=radius+3
 const final=cv(a+2*pad,d+2*pad),f=ctx(final)
 const part=cv(a,d);ctx(part).drawImage(cut,l,t,r-l+1,b-t+1,0,0,a,d)
 if(radius){
  for(let k=0;k<64;k++){
   const angle=k*Math.PI/32
   f.drawImage(part,pad+Math.cos(angle)*radius,pad+Math.sin(angle)*radius)
  }
  f.drawImage(part,pad,pad);f.globalCompositeOperation='source-in';f.fillStyle='#fff';f.fillRect(0,0,final.width,final.height);f.globalCompositeOperation='source-over'
 }
 f.drawImage(part,pad,pad);return final
}