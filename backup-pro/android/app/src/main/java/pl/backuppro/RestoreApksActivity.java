package pl.backuppro;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.io.*;

public class RestoreApksActivity extends Activity {
 static final int PICK=71, ALLOW=72;
 final String callbackAction="pl.backuppro.INSTALL_RESULT."+UUID.randomUUID();
 final ArrayList<Uri> files=new ArrayList<>();
 TextView status, listing; Button pick, install, confirm; Intent pendingConfirmation; boolean busy=false;
 BroadcastReceiver receiver=new BroadcastReceiver(){
  @Override public void onReceive(Context context,Intent intent){
   if(!callbackAction.equals(intent.getAction()))return;
   int result=intent.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);
   if(result==PackageInstaller.STATUS_PENDING_USER_ACTION){
    if(Build.VERSION.SDK_INT>=33)pendingConfirmation=intent.getParcelableExtra(Intent.EXTRA_INTENT,Intent.class);
    else pendingConfirmation=intent.getParcelableExtra(Intent.EXTRA_INTENT);
    status.setText("Android wymaga potwierdzenia instalacji.");
    confirm.setVisibility(pendingConfirmation==null?View.GONE:View.VISIBLE);
   }else{
    pendingConfirmation=null;confirm.setVisibility(View.GONE);busy=false;refresh();
    status.setText(result==PackageInstaller.STATUS_SUCCESS?"Aplikacja zainstalowana. Jej prywatne dane nie zostały przywrócone.":"Instalacja nieudana lub anulowana. Kod Androida: "+result);
   }
  }
 };
 TextView label(String t,int size){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(0xffeff6ff);v.setPadding(0,12,0,12);return v;}
 Button button(String t,Runnable r){Button b=new Button(this);b.setText(t);b.setAllCaps(false);b.setOnClickListener(v->r.run());return b;}
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
 ScrollView sv=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(24,24,24,24);root.setBackgroundColor(0xff101a2b);sv.addView(root);setContentView(sv);
 if(Build.VERSION.SDK_INT>=30)root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars());v.setPadding(24+a.left,24+a.top,24+a.right,24+a.bottom);return i;});
 root.addView(button("Powrót",()->{if(!busy)finish();}));root.addView(label("Przywróć aplikację",25));
 root.addView(label("Rozpakuj zweryfikowaną kopię ZIP. Wybierz wszystkie pliki APK z jednego katalogu apps/nazwa.pakietu. Nie łącz plików różnych aplikacji. Android sprawdza pakiety i podpisy; instalacja wymaga zgody.",15));
 pick=button("Wybierz pliki APK",()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);startActivityForResult(i,PICK);});root.addView(pick);
 listing=label("Nie wybrano plików.",14);root.addView(listing);
 install=button("Przygotuj instalację",()->begin());root.addView(install);
 confirm=button("Potwierdź w instalatorze Androida",()->{Intent i=pendingConfirmation;if(i!=null){try{startActivity(i);confirm.setVisibility(View.GONE);}catch(Exception e){status.setText("Nie udało się otworzyć instalatora. Sprawdź ustawienia Androida.");}}});confirm.setVisibility(View.GONE);root.addView(confirm);
 status=label("Gotowe.",14);root.addView(status);
 if(Build.VERSION.SDK_INT>=33)registerReceiver(receiver,new IntentFilter(callbackAction),Context.RECEIVER_NOT_EXPORTED);
 else registerReceiver(receiver,new IntentFilter(callbackAction));
 refresh();}
 String name(Uri u){try(Cursor c=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())return c.getString(0);}catch(Exception e){}return "";}
 void refresh(){StringBuilder s=new StringBuilder();for(Uri u:files)s.append(name(u)).append("\n");listing.setText(files.isEmpty()?"Nie wybrano plików.":s.toString());pick.setEnabled(!busy);install.setEnabled(!busy&&!files.isEmpty());}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==ALLOW){status.setText(getPackageManager().canRequestPackageInstalls()?"Zgoda przyznana. Ponownie wybierz Przygotuj instalację.":"Nie przyznano zgody na instalację.");return;}if(r!=PICK||c!=RESULT_OK||d==null)return;files.clear();LinkedHashSet<Uri> unique=new LinkedHashSet<>();if(d.getClipData()!=null)for(int j=0;j<d.getClipData().getItemCount();j++)unique.add(d.getClipData().getItemAt(j).getUri());else if(d.getData()!=null)unique.add(d.getData());for(Uri u:unique){String n=name(u);if(n==null||!n.toLowerCase(Locale.ROOT).endsWith(".apk")){status.setText("Wybierz wyłącznie pliki .apk.");files.clear();refresh();return;}files.add(u);}refresh();status.setText("Wybrano "+files.size()+" plików. Wybierz Przygotuj instalację.");}
 void begin(){if(busy||files.isEmpty())return;if(!getPackageManager().canRequestPackageInstalls()){new AlertDialog.Builder(this).setTitle("Zgoda systemowa").setMessage("Android musi zezwolić BACKUP PRO na instalację aplikacji z plików. Możesz wyłączyć to uprawnienie po odzyskaniu aplikacji.").setNegativeButton("Anuluj",null).setPositiveButton("Ustawienia",(d,w)->startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())),ALLOW)).show();return;}
 new AlertDialog.Builder(this).setTitle("Instalacja jednego pakietu").setMessage("Wybrane pliki muszą pochodzić z jednej zaufanej aplikacji. Android wyświetli nazwę aplikacji i poprosi o ostateczne potwierdzenie.").setNegativeButton("Anuluj",null).setPositiveButton("Przygotuj",(d,w)->stage()).show();}
 void stage(){busy=true;refresh();status.setText("Przygotowywanie plików APK...");final ArrayList<Uri> chosen=new ArrayList<>(files);new Thread(()->{
 PackageInstaller pi=getPackageManager().getPackageInstaller();int id=-1;boolean committed=false;
 try{PackageInstaller.SessionParams params=new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
 if(Build.VERSION.SDK_INT>=31)params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED);
 id=pi.createSession(params);try(PackageInstaller.Session session=pi.openSession(id)){int n=0;for(Uri u:chosen){try(InputStream in=getContentResolver().openInputStream(u);OutputStream out=session.openWrite("part-"+(++n)+".apk",0,-1)){if(in==null)throw new IOException("Brak pliku");byte[] b=new byte[65536];int k;while((k=in.read(b))!=-1)out.write(b,0,k);session.fsync(out);}}
 Intent result=new Intent(callbackAction).setPackage(getPackageName());int flags=PendingIntent.FLAG_UPDATE_CURRENT;if(Build.VERSION.SDK_INT>=31)flags|=PendingIntent.FLAG_MUTABLE;
 PendingIntent pending=PendingIntent.getBroadcast(this,id,result,flags);session.commit(pending.getIntentSender());committed=true;}
 }catch(Exception e){if(id>=0&&!committed)try{pi.abandonSession(id);}catch(Exception ignored){}runOnUiThread(()->{busy=false;refresh();status.setText("Nie można przygotować instalacji: "+e.getClass().getSimpleName());});}
 }).start();}
 @Override public void onBackPressed(){if(!busy)super.onBackPressed();else Toast.makeText(this,"Zakończ instalację lub anuluj w instalatorze Androida.",Toast.LENGTH_SHORT).show();}
 @Override protected void onDestroy(){unregisterReceiver(receiver);super.onDestroy();}
}