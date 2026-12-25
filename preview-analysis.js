let chartMode='heat'
const monthId=(year,month)=>year*100+month
function offsetMonth(year,month,n){
 const dt=new Date(year,month-1+n,1)
 return monthId(dt.getFullYear(),dt.getMonth()+1)
}
function periodInfo(){
 const date=new Date(),key=monthId(y,m),current=monthId(date.getFullYear(),date.getMonth()+1)
 const days=new Date(y,m,0).getDate(),elapsed=key===current?date.getDate():key<current?days:0
 const prev=offsetMonth(y,m,-1),end=Math.min(elapsed,new Date(y,m-1,0).getDate())
 const group=k=>data.filter(a=>a.ym===k&&(a.v>0)===positive)
 const list=group(key),daily=Array(days).fill(0)
 for(const a of list)daily[a.day-1]+=Math.abs(a.v)
 const cur=list.filter(a=>a.day<=end),past=group(prev).filter(a=>a.day<=end)
 const changes=tags.map((tag,t)=>({tag,t,before:sum(past.filter(a=>a.t===t),positive),after:sum(cur.filter(a=>a.t===t),positive)})).filter(a=>a.before||a.after)
 changes.sort((a,b)=>b.after-b.before-(a.after-a.before))
 return {elapsed,days,daily,list,end,prev,cur,past,changes}
}
function variation(a,b){
 if(!b)return a?'新增':'持平'
 const pct=100*(a-b)/b
 return pct===0?'持平':(pct>0?'↑ ':'↓ ')+Math.abs(pct).toFixed(1)+'%'
}
function compareMonths(){
 const {cur,past,end,prev,changes}=periodInfo()
 const line=(t,a,b)=>`<div class="delta"><span>${esc(t)}</span><span>${cash(b)}</span><span>${cash(a)}</span><b>${variation(a,b)}</b></div>`
 show('comparison','同期对比',`<p class="muted">两个月均只统计 1 日至 ${end} 日，按增加金额排序</p>
 <div class="delta"><small>类别</small><small>${prev%100} 月</small><small>${m} 月</small><small>变化</small></div>
 ${line('合计',sum(cur,positive),sum(past,positive))}${changes.map(c=>line(c.tag,c.after,c.before)).join('')}`)
}
function analysis(){
 const scroll=main.scrollTop
 baseAnalysis()
 const type=positive?'收入':'支出'
 const ask='<button class="askFlow" onclick="askBook()">'+icon('search')+' 查一笔，或问问账本</button>'
 if(annual){
  main.firstElementChild.insertAdjacentHTML('beforeend','<button class="yearLink" onclick="showAnnual()">生成年度'+type+'手账　↗</button>')
 }else{
  const {daily,elapsed,end,cur,past,list,changes}=periodInfo()
  const peak=Math.max(...daily),total=sum(list,positive)
  const oldBars=main.querySelector('.bars')?.outerHTML||''
  const axis=main.querySelector('.axis')?.outerHTML||''
  const a=sum(cur,positive),b=sum(past,positive),empty=daily.slice(0,elapsed).filter(v=>!v).length
  const palette=['#f2f4f1','#dceee3','#acd7bd','#66ae8c','#20664e']
  const heat=`<div class="heat">${[...'一二三四五六日'].map(d=>'<small>'+d+'</small>').join('')}
  ${'<i></i>'.repeat((new Date(y,m-1,1).getDay()+6)%7)}
  ${daily.map((v,i)=>{
    const level=v?Math.ceil(Math.sqrt(v/peak)*4):0
    const amount=v>=1e10?+(v/1e10).toFixed(1)+'亿':v>=1e6?+(v/1e6).toFixed(v>=1e9?0:1)+'万':v>=1e5?String(v/100):v%100?(v/100).toFixed(2):String(v/100)
    const label=(i+1)+'日 · '+type+cash(v)
    return `<button style="background:${palette[level]};color:${level>=3?'white':i>=elapsed&&!v?'#a7aea9':'#24332d'}" title="${label}" aria-label="${label}" ${v?'onclick="drill('+(i+1)+')"':'disabled'}>${i+1}${v?'<span>'+amount+'</span>':''}</button>`
  }).join('')}</div><div class="heatLegend"><small>${peak?'最高 '+(daily.indexOf(peak)+1)+' 日 · '+cash(peak):'暂无记录'}</small><small>少</small>${palette.map(c=>'<i style="background:'+c+'"></i>').join('')}<small>多</small></div>`
  const winner=changes[0]
  main.firstElementChild.outerHTML=`<article class="panel overview">
   <div class="line"><h3>本月${type}</h3><small>${list.length} 笔${list.length?' · 笔均 '+cash(total/list.length):''}</small></div>
   <b class="figure">${cash(total)}</b>
   <div class="facts"><div><small>日均${type}</small><b>${elapsed?cash(daily.slice(0,elapsed).reduce((a,b)=>a+b,0)/elapsed):'—'}</b></div><div><small>无${type}记录</small><b>${elapsed?empty+' 天':'—'}</b></div>
   <button onclick="compareMonths()" ${end?'':'disabled'}><small>上月同期 ›</small><b>${!end||!past.length?'暂无对照':variation(a,b)}</b></button></div>
   ${end&&past.length&&winner&&winner.after>winner.before?`<button class="trendNote" onclick="compareMonths()">前 ${end} 天，${esc(winner.tag)}比上月同期多 ${cash(winner.after-winner.before)}　›</button>`:''}
${!positive&&list.length?'<button class="yearLink" onclick="receipt()">生成月度支出小票　↗</button>':''}
   </article><article class="panel"><div class="line"><h3>每日${type}</h3><div class="segment">${['热力图','柱状图'].map((s,i)=>`<button class="${(chartMode==='heat')===!i?'on':''}" onclick="chartMode='${i?'bars':'heat'}';analysis()">${s}</button>`).join('')}</div></div>
   ${chartMode==='heat'?heat:oldBars?oldBars+axis:'<p class="muted">暂无记录</p>'}</article>`
 }
 main.insertAdjacentHTML('afterbegin',ask)
 main.scrollTop=scroll
}
function askBook(){
 show('ask','查账',`<form id="askForm"><input id="queryText" maxlength="80" placeholder="例如，最近三个月咖啡花了多少" autocomplete="off"><button>查询</button></form>
 <div class="examples">${['本月餐饮花了多少','最近三个月冰拿铁','今年超过100元的交通支出','上个月微信消费'].map(t=>'<button>'+t+'</button>').join('')}</div>
 <p class="muted">本机规则查询，可组合月份、标签、商品关键词、支付渠道和金额。未写时间时查询当前视图。</p><div id="answers"></div>`)
 $('#askForm').onsubmit=e=>{e.preventDefault();queryBook($('#queryText').value)}
 for(const btn of document.querySelectorAll('.examples button'))btn.onclick=()=>{$('#queryText').value=btn.textContent;queryBook(btn.textContent)}
 $('#queryText').focus()
}
function queryBook(raw){
 let q=raw.normalize('NFKC').toLowerCase().replace(/[\s?？,，。]/g,'')
 const answer=$('#answers'),dt=new Date(),cy=dt.getFullYear(),cm=dt.getMonth()+1
 if(!q){answer.textContent='请输入查询内容';return}
 let start=annual?y*100+1:y*100+m,end=annual?y*100+12:start,day=0
 const period=q.match(/最近?(\d+|[一二两三四五六七八九十])个?月|今天|昨天|上个月|上月|这个月|本月|当月|今年|去年|本年|(?:\d{4}年)?(?:1[0-2]|0?[1-9])月|\d{4}年/)
 if(period){
  const p=period[0];q=q.replace(p,'')
  if(period[1]){
   const n=Number(period[1])||'零一二三四五六七八九十'.indexOf(period[1].replace('两','二'))
   if(n<1||n>120){answer.textContent='请输入 1 至 120 个月';return}
   start=offsetMonth(cy,cm,1-n);end=cy*100+cm
  }else if(p.endsWith('天')){
   dt.setDate(dt.getDate()-(p==='昨天'?1:0));day=dt.getDate();start=end=monthId(dt.getFullYear(),dt.getMonth()+1)
  }else if(p.endsWith('年')){
   start=(parseInt(p)||cy-(p==='去年'?1:0))*100+1;end=start+11
  }else if(/^\d/.test(p)){
   const parts=p.slice(0,-1).split('年').map(Number);start=end=monthId(parts.length===2?parts[0]:cy,parts.at(-1))
  }else start=end=offsetMonth(cy,cm,p.startsWith('上')?-1:0)
 }
 const incomingQuery=/收入|赚了/.test(q)
 if(incomingQuery&&!income){answer.textContent='收入已隐藏，可在「我的」开启收入记录。';return}
 const channel=q.match(/微信|支付宝|银行卡|手动/)?.[0]
 q=q.replace(/(\d+(?:\.\d{1,2})?)元?(以上|以下)/g,(_,v,word)=>(word==='以上'?'至少':'不超过')+v+'元')
 const amount=q.match(/(不超过|不少于|至少|超过|大于|高于|低于|少于|小于|等于|>=|<=|>|<)(\d+(?:\.\d{1,2})?)元?/)
 const limit=amount?Math.round(Number(amount[2])*100):0
 const test=v=>!amount||({'不超过':v<=limit,'<=':v<=limit,'不少于':v>=limit,'至少':v>=limit,'>=':v>=limit,'等于':v===limit}[amount[1]]??(/低于|少于|小于|</.test(amount[1])?v<limit:v>limit))
 q=q.replace(channel||'','').replace(amount?.[0]||'','').replace(/帮我|找出|看看|查一下|查询|所有|一共|总共|花了多少钱|花了多少|多少钱|多少|花费|支出|消费|收入|赚了|账单|记录|我|的/g,'')
 const key=q.replace(/^喝|^吃/,'').replace(/了$/,'')
 if(!key&&!period&&!amount&&!channel&&!/消费|收入|支出|账单|花了|赚了/.test(raw)){answer.textContent='请补充时间、标签或商品关键词';return}
 const tag=tags.findIndex(t=>key===t.toLowerCase()&&incoming.includes(tags.indexOf(t))===incomingQuery)
 const list=data.filter(a=>a.ym>=start&&a.ym<=end&&(!day||a.day===day)&&(a.v>0)===incomingQuery&&(!channel||a.ch===channel)&&test(Math.abs(a.v))&&(!key||(tag>=0?a.t===tag:[tags[a.t],a.desc,a.name].join(' ').toLowerCase().includes(key)))).sort((a,b)=>b.ym-a.ym||b.day-a.day||b.time.localeCompare(a.time))
 const label=n=>Math.floor(n/100)+'年'+n%100+'月'
 const range=label(start)+(day?day+'日':end!==start?' 至 '+label(end):'')
 answer.innerHTML=`<p class="muted">${esc([range,channel,key,amount?.[0]].filter(Boolean).join(' · '))}</p><h3>${list.length} 笔${incomingQuery?'收入':'支出'}　${cash(sum(list,incomingQuery))}</h3>`+(list.length?list.map(a=>'<small>'+dateString(a.ym,a.day)+'</small>'+item(a)).join(''):'<p>没有匹配记录，试试更短的商品名或标签。</p>')
}
async function showAnnual(){
 const year=y,pos=positive,type=pos?'收入':'支出'
 const list=data.filter(a=>Math.floor(a.ym/100)===year&&(a.v>0)===pos)
 if(!list.length)return toast('这一年还没有'+type+'记录')
 show('poster','年度手账','<div id="yearPrint">正在整理…</div>')
 const target=$('#yearPrint'),canvas=document.createElement('canvas')
 canvas.width=1080;canvas.height=1520
 const c=canvas.getContext('2d'),ink='#18392e',paper='#faf6eb',red='#d95b3c'
 c.fillStyle=paper;c.fillRect(0,0,1080,1520)
 function text(s,x,h,size,color=ink,max=920,bold=false){
  c.font=(bold?'bold ':'')+size+'px "KaiTi","Microsoft YaHei",sans-serif';c.fillStyle=color;c.fillText(s,x,h,max)
 }
 text('流记   /   '+year+' 年度手账',70,105,48,ink,870,true)
 c.strokeStyle=red;c.lineWidth=7;c.beginPath();c.moveTo(70,130);c.lineTo(526,124);c.stroke()
 text('全年'+type+'   ·   '+list.length+' 笔',70,235,40)
 text(cash(sum(list,pos)),70,355,110,ink,930,true)
 const values=Array.from({length:12},(_,i)=>sum(list.filter(a=>a.ym%100===i+1),pos))
 const max=Math.max(...values)
 text('单月最高   '+(values.indexOf(max)+1)+' 月   '+cash(max),70,443,38)
 values.forEach((v,i)=>{
  const h=Math.max(4,230*v/max)
  c.fillStyle=v===max?red:'#83ad94';c.fillRect(80+i*78,740-h,44,h)
  text(i+1,86+i*78,790,32)
 })
 text(type+'最多的分类',70,895,42,ink,860,true)
 tags.map((t,i)=>[t,sum(list.filter(a=>a.t===i),pos)]).filter(a=>a[1]).sort((a,b)=>b[1]-a[1]).slice(0,3).forEach(([t,v],i)=>{
  text('0'+(i+1)+'   '+t,70,975+i*78,39,ink,510)
  text(cash(v),650,975+i*78,40,ink,360)
 })
 const base=c.getImageData(0,0,1080,1520)
 const pics=[]
 if(!pos)try{
  const all=(await stickerStore()).filter(r=>r.day.startsWith(year+'-')).sort((a,b)=>b.created-a.created).slice(0,5)
  for(const r of all){const img=new Image();img.src=r.url;try{await img.decode();pics.push(img)}catch{}}
 }catch{}
 if(!target.isConnected)return
 target.innerHTML=(pics.length?'<label class="optionRow"><span>显示 '+year+' 年的贴纸</span><input id="withPics" type="checkbox" role="switch" checked></label>':'')+'<div id="pageImage"></div><button class="save" id="exportYear">保存图片</button>'
 function draw(){
  c.putImageData(base,0,0)
  if($('#withPics')?.checked)pics.forEach((img,i)=>{
   const scale=178/Math.max(img.width,img.height)
   c.save();c.translate(150+i*193,1280);c.rotate(i%2?.09:-.09);c.drawImage(img,-img.width*scale/2,-img.height*scale/2,img.width*scale,img.height*scale);c.restore()
  })
  text('有'+type+'记录的日子   '+new Set(list.map(a=>a.ym+'-'+a.day)).size+' 天',70,1450,36)
  text('FLOW  /  '+year,780,1450,32,red)
  $('#pageImage').replaceChildren(canvas)
 }
 draw()
 if(pics.length)$('#withPics').onchange=draw
 $('#exportYear').onclick=()=>{const link=document.createElement('a');link.download='流记-'+year+'-'+type+'.png';link.href=canvas.toDataURL();link.click()}
}
