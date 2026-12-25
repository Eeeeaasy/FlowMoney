import json
from pathlib import Path
root=Path(__file__).resolve().parent
page=(root/'bundle/assets/ledger.html').read_text('utf8')
coffee=(root/'bundle/assets/coffee.html').read_text('utf8')
src=(root/'coffee/app.js').read_text('utf8')
coffee=coffee[:coffee.rindex("$('#capture').onclick=")]+src[src.rindex("$('#capture').onclick="):]+'</script>'
coffee=coffee.replace('<main>','''<script>window.Diary={expenses:()=>parent.previewExpenses(),exit:()=>parent.closeDiary()}</script><main>''')
from base64 import b64encode
pic=b64encode((root/'coffee/s0.png').read_bytes()).decode()
coffee=coffee.replace('body.append(sources);sources.hidden=false', '''body.append(sources);sources.hidden=false
 const sampleBtn=document.createElement('button')
 sampleBtn.textContent='试用示例 · 冰拿铁'
 sampleBtn.style.cssText='width:100%;padding:16px 0 2px;color:#825335'
 sampleBtn.onclick=()=>{closePop();processImage(()=>image("data:image/png;base64,'''+pic+'''"))}
 body.append(sampleBtn)''')
page=page.replace("desc:'',t:tags.indexOf(a.tag)","desc:a.desc||'',t:tags.indexOf(a.tag)")
coffee=coffee.replace('<button class="round" aria-label="返回" onclick="Diary.exit()">‹</button>','')
coffee=coffee.replace('</style>','''
main header{justify-content:flex-end;clip-path:inset(0 0 0 14%)}
body main{padding-bottom:calc(106px + env(safe-area-inset-bottom))!important;scrollbar-width:none}
body main::-webkit-scrollbar{display:none}
#album{min-width:44px;min-height:44px}
#toast{bottom:112px}
@media(max-height:820px){#days .day{height:clamp(10cqw,6.6dvh,15cqw)}#record .entry img{height:9dvh}}
</style>''')
coffee=coffee.replace('window.onpagehide=stop',"""window.resumeDiary=async()=>{
 refreshExpenses()
 if(db)records=await request('getAll')
 render()
}
new MutationObserver(()=>{frameElement.classList.toggle('modalOpen',pop.open)}).observe(pop,{attributes:true,attributeFilter:['open']})
window.onpagehide=stop""")
coffee=coffee.replace('window.resumeDiary=async()=>{',"""let targetBill=''
function handleIntent(){
 const req=parent.takeDiaryIntent()
 targetBill=''
 if(!req)return
 select(req.day,req.id)
 const r=records.find(row=>row.id===req.id)
 if(r)detail(r)
 else if(!req.id){addPhoto(req.uid)}
}
window.resumeDiary=async()=>{""").replace('window.onpagehide=stop\ninit()', 'window.onpagehide=stop\ninit().then(handleIntent)').replace('render()\n}\nnew MutationObserver','render();handleIntent()\n}\nnew MutationObserver')
coffee=coffee.replace("showBills($('#when').value,old?.bill)", "showBills($('#when').value,old?old.bill:targetBill);targetBill=''")
coffee=coffee.replace("if(bill)$('#note').append(document.createElement('br'),billLine(bill))","""if(bill){
 const jump=document.createElement('button')
 jump.textContent='查看账单 · '+billLine(bill)+' ›'
 jump.style.cssText='display:block;margin:14px auto;padding:11px 15px;border-radius:15px;background:#f5efe6;overflow-wrap:anywhere'
 jump.onclick=()=>{closePop();parent.openExpense(bill.uid)}
 $('#note').append(jump)
}""")
coffee=coffee.replace('function addPhoto(){', "function addPhoto(uid){targetBill=typeof uid==='string'?uid:'';").replace('document.onpaste=e=>handle(e.clipboardData.files[0])',"document.onpaste=e=>{targetBill='';handle(e.clipboardData.files[0])}").replace('handle(e.dataTransfer.files[0])',"targetBill='';handle(e.dataTransfer.files[0])")
paper=(root/'preview-paper.css').read_text('utf8')
page=page.replace('</style>',paper+'</style>',1)
coffee=coffee.replace('</style>',paper+"""
body{background:#f7f5ee}
body.diaryPaper main{isolation:isolate}
main header,.week,.calendar>.line:after,#addPhoto{
 background-color:transparent;background-blend-mode:normal;
 filter:brightness(1.12) contrast(1.12);mix-blend-mode:multiply;
}
</style>""").replace('body.diaryPaper main','body main')
bridge="""
const storeKey='flow-preview-book-v1'
window.previewExpenses=()=>JSON.stringify(data.filter(a=>a.v<0).reverse())
window.closeDiary=()=>switchPage(0)
window.Flow={
 load:()=>localStorage.getItem(storeKey)||JSON.stringify({legacy:[
 ['冰拿铁',1260,0,0,'09:15'],['黄油可颂',900,0,0,'09:10'],['地铁出行',360,1,1,'18:03'],['牛肉面',1600,0,1,'12:30'],['洗衣液',2590,2,2,'19:12'],['专业书',4200,3,3,'15:42'],['朋友聚餐',7800,4,4,'19:55'],['冰拿铁',1450,0,5,'09:16'],['便利店',1320,2,7,'08:00'],['高铁票',12100,1,32,'12:50'],['帆布袋',3200,6,64,'16:15']
 ].map(([desc,v,t,off,time],i)=>{const dt=new Date();dt.setDate(dt.getDate()-off);return {tag:tags[t],ym:dt.getFullYear()*100+dt.getMonth()+1,day:dt.getDate(),desc,time,v:-v,ch:i%2?'微信':'支付宝'}})}),
 save:s=>{try{localStorage.setItem(storeKey,s);return true}catch{return false}},
 draft:()=>null,first14:()=>false,clearLegacy:()=>true,accessState:()=>'仅安卓',
 action:()=>toast('此操作仅在安卓端可用'),
 coffee:()=>switchPage(3),
 file:(s,x)=>{
  const a=document.createElement('a')
  a.href=URL.createObjectURL(new Blob([x?Uint8Array.from(atob(s),c=>c.charCodeAt(0)):s],{type:x?'application/octet-stream':'application/json'}))
  a.download='流记预览'+(x?'.xlsx':'-备份.json');a.click();setTimeout(()=>URL.revokeObjectURL(a.href),5000)
 }
}
document.addEventListener('keydown',e=>{if(e.key==='Escape'){if(tab===3)closeDiary();else if(mode||tab)back()}})
"""
page=page.replace('coffee-or-tea-journal-v1','flow-preview-stickers-v1')
coffee=coffee.replace('coffee-or-tea-journal-v1','flow-preview-stickers-v1')
page=page.replace('body,#app{height:100vh;height:100dvh;width:100%;border-radius:0}',"""#diary{position:absolute;inset:0;border:none;width:100%;height:100%;z-index:1;background:#f7f5ee}
#app.inDiary>header,#app.inDiary>.month,#app.inDiary>main{visibility:hidden}
#app.inDiary #diary.modalOpen{z-index:7}
@media(min-width:541px){#app{height:min(870px,94dvh);width:min(414px,95vw);border-radius:30px;box-shadow:0 16px 60px #25382a1a}}""")
page=page[:page.index(' <article class="panel"><h3>快捷记账')]+''' <article class="panel"><h3>网页预览</h3><p class="muted">首次打开含示例账单。修改保存在当前浏览器，与手机独立。</p><button class="line manage" onclick="draft={desc:'冰拿铁',name:'',v:1260,ch:'支付宝',time:'09:15',date:localDay(0),side:-1};startDraft()">模拟付款识别<small>体验分类推荐</small>${icon('next')}</button></article>
'''+page[page.index(' <article class="panel"><h3>数据管理'):]
page=page.replace('流记 0.22','流记 · 网页预览').replace('<script>','<script>'+bridge+'\n',1)
page=page[:page.index(' <article class="panel"><div class="line"><h3>我的标签')]+""" <article class="panel"><button class="line manage" onclick="openTags()">标签管理<small>${tags.length} 个标签</small>${icon('next')}</button></article>
"""+page[page.index(' <article class="panel"><h3>网页预览'):]
page=page.replace('function go(n){','function go(n){managing=false;batch=false;chosen.clear();').replace("if(tab===2)return profile()", """$('#batchTools').hidden=true
 if(managing){$('h1').textContent='标签管理';return tagPage()}
 if(tab===2)return profile()""").replace('if(tab)return go(0)','if(managing)return leaveTags();if(tab)return go(0)')
