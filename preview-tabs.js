const views=new Map()
function switchPage(next){
 if(next===tab){if(managing)leaveTags();return}
 closeSheet()
 views.set(tab,{y,m,d,fold,top:main.scrollTop,managing,manageIncome})
 const app=$('#app'),frame=$('#diary')
 if(frame)frame.hidden=next!==3
 app.classList.toggle('inDiary',next===3)
 $('#batchTools').hidden=true
 managing=false;batch=false;chosen.clear()
 tab=next
 if(next===3){
  if(!frame)mountDiary()
  else frame.contentWindow.resumeDiary?.()
  document.querySelectorAll('nav button').forEach((b,i)=>b.toggleAttribute('aria-current',i===2))
  return
 }
 const state=views.get(next)
 if(state){
  y=state.y;m=state.m;d=state.d;fold=state.fold
  managing=state.managing;manageIncome=state.manageIncome
 }else{fold=new Set()}
 render()
 main.scrollTop=state?.top||0
}
function mountDiary(){
 const frame=document.createElement('iframe')
 frame.id='diary';frame.title='Coffee 还是 Tea';frame.allow='camera'
 frame.srcdoc=document.getElementById('coffee-page').textContent.replaceAll('__ENDSCRIPT__','</'+'script')
 $('#app').append(frame)
}
