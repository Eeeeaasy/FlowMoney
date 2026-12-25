from zipfile import ZipFile
from pathlib import Path
with ZipFile('output/FlowMoney-debug.apk') as z:
 assert not z.testzip()
 for name in ('ledger','coffee'):
  html=z.read('assets/'+name+'.html').decode()
  assert 'flow-preview-' not in html and 'flow-preview-book' not in html
  if name=='ledger':
   html=html.replace('https://coffee.invalid/','qa-coffee.html')
   html=html.replace('<script>',"""<script>
window.Flow={timings:()=>window.recent||'',clearTimings:()=>window.recent='',amountVisible:()=>window.painted=true,load:()=>localStorage.qa||'{"legacy":[]}',save:s=>{localStorage.qa=s;return true},draft:()=>location.hash?JSON.stringify({v:520,side:-1,ch:'微信',time:'10:52',date:'2026-12-16',desc:'测试商品',name:''}):null,action:x=>window.outcome=x,accessState:()=>'已连接',png:s=>window.pngData=s}
</script><script>""",1)
  Path('output/qa-'+name+'.html').write_text(html,'utf8')
