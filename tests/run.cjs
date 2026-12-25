const {spawn}=require('child_process'),fs=require('fs'),{pathToFileURL}=require('url'),path=require('path')
fs.mkdirSync('output',{recursive:true})
const proc=spawn(process.env.CHROME_PATH||'C:/Program Files/Google/Chrome/Application/chrome.exe',['--headless=new',...(process.argv[2]==='native'?['--allow-file-access-from-files']:[]),'--use-fake-device-for-media-stream','--use-fake-ui-for-media-stream','--disable-gpu','--no-first-run','--disable-background-networking','--user-data-dir='+require('os').tmpdir()+'/flow-'+Date.now()+'-'+process.pid,'--remote-debugging-pipe','about:blank'],{stdio:['ignore','ignore','ignore','pipe','pipe']})
let buf='',counter=0,pending={},sessionId
proc.stdio[4].setEncoding('utf8');proc.stdio[4].on('data',chunk=>{buf+=chunk;let i;while((i=buf.indexOf('\0'))!==-1){
 const m=JSON.parse(buf.slice(0,i));buf=buf.slice(i+1)
 if(m.id)pending[m.id](m.result||m.error)
 if(m.method==='Runtime.exceptionThrown'){
  process.exitCode=1
  console.error(m.params.exceptionDetails.exception?.description||m.params.exceptionDetails.text)
 }
}})
function send(method,params={}){return new Promise(ok=>{pending[++counter]=ok;proc.stdio[3].write(JSON.stringify({method,params,id:counter,sessionId})+'\0')})}
async function run(expression){let r=await send('Runtime.evaluate',{expression,returnByValue:true,awaitPromise:true});if(r.exceptionDetails)throw Error(r.exceptionDetails.exception?.description);return r.result?.value}
async function snap(file){const r=await send('Page.captureScreenshot');fs.writeFileSync('output/'+file,Buffer.from(r.data,'base64'))}
;(async()=>{
 const {targetInfos}=await send('Target.getTargets')
 sessionId=(await send('Target.attachToTarget',{targetId:targetInfos.find(x=>x.type==='page').targetId,flatten:true})).sessionId
 await send('Runtime.enable');await send('Emulation.setDeviceMetricsOverride',{width:420,height:860,deviceScaleFactor:1,mobile:false})
 const test=process.argv[2]||'assist'
 if(!['assist','book','controls','extras','link','native','qa'].includes(test))throw Error('unknown suite')
 await send('Page.navigate',{url:pathToFileURL(path.resolve(test==='native'?'output/qa-ledger.html':'Flow-preview.html')).href})
 for(let i=0;i<60;i++){await new Promise(ok=>setTimeout(ok,150));if(await run('typeof Flow==="object" && document.readyState==="complete"'))break}
 await eval('(async()=>{'+fs.readFileSync('tests/'+test+'.js','utf8')+'})()')
})().catch(e=>{console.error(e);process.exitCode=1}).finally(()=>send('Browser.close'))
