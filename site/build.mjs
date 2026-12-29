import {copyFile, mkdir, mkdtemp, readFile, writeFile} from 'node:fs/promises'
import {tmpdir} from 'node:os'
import {join, resolve} from 'node:path'
import {execFileSync} from 'node:child_process'
import {render} from './render.mjs'
import {releases} from './release.mjs'

async function generate(){
  const out='public/Supergram', origin='https://maxim47dv.github.io/Supergram/'
  const verification=process.env.GOOGLE_SITE_VERIFICATION||''
  if(verification&&!/^[\w-]{12,128}$/.test(verification))throw Error('Invalid verification value')
  const r=await releases()
  delete process.env.GH_TOKEN
  console.log('Release',r.tag,r.bytes,r.hash,'APK downloads:',r.total)
  await mkdir(out,{recursive:true})
  const pages=[]
  for(const en of [false,true]){
    const lang=en?'en':'ru'
    for(const slug of ['','docs','privacy','updates']){
      const dir=(en?'en/':'')+(slug?slug+'/':'')
      await mkdir(out+'/'+dir,{recursive:true})
      const html=render(en,slug,r,verification)
      await writeFile(out+'/'+dir+'index.html',html)
      pages.push(origin+dir)
    }
    const label=en?'An unofficial Telegram client for Android':'Неофициальный клиент Telegram для Android'
    const mark=(await readFile('site/mark.svg')).toString('base64')
    const card=`<!doctype html><meta charset="utf-8"><style>body{margin:0;background:radial-gradient(at 80% 130%,#ab8afd,transparent 58%),linear-gradient(130deg,#fff,#b9dbff);font:38px Arial;color:#101a31;height:630px;display:grid;place-content:center;justify-items:center;gap:25px}b{font-size:122px;letter-spacing:-8px}</style><img width=142 height=142 src="data:image/svg+xml;base64,${mark}"><b>Supergram</b>${label}`
    const temp=await mkdtemp(join(tmpdir(),'sg-card-'))
    await writeFile(temp+'/page.html',card)
    execFileSync('google-chrome',['--headless','--disable-gpu','--disable-background-networking','--user-data-dir='+temp+'/chrome','--window-size=1200,630','--screenshot='+resolve(out+'/share-'+lang+'.png'),'file://'+temp+'/page.html'],{timeout:30000,stdio:'pipe'})
  }
  for(const filename of ['style.css','app.js','mark.svg','wave.svg'])await copyFile('site/'+filename,out+'/'+filename)
  await writeFile(out+'/404.html',render(false,'404',r))
  await writeFile(out+'/robots.txt','User-agent: *\nAllow: /\nSitemap: '+origin+'sitemap.xml\n')
  await writeFile(out+'/sitemap.xml','<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n'+pages.map(loc=>`<url><loc>${loc}</loc></url>`).join('\n')+'\n</urlset>\n')
}
await generate()