page=page.replace('try{boot()}',(root/'preview-tags.js').read_text('utf8')+'\ntry{boot()}').replace('<nav>','<div id="batchTools" hidden></div><nav>')
page=page.replace('</style>',"""#batchTools:not([hidden]){position:absolute;bottom:18px;left:5%;width:90%;display:flex;z-index:2;gap:10px;background:white;border-radius:28px;padding:6px;box-shadow:0 5px 22px #0001}
#batchTools:not([hidden])~nav,#app:has(#sheet:not([hidden])) #batchTools{display:none}
#batchTools button{flex:1;border-radius:22px;background:#edf5f1;color:var(--green);height:44px}
#batchTools button:last-child,.removeTag{background:#fff1ef;color:#b34030}
.removeTag{width:100%;margin-top:12px;border-radius:15px;height:44px}
.tagInfo{height:53px}.tagList .line:first-child{justify-content:space-between}
.tick{width:21px;height:21px;border-radius:50%;border:1px solid #ced7d1;text-align:center;line-height:19px}
.tick.checked{background:var(--green);color:white}
#confirmTags:disabled,#batchTools button:disabled{opacity:.4}
</style>""",1)
page=page.replace('function analysis(){','function baseAnalysis(){').replace('try{boot()}',(root/'preview-analysis.js').read_text('utf8')+'\ntry{boot()}')
page=page.replace('</style>',(root/'preview-analysis.css').read_text('utf8')+'</style>',1)
page=page.replace('function render(){','function render(){renderPage();drawTitle()}\nfunction renderPage(){')
page=page.replace('function save(){','function save(force=false){').replace(' if(direction>0)income=true',' if(fresh&&!force&&duplicatePrompt(year,month,day,direction*Math.round(+v*100)))return\n if(direction>0)income=true')
page=page.replace("if(e.key==='Escape')","if(e.key==='Escape'&&!document.querySelector('dialog[open]'))")
page=page.replace('try{boot()}',(root/'preview-polish.js').read_text('utf8')+'\ntry{boot()}')
page=page.replace('</style>',(root/'preview-style.css').read_text('utf8')+'</style>',1)
page=page.replace('try{boot()}',(root/'preview-tabs.js').read_text('utf8')+'\ntry{boot()}')
a,b=page.index('<nav>'),page.index('</nav>')
page=page[:a]+page[a:b].replace('go(','switchPage(').replace('Flow.coffee()','switchPage(3)')+page[b:]
page=page[:page.index('function profile(){')]+page[page.index('function download(bytes'):]
page=page.replace('try{boot()}',(root/'preview-profile.js').read_text('utf8')+'\ntry{boot();purge()}')
page=page.replace('</style>',(root/'preview-profile.css').read_text('utf8')+'</style>',1)
page=page.replace('<div class="tools">','<div id="pickHeader" hidden></div><div class="tools"><button id="pickBills" onclick="selectBills(true)">多选</button>')
page=page.replace('renderPage();drawTitle()','renderPage();drawTitle();batchUI()')
page=page.replace('class="row" onclick="edit(', """class="row" data-bill="'+a.id+'" onclick="edit(""")
a=page.index("  $('#delete').onclick=")
page=page[:a]+"  $('#delete').onclick=()=>discard([id])"+page[page.index('\n',a):]
page=page.replace('function move(step){','function move(step){marked.clear();').replace('function calendar(){','function calendar(){if(picking)return toast("请先退出多选")')
page=page.replace('function switchPage(next){','function switchPage(next){if(picking)selectBills(false);').replace('function go(n){','function go(n){picking=false;marked.clear();')
page=page.replace('if(mode)return closeSheet()', 'if(mode)return closeSheet();if(picking)return selectBills(false)')
page=page.replace("format:'flow-local-1',income","format:'flow-local-1',account,trash,income")
page=page.replace("if(!b)throw Error('load')","if(!b)throw Error('load');account=safeAccount(b.account);trash=b.trash||[]")
page=page.replace('  checkStickers(b)','  checkStickers(b);validateExtras(b)').replace('将替换当前账本中的全部账单、标签和设置。','将替换当前账单、标签、回收站和设置。').replace('data.length=0;for(const a of b.data)','account=b.account;trash=b.trash;data.length=0;for(const a of b.data)')
page=page.replace('[...data,...pending]', '[...data,...pending,...trash]').replace('data.length=0;pending=[]','trash=[];data.length=0;pending=[]').replace('清空本机数据？','清空账单和回收站？').replace('包括隐藏的收入和旧版记录','包括隐藏的收入和回收站，保留个人资料和贴纸')
page=page.replace('try{boot();purge()}',(root/'preview-links.js').read_text('utf8')+'\ntry{boot();purge()}').replace("  $('#delete').onclick=()=>discard([id])","  linkSection(a);$('#delete').onclick=()=>discard([id])")
page=page[:page.index('function recommend(){')]+(root/'preview-assist.js').read_text('utf-8-sig')+'\n'+page[page.index('function chooseSide(v){'):]
page=page.replace("$('#product').onchange=", "$('#product').oninput=")
page=page.replace('function chooseSide(v){','function chooseSide(v){if(direction===v&&selected>=0&&suggested<0&&$("#side").children.length)return')
page=page.replace(' if(direction>0)income=true',' const previousIncome=income,reviewed=waitingIndex>=0?{entry:pending[waitingIndex],index:waitingIndex}:null\n if(direction>0)income=true')
page=page.replace("toast('已记入 '+year+'年'+month+'月'+day+'日')","if(fresh)offerUndo(editing,reviewed,previousIncome);else toast('日期已更新')")
page=page.replace("function show(type,title,html){","function show(type,title,html){if($('#undoBill')){$('#toast').hidden=true;$('#undoBill').remove()}\n")
page=page.replace('try{boot();purge()}',(root/'preview-extras.js').read_text('utf-8-sig')+'\ntry{boot();purge()}')
page=page.replace('</style>',(root/'preview-extras.css').read_text('utf-8-sig')+'</style>',1)
page=page.replace("format:'flow-local-1',account,trash,income","format:'flow-local-1',account,trash,plans,income")
page=page.replace('account=safeAccount(b.account);trash=b.trash||[]','account=safeAccount(b.account);trash=b.trash||[];plans=checkPlans(b)')
page=page.replace('checkStickers(b);validateExtras(b)','checkStickers(b);validateExtras(b);checkPlans(b)').replace('trash=[];data.length=0;pending=[]','plans=[];trash=[];data.length=0;pending=[]')
page=page.replace('[...data,...pending,...trash]','[...data,...pending,...trash,...plans]')
page=page.replace('account=b.account;trash=b.trash;','account=b.account;trash=b.trash;plans=checkPlans(b);')
page=page.replace('将替换当前账单、标签、回收站和设置。','将替换当前账单、周期规则、标签、回收站和设置。').replace('包括隐藏的收入和回收站，保留','包括隐藏的收入、回收站和 ${plans.length} 条周期规则，保留')
page=page.replace(' if(pending.length)main.insertAdjacentHTML',' dueList()\n if(pending.length)main.insertAdjacentHTML')
page=page.replace(' const previousIncome=income,',''' const rule=$('#skipPlan')?.cycleRule
 const cycle=rule?{rule,next:rule.next}:null
 if(rule)advance(rule)
 const previousIncome=income,''').replace('offerUndo(editing,reviewed,previousIncome)','offerUndo(editing,reviewed,previousIncome,cycle)')
