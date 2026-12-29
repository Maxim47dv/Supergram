import {readFileSync,appendFileSync} from 'node:fs'
const lang=process.argv[2]
const data=JSON.parse(readFileSync('qa/'+lang+'.json'))
if(data.runtimeError)throw Error(data.runtimeError.message)
const summary=lang+' Lighthouse '+data.lighthouseVersion+' '+Object.entries(data.categories).map(([id,c])=>id+' '+Math.round(c.score*100)).join(' / ')
console.log(summary)
appendFileSync(process.env.GITHUB_STEP_SUMMARY,summary+'\n\n')
for(const a of Object.values(data.audits)){
  if(a.score!==null&&a.score<.9)console.log(a.id,a.displayValue||'',JSON.stringify(a.details?.items||[]).slice(0,320))
}
