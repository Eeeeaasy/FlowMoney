const pad=n=>String(n).padStart(2,'0'),fmt=t=>[t.getFullYear(),pad(t.getMonth()+1),pad(t.getDate())].join('-'),today=fmt(new Date)
const parseDate=k=>new Date(k+'T12:00:00'),monthKey=()=>day.slice(0,7)
const assets=[0,1,2,3].map(i=>URL.createObjectURL(new Blob([bytes('s'+i)],{type:'image/png'})))
const names=['冰拿铁','黄油可颂','草莓抹茶','草莓奶油蛋糕'],types=['咖啡','食物','茶饮','食物']
const esc=s=>String(s).replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;')
let day=today,focusId='',records=[],db,stream=null,task=0,demo=false,timer
const pop=$('#pop'),body=$('#body')
const demoSet=[1,2,3,6,8,9,11,12,14,16,17,20,23,26,28].filter(n=>n<Number(today.slice(-2)))
demoSet.push(+today.slice(-2))
const samples=demoSet.map((d,i)=>{
 const j=i===demoSet.length-1?0:[2,0,1,0,3,2,1,2,0,3,1,0,2,3,1][i]
 return {id:'demo'+i,day:today.slice(0,8)+pad(d),url:assets[j],name:names[j],type:types[j],note:'',example:true}
})
samples.push({id:'demoExtra',day:today,url:assets[1],name:names[1],type:types[1],note:'',example:true})
const all=()=>demo?samples:records
function inform(msg){clearTimeout(timer);$('#toast').hidden=false;$('#toast').textContent=msg;timer=setTimeout(()=>$('#toast').hidden=true,3200)}
function modal(title,html){$('#title').textContent=title;body.innerHTML=html;$('#err').textContent='';if(!pop.open)pop.showModal();pop.scrollTop=0}
function stop(){stream?.getTracks().forEach(t=>t.stop());stream=null}
function closePop(){
 if($('#coffeeDates')){
  $('#coffeeDates').remove();body.hidden=false
  $('#title').textContent=$('#save').textContent==='保存修改'?'编辑记录':'记录这一刻'
  return
 }
 task++;stop();pop.close();body.innerHTML=''}
