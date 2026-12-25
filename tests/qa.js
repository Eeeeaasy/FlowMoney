const pause=n=>new Promise(ok=>setTimeout(ok,n))
const dims=async(width,height)=>{await send('Emulation.setDeviceMetricsOverride',{width,height,deviceScaleFactor:1,mobile:false});await pause(80)}
const inspect=String(function(){
 const found=new Set()
 for(const el of document.querySelectorAll('main,nav,header,.month,button,input,#sheet,dialog,.panel,.line,.row,.segment,.chips,.grid,form')){
  const r=el.getBoundingClientRect(),s=getComputedStyle(el)
  if(!r.width||s.visibility==='hidden'||!s.opacity||el.closest('[hidden]'))continue
  // The rotated outline of the selected calendar date extends past its own cell.
  // Still check the cell position, its parent grid and the page viewport.
  const ring=el.matches('#days .day.active')&&el.scrollWidth-el.clientWidth<=8
  if(r.right>innerWidth+2||r.left< -2||!ring&&el.scrollWidth>el.clientWidth+3&&s.overflowX!=='auto'&&!el.matches('input')){
   found.add([el.id||el.className||el.tagName,Math.round(r.right),el.scrollWidth,el.clientWidth].join('/'))
  }
 }
 return [...found].slice(0,7)
})
const inner=code=>run("$('#diary').contentWindow.eval("+JSON.stringify(code)+")")
for(const w of [320,360,412]){
 await dims(w,w===320?568:740)
 for(const [key,code] of Object.entries({bill:"switchPage(0)",date:'calendar()',edit:'closeSheet();manual()',picker:'togglePicker()',analysis:'switchPage(1)',year:'annual=true;render()',me:'annual=false;switchPage(2)',account:'editAccount()',plan:'planForm()',tags:'closeSheet();openTags()',newtag:'tagForm()',reset:'resetBook()'})){
  await run(code+';true');await pause(45)
  const faults=await run('('+inspect+')()')
  if(faults.length)throw Error(JSON.stringify([w,key,faults]))
  if(w===320&&['bill','picker','me','analysis'].includes(key))await snap('qa-'+key+'.png')
 }
 await run('switchPage(3);true');await pause(1000)
 for(const code of ["true","$('#addPhoto').click()","$('#when').click()"]){
  await inner(code);await pause(200)
  const faults=await inner('('+inspect+')()')
  if(faults.length)throw Error(JSON.stringify([w,code,faults]))
  if(w===320&&code==='true')await snap('qa-diary.png')
 }
 await inner("closePop();closePop()")
}
await run("switchPage(0);manual();$('#amount').focus()")
await dims(360,336)
await pause(300)
await snap('qa-keyboard.png')
if(!await run("$('#amount').getBoundingClientRect().bottom<=innerHeight"))throw Error('amount obscured')
console.log('done')
