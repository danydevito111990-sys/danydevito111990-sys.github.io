package pl.backuppro;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.io.*;

public class UpdateActivity extends Activity {
 static final int PICK=91;
 static final String RELEASE_URL="https://danydevito111990-sys.github.io/backup-pro/updates/";
 TextView status; Button choose; boolean busy=false;
 TextView label(String t,int size){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(0xffeff6ff);v.setPadding(0,12,0,12);return v;}
 Button button(String t,Runnable r){Button b=new Button(this);b.setText(t);b.setAllCaps(false);b.setOnClickListener(v->r.run());return b;}
 @Override public void onCreate(Bundle b){super.onCreate(b);ScrollView sv=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(24,24,24,24);root.setBackgroundColor(0xff101a2b);sv.addView(root);setContentView(sv);
 if(Build.VERSION.SDK_INT>=30)root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars());v.setPadding(24+a.left,24+a.top,24+a.right,24+a.bottom);return i;});
 root.addView(button("Powrót",()->{if(!busy)finish();}));root.addView(label("Centrum aktualizacji",25));
 try{PackageInfo own=getPackageManager().getPackageInfo(getPackageName(),0);root.addView(label("Zainstalowana wersja: "+own.versionName,18));}catch(Exception e){root.addView(label("Nie udało się odczytać wersji.",15));}
 root.addView(label("Kanał: "+(getPackageName().endsWith(".test")?"TEST (osobny pakiet)":"PRODUKCYJNY"),14));
 root.addView(label("Kopie danych działają offline. Sprawdzanie nowych wydań otwiera przeglądarkę. Aktualizacja wymaga tego samego pakietu i podpisu oraz wyższego numeru wersji.",15));
 root.addView(button("Sprawdź dostępne aktualizacje",()->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(RELEASE_URL)));}catch(Exception e){status.setText("Otwórz w przeglądarce: "+RELEASE_URL);}}));
 choose=button("Sprawdź pobrany plik APK",()->{if(!busy){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_LOCAL_ONLY,true);startActivityForResult(i,PICK);}});root.addView(choose);
 status=label("Nie wybrano aktualizacji.",14);root.addView(status);
 root.addView(label("Instalację zatwierdza Android. Jeśli Play Protect zablokuje plik, nie instaluj go. Nie odinstalowuj obecnej wersji, by obejść konflikt podpisów.",13));}
 long version(PackageInfo p){return Build.VERSION.SDK_INT>=28?p.getLongVersionCode():p.versionCode;}
 @SuppressWarnings("deprecation") Signature[] signatures(PackageInfo p){return Build.VERSION.SDK_INT>=28?(p.signingInfo==null?null:p.signingInfo.getApkContentsSigners()):p.signatures;}
 boolean same(Signature[] a,Signature[] b){return a!=null&&b!=null&&a.length>0&&a.length==b.length&&new HashSet<>(Arrays.asList(a)).equals(new HashSet<>(Arrays.asList(b)));}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r!=PICK||c!=RESULT_OK||d==null||d.getData()==null)return;verify(d.getData());}
 void verify(Uri uri){busy=true;choose.setEnabled(false);status.setText("Sprawdzanie pakietu i podpisu...");
 new Thread(()->{File temp=null;String msg;boolean valid=false;try{temp=File.createTempFile("bpro-update-", ".apk",getCacheDir());
 try(InputStream in=getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(temp)){if(in==null)throw new IOException("Brak dostępu");byte[] b=new byte[65536];int n;long size=0;while((n=in.read(b))!=-1){size+=n;if(size>64L*1024*1024)throw new IOException("Limit pliku 64 MB");out.write(b,0,n);}}
 PackageManager pm=getPackageManager();int flags=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
 PackageInfo own=pm.getPackageInfo(getPackageName(),flags), candidate=pm.getPackageArchiveInfo(temp.getAbsolutePath(),flags);
 if(candidate==null)throw new IOException("Nieprawidłowy APK");if(!getPackageName().equals(candidate.packageName))throw new IOException("Inny identyfikator pakietu");
 if(!same(signatures(own),signatures(candidate)))throw new IOException("Inny podpis. Aktualizacja odrzucona.");
 if(version(candidate)<=version(own))throw new IOException("To nie jest nowsza wersja.");
 msg="Zgodny pakiet i certyfikat, wersja "+candidate.versionName+". Android zweryfikuje plik ponownie podczas instalacji.";valid=true;
 }catch(Exception e){msg="Odrzucono plik: "+(e instanceof IOException?e.getMessage():e.getClass().getSimpleName());}finally{if(temp!=null)temp.delete();}
 final boolean ok=valid;final String result=msg;runOnUiThread(()->{if(isFinishing()||isDestroyed())return;busy=false;choose.setEnabled(true);status.setText(result);if(ok)new AlertDialog.Builder(this).setTitle("Nowsza wersja").setMessage(result+"\n\nPrzejść do instalatora Androida?").setNegativeButton("Anuluj",null).setPositiveButton("Instalator Androida",(dialog,w)->{try{Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(uri,"application/vnd.android.package-archive");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(i);status.setText("Przekazano plik do instalatora Androida. Potwierdź aktualizację.");}catch(Exception e){status.setText("Otwórz zweryfikowany APK w systemowym menedżerze plików. Nie wyłączaj Play Protect.");}}).show();});}).start();}
}