$('#close').onclick=closePop
pop.oncancel=e=>{e.preventDefault();closePop()}
pop.onclick=e=>{
 if(e.target!==pop)return
 const r=pop.getBoundingClientRect()
 if(e.clientX<r.left||e.clientX>r.right||e.clientY<r.top||e.clientY>r.bottom)closePop()
}
function request(action,arg){
 return new Promise((resolve,reject)=>{
  const tx=db.transaction('stickers',action==='getAll'?'readonly':'readwrite')
  const q=tx.objectStore('stickers')[action](arg)
  tx.oncomplete=()=>resolve(q.result)
  tx.onabort=()=>reject(Error('保存失败，请检查浏览器存储空间'))
 })
}
function toggleDemo(){
 demo=!demo
 try{localStorage.setItem('ct-demo',demo?'1':'0')}catch{}
 focusId='';day=today;render()
}
async function init(){
 try{
  db=await new Promise((resolve,reject)=>{
   const r=indexedDB.open('coffee-or-tea-journal-v1',1)
   r.onupgradeneeded=()=>r.result.createObjectStore('stickers',{keyPath:'id'})
   r.onerror=()=>reject(r.error);r.onsuccess=()=>resolve(r.result)
  })
  records=await request('getAll');refreshExpenses()
  demo=!records.length&&localStorage.getItem('ct-demo')!=='0'
 }catch(e){db=null;demo=true;$('footer').textContent='当前浏览器不支持本地保存。请用 Chrome 或 Edge 打开此文件。'}
 render()
}
function select(k,id=''){day=k;focusId=id;render()}
function render(){
 const date=parseDate(day),y=date.getFullYear(),m=date.getMonth()
 const list=all().filter(r=>r.day.startsWith(monthKey())).sort((a,b)=>(b.created||0)-(a.created||0))
 $('#demo').hidden=!demo
 $('#month').textContent=y+'年 '+(m+1)+'月'
 let html='<i></i>'.repeat((new Date(y,m,1).getDay()+6)%7)
 for(let n=1;n<=new Date(y,m+1,0).getDate();n++){
  const key=monthKey()+'-'+pad(n),set=list.filter(r=>r.day===key),r=set.find(v=>v.id===focusId)||set[0]
  const visible=r?[r,...set.filter(a=>a!==r)].slice(0,2):[]
  html+=`<button aria-label="${key} · ${set.length}张" data-date="${key}" class="day ${key===day?'active':''} ${key===today?'today':''} ${r?'has':''} ${set.length>1?'multi':''}" style="--tilt:${(n*13)%21-10}deg">${r?visible.map(a=>`<img src="${a.url}" alt="${esc(a.name)}">`).join(''):n}${set.length>1?`<b class="count">${set.length}</b>`:''}</button>`
 }
 $('#days').innerHTML=html
 $('#days').onclick=e=>{const btn=e.target.closest('.day');if(btn)select(btn.dataset.date)}
 const num=type=>list.filter(r=>r.type===type).length
 $('#stats').innerHTML='<span>本月</span><span><b>'+num('咖啡')+'</b>杯咖啡</span><span><b>'+num('茶饮')+'</b>杯茶饮</span><span><b>'+num('食物')+'</b>份食物</span><span>'+new Set(list.map(r=>r.day)).size+' 天有记录</span>'
 $('#date').textContent=day===today?'今天':(m+1)+'月'+date.getDate()+'日'
 $('#weekday').textContent=(day===today?(m+1)+'月'+date.getDate()+'日 · ':'')+'周'+'日一二三四五六'[date.getDay()]
 const set=list.filter(r=>r.day===day),r=set.find(a=>a.id===focusId)||set[0]
 $('#weekday').textContent+=' · '+set.length+' 张'
 $('#record').innerHTML=set.length?set.map((a,i)=>`<button class="entry" data-index="${i}"><img src="${a.url}"><span>${esc(a.name)}${expenses.some(b=>b.uid===a.bill)?' · ¥'+(-expenses.find(b=>b.uid===a.bill).v/100).toFixed(2):''}</span></button>`).join(''):'<button id="empty">＋ 添加当天第一张照片</button>'
 $('#upload').lastChild.textContent=set.length?'再加一张':'选照片'
 if(!set.length)$('#empty').onclick=()=>$('#file').click()
 document.querySelectorAll('.entry').forEach(btn=>btn.onclick=()=>detail(set[btn.dataset.index]))
}
function detail(r){
 modal(r.name,'<div class="stage"><img class="sticker" src="'+r.url+'"></div><div id="note" class="muted">'+r.day+' · '+esc(r.type+(r.note?' · '+r.note:''))+'</div><div class="actions" id="recordActions">'+(r.example?'<button id="try">用这张示例试抠图 ↗</button>':'<button id="change">编辑</button><button id="down">下载贴纸</button><button id="remove">删除</button>')+'</div>')
 const bill=expenses.find(a=>a.uid===r.bill)
 if(bill)$('#note').append(document.createElement('br'),billLine(bill))
 if(r.example){$('#try').onclick=()=>startSample(assets.indexOf(r.url));return}
 $('#down').onclick=()=>download(r.url,r.name)
 $('#remove').onclick=()=>{modal('删除这张贴纸？','<p style="margin-top:15px">删除后无法恢复。</p><button class="primary" id="yes">确认删除</button>');$('#yes').onclick=async()=>{try{await request('delete',r.id);records=records.filter(v=>v!==r);closePop();select(day)}catch(e){$('#err').textContent=e.message}}}
 $('#change').onclick=()=>{modal('编辑记录','<div class="stage"><img class="sticker" src="'+r.url+'"></div>'+fields(r));bindSave(()=>r.url,r)}
}
function download(url,name){const a=document.createElement('a');a.href=url;a.download=name+'.png';a.click()}
function move(step){const t=parseDate(day);select(fmt(new Date(t.getFullYear(),t.getMonth()+step,1)))}
$('#prev').onclick=()=>move(-1);$('#next').onclick=()=>move(1);$('#today').onclick=()=>select(today)
$('#demo').onclick=toggleDemo
$('#album').onclick=()=>{
 const list=[...all()].sort((a,b)=>b.day.localeCompare(a.day))
 modal(demo?'示例贴纸册':'我的贴纸 · '+list.length,list.length?'<div class="library">'+list.map((r,i)=>'<button data-i="'+i+'"><img src="'+r.url+'"><span>'+esc(r.name)+'</span><small>'+r.day+'</small></button>').join('')+'</div>':'<p style="margin:25px 0">还没有贴纸，先选一张照片吧。</p>')
 document.querySelectorAll('.library button').forEach(b=>b.onclick=()=>{const r=list[b.dataset.i];closePop();select(r.day,r.id);detail(r)})
}
function fields(r){
 return `<button class="when" id="when" value="${r.day}">日期<span>${dateText(r.day)}　›</span></button>
 <div class="kinds" role="group" aria-label="品类">${['咖啡','茶饮','食物'].map(t=>`<label><input type="radio" name="kind" value="${t}" ${t===r.type?'checked':''}><span>${t}</span></label>`).join('')}</div>
 <input id="memo" aria-label="记录" maxlength="100" placeholder="随手记一句（选填）" value="${esc(r.note||'')}">
 <button class="primary" id="save">${r.id?'保存修改':'贴到日历'}</button>`
}
function dateText(key){
 const d=parseDate(key)
 return d.getFullYear()+'年'+(d.getMonth()+1)+'月'+d.getDate()+'日 · 周'+'日一二三四五六'[d.getDay()]
}
function chooseDay(){
 const field=$('#when'), month=parseDate(field.value)
 month.setDate(1)
 const picker=document.createElement('section')
 picker.id='coffeeDates'
 pop.append(picker)
 body.hidden=true
 $('#title').textContent='选择日期'
 function paint(){
  const y=month.getFullYear(),m=month.getMonth()
  let grid=[...'一二三四五六日'].map(d=>'<small>'+d+'</small>').join('')+'<i></i>'.repeat((month.getDay()+6)%7)
  for(let n=1;n<=new Date(y,m+1,0).getDate();n++){
   const key=fmt(new Date(y,m,n))
   grid+=`<button data-key="${key}" aria-pressed="${key===field.value}" class="${key===today?'now':''}"><span>${n}</span></button>`
  }
  picker.innerHTML=`<div class="line"><button class="round" aria-label="上月" data-step="-1">‹</button><strong>${y}年${m+1}月</strong><button class="round" aria-label="下月" data-step="1">›</button></div><div class="dates">${grid}</div><button class="returnToday" data-key="${today}">回到今天</button>`
 }
 picker.onclick=e=>{
  const btn=e.target.closest('button')
  if(!btn)return
  if(btn.dataset.step){
   month.setMonth(month.getMonth()+Number(btn.dataset.step))
   paint()
  }else{
   if(field.value!==btn.dataset.key)showBills(btn.dataset.key,'');field.value=btn.dataset.key
   field.querySelector('span').textContent=dateText(field.value)+'　›'
   closePop()
  }
 }
 paint()
}
let expenses=[]
function refreshExpenses(){
 if(!window.Diary?.expenses)return
 const result=Diary.expenses()
 if(!result)return inform('暂时无法读取支出')
 expenses=JSON.parse(result)
}
function billLine(a){
 return a.time+' · '+(a.desc||a.name||a.ch)+' · ¥'+(-a.v/100).toFixed(2)
}
function showBills(day,uid){
 const box=$('#bills')
 if(!box)return
 const list=expenses.filter(a=>a.ym===Number(day.slice(0,7).replace('-',''))&&a.day===Number(day.slice(-2)))
 const current=expenses.find(a=>a.uid===uid)
 if(current&&!list.includes(current))list.unshift(current)
 box.hidden=!list.length
 box.innerHTML='<summary>关联支出 · '+(current?'¥'+(-current.v/100).toFixed(2):'选填')+'</summary>'+[null,...list].map(a=>'<label><input type="radio" name="bill" value="'+(a?.uid||'')+'" '+(a===(current||null)?'checked':'')+'>'+esc(a?billLine(a):'不关联')+'</label>').join('')
 box.onchange=()=>showBills(day,$('input[name=bill]:checked').value)
}
function bindSave(getUrl,old){
 refreshExpenses()
 $('#save').insertAdjacentHTML('beforebegin','<details id="bills"></details>')
 showBills($('#when').value,old?.bill)

 $('#when').onclick=chooseDay
 const save=$('#save')
 save.onclick=async()=>{
  if(!db)return $('#err').textContent='浏览器不支持本地保存。'
  const when=$('#when'),kind=$('input[name=kind]:checked').value
  if(!when.value||!when.checkValidity())return $('#err').textContent='请选择有效日期'
  const url=getUrl()
  if(!url)return $('#err').textContent='请重新选择照片'
  const r={url,bill:$('input[name=bill]:checked')?.value||'',day:when.value,type:kind,name:old && old.name!==old.type ? old.name : kind,note:$('#memo').value.trim(),id:old?.id||crypto.randomUUID(),created:old?.created||Date.now()}
  save.disabled=true
  try{
   await request('put',r);records=records.filter(a=>a.id!==r.id);records.push(r)
   demo=false;closePop();select(r.day,r.id);inform(old?'记录已更新':'已贴到 '+r.day)
  }catch(e){save.disabled=false;$('#err').textContent=e.message}
 }
}
async function startSample(i){await processImage(()=>sample(i),names[i],types[i])}
async function processImage(load,name='',type='咖啡'){
 const id=++task
 modal('制作贴纸','<div class="stage"><p class="muted">正在本机分离主体…</p></div>')
 let src
 try{
  src=resized(await load());if(id!==task)return
  const mask=await segment(src)
  if(id===task)editor(src,mask,name,type)
 }catch(e){
  if(id!==task)return
  modal('没能生成贴纸','<p style="margin-top:15px">请换一张主体清晰、背景简单的照片。</p><button class="primary" id="retry">重新选照片</button>')
  $('#retry').onclick=()=>{closePop();$('#file').click()}
 }
}
function editor(src,mask,name,type){
 const result=sticker(src,mask,3)
 if(!result)throw Error('没有主体')
 const url=result.toDataURL()
 modal('记录这一刻','<div id="canvasBox"><img class="sticker" src="'+url+'"></div>'+fields({day,type}))
 bindSave(()=>url)
}
$('#samples').innerHTML='<small>试试示例</small>'+assets.map((url,i)=>'<button title="'+names[i]+'"><img src="'+url+'"></button>').join('')
document.querySelectorAll('#samples button').forEach((btn,i)=>btn.onclick=()=>startSample(i))
$('#upload').onclick=()=>$('#file').click()
async function handle(file){
 if(!file||pop.open)return
 if(!file.type.startsWith('image/'))return inform('请选择图片文件')
 const url=URL.createObjectURL(file)
 return processImage(()=>image(url)).finally(()=>URL.revokeObjectURL(url))
}
$('#file').onchange=e=>{handle(e.target.files[0]);e.target.value=''}
document.onpaste=e=>handle(e.clipboardData.files[0])
document.ondragover=e=>{e.preventDefault();document.body.classList.add('drag')}
document.ondragleave=()=>document.body.classList.remove('drag')
document.ondrop=e=>{e.preventDefault();document.body.classList.remove('drag');handle(e.dataTransfer.files[0])}
$('#capture').onclick=async()=>{
 const id=++task
 modal('拍一张','<video autoplay muted playsinline></video><button class="primary" disabled id="shutter">拍照并抠图</button>')
 try{
  const media=await navigator.mediaDevices.getUserMedia({video:{width:{ideal:1600},facingMode:{ideal:'environment'}},audio:false})
  if(task!==id){media.getTracks().forEach(t=>t.stop());return}
  stream=media;const video=$('video');video.srcObject=stream;await video.play()
  if(task!==id)return
  $('#shutter').disabled=false
  $('#shutter').onclick=()=>{const c=cv(video.videoWidth,video.videoHeight);ctx(c).drawImage(video,0,0);stop();processImage(()=>c)}
 }catch(e){if(task===id){stop();modal('摄像头不可用','<p style="margin-top:20px">请检查摄像头和浏览器权限，或从电脑选择照片。</p><button class="primary" id="pick">选择照片</button>');$('#pick').onclick=()=>{closePop();$('#file').click()}}}
}
window.onpagehide=stop
init()