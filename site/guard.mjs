import {execFileSync} from 'node:child_process'
import {lstatSync,readFileSync} from 'node:fs'
import assert from 'node:assert/strict'
function guard(){
  const files=execFileSync('git',['ls-files','-z','--','site','.github/workflows/website.yml','.github/dependabot.yml','SECURITY.md','README.md'],{encoding:'utf8'}).split('\0').filter(Boolean)
  const forbidden=/(?:github_pat_|gh[pousr]_|AKIA|ASIA)[a-zA-Z0-9_]{16,}|-----BEGIN [\w ]*PRIVATE KEY|(?:password|private_key|client_secret|api_key|supergram_api_hash)\s*[:=]\s*["'][^"' ]{6,}/i
  for(const path of files){
    assert(lstatSync(path).isFile(),path)
    assert(!/\.(?:pem|p12|key|jks|keystore|env|apk|zip)$/i.test(path),path)
    const source=readFileSync(path,'utf8')
    assert(!forbidden.test(source),'Check sensitive data in '+path)
    if(path.endsWith('website.yml')){
      assert(!/pull_request_target|secrets\.|contents: write|write-all/.test(source))
      const actions=[...source.matchAll(/uses:\s+(\S+)/g)]
      assert(actions.length>0&&actions.every(m=>/^actions\/[\w-]+@[0-9a-f]{40}$/.test(m[1])))
    }
    if(path==='site/app.js')assert(!/\b(?:fetch|eval|innerHTML|document\.write|XMLHttpRequest|sendBeacon|WebSocket)\b/.test(source))
  }
  console.log('Checked',files.length,'website source and policy files for secret patterns and unsafe workflow changes')
}
guard()
