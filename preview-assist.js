function productKey(s){
 return String(s||'').normalize('NFKC').toLowerCase().replace(/[\s·•_—\-]/g,'')
}
function productBase(s){
 return productKey(s).replace(/\([^()]{1,24}(?:店|分店)\)/g,'')
 .replace(/(?:外卖|自取|大杯|中杯|小杯|少冰|去冰|半糖|无糖|加冰|热饮|冷饮|[0-9]+ml|[×x]\d+)+$/,'')
}
function tagGuess(product,side){
 const key=productKey(product),base=productBase(key)
 const generic=/^(支付|微信|支付宝|商户单号|转账|付款|消费|订单|扫码付款|收款|商品|购物|外卖|充值)$/
 if(base.length<2||generic.test(base)||!/[a-z\u4e00-\u9fff]/.test(base))return -1
 const votes=[new Map(),new Map(),new Map()]
 for(const a of data){
  if(Math.sign(a.v)!==side||incoming.includes(a.t)!==(side>0)||tags[a.t]==='未分类')continue
  const other=productKey(a.desc),short=productBase(other)
  let rank=key===other?0:base===short?1:2
  if(rank===2){
   let n=0
   while(n<base.length&&base[n]===short[n])n++
   if(n<4||n/Math.max(base.length,short.length)<.6||/\d/.test(base.slice(0,n)))continue
  }
  const map=votes[rank]
  map.set(a.t,(map.get(a.t)||0)+1)
 }
 for(const [rank,map] of votes.entries()){
  if(!map.size)continue
  const [[t,count]]=[...map].sort((a,b)=>b[1]-a[1])
  if(rank===2&&count<2)return -1
  return count*2>[...map.values()].reduce((a,b)=>a+b,0)?t:-1
 }
 return -1
}
function recommend(){
 selected=suggested=tagGuess($('#product').value,direction)
 chips()
}
function offerUndo(row,reviewed,previousIncome,cycle){
 const banner=$('#toast'),uid=row.uid
 clearTimeout(timer)
 banner.hidden=false
 banner.textContent='已记入 '+Math.floor(row.ym/100)+'年'+row.ym%100+'月'+row.day+'日'
 const undo=document.createElement('button')
 undo.textContent='撤销';undo.id='undoBill'
 banner.append(undo)
 undo.onclick=()=>{
  const i=data.findIndex(a=>a.uid===uid)
  if(i<0)return toast('账单已变更')
  data.splice(i,1)
  if(cycle)cycle.rule.next=cycle.next
  data.forEach((a,id)=>a.id=id)
  if(reviewed)pending.splice(reviewed.index,0,reviewed.entry)
  if(row.v>0&&!previousIncome)income=false
  persist();render();toast('已撤销记账')
 }
 timer=setTimeout(()=>{banner.hidden=true;undo.remove()},6500)
}
