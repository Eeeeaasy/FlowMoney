const reportButton=document.createElement('button')
reportButton.id='report'
reportButton.innerHTML='<svg viewBox="0 0 24 24"><path d="M4 5h16v16l-4-2-4 2-4-2-4 2zM8 9h8M8 13h5"/></svg>月度分享卡'
$('#stats').after(reportButton)
reportButton.onclick=()=>monthly(monthKey())
function monthTotals(list){
 const linked=new Set(list.map(a=>a.bill).filter(Boolean))
 const bills=expenses.filter(a=>linked.has(a.uid))
 return {days:new Set(list.map(a=>a.day)).size,counts:Object.keys(brandData).map(t=>list.filter(a=>a.type===t).length),
  cost:bills.length?(-bills.reduce((s,a)=>s+a.v,0)/100).toFixed(2):null}
}
function monthly(key,example=false){
 refreshExpenses()
 const [year,m]=key.split('-').map(Number)
 const size=new Date(year,m,0).getDate()
 const list=example?[1,3,4,7,7,9,12,14,16,19,21,22,24,27].map((d,i)=>{
  const type=['咖啡','茶饮','咖啡','食物','咖啡'][i%5],row=brandData[type][i%4]
  return {day:key+'-'+pad(d),type,brand:true,url:brandIcon(row),name:row[0]}
 }):records.filter(a=>a.day.startsWith(key+'-'))
 const totals=monthTotals(list)
 const moveMonth=n=>monthly(fmt(new Date(year,m-1+n,1)).slice(0,7))
 modal('月度分享卡','<section id="shareBook"><div class="line"><button aria-label="上一月" id="past">‹</button><strong>'+year+' 年 '+m+' 月'+(example?' · 示例':'')+'</strong><button aria-label="下一月" id="future">›</button></div><div id="artSlot"></div></section>')
 $('#past').onclick=()=>moveMonth(-1);$('#future').onclick=()=>moveMonth(1)
 const slot=$('#artSlot')
 if(!list.length){
  slot.innerHTML='<p>这个月还没有贴纸</p><button class="bookAction">看看示例卡片</button>'
  slot.lastChild.onclick=()=>monthly(key,true)
  return
 }
 slot.innerHTML='<canvas width="1080" height="1404"></canvas>'+(example?'<button class="bookAction">返回我的记录</button>':(totals.cost?'<label class="optionRow"><span>显示关联支出 ¥'+totals.cost+'</span><input type="checkbox" role="switch"></label>':'')+'<button class="bookAction" disabled>保存图片</button>')
 const c=slot.firstChild,save=slot.lastChild,option=slot.querySelector('input')
 const redraw=async()=>{
  save.disabled=true
  try{
   await drawMonth(c,year,m,size,list,totals,option?.checked,example)
   save.disabled=false
  }catch(e){if(slot.isConnected)$('#err').textContent='生成失败，请重新打开分享卡。'}
 }
 if(option)option.onchange=redraw
 save.onclick=()=>example?monthly(key):download(c.toDataURL(),'流记-'+key)
 redraw()
}
async function drawMonth(c,year,m,size,list,totals,showCost,example){
 const g=c.getContext('2d'),ink='#27221e',red='#dd4934'
 g.setTransform(3,0,0,3,0,0)
 g.fillStyle='#fcf7ed';g.fillRect(0,0,360,468)
 g.fillStyle='#ab92753b'
 for(let x=6;x<360;x+=9)for(let y=6;y<468;y+=9)g.fillRect(x,y,.8,.8)
 function text(s,x,y,font,align='left',color=ink){
  g.font=font;g.fillStyle=color;g.textAlign=align;g.fillText(s,x,y)
 }
 function line(d,color=ink,w=1.4){
  g.strokeStyle=color;g.lineWidth=w;g.lineCap='round';g.lineJoin='round';g.stroke(new Path2D(d))
 }
 text(year+'  /  '+pad(m),22,32,'bold 15px monospace')
 text(example?'流记 · 示例':'流记',338,32,'bold 14px KaiTi,serif','right')
 g.save();g.translate(21,79);g.rotate(-.035)
 text('Coffee 还是 Tea',0,0,'italic bold 31px Georgia,KaiTi,serif')
 line('M6 8 Q80 4 212 9 M38 10 Q115 5 175 10',red,2)
 g.restore()
 g.save();g.translate(278,47);g.rotate(.14)
 line('M1 10 L40 9 L35 43 L8 42 Z M-2 10 L-1 4 L43 3 L44 9 Z M4 4 L6 0 L36 -1 L39 3 M15 20 L15 23 M27 20 L27 23 M18 28 Q21 32 24 28 M15 43 L12 50 L6 50 M29 43 L33 49 L39 48',ink,2)
 line('M-6 26 L-12 23 M-4 19 L-9 13 M47 18 L52 12',red,2)
 g.restore()
 const start=(new Date(year,m-1,1).getDay()+6)%7
 const h=215/Math.max(5,Math.ceil((start+size)/7))
 const xpos=i=>43+i*45.6
 ;[...'一二三四五六日'].forEach((s,i)=>text(s,xpos(i),127,'13px KaiTi,serif','center',i>4?red:ink))
 line('M21 136 Q90 134 178 136 T339 135')
 for(let d=1;d<=size;d++){
  const i=d-1+start,x=xpos(i%7),y=140+(Math.floor(i/7)+.5)*h
  const rows=list.filter(a=>+a.day.slice(-2)===d)
  if(!rows.length)text(d,x,y+4,'13px Georgia','center','#77695e')
  for(const [j,a] of rows.slice(0,2).entries()){
   const image=new Image();image.src=a.url
   try{await image.decode()}catch{throw Error('image')}
   const w=rows.length>1?21:a.brand?28:34,k=w/Math.max(image.width,image.height)
   g.save();g.translate(x+(rows.length>1?(j?10:-10):0),y)
   g.rotate((d%5-2)*.063)
   g.shadowColor='#52392840';g.shadowBlur=6;g.shadowOffsetY=3
   if(a.brand){g.fillStyle='white';g.beginPath();g.arc(0,0,w/2+1.5,0,7);g.fill();g.shadowColor='transparent'}
   g.drawImage(image,-image.width*k/2,-image.height*k/2,image.width*k,image.height*k)
   g.restore()
  }
  if(rows.length>2)text('+'+(rows.length-2),x+12,y+16,'bold 9px sans-serif','center',red)
 }
 line('M20 361 Q132 363 339 361')
 totals.counts.forEach((n,i)=>{
  const x=74+i*106
  text(n,x,393,'bold 24px Georgia','center')
  text(['咖啡','茶饮','食物'][i],x,411,'13px KaiTi,serif','center')
 })
 g.setLineDash([3,4]);line('M22 425 H338','#ae9782',1);g.setLineDash([])
 text('记录了 '+totals.days+' 天',22,449,'bold 14px KaiTi,serif')
 text(showCost?'关联支出 ¥'+totals.cost:'每一口都算数。',338,449,'bold 14px KaiTi,serif','right',red)
}
