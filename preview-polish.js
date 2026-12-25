function drawTitle(){
 const pen=managing?'M5 8L23 5L42 21L27 36L7 20Z M14 13a2 2 0 1 0 .1 0 M18 19l9 8 M24 17l6 5':
 tab===1?'M6 32L4 14L12 12L14 32 M19 32L18 21L25 20L27 32 M32 32L33 8L41 6L40 32 M3 34L44 33 M6 6L12 4 M15 5L17 1':
 tab===2?'M6 10L19 13L35 5L42 29L23 36L8 33Z M19 13L23 36 M25 17L33 13 M26 22L36 18 M10 17L14 18':
 'M8 4L14 7L19 4L24 8L31 4L33 33L27 30L22 35L16 31L10 34Z M14 13L26 12 M15 18L23 17 M15 24L20 24 M37 9L42 6 M38 14L44 14'
 const art='<svg aria-hidden="true" class="sketch" viewBox="0 0 48 40" stroke-linecap="round" stroke-linejoin="round" stroke="currentColor" fill="none" stroke-width="2.4"><path d="'+pen+'"/><path d="M34 35l7 -3" stroke="#df6742" stroke-width="3"/></svg>'
 $('h1').insertAdjacentHTML('beforeend',art)
 const badge=$('.identity .badge');if(badge)badge.innerHTML=art
}
function duplicatePrompt(year,month,day,value){
 const clean=s=>(s||'').normalize('NFKC').replace(/\s/g,'').toLowerCase()
 const desc=clean($('#product').value),name=clean($('#payee').value)
 const minutes=s=>Number(s.slice(0,2))*60+Number(s.slice(3,5))
 const matches=data.filter(a=>{
  if(a.id===editing.id||a.ym!==year*100+month||a.day!==day||a.v!==value||a.ch!==editing.ch)return false
  const gap=Math.abs(minutes(a.time)-minutes(editing.time))
  if(desc&&a.desc&&productBase(desc)!==productBase(a.desc))return false
  if(name&&a.name&&name!==clean(a.name))return false
  return gap===0||(gap<=5&&((desc&&a.desc&&productBase(desc))||(name&&name===clean(a.name))))
 })
 if(!matches.length)return false
 const a=matches.sort((a,b)=>Math.abs(minutes(a.time)-minutes(editing.time))-Math.abs(minutes(b.time)-minutes(editing.time)))[0]
 const box=document.createElement('dialog')
 box.id='dupCheck'
 box.innerHTML=`<div class="line"><h2>这笔可能记过了</h2><button class="cancel" aria-label="返回修改">×</button></div>
 <p>同一天有 ${matches.length} 笔相同渠道、相同金额的记录，时间相差不超过 5 分钟。</p>
 <small>正在记入</small>
 <div class="match"><div class="line"><b>${esc($('#product').value.trim()||$('#payee').value.trim()||tags[selected])}</b><b>${cash(value)}</b></div>
 <small>${dateString(year*100+month,day)}　${editing.time} · ${editing.ch} · ${esc(tags[selected])}</small></div>
 <small>已有账单</small>
 <div class="match"><div class="line"><b>${esc(a.desc||a.name||tags[a.t])}</b><b>${cash(a.v)}</b></div>
 <small>${dateString(a.ym,a.day)}　${a.time} · ${a.ch} · ${esc(tags[a.t])}</small></div>
 <div class="actions"><button id="keepOld">只留原账单</button><button id="keepBoth">仍然记一笔</button></div>`
 $('#app').append(box)
 box.onclose=()=>box.remove()
 box.querySelector('.cancel').onclick=()=>box.close()
 box.querySelector('#keepOld').onclick=()=>{box.close();closeSheet();toast('未新增账单')}
 box.querySelector('#keepBoth').onclick=()=>{box.close();save(true)}
 box.showModal()
 return true
}
