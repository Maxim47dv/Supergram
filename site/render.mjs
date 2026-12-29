import { icon, phone } from './visual.mjs'

export function render(en,slug,r,verification=''){
  const t=(ru,eng)=>en?eng:ru
  const root='/Supergram/',host='https://maxim47dv.github.io',repo='https://github.com/Maxim47dv/Supergram',release=repo+'/releases'
  const path=(p='',eng=en)=>root+(eng?'en/':'')+(p?p+'/':'')
  const lang=t('ru','en'),url=host+path(slug),asset=host+root
  const meta={
    '':['Supergram',t('Неофициальный клиент Telegram для Android в стиле iOS. Скачайте Supergram APK для ARM64, изучите Остров чата, Python-плагины и Supergram Lab.','An open source Telegram client for Android with an iOS-inspired design. Get the Supergram ARM64 APK and explore Chat Island, Python plugins and Supergram Lab.')],
    docs:[t('Руководство','Guide'),t('Как установить Supergram, добавить сообщение на Остров, включить Python-плагин, настроить перевод и открыть Supergram Lab.','Learn how to install Supergram, save a message on Chat Island, enable Python plugins, translate drafts and open Supergram Lab.')],
    updates:[t('Обновления','Releases'),t('История версий Supergram для Android. Даты релизов, изменения, ссылки на GitHub и число скачиваний APK.','Browse Supergram for Android releases, changes, GitHub links, publication dates and APK download counts.')],
    privacy:[t('Конфиденциальность','Privacy'),t('Как сайт Supergram проверяет APK, что видит GitHub и где приложение хранит личные метки Острова.','How the Supergram website checks APKs, what GitHub can log and where the app stores your Chat Island bookmarks.')],
    '404':[t('Страница не найдена','Page not found'),t('Вернитесь на главную страницу Supergram.','Go back to the Supergram homepage.')]
  }
  const [name,desc]=meta[slug],missing=slug==='404'
  const title=slug?name+' · Supergram '+t('для Android','for Android'):t('Supergram — скачать APK Telegram в стиле iOS для Android','Supergram APK — iOS-style Telegram client for Android')
  const link=(to,label,cl='')=>`<a href="${to}" class="${cl}">${label}</a>`
  const short=(id,label)=>link(path()+'#'+id,label)
  const other=path(missing?'':slug,!en)
  const iso=JSON.stringify({'@context':'https://schema.org','@type':slug?'WebPage':'SoftwareApplication',name,description:desc,url,inLanguage:lang,...(!slug?{operatingSystem:'Android 7.0+ (ARM64)',applicationCategory:'CommunicationApplication',softwareVersion:r.version,downloadUrl:r.url,offers:{'@type':'Offer',price:'0',priceCurrency:'USD'},image:asset+'share-'+lang+'.png',license:repo+'/blob/main/LICENSE'}:{})}).replaceAll('<','\\u003c')
  const logo=`<img width="38" height="38" src="${root}mark.svg" alt="">Supergram`
  const features=t('Возможности','Features'), guide=meta.docs[0],updates=meta.updates[0],download=t('Скачать APK','Download APK'),island=t('Остров чата','Chat Island'),plugins=t('Python-плагины','Python plugins'),secure=t('Безопасность','Security')
  const claim=t('Supergram — независимый неофициальный клиент. Проект не связан с командой Telegram.','Supergram is an independent, unofficial client. It is not affiliated with the Telegram team.')
  const warn=r.tag==='v0.20'?t('Тестовая сборка AfatDebug. Общий ключ отладки не подтверждает личность издателя.','AfatDebug preview. The shared debug key cannot verify publisher identity.'):t('Перед установкой проверьте тип сборки и подпись в описании релиза.','Check the build type and signing details in the release notes before installing.')
  const cta=link(r.url,icon('download')+download,'btn main apk')
  const git=link(repo,icon('github')+'GitHub'+icon('up',15),'btn glass')
  const more=(p,s)=>link(p,s+icon('arrow',16),'more')
  const heading=(a,b)=>`<h2>${a}</h2><p>${b}</p>`
  const headingLink=(id,label,info,href)=>`<a class="tile" href="${href}"><span class="ic ${id}">${icon(id,27)}</span><h3>${label}</h3><p>${info}</p><span class="go">${icon('arrow',18)}</span></a>`
  const question=(a,b)=>`<details><summary>${a}</summary><p>${b}</p></details>`
  const count=t(`${r.total} скачиваний APK на GitHub за все релизы`,`${r.total} APK downloads across GitHub releases`)
  const counter=`<p class="fine">${count} · ${r.asof} UTC<br>${t('Счётчик включает повторные скачивания.','Repeat downloads are included.')}</p>`
  const head=`<!doctype html>
<html lang="${lang}"><head>
<meta charset="utf-8">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'self'; style-src 'self'; img-src 'self'; connect-src 'none'; object-src 'none'; base-uri 'none'; form-action 'none'">
<meta name="referrer" content="no-referrer">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${title}</title><meta name="description" content="${desc}">
${missing?'<meta name="robots" content="noindex">':`<link rel="canonical" href="${url}">
${['ru','en','x-default'].map(l=>`<link rel="alternate" hreflang="${l}" href="${host+path(slug,l==='en')}">`).join('\n')}
<meta property="og:url" content="${url}"><meta property="og:type" content="website">
<meta property="og:locale" content="${t('ru_RU','en_US')}"><meta property="og:site_name" content="Supergram">
<meta property="og:title" content="${title}"><meta property="og:description" content="${desc}">
<meta property="og:image" content="${asset}share-${lang}.png"><meta property="og:image:alt" content="Supergram · Android">
<meta name="twitter:card" content="summary_large_image"><meta name="twitter:title" content="${title}">
<meta name="twitter:description" content="${desc}"><meta name="twitter:image" content="${asset}share-${lang}.png">
<script type="application/ld+json">${iso}</script>`}
${!slug&&verification?`<meta name="google-site-verification" content="${verification}">`:''}
<link rel="icon" href="${root}mark.svg" type="image/svg+xml">
${slug?'':`<link rel="preload" href="${root}wave.svg" as="image" fetchpriority="high">`}
<link rel="stylesheet" href="${root}style.css"><script defer src="${root}app.js"></script></head>
<body class="${slug?'inside':'home'}">
<a class="skip" href="#content">${t('К содержанию','Skip to content')}</a>
<header class="wrap glass">${link(path(),logo,'brand')}
<nav id="nav">${short('features',features)}${link(path('updates'),updates)}${link(path('docs'),guide)}${short('faq','FAQ')}</nav>
<div class="tools"><a class="lang" aria-label="${t('EN · English','RU · Русский')}" hreflang="${t('en','ru')}" lang="${t('en','ru')}" href="${other}">${t('EN','RU')}</a>
<button id="theme" aria-label="${t('Тёмная тема','Dark theme')}" aria-pressed="false" hidden>${icon('moon',20)}${icon('sun',20)}</button>
<button id="menu" aria-label="${t('Меню','Menu')}" aria-controls="nav" aria-expanded="false" hidden>${icon('menu')}</button>
${link(path()+'#download',t('Скачать','Download'),'smallbtn')}</div></header>
<main id="content">`
  const foot=`</main><footer class="wrap"><div>${link(path(),logo.replace('<img','<img loading="lazy"'),'brand')}<p>${claim}</p></div><div>${link(path('docs'),guide)}${link(path('updates'),updates)}${short('support',t('Поддержка','Support'))}</div><div>${short('security',secure)}${link(path('privacy'),meta.privacy[0])}${link(repo,'GitHub ↗')}</div></footer></body></html>`
  const intro=`<article class="article wrap">${link(path(),'‹ Supergram','more')}<h1>${name}</h1>`
  if(missing)return head+intro+`<p>404 · Page not found</p>${link(path(),'На главную','btn main')} ${link(path('',true),'Home','btn glass')}</article>`+foot
  if(slug)return head+intro+article(slug,t,r,{path,repo,release,link,more,heading,counter,claim,secure,island,plugins,warn,guide})+'</article>'+foot
  return head+`<div class="backdrop"></div><section class="hero wrap">
    <div class="pitch">
      ${link(path('updates'),`<i></i>${t('Версия','Version')} ${r.version} <span></span> ${t('Что нового','What’s new')} ${icon('arrow',14)}`,'badge glass')}
      <h1>Supergram</h1>
      <p class="tag">${t('Telegram в стиле iOS<br>для Android.','Telegram with an iOS feel.<br>Built for Android.')}</p>
      <p class="lead">${t('Отмечайте важное в чатах, переводите сообщения и подключайте Python‑плагины.','Keep tasks in the chat where they started, translate messages and add your own tools with Python plugins.')}</p>
      <div class="row">${cta}${git}</div>
      <p class="spec">Android 7.0+ <i>·</i> ARM64 <i>·</i> ${(r.bytes/1e6).toFixed(1).replace('.',t(',','.'))} ${t('МБ','MB')}</p>
      <p class="fine">${warn} ${short('download',t('Проверить APK','Check APK'))}</p>
    </div>
    <figure><div class="stage">${phone(t)}
      <a href="${path('docs')}#island" class="float left glass"><span class="ic island">${icon('island')}</span><span>${island}<small>${t('Съёмка у маяка','Lighthouse shoot')} · 19:30</small></span></a>
      <a href="${path('docs')}#translation" class="float right glass"><span class="ic language">${icon('language')}</span><span>${t('Перевод','Translate')}<small>${t('15 языков','15 languages')}</small></span></a>
    </div><figcaption>${t('Иллюстрация интерфейса','Interface illustration')}</figcaption></figure>
  </section>
  <div class="wrap sections"><section id="features">
  <p class="kicker">${features}</p><h2>${t('Больше, чем переписка','Beyond the conversation')}</h2>
  <div class="grid">
  ${headingLink('island',island,t('Отметьте сообщение как дело и вернитесь к нему в одно касание. До 64 меток на чат или тему.','Turn a message into a task and jump back in one tap. Save up to 64 bookmarks per chat or topic.'),path('docs')+'#island')}
  ${headingLink('plugins',plugins,t('Добавляйте расширения из файлов .plugin. Вы сами решаете, какие из них включить.','Import .plugin files and choose which extensions to enable.'),path('docs')+'#plugins')}
  ${headingLink('lab','Supergram Lab',t('Десять нажатий откроют эксперименты, диагностику сети и две офлайн-пасхалки.','Ten taps unlock experiments, network diagnostics and two offline Easter eggs.'),path('docs')+'#lab')}
  ${headingLink('language',t('Перевод без сети','Offline translation'),t('Загрузите языковые модели по Wi-Fi и переводите сообщения и черновики на 15 языков.','Download language models over Wi-Fi to translate messages and drafts across 15 languages.'),path('docs')+'#translation')}
  ${headingLink('features',t('Стиль iOS','iOS style'),t('Выберите палитру «Лёд», настройте прозрачность и посмотрите, как изменятся сообщения.','Try the Ice palette, adjust transparency and preview the message bubbles.'),path('docs')+'#style')}
  ${headingLink('docs',t('Быстрые фразы','Quick replies'),t('Храните до 24 фраз. Заполните поля шаблона и проверьте ответ в черновике.','Keep up to 24 replies. Fill in a template, then review the draft before sending.'),path('docs')+'#phrases')}
  </div></section>
  <section id="download" class="panel glass"><div><p class="kicker">Android 7.0+ · ARM64</p><h2>Supergram ${r.version}</h2>
    <p>${warn}</p><div class="row">${cta}${more(release+'/tag/'+r.tag,t('Релиз на GitHub','GitHub release'))}</div>${counter}</div>
    <div class="check"><h3>${t('Проверить APK','Check the APK')}</h3>
    <p>${t('Выберите скачанный файл. Браузер сверит SHA-256 на устройстве. Файл никуда не отправляется.','Choose the downloaded file to compare its SHA-256 on this device. The file stays in your browser.')}</p>
    <code id="digest">${r.hash}</code>
    <div id="checker" hidden><label class="btn glass">${icon('security',20)}${t('Выбрать файл','Choose a file')}<input type="file" id="apk" accept=".apk" data-size="${r.bytes}"></label>
    <output for="apk" aria-live="polite"></output></div>${more(path('docs')+'#install',t('Как установить','How to install'))}</div>
  </section>
  <section id="security" class="pair"><div><p class="kicker">${secure}</p>
    ${heading(t('До установки','Before installing'),t('Загружайте APK только из релизов проекта. Совпадение SHA-256 подтверждает соответствие опубликованному файлу, но не гарантирует безопасность кода.','Use the project’s GitHub releases. A matching SHA-256 confirms the file matches the published digest. It cannot guarantee that the code is safe.'))}
    ${more(path('privacy'),meta.privacy[0])}</div>
    <div id="support"><p class="kicker">${t('Разработка и поддержка','Development and support')}</p>
    ${heading(t('Открытый код','Open source'),t('Исходные изменения к Telegram для Android доступны по GPL-2.0. Нашли ошибку? Укажите версию приложения, Android и шаги для повтора. Не добавляйте личные данные.','The changes to Telegram for Android are available under GPL-2.0. For a bug report, include the app version, Android version and steps to reproduce. Leave out personal data.'))}
    <div class="row">${more(repo+'/issues','GitHub Issues')}${more(repo+'/security',secure)}</div></div></section>
  <section id="faq"><h2>${t('Частые вопросы','Frequently asked questions')}</h2>
    ${question(t('Это официальный Telegram?','Is this the official Telegram app?'),claim)}
    ${question(t('Подойдёт ли мой телефон?','Is my phone supported?'),t('Нужны Android 7.0 или новее и 64-битная система ARM64 (arm64-v8a). Сборок для iPhone, x86 и 32-битных устройств в этом релизе нет.','You need Android 7.0 or later and a 64-bit ARM64 system (arm64-v8a). This build is not for iPhone, x86 or 32-bit devices.'))}
    ${question(t('Можно восстановить удалённое сообщение?','Can I recover a deleted message?'),t('Нет. Остров хранит ссылку на сообщение и вашу подпись. Оригинал он не копирует.','No. Chat Island keeps a reference and your label. It does not copy the original.'))}
    ${question(t('Почему плагин не работает после импорта?','Why is a new plugin inactive?'),t('Импортированные плагины выключены. Проверьте происхождение и код плагина перед включением. Совместимость зависит от версии.','Imported plugins start disabled. Check their source and code before enabling them. Compatibility varies by version.'))}
    ${question(t('Где прошлые версии?','Where are earlier versions?'),more(path('updates'),updates))}
  </section></div>`+foot
}

