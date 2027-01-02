
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<meta name="theme-color" content="#020914">
<title>JARVIS AI</title>

<style>
*{box-sizing:border-box}
body{
  margin:0;min-height:100vh;padding:20px 14px;
  background:#020914;color:#00eaff;
  font-family:Arial,sans-serif;
  display:flex;justify-content:center
}
.app{width:min(760px,100%)}
h1{text-align:center;letter-spacing:4px;margin:10px 0 4px}
.sub{text-align:center;color:#8baab8;margin:0 0 20px}
.core{
  width:118px;height:118px;border:2px solid #00eaff;
  border-radius:50%;margin:20px auto;display:grid;
  place-items:center;box-shadow:0 0 25px #00eaff66,
  inset 0 0 22px #00eaff33;font-size:34px
}
.status{text-align:center;color:#8ff;font-size:13px;margin:10px}
.chat{
  height:42vh;min-height:230px;overflow:auto;
  border:1px solid #087b91;border-radius:14px;
  padding:12px;background:#061321
}
.msg{
  padding:10px 12px;margin:8px 0;border-radius:10px;
  line-height:1.45;white-space:pre-wrap;overflow-wrap:anywhere
}
.user{background:#07364a;color:#fff;margin-left:12%}
.jarvis{background:#0a2230;color:#a9faff;margin-right:12%}
.controls{display:flex;gap:8px;margin-top:12px}
.controls input{flex:1;min-width:0}
.controls input,button,select{
  border:1px solid #087b91;border-radius:10px;
  background:#071a29;color:#dff;padding:12px;font-size:15px
}
button{cursor:pointer;color:#00eaff}
button:active{background:#104052}
button:disabled{opacity:.55;cursor:wait}
.tools{display:flex;flex-wrap:wrap;gap:8px;margin-top:10px}
.tools button{flex:1}
.settings{display:flex;gap:8px;margin-top:10px}
.settings select{flex:1}
.hint{font-size:12px;color:#7898a8;text-align:center;margin-top:12px}
</style>
</head>

<body>
<main class="app">

<h1>JARVIS AI</h1>
<p class="sub">PERSONAL AI ASSISTANT</p>

<div class="core" aria-label="JARVIS">J</div>
<div id="status" class="status">JARVIS ONLINE</div>

<section id="chat" class="chat" aria-live="polite">
<div class="msg jarvis">నమస్కారం Sir! నేను మీ JARVIS. మీకు ఎలా సహాయం చేయగలను?</div>
</section>

<div class="controls">
<input id="message" type="text" placeholder="Message JARVIS..." autocomplete="off">
<button id="sendBtn" type="button">SEND</button>
</div>

<div class="tools">
<button id="micBtn" type="button">🎙 Voice</button>
<button id="stopBtn" type="button">■ Stop voice</button>
<button id="appsBtn" type="button">↻ Refresh apps</button>
</div>

<div class="settings">
<select id="language" aria-label="Voice language">
<option value="en-IN">English</option>
<option value="te-IN">తెలుగు</option>
</select>
</div>

<p class="hint" id="appCount">Installed launchable apps: waiting for Android...</p>
<p class="hint">App launching requires the JARVIS Android app and Android package visibility.</p>

</main>

<script>
'use strict';

const WORKER_URL =
'https://jarvis-ai-brain.subhashini-b06.workers.dev';

const chat = document.getElementById('chat');
const messageInput = document.getElementById('message');
const statusEl = document.getElementById('status');
const appCountEl = document.getElementById('appCount');
const appsBtn = document.getElementById('appsBtn');

let installedApps = [];
let recognition = null;
let busy = false;
let refreshingApps = false;

function setStatus(text) {
  statusEl.textContent = text;
}

function addMessage(text, who = 'jarvis') {
  const node = document.createElement('div');
  node.className = 'msg ' + who;
  node.textContent = String(text);
  chat.appendChild(node);
  chat.scrollTop = chat.scrollHeight;
}

function speak(text) {
  const value = String(text || '').trim();
  if (!value) return;

  if (window.AndroidTTS &&
      typeof window.AndroidTTS.speak === 'function') {
    try {
      window.AndroidTTS.speak(
        value,
        document.getElementById('language').value
      );
      return;
    } catch (error) {
      console.warn('Android TTS bridge error:', error);
    }
  }

  if ('speechSynthesis' in window) {
    window.speechSynthesis.cancel();
    const utterance = new SpeechSynthesisUtterance(value);
    utterance.lang = document.getElementById('language').value;
    utterance.rate = 0.92;
    window.speechSynthesis.speak(utterance);
  }
}

function reply(text, voice = true) {
  addMessage(text, 'jarvis');
  if (voice) speak(text);
}

function normalize(value) {
  return String(value || '')
    .toLocaleLowerCase()
    .normalize('NFKC')
    .replace(/[\u200B-\u200D\uFEFF]/g, '')
    .replace(/[^\p{L}\p{N}]/gu, '');
}

/* Command cleaner: removes whole words only, so "WhatsApp" stays intact */
const FILLER_WORDS = new Set([
  'jarvis','please','open','launch','start','run','the','my','naa','now',
  'app','application','chey','chei','cheyi','cheyyi','cheyandi','cheyyandi',
  'teruvu','జార్విస్','దయచేసి','నా','ఓపెన్','చెయ్','చేయి','చెయ్యి',
  'చేయండి','చెయ్యండి','తెరువు','తెరవండి','ప్రారంభించు','యాప్','యాప్‌','అప్లికేషన్'
]);

function cleanAppRequest(raw) {
  const words = String(raw || '')
    .toLocaleLowerCase()
    .normalize('NFKC')
    .replace(/[,.!?;:]/g, ' ')
    .split(/\s+/)
    .filter(Boolean);

  while (words.length && FILLER_WORDS.has(words[0])) words.shift();
  while (words.length && FILLER_WORDS.has(words[words.length - 1])) words.pop();

  return words.join(' ').replace(/(యాప్)?\u200C?ని$/, '').trim();
}

/* Android app discovery */
function loadInstalledApps() {
  if (refreshingApps) return;

  refreshingApps = true;
  appsBtn.disabled = true;
  appsBtn.textContent = 'Refreshing...';
  appCountEl.textContent = 'Refreshing installed apps...';
  setStatus('REFRESHING APPS...');

  try {
    if (!window.JarvisApps ||
        typeof window.JarvisApps.getAppsJson !== 'function') {
      installedApps = [];
      appCountEl.textContent =
        'Android app bridge unavailable. Open JARVIS Android app.';
      setStatus('ANDROID BRIDGE UNAVAILABLE');
      return;
    }

    const raw = window.JarvisApps.getAppsJson();
    const parsed = JSON.parse(raw || '[]');

    if (!Array.isArray(parsed)) {
      throw new Error('Invalid app list response');
    }

    installedApps = parsed.filter(app =>
      app &&
      typeof app.name === 'string' &&
      app.name.trim() &&
      typeof app.packageName === 'string' &&
      app.packageName.trim()
    );

    appCountEl.textContent =
      'Installed launchable apps detected: ' +
      installedApps.length;

    setStatus('JARVIS ONLINE');
    console.log('JARVIS app discovery:', installedApps);

  } catch (error) {
    console.error('App discovery failed:', error);
    installedApps = [];
    appCountEl.textContent =
      'App refresh failed: ' + error.message;
    setStatus('APP REFRESH ERROR');

  } finally {
    refreshingApps = false;
    appsBtn.disabled = false;
    appsBtn.textContent = '↻ Refresh apps';
  }
}

/* App matching */
/* Spoken names (Telugu script or nicknames) -> possible app labels */
const APP_ALIASES = {
  'వాట్సాప్':['whatsapp'], 'వాట్సప్':['whatsapp'],
  'యూట్యూబ్':['youtube'], 'ఫేస్‌బుక్':['facebook'], 'ఫేస్బుక్':['facebook'],
  'ఇన్‌స్టాగ్రామ్':['instagram'], 'ఇన్స్టాగ్రామ్':['instagram'],
  'టెలిగ్రామ్':['telegram'], 'కెమెరా':['camera'], 'గ్యాలరీ':['gallery','photos'],
  'ఫోన్':['phone','dialer'], 'మెసేజ్':['messages','messaging'],
  'మెసేజెస్':['messages','messaging'], 'క్రోమ్':['chrome'],
  'మ్యాప్స్':['maps'], 'గూగుల్ మ్యాప్స్':['maps'], 'google maps':['maps'],
  'ప్లే స్టోర్':['play store'], 'క్యాలిక్యులేటర్':['calculator'],
  'గడియారం':['clock'], 'క్లాక్':['clock'], 'ఫోన్‌పే':['phonepe'],
  'ఫోన్ పే':['phonepe'], 'గూగుల్ పే':['gpay','google pay'],
  'google pay':['gpay'], 'gpay':['google pay'], 'insta':['instagram']
};

function findInstalledApp(request) {
  const cleaned = cleanAppRequest(request);
  if (!cleaned) return {app:null, ambiguous:false};

  const candidates = [cleaned].concat(APP_ALIASES[cleaned] || []);
  /* "play music" may mean the app "music"; "play store" is tried as is first */
  if (cleaned.startsWith('play ')) candidates.push(cleaned.slice(5));

  const tests = [
    (name, pkg, wanted) => name === wanted || pkg === wanted,
    (name, pkg, wanted) => name.startsWith(wanted),
    (name, pkg, wanted) => name.includes(wanted),
    (name, pkg, wanted) => pkg.includes(wanted)
  ];

  for (const test of tests) {
    for (const candidate of candidates) {
      const wanted = normalize(candidate);
      if (!wanted) continue;

      const found = installedApps.filter(app =>
        test(normalize(app.name), normalize(app.packageName), wanted));

      if (found.length === 1) return {app:found[0], ambiguous:false};
      if (found.length > 1) {
        return {app:null, ambiguous:true, names:found.map(app => app.name)};
      }
    }
  }

  return {app:null, ambiguous:false};
}

/* Launch app */
function launchApp(request) {
  if (!window.JarvisApps ||
      typeof window.JarvisApps.openApp !== 'function') {
    reply('Sir, app launching works from the JARVIS Android app.');
    return true;
  }

  /* Re-read on every command so newly installed apps are found */
  loadInstalledApps();

  const match = findInstalledApp(request);

  if (!match.app) {
    reply(match.ambiguous
      ? 'Sir, more than one app matched: ' + match.names.slice(0, 5).join(', ') + '. Please say the full name.'
      : 'Sir, I could not find "' + request + '" among ' + installedApps.length + ' apps.'
    );
    return true;
  }

  try {
    const accepted =
      window.JarvisApps.openApp(match.app.packageName);

    reply(accepted
      ? 'Sir, launch request sent for ' + match.app.name + '.'
      : 'Sir, Android could not start ' + match.app.name + '.'
    );

  } catch (error) {
    console.error('App launch bridge failed:', error);
    reply('Sir, app launch failed. Android bridge error.');
  }

  return true;
}

/* Device commands */
/* Wi-Fi / Bluetooth: act on commands, let questions go to the AI */
function isSwitchCommand(value) {
  if (/\?|\b(what|why|how|enti|ante|ela|enduku)\b|ఏంటి|అంటే|ఎలా|ఎందుకు/i.test(value)) {
    return false;
  }
  return value.split(/\s+/).length <= 2 ||
    /\b(open|show|settings|on|off|chey|cheyyi|cheyi|teruvu)\b|ఓపెన్|తెరువు|సెట్టింగ్|ఆన్|ఆఫ్|చేయి|చెయ్యి/i.test(value);
}

function handleDeviceCommand(text) {
  const value = String(text || '').trim();

  if (/(settings|సెట్టింగ్స్|సెట్టింగులు)/i.test(value) &&
      /(open|show|go|సెట్టింగ్స్|సెట్టింగులు|తెరువు)/i.test(value)) {
    window.location.href = 'jarvis://settings';
    return true;
  }

  if (/(wifi|wi-fi|వై.?ఫై)/i.test(value) && isSwitchCommand(value)) {
    window.location.href = 'jarvis://wifi-settings';
    return true;
  }

  if (/(bluetooth|బ్లూటూత్)/i.test(value) && isSwitchCommand(value)) {
    window.location.href = 'jarvis://bluetooth-settings';
    return true;
  }

  const hasEnglishAction =
    /\b(open|launch|start|run|play|teruvu)\b/i.test(value);

  const hasTeluguAction =
    /(ఓపెన్|తెరువు|తెరవండి|ప్రారంభించు)/i.test(value);

  const hasTeluguSuffix =
    /(చేయి|చెయ్యి|చేయండి|చెయ్యండి)$/i.test(value);

  if (hasEnglishAction || hasTeluguAction || hasTeluguSuffix) {
    const appName = cleanAppRequest(value);
    if (appName) return launchApp(value);
  }

  return false;
}

/* Memory: saved on this phone only */
function loadList(key) {
  try {
    const list = JSON.parse(localStorage.getItem(key) || '[]');
    return Array.isArray(list) ? list : [];
  } catch (error) {
    return [];
  }
}

function saveList(key, list) {
  try { localStorage.setItem(key, JSON.stringify(list)); } catch (error) {}
}

function handleMemoryCommand(text) {
  const value = String(text || '').trim().replace(/^jarvis[\s,]+/i, '');

  if (/^(forget (all|everything)|clear memory|anni marchipo|అన్నీ మర్చిపో)[.!]*$/i.test(value)) {
    saveList('jarvis_facts', []);
    saveList('jarvis_history', []);
    reply('Sir, memory cleared.');
    return true;
  }

  const match =
    value.match(/^(?:please\s+)?(?:remember(?:\s+that)?|gurthu\s?pett?uko|గుర్తు\s?పెట్టుకో)[\s:,]+(.+)$/i) ||
    value.match(/^(.+?)[\s,]+(?:gurthu\s?pett?uko|గుర్తు\s?పెట్టుకో)[.!]*$/i);

  if (match) {
    const facts = loadList('jarvis_facts');
    facts.push(match[1].slice(0, 200));
    saveList('jarvis_facts', facts.slice(-30));
    reply('Sir, I will remember that.');
    return true;
  }

  return false;
}

/* AI request */
async function askAI(text) {
  if (busy) return;

  busy = true;
  setStatus('JARVIS THINKING...');

  try {
    const response = await fetch(WORKER_URL, {
      method:'POST',
      headers:{'Content-Type':'application/json'},
      body:JSON.stringify({
        message:text,
        history:loadList('jarvis_history'),
        facts:loadList('jarvis_facts')
      })
    });

    if (!response.ok) {
      throw new Error('HTTP ' + response.status);
    }

    const data = await response.json();
    const answer =
      data.response || data.reply || data.message ||
      'Sir, I could not get a response.';

    reply(answer);

    if (data.response || data.reply || data.message) {
      saveList('jarvis_history', loadList('jarvis_history').concat(
        {role:'user', content:text.slice(0, 500)},
        {role:'assistant', content:String(answer).slice(0, 500)}
      ).slice(-10));
    }

  } catch (error) {
    console.error('AI request failed:', error);
    reply('Sir, AI connection failed. Please check your internet connection.');

  } finally {
    busy = false;
    setStatus('JARVIS ONLINE');
  }
}

/* Message handling */
function processMessage(text) {
  const value = String(text || '').trim();
  if (!value) return;

  addMessage(value, 'user');
  messageInput.value = '';

  if (handleMemoryCommand(value)) return;
  if (handleDeviceCommand(value)) return;
  askAI(value);
}

/* Voice input */
function startListening() {
  const SpeechRecognition =
    window.SpeechRecognition ||
    window.webkitSpeechRecognition;

  if (!SpeechRecognition) {
    reply('Sir, voice recognition is not supported in this browser.');
    return;
  }

  if (recognition) {
    try { recognition.stop(); } catch (error) {}
  }

  recognition = new SpeechRecognition();
  recognition.lang = document.getElementById('language').value;
  recognition.continuous = false;
  recognition.interimResults = false;
  recognition.maxAlternatives = 1;

  recognition.onstart = () => setStatus('LISTENING...');

  recognition.onresult = event => {
    processMessage(event.results[0][0].transcript);
  };

  recognition.onerror = event => {
    console.warn('Speech recognition error:', event.error);
    setStatus('JARVIS ONLINE');

    if (event.error === 'not-allowed') {
      reply('Sir, microphone permission is not available.');
    }
  };

  recognition.onend = () => {
    if (!busy) setStatus('JARVIS ONLINE');
  };

  try {
    recognition.start();
  } catch (error) {
    console.error('Could not start speech recognition:', error);
    setStatus('JARVIS ONLINE');
  }
}

/* Button events */
document.getElementById('sendBtn')
  .addEventListener('click', () => {
    processMessage(messageInput.value);
  });

messageInput.addEventListener('keydown', event => {
  if (event.key === 'Enter') {
    processMessage(messageInput.value);
  }
});

document.getElementById('micBtn')
  .addEventListener('click', startListening);

document.getElementById('stopBtn')
  .addEventListener('click', () => {
    if (recognition) {
      try { recognition.stop(); } catch (error) {}
    }

    if (window.AndroidTTS &&
        typeof window.AndroidTTS.stop === 'function') {
      try {
        window.AndroidTTS.stop();
      } catch (error) {
        console.warn(error);
      }
    }

    if ('speechSynthesis' in window) {
      window.speechSynthesis.cancel();
    }

    setStatus('JARVIS ONLINE');
  });

appsBtn.addEventListener('click', loadInstalledApps);

/* Start */
loadInstalledApps();

</script>
</body>
</html>
