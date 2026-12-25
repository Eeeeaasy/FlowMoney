from pathlib import Path
from base64 import b64encode
p=Path(__file__).parent
def embed(name,file):
 return '<script type="application/octet-stream" id="'+name+'">'+b64encode((p/file).read_bytes()).decode()+'</script>'
def js(file):return '<script>\n'+(p/file).read_text(encoding='utf-8-sig')+'\n</script>'
# Android uses the system camera and the document picker.
page=(p/'index.html').read_text('utf-8-sig')
page=page.replace('<header>','<header><button class="round" aria-label="返回" onclick="Diary.exit()">‹</button>').replace('也可以拖入照片，或直接 Ctrl + V 粘贴','').replace('照片在本机抠图，贴纸保存在当前浏览器中。','贴纸仅保存在本机，不包含在账本导出中。')
page=page.replace('</style>','main{width:100%;height:100dvh;border-radius:0}#samples,.brand svg{display:none}header h1{font-size:21px}</style>')
page+='<input hidden id="cameraFile" type="file" accept="image/*" capture="environment">'
app=(p/'app.js').read_text('utf-8-sig')
app=app[:app.index('const assets')] + app[app.index('const esc='):]
app=app[:app.index('const demoSet')]+'const all=()=>records\n'+app[app.index('function inform'):]
app=app.replace("demo=!records.length&&localStorage.getItem('ct-demo')!=='0'","demo=false").replace('demo=true','demo=false').replace('当前浏览器不支持本地保存。请用 Chrome 或 Edge 打开此文件。','本机存储不可用，请检查系统 WebView。')
app=app.replace('<button id="down">下载贴纸</button>','').replace(" $('#down').onclick=()=>download(r.url,r.name)",'')
app=app[:app.index("$('#samples').innerHTML")]+app[app.index("$('#upload').onclick"):]
app=app[:app.index("$('#capture').onclick")]+"""$('#capture').onclick=()=>$('#cameraFile').click()
$('#cameraFile').onchange=$('#file').onchange
init()
"""
# Android diary artwork and controls
style=(p/'diary.css').read_text('utf8')
page+=embed('diaryArt','paper.png')
app="document.querySelector('main').style.setProperty('--art','url('+URL.createObjectURL(new Blob([bytes('diaryArt')],{type:'image/png'}))+')')\n"+app
page=page.replace('</style> ', '</style>').replace('</style>','</style><style>'+style+'</style>')
page=page.replace('<section class="upload"><div class="actions">','<section class="upload"><button id="addPhoto" aria-label="记一笔"></button><div id="sources" hidden>')
app=app.replace(".join(''):n}",".join('')+'<em>'+n+'</em>':n}")
app=app[:app.index(" $('#stats').innerHTML")]+""" $('#stats').innerHTML=['咖啡','茶饮','食物'].map(t=>'<span>'+t+' '+num(t)+'</span>').join('')
 $('#today').hidden=day===today
"""+app[app.index(" $('#date').textContent"):]
app=app.replace("$('#upload').onclick=()=>$('#file').click()", """const sources=$('#sources')
function addPhoto(){
 modal('记一笔','')
 body.append(sources);sources.hidden=false
}
$('#addPhoto').onclick=addPhoto
$('#upload').onclick=()=>{closePop();$('#file').click()}""").replace("$('#cameraFile').click()","{closePop();$('#cameraFile').click()}").replace("$('#empty').onclick=()=>$('#file').click()","$('#empty').onclick=addPhoto").replace('function closePop(){',"""function closePop(){
 if(body.contains(sources)){sources.hidden=true;$('.upload').append(sources)}
""")
mobile=page+embed('wasm','simd.wasm')+embed('model','u2netp.onnx')+js('ort.js')+js('cut.js')+'<script>'+app+'</script>'
(p.parent/'bundle/assets/coffee.html').write_text(mobile,'utf8')
