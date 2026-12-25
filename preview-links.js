let diaryIntent=null
window.openExpense=uid=>{
 const a=data.find(r=>r.uid===uid&&r.v<0)
 if(!a)return toast('账单已移除')
 switchPage(0);y=Math.floor(a.ym/100);m=a.ym%100;d=a.day;fold.delete(d);render()
 $('#day'+d)?.scrollIntoView({block:'nearest'})
 edit(a.id)
}
function linkSection(a){
 if(a.v>=0)return
 const area=document.createElement('div')
 area.className='links'
 $('#chips').after(area)
 const original=()=>JSON.stringify([$('#billDate').value,$('#payee').value,$('#product').value,$('#amount').value,selected,direction])
 const initial=original()
 function jump(r){
  if(original()!==initial)return toast('请先保存账单修改，再打开贴纸')
  diaryIntent={day:r?.day||dateString(a.ym,a.day),uid:a.uid,id:r?.id}
  switchPage(3)
 }
 async function update(){
  const list=await stickerStore()
  if(!area.isConnected)return
  const linked=list.filter(r=>r.bill===a.uid)
  area.innerHTML='<div class="line"><strong>关联贴纸'+(linked.length?' · '+linked.length:'')+'</strong><div><button class="add albumPick">贴纸册</button><button class="add makeSticker">＋ 添加贴纸</button></div></div><div class="linkedPhotos"></div>'
  area.querySelector('.makeSticker').onclick=()=>jump()
  area.querySelector('.albumPick').onclick=()=>pick(list)
  for(const r of linked){
   const b=document.createElement('button')
   b.innerHTML='<img alt="查看贴纸"><small></small>'
   b.querySelector('img').src=r.url;b.querySelector('small').textContent=r.note||r.name
   b.onclick=()=>jump(r)
   area.querySelector('.linkedPhotos').append(b)
  }
 }
 function pick(list){
  const when=dateString(a.ym,a.day)
  const box=document.createElement('dialog')
  box.id='pickAlbum'
  box.innerHTML='<div class="line"><h2>关联贴纸</h2><button aria-label="关闭">✕</button></div><p class="muted">优先显示账单当天。取消勾选只解除关联，保留照片。</p><div class="albumGrid"></div><button class="save">保存关联</button>'
  box.querySelector('button').onclick=()=>box.close()
  box.onclose=()=>box.remove()
  const edits=new Map()
  const candidates=list.filter(r=>!r.bill||r.bill===a.uid||![...data,...trash].some(b=>b.uid===r.bill&&b.v<0)).sort((l,r)=>Number(r.day===when)-Number(l.day===when)||r.day.localeCompare(l.day))
  for(const r of candidates){
   const b=document.createElement('button')
   b.innerHTML='<img alt=""><span></span><small></small>'
   b.querySelector('img').src=r.url;b.querySelector('span').textContent=r.note||r.name;b.querySelector('small').textContent=r.day
   b.setAttribute('aria-pressed',r.bill===a.uid)
   b.onclick=()=>{
    const on=b.getAttribute('aria-pressed')!=='true'
    b.setAttribute('aria-pressed',on)
    if(on===(r.bill===a.uid))edits.delete(r.id)
    else edits.set(r.id,{...r,bill:on?a.uid:''})
   }
   box.querySelector('.albumGrid').append(b)
  }
  if(!candidates.length)box.querySelector('p').textContent='还没有可关联的贴纸。可以返回账单，点「拍照 / 选图」添加。'
  const save=box.querySelector('.save')
  save.disabled=!candidates.length
  save.onclick=async()=>{
   save.disabled=true
   try{
    if(edits.size)await new Promise((ok,fail)=>{
     const req=indexedDB.open('flow-preview-stickers-v1',1)
     req.onerror=()=>fail()
     req.onsuccess=()=>{
      const db=req.result,tx=db.transaction('stickers','readwrite'),store=tx.objectStore('stickers')
      tx.oncomplete=()=>ok();tx.onabort=()=>fail()
      for(const row of edits.values()){
       const get=store.get(row.id)
       get.onsuccess=()=>{
        const current=get.result
        if(!current||current.bill!==list.find(r=>r.id===row.id).bill)return tx.abort()
        store.put({...current,bill:row.bill})
       }
      }
      db.close()
     }
    })
    box.close();await update()
   }catch{box.querySelector('p').textContent='保存失败，请关闭并重新打开账单核对。';save.disabled=false}
  }
  $('#app').append(box);box.showModal()
 }
 update().catch(()=>area.textContent='暂时无法读取贴纸')
}
window.takeDiaryIntent=()=>{const value=diaryIntent;diaryIntent=null;return value}
