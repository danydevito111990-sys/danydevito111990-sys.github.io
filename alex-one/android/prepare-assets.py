from pathlib import Path
src=Path(__file__).resolve().parents[1]/'index.html'
html=src.read_text(encoding='utf-8')
polyfill="""<script>
(function(){if(!window.AlexNative)return;let next=0, sessions={};
class NativeRecognition{constructor(){this.sid=0;}start(){this.sid=++next;sessions[this.sid]=this;AlexNative.start(this.sid)}stop(){AlexNative.stop(this.sid)}abort(){AlexNative.abort(this.sid)}}
window.SpeechRecognition=NativeRecognition;window.webkitSpeechRecognition=NativeRecognition;
window.__alexNativeSpeech=(sid,kind,t)=>{const r=sessions[sid];if(!r)return;if(kind==='end'){delete sessions[sid];r.onend?.();}else if(kind==='error'){r.onerror?.({error:t});}else{const row=[{transcript:t}];row.isFinal=kind==='final';r.onresult?.({results:[row],resultIndex:0});}};
})();
</script>"""
html=html.replace('<script>',polyfill+'<script>',1)
html=html.replace("function speak(t){","function speak(t){if(window.AlexNative){AlexNative.speak(t);return;}",1)
html=html.replace("function backup(){","function backup(){if(window.AlexNative){AlexNative.exportJson(JSON.stringify(db,null,2));return;}",1)
html=html.replace("async function checkUpdates(silent=false){","async function checkUpdates(silent=false){if(window.AlexNative){if(location.protocol==='file:')return;if(updating)return;updating=true;silentUpdate=silent;updateText('Sprawdzam aktualizacje…');AlexNative.checkUi(APP_VERSION);return;}",1)
html=html.replace("async function installApp(){","async function installApp(){if(window.AlexNative){toast('To jest aplikacja Android.');return;}",1)
html=html.replace("const standalone=matchMedia", "const standalone=!!window.AlexNative||matchMedia",1)
html=html.replace("Nie wymaga ponownej instalacji PWA.","APK aktualizujesz instalatorem z tym samym podpisem. Nie odinstalowuj aplikacji.")
html=html.replace("Aplikacja sprawdza nowe wydania również przy uruchomieniu.","Sprawdź aktualny instalator w panelu.")
out=Path(__file__).resolve().parent/'app/src/main/assets/index.html'
out.parent.mkdir(parents=True,exist_ok=True)
out.write_text(html,encoding='utf-8')

from shutil import copyfile
copyfile(src.parent/'alex-portrait.webp',out.parent/'alex-portrait.webp')
# Embed portrait into native HTML so the asset is available even with file access disabled.
import base64
html=html.replace("url('./alex-portrait.webp')",'url(data:image/webp;base64,'+base64.b64encode((src.parent/'alex-portrait.webp').read_bytes()).decode()+')')
out.write_text(html,encoding='utf-8')

html=html.replace("async function applyUpdate(){","async function applyUpdate(){if(window.AlexNative){if(updating||!latestRelease)return;if(voiceMode==='dict'||desired==='dict'){toast('Najpierw zakończ dyktowanie.');return}save();updating=true;updateText('Aktualizuję w aplikacji…');AlexNative.applyUi();return;}",1)
html=html.replace("<script>", """<script>
if(window.AlexNative&&location.protocol==='https:'){try{const migrated=JSON.parse(AlexNative.migrationData());for(const k of Object.keys(migrated)){if(localStorage.getItem(k)===null)localStorage.setItem(k,migrated[k]);}AlexNative.migrationDone()}catch(e){console.error('Migration retained for retry')}}
</script><script>""",1)
html=html.replace("</script></body></html>", """window.__alexUpdateStatus=function(state,ver,message){updating=false;silentUpdate=false;latestSeen=ver||latestSeen;latestRelease=state==='available'?ver:null;updateText(message);refreshReleaseUI();if(state==='native')toast(message)};
</script></body></html>""")
html=html.replace("APK aktualizujesz instalatorem z tym samym podpisem. Nie odinstalowuj aplikacji.","Aktualizacje interfejsu instalują się wewnątrz aplikacji, z zachowaniem danych.")
html=html.replace("Sprawdź aktualny instalator w panelu.","Sprawdź i zastosuj aktualizację w tym panelu.")
html=html.replace("if(window.AlexNative&&briefingPref())","if(window.AlexNative&&location.protocol==='https:'&&briefingPref())")
# No remote assets are needed in the native UI.
out.write_text(html,encoding='utf-8')
