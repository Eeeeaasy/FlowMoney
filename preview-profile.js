let account={nick:'流记用户',book:'个人账本',avatar:'🍵'},trash=[],picking=false
function photoURL(v){
 return typeof v==='string'&&v.length<300000&&/^data:image\/jpeg;base64,\/9j\/[A-Za-z0-9+/]+=*$/.test(v)
}
function portrait(v){
 return photoURL(v)?'<img alt="个人头像" src="'+v+'">':esc(v||'🍵')
}
const marked=new Set(),lifetime=30*86400000
function safeAccount(p){
 return p&&typeof p.nick==='string'&&typeof p.book==='string'?
 {nick:p.nick.slice(0,16),book:p.book.slice(0,20),avatar:photoURL(p.avatar)||typeof p.avatar==='string'&&p.avatar.length<=5?p.avatar:'🍵'}:{nick:'流记用户',book:'个人账本',avatar:'🍵'}
}
function profile(){
 const visible=data.filter(a=>income||a.v<0)
 const days=new Set(visible.map(a=>a.ym*100+a.day)).size
 const link=(name,hint,action)=>`<button class="line manage" onclick="${action}"><span>${name}</span><small>${hint}</small>${icon('next')}</button>`
 main.innerHTML=`<article class="panel person">
 <button class="line account" onclick="editAccount()"><span class="portrait emoji">${portrait(account.avatar)}</span><span><b>${esc(account.nick)}</b><small>${esc(account.book)}</small></span>${icon('next')}</button>
 <div class="bookCount">已记录 <b>${days}</b> 天　·　共 <b>${visible.length}</b> 笔</div></article>
 <article class="panel group"><h3>记账管理</h3>
 ${link('标签管理',tags.length+' 个标签','openTags()')}
 ${link('周期账单',plans.length?plans.length+' 项':'每月固定支出','planList()')}
 ${link('桌面小组件','效果预览','widget()')}
 ${link('记账偏好',income?'收支':'仅支出','preferences()')}
 ${link('回收站',trash.length?trash.length+' 笔':'保留 30 天','binPage()')}</article>
 <article class="panel group"><h3>数据与帮助</h3>
 ${link('数据管理','备份与恢复','storagePage()')}
 ${link('使用帮助','网页版','tipsPage()')}
 ${link('模拟付款识别','体验推荐','demoPayment()')}</article>`
}
function demoPayment(){
 draft={desc:'冰拿铁',name:'',v:1260,ch:'支付宝',time:'09:15',date:localDay(0),side:-1}
 startDraft()
}
function editAccount(){
 show('personEdit','编辑个人资料',`<form id="personForm"><input id="photoFile" type="file" accept="image/jpeg,image/png,image/webp,image/avif" hidden>
 <button type="button" id="pickPhoto"><span id="photoPreview" class="emoji">${portrait(account.avatar)}</span><span id="photoHint">点击更换头像</span></button>
 <label class="field">昵称<input required maxlength="16" id="nick"></label>
 <label class="field">账本名称<input required maxlength="20" id="bookName"></label>
 <button class="save">保存资料</button></form>`)
 $('#nick').value=account.nick;$('#bookName').value=account.book
 let avatar=account.avatar
 const file=$('#photoFile'),pick=$('#pickPhoto'),preview=$('#photoPreview'),save=$('#personForm .save'),hint=$('#photoHint')
 pick.onclick=()=>file.click()
 file.onchange=async()=>{
  const f=file.files[0];file.value=''
  if(!f)return
  const url=URL.createObjectURL(f)
  save.disabled=pick.disabled=true;hint.textContent='正在处理照片…'
  try{
   if(!['image/jpeg','image/png','image/webp','image/avif'].includes(f.type))throw Error()
   const im=new Image();im.src=url;await im.decode()
   const size=Math.min(im.naturalWidth,im.naturalHeight)
   const c=document.createElement('canvas');c.width=c.height=320
   const g=c.getContext('2d');g.fillStyle='#f7f5ee';g.fillRect(0,0,320,320)
   g.drawImage(im,(im.naturalWidth-size)/2,(im.naturalHeight-size)/2,size,size,0,0,320,320)
   const result=c.toDataURL('image/jpeg',0.9)
   if(!photoURL(result))throw Error()
   avatar=result;preview.innerHTML=portrait(avatar);hint.textContent='重新选择照片'
  }catch{hint.textContent='照片无法读取，请换一张 JPG 或 PNG'}
  finally{URL.revokeObjectURL(url);save.disabled=pick.disabled=false}
 }
 $('#personForm').onsubmit=e=>{
  e.preventDefault()
  const nick=$('#nick').value.trim(),book=$('#bookName').value.trim()
  if(!nick||!book)return toast('请填写昵称和账本名称')
  if(save.disabled)return
  account={nick,book,avatar}
  persist();closeSheet();render();toast('资料已更新')
 }
}
function preferences(){
 show('prefs','记账偏好',`<div class="pair"><div>记录收入<small>关闭后隐藏收入，已有收入仍保留</small></div>
 <button class="switch" aria-label="记录收入" role="switch" aria-checked="${income}" onclick="income=!income;positive=false;persist();render();preferences()"></button></div>`)
}
function tipsPage(){
 show('help','使用帮助','<p>长按账单或点标题旁的「多选」，可以统一修改标签或删除记录。删除后 30 天内可在回收站找回。</p><p>网页预览含示例数据，保存在当前浏览器，与手机独立。清除浏览器数据前请先备份。</p><p>贴纸页支持选图、拍照和关联当日支出。跨应用付款识别仅限安卓。</p>')
}
function storagePage(){
 show('storage','数据管理',`<button class="line manage" onclick="backup()">完整备份<small>含资料、贴纸与回收站</small></button>
 <button class="line manage" onclick="$('#file').click()">恢复备份${icon('next')}</button>
 <input hidden id="file" type="file" accept=".json" onchange="readBackup(this)">
 <button class="line manage" onclick="excel()">导出 Excel<small>全部收支</small></button>
 <button class="line manage" style="color:#ac423a" onclick="resetBook()">清空账单与回收站</button>
 <p class="muted">文件包含隐藏的收入，未加密，请妥善保管。</p>`)
}
function binPage(){
 purge()
 show('bin','回收站',`<p class="muted">删除满 30 天后自动清除。恢复账单会保留原日期和贴纸关联。</p>
 ${trash.length?'<div class="line"><button class="add" onclick="binAction(-1,false)">全部恢复</button><button class="danger" onclick="binAction(-1,true)">清空回收站</button></div>':'<p class="empty">回收站是空的</p>'}
 ${trash.map((a,i)=>`<div class="binRow"><div class="line"><b>${esc(a.desc||a.name||tags[a.t])}</b><b>${a.v>0?'+':'−'}${cash(a.v)}</b></div><small>${dateString(a.ym,a.day)} · ${esc(tags[a.t])} · 剩余 ${Math.ceil((a.removed+lifetime-Date.now())/86400000)} 天</small><div><button class="add" onclick="binAction(${i},false)">恢复</button><button class="danger" onclick="binAction(${i},true)">彻底删除</button></div></div>`).join('')}`)
}
function purge(){
 const valid=trash.filter(a=>a.removed>Date.now()-lifetime)
 if(valid.length!==trash.length){trash=valid;persist()}
}
function binAction(i,erase){
 const target=i<0?trash.slice():[trash[i]]
 const apply=()=>{
  trash=trash.filter(a=>!target.includes(a))
  if(!erase)for(const a of target){delete a.removed;a.id=data.length;data.push(a)}
  persist();render();binPage();toast(erase?'已彻底删除':'已恢复 '+target.length+' 笔')
 }
 if(!erase)return apply()
 show('erase','彻底删除 '+target.length+' 笔？','<p>此操作无法撤销，贴纸图片会保留。</p><button class="save" id="eraseNow">确认彻底删除</button><button class="removeTag" onclick="binPage()">取消</button>')
 $('#eraseNow').onclick=apply
}
function selectBills(on){
 picking=on;marked.clear()
 if(on)fold.clear()
 render()
}
function flipBill(i){
 marked.has(i)?marked.delete(i):marked.add(i)
 render()
}
function batchUI(){
 $('#pickBills').hidden=tab!==0||picking
 $('#pickHeader').hidden=!picking
 if(!picking)return
 $('.tools').hidden=true
 const list=rows(),all=list.length&&list.every(a=>marked.has(a.id))
 $('#pickHeader').innerHTML=`<button onclick="marked.clear();if(!${!!all})rows().forEach(a=>marked.add(a.id));fold.clear();render()">${all?'取消全选':'全选本月'}</button><button onclick="selectBills(false)">取消</button>`
 for(const b of main.querySelectorAll('[data-bill]')){
  const i=+b.dataset.bill
  b.onclick=()=>flipBill(i)
  b.insertAdjacentHTML('afterbegin',`<span class="tick ${marked.has(i)?'checked':''}">${marked.has(i)?'✓':''}</span>`)
 }
 $('#batchTools').hidden=false
 $('#batchTools').innerHTML=`<button onclick="bulkTag()" ${marked.size?'':'disabled'}>修改标签</button><button onclick="discard([...marked])" ${marked.size?'':'disabled'}>删除（${marked.size}）</button>`
}
function bulkTag(){
 const plus=data[[...marked][0]].v>0
 if([...marked].some(i=>(data[i].v>0)!==plus))return toast('收入与支出请分开修改标签')
 show('bulk','修改 '+marked.size+' 笔的标签',`<div class="chips">${tags.map((name,i)=>incoming.includes(i)===plus?`<button data-t="${i}">${mark(i)}${esc(name)}</button>`:'').join('')}</div><button class="save" id="applyTag" disabled>确认修改</button>`)
 let index
 for(const b of sheet.querySelectorAll('[data-t]'))b.onclick=()=>{
  sheet.querySelector('.active')?.classList.remove('active');b.classList.add('active');index=+b.dataset.t
  $('#applyTag').disabled=false
 }
 $('#applyTag').onclick=()=>{for(const i of marked)data[i].t=index;persist();closeSheet();selectBills(false);toast('标签已更新')}
}
function discard(ids){
 const set=new Set(ids)
 show('delete','移入回收站？',`<p>这 ${ids.length} 笔将从统计中移除，30 天内可恢复。</p><button class="save" id="yes">确认移入</button>`)
 $('#yes').onclick=()=>{
  const keep=[]
  for(const a of data){
   if(set.has(a.id))trash.unshift({...a,removed:Date.now()})
   else keep.push(a)
  }
  data.length=0;keep.forEach((a,id)=>{a.id=id;data.push(a)})
  persist();closeSheet();selectBills(false);toast('已移入回收站')
 }
}
let pressTimer,blockTap=0
main.addEventListener('pointerdown',e=>{
 const b=e.target.closest('[data-bill]')
 if(!b||tab||picking||e.button!==0)return
 clearTimeout(pressTimer)
 pressTimer=setTimeout(()=>{
  blockTap=Date.now()+480;marked.add(+b.dataset.bill);picking=true;render()
 },500)
})
for(const type of ['pointerup','pointercancel','pointerleave','scroll'])main.addEventListener(type,()=>clearTimeout(pressTimer))
main.addEventListener('click',e=>{if(Date.now()<blockTap){e.preventDefault();e.stopPropagation()}},true)
main.addEventListener('contextmenu',e=>{if(e.target.closest('[data-bill]'))e.preventDefault()})
function validateExtras(b){
 b.account=safeAccount(b.account||account)
 if(b.trash===undefined)b.trash=[]
 if(!Array.isArray(b.trash)||b.trash.some(a=>!Number.isSafeInteger(a.removed)||a.removed>Date.now()+86400000))throw Error()
 b.trash=validate({...b,data:b.trash,pending:[]}).data.map((a,i)=>({...a,removed:b.trash[i].removed})).filter(a=>a.removed>Date.now()-lifetime)
 if(new Set([...b.data,...b.trash].map(a=>a.uid)).size!==b.data.length+b.trash.length)throw Error()
}
