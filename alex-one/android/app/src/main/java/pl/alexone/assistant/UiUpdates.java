package pl.alexone.assistant;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.PackageInfo;
import android.content.pm.Signature;
import android.util.AtomicFile;
import android.util.Base64;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.security.cert.CertificateFactory;
import java.security.PublicKey;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.regex.*;

final class UiUpdates {
 interface Status {void send(String state,String version,String message);}
 private static final String URL="https://github.com/danydevito111990-sys/danydevito111990-sys.github.io/releases/download/alex-one-latest/ALEX_UI.json";
 private static final int LIMIT=4000000;
 private final Context ctx;
 private final AtomicFile stored;
 private final ExecutorService exec=Executors.newSingleThreadExecutor();
 private Bundle pending;
 private final byte[] factory;
 private final String baseVersion;
 private static final class Bundle{String version;byte[] html,raw;int minNative;}
 UiUpdates(Context c){ctx=c;stored=new AtomicFile(new File(c.getFilesDir(),"alex-ui-signed.json"));try(InputStream in=c.getAssets().open("index.html")){factory=read(in);baseVersion=version(factory);}catch(Exception e){throw new IllegalStateException(e);}}
 private static byte[] read(InputStream in)throws Exception{ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(o.size()+n>LIMIT)throw new IOException("Za duży plik");o.write(b,0,n);}return o.toByteArray();}
 private static String version(byte[] html)throws Exception{Matcher m=Pattern.compile("name=\"app-version\" content=\"([0-9]+(?:\\.[0-9]+){1,3})\"").matcher(new String(html,StandardCharsets.UTF_8));if(!m.find())throw new IOException("Brak wersji");return m.group(1);}
 private static int cmp(String a,String b){String[] x=a.split("\\."),y=b.split("\\.");for(int i=0;i<Math.max(x.length,y.length);i++){int p=i<x.length?Integer.parseInt(x[i]):0,q=i<y.length?Integer.parseInt(y[i]):0;if(p!=q)return Integer.compare(p,q);}return 0;}
 private int nativeVersion()throws Exception{return ctx.getPackageManager().getPackageInfo(ctx.getPackageName(),0).versionCode;}
 private Bundle verify(byte[] raw)throws Exception{JSONObject j=new JSONObject(new String(raw,StandardCharsets.UTF_8));Bundle b=new Bundle();b.raw=raw;b.version=j.getString("version");b.minNative=j.getInt("minNative");b.html=Base64.decode(j.getString("html"),Base64.DEFAULT);if(!version(b.html).equals(b.version)||b.minNative<7)throw new SecurityException("Niepoprawna wersja");byte[] sig=Base64.decode(j.getString("signature"),Base64.DEFAULT);PackageManager pm=ctx.getPackageManager();PackageInfo info=pm.getPackageInfo(ctx.getPackageName(),android.os.Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES);Signature[] certs=android.os.Build.VERSION.SDK_INT>=28?info.signingInfo.getApkContentsSigners():info.signatures;boolean valid=false;for(Signature c:certs){PublicKey key=CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(c.toByteArray())).getPublicKey();String alg=key.getAlgorithm().equalsIgnoreCase("RSA")?"SHA256withRSA":"SHA256withECDSA";java.security.Signature verifier=java.security.Signature.getInstance(alg);verifier.initVerify(key);verifier.update((b.minNative+"\n"+b.version+"\n").getBytes(StandardCharsets.UTF_8));verifier.update(b.html);if(verifier.verify(sig)){valid=true;break;}}if(!valid)throw new SecurityException("Nieprawidłowy podpis");return b;}
 byte[] load(){try{Bundle b=verify(stored.readFully());if(b.minNative<=nativeVersion()&&cmp(b.version,baseVersion)>=0)return b.html;}catch(Exception ignored){}return factory;}
 private byte[] download()throws Exception{URL u=new URL(URL+"?t="+System.currentTimeMillis());for(int i=0;i<6;i++){if(!"https".equals(u.getProtocol())||!(u.getHost().equals("github.com")||u.getHost().endsWith(".githubusercontent.com")))throw new SecurityException("Niedozwolony serwer");HttpURLConnection c=(HttpURLConnection)u.openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(20000);c.setRequestProperty("Accept","application/octet-stream");try{int code=c.getResponseCode();if(code>=300&&code<400){String loc=c.getHeaderField("Location");if(loc==null)throw new IOException();u=new URL(u,loc);continue;}if(code!=200)throw new IOException("HTTP "+code);try(InputStream in=c.getInputStream()){return read(in);}}finally{c.disconnect();}}throw new IOException("Za dużo przekierowań");}
 void check(String current,Status cb){exec.execute(()->{pending=null;try{Bundle b=verify(download());if(b.minNative>nativeVersion()){cb.send("native",b.version,"To wydanie wymaga aktualizacji natywnej Androida.");return;}if(cmp(b.version,version(load()))>0){pending=b;cb.send("available",b.version,"Dostępna aktualizacja wewnętrzna.");}else cb.send("current",version(load()),"Masz aktualną wersję.");}catch(Exception e){cb.send("error","","Nie udało się sprawdzić podpisanej aktualizacji.");}});}
 void apply(Status cb){exec.execute(()->{FileOutputStream stream=null;try{Bundle b=pending;if(b==null||b.minNative>nativeVersion()||cmp(b.version,version(load()))<=0)throw new IOException();stream=stored.startWrite();stream.write(b.raw);stored.finishWrite(stream);stream=null;pending=null;cb.send("installed",b.version,"Aktualizacja zakończona.");}catch(Exception e){if(stream!=null)stored.failWrite(stream);cb.send("error","","Nie udało się zapisać aktualizacji. Poprzednia wersja pozostaje dostępna.");}});}
}
