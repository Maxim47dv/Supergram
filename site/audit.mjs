import {readFile,readdir,lstat} from 'node:fs/promises'
import {join} from 'node:path'
import assert from 'node:assert/strict'
async function audit(){
  const root='public/Supergram', origin='https://maxim47dv.github.io'
  const pages=new Map(),assets=new Set(),outgoing=new Set(),local=new Set(),meta=new Set()
  const map=await readFile(root+'/sitemap.xml','utf8')
  for(const name of await readdir(root,{recursive:true})){
    const file=join(root,name)
    const stat=await lstat(file)
    assert(!stat.isSymbolicLink())
    if(stat.isDirectory())continue
    assert(/^(?:en\/)?(?:(?:docs|privacy|updates)\/)?index\.html$|^(?:404\.html|app\.js|style\.css|(?:wave|mark)\.svg|share-(?:en|ru)\.png|robots\.txt|sitemap\.xml)$/.test(name),name)
    assert(stat.size<350000,name)
    assets.add('/Supergram/'+name)
    if(name.endsWith('.png'))continue
    const content=await readFile(file,'utf8')
    assert(!/(?:github_pat_|gh[pousr]_|AKIA)[a-zA-Z0-9_]{16,}|-----BEGIN [\w ]*PRIVATE KEY|<iframe|\son(?:error|load|click)\s*=|javascript:|unsafe-inline|unsafe-eval/i.test(content),name)
    if(!name.endsWith('.html'))continue
    const path='/Supergram/'+name.replace('index.html','')
    pages.set(path,content)
    assert.equal(content.match(/<h1>/g)?.length,1)
    assert(content.includes("default-src 'none'")&&content.includes("connect-src 'none'"))
    assert(!content.includes('undefined'))
    for(const [,url] of content.matchAll(/(?:href|src)="([^"]+)"/g)){
      const parsed=new URL(url,origin+path)
      assert.equal(parsed.protocol,'https:')
      if(parsed.origin===origin)local.add(parsed.href)
      else {
        assert(['github.com','docs.github.com','telegram.org'].includes(parsed.hostname),url)
        outgoing.add(url)
      }
    }
    if(name==='404.html'){assert(content.includes('noindex'));continue}
    assert(content.includes(`rel="canonical" href="${origin+path}"`))
    assert(map.includes(`<loc>${origin+path}</loc>`))
    assert.equal(content.match(/rel="alternate"/g)?.length,3)
    const ld=JSON.parse(content.match(/application\/ld\+json">(.+?)<\/script>/)[1])
    assert.equal(ld.url,origin+path)
    if(path==='/Supergram/'||path==='/Supergram/en/'){
      assert.equal(ld['@type'],'SoftwareApplication')
      assert(ld.downloadUrl.endsWith('-arm64.apk'))
      assert.equal(content.split(`href="${ld.downloadUrl}"`).length,3)
    }
    for(const value of [content.match(/<title>(.+?)<\/title>/)[1],ld.description]){
      assert(!meta.has(value),value)
      meta.add(value)
    }
  }
  assert.equal(pages.size,9)
  assert.equal(map.match(/<loc>/g).length,8)
  for(const href of local){
    const u=new URL(href)
    assert(assets.has(u.pathname)||pages.has(u.pathname),href)
    if(u.hash)assert(pages.get(u.pathname).includes(`id="${u.hash.slice(1)}"`),href)
  }
  console.log('Verified',pages.size,'HTML pages,',local.size,'local links, 8 unique canonical URLs and JSON-LD')
  for(const href of outgoing){
    const apk=href.endsWith('.apk')
    const status=await fetch(href,{method:'HEAD',redirect:'manual',signal:AbortSignal.timeout(10000)}).then(res=>res.status).catch(()=>0)
    console.log('HEAD',status,href)
    if(apk)assert([200,302,307].includes(status),'APK release URL not accessible')
    if(status===404||status===410)throw Error('Missing link '+href)
    if(status===0||status>=400)console.warn('::warning::Review HEAD status for '+href)
  }
}
await audit()
