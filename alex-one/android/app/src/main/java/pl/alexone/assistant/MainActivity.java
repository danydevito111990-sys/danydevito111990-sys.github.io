package pl.alexone.assistant;
import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.*;
import android.speech.tts.TextToSpeech;
import android.webkit.*;
import android.widget.Toast;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Locale;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
 private WebView web;
 private SpeechRecognizer recognizer;
 private TextToSpeech tts;
 private boolean ttsReady=false,active=false; private String pendingSpeech=null;
 private int session=0, serial=0;
 private final Handler h=new Handler(Looper.getMainLooper());
 private ValueCallback<Uri[]> chooser;
 private String exportData;
 private static final String LOCAL="https://appassets.androidplatform.net/alex-one/index.html";
 private static final String LEGACY="file:///android_asset/index.html";
 private UiUpdates updates;
 private android.content.SharedPreferences migration;
 private volatile byte[] pageBytes;
 private boolean migrating=false;
 private static final String DOWNLOAD="https://github.com/danydevito111990-sys/danydevito111990-sys.github.io/releases/download/alex-one-latest/ALEX_ONE.apk";
 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().setStatusBarColor(0xff071526);getWindow().setNavigationBarColor(0xff071526);
  web=new WebView(this);
  android.widget.FrameLayout root=new android.widget.FrameLayout(this);root.setBackgroundColor(0xff071526);root.addView(web,new android.widget.FrameLayout.LayoutParams(-1,-1));setContentView(root);
  if(android.os.Build.VERSION.SDK_INT>=30){getWindow().setDecorFitsSystemWindows(false);root.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());android.graphics.Insets ime=insets.getInsets(android.view.WindowInsets.Type.ime());v.setPadding(bars.left,bars.top,bars.right,Math.max(bars.bottom,ime.bottom));return insets;});root.requestApplyInsets();}
  WebSettings w=web.getSettings();w.setJavaScriptEnabled(true);w.setDomStorageEnabled(true);w.setAllowFileAccess(false);w.setAllowContentAccess(true);w.setAllowFileAccessFromFileURLs(false);w.setAllowUniversalAccessFromFileURLs(false);w.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  migration=getSharedPreferences("alex-ui-migration",MODE_PRIVATE);
  updates=new UiUpdates(this);
  pageBytes=updates.load();
  web.addJavascriptInterface(new Bridge(),"AlexNative");
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){String u=r.getUrl().toString();return !u.equals(LOCAL)&&!(migrating&&u.equals(LEGACY));}
   @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){String u=r.getUrl().toString();if(u.equals(LOCAL)&&r.isForMainFrame()){java.util.Map<String,String> headers=new java.util.HashMap<>();headers.put("Cache-Control","no-store");headers.put("Content-Security-Policy","default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src data:; connect-src 'none'; object-src 'none'; frame-src 'none'; base-uri 'none'; form-action 'none'");return new WebResourceResponse("text/html","UTF-8",200,"OK",headers,new java.io.ByteArrayInputStream(pageBytes));}return new WebResourceResponse("text/plain","UTF-8",404,"Not Found",null,new java.io.ByteArrayInputStream(new byte[0]));}
   @Override public void onPageFinished(WebView v,String url){if(migrating&&LEGACY.equals(url)){v.evaluateJavascript("(function(){try{var o={};['alexone-v01','alexone-auto-brief','alexone-brief-day'].forEach(function(k){var x=localStorage.getItem(k);if(x!==null)o[k]=x});AlexNative.migrate(JSON.stringify(o))}catch(e){AlexNative.migrationError()}})()",null);}}
  });
  web.setWebChromeClient(new WebChromeClient(){@Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> c,FileChooserParams p){if(chooser!=null)chooser.onReceiveValue(null);chooser=c;try{startActivityForResult(p.createIntent(),82);return true;}catch(Exception e){chooser=null;c.onReceiveValue(null);return true;}}});
  tts=new TextToSpeech(this,status->{if(status==TextToSpeech.SUCCESS){ttsReady=tts.setLanguage(new Locale("pl","PL"))>=0;if(ttsReady&&pendingSpeech!=null){tts.speak(pendingSpeech,TextToSpeech.QUEUE_FLUSH,null,"alex");pendingSpeech=null;}}});
  migrating=!migration.getBoolean("done",false)&&!migration.contains("snapshot");
  web.loadUrl(migrating?LEGACY:LOCAL);
 }
 private void js(String s){if(web!=null)web.evaluateJavascript(s,null);}
 private void emit(int sid,String type,String value){js("window.__alexNativeSpeech && window.__alexNativeSpeech("+sid+","+JSONObject.quote(type)+","+JSONObject.quote(value)+")");}
 private void end(int sid){if(sid!=session||!active)return;active=false;emit(sid,"end","");}
 private void destroyRecognizer(){if(recognizer!=null){recognizer.destroy();recognizer=null;}}
 private void startSpeech(int sid){pendingSpeech=null;if(tts!=null)tts.stop();if(active){emit(sid,"error","busy");emit(sid,"end","");return;}session=sid;active=true;int token=++serial;
  if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},81);return;}begin(sid,token);}
 private void begin(int sid,int token){
  if(!active||sid!=session||token!=serial)return;
  if(!SpeechRecognizer.isRecognitionAvailable(this)){emit(sid,"error","service-not-allowed");end(sid);return;}
  destroyRecognizer();recognizer=SpeechRecognizer.createSpeechRecognizer(this);
  recognizer.setRecognitionListener(new RecognitionListener(){
   public void onReadyForSpeech(Bundle p){} public void onBeginningOfSpeech(){} public void onRmsChanged(float v){} public void onBufferReceived(byte[] v){} public void onEndOfSpeech(){} public void onEvent(int e,Bundle p){}
   public void onPartialResults(Bundle b){if(active&&token==serial){ArrayList<String> a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(a!=null&&!a.isEmpty())emit(sid,"partial",a.get(0));}}
   public void onResults(Bundle b){if(!active||token!=serial)return;ArrayList<String>a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(a!=null&&!a.isEmpty())emit(sid,"final",a.get(0));end(sid);}
   public void onError(int e){if(!active||token!=serial)return;String code=e==SpeechRecognizer.ERROR_NO_MATCH||e==SpeechRecognizer.ERROR_SPEECH_TIMEOUT?"no-speech":e==SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS?"not-allowed":"recognition-error-"+e;emit(sid,"error",code);end(sid);}
  });
  Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"pl-PL");i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true);i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1);
  try{recognizer.startListening(i);}catch(Exception e){emit(sid,"error","not-allowed");end(sid);}
 }
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==81&&active){if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)begin(session,serial);else{emit(session,"error","not-allowed");end(session);}}}
 private void updateStatus(String state,String version,String message){js("window.__alexUpdateStatus&&window.__alexUpdateStatus("+JSONObject.quote(state)+","+JSONObject.quote(version)+","+JSONObject.quote(message)+")");}
 public class Bridge{
  @JavascriptInterface public void migrate(String snapshot){runOnUiThread(()->{if(!migrating)return;try{new JSONObject(snapshot);if(!migration.edit().putString("snapshot",snapshot).commit())throw new Exception();migrating=false;web.loadUrl(LOCAL);}catch(Exception e){Toast.makeText(MainActivity.this,"Nie udało się przenieść danych. Uruchom aplikację ponownie.",Toast.LENGTH_LONG).show();}});}
  @JavascriptInterface public void migrationError(){runOnUiThread(()->Toast.makeText(MainActivity.this,"Nie udało się odczytać starej bazy. Dane nie zostały usunięte.",Toast.LENGTH_LONG).show());}
  @JavascriptInterface public String migrationData(){return migration.getString("snapshot","{}");}
  @JavascriptInterface public void migrationDone(){if(!migrating)migration.edit().putBoolean("done",true).remove("snapshot").commit();}
  @JavascriptInterface public void checkUi(String version){runOnUiThread(()->updates.check(version,(state,ver,msg)->runOnUiThread(()->updateStatus(state,ver,msg))));}
  @JavascriptInterface public void applyUi(){runOnUiThread(()->{if(active){updateStatus("error","","Zakończ dyktowanie.");return;}updates.apply((state,ver,msg)->runOnUiThread(()->{if("installed".equals(state)){pageBytes=updates.load();web.loadUrl(LOCAL);}else updateStatus(state,ver,msg);}));});}
  @JavascriptInterface public void start(int sid){runOnUiThread(()->startSpeech(sid));}
  @JavascriptInterface public void stop(int sid){runOnUiThread(()->{if(!active||sid!=session)return;if(recognizer!=null)try{recognizer.stopListening();}catch(Exception ignored){}h.postDelayed(()->{if(active&&session==sid){if(recognizer!=null)recognizer.cancel();end(sid);}},2500);});}
  @JavascriptInterface public void abort(int sid){runOnUiThread(()->{if(active&&session==sid){active=false;++serial;if(recognizer!=null)recognizer.cancel();emit(sid,"end","");}});}
  @JavascriptInterface public void speak(String text){runOnUiThread(()->{if(ttsReady)tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"alex");else{pendingSpeech=text;Toast.makeText(MainActivity.this,"Oczekiwanie na polski głos systemowy",Toast.LENGTH_SHORT).show();}});}
  @JavascriptInterface public void download(){runOnUiThread(()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(DOWNLOAD)));}catch(Exception ignored){}});}
  @JavascriptInterface public void exportJson(String data){runOnUiThread(()->{exportData=data;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/json");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"alex-one-kopia.json");startActivityForResult(i,83);});}
 }
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==82&&chooser!=null){chooser.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(c,d));chooser=null;}if(r==83){if(c==RESULT_OK&&d!=null&&exportData!=null)try(java.io.OutputStream o=getContentResolver().openOutputStream(d.getData())){o.write(exportData.getBytes(StandardCharsets.UTF_8));Toast.makeText(this,"Zapisano kopię",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"Błąd zapisu",Toast.LENGTH_SHORT).show();}exportData=null;}}
 @Override protected void onPause(){super.onPause();if(active){int sid=session;active=false;++serial;if(recognizer!=null)recognizer.cancel();emit(sid,"error","aborted");emit(sid,"end","");}}
 @Override protected void onDestroy(){destroyRecognizer();if(tts!=null)tts.shutdown();if(web!=null){web.removeJavascriptInterface("AlexNative");web.destroy();web=null;}super.onDestroy();}
}
