const brandSheet=new Image()
brandSheet.src='data:image/png;base64,SPRITE64'
const brandData={
 咖啡:[['瑞幸咖啡',796,513,25],['幸运咖',926,513,26],['星巴克',1058,513,26],['库迪咖啡',1192,513,26],['Manner',793,693,29],['Tims',926,693,29],['皮爷咖啡',1058,693,27],['挪瓦咖啡',1192,693,27]],
 茶饮:[['喜茶',375,476,18],['蜜雪冰城',224,475,18],['霸王茶姬',540,476,19],['古茗','#456250'],['茶百道','#327eb7'],['沪上阿姨','#dd7869'],['奈雪的茶','#889d55'],['一点点','#186c52']],
 食物:[['麦当劳','#c33629'],['肯德基','#a22628'],['汉堡王','#c47026'],['必胜客','#b23536'],['萨莉亚','#568458'],['海底捞','#de4030'],['老乡鸡','#399568'],['塔斯汀','#a93425']]
}
function brandIcon([name,x,y,r]){
 const c=document.createElement('canvas'),g=c.getContext('2d')
 c.width=c.height=128
 g.beginPath();g.arc(64,64,64,0,7);g.clip()
 if(typeof x==='number'){
  const sx=brandSheet.naturalWidth/1374,sy=brandSheet.naturalHeight/1146
  g.drawImage(brandSheet,(x-r)*sx,(y-r)*sy,2*r*sx,2*r*sy,0,0,128,128)
 }else{
  g.fillStyle=x;g.fillRect(0,0,128,128);g.fillStyle='white'
  g.textAlign='center';g.textBaseline='middle';g.font='bold 48px sans-serif';g.fillText(name.slice(0,3),64,66,103)
 }
 return c.toDataURL()
}
async function brandPicker(old,uid=''){
 targetBill=uid
 await brandSheet.decode()
 modal(old?'编辑记录':'今天喝了什么？','<div id="brandList"></div>'+fields(old||{day,type:'咖啡'}))
 const list=$('#brandList'),kinds=$('.kinds'),save=$('#save')
 list.before(kinds)
 list.insertAdjacentHTML('afterend','<div class="brandTools"><button id="customBrand">＋ 自定义品牌</button>'+(old?'':'<button id="takePhoto">拍照记录</button>')+'</div><input hidden id="customName" maxlength="16" placeholder="输入品牌名" aria-label="品牌名">')
 const custom=$('#customName')
 if(!old)$('#takePhoto').onclick=()=>{const d=$('#when').value,b=$("input[name=bill]:checked")?.value;closePop();select(d);addPhoto(b)}
 const kind=()=>$("input[name=kind]:checked").value
 let selected
 function draw(initial){
  const type=kind(),items=new Map()
  if(!old)$('#title').textContent=type==='食物'?'今天吃了什么？':'今天喝了什么？'
  for(const row of brandData[type])items.set(row[0],{name:row[0],url:brandIcon(row),count:0})
  for(const a of records)if(a.brand&&a.type===type){
   if(!items.has(a.name))items.set(a.name,{name:a.name,url:a.url,count:0})
   items.get(a.name).count++
  }
  const sorted=[...items.values()].sort((a,b)=>b.count-a.count)
  list.replaceChildren()
  custom.hidden=true;custom.value=''
  let grid
  sorted.forEach((item,i)=>{
   if(i===0||i===4){
    const title=document.createElement('strong')
    title.textContent=i?'更多品牌':type==='食物'?'常吃品牌':'常喝品牌'
    grid=document.createElement('div');grid.className='brandGrid';list.append(title,grid)
   }
   const btn=document.createElement('button'),img=new Image()
   img.src=item.url;btn.append(img,document.createTextNode(item.name));grid.append(btn)
   btn.onclick=()=>{
    selected=item;custom.hidden=true;save.disabled=false
    list.querySelectorAll('button').forEach(b=>b.setAttribute('aria-pressed',String(b===btn)))
   }
  })
  list.querySelectorAll('button')[Math.max(0,sorted.findIndex(a=>a.name===initial))].click()
 }
 kinds.onchange=()=>draw()
 $('#customBrand').onclick=()=>{
  custom.hidden=false;custom.focus();save.disabled=!custom.value.trim()
  list.querySelectorAll('button').forEach(b=>b.setAttribute('aria-pressed','false'))
 }
 custom.oninput=()=>save.disabled=!custom.value.trim()
 $('#memo').placeholder='商品或随手记（选填）'
 if(!old)save.textContent='确认记录'
 bindSave(()=>{
  if(!custom.hidden){
   const name=custom.value.trim()
   if(!name)return ''
   const known=brandData[kind()].find(a=>a[0]===name)
   selected={name,url:brandIcon(known||[name,'#775443'])}
  }
  list.dataset.name=selected.name
  return selected.url
 },old)
 draw(old?.name)
}
