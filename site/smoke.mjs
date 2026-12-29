import {chromium,firefox,webkit} from 'playwright'
import assert from 'node:assert/strict'
async function smoke(){
  const root='http://127.0.0.1:8080/Supergram/'
  for(const [engine,channel] of [[chromium,'chrome'],[chromium,'msedge'],[firefox],[webkit]]){
    const browser=await engine.launch({channel})
    try{
      const errors=[]
      for(const lang of ['ru','en']){
        const base=root+(lang==='en'?'en/':'')
        const p=await browser.newPage({colorScheme:'light',reducedMotion:'reduce'})
        p.on('pageerror',err=>errors.push(err.message))
        p.on('response',res=>{if(res.status()>=400)errors.push(res.url())})
        p.on('console',m=>{if(m.type()==='error')errors.push(m.text())})
        for(const slug of ['','docs/','privacy/','updates/',...(lang==='ru'?['404.html']:[])]){
          await p.goto(base+slug)
          assert.equal(await p.locator('html').getAttribute('lang'),lang)
          assert(await p.locator('h1').isVisible())
          for(const width of [320,390,768,781,820,961,1024,1440]){
            await p.setViewportSize({width,height:900})
            const extent=await p.evaluate(()=>document.documentElement.scrollWidth)
            assert(extent<=width+1,`${channel||engine.name()} ${lang} ${slug} overflow ${extent} at ${width}`)
          }
          if(slug)continue
          if(channel==='chrome'&&lang==='ru'){
            for(const width of [1440,390]){
              await p.setViewportSize({width,height:width>400?960:1140})
              const data=await p.screenshot({path:`qa/${width}.jpg`,type:'jpeg',quality:72})
              if(process.env.PREVIEW==='1')for(const s of data.toString('base64').match(/.{1,3500}/g))console.log(`SG${width}=${s}`)
            }
          }
          await p.setViewportSize({width:390,height:844})
          await p.locator('#menu').click()
          assert(await p.locator('nav').isVisible())
          await p.keyboard.press('Escape')
          assert(!await p.locator('nav').isVisible())
          await p.locator('#theme').click()
          await p.reload()
          assert.equal(await p.locator('html').getAttribute('data-theme'),'dark')
          if(channel==='chrome'&&lang==='en'){
            await p.setViewportSize({width:1280,height:940})
            const frame=await p.screenshot({path:'qa/en-dark.jpg',type:'jpeg',quality:72})
            if(process.env.PREVIEW==='1')for(const s of frame.toString('base64').match(/.{1,3500}/g))console.log('SGdark='+s)
          }
          assert.equal(await p.locator('.apk').count(),2)
          const href=await p.locator('.apk').first().getAttribute('href')
          assert.match(href,/^https:\/\/github.com\/Maxim47dv\/Supergram\/releases\/download\/v[\d.]+\/Supergram-[\d.]+-arm64\.apk$/)
          await p.locator('summary').first().click()
          assert(await p.locator('details[open] p').first().isVisible())
          const check=async text=>p.setInputFiles('#apk',{name:'sample.apk',mimeType:'application/octet-stream',buffer:Buffer.from(text)})
          await check('bad')
          assert.match(await p.locator('output').innerText(),/не совпадает|mismatch/)
          await p.evaluate(()=>{
            document.querySelector('#apk').dataset.size='3'
            document.querySelector('#digest').textContent='ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad'
          })
          await check('abc')
          await p.waitForFunction(()=>document.querySelector('output').textContent.startsWith('SHA-256'))
          await p.locator('.lang').click()
          assert.equal(await p.locator('html').getAttribute('lang'),lang==='ru'?'en':'ru')
        }
        await p.close()
      }
      const plain=await browser.newPage({javaScriptEnabled:false,viewport:{width:360,height:720}})
      await plain.goto(root)
      assert(await plain.locator('nav').isVisible())
      assert(await plain.locator('.apk').first().isVisible())
      await plain.close()
      assert.deepEqual(errors,[])
      console.log('PASS',channel||engine.name(),browser.version(),'RU EN 320/390/768/781/820/961/1024/1440, interactions, SHA-256')
    }finally{await browser.close()}
  }
}
await smoke()