brands=(root/'preview-brands.js').read_text('utf-8-sig').replace('SPRITE64',b64encode((root/'coffee/brands.png').read_bytes()).decode())
brands+='\n'+(root/'preview-book.js').read_text('utf-8-sig')
coffee=coffee.replace('window.onpagehide=stop',brands+'\nwindow.onpagehide=stop')
coffee=coffee.replace('</style>',(root/'preview-book.css').read_text('utf-8-sig')+'</style>',1)
coffee=coffee.replace('</style>',(root/'preview-brands.css').read_text('utf-8-sig')+'</style>',1)
coffee=coffee.replace('.onclick=addPhoto','.onclick=()=>brandPicker()').replace('添加当天第一张照片','添加当天第一条记录').replace('先选一张照片吧','先选个品牌或拍张照吧')
coffee=coffee.replace('else if(!req.id){addPhoto(req.uid)}','else if(!req.id){brandPicker(null,req.uid)}')
coffee=coffee.replace('  save.disabled=true',"""  if($('#brandList')){r.brand=true;r.name=$('#brandList').dataset.name}
  save.disabled=true""")
coffee=coffee.replace("$('#change').onclick=()=>{modal","$('#change').onclick=()=>{if(r.brand)return brandPicker(r);modal")
coffee=coffee.replace('<img src="${a.url}"',"""<img class="${a.brand?'brandLogo':''}" src="${a.url}" """)
coffee=coffee.replace("function detail(r){","function detail(r){pop.classList.toggle('brandDetail',!!r.brand)")
page=page.replace('id,day,type,name,note,url,created,bill})','id,day,type,name,note,url,created,bill,brand})').replace('return {id,day,type,name,note,url,created,bill:', 'return {id,day,type,name,note,url,created,brand:brand===true,bill:')
controls='<style>'+(root/'preview-controls.css').read_text('utf-8-sig')+'</style><script>'+(root/'preview-focus.js').read_text('utf-8-sig')+'</script>'
page=page.replace("$('#product').placeholder='未读到商品说明，可留空'","$('#product').placeholder=ch==='手动'?'例如：午餐、地铁（选填）':'未读到商品说明，可留空'")
page=page.replace('<label class="line" style="padding:14px 0"><span>同时重置','<label class="line optionRow" style="padding:14px 0"><span>同时重置')
page=page.replace('checked style="width:20px;height:20px;margin:0;accent-color:var(--green)"','checked role="switch"')
page=page.replace('input{width:100%;background:var(--bg);','input:where(:not([type=checkbox],[type=radio])){width:100%;background:var(--bg);')
page=page.replace('style="background:#ad4437"','').replace('style="color:#ac423a"','').replace('color:#a53b32;margin-top','margin-top')
page=page.replace('</style>', '</style>'+controls,1)
coffee=coffee.replace('<main>',controls+'<main>',1)
page=page.replace('</html>','<script type="text/plain" id="coffee-page">'+coffee.replace('</script','__ENDSCRIPT__')+'</script></html>')
(root/'Flow-preview.html').write_text(page,'utf8')
