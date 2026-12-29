export function icon(id,size=22) {
  const paths={
    github:'M12 1a11 11 0 0 0-3.48 21.43c.55.1.75-.24.75-.53v-2.05c-3.06.66-3.7-1.3-3.7-1.3-.5-1.27-1.23-1.61-1.23-1.61-1-.68.08-.67.08-.67 1.1.08 1.69 1.13 1.69 1.13.98 1.68 2.58 1.2 3.2.92.1-.71.39-1.2.7-1.47-2.44-.28-5.01-1.22-5.01-5.44 0-1.2.42-2.18 1.13-2.95-.11-.28-.49-1.4.11-2.91 0 0 .92-.3 3.03 1.13a10.5 10.5 0 0 1 5.51 0c2.1-1.43 3.02-1.13 3.02-1.13.6 1.51.23 2.63.11 2.91a4.25 4.25 0 0 1 1.14 2.95c0 4.23-2.58 5.16-5.03 5.43.4.34.75 1.01.75 2.04v3.02c0 .3.2.64.76.53A11 11 0 0 0 12 1Z',
    download:'M12 3v12m-5-5 5 5 5-5M4 15v4a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-4',
    arrow:'m9 6 6 6-6 6',up:'M5 19 19 5M6 5h13v13',
    moon:'M21 13A9 9 0 0 1 11 3a9 9 0 1 0 10 10Z',
    sun:'M17 12a5 5 0 1 1-10 0 5 5 0 1 1 10 0M12 1v2m11 9h-2M3 12H1m11 9v2M4 4l1.5 1.5M20 20l-1.5-1.5M4 20l1.5-1.5M20 4l-1.5 1.5',
    menu:'M3 8h18M3 16h18',done:'M21 12a9 9 0 1 1-18 0 9 9 0 1 1 18 0m-13 0 3 3 5-6',
    island:'M5 21V5q0-2 2-2h10q2 0 2 2v16l-7-5Z',
    plugins:'m6 7-5 5 5 5m12-10 5 5-5 5M15 3 9 21',
    lab:'M9 3h6m-5 0v7l-6 9q-1 2 2 2h12q3 0 2-2l-6-9V3m-7 12q2-2 5 0t5 0',
    features:'M4 9a5 5 0 1 1 10 0 5 5 0 0 1-10 0m6 6a5 5 0 1 1 10 0 5 5 0 0 1-10 0',
    docs:'M3 5q5-2 9 1 4-3 9-1v14q-5-2-9 1-4-3-9-1ZM12 6v14',
    security:'m12 2 8 3v6q0 7-8 11-8-4-8-11V5Zm-4 9 3 3 5-5',
    language:'M2 5h12M8 2v3m4 0Q11 14 3 17m2-9q2 5 7 7m0 6 5-12 5 12m-8-4h6',
    updates:'M3 10a9 9 0 1 1 2 8M3 4v6h6m3-3v6l3 2',
    faq:'M21 12a9 9 0 1 1-18 0 9 9 0 1 1 18 0M9 10a3 3 0 1 1 4 2.8q-1 .4-1 1.2m0 3v.1'
  }
  return `<svg aria-hidden="true" width="${size}" height="${size}" viewBox="0 0 24 24" fill="${id==='github'?'currentColor':'none'}" stroke="currentColor" stroke-width="${id==='github'?0:1.85}" stroke-linecap="round" stroke-linejoin="round"><path d="${paths[id]}"/></svg>`
}

