from preview import root, page, bridge, coffee
from pathlib import Path
import shutil
stage=root/'output'/'flow23'
assets=stage/'assets'
assets.mkdir(parents=True,exist_ok=True)
for f in (root/'bundle/assets').iterdir():
 if f.suffix!='.html':shutil.copy2(f,assets/f.name)
shutil.copytree(root/'bundle/lib',stage/'lib',dirs_exist_ok=True)
ledger=page[:page.index('<script type="text/plain" id="coffee-page">')]+'</html>'
bridge=ledger[ledger.index('const storeKey='):ledger.index('\n',ledger.index("document.addEventListener('keydown',e=>",ledger.index('const storeKey=')))]
ledger=ledger.replace(bridge,"""window.previewExpenses=()=>JSON.stringify(data.filter(a=>a.v<0).reverse())
window.closeDiary=()=>switchPage(0)
let deviceTimer
function deviceSettings(){
 show('device','快捷记账',`<p>打开微信或支付宝的单笔账单，点「记一笔」。仅在点击后读取付款页，在本机识别。</p>
 <button class="line manage" onclick="Flow.action('access')">付款页识别 <small id="access"></small></button>
 <p id="accessHint" class="muted"></p>
 <button class="line manage" onclick="Flow.action('tile')">添加「记一笔」到控制中心</button>
 <button class="line manage" role="switch" id="standby" onclick="Flow.action(Flow.standby()?'standbyOff':'standbyOn')">快捷记账稳定模式 <small id="standbyState"></small></button>
 <p class="muted">开启后会显示常驻通知，点通知也能记账。可能增加耗电，系统仍可能停止服务。</p>
 <button class="line manage" onclick="Flow.action('background')">应用与后台设置 <small>打开</small></button>
 <p class="muted">小米 / 澎湃 OS：在应用信息中允许通知，将省电策略设为「无限制」。如有「后台自启动」，可在系统设置中搜索并允许流记。</p>`)
 clearTimeout(deviceTimer)
 function updateDevice(){
  if(mode!=='device'||!$('#standby'))return
  if(!document.hidden){
   refreshAccess()
   const state=$('#access').textContent, active=Flow.standby()
   $('#accessHint').textContent=state==='已连接'?'':state==='去开启'?'点击上方入口，在无障碍设置中开启流记。':state.includes('已开启')?'开关已打开，正在等待系统连接。若一直未连接，点上方进入无障碍设置，关闭再开启「流记 · 付款页识别」。':'暂时无法确认连接，请检查系统无障碍设置。'
   $('#standby').setAttribute('aria-checked',String(active))
   $('#standbyState').textContent=active?'已开启':'已关闭'
  }
  deviceTimer=setTimeout(updateDevice,900)
 }
 updateDevice()
}
function restoreLocal(){
 show('localCopy','恢复上次保存前的账本？','<p>恢复后会替换当前账单、标签、个人设置和回收站，贴纸保持不变。</p><button class="save" id="loadLocal">恢复上一个版本</button>')
 $('#loadLocal').onclick=()=>{
  try{const b=validate(JSON.parse(Flow.previous()));validateExtras(b);checkPlans(b)
   if(!Flow.save(JSON.stringify(b)))throw Error()
   location.reload()
  }catch{toast('暂无可用的本地副本')}
 }
}
window.nativeBack=()=>{
 if(document.getElementById('saveFailure'))return
 if($('#dupCheck')?.open)return $('#dupCheck').close()
 if(tab===3){
  const frame=$('#diary').contentWindow
  if(frame.document.querySelector('dialog[open]'))frame.closePop()
  else switchPage(0)
  return
 }
 back()
}
window.widgetEntry=(add=true)=>{closeSheet();switchPage(0);const dt=new Date();y=dt.getFullYear();m=dt.getMonth()+1;fold.clear();render();main.scrollTop=0;if(add)manual()}
""")
assert 'flow-preview-book' not in ledger
ledger=ledger.replace("frame.srcdoc=document.getElementById('coffee-page').textContent.replaceAll('__ENDSCRIPT__','</'+'script')","frame.src='https://coffee.invalid/'")
ledger=ledger.replace("if(Flow.first14()&&(data.length||pending.length))resetBook()","")
ledger=ledger.replace("效果预览','widget()", "添加到桌面','Flow.pin()").replace("网页版','tipsPage()", "流记 0.26','tipsPage()")
ledger=ledger.replace("模拟付款识别','体验推荐','demoPayment()", "快捷记账','权限与后台','deviceSettings()")
ledger=ledger.replace('网页预览含示例数据，保存在当前浏览器，与手机独立。清除浏览器数据前请先备份。','账本保存在本机，自动保留上一次修改前的账本副本。卸载或清除数据前请导出完整备份。')
ledger=ledger.replace('<button class="line manage" onclick="backup()">','<button class="line manage" onclick="restoreLocal()">恢复上次修改前的账本</button><button class="line manage" onclick="backup()">')
ledger=ledger.replace('location.reload()','Flow.action("reload")')
ledger=ledger.replace("link.href=canvas.toDataURL();link.click()","Flow.png(canvas.toDataURL())").replace("a.href=c.toDataURL();a.click()","Flow.png(c.toDataURL())")
ledger=ledger.replace("if(managing)return leaveTags();if(tab)return go(0)","if(managing)return leaveTags();if(tab)return switchPage(0)")
ledger=ledger.replace('function persist(){','function persist(clearCopy=false){').replace('Flow.save(JSON.stringify(snapshot()))','Flow.save(JSON.stringify({...snapshot(),clearCopy}))')
ledger=ledger.replace('  persist()\n  const cleared=Flow.clearLegacy()', '  persist(true)\n  const cleared=Flow.clearLegacy()')
assert 'persist(true)' in ledger
coffee=coffee[:coffee.rindex("$('#capture').onclick=")]+"""$('#capture').onclick=()=>{closePop();$('#cameraFile').click()}
$('#cameraFile').onchange=e=>{handle(e.target.files[0]);e.target.value=''}
"""+coffee[coffee.index("let targetBill=''"):]
coffee=coffee[:coffee.index(' const sampleBtn=')]+coffee[coffee.index(' body.append(sampleBtn)')+len(' body.append(sampleBtn)'):]
coffee=coffee.replace("function download(url,name){","function download(url,name){if(url.startsWith('data:image/png;base64,'))return Flow.png(url);")
for name,html in [('ledger',ledger),('coffee',coffee)]:
 (assets/(name+'.html')).write_text(html.replace('flow-preview-stickers-v1','coffee-or-tea-journal-v1'),'utf8')
