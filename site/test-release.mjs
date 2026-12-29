import assert from 'node:assert/strict'
import {parseReleases} from './release.mjs'

const asset={
  id:1,size:123,state:'uploaded',download_count:4,
  name:'Supergram-0.21-arm64.apk',
  browser_download_url:'https://github.com/Maxim47dv/Supergram/releases/download/v0.21/Supergram-0.21-arm64.apk',
  digest:'sha256:'+'1'.repeat(64)
}
const sample={id:1,tag_name:'v0.21',published_at:'2026-01-01',assets:[asset]}
const parse=(r)=>parseReleases(r,[r])
assert.equal(parse(sample).total,4)
for(const patch of [{tag_name:'invalid'},{draft:true},{prerelease:true},{assets:[]},{assets:[asset,asset]}]){
  assert.throws(()=>parse({...sample,...patch}))
}
for(const patch of [{digest:null},{digest:'sha256:'+'a'.repeat(63)},{size:0},{state:'new'},{download_count:-1},{browser_download_url:'https://example.org/other.apk'}]){
  assert.throws(()=>parse({...sample,assets:[{...asset,...patch}]}))
}
assert.throws(()=>parseReleases(sample,[]))
assert.throws(()=>parse({...sample,tag_name:'v0.20',assets:[{...asset,name:asset.name.replace('0.21','0.20'),browser_download_url:asset.browser_download_url.replaceAll('0.21','0.20')}]}),/asset changed/)
console.log('Release validation tests passed')
