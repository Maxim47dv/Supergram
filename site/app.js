'use strict'
;(function interactive(){
  const $=s=>document.querySelector(s)
  const en=document.documentElement.lang==='en'
  const theme=$('#theme'),menu=$('#menu'),nav=$('#nav')
  const change=dark=>{
    document.documentElement.dataset.theme=dark?'dark':'light'
    theme.setAttribute('aria-pressed',String(dark))
  }
  let dark=matchMedia('(prefers-color-scheme: dark)').matches
  try{
    const pref=localStorage.getItem('supergram.theme')
    if(pref) dark=pref==='dark'
  }catch{}
  change(dark)
  theme.hidden=menu.hidden=false
  theme.addEventListener('click',()=>{
    change(document.documentElement.dataset.theme!=='dark')
    try{localStorage.setItem('supergram.theme',document.documentElement.dataset.theme)}catch{}
  })
  const toggle=open=>{
    nav.classList.toggle('open',open)
    menu.setAttribute('aria-expanded',String(open))
  }
  menu.addEventListener('click',()=>toggle(!nav.classList.contains('open')))
  document.addEventListener('keydown',e=>{
    if(e.key==='Escape'&&nav.classList.contains('open')){toggle(false);menu.focus()}
  })
  document.addEventListener('click',e=>{if(!menu.contains(e.target))toggle(false)})
  const input=$('#apk')
  if(!input||!globalThis.crypto?.subtle)return
  $('#checker').hidden=false
  const tell=(ru,eng)=>$('output').textContent=en?eng:ru
  input.onchange=async()=>{
    const file=input.files[0]
    if(!file)return
    input.disabled=true
    try{
      tell('Проверяем…','Checking…')
      if(file.size===Number(input.dataset.size)){
        const digest=await crypto.subtle.digest('SHA-256',await file.arrayBuffer())
        const hex=Array.from(new Uint8Array(digest),n=>n.toString(16).padStart(2,'0')).join('')
        if(hex===$('#digest').textContent)return tell('SHA-256 совпадает.','SHA-256 matches.')
      }
      tell('Файл не совпадает. Не устанавливайте его.','File mismatch. Do not install.')
    }catch{tell('Не удалось прочитать файл.','Could not read the file.')}
    finally{input.value='';input.disabled=false}
  }
})()
