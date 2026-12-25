let managing=false,batch=false,chosen=new Set()
function openTags(plus=false){
 managing=true;manageIncome=plus;batch=false;chosen.clear();render();main.scrollTop=0
}
function leaveTags(){
 if(batch){batch=false;chosen.clear();return render()}
 go(2)
}
function sideTags(){
 return tags.map((_,i)=>i).filter(i=>incoming.includes(i)===manageIncome)
}
function tagPage(){
 const ids=sideTags(),counts=tags.map(()=>0)
 for(const a of [...data,...pending])counts[a.t]++
 const all=ids.length&&ids.every(i=>chosen.has(i))
 main.innerHTML=`<article class="panel tagList">
 <div class="line"><button class="add" onclick="leaveTags()">‹ 返回</button>
 <button class="add" onclick="batch=!batch;chosen.clear();render()">${batch?'取消':'批量管理'}</button></div>
 <div class="segment tagTabs"><button class="${manageIncome?'':'on'}" onclick="openTags()">支出标签</button><button class="${manageIncome?'on':''}" onclick="openTags(true)">收入标签</button></div>
 <div class="line tagInfo"><small>${batch?'已选 '+chosen.size+' 个':'共 '+ids.length+' 个 · 全部月份'}</small>
 ${batch?`<button class="add" onclick="chosen=new Set(${all?'[]':'sideTags()'});render()">${all?'取消全选':'全选'}</button>`:'<button class="add" onclick="tagForm()">＋ 新增标签</button>'}</div>
 ${ids.map(i=>`<button class="line manage tagRow" onclick="tagTap(${i})">${mark(i)}${esc(tags[i])}<small>${counts[i]} 笔</small>${batch?`<span class="tick ${chosen.has(i)?'checked':''}">${chosen.has(i)?'✓':''}</span>`:icon('next')}</button>`).join('')||'<p class="muted">还没有标签</p>'}
 </article>`
 $('#batchTools').hidden=!batch
 $('#batchTools').innerHTML=`<button ${chosen.size?'':'disabled'} onclick="moveTags([...chosen],true)">合并到…</button><button ${chosen.size?'':'disabled'} onclick="moveTags([...chosen],false)">删除（${chosen.size}）</button>`
}
function tagTap(i){
 if(batch){if(chosen.has(i))chosen.delete(i);else chosen.add(i);return render()}
 tagForm(i)
 $('#add').insertAdjacentHTML('afterend',`<button class="removeTag" onclick="moveTags([${i}],false)">删除标签</button>`)
}
function moveTags(ids,merge){
 const source=new Set(ids),remain=sideTags().filter(i=>!source.has(i))
 const affected=[...data,...pending].filter(a=>source.has(a.t)).length
 if(!remain.length)return toast('请至少保留一个同类标签')
 const needs=merge||affected>0
 show('transfer',merge?'合并标签':'删除标签',`<p id="report">${ids.map(i=>esc(tags[i])).join('、')}</p>
 <p>${needs?'请选择接收标签。'+affected+' 笔记录将转入，原标签会被删除。':'这些标签没有关联记录，删除后无法撤销。'}</p>
 <div class="chips" id="targets">${needs?remain.map(i=>`<button data-key="${i}">${mark(i)}${esc(tags[i])}</button>`).join(''):''}</div>
 <button id="confirmTags" class="save" ${needs?'disabled':''}>${merge?'确认合并':needs?'转移记录并删除':'确认删除'}</button>`)
 let dest=-1
 for(const b of document.querySelectorAll('#targets button'))b.onclick=()=>{
  $('#targets .active')?.classList.remove('active');b.classList.add('active');dest=+b.dataset.key;$('#confirmTags').disabled=false
 }
 $('#confirmTags').onclick=()=>{
  if(needs&&!remain.includes(dest))return
  const keep=tags.map((_,i)=>i).filter(i=>!source.has(i))
  const map=new Map(keep.map((i,j)=>[i,j]))
  for(const a of [...data,...pending])a.t=map.get(source.has(a.t)?dest:a.t)
  tags=keep.map(i=>tags[i]);faces=keep.map(i=>faces[i]);incoming=incoming.filter(i=>map.has(i)).map(i=>map.get(i))
  persist();closeSheet();openTags(manageIncome);toast('已处理 '+ids.length+' 个标签，保留全部账单')
 }
}
