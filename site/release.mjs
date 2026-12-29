export async function releases() {
  const api='https://api.github.com/repos/Maxim47dv/Supergram/releases'
  async function get(suffix){
    const res=await fetch(api+suffix,{redirect:'error',signal:AbortSignal.timeout(20000),headers:{...(process.env.GH_TOKEN?{Authorization:`Bearer ${process.env.GH_TOKEN}`}:{ }),Accept:'application/vnd.github+json'}})
    if(!res.ok) throw Error(`GitHub Releases ${res.status}`)
    return res.json()
  }
  const latest=await get('/latest')
  const history=[]
  for(let i=1;i<=30;i++){
    const batch=await get(`?per_page=100&page=${i}`)
    history.push(...batch.filter(r=>!r.draft&&!r.prerelease))
    if(batch.length<100) break
    if(i===30) throw Error('Review release pagination')
  }
  return parseReleases(latest,history)
}

export function parseReleases(latest,history){
  const origin='https://github.com/Maxim47dv/Supergram/releases'
  const valid=tag=>typeof tag==='string'&&/^v\d{1,4}(?:\.\d{1,5}){1,3}$/.test(tag)
  const tag=latest.tag_name
  if(!valid(tag)||latest.draft||latest.prerelease) throw Error('Review new release format')
  const version=tag.slice(1)
  const name=`Supergram-${version}-arm64.apk`
  const url=`${origin}/download/${tag}/${name}`
  const assets=latest.assets.filter(a=>a.name===name)
  const apk=assets[0]
  if(assets.length!==1||apk.state!=='uploaded'||apk.browser_download_url!==url||
     !Number.isSafeInteger(apk.size)||apk.size<=0||apk.size>256*1024*1024||
     typeof apk.digest!=='string'||!/^sha256:[a-f0-9]{64}$/.test(apk.digest)) throw Error('Missing or unexpected ARM64 asset')
  const hash=apk.digest.slice(7)
  if(tag==='v0.20'&&hash!=='f92e5c755fa9a2d89824c6cc60330d7095cf6cdb42c9f637443686862213c753') throw Error('v0.20 asset changed')
  let total=0
  const rows=history.map(r=>{
    if(!valid(r.tag_name)||!r.published_at) throw Error('Unsupported release tag or date')
    const count=r.assets.filter(a=>a.state==='uploaded'&&/\.apk$/i.test(a.name)).reduce((n,a)=>n+a.download_count,0)
    if(!Number.isSafeInteger(count)||count<0) throw Error('Invalid download count')
    total+=count
    return {tag:r.tag_name,date:new Date(r.published_at).toISOString().slice(0,10),count}
  })
  if(!history.some(r=>r.id===latest.id&&r.assets.some(a=>a.id===apk.id&&a.digest===apk.digest))) throw Error('Inconsistent release state')
  return {version,tag,name,url,hash,bytes:apk.size,total,rows,asof:new Date().toISOString().slice(0,10)}
}
