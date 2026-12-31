package app.rimthan.farm;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import org.json.JSONObject;

public class FarmUpdater extends Activity {
 private static final String ROOT="https://raw.githubusercontent.com/Phutthipong2539/farm-game/release/";
 private boolean checked;
 private boolean busy;
 private boolean verifiedUpdateReady;
 @Override protected void onStart(){super.onStart();if(!checked){checked=true;new Thread(this::check).start();}}
 private void check(){try{
  JSONObject j=new JSONObject(new String(read(ROOT+"version.json",4096),java.nio.charset.StandardCharsets.UTF_8));
  String name=j.getString("apk"), sha=j.getString("sha256");int code=j.getInt("versionCode");
  if(code>installed()&&name.matches("farm-game-[0-9]+[.][0-9]+-dev[.]apk")&&sha.matches("[0-9a-f]{64}"))runOnUiThread(()->{
   if(alive()){fx("button.ogg");offer("มีเกมรุ่นใหม่", "พบรุ่น "+j.optString("versionName",String.valueOf(code))+" ติดตั้งทับแอปเดิมโดยไม่ต้องถอนการติดตั้ง", "ดาวน์โหลดอัปเดตเกมรุ่นใหม่",()->download(name,sha,code));}
  });
 }catch(Exception ignored){}}
 private boolean alive(){return !isFinishing()&&!isDestroyed();}
 private long installed()throws Exception{PackageInfo i=getPackageManager().getPackageInfo(getPackageName(),0);return version(i);}
 private long version(PackageInfo i){return Build.VERSION.SDK_INT>=28?i.getLongVersionCode():i.versionCode;}
 void fx(String asset){}
 private void offer(String title,String message,String action,Runnable r){
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);int pad=Math.round(20*getResources().getDisplayMetrics().density);box.setPadding(pad,pad,pad,pad);
  TextView text=new TextView(this);text.setText(message);text.setTextSize(17);box.addView(text);
  Button yes=new Button(this);yes.setText(action);yes.setContentDescription(action);yes.setSoundEffectsEnabled(false);yes.setFilterTouchesWhenObscured(true);yes.setMinimumHeight(Math.round(56*getResources().getDisplayMetrics().density));box.addView(yes);
  Button later=new Button(this);later.setText("ไว้ทีหลัง");later.setContentDescription("ไว้ทีหลัง");later.setSoundEffectsEnabled(false);later.setFilterTouchesWhenObscured(true);box.addView(later);
  AlertDialog dialog=new AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setTitle(title).setView(box).create();box.setBackgroundColor(android.graphics.Color.BLACK);if(dialog.getWindow()!=null)dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.BLACK));yes.setOnClickListener(v->{fx("button.ogg");dialog.dismiss();r.run();});later.setOnClickListener(v->{fx("button.ogg");dialog.dismiss();});dialog.show();
 }
 private static HttpURLConnection connect(String url)throws Exception{
  HttpURLConnection h=(HttpURLConnection)new URL(url).openConnection();h.setInstanceFollowRedirects(false);h.setConnectTimeout(12000);h.setReadTimeout(20000);h.setUseCaches(false);
  if(h.getResponseCode()!=200){h.disconnect();throw new IOException("Download unavailable");}return h;
 }
 private static byte[] read(String url,int limit)throws Exception{
  HttpURLConnection h=connect(url);try(InputStream in=h.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[1024];for(int k;(k=in.read(b))!=-1;){if(out.size()+k>limit)throw new IOException("Too large");out.write(b,0,k);}return out.toByteArray();}finally{h.disconnect();}
 }
 private void download(String name,String expected,int code){if(busy)return;verifiedUpdateReady=false;busy=true;Toast.makeText(this,"กำลังดาวน์โหลดอัปเดต",Toast.LENGTH_LONG).show();new Thread(()->{
  File tmp=new File(getCacheDir(),"farm-update.tmp"), apk=new File(getCacheDir(),"farm-update.apk");
  try{
   MessageDigest digest=MessageDigest.getInstance("SHA-256");HttpURLConnection h=connect(ROOT+name);
   try(InputStream in=h.getInputStream();FileOutputStream out=new FileOutputStream(tmp)){byte[] b=new byte[32768];long size=0;for(int k;(k=in.read(b))!=-1;){size+=k;if(size>64L*1024*1024)throw new IOException("Too large");digest.update(b,0,k);out.write(b,0,k);}}finally{h.disconnect();}
   StringBuilder hex=new StringBuilder();for(byte b:digest.digest())hex.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
   int flags=Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;
   PackageInfo next=getPackageManager().getPackageArchiveInfo(tmp.getPath(),flags), current=getPackageManager().getPackageInfo(getPackageName(),flags);
   if(!expected.contentEquals(hex)||next==null||!getPackageName().equals(next.packageName)||version(next)!=code||version(next)<=version(current)||!sameSigner(next,current)||!tmp.renameTo(apk))throw new IOException("Invalid update");
   runOnUiThread(()->{busy=false;verifiedUpdateReady=true;if(alive()){fx("button.ogg");confirmInstall();}});
  }catch(Exception e){tmp.delete();runOnUiThread(()->{busy=false;if(alive()){fx("button.ogg");Toast.makeText(this,"ดาวน์โหลดหรือตรวจสอบอัปเดตไม่สำเร็จ",Toast.LENGTH_LONG).show();}});}
 }).start();}
 private boolean sameSigner(PackageInfo a,PackageInfo b){
  Signature[] x=Build.VERSION.SDK_INT>=28?(a.signingInfo==null?null:a.signingInfo.getApkContentsSigners()):a.signatures;
  Signature[] y=Build.VERSION.SDK_INT>=28?(b.signingInfo==null?null:b.signingInfo.getApkContentsSigners()):b.signatures;
  return x!=null&&x.length==1&&y!=null&&y.length==1&&x[0].equals(y[0]);
 }
 private void confirmInstall(){
  if(!verifiedUpdateReady||busy||!alive())return;
  if(!getPackageManager().canRequestPackageInstalls())offer("ต้องอนุญาตการติดตั้ง", "เปิดอนุญาตจากแหล่งนี้สำหรับ KK Farm Thailand แล้วกลับมาที่เกม", "เปิดการตั้งค่าอนุญาตติดตั้ง",()->startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())),601));
  else offer("ดาวน์โหลดเสร็จแล้ว", "Android จะเปิดหน้าติดตั้งทับแอปเดิม", "เปิดหน้าติดตั้งอัปเดต",()->{
   if(!verifiedUpdateReady||busy||!alive())return;
   Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(Uri.parse("content://"+getPackageName()+".updates/apk"),"application/vnd.android.package-archive");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{startActivity(i);}catch(ActivityNotFoundException e){fx("button.ogg");Toast.makeText(this,"เปิดตัวติดตั้ง Android ไม่ได้",Toast.LENGTH_LONG).show();}
  });
 }
 @Override protected void onActivityResult(int r,int c,Intent data){super.onActivityResult(r,c,data);if(r==601){if(!alive())return;fx("button.ogg");if(getPackageManager().canRequestPackageInstalls())confirmInstall();}}
 public static class ApkProvider extends ContentProvider {
  public boolean onCreate(){return true;}
  public String getType(Uri u){return "application/vnd.android.package-archive";}
  public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{if(!"/apk".equals(u.getPath())||!"r".equals(mode))throw new FileNotFoundException();return ParcelFileDescriptor.open(new File(getContext().getCacheDir(),"farm-update.apk"),ParcelFileDescriptor.MODE_READ_ONLY);}
  public Cursor query(Uri u,String[] p,String s,String[] a,String o){android.database.MatrixCursor c=new android.database.MatrixCursor(new String[]{"_display_name","_size"});if("/apk".equals(u.getPath()))c.addRow(new Object[]{"farm-update.apk",new File(getContext().getCacheDir(),"farm-update.apk").length()});return c;}
  public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
 }
}
