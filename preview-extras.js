let plans=[]
function checkPlans(b){
 const a=b.plans??[]
 if(!Array.isArray(a)||a.some(r=>!r||typeof r.desc!=='string'||!r.desc.trim()||r.desc.length>40||![r.v,r.t,r.day,r.next].every(Number.isInteger)||r.v<=0||r.v>99999999999||!b.tags[r.t]||b.incoming.includes(r.t)||r.day<1||r.day>31||r.next<190001||r.next>999912||r.next%100<1||r.next%100>12||typeof r.paused!=='boolean'))throw Error('周期账单格式不正确')
 return a
}
const nowMonth=()=>Number(localDay(0).slice(0,7).replace('-',''))
const planDate=r=>dateString(r.next,Math.min(r.day,new Date(Math.floor(r.next/100),r.next%100,0).getDate()))
const duePlan=r=>!r.paused&&planDate(r)<=localDay(0)
function dueList(){
 const due=plans.filter(duePlan)
 if(!due.length)return
 main.insertAdjacentHTML('afterbegin','<article class="panel"><div class="line"><h3>周期账单 · 待确认</h3><button class="add" onclick="planList()">管理</button></div>'+due.map(r=>'<button class="line manage" onclick="confirmPlan('+plans.indexOf(r)+')"><span>'+esc(r.desc)+'<small>'+planDate(r)+'</small></span><b>'+cash(r.v)+'</b>'+icon('next')+'</button>').join('')+'</article>')
}
function planList(){
 show('plans','周期账单','<p class="muted">每月到期后，打开账单即可确认。未确认的金额不计入支出。</p>'+plans.map((r,i)=>'<button class="line manage" onclick="planForm('+i+')"><span>'+esc(r.desc)+'<small>'+(r.paused?'已暂停':(duePlan(r)?'待确认 · ':'下次 · ')+planDate(r))+'</small></span><b>'+cash(r.v)+'</b>'+icon('next')+'</button>').join('')+'<button class="save" onclick="planForm()">＋ 新增周期支出</button>')
}
function planForm(i=-1){
 const r=plans[i],day=r?.day||new Date().getDate()
 show('plans',r?'编辑周期支出':'新增周期支出','<label class="field">名称<input maxlength="40" id="planName" placeholder="房租、话费、会员订阅"></label><label class="field">每月金额（元）<input id="planAmount" inputmode="decimal" placeholder="0.00"></label><label class="field">每月几号<input id="planDay" inputmode="numeric" maxlength="2" value="'+day+'"></label><p id="nextHint" class="muted"></p><div class="chips" id="planTags">'+tags.map((t,j)=>incoming.includes(j)?'':'<button data-tag="'+j+'">'+mark(j)+esc(t)+'</button>').join('')+'</div><button class="save" id="savePlan">保存</button>'+(r?'<div class="planActions"><button id="pausePlan">'+(r.paused?'恢复':'暂停')+'</button><button id="deletePlan">删除</button></div>':''))
 let t=r?.t??-1
 $('#planName').value=r?.desc||''
 $('#planAmount').value=r?(r.v/100).toFixed(2):''
 const dateInfo=()=>{
  const day=Number($('#planDay').value)
  if(!Number.isInteger(day)||day<1||day>31)return null
  const item={day,next:r?.next||nowMonth()}
  if(!r&&planDate(item)<localDay(0))item.next=offsetMonth(Math.floor(item.next/100),item.next%100,1)
  return item
 }
 const hint=()=>$('#nextHint').textContent=dateInfo()?'下次 '+planDate(dateInfo())+' · 短月按月末处理':'请输入 1 至 31'
 $('#planDay').oninput=hint;hint()
 for(const b of document.querySelectorAll('#planTags button')){
  b.classList.toggle('active',+b.dataset.tag===t)
  b.onclick=()=>{$('#planTags .active')?.classList.remove('active');t=+b.dataset.tag;b.classList.add('active')}
 }
 function finish(){persist();render();planList()}
 $('#savePlan').onclick=()=>{
  const desc=$('#planName').value.trim(),amount=$('#planAmount').value.trim()
  if(!desc||!/^\d{1,9}(\.\d{1,2})?$/.test(amount)||+amount<=0||!dateInfo()||t<0)return toast('请核对名称、金额、日期和标签')
  plans[r?i:plans.length]={...dateInfo(),desc,v:Math.round(+amount*100),t,paused:r?.paused||false}
  finish()
 }
 if(!r)return
 $('#pausePlan').onclick=()=>{
  if(r.paused){r.next=nowMonth()>r.next?nowMonth():r.next;if(planDate(r)<localDay(0))advance(r)}
  r.paused=!r.paused;finish()
 }
 $('#deletePlan').onclick=()=>{show('plans','删除周期支出？','<p>已入账的记录会保留。</p><button class="save" id="delPlan">确认删除</button>')
 $('#delPlan').onclick=()=>{plans.splice(i,1);finish()} }
}
function advance(r){r.next=offsetMonth(Math.floor(r.next/100),r.next%100,1)}
function confirmPlan(i){
 const r=plans[i]
 if(!r||!duePlan(r))return
 draft={desc:r.desc,name:'',v:r.v,ch:'手动',time:localTime(new Date()),date:planDate(r),side:-1}
 startDraft()
 selected=r.t;suggested=-1;chips()
 sheet.querySelector('h2').textContent='确认周期支出'

 sheet.insertAdjacentHTML('beforeend','<button class="skipPlan" id="skipPlan">跳过本期</button>')
 $('#skipPlan').cycleRule=r
 $('#skipPlan').onclick=()=>{advance(r);persist();go(0);toast('已跳过本期')}
}
function widget(){
 const list=data.filter(a=>a.ym===nowMonth()&&a.v<0)
 const today=list.filter(a=>a.day===new Date().getDate())
 show('widget','桌面小组件','<div class="desk"><div class="widgetCard"><div class="line"><b>流记</b><small>'+new Date().toLocaleDateString('zh-CN')+'</small></div><button id="widgetLedger">今日支出<strong>'+cash(sum(today,false))+'</strong>本月支出　'+cash(sum(list,false))+'</button><button id="widgetAdd" aria-label="记一笔">＋</button></div></div><p class="muted">桌面效果预览 · 点金额查看账单，点 ＋ 记一笔。</p>')
 $('#widgetAdd').onclick=manual
 $('#widgetLedger').onclick=()=>{const dt=new Date();y=dt.getFullYear();m=dt.getMonth()+1;d=dt.getDate();fold.clear();go(0)}
}
function receipt(){
 const rows=data.filter(a=>a.ym===monthId(y,m)&&a.v<0),total=sum(rows,false)
 const lines=tags.map((tag,t)=>{
  const entries=rows.filter(a=>a.t===t)
  return [tag,entries.length,sum(entries,false)]
 }).filter(a=>a[1]).sort((a,b)=>b[2]-a[2])
 show('receipt','月度支出小票','<canvas id="slip" width="1080" height="'+(3*(340+lines.length*32))+'"></canvas><button class="save" id="saveSlip">保存小票图片</button>')
 const c=$('#slip'),g=c.getContext('2d'),h=c.height/3
 g.scale(3,3)
 g.fillStyle='#fffdf6';g.beginPath()
 for(let i=0;i<=60;i++)g.lineTo(i*6,i%2*5)
 for(let i=60;i>=0;i--)g.lineTo(i*6,h-i%2*5)
 g.fill()
 function print(s,x,pos,font='14px sans-serif',align='left',color='#292721',max=308){
  g.font=font;g.textAlign=align;g.fillStyle=color;g.fillText(s,x,pos,max)
 }
 function cut(pos){g.setLineDash([4,4]);g.strokeStyle='#b5ac98';g.beginPath();g.moveTo(24,pos);g.lineTo(336,pos);g.stroke()}
 print('流 记',180,49,'bold 26px KaiTi,serif','center')
 print(y+' 年 '+m+' 月  /  支出小票',180,77,'14px sans-serif','center')
 cut(96)
 print('分类',24,121);print('笔数',201,121,'14px sans-serif','center');print('金额',336,121,'14px sans-serif','right')
 let pos=153
 for(const [tag,count,value] of lines){
  print(tag,24,pos,'15px sans-serif','left','#292721',145)
  print(count,201,pos,'14px monospace','center')
  print(cash(value),336,pos,'bold 14px monospace','right','#292721',110)
  pos+=32
 }
 cut(pos-10);print('共 '+rows.length+' 笔',24,pos+26)
 print(cash(total),336,pos+28,'bold 25px monospace','right','#25231d',212)
 const days=new Set(rows.map(a=>a.day)).size
 print('有支出 '+days+' 天',24,pos+57)
 print('笔均 '+cash(rows.length?total/rows.length:0),336,pos+57,'14px sans-serif','right')
 cut(pos+78)
 let x=64
 for(let i=0;x<295;i++){const w=1+(i*13%7)%4;g.fillRect(x,pos+100,w,31);x+=w+1+(i%3)}
 print('FLOW  /  '+y+'·'+String(m).padStart(2,'0'),180,pos+152,'12px monospace','center')
 $('#saveSlip').onclick=()=>{const a=document.createElement('a');a.download='流记-'+y+'-'+m+'月支出.png';a.href=c.toDataURL();a.click()}
}