export function phone(t) {
  const bubble=(s,time,mine=false)=>`<div class="bubble${mine?' mine':''}">${s}<small>${time}${mine?' ✓✓':''}</small></div>`
  return `<div class="device" aria-hidden="true"><div class="screen">
    <div class="status">9:41<i></i><svg width="61" height="13" viewBox="0 0 61 13" fill="currentColor"><path d="M0 8h3v4H0zm4-2h3v6H4zm4-2h3v8H8zm4-3h3v11h-3zM18 4q8-7 16 0l-2 2q-6-5-12 0zm3 3q5-4 10 0l-2 2q-3-2-6 0zm3 3q2-2 4 0l-2 2z"/><rect x="38" y="1" width="20" height="11" rx="3" fill="none" stroke="currentColor"/><rect x="40" y="3" width="16" height="7" rx="1.5"/><path d="M60 5h1v4h-1z"/></svg></div>
    <div class="person"><span>‹</span><div>${t('Алиса','Alice')}<small>${t('в сети','online')}</small></div><b>${t('А','A')}</b></div>
    <div class="dialogue">
      <span>${t('Сегодня','Today')}</span>
      ${bubble(t('Снимем закат у моря?','Sunset shoot by the sea?'),'16:24')}
      ${bubble(t('Давай! В 19:30 у маяка?','Yes! Lighthouse at 19:30?'),'16:25',true)}
      <div class="postcard"><svg viewBox="0 0 228 136" fill="none">
        <defs>
          <linearGradient id="sky" x2="0" y2="1"><stop stop-color="#6b8bf5"/><stop offset=".4" stop-color="#efacbf"/><stop offset=".635" stop-color="#ffce96"/><stop offset=".64" stop-color="#8f96d7"/><stop offset="1" stop-color="#234690"/></linearGradient>
          <linearGradient id="rock" x2=".8" y2="1"><stop stop-color="#656399"/><stop offset="1" stop-color="#111e54"/></linearGradient>
        </defs>
        <rect width="228" height="136" fill="url(#sky)"/>
        <circle cx="69" cy="70" r="31" fill="#ffdfb5" opacity=".27"/><circle cx="69" cy="70" r="16" fill="#fff5c9"/>
        <path d="M0 66 25 77 40 77 68 87H0M228 61 180 72 163 79 135 83 126 86h102" fill="#907db1"/>
        <path d="m0 77 20 2 12 6 13 3H0m228-16-29 1-23 8-35 8-14 8 101-3" fill="#626399"/>
        <path d="M0 93h24m-4 8h30m-20 6h13m19-10h18m37-4h18m-30 7h15m-38 8h34m-7 8h20m-122 5h33m-16-10h28m72 15h-17" stroke="#fff" opacity=".4"/>
        <path d="M52 88h34m-29 3h23m-28 3h21m-7 3h17m-23 4h15m-23 6h23m-13 5h24m-19 6h-9" stroke="#ffdbad" stroke-width="2"/>
        <path d="M162 86l5-43h10l5 43" fill="#ffe2cf"/><path d="M170 44h7l5 41h-10" fill="#cb94a9"/>
        <path d="M164 65h16l-1-8h-14ZM166 49h12l-1-6h-10Z" fill="#bb4763"/><path d="M165 43V34H179V43M163 43H181M164 34L172 28 180 34ZM172 28V23" stroke="#31386d" stroke-width="2" fill="#ffc379"/>
        <path d="M181 81V68l11-8 12 9v14" fill="#e2a39b"/><path d="M178 69l14-10 15 11" stroke="#33376b" stroke-width="4"/>
        <path d="M228 63 210 73 196 76 170 76 150 84 130 106 108 114 87 136H228" fill="url(#rock)"/>
        <path d="m163 77-11 13-22 16 17-22zm-31 31-15 6-21 22h-16l26-22z" fill="#d9939c"/>
        <path d="M107 38q6-2 9 3 3-6 9-7m8 12q4-1 6 2 2-4 6-5M30 46q4-1 7 3 2-5 7-5" stroke="#39437a" stroke-width="1.5" stroke-linecap="round"/>
      </svg></div>
      ${bubble(t('Да! Захвати плёнку 🙌','Perfect! Bring the film 🙌'),'16:26')}
      ${bubble(t('Уже в сумке!','Already packed!'),'16:27',true)}
    </div>
    <div class="composer"><b>+</b><span>${t('Сообщение','Message')}<svg width="18" height="18" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2" fill="none"><path d="M9 6a3 3 0 0 1 6 0v6a3 3 0 0 1-6 0ZM5 11v1a7 7 0 0 0 14 0v-1M12 19v3"/></svg></span></div>
  </div></div>`
}