function article(slug,t,r,c){
  const {path,repo,release,more,heading,counter,claim,secure,island,plugins,warn,guide}=c
  const block=(id,title,body)=>`<section id="${id}">${heading(title,body)}</section>`
  if(slug==='updates'){
    const notes={
      'v0.20':t('Supergram Lab, локальная диагностика сети, сортировка дел и фраз.','Supergram Lab, local network diagnostics and task and phrase ordering.'),
      'v0.19':t('Поиск по транслиту, шаблоны, команды для текста и правила автозагрузки.','Transliterated search, templates, text commands and media download rules.'),
      'v0.18':t('Логотип в заголовке историй и название в статусе подключения.','Branding fixes in Stories and connection status.'),
      'v0.17':t('Обновлены экран запуска и шапка при подключении.','Updated splash screen and connecting header.'),
      'v0.16':t('Навигация жестами, список чатов, поиск и профили.','Swipe navigation, chat list, search and profiles.'),
      'v0.15':t('Светлая и тёмная темы в стиле iOS, новые значки.','Light and dark iOS-inspired themes and custom icons.'),
      'v0.14':t('Остров чата, личные метки и задачи.','Chat Island, personal bookmarks and tasks.'),
      'v0.13':t('Стеклянные панели, быстрые фразы и перевод черновиков.','Glass panels, quick replies and draft translation.')
    }
    return counter+r.rows.map(({tag,date,count})=>`<section><h2>${more(release+'/tag/'+tag,'Supergram '+tag)}</h2><time>${date}</time> · ${t('Скачиваний APK','APK downloads')} — ${count}<p>${notes[tag]||t('Подробности в описании релиза на GitHub.','See release notes on GitHub.')}</p></section>`).join('')+more(release,t('Все релизы GitHub','All GitHub releases'))
  }
  if(slug==='privacy')return `<p>${claim}</p>`+
    block('web',t('Сайт','Website'),t('На сайте нет регистрации, рекламных трекеров, аналитических скриптов и собственных cookie. Выбранная тема хранится в браузере. Чтобы сбросить выбор, очистите данные сайта. Язык задаётся адресом страницы.','This site has no accounts, ad trackers, analytics scripts or first-party cookies. Your browser remembers the theme. Clear site data to reset it. The URL determines the language.'))+
    block('files',t('Проверка файла','Checking files'),t('После выбора файла браузер сверяет размер и вычисляет SHA-256 в памяти. Сайт не отправляет файл или результат и не сохраняет их. Счётчик скачиваний берётся из общедоступных данных GitHub при сборке.','After you select a file, the browser checks its size and computes SHA-256 in memory. The site neither uploads nor saves the file or result. Download counts come from public GitHub data at build time.'))+
    block('host','GitHub Pages',t('GitHub обслуживает сайт и скачивание APK. При открытии страниц GitHub может записывать технические сведения, включая IP-адрес. Условия GitHub также действуют при переходе к релизам и обсуждениям.','GitHub serves this site and APK downloads and may log technical information such as IP addresses. Its policies also apply when you visit releases and issues.'))+
    more('https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement',t('Политика GitHub','GitHub privacy statement'))+
    block('app',t('Что относится к приложению','In the app'),t('Эта политика описывает сайт. Клиент подключается к Telegram. Метки Острова хранятся на устройстве до выхода из аккаунта. Диагностический отчёт Lab можно скопировать вручную. Плагины выполняют код и могут обращаться к данным приложения. Изучите их до включения.','This policy covers the website. The client connects to Telegram. Island bookmarks stay on the device until logout. Lab diagnostics can be copied manually. Plugins run code and may access app data. Review them before enabling.'))+
    more('https://telegram.org/privacy',t('Политика Telegram','Telegram privacy policy'))+
    block('report',secure,t('Для сообщения об уязвимости используйте закрытый канал в GitHub Security, если он доступен. Иначе запросите у автора приватный контакт через Issues без подробностей.','Use private reporting under GitHub Security if available. Otherwise, ask for a private contact via Issues without disclosing details.'))+more(repo+'/security','GitHub Security')
  return `<p>${claim}</p>`+
    block('install',t('Установка APK','Install the APK'),warn+' '+t('Проверьте Android 7.0+ и arm64-v8a в характеристиках системы. Скачайте APK из релиза проекта и выберите его в проверке на главной странице. При несовпадении суммы не открывайте файл. Если решили продолжить, откройте проверенный APK, разрешите установку только для выбранного источника и отзовите разрешение после установки.','Check for Android 7.0+ and arm64-v8a in the system specifications. Download the project release and select it in the homepage checker. If the digest differs, do not open the file. If you choose to proceed, open the checked APK, allow installation for that source only and revoke that permission afterwards.'))+
    more(path()+'#download',t('Скачать и проверить','Download and verify'))+
    block('island',island,t('В меню сообщения нажмите «На Остров», добавьте подпись и выберите «Дело». Откройте закладку в шапке чата. Кружок меняет статус, карандаш редактирует подпись, нажатие на строку возвращает к оригиналу. До 64 меток на чат или тему для каждого аккаунта.','Choose “На Остров” in a message menu, add a label and select “Дело” for a task. Open the bookmark in the chat header. Tap the circle to change the status, the pencil to edit or the row to return to the original. Each account can store 64 entries per chat or topic.'))+
    `<p>${t('На устройстве остаются номер сообщения, дата, статус и подпись до выхода из аккаунта. В секретных чатах и для защищённых, платных, временных и одноразовых сообщений метки недоступны.','The device keeps the message ID, date, status and label until logout. Secret chats and protected, paid, temporary and one-time messages are excluded.')}</p>`+
    block('plugins',plugins,t('Откройте настройки Supergram → Python-плагины → «+». Выберите .plugin и проверьте его код и автора. После импорта расширение выключено. Включайте только проверенные плагины, они выполняют код внутри клиента. Совместимость с каждым сторонним плагином не гарантируется.','Go to Supergram settings → Python plugins → +. Choose a .plugin file. Review its author and code. Imports start disabled. Only enable trusted plugins because they run inside the client. Compatibility varies.'))+
    `<p>${t('Правила .sgplugin работают отдельно. Включите «Применять правила» и «Текстовые команды». Команда <code>.task Купить плёнку</code> превратится в «☐ Купить плёнку».','The .sgplugin rules are separate. Enable “Применять правила” and “Текстовые команды”. Sending <code>.task Buy film</code> turns it into “☐ Buy film”.')}</p>`+more(repo+'/blob/main/Supergram/fork/PLUGINS.md',t('Документация плагинов','Plugin documentation'))+
    block('lab','Supergram Lab',t('Быстро нажмите шестерёнку в списке чатов 10 раз с паузами до 350 мс. Или нажмите заголовок «Настройки» 10 раз с паузами до 850 мс. Попробуйте вывести незавершённые дела первыми или отсортировать фразы. Диагностика показывает состояние сети по данным Android без внешней проверки Telegram.','Tap the gear in the chat list ten times, at most 350 ms apart. Alternatively, tap the Settings heading ten times, at most 850 ms apart. Try putting open tasks first or sorting replies. Diagnostics use local Android network status without probing Telegram externally.'))+
    block('translation',t('Перевод','Translation'),t('На Острове или в меню чата выберите перевод сообщения или черновика. Загрузите языковые модели по Wi-Fi. Доступно 15 языков и возврат исходного черновика.','Use Chat Island or the chat menu to translate a message or draft. Download models over Wi-Fi. Choose from 15 languages and restore the original draft if needed.'))+
    block('style',t('Оформление','Appearance'),t('Нажмите шестерёнку → Вид. Настройте прозрачность и выберите палитру «Лёд». Чтобы вернуть прежний вид, отключите стиль iOS и перезапустите приложение. Удержание шестерёнки скрывает текст и миниатюры в списке чатов.','Open the gear → Appearance. Try the Ice palette and adjust transparency. Turn iOS style off and restart to restore the previous look. Hold the gear to hide text and thumbnails in the chat list.'))+
    block('phrases',t('Мои фразы','My phrases'),t('Сохраните «Привет, {{поле:Имя}}! Сегодня {{дата}}». Удерживайте фразу и выберите «Заполнить шаблон». Проверьте черновик перед отправкой.','Save “Hi, {{поле:Name}}! Today is {{дата}}”. Hold the reply, choose “Заполнить шаблон”, fill it in and review the draft before sending.'))+
    block('development',t('Как устроена сборка','How the build works'),t('Сценарий prepare.py применяет изменения Supergram к закреплённой версии исходников Telegram Android. Команда сборки и происхождение движка расширений описаны в репозитории.','The prepare.py script applies Supergram changes to a pinned Telegram Android revision. The repository documents the build and the origin of the plugin engine.'))+more(repo+'#readme','GitHub · GPL-2.0')
}
