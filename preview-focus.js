function keepFieldVisible(){
 const field=document.activeElement
 if(!field?.matches('input:not([type=checkbox],[type=radio]),textarea'))return
 const panel=field.closest('#sheet,dialog')
 if(!panel)return
 const box=field.getBoundingClientRect(),bounds=panel.getBoundingClientRect()
 const visible=window.visualViewport
 const top=Math.max(bounds.top,visible?.offsetTop||0)+12
 const bottom=Math.min(bounds.bottom,(visible?.offsetTop||0)+(visible?.height||innerHeight))-12
 if(box.top<top||box.bottom>bottom)panel.scrollTop+=(box.bottom+box.top-top-bottom)/2
}
for(const target of new Set([window,window.visualViewport]))target?.addEventListener('resize',()=>requestAnimationFrame(keepFieldVisible))
document.addEventListener('focusin',()=>requestAnimationFrame(keepFieldVisible))
