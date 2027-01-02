package app.rimthan.farm;
import android.app.*;import android.os.*;import android.content.*;import android.view.*;import android.widget.*;import android.graphics.*;import android.text.method.PasswordTransformationMethod;import java.security.SecureRandom;import java.security.MessageDigest;import javax.crypto.SecretKeyFactory;import javax.crypto.spec.PBEKeySpec;import android.util.Base64;
public class MainActivity extends FarmSound{
@Override public boolean dispatchTouchEvent(android.view.MotionEvent event){
 final int flags=event.getFlags();
 final boolean covered=(flags&android.view.MotionEvent.FLAG_WINDOW_IS_OBSCURED)!=0;
 final boolean partlyCovered=android.os.Build.VERSION.SDK_INT>=29&&(flags&android.view.MotionEvent.FLAG_WINDOW_IS_PARTIALLY_OBSCURED)!=0;
 if(!inFarm&&(covered||partlyCovered)){
  android.view.MotionEvent cancel=android.view.MotionEvent.obtain(event);
  try{cancel.setAction(android.view.MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);}finally{cancel.recycle();}
  return true;
 }
 return super.dispatchTouchEvent(event);
}
@Override boolean farmPlaying(){return onlineSession!=null&&!onlineSession.isEmpty();}
TextView farmClock, progress;
int xp, owned;
int level(){return 1+xp/25;}
void earn(int amount){xp+=(int)Math.min(amount,Integer.MAX_VALUE-(long)xp);}
int seedLevel(int i){return 1+(i%25)/5;}
int plotLevel(int i){return i-4;}
int plotCost(int i){return 25+15*(i-6);}
void selectPlot(int i){
 if(i<owned){pos=i;if(board!=null)board.focusPlot(i);draw();notice("เลือกแปลง "+(i+1));return;}
 if(i!=owned||level()<plotLevel(i)){notice("ต้องมีเลเวล "+plotLevel(i)+" และซื้อแปลงก่อนหน้าก่อน");return;}
 if(money<plotCost(i)){notice("บาทในเกมไม่พอซื้อแปลง");return;}
 farmMoney(-(plotCost(i)));owned++;pos=i;save();notice("ซื้อแปลง "+(i+1)+" แล้ว");
}

static final int[] FARM_TIMES={360,720,780,960,1140,1440,1800};
int farmPhase(){long epoch=p.getLong("ambience_epoch",0);return epoch==0?0:(int)Math.floorMod(System.currentTimeMillis()-epoch,1800000L);}
@Override boolean night(){return p!=null&&farmPhase()>=1200000;}
void drawClock(){int phase=farmPhase(),slot=phase/300000;int minute=(FARM_TIMES[slot]+(phase%300000)*(FARM_TIMES[slot+1]-FARM_TIMES[slot])/300000)%1440;String time=String.format(java.util.Locale.ROOT,"เวลาในเกม %02d:%02d น.",minute/60,minute%60);if(!time.contentEquals(farmClock.getText()))farmClock.setText(time);}
static final int START=20, PRICE=3, SALE=7;static final long GROW=60000; android.content.SharedPreferences p;LinearLayout root; int pos=0;TextView stats;TextView moistureStatus;Board board;Button[] spots=new Button[9];Handler h=new Handler(Looper.getMainLooper());long[] plots=new long[9];int money,seeds,crop;String phone="",pin="";final Runnable tick=new Runnable(){public void run(){if(inFarm&&stats!=null){tickEyeBreak();tickSoil();tickSowingRobot();tickWildlifeCamera();checkThreats();tickFarmPower();tickTechTwo();tickMoisture();tickHarvestRobot();draw();}h.postDelayed(this,1000);}};
android.media.SoundPool audio; final java.util.HashMap<String,Integer> sample=new java.util.HashMap<>();
final java.util.HashSet<Integer> readyAudioSamples=new java.util.HashSet<>();
void initAudio(){audio=new android.media.SoundPool.Builder().setMaxStreams(4).setAudioAttributes(new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_GAME).build()).build(); audio.setOnLoadCompleteListener((pool,id,status)->{if(status==0)readyAudioSamples.add(id);Integer launch=sample.get("launch.ogg");if(status==0&&launch!=null&&id==launch)fx("launch.ogg");}); for(String f:new String[]{"chicken.mp3","cow.mp3","pig.wav","buffalo.mp3","launch.ogg","phone-tap.wav","seeds-recorded.mp3","fruit-picking-recorded.mp3","plant.wav","water.mp3","water-pump.mp3","harvest.ogg","banknotes-counting.mp3","sell.ogg","fertilize.ogg","weed.ogg","pest.ogg","tractor-start.wav","tractor-stop.wav","tractor-engine.wav","tractor-plow.mp3","tractor-done.ogg","walk.mp3","credit-grant.mp3"})try(android.content.res.AssetFileDescriptor fd=getAssets().openFd(f)){sample.put(f,audio.load(fd,1));}catch(java.io.IOException ex){android.util.Log.w("FarmAudio","Missing asset: "+f,ex);}}
long lastActionCue=-1000L;
void playDialogClose(android.content.DialogInterface dialog,int which){fx("phone-tap.wav");}
private void paymentCueV20(){
 final String key="banknotes-counting.mp3";Integer id=sample.get(key);float v=soundLevel(key);if(id==null||!readyAudioSamples.contains(id)||v<=0)return;
 final int stream=audio.play(id,v,v,1,0,1f);if(stream!=0)new Handler(Looper.getMainLooper()).postDelayed(()->audio.stop(stream),1700L);
}
void fx(String f){
 float v=soundLevel("seeds-recorded.mp3".equals(f)?"plant.wav":"fruit-picking-recorded.mp3".equals(f)?"harvest.ogg":f);if(v<=0)return;
 boolean buttonCue="phone-tap.wav".equals(f);
 if(buttonCue&&android.os.SystemClock.elapsedRealtime()-lastActionCue<=180L)return;
 Integer id=sample.get(f);
 if(id==null||!readyAudioSamples.contains(id)){
  if(f.endsWith("-recorded.mp3")||(f.startsWith("tractor-")&&!f.equals("tractor-done.ogg")))return;
  id=sample.get("phone-tap.wav");v=Math.min(v,soundLevel("phone-tap.wav"));
 }
 if(id!=null&&readyAudioSamples.contains(id)&&v>0&&audio.play(id,v,v,1,0,1f)!=0)lastActionCue=android.os.SystemClock.elapsedRealtime();
}
private boolean sunriseStarted;

private android.media.MediaPlayer welcomePlayer;
private void playWelcomeOnce(){


 final float level=soundPercent("ttsMP3.com_VoiceText_2026-12-31_14-34-47.mp3")/100f;
 android.media.MediaPlayer player=new android.media.MediaPlayer();
 try(android.content.res.AssetFileDescriptor fd=getAssets().openFd("ttsMP3.com_VoiceText_2026-12-31_14-34-47.mp3")){
  player.setAudioAttributes(new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_GAME).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH).build());
  player.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());
  player.setVolume(level,level);
  player.setOnPreparedListener(android.media.MediaPlayer::start);
  player.setOnCompletionListener(mp->{welcomePlayer=null;mp.release();openAfterSunrise();});
  player.setOnErrorListener((mp,what,extra)->{welcomePlayer=null;mp.release();openAfterSunrise();return true;});
  welcomePlayer=player;
  player.prepareAsync();
 }catch(java.io.IOException|RuntimeException ex){welcomePlayer=null;player.release();android.util.Log.w("FarmAudio","Welcome audio unavailable",ex);openAfterSunrise();}
}
public void onCreate(Bundle b){setTheme(android.R.style.Theme_Material_NoActionBar);super.onCreate(b);getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.BLACK));initAudio();p=new NoLocalProgressV19();checkSessionAppVersion();volume=deviceSettingsV19().getFloat("volume",0.20f);
 
 
 android.widget.FrameLayout cover=new android.widget.FrameLayout(this);cover.setBackgroundColor(0xff000000);
 android.widget.ImageView mark=new android.widget.ImageView(this);mark.setImageResource(R.drawable.farm_mark);mark.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);mark.setContentDescription("Sunrise Valley Farm");
 int size=Math.min(dp(320),getResources().getDisplayMetrics().widthPixels-dp(32));
 android.widget.FrameLayout.LayoutParams img=new android.widget.FrameLayout.LayoutParams(size,size,android.view.Gravity.CENTER);cover.addView(mark,img);
 mark.setAlpha(0.12f);setContentView(cover);
 mark.animate().alpha(1f).setDuration(2200).start();
 playWelcomeOnce();
}
private static final class NoLocalProgressV19 implements android.content.SharedPreferences,android.content.SharedPreferences.Editor { public java.util.Map<String,?> getAll(){return java.util.Collections.emptyMap();} public String getString(String k,String d){return d;} public java.util.Set<String> getStringSet(String k,java.util.Set<String> d){return d;} public int getInt(String k,int d){return d;} public long getLong(String k,long d){return d;} public float getFloat(String k,float d){return d;} public boolean getBoolean(String k,boolean d){return d;} public boolean contains(String k){return false;} public android.content.SharedPreferences.Editor edit(){return this;} public void registerOnSharedPreferenceChangeListener(android.content.SharedPreferences.OnSharedPreferenceChangeListener l){} public void unregisterOnSharedPreferenceChangeListener(android.content.SharedPreferences.OnSharedPreferenceChangeListener l){} public android.content.SharedPreferences.Editor putString(String k,String v){return this;} public android.content.SharedPreferences.Editor putStringSet(String k,java.util.Set<String> v){return this;} public android.content.SharedPreferences.Editor putInt(String k,int v){return this;} public android.content.SharedPreferences.Editor putLong(String k,long v){return this;} public android.content.SharedPreferences.Editor putFloat(String k,float v){return this;} public android.content.SharedPreferences.Editor putBoolean(String k,boolean v){return this;} public android.content.SharedPreferences.Editor remove(String k){return this;} public android.content.SharedPreferences.Editor clear(){return this;} public boolean commit(){return false;} public void apply(){} } private void checkSessionAppVersion(){
 try{
  android.content.pm.PackageInfo info=getPackageManager().getPackageInfo(getPackageName(),0);
  long version=Build.VERSION.SDK_INT>=28?info.getLongVersionCode():info.versionCode;
  if(p.getLong("session_app_version",-1L)!=version){
   clearOnline();
   p.edit().remove("signed_in").putLong("session_app_version",version).commit();
  }
 }catch(android.content.pm.PackageManager.NameNotFoundException unavailable){
  clearOnline();p.edit().remove("signed_in").commit();
 }
}
private void openAfterSunrise(){
 if(sunriseStarted||isFinishing()||isDestroyed())return;
 sunriseStarted=true;
 View cover=findViewById(android.R.id.content);
 cover.animate().alpha(0f).setDuration(240).withEndAction(()->{
  if(isFinishing()||isDestroyed())return;
  login();
  restoreOnline();h.post(tick);
  cover.animate().alpha(1f).setDuration(320).start();
 }).start();
} protected void onDestroy(){pin="";if(welcomePlayer!=null){welcomePlayer.release();welcomePlayer=null;}h.removeCallbacksAndMessages(null);if(audio!=null)audio.release();super.onDestroy();}
private static final class BlackDialogBuilder extends android.app.AlertDialog.Builder { BlackDialogBuilder(android.content.Context context){super(context,android.R.style.Theme_Material_Dialog_Alert);} @Override public android.app.AlertDialog create(){android.app.AlertDialog dialog=super.create();android.view.Window w=dialog.getWindow();if(w!=null)w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.BLACK));return dialog;} }
void screen(){ScrollView sc=new ScrollView(this);sc.setBackgroundColor(0xff000000);root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xff000000);root.setPadding(20,20,20,20);sc.addView(root);if(inFarm||onlineSession!=null)farmDock(sc);else setContentView(sc);} TextView label(String s){TextView v=new TextView(this);v.setTextSize(19);v.setTextColor(0xffffffff);v.setText(s);root.addView(v);return v;} Button add(LinearLayout to,String s,Runnable r){Button b=new Button(this);b.setFilterTouchesWhenObscured(true);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(darkFarm()?0xff425744:0xffd7dfc1));b.setTextColor(darkFarm()?0xfff8f3e6:0xff203624);b.setText(s);b.setContentDescription(s);b.setMinHeight((int)(48*getResources().getDisplayMetrics().density));b.setSoundEffectsEnabled(false);b.setOnClickListener(v->{fx("phone-tap.wav");r.run();});if(to.getOrientation()==0)to.addView(b,new LinearLayout.LayoutParams(0,-2,1));else to.addView(b);return b;} LinearLayout row(){LinearLayout l=new LinearLayout(this);root.addView(l);return l;}
String hash(String code,byte[] salt)throws Exception{PBEKeySpec spec=new PBEKeySpec(code.toCharArray(),salt,210000,256);try{return Base64.encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(),2);}finally{spec.clearPassword();}}
TextView loginError;
void login(){phone="";pin="";inFarm=false;screen();
 add(root,"เข้าสู่ระบบ",()->onlineLoginForm(false));
 add(root,"สมัครสมาชิก",()->onlineLoginForm(true));
}

// Online accounts and balances are independent of this device's offline save.
private String onlineSession;
private android.app.AlertDialog onlineMapDialog;
private java.util.List<OnlineFriendPresence.Position> onlineRows=java.util.Collections.emptyList();
private boolean onlineBusy;
private long onlineEpoch;
private static final String ONLINE_API="https://bdflysxmmealhaykjofl.supabase.co/rest/v1/rpc/";
private static final String ONLINE_PUBLIC_KEY="sb_publishable_we1sFKIL5RO2BOlJ-HrWzA_afZXsKQp";
private Object onlineRpc(String name,org.json.JSONObject args) throws Exception {
 java.net.HttpURLConnection c=(java.net.HttpURLConnection)new java.net.URL(ONLINE_API+name).openConnection();
 try {
  c.setInstanceFollowRedirects(false);c.setConnectTimeout(8000);c.setReadTimeout(8000);c.setRequestMethod("POST");c.setDoOutput(true);
  c.setRequestProperty("apikey",ONLINE_PUBLIC_KEY);c.setRequestProperty("Content-Type","application/json");
  try(java.io.OutputStream out=c.getOutputStream()){out.write(args.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));}
  int status=c.getResponseCode();if(status==401||status==403)throw new SecurityException();if(status!=200)throw new IllegalStateException();
  try(java.io.InputStream in=c.getInputStream();java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
   byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){if(out.size()+n>1048576)throw new java.io.IOException();out.write(buf,0,n);}
   try{return new org.json.JSONTokener(out.toString("UTF-8")).nextValue();}catch(org.json.JSONException malformed){throw new IllegalStateException();}
  }
 } finally {c.disconnect();}
}
private void runOnline(java.util.concurrent.Callable<Object> work,java.util.function.Consumer<Object> done){
 if(onlineBusy){notice("กำลังติดต่อเซิร์ฟเวอร์");return;}onlineBusy=true;final long epoch=onlineEpoch;
 new Thread(()->{Object result;try{result=work.call();}catch(SecurityException denied){result=Boolean.FALSE;}catch(Exception ignored){result=null;}
  final Object value=result;runOnUiThread(()->{onlineBusy=false;if(epoch==onlineEpoch&&!isFinishing()&&!isDestroyed())done.accept(value);});
 },"farm-online").start();
}
private static final String ONLINE_STORE_KEY = "farm_online_session_v1";
private android.content.SharedPreferences deviceSettingsV19(){return getSharedPreferences("farm_device_settings_v19",MODE_PRIVATE);} private android.content.SharedPreferences onlinePrefs(){return getSharedPreferences("farm_online_private",MODE_PRIVATE);}
private javax.crypto.SecretKey onlineStorageKey(boolean create) throws Exception{
 java.security.KeyStore store=java.security.KeyStore.getInstance("AndroidKeyStore");store.load(null);
 java.security.Key key=store.getKey(ONLINE_STORE_KEY,null);
 if(key instanceof javax.crypto.SecretKey)return (javax.crypto.SecretKey)key;
 if(!create)throw new java.security.KeyStoreException();
 javax.crypto.KeyGenerator gen=javax.crypto.KeyGenerator.getInstance("AES","AndroidKeyStore");
 gen.init(new android.security.keystore.KeyGenParameterSpec.Builder(ONLINE_STORE_KEY,android.security.keystore.KeyProperties.PURPOSE_ENCRYPT|android.security.keystore.KeyProperties.PURPOSE_DECRYPT).setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());return gen.generateKey();
}
private boolean rememberOnline(String token){
 try{javax.crypto.Cipher cipher=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");cipher.init(javax.crypto.Cipher.ENCRYPT_MODE,onlineStorageKey(true));
 byte[] encrypted=cipher.doFinal(token.getBytes(java.nio.charset.StandardCharsets.UTF_8));
 return onlinePrefs().edit().putString("nonce",Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP)).putString("encrypted",Base64.encodeToString(encrypted,Base64.NO_WRAP)).commit();
 }catch(Exception ignored){forgetOnline();return false;}
}
private void forgetOnline(){onlinePrefs().edit().clear().commit();}
private String savedOnline(){
 String nonce=onlinePrefs().getString("nonce",null),encrypted=onlinePrefs().getString("encrypted",null);if(nonce==null||encrypted==null)return null;
 try{javax.crypto.Cipher cipher=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");cipher.init(javax.crypto.Cipher.DECRYPT_MODE,onlineStorageKey(false),new javax.crypto.spec.GCMParameterSpec(128,Base64.decode(nonce,Base64.NO_WRAP)));return new String(cipher.doFinal(Base64.decode(encrypted,Base64.NO_WRAP)),java.nio.charset.StandardCharsets.UTF_8);}
 catch(Exception ignored){forgetOnline();return null;}
}
private void restoreOnline(){
 String token=savedOnline();if(token==null)return;
 runOnline(()->onlineRpc("farm_my_credit_v2",new org.json.JSONObject().put("p_session",token)),value->{if(Boolean.FALSE.equals(value)){clearOnline();return;}if(value!=null){onlineSession=token;if(!inFarm)openOnlineFarm();}});
}
private void clearOnline(){forgetOnline();onlineEpoch++;onlineSession=null;onlineRows=java.util.Collections.emptyList();if(onlineMapDialog!=null)onlineMapDialog.dismiss();}
private final OnlineFriendPresence onlinePlayers=onlineFriendPresence(new OnlineFriendPresence.Feed(){
 public boolean connected(){return onlineSession!=null;}
 public java.util.List<OnlineFriendPresence.Position> visibleOnlineFriends(){return onlineRows;}
},(area,x,y)->false);
private OnlineAdminGateway onlineAdmin(final String session){return new OnlineAdminGateway(){
 public Result grant(Grant grant){
  if(grant.audience!=Audience.FARM_ACCOUNT||grant.satangPerAccount!=50000L)return Result.DENIED;
  try{String player=java.util.UUID.fromString(grant.accountReference).toString();return Boolean.TRUE.equals(onlineRpc("farm_grant_starting_v2",new org.json.JSONObject().put("p_session",session).put("p_player",player)))?Result.APPLIED:Result.DENIED;}
  catch(IllegalArgumentException|SecurityException ex){return Result.DENIED;}catch(Exception ex){return Result.UNAVAILABLE;}
 }
 public Result relayLockNotice(String incident,long expiresAt){return Result.UNAVAILABLE;}
};}
private void onlinePanel(){
 if(onlineSession==null){new BlackDialogBuilder(this).setTitle("Sunrise Valley Farm ออนไลน์").setItems(new String[]{"เข้าสู่ระบบออนไลน์","สมัครบัญชีออนไลน์"},(d,i)->onlineLoginForm(i==1)).setNegativeButton("ปิด",this::playDialogClose).show();return;}
 new BlackDialogBuilder(this).setTitle("ฟาร์มออนไลน์").setItems(new String[]{"ดูตำแหน่งผู้เล่นออนไลน์","ดูเงินตั้งต้นออนไลน์","อนุมัติเงินตั้งต้น 500 บาท สำหรับแอดมิน","ออกจากระบบออนไลน์"},(d,i)->{
  if(i==0)onlineMap();else if(i==1)onlineBalance();else if(i==2)onlineGrant();else{clearOnline();notice("ออกจากระบบออนไลน์แล้ว");}
 }).setNegativeButton("ปิด",this::playDialogClose).show();
}
private void addOnlineDigits(LinearLayout form,EditText phoneInput,EditText pinInput){
 phoneInput.setShowSoftInputOnFocus(false);pinInput.setShowSoftInputOnFocus(false);
 phoneInput.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(10)});pinInput.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6)});
 for(int r=0;r<4;r++){LinearLayout line=new LinearLayout(this);line.setOrientation(LinearLayout.HORIZONTAL);form.addView(line,new LinearLayout.LayoutParams(-1,-2));for(int c=0;c<3;c++){
  int n=r*3+c;String key=n<9?Integer.toString(n+1):n==9?"ลบ":n==10?"0":"ถัดไป";
  Button button=new Button(this);button.setText(key);button.setContentDescription(key);button.setTextColor(0xffffffff);button.setTextSize(n<9||n==10?24:16);button.setMinHeight(dp(58));button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff272727));button.setSoundEffectsEnabled(false);button.setFilterTouchesWhenObscured(true);
  line.addView(button,new LinearLayout.LayoutParams(0,-2,1));button.setOnClickListener(v->{fx("phone-tap.wav");EditText active=pinInput.hasFocus()?pinInput:phoneInput;android.text.Editable value=active.getText();if(n==11){pinInput.requestFocus();return;}if(n==9){if(value.length()>0)value.delete(value.length()-1,value.length());return;}value.append(key);if(active==phoneInput&&value.length()==10)pinInput.requestFocus();});
 }}
}
private enum OnlineAuthFailure { SERVER_RESPONSE }
private void onlineLoginForm(boolean signup){onlineLoginForm(signup,"");}
private void onlineLoginForm(boolean signup,String initialPhone){
 LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setPadding(dp(20),0,dp(20),0);
 EditText ph=new EditText(this),pw=new EditText(this);ph.setHint("เบอร์โทร 10 หลัก");ph.setInputType(3);ph.setSingleLine(true);
 pw.setHint("รหัสผ่านตัวเลข 6 หลัก");pw.setInputType(18);pw.setSingleLine(true);ph.setText(initialPhone);
 ph.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(10)});pw.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6)});
 EditText displayName=new EditText(this);displayName.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);displayName.setSingleLine(true);displayName.setHint("ชื่อผู้เล่น");displayName.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});
 EditText confirm=new EditText(this);confirm.setInputType(18);confirm.setSingleLine(true);confirm.setHint("ยืนยันรหัสผ่าน 6 หลัก");confirm.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6)});
 for(EditText field:(signup?new EditText[]{displayName,ph,pw,confirm}:new EditText[]{ph,pw})){android.graphics.drawable.GradientDrawable frame=new android.graphics.drawable.GradientDrawable();frame.setColor(0xff1c1c1c);frame.setCornerRadius(dp(14));frame.setStroke(dp(1),0xff767676);field.setBackground(frame);field.setTextColor(0xffffffff);field.setHintTextColor(0xffcccccc);field.setPadding(dp(14),dp(12),dp(14),dp(12));LinearLayout.LayoutParams fieldSize=new LinearLayout.LayoutParams(-1,-2);fieldSize.bottomMargin=dp(10);form.addView(field,fieldSize);}
 TextView gameName=new TextView(this);gameName.setText("Sunrise Valley Farm");gameName.setTextSize(28);gameName.setTextColor(0xffffffff);gameName.setGravity(Gravity.CENTER);gameName.setPadding(0,dp(16),0,dp(16));if(Build.VERSION.SDK_INT>=28)gameName.setAccessibilityHeading(true);form.addView(gameName,0);
 Button formSubmit=new Button(this);formSubmit.setText(signup?"สมัครและเข้าสู่ระบบ":"เข้าสู่ระบบ");formSubmit.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff24633c));formSubmit.setTextColor(0xffffffff);formSubmit.setFilterTouchesWhenObscured(true);form.addView(formSubmit,new LinearLayout.LayoutParams(-1,dp(52)));
 AlertDialog dialog=new BlackDialogBuilder(this).setTitle(signup?"สมัครบัญชีออนไลน์":"เข้าสู่ระบบออนไลน์").setView(new ScrollView(this){{addView(form);setBackgroundColor(android.graphics.Color.BLACK);}}).setNegativeButton("ยกเลิก",this::playDialogClose).create();
 if(!signup){Button register=new Button(this);register.setText("สมัครสมาชิก");register.setBackgroundColor(0xff000000);register.setTextColor(0xffa9d9b3);register.setMinHeight(dp(48));form.addView(register,new LinearLayout.LayoutParams(-1,-2));register.setOnClickListener(v->{String initial=ph.getText().toString();dialog.dismiss();onlineLoginForm(true,initial);});}
 dialog.setOnShowListener(d->{if(dialog.getWindow()!=null)dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);formSubmit.setOnClickListener(v->{
  String phoneNumber=ph.getText().toString().trim(),pass=pw.getText().toString();
  if(!phoneNumber.matches("0[0-9]{9}")){ph.setError("ใส่เบอร์โทร 10 หลัก");return;}
  if(!pass.matches("[0-9]{6}")){pw.setError("ใส่รหัสตัวเลข 6 หลัก");return;}
  if(signup&&!pass.contentEquals(confirm.getText())){confirm.setError("รหัสผ่านทั้งสองช่องไม่ตรงกัน");return;}
  String name=displayName.getText().toString().trim();if(signup&&name.isEmpty()){displayName.setError("กรุณาตั้งชื่อผู้เล่น");return;}
  pw.setText("");confirm.setText("");dialog.dismiss();runOnline(()->{
   org.json.JSONObject args=new org.json.JSONObject().put("p_phone","+66"+phoneNumber.substring(1)).put("p_pin",pass);
   if(signup)args.put("p_name",name);
   try{return onlineRpc(signup?"farm_signup_v19":"farm_phone_login_v2",args);}catch(SecurityException denied){return org.json.JSONObject.NULL;}catch(IllegalStateException abnormal){return OnlineAuthFailure.SERVER_RESPONSE;}
  },value->{if(value==OnlineAuthFailure.SERVER_RESPONSE){new BlackDialogBuilder(this).setTitle("เซิร์ฟเวอร์ตอบกลับผิดปกติ").setMessage("เซิร์ฟเวอร์ไม่สามารถประมวลผลคำขอได้ กรุณาลองใหม่ภายหลัง").setPositiveButton("ตกลง",null).show();return;}if(signup&&Boolean.FALSE.equals(value)){new BlackDialogBuilder(this).setTitle("สมัครสมาชิกไม่สำเร็จ").setMessage("หากเบอร์นี้มีบัญชีอยู่แล้ว ให้เข้าสู่ระบบด้วยบัญชีเดิม").setPositiveButton("เข้าสู่ระบบ",(d2,w)->onlineLoginForm(false,phoneNumber)).setNegativeButton("ปิด",null).show();return;}if(value instanceof String&&!((String)value).isEmpty()){onlineSession=(String)value;boolean stored=rememberOnline(onlineSession);Toast.makeText(this,stored?"เข้าสู่ระบบออนไลน์แล้ว":"เข้าออนไลน์แล้ว แต่เครื่องนี้จำการเข้าสู่ระบบไม่ได้",Toast.LENGTH_LONG).show();if(!inFarm)openOnlineFarm();return;}new BlackDialogBuilder(this).setTitle(signup?"สมัครสมาชิกไม่สำเร็จ":"เข้าสู่ระบบไม่สำเร็จ").setMessage(value==null?"เชื่อมต่อเซิร์ฟเวอร์ไม่ได้ กรุณาตรวจอินเทอร์เน็ตแล้วลองใหม่":(value==Boolean.FALSE||value==org.json.JSONObject.NULL||"".equals(value))?"เซิร์ฟเวอร์ไม่อนุมัติคำขอ กรุณาตรวจข้อมูลแล้วลองใหม่":"เซิร์ฟเวอร์ตอบกลับผิดปกติ กรุณาลองใหม่ภายหลัง").setPositiveButton("ลองอีกครั้ง",(d2,w)->onlineLoginForm(signup,phoneNumber)).setNegativeButton("ปิด",null).show();});
 });});dialog.show();
 if(!signup){pw.addTextChangedListener(new android.text.TextWatcher(){
  public void beforeTextChanged(CharSequence s,int start,int count,int after){}
  public void onTextChanged(CharSequence s,int start,int before,int count){}
  public void afterTextChanged(android.text.Editable entered){if(entered.length()!=6)return;pw.post(()->{if(dialog.isShowing()&&!onlineBusy&&ph.getText().toString().trim().matches("0[0-9]{9}")&&pw.getText().toString().matches("[0-9]{6}"))formSubmit.performClick();});}
 });}
}
private long resumeRevisionV19=-1; private String resumeSessionV19, resumeLocationV19="farm", exitRequestV19, exitLocationV19; private void exitOnlineFarmV19(){ final String session=onlineSession; if(session==null){finish();return;} if(onlineBusy){notice("กำลังบันทึกคำสั่งล่าสุด กรุณาลองออกอีกครั้ง");return;} if(!session.equals(resumeSessionV19)||resumeRevisionV19<0){notice("ยังโหลดตำแหน่งออนไลน์ไม่ได้ กรุณาลองโหลดใหม่");openOnlineFarm();return;} final String location=resumeLocationV19; if(exitRequestV19==null||!location.equals(exitLocationV19)){exitRequestV19=java.util.UUID.randomUUID().toString();exitLocationV19=location;} final String request=exitRequestV19; final long revision=resumeRevisionV19; runOnline(()->onlineRpc("farm_save_resume_v19",new org.json.JSONObject().put("p_session",session).put("p_location",location).put("p_expected",revision).put("p_request",request)),value->{if(!session.equals(onlineSession))return; if(value instanceof org.json.JSONObject){org.json.JSONObject reply=(org.json.JSONObject)value; if("ok".equals(reply.optString("status"))){exitRequestV19=null;finish();return;} if("conflict".equals(reply.optString("status"))){resumeRevisionV19=-1;exitRequestV19=null;notice("มีตำแหน่งจากอีกเครื่อง กำลังโหลดเซฟล่าสุด");openOnlineFarm();return;}} notice("ยังบันทึกตำแหน่งไม่ได้ กรุณาลองออกอีกครั้ง");}); } private void openOnlineFarm(){
 final String session=onlineSession;if(session==null)return;
 final boolean restore=!session.equals(resumeSessionV19)||resumeRevisionV19<0; final org.json.JSONObject[] resume={null}; runOnline(()->{org.json.JSONObject args=new org.json.JSONObject().put("p_session",session); Object state=onlineRpc("farm_load_state_v19",args); if(restore && state instanceof org.json.JSONObject){try{Object position=onlineRpc("farm_load_resume_v19",args);if(position instanceof org.json.JSONObject)resume[0]=(org.json.JSONObject)position;}catch(Exception ignored){}} return state;},value->{
  if(!session.equals(onlineSession)||inFarm)return;
  if(!(value instanceof org.json.JSONObject)){
   new BlackDialogBuilder(this).setTitle("โหลดฟาร์มไม่สำเร็จ").setMessage("ยังเปิดเซฟออนไลน์ไม่ได้ กรุณาลองใหม่").setPositiveButton("ลองใหม่",(d,w)->openOnlineFarm()).setNegativeButton("ออกจากระบบ",(d,w)->signOut()).show();return;
  }
  org.json.JSONObject state=(org.json.JSONObject)value; if(restore){exitRequestV19=null; resumeSessionV19=session; resumeRevisionV19=resume[0]!=null&&"ok".equals(resume[0].optString("status"))?resume[0].optLong("revision",-1):-1; String location=resumeRevisionV19>=0?resume[0].optString("location"):"farm"; if(state.optLong("revision")>0){switch(location){case "work":onlineWorkMenu(state);return;case "field":catalogAreaV19(state,"field","ไร่",FarmCatalogV19.Area.FIELD);return;case "vegetable":catalogAreaV19(state,"vegetable","แปลงผัก",FarmCatalogV19.Area.VEGETABLE);return;case "orchard":catalogAreaV19(state,"orchard","สวน",FarmCatalogV19.Area.ORCHARD);return;case "shop":openOnlineShopV19();return;default:break;}}} resumeLocationV19="farm";onlineDockV20=0;onlineDestinationV20=0;screen();TextView title=label("หน้าฟาร์มออนไลน์");brand(title);if(Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
  label("เมล็ด "+state.optInt("seeds")+" · ผลผลิต "+state.optInt("crop"));
  add(root,"กระเป๋าเงิน",()->new BlackDialogBuilder(this).setTitle("กระเป๋าเงิน").setMessage("เงิน "+state.optInt("money")+" บาท").setPositiveButton("ปิด",this::playDialogClose).show());
  org.json.JSONArray savedPlots=state.optJSONArray("plots");label("แปลงในเซฟ: "+(savedPlots==null?0:savedPlots.length()));
  add(root,"แปลงปลูก",()->onlineWorkMenu(state));add(root,"คอกสัตว์",this::onlineAnimalsV19);add(root,"โกดังเก็บของ",this::warehouseOnlineV20);add(root,"โรงเก็บเครื่องจักร",()->pendingMenuV20("โรงเก็บเครื่องจักร"));add(root,"รถไถ/พาหนะต่าง ๆ",()->pendingMenuV20("รถไถออนไลน์"));
  add(root,"บัญชีส่วนตัว",this::onlineAccountV19);add(root,"รับคำเชิญแอดมิน",this::onlineAcceptAdminInviteV20);add(root,"โหลดสถานะใหม่",this::openOnlineFarm);add(root,"บันทึกและออกจากเกม",this::exitOnlineFarmV19);add(root,"ออกจากระบบ",this::signOut);
  final LinearLayout landing=root;
  runOnline(()->onlineRpc("farm_shop_can_edit_v19",new org.json.JSONObject().put("p_session",session)),allowed->{
   if(session.equals(onlineSession)&&root==landing&&Boolean.TRUE.equals(allowed))add(landing,"เมนูแอดมิน",this::onlineAdminMenuV20);
  });
 });
}
private void onlineAdminMenuV20(){
 if(onlineSession==null)return;
 screen();root.setBackgroundColor(0xff000000);label("เมนูแอดมิน");
 String[] titles={"ดูบัญชีผู้เล่น","เชิญเป็นแอดมิน","แจกเงินในเกม","บล็อกชั่วคราว","ปลดบล็อก","แก้ราคาสินค้า"};
 LinearLayout row=null;
 for(int i=0;i<titles.length;i++){
  final int mode=i;
  if(i%2==0){row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);root.addView(row,new LinearLayout.LayoutParams(-1,-2));}
  Button tile=new Button(this);tile.setText(titles[i]);tile.setContentDescription(titles[i]);tile.setAllCaps(false);tile.setTextColor(0xffffffff);tile.setMinHeight(dp(56));
  tile.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff272727));
  tile.setOnClickListener(v->{if(mode==5)onlinePriceAdminV19();else onlineAdminAccountsV20(mode,null);});row.addView(tile,new LinearLayout.LayoutParams(0,-2,1));
 }
 add(root,"กลับหน้าฟาร์ม",this::openOnlineFarm);
}
private void onlineAdminAccountsV20(int mode,String after){
 final String session=onlineSession;if(session==null)return;
 String[] actions={"ดูบัญชีผู้เล่น","เชิญเป็นแอดมิน","แจกเงินในเกม","บล็อกชั่วคราว","ปลดบล็อก"};
 final String title=actions[mode];
 runOnline(()->onlineRpc("admin_accounts_v20",new org.json.JSONObject().put("p_session",session).put("p_after",after==null?org.json.JSONObject.NULL:after).put("p_limit",30)),result->{
  if(!session.equals(onlineSession))return;
  if(!(result instanceof org.json.JSONArray)){notice("เปิดรายชื่อไม่ได้: ไม่มีสิทธิ์หรือเชื่อมต่อไม่ได้");return;}
  org.json.JSONArray rows=(org.json.JSONArray)result;
  screen();root.setBackgroundColor(0xff000000);label(title);add(root,"กลับเมนูแอดมิน",this::onlineAdminMenuV20);
  if(after!=null)add(root,"กลับหน้าแรกของรายชื่อ",()->onlineAdminAccountsV20(mode,null));
  String last=null;
  for(int n=0;n<rows.length();n++){
   org.json.JSONObject item=rows.optJSONObject(n);if(item==null)continue;
   final String id=item.optString("id"), name=item.optString("display_name","ผู้เล่น");if(id.isEmpty())continue;last=id;
   label(name+(item.optBoolean("admin")?" · แอดมิน":""));
   final int action=mode==0?1:mode;
   if(action!=1||!item.optBoolean("admin"))add(root,actions[action]+" · "+name,()->onlineAdminConfirmV20(action,id,name,actions[action],session));
  }
  final String next=last;if(rows.length()==30&&next!=null)add(root,"ถัดไป",()->onlineAdminAccountsV20(mode,next));
 });
}
private void onlineAdminConfirmV20(int mode,String target,String name,String action,String session){
 if(!session.equals(onlineSession)||onlineBusy)return;
 final boolean numeric=mode==2||mode==3;
 final EditText input=new EditText(this);input.setSingleLine(true);input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
 input.setHint(mode==2?"จำนวนเงินบาทเต็ม":"ระยะเวลาบล็อกเป็นนาที (1 ถึง 10080)");input.setContentDescription(input.getHint());
 BlackDialogBuilder builder=new BlackDialogBuilder(this);builder.setTitle(action+" · "+name);if(numeric)builder.setView(input);
 AlertDialog dialog=builder.setPositiveButton("ยืนยัน",null).setNegativeButton("ยกเลิก",this::playDialogClose).create();
 dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
  if(!session.equals(onlineSession)||onlineBusy)return;
  int amount=0;if(numeric){try{amount=Integer.parseInt(input.getText().toString().trim());if(amount<1||(mode==3&&amount>10080))throw new NumberFormatException();}catch(NumberFormatException invalid){input.setError("กรอกจำนวนเต็มในช่วงที่กำหนด");return;}}
  final int value=amount;final String request=java.util.UUID.randomUUID().toString();dialog.dismiss();
  runOnline(()->{
   org.json.JSONObject body=new org.json.JSONObject().put("p_session",session).put("p_target",target);
   if(mode==1)return onlineRpc("admin_invite_player_v20",body);
   if(mode==2)return onlineRpc("admin_grant_v20",body.put("p_baht",value).put("p_request",request));
   if(mode==3)return onlineRpc("admin_block_player_v20",body.put("p_minutes",value));
   return onlineRpc("admin_unblock_player_v20",body);
  },result->{boolean ok=Boolean.TRUE.equals(result)||(mode==2&&result instanceof org.json.JSONObject&&"ok".equals(((org.json.JSONObject)result).optString("status")));notice(ok?"ทำรายการสำเร็จ":"ไม่สำเร็จ: ไม่มีสิทธิ์หรือสถานะบัญชีไม่อนุญาต");});
 }));dialog.show();
}
private void onlineAcceptAdminInviteV20(){
 final String session=onlineSession;if(session==null)return;
 runOnline(()->onlineRpc("admin_accept_invite_v20",new org.json.JSONObject().put("p_session",session)),result->{
  if(Boolean.TRUE.equals(result))notice("รับคำเชิญเป็นแอดมินแล้ว");else if(Boolean.FALSE.equals(result))notice("ไม่มีคำเชิญที่รอรับ หรือบัญชีนี้รับไม่ได้");else notice("ติดต่อเซิร์ฟเวอร์ไม่ได้");
 });
}
private void onlinePriceAdminV19(){renderOnlinePriceCategoryV20(null);}
private void renderOnlinePriceCategoryV20(String selected){
 final String session=onlineSession;if(session==null||onlineBusy)return;
 runOnline(()->onlineRpc("farm_shop_prices_v19",new org.json.JSONObject().put("p_session",session)),value->{
  if(!session.equals(onlineSession))return;
  if(!(value instanceof org.json.JSONObject)){shopNoticeV19("ยังโหลดราคาไม่ได้");return;}
  org.json.JSONObject prices=(org.json.JSONObject)value;
  screen();label("แอดมิน · แก้ราคาสินค้า (บาท)");add(root,"กลับหน้าฟาร์ม",this::openOnlineFarm);
  if(selected==null){
   java.util.LinkedHashSet<String> categories=new java.util.LinkedHashSet<>();
   for(FarmCatalogV19.Item item:FarmCatalogV19.ITEMS)categories.add(item.category);
   LinearLayout row=null;int column=0;
   for(String category:categories){
    if(column%2==0){row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);root.addView(row,new LinearLayout.LayoutParams(-1,-2));}
    Button button=new Button(this);button.setText(category);button.setContentDescription(category);
    button.setAllCaps(false);button.setTextColor(0xffffffff);button.setMinHeight(dp(56));
    button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff272727));
    button.setOnClickListener(v->renderOnlinePriceCategoryV20(category));
    row.addView(button,new LinearLayout.LayoutParams(0,-2,1));column++;
   }
   if(column%2!=0&&row!=null)row.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
   return;
  }
  add(root,"กลับไปหมวดสินค้า",this::onlinePriceAdminV19);label(selected);
  for(FarmCatalogV19.Item item:FarmCatalogV19.ITEMS){
   if(!selected.equals(item.category))continue;
   label(item.name+" · บาท / "+item.unit);
   EditText price=new EditText(this);price.setSingleLine(true);price.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
   price.setContentDescription("ราคา "+item.name+" เป็นบาท");if(prices.has(item.id))price.setText(prices.optString(item.id));root.addView(price);
   add(root,"บันทึกราคา "+item.name,()->{
    if(!session.equals(onlineSession)||onlineBusy)return;
    int baht;try{baht=Integer.parseInt(price.getText().toString().trim());if(baht<0)throw new NumberFormatException();}
    catch(NumberFormatException invalid){price.setError("กรอกจำนวนเงินบาทเต็มที่ไม่ติดลบ");return;}
    runOnline(()->onlineRpc("farm_shop_set_price_v19",new org.json.JSONObject().put("p_session",session).put("p_id",item.id).put("p_baht",baht)),saved->{
     if(session.equals(onlineSession))shopNoticeV19(Boolean.TRUE.equals(saved)?"บันทึกราคาแล้ว ร้านจะใช้ราคาใหม่":"บันทึกไม่สำเร็จหรือบัญชีนี้ไม่มีสิทธิ์");
    });
   });
  }
 });
}
private String pendingPurchaseV19, pendingPurchaseSessionV19, pendingPurchaseItemV19; private int pendingPurchaseQuantityV19,pendingPurchaseQuoteV19; private long pendingPurchaseRevisionV19; private void openOnlineShopV19(){openOnlineShopV19(null);}
private void openOnlineShopV19(Boolean fertilizerOnly){resumeLocationV19="shop";onlineDockV20=2;onlineDestinationV20=7;
 final String session=onlineSession;if(session==null||onlineBusy)return;
 runOnline(()->onlineRpc("farm_shop_prices_v19",new org.json.JSONObject().put("p_session",session)),value->{
  if(!session.equals(onlineSession))return;
  if(!(value instanceof org.json.JSONObject)){shopNoticeV19("ยังโหลดราคาจากเซิร์ฟเวอร์ไม่ได้");return;}
  org.json.JSONObject prices=(org.json.JSONObject)value;
  runOnline(()->onlineRpc("farm_load_state_v19",new org.json.JSONObject().put("p_session",session)),loaded->{if(!session.equals(onlineSession))return; long revision=loaded instanceof org.json.JSONObject?((org.json.JSONObject)loaded).optLong("revision",0):0; if(revision<=0){shopNoticeV19("ยังโหลดคลังไม่ได้ กรุณาเปิดฟาร์มก่อนซื้อ");return;} FarmShopV19.open(this,id->prices.optInt(id,-1),(id,quantity,price)->onlineBuyV19(session,id,quantity,price,revision),item->fertilizerOnly==null||fertilizerOnly.booleanValue()=="fertilizer".equals(item.id));});
 });
}
private void onlineBuyV19(String session,String id,int quantity,int quote,long revision){
 if(!session.equals(onlineSession)||onlineBusy)return;
 if(!session.equals(pendingPurchaseSessionV19))pendingPurchaseV19=null; if(pendingPurchaseV19!=null&&(!id.equals(pendingPurchaseItemV19)||quantity!=pendingPurchaseQuantityV19||quote!=pendingPurchaseQuoteV19)){shopNoticeV19("ยังมีรายการซื้อที่ไม่ทราบผล กรุณาลองส่งรายการเดิมก่อน");return;} if(pendingPurchaseV19==null){pendingPurchaseV19=java.util.UUID.randomUUID().toString();pendingPurchaseSessionV19=session;pendingPurchaseItemV19=id;pendingPurchaseQuantityV19=quantity;pendingPurchaseQuoteV19=quote;pendingPurchaseRevisionV19=revision;} final String request=pendingPurchaseV19; final long expected=pendingPurchaseRevisionV19; runOnline(()->onlineRpc("farm_inventory_buy_v19",new org.json.JSONObject().put("p_session",session).put("p_id",id).put("p_quantity",quantity).put("p_quote",quote).put("p_expected",expected).put("p_request",request)),value->{
  if(!session.equals(onlineSession))return;
  org.json.JSONObject response=value instanceof org.json.JSONObject?(org.json.JSONObject)value:null;
  String status=response==null?"":response.optString("status");
  if("signed_out".equals(status)){signOut();return;}
  org.json.JSONObject state=response==null?null:response.optJSONObject("state");
  if(!status.isEmpty())pendingPurchaseV19=null; if("ok".equals(status)&&state!=null){if(!response.optBoolean("replayed"))paymentCueV20();onlineWorkMenu(state);shopNoticeV19("ซื้อสำเร็จ · เงินเหลือ "+state.optInt("money")+" บาทในเกม");}
  else if("conflict".equals(status)||("ok".equals(status)&&response.optBoolean("replayed"))){openOnlineFarm();notice("โหลดคลังล่าสุดจากเซิร์ฟเวอร์แล้วหรือกำลังโหลด");} else if("price_changed".equals(status))shopNoticeV19("ราคาเปลี่ยนแล้ว เปิดร้านอีกครั้งเพื่อดูราคาใหม่");
  else if("insufficient_funds".equals(status))shopNoticeV19("เงินในเกมไม่พอ");
  else shopNoticeV19("ยังยืนยันการซื้อไม่ได้ กรุณาตรวจสถานะก่อนซื้อซ้ำ");
 });
}
private void shopNoticeV19(String message){
 new BlackDialogBuilder(this).setTitle("ร้านค้า").setMessage(message).setPositiveButton("ปิด",this::playDialogClose).show();
}
private void catalogAreaV19(org.json.JSONObject state,String area,String title,FarmCatalogV19.Area kind){resumeLocationV19=area;onlineDockV20=0;onlineDestinationV20="vegetable".equals(area)?1:"orchard".equals(area)?2:3;
 if(onlineSession==null)return;
 screen();label(title);add(root,"กลับหน้าทำงาน",()->onlineWorkMenu(state));
 label("ปุ๋ย "+state.optInt("fertilizer")+" ถุง");
 org.json.JSONObject plots=state.optJSONObject("catalog_plots");
 for(int i=0;i<6;i++){
  final int plot=i;
  org.json.JSONObject info=plots==null?null:plots.optJSONObject(area+":"+i);
  if(info==null){add(root,"ปลูกแปลง "+(i+1),()->pickCatalogCropV19(state,area,title,kind,plot));continue;}
  String cropName=info.optString("id");
  for(FarmCatalogV19.Item item:FarmCatalogV19.ITEMS)if(item.id.equals(cropName)){cropName=item.name;break;}
  label("แปลง "+(i+1)+" · "+cropName);
  add(root,"เก็บเกี่ยวแปลง "+(i+1),()->catalogCommandV19(state,area,title,kind,plot,"harvest",null));
  if(info.optInt("fertilizer_uses")<(kind==FarmCatalogV19.Area.VEGETABLE?2:1))
   add(root,"ใส่ปุ๋ยแปลง "+(i+1),()->catalogCommandV19(state,area,title,kind,plot,"fertilize",null));
 }
}
private void pickCatalogCropV19(org.json.JSONObject state,String area,String title,FarmCatalogV19.Area kind,int plot){
 org.json.JSONObject stock=state.optJSONObject("shop_stock");
 java.util.ArrayList<FarmCatalogV19.Item> options=new java.util.ArrayList<>();
 java.util.ArrayList<String> labels=new java.util.ArrayList<>();
 for(FarmCatalogV19.Item item:FarmCatalogV19.ITEMS)if(item.area==kind&&stock!=null&&stock.optInt(item.id)>0){
  options.add(item);labels.add(item.name+" · "+item.minutes+" นาที · มี "+stock.optInt(item.id));
 }
 if(options.isEmpty()){notice("ไม่มีเมล็ดหรือต้นพันธุ์สำหรับพื้นที่นี้");return;}
 new BlackDialogBuilder(this).setTitle("เลือกพืชสำหรับ "+title).setItems(labels.toArray(new String[0]),(dialog,i)->{if(i>=0&&i<options.size())catalogCommandV19(state,area,title,kind,plot,"plant",options.get(i).id);}).setNegativeButton("ปิด",null).show();
}
private String farmActionKeyV19,farmActionIdV19; private String farmActionRequestV19(String key){if(farmActionIdV19!=null&&!key.equals(farmActionKeyV19)){shopNoticeV19("ยังมีรายการรอยืนยัน กรุณาส่งรายการเดิมก่อน");return null;} if(farmActionIdV19==null){farmActionKeyV19=key;farmActionIdV19=java.util.UUID.randomUUID().toString();}return farmActionIdV19;} private void onlineAnimalsV19(){final String session=onlineSession;if(session==null||onlineBusy)return; final long[] sequence={0};runOnline(()->{org.json.JSONObject args=new org.json.JSONObject().put("p_session",session);Object farm=onlineRpc("farm_load_state_v19",args);if(!(farm instanceof org.json.JSONObject))return null;sequence[0]=((org.json.JSONObject)farm).optLong("revision");return onlineRpc("farm_load_animals_v19",args);},value->{if(!session.equals(onlineSession))return;org.json.JSONArray rows=value instanceof org.json.JSONObject?((org.json.JSONObject)value).optJSONArray("animals"):null;if(rows==null||sequence[0]<=0){shopNoticeV19("ยังโหลดคอกสัตว์ไม่ได้");return;}onlineDockV20=0;onlineDestinationV20=5;screen();label("คอกสัตว์ออนไลน์");add(root,"กลับหน้าฟาร์ม",this::openOnlineFarm);String[] ids={"chicken","cow","pig","buffalo"};for(int n=0;n<ids.length;n++){final String id=ids[n];org.json.JSONObject pet=null;for(int i=0;i<rows.length();i++){org.json.JSONObject row=rows.optJSONObject(i);if(row!=null&&id.equals(row.optString("animal")))pet=row;}if(pet==null){add(root,"ซื้อ"+PET[n],()->onlineAnimalCommandV19(id,"buy",sequence[0]));continue;}label(PET[n]+" · ผลผลิต "+pet.optInt("goods"));String[] actions={"feed","water","collect","sell",pet.optBoolean("isolated")?"return":"isolate"};String[] names={"ให้อาหาร","เติมน้ำ","เก็บผลผลิต","ขายผลผลิต",pet.optBoolean("isolated")?"ย้ายกลับคอก":"ย้ายเข้าคอกพักฟื้น"};for(int k=0;k<actions.length;k++){final String action=actions[k];add(root,names[k]+" · "+PET[n],()->onlineAnimalCommandV19(id,action,sequence[0]));}}add(root,"ตั้งเวลาเปิดประตูคอก",()->new BlackDialogBuilder(this).setTitle("เวลาเปิดคอก").setItems(new String[]{"06:00–18:00","08:00–16:00","18:00–06:00"},(dialog,i)->onlineAnimalCommandV19("chicken",new String[]{"gate_day","gate_short","gate_night"}[i],sequence[0])).show());});} private void onlineAnimalCommandV19(String id,String action,long revision){final String session=onlineSession;if(session==null||onlineBusy)return;String request=farmActionRequestV19("animal:"+session+":"+id+":"+action+":"+revision);if(request==null)return;runOnline(()->onlineRpc("farm_animal_work_v19",new org.json.JSONObject().put("p_session",session).put("p_animal",id).put("p_action",action).put("p_expected",revision).put("p_request",request)),value->{if(!session.equals(onlineSession))return;String status=value instanceof org.json.JSONObject?((org.json.JSONObject)value).optString("status"):"";if(!status.isEmpty())farmActionIdV19=null;if("signed_out".equals(status)){signOut();return;}if("ok".equals(status)||"conflict".equals(status)){if("ok".equals(status)&&"buy".equals(action)&&!((org.json.JSONObject)value).optBoolean("replayed"))paymentCueV20();onlineAnimalsV19();return;}String note;switch(status){case "gate_closed":note="ประตูคอกปิด";break;case "level_required":note="เลเวลยังไม่ถึง";break;case "care_required":note="สัตว์ต้องได้รับการดูแล";break;case "isolated":note="สัตว์อยู่คอกพักฟื้น";break;case "insufficient_funds":note="เงินในเกมไม่พอ";break;case "not_ready":note="ผลผลิตยังไม่พร้อม";break;case "no_produce":note="ยังไม่มีผลผลิตให้ขาย";break;default:note="ยังทำรายการไม่ได้ กรุณาลองรายการเดิม";}shopNoticeV19(note);});} private void onlineCropCueV20(String action){switch(action){case "plant":fx("seeds-recorded.mp3");break;case "fertilize":fx("fertilize.ogg");break;case "harvest":fx("fruit-picking-recorded.mp3");break;case "sell_crop":fx("sell.ogg");break;default:break;}}
private void catalogCommandV19(org.json.JSONObject previous,String area,String title,FarmCatalogV19.Area kind,int plot,String action,String id){
 final String session=onlineSession;if(session==null||onlineBusy)return;
 final long revision=previous.optLong("revision");String request=farmActionRequestV19("crop:"+session+":"+area+":"+plot+":"+action+":"+id+":"+revision);if(request==null)return;runOnline(()->onlineRpc("farm_catalog_work_with_xp_v19",new org.json.JSONObject().put("p_session",session).put("p_action",action).put("p_area",area).put("p_plot",plot).put("p_item",id==null?org.json.JSONObject.NULL:id).put("p_expected",revision).put("p_request",request)),value->{
  if(!session.equals(onlineSession))return;
  org.json.JSONObject result=value instanceof org.json.JSONObject?(org.json.JSONObject)value:null;
  String status=result==null?"":result.optString("status");
  if("signed_out".equals(status)){signOut();return;}
  org.json.JSONObject state=result==null?null:result.optJSONObject("state");
  if(!status.isEmpty())farmActionIdV19=null;if("ok".equals(status)&&state!=null){if(!result.optBoolean("replayed"))onlineCropCueV20(action);catalogAreaV19(state,area,title,kind);if(result.optInt("xp_awarded")>0)notice("ได้รับ XP "+result.optInt("xp_awarded"));}else if("conflict".equals(status)||(result!=null&&result.optBoolean("replayed")))openOnlineFarm();
  else shopNoticeV19("no_stock".equals(status)?"ไม่มีเมล็ดหรือต้นพันธุ์ชนิดนี้":"ยังทำรายการในแปลงไม่ได้ โปรดตรวจเวลาและสต็อก");
 });
}
private void onlineWorkMenu(org.json.JSONObject state){resumeLocationV19="work";onlineDockV20=0;onlineDestinationV20=4;
 if(onlineSession==null)return;
 screen();TextView title=label("หน้าทำงาน");if(Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
 if(state.optLong("revision")==0)add(root,"เริ่มฟาร์ม",()->onlineWorkCommand("start",-1));
 else{
  add(root,"ร้านค้า",this::openOnlineShopV19);add(root,"คอกสัตว์",this::onlineAnimalsV19);add(root,"โรงงาน",this::onlineFactoriesV19);add(root,"ขายผลผลิต",()->onlineWorkCommand("sell_crop",-1));
  add(root,"แปลงผัก",()->catalogAreaV19(state,"vegetable","แปลงผัก",FarmCatalogV19.Area.VEGETABLE));
  add(root,"สวน",()->catalogAreaV19(state,"orchard","สวน",FarmCatalogV19.Area.ORCHARD));
  add(root,"ไร่",()->catalogAreaV19(state,"field","ไร่",FarmCatalogV19.Area.FIELD));
  label("กลางทุ่งนา");
  label("ปุ๋ย "+state.optInt("fertilizer")+" หน่วย");
  // Fertilizer is purchased from the catalog shop.
  org.json.JSONObject timing=state.optJSONObject("plot_timing");
  org.json.JSONArray plotsOnline=state.optJSONArray("plots");
  if(plotsOnline!=null)for(int i=0;i<plotsOnline.length();i++){
   final int plot=i;long plantedAt=plotsOnline.optLong(i);boolean planted=plantedAt>0;
   org.json.JSONObject info=timing==null?null:timing.optJSONObject(String.valueOf(i));
   boolean fertilized=info!=null&&info.optBoolean("fertilized");
   add(root,(planted?"เก็บเกี่ยวแปลง ":"ปลูกแปลง ")+(i+1),()->onlineWorkCommand(planted?"harvest":"plant",plot));
   if(planted&&!fertilized) add(root,"ใส่ปุ๋ยแปลง "+(i+1),()->onlineWorkCommand("fertilize",plot));
  }
 }
 add(root,"กลับหน้าฟาร์ม",this::openOnlineFarm);
}
private void onlineWorkCommand(String action,int plot){
 final String session=onlineSession;if(session==null||onlineBusy)return;
 runOnline(()->onlineRpc("farm_work_v19",new org.json.JSONObject().put("p_session",session).put("p_action",action).put("p_plot",plot)),result->{
  if(!session.equals(onlineSession))return;
  if(result instanceof org.json.JSONObject){org.json.JSONObject response=(org.json.JSONObject)result;org.json.JSONObject state=response.optJSONObject("state");if("ok".equals(response.optString("status"))&&state!=null){if(!response.optBoolean("replayed"))onlineCropCueV20(action);onlineWorkMenu(state);return;}if("signed_out".equals(response.optString("status"))){signOut();return;}}
  new BlackDialogBuilder(this).setTitle("ยังทำงานนี้ไม่ได้").setMessage("ตรวจเมล็ด ปุ๋ย ยอดเงิน หรือเวลาเก็บเกี่ยว แล้วลองใหม่").setPositiveButton("ปิด",this::playDialogClose).show();
 });
}
private void onlineAccountV19(){
 if(onlineSession==null)return;
 new BlackDialogBuilder(this).setTitle("บัญชีส่วนตัว").setItems(new String[]{"เปลี่ยนรหัสหกหลัก","เปลี่ยนชื่อที่แสดง"},(dialog,index)->{if(index==0)changeOnlinePinV19();else changeOnlineNameV19();}).setNegativeButton("ปิด",this::playDialogClose).show();
}
private void changeOnlineNameV19(){
 final String session=onlineSession;if(session==null||onlineBusy)return;
 EditText name=new EditText(this);name.setSingleLine(true);name.setHint("ชื่อผู้เล่นใหม่");
 AlertDialog dialog=new BlackDialogBuilder(this).setTitle("เปลี่ยนชื่อที่แสดง").setView(name).setNegativeButton("ยกเลิก",this::playDialogClose).setPositiveButton("บันทึก",null).create();
 dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
  if(onlineBusy||!session.equals(onlineSession))return;
  String next=name.getText().toString().trim();int length=next.codePointCount(0,next.length());
  if(length<1||length>32){name.setError("ใส่ชื่อ 1–32 ตัวอักษร");return;}
  dialog.dismiss();
  runOnline(()->onlineRpc("farm_change_name_v19",new org.json.JSONObject().put("p_session",session).put("p_name",next)),result->{
   if(!session.equals(onlineSession))return;
   notice(Boolean.TRUE.equals(result)?"เปลี่ยนชื่อที่แสดงแล้ว":"เปลี่ยนชื่อไม่สำเร็จ ตรวจชื่อหรือการเชื่อมต่อ แล้วลองใหม่");
  });
 }));dialog.show();
}
private void changeOnlinePinV19(){
 final String session=onlineSession;if(session==null)return;
 LinearLayout fields=new LinearLayout(this);fields.setOrientation(LinearLayout.VERTICAL);fields.setPadding(dp(20),0,dp(20),0);
 EditText oldPin=new EditText(this),newPin=new EditText(this),confirm=new EditText(this);
 oldPin.setHint("รหัสปัจจุบัน");newPin.setHint("รหัสใหม่");confirm.setHint("ยืนยันรหัสใหม่");
 for(EditText field:new EditText[]{oldPin,newPin,confirm}){field.setInputType(18);field.setSingleLine(true);field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6)});fields.addView(field);}
 AlertDialog dialog=new BlackDialogBuilder(this).setTitle("เปลี่ยนรหัสหกหลัก").setView(fields).setNegativeButton("ยกเลิก",this::playDialogClose).setPositiveButton("บันทึก",null).create();
 dialog.setOnShowListener(d->{if(dialog.getWindow()!=null)dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
 dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
  if(onlineBusy||!session.equals(onlineSession))return;
  String oldValue=oldPin.getText().toString(),nextValue=newPin.getText().toString();
  if(!oldValue.matches("[0-9]{6}")){oldPin.setError("กรอกรหัสปัจจุบัน 6 หลัก");return;}
  if(!nextValue.matches("[0-9]{6}")||nextValue.equals(oldValue)){newPin.setError("ตั้งรหัสใหม่ 6 หลักที่ต่างจากรหัสเดิม");return;}
  if(!nextValue.contentEquals(confirm.getText())){confirm.setError("รหัสใหม่ทั้งสองช่องไม่ตรงกัน");return;}
  oldPin.setText("");newPin.setText("");confirm.setText("");dialog.dismiss();
  runOnline(()->onlineRpc("farm_change_pin_v19",new org.json.JSONObject().put("p_session",session).put("p_old_pin",oldValue).put("p_new_pin",nextValue)),value->{
   if(!session.equals(onlineSession))return;
   new BlackDialogBuilder(this).setTitle(Boolean.TRUE.equals(value)?"เปลี่ยนรหัสแล้ว":"เปลี่ยนรหัสไม่สำเร็จ").setMessage(Boolean.TRUE.equals(value)?"ใช้รหัสใหม่ในการเข้าสู่ระบบครั้งถัดไป":"ตรวจรหัสปัจจุบันหรือการเชื่อมต่อ แล้วลองอีกครั้ง").setPositiveButton("ปิด",this::playDialogClose).show();
  });
 });});dialog.show();
}
private void onlineMap(){
 TextView status=new TextView(this);status.setPadding(dp(18),dp(8),dp(18),dp(8));status.setText("กำลังโหลดตำแหน่งผู้เล่น");status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
 ScrollView scroll=new ScrollView(this);scroll.addView(status);
 AlertDialog dialog=new BlackDialogBuilder(this).setTitle("ตำแหน่งผู้เล่นออนไลน์").setView(scroll).setNegativeButton("ปิด",this::playDialogClose).create();
 onlineMapDialog=dialog;dialog.setOnDismissListener(d->{if(onlineMapDialog==dialog)onlineMapDialog=null;});dialog.show();refreshOnlineMap(dialog,status);
}
private void refreshOnlineMap(AlertDialog dialog,TextView status){
 if(onlineSession==null||onlineMapDialog!=dialog||!dialog.isShowing()||isFinishing()||isDestroyed())return;
 final String session=onlineSession;final int x=pos%3,y=pos/3;
 runOnline(()->onlineRpc("farm_presence_v2",new org.json.JSONObject().put("p_session",session).put("p_x",x).put("p_y",y)),value->{
  if(onlineMapDialog!=dialog||!dialog.isShowing())return;
  java.util.ArrayList<OnlineFriendPresence.Position> rows=new java.util.ArrayList<>();
  if(value instanceof org.json.JSONArray){org.json.JSONArray data=(org.json.JSONArray)value;for(int i=0;i<data.length();i++){org.json.JSONObject player=data.optJSONObject(i);if(player!=null&&!player.optString("player").isEmpty())rows.add(new OnlineFriendPresence.Position(player.optString("player"),"ผู้เล่น "+(i+1),"ฟาร์ม",player.optInt("x"),player.optInt("y")));}}
  onlineRows=rows;StringBuilder text=new StringBuilder(value instanceof org.json.JSONArray?"ตำแหน่งของคุณ: "+x+", "+y:"โหลดตำแหน่งไม่สำเร็จ");
  for(OnlineFriendPresence.Position row:onlinePlayers.snapshot())text.append("\n").append(row.displayName).append(": ").append(row.x).append(", ").append(row.y).append(" · ไอดี ").append(row.friendId);
  if(value instanceof org.json.JSONArray&&rows.isEmpty())text.append("\nยังไม่มีผู้เล่นอื่นออนไลน์");status.setText(text.toString());
  h.postDelayed(()->refreshOnlineMap(dialog,status),10000L);
 });
}
private void onlineBalance(){final String session=onlineSession;runOnline(()->onlineRpc("farm_my_credit_v2",new org.json.JSONObject().put("p_session",session)),value->{
 if(value instanceof Number){long satang=((Number)value).longValue();notice(String.format(java.util.Locale.ROOT,"เงินตั้งต้นออนไลน์ %,d.%02d บาท",satang/100,satang%100));}else notice("อ่านยอดออนไลน์ไม่ได้ กรุณาเข้าสู่ระบบใหม่หรือลองอีกครั้ง");
});}
private void onlineGrant(){
 final String session=onlineSession;EditText who=new EditText(this);who.setHint("ไอดีผู้เล่นจากหน้าตำแหน่ง");who.setSingleLine(true);
 new BlackDialogBuilder(this).setTitle("อนุมัติเงินตั้งต้น 500 บาท").setView(who).setNegativeButton("ยกเลิก",this::playDialogClose).setPositiveButton("อนุมัติ 500 บาท",(d,w)->{
  String id=who.getText().toString().trim();try{id=java.util.UUID.fromString(id).toString();}catch(IllegalArgumentException ex){notice("ไอดีผู้เล่นไม่ถูกต้อง");return;}
  final OnlineAdminGateway.Grant grant=new OnlineAdminGateway.Grant(java.util.UUID.randomUUID().toString(),OnlineAdminGateway.Audience.FARM_ACCOUNT,id,50000L);
  runOnline(()->onlineAdmin(session).grant(grant),value->notice(value==OnlineAdminGateway.Result.APPLIED?"อนุมัติเงินตั้งต้น 500 บาทแล้ว":value==OnlineAdminGateway.Result.DENIED?"เซิร์ฟเวอร์ไม่อนุมัติ: ไม่มีสิทธิ์หรือเคยให้เงินแล้ว":"ติดต่อระบบอนุมัติไม่ได้"));
 }).show();
}

void signOut(){clearOnline();p.edit().remove("signed_in").commit();login();}
final String[] categories={"ผัก","ผลไม้","ดอกไม้","สมุนไพร"};
final String[] plants={"ข้าวโพด","คะน้า","ผักบุ้ง","กวางตุ้ง","ผักกาดขาว","ผักกาดหอม","บรอกโคลี","กะหล่ำปลี","กะหล่ำดอก","แครอต","หัวไชเท้า","บีตรูต","แตงกวา","บวบ","ฟักทอง","มะเขือเปราะ","มะเขือยาว","พริกหวาน","มะเขือเทศ","ถั่วฝักยาว","ถั่วลันเตา","กระเจี๊ยบเขียว","หน่อไม้ฝรั่ง","ปวยเล้ง","ขึ้นฉ่าย","แตงโม","แคนตาลูป","มะละกอ","กล้วยน้ำว้า","สับปะรด","มะม่วง","ชมพู่","ฝรั่ง","ส้มเขียวหวาน","ส้มโอ","มะนาว","แก้วมังกร","เสาวรส","ทับทิม","หม่อน","สตรอว์เบอร์รี","บลูเบอร์รี","ราสป์เบอร์รี","องุ่น","ลิ้นจี่","ลำไย","เงาะ","มังคุด","ลองกอง","มะเฟือง","ดาวเรือง","ทานตะวัน","บานชื่น","คอสมอส","บานไม่รู้โรย","หงอนไก่","แพงพวย","บานเย็น","พุด","มะลิ","กุหลาบ","ดาวกระจายเหลือง","เบญจมาศ","พิทูเนีย","เวอร์บีนา","เดซี่","คาร์เนชัน","แอสเตอร์","ลิลลี่","ทิวลิป","ไอริส","ไฮเดรนเยีย","กล้วยไม้","บัว","อัญชัน","กะเพรา","โหระพา","แมงลัก","สะระแหน่","ตะไคร้","ข่า","ขิง","ขมิ้น","กระชาย","ฟ้าทะลายโจร","บัวบก","ว่านหางจระเข้","เตยหอม","ใบมะกรูด","โรสแมรี","ไทม์","ออริกาโน","เสจ","ดิลล์","ผักชี","ผักชีฝรั่ง","ยี่หร่า","เลมอนบาล์ม","คาโมมายล์","ลาเวนเดอร์"};
final int[] stock=new int[plants.length], goods=new int[plants.length], growing=new int[9];
int group=-1, sheet=0;
int cost(int i){return PRICE+i;} int value(int i){return SALE+2*i;} int seconds(int i){return (int)(GROW/1000)+i;}
void loadKinds(){for(int i=0;i<plants.length;i++){stock[i]=p.getInt("stock_"+i,i==0?seeds:0);goods[i]=p.getInt("goods_"+i,i==0?crop:0);}for(int i=0;i<9;i++)growing[i]=p.getInt("growing_"+i,0);}
void saveKinds(android.content.SharedPreferences.Editor e){for(int i=0;i<plants.length;i++)e.putInt("stock_"+i,stock[i]).putInt("goods_"+i,goods[i]);for(int i=0;i<9;i++)e.putInt("growing_"+i,growing[i]);}
void browse(int mode,int cat,int page){group=cat;sheet=page;page(mode);}
void choose(int mode){
if(group<0){for(int i=0;i<4;i++){final int k=i;int count=0;for(int j=i*25;j<i*25+25;j++)if(mode==1||stock[j]>0||(mode==0&&goods[j]>0))count++;if(count>0)add(root,categories[i]+" "+count+" ชนิด",()->browse(mode,k,0));}return;}
add(root,"กลับหมวดหมู่",()->browse(mode,-1,0));java.util.ArrayList<Integer> ids=new java.util.ArrayList<>();for(int i=group*25;i<group*25+25;i++)if(mode==1||stock[i]>0||(mode==0&&goods[i]>0))ids.add(i);
label(categories[group]+" หน้า "+(sheet+1)+" จาก "+Math.max(1,(ids.size()+4)/5));
int from=sheet*5;for(int n=from;n<Math.min(from+5,ids.size());n++){final int i=ids.get(n);if(mode==0)label(plants[i]+" เมล็ด "+stock[i]+" ผลผลิต "+goods[i]);else if(mode==1&&level()<seedLevel(i))label(plants[i]+" ปลดล็อกที่เลเวล "+seedLevel(i));else if(mode==1)add(root,plants[i]+" ซื้อ "+cost(i)+" บาทในเกม โต "+seconds(i)+" วินาที ขาย "+value(i)+" บาทในเกม",()->{orderSeed(i);});else add(root,"ปลูก"+plants[i]+" มี "+stock[i]+" เมล็ด",()->plantAll(i));}
if(sheet>0)add(root,"หน้าก่อน",()->browse(mode,group,sheet-1));if(from+5<ids.size())add(root,"หน้าถัดไป",()->browse(mode,group,sheet+1));
}
boolean inFarm; int section; TextView feedback; float volume=0.20f;
private int onlineDockV20;
void farmDock(ScrollView scroll){
 FrameLayout frame=new FrameLayout(this);frame.addView(scroll,new FrameLayout.LayoutParams(-1,-1));root.setPadding(20,20,20,dp(82));
 LinearLayout nav=new LinearLayout(this);nav.setBackgroundColor(0xff101810);frame.addView(nav,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
 String[] names={"ฟาร์ม","กระเป๋า","ร้านค้า","แผนที่","การตั้งค่า"};int[] pages={30,31,6,32,4};
 int[] icons={android.R.drawable.ic_menu_myplaces,android.R.drawable.ic_menu_save,android.R.drawable.ic_menu_agenda,android.R.drawable.ic_menu_mapmode,android.R.drawable.ic_menu_preferences};
 boolean online=onlineSession!=null&&!inFarm;
 int active=online?onlineDockV20:section==31||section==0?1:section==6||section==1||section==3||section==33?2:section==32?3:section==4?4:0;
 int previous=View.NO_ID;
 for(int i=0;i<names.length;i++){
  final int tab=i;Button item=add(nav,names[i],()->{if(online){openOnlineDockV20(tab);return;}group=-1;sheet=0;page(pages[tab]);});
  item.setId(View.generateViewId());if(previous!=View.NO_ID)item.setAccessibilityTraversalAfter(previous);previous=item.getId();
  item.setAllCaps(false);item.setMinWidth(0);item.setMinimumWidth(0);item.setMinHeight(dp(64));item.setPadding(dp(1),dp(4),dp(1),dp(4));item.setTextSize(10);item.setTextColor(0xffffffff);
  android.graphics.drawable.Drawable icon=getDrawable(icons[i]);if(icon!=null){icon.setTint(0xffffffff);icon.setBounds(0,0,dp(23),dp(23));item.setCompoundDrawables(null,icon,null,null);}
  item.setSelected(i==active);item.setContentDescription(names[i]+(i==active?" กำลังเลือกอยู่":""));item.setBackgroundTintList(android.content.res.ColorStateList.valueOf(i==active?0xff205f36:0xff272727));
 }setContentView(frame);
}
private static final String[] ONLINE_DESTINATIONS_V20={"หน้าฟาร์ม","แปลงผัก","สวนไม้ผล","ไร่","กลางทุ่งนา","คอกสัตว์","อาคารแปรรูป","ร้านค้า"};
private int onlineDestinationV20;
private void openOnlineDockV20(int tab){
 if(onlineBusy){notice("กำลังติดต่อเซิร์ฟเวอร์");return;}
 onlineDockV20=tab;
 switch(tab){
 case 0: travelOnlineV20(0);break;
 case 1: inventoryHomeV20(true);break;
 case 2: showOnlineShopMenuV20();break;
 case 3: showOnlineMapV20();break;
 case 4: showOnlineSettingsV20();break;
 }
}
private void showOnlineMapV20(){
 onlineDockV20=3;screen();label("แผนที่ฟาร์มออนไลน์");label("ตำแหน่งล่าสุด: "+ONLINE_DESTINATIONS_V20[onlineDestinationV20]);label("เลือกแท็กเพื่อเดินทางอัตโนมัติ");
 for(int i=0;i<ONLINE_DESTINATIONS_V20.length;i++){final int dest=i;boolean selected=i==onlineDestinationV20;Button tag=add(root,ONLINE_DESTINATIONS_V20[i]+(selected?" · ตำแหน่งปัจจุบัน":""),()->travelOnlineV20(dest));tag.setSelected(selected);}
}
private void withOnlineStateV20(java.util.function.Consumer<org.json.JSONObject> next){
 final String session=onlineSession;if(session==null){notice("กรุณาเข้าสู่ระบบออนไลน์");return;}if(onlineBusy){notice("กำลังติดต่อเซิร์ฟเวอร์");return;}
 runOnline(()->onlineRpc("farm_load_state_v19",new org.json.JSONObject().put("p_session",session)),value->{
  if(!session.equals(onlineSession))return;
  if(value instanceof org.json.JSONObject)next.accept((org.json.JSONObject)value);else notice("ยังโหลดข้อมูลฟาร์มไม่ได้ กรุณาลองอีกครั้ง");
 });
}
private void travelOnlineV20(int dest){
 if(onlineBusy){notice("กำลังติดต่อเซิร์ฟเวอร์");return;}
 if(dest==0){openOnlineFarm();return;}if(dest==5){onlineAnimalsV19();return;}if(dest==6){onlineFactoriesV19();return;}if(dest==7){showOnlineShopMenuV20();return;}
 withOnlineStateV20(state->{
  if(state.optLong("revision")<=0){onlineWorkMenu(state);notice("กรุณาเริ่มฟาร์มก่อนเดินทาง");return;}
  if(dest==1)catalogAreaV19(state,"vegetable","แปลงผัก",FarmCatalogV19.Area.VEGETABLE);
  else if(dest==2)catalogAreaV19(state,"orchard","สวนไม้ผล",FarmCatalogV19.Area.ORCHARD);
  else if(dest==3)catalogAreaV19(state,"field","ไร่",FarmCatalogV19.Area.FIELD);
  else onlineWorkMenu(state);
  fx("walk.mp3");notice("มาถึง"+ONLINE_DESTINATIONS_V20[dest]+"แล้ว");
 });
}
private void showOnlineShopMenuV20(){
 onlineDockV20=2;onlineDestinationV20=7;screen();label("ร้านค้าออนไลน์");
 add(root,"ซื้อเมล็ดพันธุ์",()->openOnlineShopV19(false));add(root,"ซื้อปุ๋ย",()->openOnlineShopV19(true));add(root,"ซื้อเครื่องมือ",()->pendingMenuV20("ซื้อเครื่องมือ"));add(root,"ซื้อสัตว์",this::onlineAnimalsV19);
 add(root,"ขายผลผลิต",()->new BlackDialogBuilder(this).setTitle("ขายผลผลิต").setMessage("ขายผลผลิตจากทุ่งนาด้วยระบบเดิมหรือไม่").setPositiveButton("ขายผลผลิต",(d,w)->onlineWorkCommand("sell_crop",-1)).setNegativeButton("ยกเลิก",null).show());
}
private void warehouseOnlineV20(){
 withOnlineStateV20(state->inventoryDetailsV20("โกดังเก็บของ",4,state));
}
private void warehouseOfflineV20(){
 new BlackDialogBuilder(this).setTitle("โกดังเก็บของ")
  .setItems(new String[]{"ผลผลิตที่ยังไม่บรรจุกล่อง","คลังกล่องผลผลิต"},(dialog,which)->{
   if(which==0)inventoryDetailsV20("ผลผลิตในโกดัง",4,null);else packPanel();
  }).setNegativeButton("ปิด",null).show();
}
private void inventoryHomeV20(boolean online){
 if(online){onlineDockV20=1;screen();}label("กระเป๋า");String[] labels={"เมล็ดพันธุ์","ปุ๋ย","เครื่องมือ","วัสดุสิ้นเปลือง","ผลผลิต"};
 for(int i=0;i<labels.length;i++){final int kind=i;String title=labels[i];add(root,title,()->{
  if(kind==2||kind==3){pendingMenuV20(title);return;}
  if(online)withOnlineStateV20(state->inventoryDetailsV20(title,kind,state));else inventoryDetailsV20(title,kind,null);
 });}
}
private void inventoryDetailsV20(String title,int kind,org.json.JSONObject state){
 java.util.ArrayList<String> rows=new java.util.ArrayList<>();
 if(kind==1)rows.add("ปุ๋ย "+(state==null?fertilizer:state.optInt("fertilizer"))+" หน่วย");
 else if(state==null){if(kind==0){for(int i=0;i<plants.length;i++)if(stock[i]>0)rows.add(plants[i]+" · "+stock[i]+" เมล็ด");}else{for(int i=0;i<itemCount();i++)if(itemStock(i)>0)rows.add(itemName(i)+" · "+itemStock(i));}}
 else if(kind==0){
  int seeds=state.optInt("seeds");if(seeds>0)rows.add("เมล็ดข้าวในทุ่งนา · "+seeds);org.json.JSONObject stock=state.optJSONObject("shop_stock");
  if(stock!=null)for(FarmCatalogV19.Item item:FarmCatalogV19.ITEMS)if(item.area!=FarmCatalogV19.Area.NONE&&stock.optInt(item.id)>0)rows.add(item.name+" · "+stock.optInt(item.id));
 }else rows.add("ผลผลิตในทุ่งนา · "+state.optInt("crop"));
 new BlackDialogBuilder(this).setTitle(title).setMessage(rows.isEmpty()?"ยังไม่มีของในหมวดนี้":android.text.TextUtils.join("\n",rows)).setPositiveButton("ปิด",null).show();
}
private void showOnlineSettingsV20(){
 onlineDockV20=4;screen();label("การตั้งค่า");add(root,"เสียง",this::soundSettings);
 add(root,"กราฟิก",()->new BlackDialogBuilder(this).setTitle("กราฟิก").setMessage("เมนูใช้พื้นหลังดำเพื่อให้อ่านง่าย").setPositiveButton("ปิด",null).show());
 add(root,"การเข้าถึง",()->new BlackDialogBuilder(this).setTitle("การเข้าถึง").setMessage("เลื่อนทีละปุ่มด้วยโปรแกรมอ่านหน้าจอ แถบล่างประกาศว่าหน้าใดกำลังเลือกอยู่").setPositiveButton("เปิดการตั้งค่าการเข้าถึง Android",(d,w)->{try{startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));}catch(android.content.ActivityNotFoundException ex){notice("อุปกรณ์นี้เปิดการตั้งค่าการเข้าถึงไม่ได้");}}).setNegativeButton("ปิด",null).show());
 add(root,"ข้อมูลผู้เล่น",()->withOnlineStateV20(state->new BlackDialogBuilder(this).setTitle("ข้อมูลผู้เล่น").setMessage("ระดับ "+state.optInt("level",1)+" · ประสบการณ์ "+state.optInt("xp",0)).setNeutralButton("บัญชีส่วนตัว",(d,w)->onlineAccountV19()).setPositiveButton("ปิด",null).show()));
}
int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}


static final String[] FACTORY={"โรงเบเกอรี่ ซ้าย","โรงแปรรูปพืช กลาง","โรงชีส ขวา"}, MADE={"ขนมอบ","ผลผลิตแปรรูป","ชีส"};
static final int[] FLEVEL={2,3,4}, FCOST={20,35,50}, FSECONDS={90,120,180}, FSALE={10,12,22};
final boolean[] factoryOwned=new boolean[3];
final long[] factoryDue=new long[3];
final int[] processed=new int[3];






int itemCount(){return plants.length+7;}
String itemName(int i){int k=i-plants.length;return k<0?plants[i]:k<2?PRODUCT[k]:k<5?MADE[k-2]:PRODUCT[k-3];}
int itemStock(int i){int k=i-plants.length;return k<0?goods[i]:k<2?animalGoods[k]:k<5?processed[k-2]:animalGoods[k-3];}
int itemPrice(int i){int k=i-plants.length;int base=k<0?value(i):k<2?PRODUCT_PRICE[k]:k<5?FSALE[k-2]:PRODUCT_PRICE[k-3];int multiplier=new int[]{75,100,120}[(int)Math.floorMod(powerDay(),3L)];int price=k<0?Math.max(1,base*multiplier/100):base;return p.getLong("publicity_day",Long.MIN_VALUE)==powerDay()?price+Math.max(1,price/10):price;}

void takeItem(int i,int n){int k=i-plants.length;if(k<0){moveLots(i,n,false,null);goods[i]-=n;crop-=n;}else if(k<2)animalGoods[k]-=n;else if(k<5)processed[k-2]-=n;else animalGoods[k-3]-=n;}








void marketStall(){label("แผงตลาด · ผลผลิตจากแปลง สัตว์ และอาคารแปรรูป");boolean any=false;for(int i=0;i<itemCount();i++){final int id=i;if(itemStock(i)<=0)continue;any=true;add(root,"ขาย"+itemName(i)+" หนึ่งชิ้น "+itemPrice(i)+" บาทในเกม · มี "+itemStock(i),()->{int price=itemPrice(id);if(itemStock(id)<=0){page(3);notice("ไม่มี"+itemName(id)+"ให้ขายแล้ว");return;}if(money>Integer.MAX_VALUE-price){notice("บาทในเกมเต็ม");return;}takeItem(id,1);farmMoney((price));if(id<plants.length)earn(5);save();page(3);fx("sell.ogg");notice("ขาย"+itemName(id)+"แล้ว");});}if(!any)label("ยังไม่มีสินค้าให้ขาย");add(root,"กลับลานค้าขาย",()->page(11));}

void loadFactories(){for(int i=0;i<3;i++){factoryOwned[i]=p.getBoolean("factory_owned_"+i,false);factoryDue[i]=p.getLong("factory_due_"+i,0);processed[i]=p.getInt("processed_"+i,0);}}
void saveFactories(SharedPreferences.Editor e){for(int i=0;i<3;i++)e.putBoolean("factory_owned_"+i,factoryOwned[i]).putLong("factory_due_"+i,factoryDue[i]).putInt("processed_"+i,processed[i]);}
String ingredient(int i){return i==0?"ไข่":i==1?plants[0]:"นม";}
boolean factoryReady(int i){return factoryDue[i]>0&&factoryDue[i]<=System.currentTimeMillis();}
private void onlineFactoriesV19(){final String session=onlineSession;if(session==null||onlineBusy)return;runOnline(()->onlineRpc("farm_load_factories_v19",new org.json.JSONObject().put("p_session",session)),value->{if(!session.equals(onlineSession))return;org.json.JSONObject data=value instanceof org.json.JSONObject?(org.json.JSONObject)value:null;if(data!=null&&"signed_out".equals(data.optString("status"))){signOut();return;}org.json.JSONArray rows=data==null?null:data.optJSONArray("factories");long rev=data==null?0:data.optLong("revision");if(rows==null||rev<=0){shopNoticeV19("ยังโหลดโรงงานไม่ได้");return;}onlineDockV20=0;onlineDestinationV20=6;screen();label("โรงงานออนไลน์");add(root,"กลับหน้าฟาร์ม",this::openOnlineFarm);add(root,"เปิดตัวควบคุมสูตร",()->onlineFactoryCommandV19(-1,"recipe_control",-1,rev));for(int i=0;i<FACTORY.length;i++){final int id=i;org.json.JSONObject row=null;for(int n=0;n<rows.length();n++){org.json.JSONObject entry=rows.optJSONObject(n);if(entry!=null&&entry.optInt("factory",-1)==id)row=entry;}label(FACTORY[id]+" · เลเวล "+FLEVEL[id]);if(row==null){add(root,"ซื้อ · "+FCOST[id]+" บาทในเกม",()->onlineFactoryCommandV19(id,"buy",-1,rev));continue;}label("ช่อง "+(row.optInt("slot")+1)+" · "+MADE[id]+" "+row.optInt("goods")+" ชิ้น");if(!row.isNull("ready_at"))label("ผลิตเสร็จเวลา "+row.optString("ready_at"));add(root,"ใช้"+ingredient(id)+" 1 ชิ้น เริ่มผลิต",()->onlineFactoryCommandV19(id,"start",-1,rev));add(root,"เก็บ"+MADE[id],()->onlineFactoryCommandV19(id,"collect",-1,rev));add(root,"ขาย"+MADE[id]+" · "+FSALE[id]+" บาทในเกม",()->onlineFactoryCommandV19(id,"sell",-1,rev));add(root,"ย้ายช่อง · "+FACTORY[id],()->new BlackDialogBuilder(this).setTitle("เลือกช่องใหม่").setItems(new String[]{"ช่อง 1","ช่อง 2","ช่อง 3","ช่อง 4","ช่อง 5","ช่อง 6"},(dialog,slot)->onlineFactoryCommandV19(id,"move",slot,rev)).show());}});} private void onlineFactoryCommandV19(int id,String action,int slot,long revision){final String session=onlineSession;if(session==null||onlineBusy)return;String request=farmActionRequestV19("factory:"+session+":"+id+":"+action+":"+slot+":"+revision);if(request==null)return;boolean building="buy".equals(action)||"move".equals(action);runOnline(()->{org.json.JSONObject args=new org.json.JSONObject().put("p_session",session).put("p_factory",id<0?org.json.JSONObject.NULL:Integer.valueOf(id)).put("p_action",action).put("p_expected",revision).put("p_request",request);if(building)args.put("p_slot",slot<0?org.json.JSONObject.NULL:Integer.valueOf(slot));return onlineRpc(building?"farm_factory_building_v19":"farm_factory_production_v19",args);},value->{if(!session.equals(onlineSession))return;org.json.JSONObject result=value instanceof org.json.JSONObject?(org.json.JSONObject)value:null;String status=result==null?"":result.optString("status");if(!status.isEmpty())farmActionIdV19=null;switch(status){case "signed_out":signOut();return;case "ok":if("buy".equals(action)&&!result.optBoolean("replayed"))paymentCueV20();if(result.optBoolean("discarded"))shopNoticeV19("คัดล็อตที่ไม่ผ่านมาตรฐานช่วงพายุแล้ว");onlineFactoriesV19();return;case "conflict":shopNoticeV19("สถานะเปลี่ยนแล้ว กำลังโหลดใหม่");onlineFactoriesV19();return;case "ingredient_missing":shopNoticeV19("วัตถุดิบไม่พอ");return;case "not_ready":shopNoticeV19("ยังผลิตไม่เสร็จ");return;case "production_pending":shopNoticeV19("มีล็อตค้างอยู่ กรุณาเก็บก่อน");return;case "slot_taken":shopNoticeV19("ช่องไม่ว่าง");return;case "level_required":shopNoticeV19("เลเวลยังไม่ถึง");return;case "insufficient_money":shopNoticeV19("เงินในเกมไม่พอ");return;case "nothing_to_sell":shopNoticeV19("ไม่มีสินค้าให้ขาย");return;default:shopNoticeV19("ยังทำรายการไม่ได้ กรุณาลองรายการเดิม");}});} void factoryArea(){label("พื้นที่อาคารแปรรูป ถัดจากคอกสัตว์");for(int i=0;i<3;i++){final int n=i;label(FACTORY[i]+" · ช่อง "+(buildingSlot(i)+1)+" · เลเวล "+FLEVEL[i]+" · ราคา "+FCOST[i]+" บาทในเกม");add(root,"ซื้อ"+FACTORY[i],()->buyFactory(n));add(root,"ใช้"+ingredient(i)+" 1 ชิ้น ทำ"+MADE[i]+" ใน "+FSECONDS[i]+" วินาที",()->startFactory(n));add(root,"เก็บ"+MADE[i]+" จาก"+FACTORY[i],()->collectFactory(n));}}
void buyFactory(int i){if(factoryOwned[i]){notice("มี"+FACTORY[i]+"แล้ว");return;}if(level()<FLEVEL[i]||money<FCOST[i]){notice("ต้องมีเลเวล "+FLEVEL[i]+" และ "+FCOST[i]+" บาทในเกม");return;}farmMoney(-(FCOST[i]));factoryOwned[i]=true;save();notice("ซื้อ"+FACTORY[i]+"แล้ว");}
void startFactory(int i){if(!factoryOwned[i]){notice("ซื้อ"+FACTORY[i]+"ก่อน");return;}if(factoryDue[i]!=0){notice(factoryReady(i)?"เก็บ"+MADE[i]+"ก่อน":"กำลังผลิต"+MADE[i]);return;}int n=i==0?0:1;if((i==1?goods[0]:animalGoods[n])<=0){notice("ต้องใช้"+ingredient(i)+" 1 ชิ้น");return;}if(i==1){moveLots(0,1,false,null);goods[0]--;crop--;}else animalGoods[n]--;p.edit().putBoolean("factory_offgrade_"+i,!p.getBoolean("factory_recipe_control",false)&&farmHazard()==2).apply();factoryDue[i]=System.currentTimeMillis()+1000L*FSECONDS[i];save();notice("เริ่มผลิต"+MADE[i]+" ใช้เวลา "+FSECONDS[i]+" วินาที");}
void collectFactory(int i){if(!factoryReady(i)){notice(MADE[i]+"ยังไม่พร้อมเก็บ");return;}if(p.getBoolean("factory_offgrade_"+i,false)){p.edit().remove("factory_offgrade_"+i).apply();factoryDue[i]=0;save();notice("ล็อตไม่ผ่านมาตรฐานช่วงพายุ · เปิดตัวควบคุมสูตรก่อนผลิตใหม่");return;}if(processed[i]==Integer.MAX_VALUE){notice("กระเป๋าเต็ม");return;}processed[i]++;factoryDue[i]=0;goalEvent(3);save();fx("harvest.ogg");notice("เก็บ"+MADE[i]+"แล้ว");}
void factoryMarket(){label("สินค้าแปรรูป");for(int i=0;i<3;i++){final int n=i;add(root,"ขาย"+MADE[i]+" ชิ้นละ "+FSALE[i]+" บาทในเกม",()->{if(processed[n]<=0){notice("ไม่มี"+MADE[n]+"ให้ขาย");return;}if(money>Integer.MAX_VALUE-FSALE[n]){notice("บาทในเกมเต็ม");return;}processed[n]--;farmMoney((FSALE[n]));save();fx("sell.ogg");notice("ขาย"+MADE[n]+"แล้ว");});}}
String factoryNotices(){String result="";for(int i=0;i<3;i++)if(factoryReady(i))result+=(result.isEmpty()?"":"; ")+MADE[i]+"พร้อมเก็บที่"+FACTORY[i];return result;}

static final String[] PET={"ไก่","วัว","หมู","ควาย"}, PRODUCT={"ไข่","นม","ปุ๋ยคอกหมู","นมควาย"}, PEN={"เล้าไก่","คอกวัว","คอกหมู","คอกควาย"};
static final int[] PET_PRICE={12,45,20,40}, PET_LEVEL={1,3,1,1}, FEED={2,5,2,2}, PRODUCT_PRICE={6,14,8,16};
static final long[] PRODUCE_TIME={60000L,180000L,120000L,240000L};
final boolean[] petOwned=new boolean[4]; final long[] produceAt=new long[4]; final int[] animalGoods=new int[4];
void loadAnimals(){for(int i=2;i<4;i++){String old=i==2?"raised_pig_":"raised_buffalo_";if(!p.contains("pet_owned_"+i)&&p.getBoolean(old+"owned",false))p.edit().putBoolean("pet_owned_"+i,true).putLong("pet_meal_"+i,p.getLong(old+"feed",System.currentTimeMillis())).putLong("pet_water_"+i,p.getLong(old+"water",System.currentTimeMillis())).apply();}for(int i=0;i<petOwned.length;i++){petOwned[i]=p.getBoolean("pet_owned_"+i,false);produceAt[i]=p.getLong("pet_due_"+i,0);animalGoods[i]=p.getInt("pet_goods_"+i,0);}}
void saveAnimals(SharedPreferences.Editor e){for(int i=0;i<petOwned.length;i++)e.putBoolean("pet_owned_"+i,petOwned[i]).putLong("pet_due_"+i,produceAt[i]).putInt("pet_goods_"+i,animalGoods[i]);}
boolean productReady(int i){return produceAt[i]>0&&produceAt[i]<=System.currentTimeMillis();}
String animalNotices(boolean first){String result="";for(int i=0;i<petOwned.length;i++){if(!petOwned[i])continue;String event=produceAt[i]==0?PET[i]+"หิว":productReady(i)?PRODUCT[i]+"พร้อมเก็บ":"";if(!event.isEmpty()){result+=(first?"":"; ")+PEN[i]+": "+event;first=false;}}return result;}
void animalShop(){for(int i=0;i<petOwned.length;i++){final int n=i;add(root,"ซื้อ"+PET[i]+" "+PET_PRICE[i]+" บาทในเกม ต้องเลเวล "+PET_LEVEL[i],()->{if(petOwned[n]){notice("มี"+PET[n]+"แล้ว");return;}if(level()<PET_LEVEL[n]){notice("ต้องมีเลเวล "+PET_LEVEL[n]);return;}if(money<PET_PRICE[n]){notice("บาทในเกมไม่พอ");return;}farmMoney(-(PET_PRICE[n]));petOwned[n]=true;p.edit().putLong("pet_meal_"+n,System.currentTimeMillis()).putLong("pet_water_"+n,System.currentTimeMillis()).apply();save();notice("ซื้อ"+PET[n]+"แล้ว อยู่ที่"+PEN[n]);});}}
void animalPens(){label("พื้นที่สัตว์เลี้ยง ถัดจากแปลงปลูก");PenMap map=new PenMap();root.addView(map,new LinearLayout.LayoutParams(-1,(int)(250*getResources().getDisplayMetrics().density)));add(root,"ผังคอกตามระยะ",this::showPenSpacing);LinearLayout pens=row();for(int i=0;i<petOwned.length;i++){final int n=i;LinearLayout pen=new LinearLayout(this);pen.setOrientation(LinearLayout.VERTICAL);pens.addView(pen,new LinearLayout.LayoutParams(0,-2,1));TextView title=new TextView(this);title.setText(petLocation(i));pen.addView(title);add(pen,"ให้อาหาร"+PET[i]+" "+FEED[i]+" บาทในเกม",()->feedAnimal(n));add(pen,"เก็บ"+PRODUCT[i],()->collectAnimal(n));}}
void feedAnimal(int i){if(petOwned[i]&&petHealth(i)<50&&p.getLong("feed_fresh_until",0L)<=System.currentTimeMillis()){notice("สัตว์ไม่ยอมกิน ตรวจอาหารหรือพาไปพบสัตวแพทย์");return;}if(!gateOpen()&&!techFeeding){notice("ประตูคอกปิด");return;}if(!petOwned[i]){notice("ยังไม่มี"+PET[i]);return;}if(produceAt[i]!=0){notice(productReady(i)?"เก็บ"+PRODUCT[i]+"ก่อน":"ให้อาหารแล้ว กำลังรอผลผลิต");return;}if(money<FEED[i]){notice("บาทในเกมไม่พอให้อาหาร");return;}farmMoney(-(FEED[i]));p.edit().putLong("pet_meal_"+i,System.currentTimeMillis()).putLong("animal_meals_"+i,Math.min(1000,p.getLong("animal_meals_"+i,0L)+1)).apply();produceAt[i]=System.currentTimeMillis()+PRODUCE_TIME[i];goalEvent(2);save();fx("fertilize.ogg");fx(new String[]{"chicken.mp3","cow.mp3","pig.wav","buffalo.mp3"}[i]);notice("ให้อาหาร"+PET[i]+"แล้ว");}
void collectAnimal(int i){if(!gateOpen()){notice("ประตูคอกปิด");return;}if(isolatedPet(i)){notice("สัตว์ยังอยู่คอกพักฟื้น ไม่เก็บผลผลิต");return;}if(!petOwned[i]||!productReady(i)){notice(PRODUCT[i]+"ยังไม่พร้อมเก็บ");return;}if(animalGoods[i]==Integer.MAX_VALUE){notice("กระเป๋าเต็ม");return;}animalGoods[i]++;produceAt[i]=0;if(i==1)goalEvent(5);save();fx("harvest.ogg");notice("เก็บ"+PRODUCT[i]+" 1 ชิ้นแล้ว");}
void animalMarket(){for(int i=0;i<petOwned.length;i++){final int n=i;add(root,"ขาย"+PRODUCT[i]+" ชิ้นละ "+PRODUCT_PRICE[i]+" บาทในเกม",()->{if(animalGoods[n]==0){notice("ยังไม่มี"+PRODUCT[n]+"ให้ขาย");return;}if(money>Integer.MAX_VALUE-PRODUCT_PRICE[n]){notice("บาทในเกมเต็ม");return;}animalGoods[n]--;farmMoney((PRODUCT_PRICE[n]));save();fx("sell.ogg");notice("ขาย"+PRODUCT[n]+"แล้ว เหลือ "+animalGoods[n]+" ชิ้น");});}}

void notice(String text){
 if(inFarm&&feedback!=null){feedback.setText(text);recordFarmEvent(text);}
 else android.widget.Toast.makeText(this,text,android.widget.Toast.LENGTH_SHORT).show();
}
void playFarmFeedbackCue(){fx("phone-tap.wav");}
// Only validated events may use this local audio mapping; no online transport is active.
OnlineFriendPresence onlineFriendPresence(OnlineFriendPresence.Feed feed, OnlineFriendPresence.Walker walker){
 return new OnlineFriendPresence(feed,walker,asset->runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())fx(asset);}));
}
enum OnlineAudioEvent { JOIN, LEAVE, MESSAGE, SYNC_DONE, SYNC_ERROR, FRIEND_MAP, WALK_STARTED, WALK_FAILED, LOCK_NOTICE, CREDIT_APPLIED }
void playOnlineAudioCue(OnlineAudioEvent event){
 if(event==null)return;
 switch(event){
  case JOIN: fx("launch.ogg");break;
  case LEAVE: case WALK_STARTED: fx("walk.mp3");break;
  case LOCK_NOTICE: fx("tractor-done.ogg");break;
  case CREDIT_APPLIED: fx("credit-grant.mp3");break;
  case MESSAGE: case SYNC_ERROR: fx("phone-tap.wav");break;
  case SYNC_DONE: fx("tractor-done.ogg");break;
  default: fx("phone-tap.wav");break;
 }
}
void recordFarmEvent(String text){if(p==null||!inFarm)return;playFarmFeedbackCue();String old=p.getString("farm_notice_log","");if(!p.getBoolean("keep_farm_history",true)){postFarmAlert(text);return;}if(old.startsWith(text+"\n"))return;String log=text+"\n"+old;p.edit().putString("farm_notice_log",log.substring(0,Math.min(2000,log.length()))).apply();postFarmAlert(text); }
void navBack(){group=-1;sheet=0;page(30); }
static final int[] AREA_PAGES={2,9,10,11};
static final String[] AREA_NAMES={"แปลงปลูก","คอกสัตว์","อาคารแปรรูป","ลานค้าขาย"};
int farmAreaIndex(int page){for(int i=0;i<AREA_PAGES.length;i++)if(AREA_PAGES[i]==page)return i;return -1;}
void plotTags(){
 int plot=pos;
 String tag=p.getString("map_plot_tag_"+plot,"");
 addPlotTagDialog(plot,tag);
}
void addPlotTagDialog(int plot,String tag){
 android.widget.EditText name=new android.widget.EditText(this);
 name.setSingleLine(true);name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(40)});name.setHint("ชื่อแท็กแปลง");name.setText(tag);
 int favorite=p.getInt("map_favorite_plot",-1);
 playFarmFeedbackCue();
 android.app.AlertDialog dialog=new BlackDialogBuilder(this).setTitle("แท็กแปลง "+(plot+1)).setView(name)
 .setPositiveButton("บันทึกแท็ก",(d,w)->{p.edit().putString("map_plot_tag_"+plot,name.getText().toString().trim()).apply();if(board!=null)board.invalidate();notice("บันทึกแท็กแปลงแล้ว");})
 .setNeutralButton("ตั้งแปลงนี้เป็นจุดโปรด",(d,w)->{p.edit().putInt("map_favorite_plot",plot).apply();if(board!=null)board.invalidate();notice("ตั้งจุดโปรดแล้ว");})
 .setNegativeButton(favorite>=0&&favorite<owned?"เลือกแปลงโปรด "+(favorite+1):"ปิด",(d,w)->{if(favorite>=0&&favorite<owned){pos=favorite;page(2);notice("เลือกแปลงโปรด "+(favorite+1));}else playDialogClose(d,w);}).create();
 dialog.show();
}
void walkZones(){if(board!=null)board.zoomTo(1f);
 String[] areas={"แปลงผัก","สวนไม้ผล","กลางทุ่งนา"};int[] pages={2,21,22};
 new BlackDialogBuilder(this).setTitle("เดินไปพื้นที่ฟาร์ม").setItems(areas,(d,i)->{playFarmFeedbackCue();fx("walk.mp3");page(pages[i]);}).setNegativeButton("ปิด",this::playDialogClose).show();
}
void orchardPage(){
 label("สวนไม้ผล · แปลงที่ปลูกไม้ผลแล้ว");boolean any=false;
 for(int i=0;i<owned;i++)if(plots[i]>0&&growing[i]>=0&&growing[i]<plants.length&&fruitTree(growing[i])){final int plot=i;any=true;add(root,plants[growing[i]]+" · แปลง "+(i+1),()->{pos=plot;fx("walk.mp3");branchCare();});}
 if(!any)label("ยังไม่มีไม้ผล · เริ่มปลูกในแปลงเดิมก่อน");
}
void farmAreaNav(int page){
 int i=farmAreaIndex(page);
 TextView area=label("พื้นที่ปัจจุบัน: "+AREA_NAMES[i]);if(Build.VERSION.SDK_INT>=28)area.setAccessibilityHeading(true);
 if(i>0)add(root,"เดินกลับไป"+AREA_NAMES[i-1],()->walkArea(i-1));
 if(i+1<AREA_PAGES.length)add(root,"เดินไป"+AREA_NAMES[i+1],()->walkArea(i+1));
}
void walkArea(int i){if(board!=null)board.zoomTo(1f);
 if(tractorMounted){notice("ต้องลงจากรถไถก่อนเดิน");return;}
 if((i==1||section==AREA_PAGES[1])&&!gateOpen()){notice("ประตูคอกปิด เดินผ่านไม่ได้");return;}
 page(AREA_PAGES[i]);fx("walk.mp3");notice("มาถึง"+AREA_NAMES[i]+"แล้ว");
}
private static final int[] CAMERA_AREAS={2,9,10,11,21,22};
private static final String[][] CAMERA_NEARBY={{"plots","tractor"},{"pens","animals","gate"},{"factory","cold-storage"},{"market"},{"fruit-trees"},{"rice-field","tractor"}};
private float areaCameraScale=1f;
private void applyAreaCamera(int area){boolean near=false;for(int i=0;i<CAMERA_AREAS.length;i++)if(CAMERA_AREAS[i]==area){near=CAMERA_NEARBY[i].length>0;break;}float previous=areaCameraScale;areaCameraScale=near?1.035f:1f;final float target=areaCameraScale;final LinearLayout scene=root;scene.post(()->{if(scene!=root)return;scene.setPivotX(scene.getWidth()*.5f);scene.setPivotY(0f);scene.setScaleX(previous);scene.setScaleY(previous);if(previous!=target)scene.animate().scaleX(target).scaleY(target).setDuration(180).start();});}
private void pendingMenuV20(String title){new BlackDialogBuilder(this).setTitle(title).setMessage(title+" · ยังไม่เปิดใช้งาน ไม่มีการเปลี่ยนข้อมูล").setPositiveButton("ปิด",null).show();}
private void farmHomeV20(){
 label("หน้าฟาร์ม");
 Board preview=new Board(this);preview.setContentDescription("ภาพรวมแปลงปลูก");root.addView(preview,new LinearLayout.LayoutParams(-1,dp(190)));preview.setOnClickListener(v->page(2));
 add(root,"แปลงปลูก",()->page(2));add(root,"คอกสัตว์",()->page(9));add(root,"โกดังเก็บของ",this::warehouseOfflineV20);add(root,"โรงเก็บเครื่องจักร",()->pendingMenuV20("โรงเก็บเครื่องจักร"));add(root,"รถไถ/พาหนะต่าง ๆ",this::tractorMenu);
}
private void mapHomeV20(){
 label("แผนที่ · เลือกจุดหมาย");for(int i=0;i<AREA_NAMES.length;i++){final int area=i;add(root,AREA_NAMES[i],()->walkArea(area));}
 for(int i=0;i<owned;i++){String tag=p.getString("map_plot_tag_"+i,"");if(tag.isEmpty())continue;final int plot=i;add(root,tag+" · แปลง "+(i+1),()->{if(tractorMounted){notice("ต้องลงจากรถไถก่อนเดิน");return;}pos=plot;walkArea(0);});}
}
void page(int page){section=page;board=null;moistureStatus=null;screen();applyAreaCamera(page);TextView header=label("Sunrise Valley Farm");brand(header);if(Build.VERSION.SDK_INT>=28)header.setAccessibilityHeading(true);header.setGravity(Gravity.CENTER_VERTICAL);header.setSingleLine(false);farmClock=label("");farmClock.setPadding(0,Math.round(8*getResources().getDisplayMetrics().density),0,0);if(page==2){board=new Board(this);board.setContentDescription("ภาพแปลงเพาะปลูกปัจจุบัน");board.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);root.addView(board,new LinearLayout.LayoutParams(-1,Math.round(240*getResources().getDisplayMetrics().density)));}stats=label("");progress=label("");progress.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);if(farmAreaIndex(page)>=0)farmAreaNav(page);switch(page){
case 30: farmHomeV20();break;
case 31: inventoryHomeV20(false);break;
case 32: mapHomeV20();break;
case 0:
label("กระเป๋า");add(root,"ฟาร์มออนไลน์",this::onlinePanel);label("เครดิตในเกม: "+localCreditBaht()+" บาท");choose(0);if(seeds+crop==0)label("กระเป๋ายังว่าง");break;
case 6: label("ร้านค้า");add(root,"ซื้อเมล็ดพันธุ์",()->browse(1,-1,0));add(root,"ซื้อปุ๋ย 5 บาทในเกม",this::buyFertilizer);add(root,"ซื้อเครื่องมือ",()->pendingMenuV20("ซื้อเครื่องมือ"));add(root,"ซื้อสัตว์",()->page(33));add(root,"ขายผลผลิต",()->page(3));break;
case 33: label("ซื้อสัตว์");animalShop();add(root,"กลับร้านค้า",()->page(6));break;
case 1:
label("ร้านเมล็ด");choose(1);add(root,"ไปจัดการแปลง",()->page(2));break;
case 2:
label("จัดการแปลง");add(root,"แท็กแปลงและจุดโปรด",this::plotTags);add(root,"กลับหน้าฟาร์ม",this::navBack);moistureControls();add(root,"เทคโนโลยีฟาร์ม",this::farmTech);add(root,"แก้ปัญหาในฟาร์ม",this::farmProblems);add(root,"แก้ปัญหาฟาร์ม ชุดที่ 2",this::farmProblemsTwo);add(root,"โดรนสำรวจแปลง",this::surveyDrone);add(root,"เปิด/ปิดหุ่นยนต์เก็บเกี่ยว",()->{boolean enabled=!harvestRobot();p.edit().putBoolean("harvest_robot",enabled).apply();notice(enabled?"เปิดหุ่นยนต์เก็บเกี่ยวแล้ว":"ปิดหุ่นยนต์เก็บเกี่ยวแล้ว");});label("จำนวนแปลงที่มี: "+owned);

LinearLayout r=row();add(r,"ปลูกทุกแปลง",()->{if(plantableCount()==0){notice("ไม่มีแปลงพร้อมปลูก");return;}browse(5,-1,0);});add(r,"รดน้ำทั้งหมด",this::waterAll);add(root,"เก็บเกี่ยวทั้งหมด",this::harvestAll);add(root,"เตรียมดินด้วยรถไถ",this::tractorMenu);add(root,"ใส่ปุ๋ยอัตโนมัติ",()->{for(int i=0;i<owned;i++)if(plots[i]!=0&&!ready(i)&&!fertilized[i]){pos=i;fertilize();return;}notice("ไม่มีแปลงที่ต้องใส่ปุ๋ย");});add(root,"ถอนวัชพืชอัตโนมัติ",()->autoRemoveThreat(1));add(root,"กำจัดแมลงอัตโนมัติ",()->autoRemoveThreat(2));break;
case 21: orchardPage();break;
case 22: label("กลางทุ่งนา");add(root,"ควบคุมรถไถ",this::tractorMenu);break;
case 9: animalPens();break;
case 10: factoryArea();break;
case 11: label("ลานค้าขาย");add(root,"แผงตลาด",()->page(3));break;
case 3: marketStall();break;
case 8: goalsPage();break;

case 5: label("เลือกเมล็ดสำหรับทุกแปลงที่พร้อม ("+plantableCount()+")");add(root,"กลับไปจัดการแปลง",()->page(2));choose(5);break;
default:
settingsHome();break;
}incident=label("");incident.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);goalNews=label("");goalNews.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);feedback=label("");feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);draw();}

static final String[] QUEST={"ปลูกพืช","เก็บเกี่ยวผลผลิต","ให้อาหารสัตว์","เก็บสินค้าจากอาคารแปรรูป"};
static final int[] QUEST_LEVEL={1,1,1,2}, QUEST_TARGET={2,3,2,2}, QUEST_COINS={8,12,16,22}, QUEST_XP={5,8,10,12};
static final String[] FEST={"เทศกาลเก็บเกี่ยว","เทศกาลนม"}, FEST_GOAL={"เก็บเกี่ยวผลผลิต","เก็บนมจากคอกวัว"};
static final int[] FEST_LEVEL={2,3}, FEST_TARGET={6,4}, FEST_COINS={35,55}, FEST_XP={20,30};
int quest, questCount, fest, festCount; boolean questOpen, festOpen;
String pendingGoals=""; TextView goalNews;
void loadGoals(){quest=p.getInt("quest_id",0);questCount=p.getInt("quest_count",0);questOpen=p.getBoolean("quest_open",false);fest=p.getInt("fest_id",0);festCount=p.getInt("fest_count",0);festOpen=p.getBoolean("fest_open",false);pendingGoals="";if(openGoals()){SharedPreferences.Editor e=p.edit();saveGoals(e);e.apply();}}
void saveGoals(SharedPreferences.Editor e){e.putInt("quest_id",quest).putInt("quest_count",questCount).putBoolean("quest_open",questOpen).putInt("fest_id",fest).putInt("fest_count",festCount).putBoolean("fest_open",festOpen);}
void goalNotice(String msg){pendingGoals+=(pendingGoals.isEmpty()?"":" · ")+msg;}
boolean openGoals(){boolean changed=false;if(quest<QUEST.length&&!questOpen&&level()>=QUEST_LEVEL[quest]){questOpen=true;changed=true;goalNotice("ภารกิจใหม่: "+QUEST[quest]);}if(fest<FEST.length&&!festOpen&&level()>=FEST_LEVEL[fest]){festOpen=true;changed=true;goalNotice("เริ่ม"+FEST[fest]);}return changed;}
void goalEvent(int event){if(questOpen&&event==quest&&questCount<QUEST_TARGET[quest]&&++questCount==QUEST_TARGET[quest])goalNotice("ทำภารกิจ "+QUEST[quest]+" สำเร็จ รับรางวัลที่หน้าภารกิจและเทศกาล");if(festOpen&&event==(fest==0?1:5)&&festCount<FEST_TARGET[fest]&&++festCount==FEST_TARGET[fest])goalNotice(FEST[fest]+" สำเร็จ รับรางวัลพิเศษได้แล้ว");}
void showGoalNews(){if(goalNews!=null&&!pendingGoals.isEmpty()){goalNews.setText(pendingGoals);recordFarmEvent(pendingGoals);pendingGoals="";}}
void goalsPage(){label("ภารกิจและเทศกาล");add(root,"กลับฟาร์ม",()->page(2));label("ภารกิจ · ทำได้ทีละภารกิจ");if(quest>=QUEST.length)label("ทำภารกิจครบแล้ว");else if(!questOpen)label("ภารกิจถัดไปปลดล็อกที่เลเวล "+QUEST_LEVEL[quest]);else{label(QUEST[quest]+" "+questCount+" จาก "+QUEST_TARGET[quest]+" · รางวัล "+QUEST_COINS[quest]+" บาทในเกม และ "+QUEST_XP[quest]+" XP");if(questCount>=QUEST_TARGET[quest])add(root,"รับรางวัลภารกิจ",()->claimGoal(false));}label("เทศกาลตามความคืบหน้า");if(fest>=FEST.length)label("ทำเทศกาลครบแล้ว");else if(!festOpen)label(FEST[fest]+" ปลดล็อกที่เลเวล "+FEST_LEVEL[fest]);else{label(FEST[fest]+" · "+FEST_GOAL[fest]+" "+festCount+" จาก "+FEST_TARGET[fest]+" · รางวัลพิเศษ "+FEST_COINS[fest]+" บาทในเกม และ "+FEST_XP[fest]+" XP");if(festCount>=FEST_TARGET[fest])add(root,"รับรางวัลพิเศษเทศกาล",()->claimGoal(true));}}
void claimGoal(boolean festival){if(festival?(!festOpen||festCount<FEST_TARGET[fest]):(!questOpen||questCount<QUEST_TARGET[quest])){page(8);notice("ยังไม่พร้อมรับรางวัล");return;}int coins=festival?FEST_COINS[fest]:QUEST_COINS[quest], reward=festival?FEST_XP[fest]:QUEST_XP[quest];if(money>Integer.MAX_VALUE-coins){notice("บาทในเกมเต็ม");return;}farmMoney((coins));earn(reward);if(festival){fest++;festCount=0;festOpen=false;}else{quest++;questCount=0;questOpen=false;}String prior=goalNews==null?"":goalNews.getText().toString();save();if(goalNews!=null&&!goalNews.getText().toString().equals(prior))pendingGoals=goalNews.getText().toString();fx("sell.ogg");page(8);notice("รับรางวัลแล้ว "+coins+" บาทในเกม และ "+reward+" XP");}

void vol(float delta){volume=Math.max(0f,Math.min(1f,volume+delta));deviceSettingsV19().edit().putFloat("volume",volume).apply();notice("ระดับเสียงเกม "+Math.round(volume*100)+" เปอร์เซ็นต์");}
String plotLabel(int i){return plotBaseLabel(i)+(i<owned&&plots[i]>0?(p.getBoolean("leaf_scorch_"+i,false)?" · ใบไหม้":"")+(p.getBoolean("branch_damage_"+i,false)?" · กิ่งหัก":""):"");}
String plotBaseLabel(int i){if(i>=owned)return "แปลง "+(i+1)+" แถว 3 ช่อง "+(1+i%3)+" ซื้อ "+plotCost(i)+" บาทในเกม ต้องเลเวล "+plotLevel(i)+(i>owned?" และต้องซื้อแปลงก่อนหน้า":"");return "แปลง "+(i+1)+" แถว "+(1+i/3)+" ช่อง "+(1+i%3)+(i==pos?" เลือกอยู่":"")+(plots[i]==0?"":" "+plants[growing[i]])+" "+(plots[i]==0?soilLabel(i):plots[i]==1?"รอน้ำ":ready(i)?"เก็บได้":"กำลังโต")+(fertilized[i]?" ใส่ปุ๋ยแล้ว":"")+threatLabel(i);}
@Override public void onBackPressed(){if(inFarm&&section!=0)navBack();else if(onlineSession!=null)exitOnlineFarmV19();else super.onBackPressed();}
int fertilizer;
TextView incident;
final java.util.Random farmRandom=new java.util.Random();
final boolean[] fertilized=new boolean[9];
final int[] threats=new int[9];
final long[] weedAt=new long[9], pestAt=new long[9];
void loadCare(){fertilizer=p.getInt("fertilizer",0);for(int i=0;i<9;i++){fertilized[i]=p.getBoolean("fertilized_"+i,false);threats[i]=p.getInt("threats_"+i,0);weedAt[i]=p.getLong("weed_at_"+i,0);pestAt[i]=p.getLong("pest_at_"+i,0);}}
void saveCare(SharedPreferences.Editor e){e.putInt("fertilizer",fertilizer);for(int i=0;i<9;i++)e.putBoolean("fertilized_"+i,fertilized[i]).putInt("threats_"+i,threats[i]).putLong("weed_at_"+i,weedAt[i]).putLong("pest_at_"+i,pestAt[i]);}
String threatLabel(int i){return ((threats[i]&1)!=0?" มีวัชพืช":"")+((threats[i]&2)!=0?" มีแมลงศัตรูพืช":"");}
long randomThreat(long start,long end){return farmRandom.nextInt(100)<45?start+(end-start)*(20+farmRandom.nextInt(46))/100:0;}
void scheduleThreats(int i){long now=System.currentTimeMillis();weedAt[i]=p.getBoolean("mulch_"+i,false)?0:randomThreat(now,plots[i]);pestAt[i]=p.getBoolean("repellent_border_"+i,false)||p.getLong("pest_shield_"+i,0L)>now?0:randomThreat(now,plots[i]);}
void checkThreats(){long now=System.currentTimeMillis();boolean changed=false;for(int i=0;i<9;i++){if(plots[i]<=1)continue;if(weedAt[i]!=0&&weedAt[i]<=now){weedAt[i]=0;threats[i]|=1;changed=true;}if(pestAt[i]!=0&&pestAt[i]<=now){pestAt[i]=0;threats[i]|=2;changed=true;}}if(changed)save();}
void buyFertilizer(){if(money<5){notice("เงินไม่พอซื้อปุ๋ย");return;}farmMoney(-(5));fertilizer++;save();notice("ซื้อปุ๋ย 1 หน่วยแล้ว");}
void fertilize(){int i=pos;if(plots[i]==0||ready(i)||fertilized[i]){notice("เลือกแปลงที่ปลูกแล้ว ยังไม่โตเต็มที่ และยังไม่ได้ใส่ปุ๋ย");return;}if(fertilizer==0){notice("ไม่มีปุ๋ย ซื้อได้ที่ร้านค้า");return;}fertilizer--;fertilized[i]=true;adjustMinerals(i,12,8,10);if(plots[i]>1){long now=System.currentTimeMillis();plots[i]=now+Math.max(1,(plots[i]-now)*65/100);if(weedAt[i]>now)weedAt[i]=now+(weedAt[i]-now)*65/100;if(pestAt[i]>now)pestAt[i]=now+(pestAt[i]-now)*65/100;}save();fx("fertilize.ogg");notice("ใส่ปุ๋ยแล้ว พืชจะโตเร็วขึ้น");}
void removeThreat(int flag){checkThreats();if((threats[pos]&flag)==0){notice(flag==1?"แปลงนี้ไม่มีวัชพืช":"แปลงนี้ไม่มีแมลงศัตรูพืช");return;}threats[pos]&=~flag;if(flag==1){int waste=p.getInt("farm_waste",0);if(waste<Integer.MAX_VALUE)p.edit().putInt("farm_waste",waste+1).apply();}earn(4);save();fx(flag==1?"weed.ogg":"pest.ogg");notice(flag==1?"ถอนวัชพืชแล้ว":"กำจัดแมลงแล้ว");}
final int[] soil=new int[9];
int tillPlot=-1;
long tillStart,tillEnd;
boolean tractorOn, tractorMounted;
int tractorStream;
static final long FIELD_ROUND_MS=1500L;
static long plowMs(int rai){return Math.min(5,Math.max(1,rai))*60000L;}
void refreshTractorSound(){
 if(tractorStream!=0){audio.stop(tractorStream);tractorStream=0;}
 if(!tractorOn||tillPlot==-1)return;
 Integer id=sample.get("tractor-plow.mp3");
 float v=soundLevel("tractor-plow.mp3");if(id!=null&&readyAudioSamples.contains(id)&&v>0)tractorStream=audio.play(id,v,v,1,-1,1f);
}
@Override protected void onPause(){pin="";eyeStarted=0;if(tractorStream!=0){audio.stop(tractorStream);tractorStream=0;}super.onPause();}
@Override protected void onResume(){super.onResume();eyeStarted=android.os.SystemClock.elapsedRealtime();if(inFarm)refreshTractorSound();}
static final String[] SOIL_LABEL={"พร้อมปลูก","ต้องไถพรวนดิน","ต้องไถยกร่อง","ต้องปล่อยน้ำเข้าแปลง"};
boolean canPlant(int i){return !autoTilling&&i>=0&&i<owned&&plots[i]==0&&soil[i]==0;}
String soilLabel(int i){return tillPlot==i?"กำลังไถพรวนดิน จุด "+Math.max(1,1+(System.currentTimeMillis()-tillStart)/5000)+" จาก "+((tillEnd-tillStart)/5000):SOIL_LABEL[soil[i]];}
void loadSoil(){
 for(int i=0;i<soil.length;i++)soil[i]=Math.max(0,Math.min(3,p.getInt("soil_stage_"+i,0)));
 tillPlot=p.getInt("soil_work_plot",-1);tillStart=p.getLong("soil_work_start",0);tillEnd=p.getLong("soil_work_end",0);
 if(tillEnd<=tillStart||(tillPlot!=-2&&(tillPlot<0||tillPlot>=owned||plots[tillPlot]!=0||soil[tillPlot]!=1)))tillPlot=-1;
 tractorMounted=tractorOn=tillPlot!=-1;
 refreshTractorSound();
}
void saveSoil(android.content.SharedPreferences.Editor e){
 for(int i=0;i<soil.length;i++)e.putInt("soil_stage_"+i,soil[i]);
 e.putInt("soil_work_plot",tillPlot).putLong("soil_work_start",tillStart).putLong("soil_work_end",tillEnd);
}
void tickSoil(){if(tillPlot!=-1&&System.currentTimeMillis()>=tillEnd){if(tillPlot>=0)soil[tillPlot]=2;tillPlot=-1;tractorWear();refreshTractorSound();save();fx("tractor-done.ogg");notice("การไถดินเสร็จสิ้นแล้ว");}}
void centerRound(){
 if(!tractorMounted||!tractorOn||tillPlot!=-1){notice("ต้องขึ้นรถ สตาร์ตเครื่อง และรอให้งานเดิมเสร็จ");return;}
 tillPlot=-2;tillStart=System.currentTimeMillis();tillEnd=tillStart+FIELD_ROUND_MS;save();refreshTractorSound();h.postDelayed(()->{if(inFarm)tickSoil();},FIELD_ROUND_MS);notice("กำลังไถกลางทุ่งนา 1 จุด");
}
private boolean autoTilling;
private void tractorMenu(){
 if(autoTilling){new BlackDialogBuilder(this).setTitle("รถไถกำลังทำงาน").setMessage("รอให้งานเตรียมดินเสร็จก่อน").setPositiveButton("ปิด",null).show();return;}
 new BlackDialogBuilder(this).setTitle("เลือกงานรถไถ").setItems(new String[]{"เริ่มไถแปลงผักหรือสวน","เริ่มเตรียมแปลงไม้ใหญ่","เริ่มไถนา","หยุดเครื่อง"},(d,i)->{if(i==3)tractorAction(-1,4,"หยุดเครื่อง");else startAutoTill(i);}).setNegativeButton("ปิด",null).show();
}
private void startAutoTill(int mode){
 if(!inFarm||autoTilling||tillPlot!=-1)return;
 final int plot=pos;if(plot<0||plot>=owned||plots[plot]!=0){notice("เลือกแปลงว่างก่อนเริ่มไถ");return;}
 if(p.getInt("tractor_wear",0)>=100){notice("รถไถเสีย กรุณาซ่อมก่อนใช้งาน");return;}
 if(!useTractorFuel())return;
 final String[][] stages={{"เคลียร์พื้นที่","ไถดะ","ไถพรวน","ยกแปลงและปรับหน้าดิน"},{"เคลียร์พื้นที่และกำหนดตำแหน่งหลุม","ไถดะลึก","ไถพรวนและปรับปรุงดิน","ขุดหลุมปลูก"},{"เตรียมพื้นที่","สตาร์ตเครื่องไถ","ไถดิน","ตกแต่งแปลง"}};
 autoTilling=true;tractorMounted=true;autoTillStep(plot,mode,stages[mode],0);
}
private void autoTillStep(int plot,int mode,String[] stages,int step){
 if(!inFarm||isFinishing()||isDestroyed()||plots[plot]!=0){autoTilling=false;tractorOn=false;refreshTractorSound();return;}
 if(step>=stages.length){autoTilling=false;tractorOn=false;soil[plot]=0;tractorWear();save();refreshTractorSound();fx("tractor-done.ogg");notice("เตรียมดินแปลง "+(plot+1)+" เสร็จแล้ว");return;}
 if(step==0){threats[plot]&=~1;save();fx("walk.mp3");}
 if(step==1){tractorOn=true;refreshTractorSound();fx("tractor-start.wav");}
 if(step==2)fx("tractor-plow.mp3");
 if(step==3)fx("tractor-stop.wav");
 if(feedback!=null)feedback.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
 notice("ขั้น "+(step+1)+" จาก 4: "+stages[step]);
 h.postDelayed(()->autoTillStep(plot,mode,stages,step+1),step==2?4500L:2300L);
}
void tractorAction(int plot,int action,String name){if(autoTilling){notice("รถไถกำลังเตรียมดินอัตโนมัติ");return;}
 String reason=null;
 if(action!=4&&p.getInt("tractor_wear",0)>=100){notice("รถไถเสีย กรุณาซ่อมก่อนใช้งาน");return;}
 if(action==0){if(tractorOn)reason="เครื่องทำงานอยู่แล้ว";else{tractorOn=true;fx("tractor-start.wav");refreshTractorSound();}}
 else if(action==4){if(tillPlot!=-1)reason="ต้องทำกิจกรรมปัจจุบันให้เสร็จก่อน";else if(!tractorOn)reason="เครื่องหยุดอยู่แล้ว";else{tractorOn=false;refreshTractorSound();}}
 else if(tillPlot!=-1)reason="ต้องทำกิจกรรมปัจจุบันให้เสร็จก่อน";
 else if(plot<0||plot>=owned||plots[plot]!=0)reason="ต้องเลือกแปลงว่างที่เป็นเจ้าของ";
 else if(soil[plot]!=action)reason="สถานะแปลง: "+soilLabel(plot);
 else if(action!=3&&!tractorOn)reason="ต้องสตาร์ตเครื่องก่อน";
 else if(action==1){if(!useTractorFuel())return;tillPlot=plot;tillStart=System.currentTimeMillis();tillEnd=tillStart+plowMs(plot+1);save();refreshTractorSound();}
 else{soil[plot]=action==2?3:0;save();if(action==3)fx("water-pump.mp3");}
 String message="คุณได้เลือก "+name+(reason!=null?" รายการนี้ยังไม่สามารถใช้งานได้: "+reason:action==1?" เวลาทำงาน "+(plowMs(plot+1)/60000L)+" นาที":"");
 notice(message);
}
int plantableCount(){int n=0;for(int i=0;i<owned;i++)if(canPlant(i))n++;return n;}
int nextSoilPlot(int stage){for(int i=0;i<owned;i++)if(plots[i]==0&&soil[i]==stage)return i;return -1;}
void autoRemoveThreat(int flag){checkThreats();for(int i=0;i<owned;i++)if((threats[i]&flag)!=0){pos=i;removeThreat(flag);return;}notice("ไม่พบปัญหานี้ในแปลง");}
void plantAll(int seed){int total=plantableCount();if(total==0){notice("ไม่มีแปลงพร้อมปลูก");return;}if(stock[seed]<total||seeds<total){notice("ต้องมีเมล็ด "+total+" เมล็ดเพื่อปลูกทุกแปลงที่พร้อม");return;}int germinated=0;for(int i=0;i<owned;i++){if(!canPlant(i))continue;sowPlot(i,seed);if(plots[i]==1)germinated++;}save();if(germinated>0)fx("plant.wav");page(2);notice("ปลูก"+plants[seed]+" · งอก "+germinated+" จาก "+total+" แปลง");}
int dryPlots(){int count=0;for(int i=0;i<owned;i++)if(plots[i]==1)count++;return count;}
boolean sensorWatering(){return p.getBoolean("sensor_watering",false);}
void moistureControls(){
 moistureStatus=label("");moistureStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
 add(root,sensorWatering()?"ปิดรดน้ำอัตโนมัติตามเซ็นเซอร์":"เปิดรดน้ำอัตโนมัติตามเซ็นเซอร์",()->{
  boolean enable=!sensorWatering();p.edit().putBoolean("sensor_watering",enable).apply();page(2);notice(enable?"เปิดรดน้ำตามเซ็นเซอร์แล้ว":"ปิดรดน้ำตามเซ็นเซอร์แล้ว");
 });
}
static final String[] PROBLEM_NAMES={"พืชเหี่ยวเฉา","แมลงศัตรูพืช","วัชพืชปกคลุม","ดินเสื่อม","สัตว์ป่า","สัตว์เลี้ยงป่วย","เครื่องจักรเสีย","น้ำไม่พอ","น้ำท่วม","ผลผลิตเน่าง่าย","โรงเรือนเสียหาย","คอกสกปรก","ราคาตลาดตก","เมล็ดไม่งอก","แสงไม่พอ","ไฟฟ้าขัดข้อง","","สัตว์ไม่กินอาหาร","เงินทุนไม่พอ","พื้นที่ไม่พอ"};
static final String[] PROBLEM_HELP={"ตรวจดินก่อน หากแห้งให้รดน้ำ หากแฉะให้ระบายน้ำ","พืชไล่แมลงเป็นทางเลือกธรรมชาติ หรือกำจัดแมลงในแปลงที่พบ","ถอนหรือไถถอนวัชพืชก่อนแย่งธาตุอาหาร","หมุนเวียนชนิดพืชและเติมปุ๋ยอินทรีย์","ใช้รั้วหรือสุนัขเฝ้าฟาร์ม","แยกสัตว์ป่วยและพาไปพบสัตวแพทย์","หยุดเครื่องและซ่อมก่อนใช้ใหม่","สำรองน้ำและลดการใช้น้ำ","ระบายน้ำ ยกแปลง และย้ายสัตว์ไปที่สูง","เก็บเย็นหรือแปรรูปทันที","ซ่อมโรงเรือนและย้ายพืชบอบบางไปที่ปลอดภัย","ทำความสะอาดคอกเพื่อป้องกันโรค","แปรรูปหรือรอราคาฟื้น","ตรวจคุณภาพเมล็ด ดิน และอุณหภูมิ","ตัดกิ่งที่บังแสงหรือย้ายไปบริเวณแดดดี","ใช้โซลาร์หรือเครื่องปั่นไฟสำรอง","","ตรวจอาหารและสุขภาพสัตว์","ลดรายจ่ายและเลือกพืชที่ขายได้ไว","จัดสรรแปลงเดิมให้คุ้มก่อนขยายพื้นที่ หากพร้อมจึงซื้อแปลงถัดไป"};
void farmProblems(){
 String[] entries=new String[PROBLEM_NAMES.length-1];for(int i=0;i<entries.length;i++)entries[i]=(i+1)+". "+PROBLEM_NAMES[i<16?i:i+1];
 new BlackDialogBuilder(this).setTitle("แก้ปัญหาในฟาร์ม ชุดที่ 1").setItems(entries,(d,i)->{playFarmFeedbackCue();showFarmProblem(i<16?i:i+1);}).setNegativeButton("ปิด",this::playDialogClose).show();
}
void showFarmProblem(int i){
 android.app.AlertDialog.Builder dialog=new BlackDialogBuilder(this).setTitle(PROBLEM_NAMES[i]).setMessage(PROBLEM_HELP[i]).setNegativeButton("กลับ",(d,w)->{playFarmFeedbackCue();farmProblems();});
 switch(i){
 case 0:dialog.setNeutralButton("ระบายน้ำแฉะ",(d,w)->{playFarmFeedbackCue();drainWetPlot();}).setMessage(PROBLEM_HELP[i]+"\nแปลงที่เลือก: "+plotLabel(pos)+"\nความชื้น "+plotMoisture(pos)+"% · น้ำสำรอง "+tank()+"/100").setPositiveButton("รดน้ำด้วยระบบเดิม",(d,w)->{playFarmFeedbackCue();waterAll();});break;
 case 1:dialog.setNeutralButton("ปลูกพืชไล่แมลงรอบแปลง · 2 บาทในเกม",(d,w)->{playFarmFeedbackCue();plantRepellent();}).setPositiveButton("เลือกปริมาณสารในเกม",(d,w)->{playFarmFeedbackCue();pestDosePanel();});break;
 case 2:dialog.setNeutralButton("ไถถอนวัชพืช",(d,w)->{playFarmFeedbackCue();tractorWeed();}).setPositiveButton("ถอนวัชพืชในแปลงที่พบ",(d,w)->{playFarmFeedbackCue();autoRemoveThreat(1);});break;
 case 3:dialog.setPositiveButton("วางแผนหมุนเวียนพืช",(d,w)->{playFarmFeedbackCue();rotationPanel();}).setNeutralButton("ทำปุ๋ยอินทรีย์",(d,w)->{playFarmFeedbackCue();recyclePanel();});break;
 case 4:dialog.setPositiveButton("สร้างรั้วกันสัตว์ป่า",(d,w)->{playFarmFeedbackCue();buildWildFence();});break;
 case 5:dialog.setPositiveButton("พาไปพบสัตวแพทย์",(d,w)->{playFarmFeedbackCue();vetPanel();}).setNeutralButton("จัดคอกแยก",(d,w)->{playFarmFeedbackCue();isolationPanel();});break;
 case 17:dialog.setPositiveButton("ตรวจอาหารสัตว์",(d,w)->{playFarmFeedbackCue();feedQualityPanel();}).setNeutralButton("ตรวจสุขภาพ",(d,w)->{playFarmFeedbackCue();animalScan();});break;
 case 6:dialog.setPositiveButton("ตรวจและซ่อมรถไถ",(d,w)->{playFarmFeedbackCue();tractorRepair();});break;
 case 7:dialog.setPositiveButton("จัดการบ่อเก็บน้ำ",(d,w)->{playFarmFeedbackCue();pondPanel();}).setNeutralButton(p.getBoolean("water_saver",false)?"ปิดโหมดประหยัดน้ำ":"เปิดโหมดประหยัดน้ำ",(d,w)->{boolean enabled=!p.getBoolean("water_saver",false);p.edit().putBoolean("water_saver",enabled).apply();notice(enabled?"ประหยัดน้ำ: ใช้ 7 หน่วยต่อแปลง":"กลับมาใช้น้ำ 10 หน่วยต่อแปลง");});break;
 case 8:dialog.setPositiveButton("ย้ายสัตว์ขึ้นที่สูง",(d,w)->{playFarmFeedbackCue();elevateAnimals();}).setNeutralButton("ยกแปลงที่เลือก · 3 บาทในเกม",(d,w)->{playFarmFeedbackCue();raiseSelectedPlot();});break;
 case 9:dialog.setPositiveButton("ห้องเย็น",(d,w)->{playFarmFeedbackCue();coldPanel();}).setNeutralButton("ไปแปรรูป",(d,w)->{playFarmFeedbackCue();walkArea(2);});break;
 case 10:dialog.setPositiveButton("ซ่อมโรงเรือน · 6 บาทในเกม",(d,w)->{playFarmFeedbackCue();repairGreenhouse();}).setNeutralButton("ย้ายพืชไปแปลงยกสูง",(d,w)->{playFarmFeedbackCue();transplantPanel(true);});break;
 case 12:dialog.setMessage(PROBLEM_HELP[i]+"\nราคาแปรตามรอบวันในเกม · "+new String[]{"ราคาต่ำ","ราคาปกติ","ราคาสูง"}[(int)Math.floorMod(powerDay(),3L)]).setPositiveButton("เดินไปอาคารแปรรูป",(d,w)->{playFarmFeedbackCue();walkArea(2);});break;
 case 11:dialog.setPositiveButton("ทำความสะอาดคอก",(d,w)->{playFarmFeedbackCue();cleanPens();});break;
 case 13:dialog.setPositiveButton("ตรวจการงอก",(d,w)->{playFarmFeedbackCue();germinationPanel();});break;
 case 14:dialog.setPositiveButton("ตัดกิ่งบังแสง",(d,w)->{playFarmFeedbackCue();trimShade();}).setNeutralButton("ย้ายไปแปลงที่แสงดีกว่า",(d,w)->{playFarmFeedbackCue();transplantPanel(false);});break;
 case 15:dialog.setPositiveButton("เครื่องปั่นสำรอง",(d,w)->{playFarmFeedbackCue();generatorPanel();}).setNeutralButton("ตรวจแบตเตอรี่",(d,w)->{playFarmFeedbackCue();powerControls();});break;
 case 18:dialog.setPositiveButton("ดูพืชขายเร็ว",(d,w)->{playFarmFeedbackCue();fastCashPanel();}).setNeutralButton("ดูบัญชี",(d,w)->{playFarmFeedbackCue();farmLedger();});break;
 case 19:dialog.setNeutralButton("ผังแปลง",(d,w)->{playFarmFeedbackCue();plotPlanner();}).setMessage(PROBLEM_HELP[i]+"\nใช้งานได้ "+owned+"/"+plots.length+" แปลง · พร้อมปลูก "+plantableCount()+" แปลง").setPositiveButton(owned<plots.length?"ดูแปลงที่ขยายได้":"กลับไปจัดแปลง",(d,w)->{fx("phone-tap.wav");page(2);if(owned<plots.length)selectPlot(owned);});break;
 }dialog.show();
}
void isolationPanel(){fx("phone-tap.wav");
 java.util.ArrayList<Integer> ids=new java.util.ArrayList<>();java.util.ArrayList<String> names=new java.util.ArrayList<>();for(int j=0;j<petOwned.length;j++)if(petOwned[j]){ids.add(j);names.add(PET[j]+" · "+(isolatedPet(j)?"อยู่คอกแยก":"อยู่คอกปกติ"));}
 if(ids.isEmpty()){notice("ยังไม่มีสัตว์เลี้ยง");return;}
 new BlackDialogBuilder(this).setTitle("คอกแยกสัตว์ป่วยในเกม").setItems(names.toArray(new String[0]),(d,s)->{playFarmFeedbackCue();int j=ids.get(s);boolean was=isolatedPet(j);p.edit().putBoolean("pet_isolation_"+j,!was).apply();notice(was?"ย้ายกลับคอกปกติ":"แยกสัตว์เข้าคอกพักฟื้นแล้ว");}).setNegativeButton("ปิด",this::playDialogClose).show();
}
boolean isolatedPet(int i){return p.getBoolean("pet_isolation_"+i,false);}
int plotMoisture(int i){if(plots[i]==1)return 20;if(plots[i]==0)return 40;long wet=p.getLong("plot_wet_until_"+i,0L);return wet>System.currentTimeMillis()?95:65;}
void drainWetPlot(){int i=pos;long now=System.currentTimeMillis();if(p.getBoolean("drain_blocked",false)){notice("คลองอุดตัน ต้องขุดลอกก่อน");return;}if(plotMoisture(i)<90){notice("แปลงนี้ไม่แฉะ ไม่ต้องระบายน้ำ");return;}long penalty=p.getLong("plot_wet_penalty_"+i,0L);if(plots[i]>now)plots[i]=Math.max(now,plots[i]-penalty);p.edit().remove("plot_wet_until_"+i).remove("plot_wet_penalty_"+i).apply();save();notice("ระบายน้ำขังออกจากแปลง "+(i+1)+" แล้ว");}
void raiseSelectedPlot(){int i=pos;if(plots[i]>0){notice("เก็บผลผลิตก่อนยกแปลง");return;}if(p.getBoolean("raised_plot_"+i,false)){notice("แปลงนี้ยกสูงแล้ว");return;}if(money<3){notice("ต้องมี 3 บาทในเกมเพื่อยกแปลง");return;}farmMoney(-3);p.edit().putBoolean("raised_plot_"+i,true).apply();save();notice("ยกแปลง "+(i+1)+" แล้ว ลดโอกาสน้ำขังจากฝน");}
void plantRepellent(){int i=pos;if(p.getBoolean("repellent_border_"+i,false)){notice("แปลงนี้มีแนวพืชไล่แมลงแล้ว");return;}if(money<2){notice("ต้องมี 2 บาทในเกมสำหรับแนวพืชไล่แมลง");return;}farmMoney(-2);p.edit().putBoolean("repellent_border_"+i,true).apply();if(pestAt[i]>System.currentTimeMillis()){pestAt[i]=0;}save();notice("ปลูกแนวพืชไล่แมลงรอบแปลง "+(i+1)+" แล้ว");}
void tractorWeed(){if(!tractorMounted||!tractorOn||tillPlot!=-1){notice("ขึ้นรถ เปิดเครื่อง และรอให้งานไถเดิมเสร็จก่อน");return;}removeThreat(1);}
void rotationPanel(){fx("phone-tap.wav");int previous=p.getInt("previous_seed_"+pos,-1);StringBuilder note=new StringBuilder("การเปลี่ยนชนิดพืชช่วยลดการสูญเสียธาตุอาหารในเกม\nปลูกล่าสุด: ").append(previous>=0&&previous<plants.length?plants[previous]:"ยังไม่มีข้อมูล").append("\nมีเมล็ดสำหรับสลับ: ");boolean any=false;for(int j=0;j<stock.length;j++)if(j!=previous&&stock[j]>0){if(any)note.append(", ");note.append(plants[j]);any=true;}if(!any)note.append("ไม่มี");new BlackDialogBuilder(this).setTitle("หมุนเวียนแปลง "+(pos+1)).setMessage(note).setPositiveButton("ตรวจแร่ธาตุ",(d,w)->soilMinerals()).setNeutralButton("เลือกเมล็ด",(d,w)->{playFarmFeedbackCue();chooseRobotSeed();}).setNegativeButton("ปิด",this::playDialogClose).show();}
void pestDosePanel(){int i=pos;checkThreats();if((threats[i]&2)==0){notice("เลือกแปลงที่พบแมลงก่อน");return;}new BlackDialogBuilder(this).setTitle("ปริมาณสารจำลองในเกม").setItems(new String[]{"1 หน่วย · 1 บาทในเกม (แนะนำ)","2 หน่วย · 2 บาทในเกม (ป้องกันต่อ แต่ดินเสียธาตุอาหาร)"},(d,n)->{playFarmFeedbackCue();if(money<n+1){notice("บาทในเกมไม่พอ");return;}if((threats[i]&2)==0){notice("ไม่พบแมลงแล้ว");return;}farmMoney(-(n+1));int old=pos;pos=i;try{removeThreat(2);if(n==1){p.edit().putLong("pest_shield_"+i,System.currentTimeMillis()+180000L).apply();pestAt[i]=0;adjustMinerals(i,-3,-2,-2);save();notice("กำจัดแมลงและป้องกัน 3 นาที แต่ธาตุอาหารในดินลดลง");}}finally{pos=old;}}).setNegativeButton("ปิด",this::playDialogClose).show();}
void buildWildFence(){if(p.getBoolean("wild_fence",false)){notice("มีรั้วกันสัตว์ป่าแล้ว");return;}fx("phone-tap.wav");new BlackDialogBuilder(this).setTitle("รั้วกันสัตว์ป่า").setMessage("ใช้ 8 บาทในเกมเพื่อกันสัตว์ป่ารบกวนแปลง").setPositiveButton("สร้าง",(d,w)->{if(money<8){notice("บาทในเกมไม่พอ");return;}farmMoney(-8);p.edit().putBoolean("wild_fence",true).apply();save();notice("สร้างรั้วกันสัตว์ป่าแล้ว");}).setNegativeButton("ยกเลิก",this::playDialogClose).show();}
void vetPanel(){fx("phone-tap.wav");java.util.ArrayList<Integer> ids=new java.util.ArrayList<>();java.util.ArrayList<String> names=new java.util.ArrayList<>();for(int i=0;i<petOwned.length;i++)if(petOwned[i]){ids.add(i);names.add(PET[i]+" · "+petHealth(i)+"/100");}if(ids.isEmpty()){notice("ยังไม่มีสัตว์เลี้ยง");return;}new BlackDialogBuilder(this).setTitle("สถานพยาบาลสัตว์ในเกม").setItems(names.toArray(new String[0]),(d,w)->{playFarmFeedbackCue();vetJourney(ids.get(w));}).setNegativeButton("ปิด",this::playDialogClose).show();}
void vetJourney(int i){
 android.app.ProgressDialog progress=new android.app.ProgressDialog(this);progress.setTitle("เดินทางไปสถานพยาบาลสัตว์");progress.setMessage("กำลังพา"+PET[i]+"ไปพบสัตวแพทย์…");progress.setCancelable(true);progress.setOnCancelListener(dialog->playFarmFeedbackCue());progress.show();fx("walk.mp3");h.postDelayed(()->{if(!progress.isShowing()||isFinishing()||!inFarm)return;progress.dismiss();p.edit().putLong("pet_vet_visit_"+i,System.currentTimeMillis()).apply();notice("ถึงสถานพยาบาลสัตว์แล้ว");petCare(i);},1400);
}
void tractorWear(){int wear=Math.min(100,p.getInt("tractor_wear",0)+20);p.edit().putInt("tractor_wear",wear).apply();if(wear==100){tractorOn=false;refreshTractorSound();recordFarmEvent("รถไถเสีย ต้องซ่อมก่อนใช้");}}
void tractorRepair(){fx("phone-tap.wav");int wear=p.getInt("tractor_wear",0);new BlackDialogBuilder(this).setTitle("ซ่อมบำรุงรถไถ").setMessage("ความสึกหรอ "+wear+"/100"+(wear==100?" · เสีย":"")).setPositiveButton("ซ่อม · 4 บาทในเกม",(d,w)->{if(tractorOn||tillPlot!=-1){notice("หยุดรถไถก่อนซ่อม");return;}if(wear==0){notice("ยังไม่ต้องซ่อม");return;}if(money<4){notice("บาทในเกมไม่พอ");return;}farmMoney(-4);p.edit().putInt("tractor_wear",0).apply();save();notice("ซ่อมรถไถแล้ว");}).setNegativeButton("ปิด",this::playDialogClose).show();}
void pondPanel(){fx("phone-tap.wav");boolean built=p.getBoolean("rain_pond",false);int pond=p.getInt("rain_pond_units",0);new BlackDialogBuilder(this).setTitle("บ่อเก็บน้ำฝน").setMessage("น้ำในบ่อ "+pond+"/150 · ถัง "+tank()+"/100").setPositiveButton(built?"สูบน้ำเข้าถัง":"สร้างบ่อ · 8 บาทในเกม",(d,w)->{if(!built){if(money<8){notice("บาทในเกมไม่พอ");return;}farmMoney(-8);p.edit().putBoolean("rain_pond",true).apply();save();notice("สร้างบ่อแล้ว จะเก็บน้ำเมื่อมีฝน");return;}int moved=Math.min(pond,100-tank());if(moved<=0){notice("บ่อไม่มีน้ำหรือถังเต็ม");return;}p.edit().putInt("rain_pond_units",pond-moved).putInt("irrigation_tank",tank()+moved).apply();notice("สูบน้ำ "+moved+" หน่วยเข้าถัง");}).setNeutralButton("ดูถังน้ำ",(d,w)->tankPanel()).setNegativeButton("ปิด",this::playDialogClose).show();}
void collectPondRain(){long day=powerDay();if(p.getBoolean("rain_pond",false)&&p.getLong("pond_last_rain",Long.MIN_VALUE)!=day&&farmHazard()==2){p.edit().putLong("pond_last_rain",day).putInt("rain_pond_units",Math.min(150,p.getInt("rain_pond_units",0)+60)).apply();recordFarmEvent("บ่อเก็บน้ำได้รับน้ำฝน");}}
void elevateAnimals(){boolean high=farmHazard()==2;android.content.SharedPreferences.Editor e=p.edit();int count=0;for(int i=0;i<petOwned.length;i++)if(petOwned[i]&&!isolatedPet(i)){if(p.getBoolean("pet_high_ground_"+i,false)==high)continue;e.putBoolean("pet_high_ground_"+i,high).putBoolean("pet_high_from_"+i,!high).putLong("pet_high_move_"+i,System.currentTimeMillis());count++;}e.apply();if(count>0)page(AREA_PAGES[1]);notice(count==0?"ไม่มีสัตว์พร้อมย้าย":high?"ย้ายสัตว์ไปพักบนที่สูงแล้ว":"พาสัตว์กลับคอกเมื่อความเสี่ยงผ่านแล้ว");}
boolean coldStorage(){return p.getBoolean("cold_storage",false);}
void coldPanel(){fx("phone-tap.wav");new BlackDialogBuilder(this).setTitle("ห้องเย็นผลผลิต").setMessage("ผลผลิตใหม่มีอายุ 30 นาทีจริง ห้องเย็นยืดอายุเพิ่ม 90 นาทีขณะเปิดใช้\nสถานะ "+(coldStorage()?"เปิด":"ปิด")).setPositiveButton(coldStorage()?"ปิด":"เปิด · 5 บาทในเกม",(d,w)->{boolean on=coldStorage();if(!on&&money<5){notice("บาทในเกมไม่พอ");return;}if(!on)farmMoney(-5);p.edit().putBoolean("cold_storage",!on).apply();save();notice(on?"ปิดห้องเย็น":"เปิดห้องเย็นแล้ว");}).setNegativeButton("ปิด",this::playDialogClose).show();}
void spoilLooseLots(){long now=System.currentTimeMillis(),ttl=coldStorage()?7200000L:1800000L;int spoiled=0;android.content.SharedPreferences.Editor e=p.edit();for(int i=0;i<goods.length;i++){if(goods[i]<=0)continue;org.json.JSONArray lots=cropLots(i,false),keep=new org.json.JSONArray();int lost=0;for(int j=0;j<lots.length();j++){org.json.JSONArray lot=lots.optJSONArray(j);if(lot==null)continue;long at=lot.optLong(0);if(at>0&&now-at>=ttl)lost+=(int)Math.min(lot.optLong(2),goods[i]-lost);else keep.put(lot);}if(lost>0){goods[i]-=lost;crop-=lost;spoiled+=lost;e.putString(lotKey(i,false),keep.toString());}}if(spoiled>0){saveKinds(e);e.putInt("crop",crop).apply();notice("ผลผลิตหมดอายุในคลัง "+spoiled+" ชิ้น");}}
boolean greenhouseBroken(){return p.getBoolean("greenhouse_broken",false);}
void transplantPanel(boolean storm){
 int from=pos;if(plots[from]==0||ready(from)){notice("เลือกแปลงที่พืชยังไม่โตเต็มที่");return;}
 java.util.ArrayList<Integer> ids=new java.util.ArrayList<>();java.util.ArrayList<String> names=new java.util.ArrayList<>();for(int i=0;i<owned;i++)if(canPlant(i)&&(storm?p.getBoolean("raised_plot_"+i,false):p.getBoolean("trimmed_"+i,false))){ids.add(i);names.add("แปลง "+(i+1));}
 if(ids.isEmpty()){notice(storm?"ต้องมีแปลงยกสูงที่พร้อมปลูก":"ต้องมีแปลงตัดกิ่งแล้วที่พร้อมปลูก");return;}
 fx("phone-tap.wav");
 new BlackDialogBuilder(this).setTitle("เลือกตำแหน่งย้ายพืช").setItems(names.toArray(new String[0]),(d,j)->{playFarmFeedbackCue();int to=ids.get(j);if(plots[from]==0||ready(from)||!canPlant(to)){notice("แปลงไม่พร้อมแล้ว");return;}
 plots[to]=plots[from];growing[to]=growing[from];fertilized[to]=fertilized[from];threats[to]=threats[from];weedAt[to]=weedAt[from];pestAt[to]=pestAt[from];
 plots[from]=0;soil[from]=1;fertilized[from]=false;threats[from]=0;weedAt[from]=pestAt[from]=0;android.content.SharedPreferences.Editor e=p.edit();for(String key:new String[]{"lit_ms_","plot_wet_until_","plot_wet_penalty_"})e.putLong(key+to,p.getLong(key+from,0L)).remove(key+from);e.putBoolean("branch_damage_"+to,p.getBoolean("branch_damage_"+from,false)).remove("branch_damage_"+from).putBoolean("leaf_scorch_"+to,p.getBoolean("leaf_scorch_"+from,false)).remove("leaf_scorch_"+from).putBoolean("storm_shelter_"+to,storm).remove("storm_shelter_"+from).apply();pos=to;save();notice("ย้ายพืชไปแปลง "+(to+1)+" แล้ว");}).setNegativeButton("ปิด",this::playDialogClose).show();
}
void repairGreenhouse(){if(!greenhouseBroken()){notice("โรงเรือนยังใช้งานได้");return;}if(money<6){notice("ต้องมี 6 บาทในเกมเพื่อซ่อมโรงเรือน");return;}farmMoney(-6);p.edit().putBoolean("greenhouse_broken",false).apply();save();notice("ซ่อมโรงเรือนแล้ว ไฟกลับมาทำงาน");}
void cleanPens(){p.edit().putLong("pens_clean_at",System.currentTimeMillis()).apply();notice("ทำความสะอาดคอกแล้ว กลิ่นลดลงชั่วคราว");}
int seedWarmth(){return greenhouseTemperature();}
int seedScore(int i){return Math.max(0,Math.min(100,40+mineral(i,0)/2+mineral(i,2)/5-(seedWarmth()>28?8:0)));}
void germinationPanel(){techMessage("ตรวจการงอก แปลง "+(pos+1),"เมล็ดในคลัง "+seeds+" เมล็ด\n"+seedLotReport()+"\nอุณหภูมิในเกม "+seedWarmth()+" °C\nดัชนีความเหมาะสม "+seedScore(pos)+"/100 · ดินเสื่อมและอากาศร้อนทำให้งอกช้าลง");}
void trimShade(){if(p.getBoolean("trimmed_"+pos,false)){notice("แปลงนี้ตัดกิ่งบังแสงแล้ว");return;}p.edit().putBoolean("trimmed_"+pos,true).apply();notice("ตัดกิ่งบังแสงแล้ว แปลงรับแสงแดดดีขึ้น");}
boolean generatorActive(){return p.getLong("generator_until",0L)>System.currentTimeMillis();}
void generatorPanel(){fx("phone-tap.wav");new BlackDialogBuilder(this).setTitle("เครื่องปั่นไฟสำรองในเกม").setMessage(generatorActive()?"กำลังจ่ายไฟสำรอง":"พร้อมเปิดใช้งาน · 5 บาทในเกม ใช้ได้ 5 นาทีจริง").setPositiveButton("เปิดกำลังสำรอง",(d,w)->{if(generatorActive()){notice("เครื่องปั่นทำงานอยู่แล้ว");return;}if(money<5){notice("บาทในเกมไม่พอ");return;}farmMoney(-5);p.edit().putLong("generator_until",System.currentTimeMillis()+300000L).apply();save();notice("เปิดเครื่องปั่นไฟสำรองแล้ว");}).setNegativeButton("ปิด",this::playDialogClose).show();}
void feedQualityPanel(){fx("phone-tap.wav");boolean fresh=p.getLong("feed_fresh_until",0L)>System.currentTimeMillis();new BlackDialogBuilder(this).setTitle("คุณภาพอาหารสัตว์").setMessage(fresh?"อาหารใหม่ · คุณภาพดี":"อาหารมาตรฐาน · สัตว์สุขภาพต่ำอาจไม่ยอมกิน").setPositiveButton("เปลี่ยนเป็นอาหารใหม่ · 2 บาทในเกม",(d,w)->{if(money<2){notice("บาทในเกมไม่พอ");return;}farmMoney(-2);p.edit().putLong("feed_fresh_until",System.currentTimeMillis()+3600000L).apply();save();notice("เปลี่ยนเป็นอาหารใหม่แล้ว");}).setNegativeButton("ปิด",this::playDialogClose).show();}
void fastCashPanel(){fx("phone-tap.wav");java.util.ArrayList<Integer> ids=new java.util.ArrayList<>();for(int i=0;i<plants.length;i++)if(stock[i]>0||money>=cost(i)&&level()>=seedLevel(i))ids.add(i);ids.sort((a,b)->Integer.compare(seconds(a),seconds(b)));StringBuilder text=new StringBuilder("พืชที่มีเมล็ดหรือซื้อไหว เรียงจากโตเร็วที่สุด\n");for(int i=0;i<Math.min(5,ids.size());i++){int j=ids.get(i);text.append(plants[j]).append(" · ").append(seconds(j)).append(" วินาที · ขาย ").append(itemPrice(j)).append(" บาทในเกม\n");}if(ids.isEmpty())text.append("ยังไม่มีพืชที่ซื้อไหว");techMessage("ตัวช่วยเงินทุนหมุนเวียน",text.toString());}
void plotPlanner(){String[] labels=new String[owned];for(int i=0;i<owned;i++)labels[i]=plotLabel(i)+" · "+p.getString("plot_plan_"+i,"ยังไม่วางแผน");new BlackDialogBuilder(this).setTitle("ผังการใช้แปลง").setPositiveButton("ย้ายอาคาร",(d,w)->{playFarmFeedbackCue();buildingPlanner();}).setItems(labels,(d,i)->{playFarmFeedbackCue();String[] purpose={"ปลูกพืชขายเร็ว","หมุนเวียนพืช","เว้นพักดิน"};new BlackDialogBuilder(this).setTitle("แผนแปลง "+(i+1)).setItems(purpose,(dd,j)->{playFarmFeedbackCue();p.edit().putString("plot_plan_"+i,purpose[j]).apply();plotPlanner();}).setNegativeButton("ปิด",this::playDialogClose).show();}).setNegativeButton("ปิด",this::playDialogClose).show();}
long farmDamageCheck;
void tickFarmDamage(){long now=System.currentTimeMillis();if(now<farmDamageCheck)return;farmDamageCheck=now+10000;spoilLooseLots();expirePacked(now,coldStorage()?7200000L:1800000L);long day=powerDay();if(farmHazard()!=2||p.getLong("storm_damage_day",Long.MIN_VALUE)==day)return;p.edit().putLong("storm_damage_day",day).putBoolean("greenhouse_broken",true).putLong("outage_until",now+60000L).apply();for(int i=0;i<owned;i++)if(plots[i]>now&&fruitTree(growing[i])&&!p.getBoolean("branch_brace_"+i,false)&&!p.getBoolean("storm_shelter_"+i,false)&&!p.getBoolean("raised_plot_"+i,false)){plots[i]+=5000;p.edit().putBoolean("branch_damage_"+i,true).apply();}save();recordFarmEvent("พายุทำให้โรงเรือนและไฟฟ้าเสียหาย");}
org.json.JSONArray seedLots(int kind){String key="seed_batches_"+kind;String saved=p.getString(key,null);try{if(saved!=null)return new org.json.JSONArray(saved);}catch(org.json.JSONException ignored){}org.json.JSONArray a=new org.json.JSONArray();if(stock[kind]>0)a.put(new org.json.JSONArray().put(0L).put(75).put(stock[kind]));return a;}
void appendSeedLot(int kind){org.json.JSONArray a=seedLots(kind);a.put(new org.json.JSONArray().put(System.currentTimeMillis()).put(60+java.util.concurrent.ThreadLocalRandom.current().nextInt(36)).put(1));p.edit().putString("seed_batches_"+kind,a.toString()).apply();}
int consumeSeedLot(int kind){org.json.JSONArray a=seedLots(kind),retained=new org.json.JSONArray();int quality=75;boolean used=false;for(int j=0;j<a.length();j++){org.json.JSONArray row=a.optJSONArray(j);if(row==null||row.optInt(2)<=0)continue;int n=row.optInt(2);if(!used){quality=row.optInt(1,75);n--;used=true;}if(n>0)retained.put(new org.json.JSONArray().put(row.optLong(0)).put(row.optInt(1)).put(n));}p.edit().putString("seed_batches_"+kind,retained.toString()).apply();return quality;}
String seedLotReport(){StringBuilder text=new StringBuilder();int count=0;for(int i=0;i<stock.length&&count<15;i++)if(stock[i]>0){org.json.JSONArray lots=seedLots(i);for(int j=0;j<lots.length()&&count<15;j++){org.json.JSONArray row=lots.optJSONArray(j);if(row==null)continue;text.append(plants[i]).append(" · ล็อต ").append(j+1).append(" · ").append(row.optInt(2)).append(" เมล็ด · คุณภาพ ").append(row.optInt(1)).append("%\n");count++;}}return text.toString();}
void expirePacked(long now,long ttl){int total=0;android.content.SharedPreferences.Editor e=p.edit();for(int i=0;i<goods.length;i++){
 int boxes=p.getInt("packed_"+i,0);if(boxes<=0)continue;org.json.JSONArray source=cropLots(i,true),kept=new org.json.JSONArray();long offset=0;java.util.ArrayList<long[]> bad=new java.util.ArrayList<>();
 for(int j=0;j<source.length();j++){org.json.JSONArray a=source.optJSONArray(j);if(a==null)continue;long n=a.optLong(2),at=a.optLong(0);if(at>0&&n>0&&now-at>=ttl){long start=offset/5*5,end=(offset+n+4)/5*5;if(!bad.isEmpty()&&bad.get(bad.size()-1)[1]>=start)bad.get(bad.size()-1)[1]=Math.max(end,bad.get(bad.size()-1)[1]);else bad.add(new long[]{start,end});}offset+=n;}
 if(bad.isEmpty())continue;offset=0;for(int j=0;j<source.length();j++){org.json.JSONArray a=source.optJSONArray(j);if(a==null)continue;long n=a.optLong(2),removed=0;for(long[] span:bad)removed+=Math.max(0,Math.min(offset+n,span[1])-Math.max(offset,span[0]));if(n>removed)kept.put(new org.json.JSONArray().put(a.optLong(0)).put(a.optLong(1)).put(n-removed));offset+=n;}
 int lost=0;for(long[] span:bad)lost+=(int)((span[1]-span[0])/5);lost=Math.min(boxes,lost);total+=lost;e.putInt("packed_"+i,boxes-lost).putString(lotKey(i,true),kept.toString());
 }if(total>0){e.apply();notice("ผลผลิตบรรจุกล่องหมดอายุ "+total+" กล่อง");}}
void buildingPlanner(){java.util.ArrayList<Integer> ids=new java.util.ArrayList<>();java.util.ArrayList<String> labels=new java.util.ArrayList<>();for(int i=0;i<factoryOwned.length;i++)if(factoryOwned[i]){ids.add(i);labels.add(FACTORY[i]+" · ช่อง "+(buildingSlot(i)+1));}if(ids.isEmpty()){notice("ยังไม่มีอาคารแปรรูปให้ย้าย");return;}new BlackDialogBuilder(this).setTitle("ย้ายอาคารบนผัง").setItems(labels.toArray(new String[0]),(d,k)->{playFarmFeedbackCue();int id=ids.get(k);if(factoryDue[id]!=0){notice("เก็บผลผลิตให้เสร็จก่อนย้ายอาคาร");return;}String[] slots=new String[6];for(int j=0;j<slots.length;j++)slots[j]="ช่อง "+(j+1)+(occupiedBuilding(j,id)?" · ไม่ว่าง":"");new BlackDialogBuilder(this).setTitle("เลือกช่องใหม่สำหรับ "+FACTORY[id]).setItems(slots,(dd,j)->{if(occupiedBuilding(j,id)){notice("ช่องนี้มีอาคารอยู่แล้ว");return;}p.edit().putInt("building_slot_"+id,j).apply();notice("ย้าย "+FACTORY[id]+" ไปช่อง "+(j+1)+" แล้ว");buildingPlanner();}).setNegativeButton("ปิด",this::playDialogClose).show();}).setNegativeButton("ปิด",this::playDialogClose).show();}
int buildingSlot(int i){return p.getInt("building_slot_"+i,i);}
boolean occupiedBuilding(int slot,int id){for(int i=0;i<factoryOwned.length;i++)if(i!=id&&buildingSlot(i)==slot&&(factoryOwned[i]||slot==i))return true;return false;}
static final String[] PROBLEM_TWO={"ปุ๋ยหมด","กิ่งไม้ผลหัก","ปลาในบ่อป่วย","รังผึ้งถูกรบกวน","รถไถกินน้ำมัน","สินค้าล้นตลาด","วัชพืชโตเร็ว","หนูในโรงเก็บ","การผสมเกสรต่ำ","คลองอุดตัน","สัตว์บาดเจ็บ","แดดจัดพืชไหม้","ผนังโรงเรือนชำรุด","เมล็ดส่งช้า","คนงานขาด","กลิ่นคอกแพร่","ผลไม้ร่วงก่อนวัย","แผงโซลาร์สกปรก","สินค้าแปรรูปไม่ได้มาตรฐาน","ฟาร์มไม่เป็นที่รู้จัก"};
void farmProblemsTwo(){playFarmFeedbackCue();String[] rows=new String[PROBLEM_TWO.length];for(int i=0;i<rows.length;i++)rows[i]=(i+1)+". "+PROBLEM_TWO[i];new BlackDialogBuilder(this).setTitle("แก้ปัญหาในฟาร์ม ชุดที่ 2").setItems(rows,(d,i)->problemTwoAction(i)).setNegativeButton("ปิด",this::playDialogClose).show();}
void problemTwoAction(int i){switch(i){
 case 0:recyclePanel();break;
 case 1:branchCare();break;
 case 2:fishPanel();break;
 case 3:hivePanel();break;
 case 4:fuelPanel();break;

 case 6:playFarmFeedbackCue();new BlackDialogBuilder(this).setTitle("คลุมดินด้วยฟาง").setMessage("ใช้ฟางคลุมแปลงที่เลือกเพื่อชะลอวัชพืช").setPositiveButton("คลุมดิน · 1 บาทในเกม",(d,w)->protectSelected("mulch_","คลุมดินด้วยฟาง",1)).setNegativeButton("ยกเลิก",this::playDialogClose).show();break;
 case 7:rodentPanel();break;
 case 8:pollinationPanel();break;
 case 9:digDrain();break;
 case 10:injuryPanel();break;
 case 11:playFarmFeedbackCue();new BlackDialogBuilder(this).setTitle("ป้องกันพืชจากแดดจัด").setMessage(p.getBoolean("leaf_scorch_"+pos,false)?"แปลงนี้พบใบไหม้ กางร่มเงาเพื่อลดความเสียหาย":"ยังไม่พบใบไหม้ในแปลงที่เลือก").setPositiveButton("กางร่มเงา · 1 บาทในเกม",(d,w)->protectSelected("shade_sheet_","กางร่มเงาชั่วคราว",1)).setNeutralButton("รดน้ำช่วงเย็น",(d,w)->{if(farmHour()<17||farmHour()>21){notice("รอช่วง 17:00–21:59 ในเกม");return;}waterAll();}).setNegativeButton("ปิด",this::playDialogClose).show();break;
 case 12:wallPanel();break;
 case 13:reserveSeedPanel();break;
 case 14:workerPanel();break;
 case 15:odorCareTwo();break;case 16:fruitCareTwo();break;case 17:solarCareTwo();break;case 18:recipeCareTwo();break;case 19:publicityTwo();break;
 }}
void protectSelected(String key,String action,int cost){int i=pos;if(key.equals("shade_sheet_")?p.getLong("shade_until_"+i,0L)>System.currentTimeMillis():p.getBoolean(key+i,false)){notice("แปลงนี้ใช้มาตรการนี้อยู่แล้ว");return;}if(money<cost){notice("บาทในเกมไม่พอ");return;}farmMoney(-cost);if(key.equals("shade_sheet_"))p.edit().putLong("shade_until_"+i,System.currentTimeMillis()+300000L).remove("leaf_scorch_"+i).apply();else p.edit().putBoolean(key+i,true).apply();if(key.equals("mulch_"))weedAt[i]=0;save();notice(action+"ที่แปลง "+(i+1)+" แล้ว");}
void branchCare(){int i=pos;long day=powerDay();if(plots[i]==0||!fruitTree(growing[i])){notice("เลือกแปลงไม้ผล เช่น มะม่วง ฝรั่ง หรือส้ม");return;}boolean damaged=p.getBoolean("branch_damage_"+i,false);playFarmFeedbackCue();new BlackDialogBuilder(this).setTitle("ดูแลกิ่งหลังพายุ").setMessage(damaged?"พบกิ่งเสียหายในแปลงจำลอง":"ไม่พบกิ่งเสียหายวันนี้").setPositiveButton("ตัดกิ่ง ทำแผล และค้ำยัน",(d,w)->{if(!damaged){notice("ยังไม่ต้องดูแลกิ่ง");return;}p.edit().putLong("branch_treated_"+i,day).putBoolean("branch_damage_"+i,false).putBoolean("branch_brace_"+i,true).apply();long now=System.currentTimeMillis();if(plots[i]>now)plots[i]=Math.max(now,plots[i]-3000);save();notice("ดูแลกิ่งและค้ำยันแล้ว");}).setNegativeButton("ปิด",this::playDialogClose).show();}
void fishPanel(){fx("phone-tap.wav");int count=p.getInt("fish_stock",0),sick=p.getInt("fish_sick",0),isolated=p.getInt("fish_isolated",0),oxygen=p.getInt("fish_oxygen",65);new BlackDialogBuilder(this).setTitle("บ่อปลาในเกม").setMessage("คุณภาพน้ำ "+irrigationQuality()+"/100 · ออกซิเจน "+oxygen+"/100\nปลา "+count+" ตัว · ป่วย "+sick+" · แยก "+isolated).setPositiveButton(count==0?"ปล่อยปลา 5 ตัว · 4 บาทในเกม":"เติมออกซิเจน",(d,w)->{if(count==0){if(money<4){notice("บาทในเกมไม่พอ");return;}farmMoney(-4);p.edit().putInt("fish_stock",5).putInt("fish_sick",0).putInt("fish_oxygen",70).apply();save();}else p.edit().putInt("fish_oxygen",Math.min(100,oxygen+30)).apply();fishPanel();}).setNeutralButton("แยกปลาป่วย",(d,w)->{p.edit().putInt("fish_stock",count-sick).putInt("fish_sick",0).putInt("fish_isolated",isolated+sick).apply();fishPanel();}).setNegativeButton("ปิด",this::playDialogClose).show();}
void hivePanel(){fx("phone-tap.wav");boolean quiet=p.getBoolean("hive_quiet",false),fenced=p.getBoolean("hive_fenced",false);new BlackDialogBuilder(this).setTitle("รังผึ้งในเกม").setMessage("สถานะ: "+(p.getBoolean("hive_disturbed",false)?"สัตว์รบกวน":"ปกติ")+"\nจุดตั้ง: "+(quiet?"สวนเงียบ":"ริมทาง")+" · รั้ว: "+(fenced?"มี":"ไม่มี")+"\nรังที่ย้ายแล้วและมีรั้วช่วยผสมเกสรพืชที่ปลูกใหม่").setPositiveButton("ย้ายรังไปสวนเงียบ",(d,w)->{p.edit().putBoolean("hive_quiet",true).putBoolean("hive_disturbed",false).apply();hivePanel();}).setNeutralButton("สร้างรั้ว · 3 บาทในเกม",(d,w)->{if(fenced){notice("มีรั้วแล้ว");return;}if(money<3){notice("บาทในเกมไม่พอ");return;}farmMoney(-3);p.edit().putBoolean("hive_fenced",true).putBoolean("hive_disturbed",false).apply();save();hivePanel();}).setNegativeButton("ปิด",this::playDialogClose).show();}
int tractorFuel(){return p.getInt("tractor_fuel",100);}
int fuelUse(){return p.getInt("tractor_wear",0)>=60?16:8;}
boolean useTractorFuel(){int n=fuelUse();if(tractorFuel()<n){notice("น้ำมันไม่พอ กรุณาเติมก่อน");return false;}p.edit().putInt("tractor_fuel",tractorFuel()-n).apply();return true;}
void fuelPanel(){fx("phone-tap.wav");new BlackDialogBuilder(this).setTitle("ตรวจอัตราสิ้นเปลืองรถไถ").setMessage("น้ำมัน "+tractorFuel()+"/100 · ใช้ "+fuelUse()+" หน่วยต่องานไถ").setPositiveButton("บำรุงรักษา",(d,w)->tractorRepair()).setNeutralButton("เติมน้ำมัน · 3 บาทในเกม",(d,w)->{if(tractorFuel()>=100){notice("น้ำมันเต็มแล้ว");return;}if(money<3){notice("บาทในเกมไม่พอ");return;}farmMoney(-3);p.edit().putInt("tractor_fuel",100).apply();save();fuelPanel();}).setNegativeButton("ปิด",this::playDialogClose).show();}
void rodentPanel(){fx("phone-tap.wav");new BlackDialogBuilder(this).setTitle("ป้องกันหนูในโรงเก็บ").setMessage("กับดัก: "+(p.getBoolean("rat_trap",false)?"มี":"ไม่มี")+" · ช่องโหว่: "+(p.getBoolean("warehouse_sealed",false)?"ปิดแล้ว":"เปิด")).setPositiveButton("วางกับดัก",(d,w)->{p.edit().putBoolean("rat_trap",true).apply();rodentPanel();}).setNeutralButton("ปิดช่องโหว่",(d,w)->{p.edit().putBoolean("warehouse_sealed",true).apply();rodentPanel();}).setNegativeButton("ปิด",this::playDialogClose).show();}
void pollinationPanel(){fx("phone-tap.wav");new BlackDialogBuilder(this).setTitle("ช่วยผสมเกสรแปลงที่เลือก").setPositiveButton("ผสมเกสรด้วยมือ",(d,w)->{if(plots[pos]==0||ready(pos)){notice("เลือกพืชที่กำลังโต");return;}p.edit().putLong("pollination_"+pos,1L).apply();notice("ผสมเกสรแล้ว ผลผลิตดีเพิ่มได้หนึ่งชิ้น");}).setNeutralButton("ปลูกพืชดึงดูดแมลง · 2 บาทในเกม",(d,w)->protectSelected("pollinator_border_","ปลูกแนวดอกไม้",2)).setNegativeButton("ปิด",this::playDialogClose).show();}
void digDrain(){if(!p.getBoolean("drain_blocked",false)){notice("คลองระบายน้ำไหลปกติ");return;}p.edit().putBoolean("drain_blocked",false).apply();notice("ขุดลอกคลองแล้ว ระบายน้ำแปลงได้ตามปกติ");}
void injuryPanel(){java.util.ArrayList<Integer> ids=new java.util.ArrayList<>();java.util.ArrayList<String> names=new java.util.ArrayList<>();for(int i=0;i<petOwned.length;i++)if(petOwned[i]&&p.getBoolean("pet_injury_"+i,false)){ids.add(i);names.add(PET[i]);}if(ids.isEmpty()){notice("ไม่พบสัตว์บาดเจ็บ");return;}playFarmFeedbackCue();new BlackDialogBuilder(this).setTitle("ปฐมพยาบาลในเกมและพาไปพบสัตวแพทย์").setItems(names.toArray(new String[0]),(d,j)->{playFarmFeedbackCue();int i=ids.get(j);p.edit().putBoolean("pet_first_aid_"+i,true).apply();vetJourney(i);}).setNegativeButton("ปิด",this::playDialogClose).show();}
void wallPanel(){fx("phone-tap.wav");new BlackDialogBuilder(this).setTitle("ผนังโรงเรือนกระจก").setMessage("อุณหภูมิภายใน "+greenhouseTemperature()+" °C · ภายนอก "+outdoorTemperature()+" °C\n"+(greenhouseBroken()?"ผนังรั่ว คุมอุณหภูมิไม่ได้":"ผนังปกติ คุมอุณหภูมิได้")).setPositiveButton("ซ่อมผนัง · 6 บาทในเกม",(d,w)->repairGreenhouse()).setNegativeButton("ปิด",this::playDialogClose).show();}
void reserveSeedPanel(){fx("phone-tap.wav");StringBuilder stockText=new StringBuilder(seedDeliveryStatus()+"\nเมล็ดสำรองที่มีอยู่\n");for(int i=0;i<stock.length;i++)if(stock[i]>0)stockText.append(plants[i]).append(" · ").append(stock[i]).append(" เมล็ด\n");new BlackDialogBuilder(this).setTitle("แผนปลูกระหว่างรอเมล็ด").setMessage(stockText).setPositiveButton("เลือกเมล็ดสำรอง",(d,w)->{playFarmFeedbackCue();chooseRobotSeed();}).setNegativeButton("ปิด",this::playDialogClose).show();}
void workerPanel(){fx("phone-tap.wav");long left=Math.max(0,p.getLong("worker_until",0L)-System.currentTimeMillis());new BlackDialogBuilder(this).setTitle("แรงงานชั่วคราวในเกม").setMessage(left==0?"ว่าง · จ้างให้ช่วยรดน้ำและเก็บเกี่ยว 2 นาที":"เหลือ "+left/1000+" วินาที").setPositiveButton("จ้าง · 6 บาทในเกม",(d,w)->{if(left>0){notice("คนงานยังปฏิบัติงาน");return;}if(money<6){notice("บาทในเกมไม่พอ");return;}farmMoney(-6);p.edit().putLong("worker_until",System.currentTimeMillis()+120000L).apply();save();notice("คนงานเริ่มงานแล้ว");}).setNeutralButton("ใช้เครื่องจักร",(d,w)->farmTech()).setNegativeButton("ปิด",this::playDialogClose).show();}
long problemTwoNext;
void tickProblemTwo(){long now=System.currentTimeMillis();if(now<problemTwoNext)return;problemTwoNext=now+10000;
 if(p.getLong("worker_until",0L)>now){if(dryPlots()>0&&tank()>=10)waterAll();boolean harvest=false,safe=true;for(int i=0;i<owned;i++)if(ready(i)){harvest=true;if(threats[i]!=0)safe=false;}if(harvest&&safe)harvestAll();}
 long day=powerDay();if(p.getLong("problem_two_last_day",Long.MIN_VALUE)==day)return;android.content.SharedPreferences.Editor e=p.edit().putLong("problem_two_last_day",day);
 int fish=p.getInt("fish_stock",0),o2=Math.max(0,p.getInt("fish_oxygen",65)-15),sick=p.getInt("fish_sick",0);if(fish>0){e.putInt("fish_oxygen",o2);if(o2<45||irrigationQuality()<55){if(sick>=fish&&fish>0){fish--;sick--;}else sick++;e.putInt("fish_stock",fish).putInt("fish_sick",sick);recordFarmEvent("ตรวจบ่อปลา: น้ำหรือออกซิเจนต่ำ");}}
 if(farmHazard()==2){e.putBoolean("drain_blocked",true);for(int i=0;i<petOwned.length;i++)if(petOwned[i]&&!p.getBoolean("pet_high_ground_"+i,false)){e.putBoolean("pet_injury_"+i,true);recordFarmEvent(PET[i]+"บาดเจ็บจากพายุ");break;}}
 if(!p.getBoolean("rat_trap",false)&&!p.getBoolean("warehouse_sealed",false)&&Math.floorMod(day,4)==0){for(int i=0;i<goods.length;i++)if(goods[i]>0){takeItem(i,1);save();recordFarmEvent("หนูกินผลผลิตในโรงเก็บ 1 ชิ้น");break;}}
 e.apply();
}
boolean fruitTree(int i){String name=plants[i];switch(name){case "มะม่วง":case "ชมพู่":case "ฝรั่ง":case "ส้มเขียวหวาน":case "ส้มโอ":case "มะนาว":case "ทับทิม":case "หม่อน":case "ลิ้นจี่":case "ลำไย":case "เงาะ":case "มังคุด":case "ลองกอง":case "มะเฟือง":return true;default:return false;}}
int outdoorTemperature(){return night()?20:hotSun()?37:31;}
int greenhouseTemperature(){return greenhouseBroken()?outdoorTemperature():night()?23:27;}
boolean hotSun(){return !night()&&farmHour()>=11&&farmHour()<16;}
void wetScorch(int i){if(!hotSun()||p.getBoolean("leaf_scorch_"+i,false))return;p.edit().putBoolean("leaf_scorch_"+i,true).apply();recordFarmEvent("ใบไหม้จากแดดจัด · แปลง "+(i+1));}
String seedDeliveryStatus(){int kind=p.getInt("delivery_kind",-1);if(kind<0||kind>=plants.length)return "ไม่มีออเดอร์เมล็ดค้าง";long left=Math.max(0,p.getLong("delivery_due",0L)-System.currentTimeMillis());return "รอเมล็ด "+plants[kind]+" · "+(left+999)/1000+" วินาที"+(p.getBoolean("delivery_late",false)?" · ส่งล่าช้า":"");}
void orderSeed(int i){if(p.getInt("delivery_kind",-1)>=0){notice(seedDeliveryStatus());return;}if(money<cost(i)||stock[i]==Integer.MAX_VALUE||seeds==Integer.MAX_VALUE){notice("บาทในเกมไม่พอหรือคลังเมล็ดเต็ม");return;}farmMoney(-cost(i));long now=System.currentTimeMillis();p.edit().putInt("delivery_kind",i).putLong("delivery_due",now+20000L).putBoolean("delivery_late",false).putBoolean("delivery_delay_planned",farmHazard()==2||java.util.concurrent.ThreadLocalRandom.current().nextInt(4)==0).apply();save();notice("สั่งซื้อเมล็ด"+plants[i]+"แล้ว · รอส่ง 20 วินาที");}
boolean seedDeliveryFullNotified;
void tickSeedDelivery(){int kind=p.getInt("delivery_kind",-1);long due=p.getLong("delivery_due",0L),now=System.currentTimeMillis();if(kind<0||kind>=plants.length||now<due){seedDeliveryFullNotified=false;return;}if(p.getBoolean("delivery_delay_planned",false)&&!p.getBoolean("delivery_late",false)){p.edit().putBoolean("delivery_late",true).putLong("delivery_due",now+35000L).apply();notice("ผู้ส่งแจ้งเมล็ดล่าช้า 35 วินาที · ใช้เมล็ดสำรองระหว่างรอ");return;}if(stock[kind]==Integer.MAX_VALUE||seeds==Integer.MAX_VALUE){if(!seedDeliveryFullNotified){seedDeliveryFullNotified=true;notice("คลังเมล็ดเต็ม · รายการจัดส่งยังรอเข้าคลัง");}return;}seedDeliveryFullNotified=false;appendSeedLot(kind);stock[kind]++;seeds++;p.edit().remove("delivery_kind").remove("delivery_due").remove("delivery_late").remove("delivery_delay_planned").apply();save();notice("เมล็ด"+plants[kind]+"ส่งถึงคลังแล้ว");}
static final String[] PREF_SOUNDS={"launch.ogg","phone-tap.wav","banknotes-counting.mp3","sell.ogg","plant.wav","water.mp3","water-pump.mp3","harvest.ogg","fertilize.ogg","weed.ogg","pest.ogg","tractor-start.wav","tractor-stop.wav","tractor-engine.wav","tractor-plow.mp3","tractor-done.ogg","walk.mp3","credit-grant.mp3","chicken.mp3","cow.mp3","pig.wav","buffalo.mp3","farm-day.ogg","farm-night.mp3","ttsMP3.com_VoiceText_2026-12-31_14-34-47.mp3"};
static final String[] SOUND_LABELS={"เปิดเกม","กดปุ่ม","จ่ายเงิน · นับธนบัตร","ขาย","ปลูก","รดน้ำ","เครื่องสูบน้ำ","เก็บเกี่ยว","ใส่ปุ๋ย","ถอนวัชพืช","กำจัดแมลง","สตาร์ทรถไถ","ดับรถไถ","เครื่องรถไถเดินเบา","ไถดิน","ไถเสร็จ","เดิน","แจกเครดิต","ไก่","วัว","หมู","ควาย","บรรยากาศกลางวัน","บรรยากาศกลางคืน","เสียงต้อนรับ"};
boolean darkFarm(){return p!=null&&deviceSettingsV19().getBoolean("theme_dark",false);}
int soundPercent(String name){int fallback="ttsMP3.com_VoiceText_2026-12-31_14-34-47.mp3".equals(name)?20:100;return p==null?fallback:deviceSettingsV19().getInt("sound_level_"+name,fallback);}
float soundLevel(String name){if(p==null)return volume;if(!deviceSettingsV19().getBoolean("sound_on_"+name,true))return 0;return volume*soundPercent(name)/100f;}
@Override float ambienceVolume(){String name=night()?"farm-night.mp3":"farm-day.ogg";return super.ambienceVolume()*soundLevel(name);}
void settingsHome(){
 label("การตั้งค่า · เก็บในเครื่อง");add(root,"กราฟิก",()->settingsCategory(5,"กราฟิก"));add(root,"การเข้าถึง",()->settingsCategory(2,"การเข้าถึง"));add(root,"ข้อมูลผู้เล่น",()->settingsCategory(9,"ข้อมูลผู้เล่น"));String profile=p.getString("local_display_name","");if(!profile.isEmpty())label("ผู้เล่น: "+profile);String[] names={"โปรไฟล์","เสียง","แจ้งเตือน","ความเป็นส่วนตัว","บัญชี","หน้าฟาร์ม","กระเป๋า","ร้านค้า","แอดมิน","ผู้เล่น"}; View previous=root.getChildAt(root.getChildCount()-1);previous.setId(View.generateViewId());for(int i=0;i<names.length;i++){if(i==8)continue;final int n=i;Button item=add(root,names[i],()->settingsCategory(n,names[n]));item.setId(View.generateViewId());if(Build.VERSION.SDK_INT>=22)item.setAccessibilityTraversalAfter(previous.getId());previous=item;}
}
void settingsCategory(int i,String title){switch(i){
 case 0:profileSettings();break;
 case 1:soundSettings();break;
 case 2:new BlackDialogBuilder(this).setTitle(title).setItems(new String[]{"แจ้งเตือน Android","เตือนพักสายตา"},(d,j)->{playFarmFeedbackCue();if(j==0)androidAlertPanel();else eyeSettings();}).setNegativeButton("ปิด",this::playDialogClose).show();break;
 case 3:new BlackDialogBuilder(this).setTitle(title).setMessage("ข้อมูลตั้งค่าอยู่ในเครื่อง ไม่ส่งไปเซิร์ฟเวอร์\nเก็บประวัติฟาร์ม: "+(p.getBoolean("keep_farm_history",true)?"เปิด":"ปิด")).setPositiveButton("สลับการเก็บประวัติ",(d,w)->{playFarmFeedbackCue();boolean on=!p.getBoolean("keep_farm_history",true);p.edit().putBoolean("keep_farm_history",on).apply();}).setNeutralButton("ล้างประวัติในเครื่อง",(d,w)->{playFarmFeedbackCue();new BlackDialogBuilder(this).setMessage("ลบประวัติการแจ้งเตือนที่เก็บในเครื่องหรือไม่").setPositiveButton("ลบประวัติ",(dd,ww)->{playFarmFeedbackCue();p.edit().remove("farm_notice_log").apply();}).setNegativeButton("ยกเลิก",this::playDialogClose).show();}).setNegativeButton("ปิด",this::playDialogClose).show();break;
 case 4:new BlackDialogBuilder(this).setTitle(title).setMessage("บัญชีในเครื่อง ไม่มีการเชื่อมบัญชีออนไลน์").setPositiveButton("ออกจากระบบ",(d,w)->{playFarmFeedbackCue();inFarm=false;signOut();}).setNegativeButton("ปิด",this::playDialogClose).show();break;
 case 5:new BlackDialogBuilder(this).setTitle(title).setItems(new String[]{"โทนธรรมชาติพื้นครีม","ดาร์กโหมด","เปิดหน้าฟาร์ม"},(d,j)->{playFarmFeedbackCue();if(j==2)page(2);else{deviceSettingsV19().edit().putBoolean("theme_dark",j==1).apply();page(4);}}).setNegativeButton("ปิด",this::playDialogClose).show();break;
 case 6:new BlackDialogBuilder(this).setTitle(title).setItems(new String[]{"คลังทั่วไป","คลังกล่องและตั้งบรรจุอัตโนมัติ"},(d,j)->{playFarmFeedbackCue();if(j==0)page(0);else packPanel();}).setNegativeButton("ปิด",this::playDialogClose).show();break;
 case 7:new BlackDialogBuilder(this).setTitle(title).setItems(new String[]{"เปิดร้านค้า","สถานะจัดส่งเมล็ด"},(d,j)->{playFarmFeedbackCue();if(j==0)page(6);else techMessage(title,seedDeliveryStatus());}).setNegativeButton("ปิด",this::playDialogClose).show();break;
 case 8:localAdminMenu();break;
 case 9:new BlackDialogBuilder(this).setTitle(title).setItems(new String[]{"ดูความคืบหน้าผู้เล่น","กำหนดเวลาพักสายตา"},(d,j)->{playFarmFeedbackCue();if(j==0)techMessage(title,"เลเวล "+level()+" · XP "+xp);else eyeSettings();}).setNegativeButton("ปิด",this::playDialogClose).show();break;
 }}
void profileSettings(){android.widget.EditText input=new android.widget.EditText(this);input.setSingleLine(true);input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});input.setHint("ชื่อที่แสดงในเครื่อง");input.setText(p.getString("local_display_name",""));new BlackDialogBuilder(this).setTitle("โปรไฟล์").setView(input).setPositiveButton("บันทึก",(d,w)->{playFarmFeedbackCue();p.edit().putString("local_display_name",input.getText().toString().trim()).apply();page(4);}).setNegativeButton("ยกเลิก",this::playDialogClose).show();}
void soundSettings(){
 String[] labels=new String[PREF_SOUNDS.length+1];labels[0]="เสียงรวม · "+Math.round(volume*100)+"%";for(int i=0;i<PREF_SOUNDS.length;i++)labels[i+1]=SOUND_LABELS[i]+" · "+(deviceSettingsV19().getBoolean("sound_on_"+PREF_SOUNDS[i],true)?soundPercent(PREF_SOUNDS[i])+"%":"ปิด");
 new BlackDialogBuilder(this).setTitle("เสียงบันทึกจริง · ไม่มีดนตรี").setItems(labels,(d,i)->{playFarmFeedbackCue();adjustSound(i-1);}).setNeutralButton("การส่งเสียง",(d,w)->techMessage("สเตอริโอ / โมโน","ใช้ช่องเสียงซ้ายและขวาของไฟล์ตามที่อุปกรณ์รองรับ ระบบเสียง Android จัดการเอาต์พุตอุปกรณ์ช่องเดียว")).setNegativeButton("ปิด",this::playDialogClose).show();
}
void adjustSound(int index){
 String key=index<0?null:PREF_SOUNDS[index];int current=index<0?Math.round(volume*100):soundPercent(key);
 android.app.AlertDialog.Builder panel=new BlackDialogBuilder(this).setTitle((index<0?"เสียงรวม":SOUND_LABELS[index])+" · "+current+"%").setItems(index<0||"ttsMP3.com_VoiceText_2026-12-31_14-34-47.mp3".equals(key)?new String[]{"ลด 5%","เพิ่ม 5%"}:new String[]{"ลด 5%","เพิ่ม 5%",deviceSettingsV19().getBoolean("sound_on_"+key,true)?"ปิดเสียงนี้":"เปิดเสียงนี้"},(d,i)->{playFarmFeedbackCue();if(i==2){deviceSettingsV19().edit().putBoolean("sound_on_"+key,!deviceSettingsV19().getBoolean("sound_on_"+key,true)).apply();}else{int next=Math.max(0,Math.min(100,(Math.round(current/5f)+(i==0?-1:1))*5));if(key==null){volume=next/100f;deviceSettingsV19().edit().putFloat("volume",volume).apply();}else deviceSettingsV19().edit().putInt("sound_level_"+key,"ttsMP3.com_VoiceText_2026-12-31_14-34-47.mp3".equals(key)?Math.max(5,next):next).apply();}refreshTractorSound();adjustSound(index);}).setNegativeButton("กลับ",(d,w)->{playFarmFeedbackCue();soundSettings();});panel.show();
}
long eyeStarted;
void eyeSettings(){String[] names={"ปิด","ทุก 15 นาที","ทุก 20 นาที","ทุก 30 นาที"};new BlackDialogBuilder(this).setTitle("เตือนพักสายตา · "+p.getInt("eye_minutes",20)+" นาที").setItems(names,(d,i)->{playFarmFeedbackCue();p.edit().putInt("eye_minutes",new int[]{0,15,20,30}[i]).apply();eyeStarted=android.os.SystemClock.elapsedRealtime();}).setNegativeButton("ปิด",this::playDialogClose).show();}
void tickEyeBreak(){long now=android.os.SystemClock.elapsedRealtime();int minutes=p.getInt("eye_minutes",20);if(eyeStarted==0||minutes<=0||now-eyeStarted<60000L*minutes)return;eyeStarted=now;playFarmFeedbackCue();new BlackDialogBuilder(this).setTitle("พักสายตาสักครู่").setMessage("มองไกลจากจอประมาณ 20 วินาที แล้วค่อยกลับมาเล่น").setPositiveButton("รับทราบ",this::playDialogClose).show();}
enum IncidentPhase { CONTAIN, PRESERVE, ASSESS, RESTORE, VERIFY, FOLLOW_UP }
static final class IncidentEvidence {
 final long timestamp;final String event,scope,method,sourceIp;
 IncidentEvidence(long timestamp,String event,String scope,String method,String sourceIp){this.timestamp=timestamp;this.event=event;this.scope=scope;this.method=method;this.sourceIp=sourceIp;}
}
// Future authenticated, server-side implementation. No transport or live adapter is installed.
interface OnlineIncidentGateway {
 void disconnectSession(String incidentId,String sessionId);
 void denySource(String incidentId,String verifiedIp);
 void pauseAffectedService(String incidentId,String service);
 void notifyResponseTeams(String incidentId,IncidentEvidence evidence);
 void retainEvidence(String incidentId,IncidentEvidence evidence);
}
android.content.SharedPreferences incidentStore(){return getSharedPreferences("farm_incidents_local",MODE_PRIVATE);}
void logIncident(String code,String area,String method){
 android.content.SharedPreferences store=incidentStore();long seq=store.getLong("last_id",0L)+1;
 try{
 org.json.JSONObject row=new org.json.JSONObject().put("time",System.currentTimeMillis()).put("event",code).put("scope",area).put("method",method).put("source","local").put("ip",org.json.JSONObject.NULL);
 store.edit().putString("event_"+seq,row.toString()).putLong("last_id",seq).commit();
 }catch(org.json.JSONException ignored){}
}
String localStateProblem(java.util.Map<String,?> state){
 for(String k:new String[]{"money","seeds","crop","player_xp","owned_plots"}){Object v=state.get(k);if(v!=null&&(!(v instanceof Integer)||(Integer)v<0||k.equals("owned_plots")&&((Integer)v<6||(Integer)v>9)))return k;}
 for(int i=0;i<9;i++){Object v=state.get("plot"+i),kind=state.get("growing_"+i);if(v!=null&&(!(v instanceof Long)||(Long)v<0))return "plot"+i;if(kind!=null&&(!(kind instanceof Integer)||(Integer)kind<0||(Integer)kind>=plants.length))return "growing_"+i;}
 for(int i=0;i<plants.length;i++)for(String base:new String[]{"stock_","goods_"}){Object value=state.get(base+i);if(value!=null&&(!(value instanceof Integer)||(Integer)value<0))return base+i;}
 return "";
}
void suspendLocalFarm(String scope){
 logIncident("LOCAL_STATE_INVALID",scope,"data_validation");p.edit().putBoolean("local_quarantine",true).remove("signed_in").commit();inFarm=false;fx("phone-tap.wav");login();
}
String assetIntegrityIssue(){
 try(java.io.BufferedReader reader=new java.io.BufferedReader(new java.io.InputStreamReader(getAssets().open("farm-integrity.sha256"),java.nio.charset.StandardCharsets.UTF_8))){
  java.util.HashSet<String> checked=new java.util.HashSet<>();String line;byte[] buffer=new byte[8192];while((line=reader.readLine())!=null){
   if(line.length()<69||!line.substring(0,64).matches("[0-9a-f]{64}")||!line.startsWith("  ./",64))return "asset_manifest_format";
   String path=line.substring(68);if(!path.matches("[A-Za-z0-9._/-]+")||path.startsWith("/")||path.contains("..")||!checked.add(path))return "asset_manifest_path";
   java.security.MessageDigest digest=java.security.MessageDigest.getInstance("SHA-256");try(java.io.InputStream input=getAssets().open(path)){int n;while((n=input.read(buffer))!=-1)digest.update(buffer,0,n);}catch(java.io.IOException e){return "asset_missing:"+path;}
   StringBuilder hex=new StringBuilder();for(byte x:digest.digest()){hex.append(Character.forDigit((x>>>4)&15,16));hex.append(Character.forDigit(x&15,16));}if(!line.substring(0,64).contentEquals(hex))return "asset_mismatch:"+path;
  }
  for(String f:PREF_SOUNDS)if(!checked.contains(f))return "asset_unlisted:"+f;return "";
 }catch(java.io.IOException|java.security.NoSuchAlgorithmException e){return "asset_manifest_unavailable";}
}
String assetReadiness(){StringBuilder missing=new StringBuilder();for(String file:PREF_SOUNDS)try(java.io.InputStream in=getAssets().open(file)){if(in.read()<0)missing.append(file).append("\n");}catch(java.io.IOException ex){missing.append(file).append("\n");}return missing.toString();}
String evidenceSummary(){android.content.SharedPreferences store=incidentStore();long last=store.getLong("last_id",0L);StringBuilder out=new StringBuilder("จำนวนบันทึก: "+last+"\nแสดงล่าสุด 12 รายการ · ไม่มีการเก็บ IP หรือข้อมูลล็อกอิน\n");for(long id=last;id>0&&id>last-12;id--)out.append(store.getString("event_"+id,"")).append("\n");return out.toString();}
String localCreditBaht(){return java.math.BigDecimal.valueOf(p.getLong("local_credit_satang",0),2).toPlainString();}
void creditDraftPanel(){
 playFarmFeedbackCue();
 String[] targets={"รายบัญชีฟาร์ม","ทุกบัญชี","รายบัญชี LINE ที่เชื่อมแล้ว"};
 new BlackDialogBuilder(this).setTitle("เครดิตในเกม · ยอด "+localCreditBaht()+" บาท").setItems(targets,(d,i)->{playFarmFeedbackCue();creditDraftAmount(targets[i],i);}).setNegativeButton("ปิด",this::playDialogClose).show();
}
void creditDraftAmount(String scope,int audience){
 boolean single=audience!=1;
 LinearLayout fields=new LinearLayout(this);fields.setOrientation(LinearLayout.VERTICAL);
 android.widget.EditText target=new android.widget.EditText(this);target.setSingleLine(true);target.setHint(audience==0?"เบอร์บัญชีฟาร์มในเครื่อง":"รหัสอ้างอิงบัญชี LINE");
 target.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(80)});
 if(single)fields.addView(target);
 android.widget.EditText amount=new android.widget.EditText(this);amount.setSingleLine(true);amount.setHint("จำนวนเงินบาทต่อบัญชี");amount.setInputType(8194);
 amount.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(12)});fields.addView(amount);
 android.app.AlertDialog form=new BlackDialogBuilder(this).setTitle(scope+" · ร่างในเครื่อง").setView(fields).setPositiveButton("ดูร่าง",null).setNegativeButton("ยกเลิก",this::playDialogClose).create();
 form.setOnShowListener(d->{Button preview=form.getButton(android.app.AlertDialog.BUTTON_POSITIVE);preview.setSoundEffectsEnabled(false);preview.setFilterTouchesWhenObscured(true);preview.setOnClickListener(v->{
  String value=amount.getText().toString().trim();
  if(!value.matches("[0-9]{1,9}([.][0-9]{1,2})?")){amount.setError("ใช้เลขจำนวนเงินไม่เกินสองตำแหน่งทศนิยม");playFarmFeedbackCue();return;}
  java.math.BigDecimal baht=new java.math.BigDecimal(value).setScale(2);
  if(baht.signum()<=0){amount.setError("จำนวนต้องมากกว่าศูนย์");playFarmFeedbackCue();return;}
  if(single&&target.getText().toString().trim().isEmpty()){target.setError("ระบุรหัสอ้างอิงบัญชี");playFarmFeedbackCue();return;}
  if(audience==2){form.dismiss();techMessage("ร่าง LINE เท่านั้น",scope+" · "+baht.toPlainString()+" บาท · ไม่ได้เชื่อม LINE หรือแจกเครดิต");return;}
  String account=p.getString("phone","");
  if(account.isEmpty()||(single&&!account.equals(target.getText().toString().trim()))){target.setError("ไม่พบบัญชีนี้ในเครื่อง");playFarmFeedbackCue();return;}
  playFarmFeedbackCue();form.dismiss();new BlackDialogBuilder(this).setTitle("ยืนยันแจกเครดิตในเกม")
   .setMessage(baht.toPlainString()+" บาท · 1 บัญชีในเครื่อง · ไม่ใช่การโอนเงินจริง")
   .setPositiveButton("ยืนยันด้วยการล็อกหน้าจอ",(dialog,w)->{playFarmFeedbackCue();authorizeLocalCredit(baht.movePointRight(2).longValueExact(),account);})
   .setNegativeButton("ยกเลิก",this::playDialogClose).show();
 });});form.show();
}
private long adminPinRetryAfter;
private boolean canConfirmAdmin(){return inFarm&&p.getBoolean("signed_in",false)&&!p.getBoolean("local_quarantine",false);}
void localAdminMenu(){
 new BlackDialogBuilder(this).setTitle("เมนูแอดมิน · ใช้รหัสเข้าเกม")
  .setItems(new String[]{"อนุมัติเงินตั้งต้น "+START+" บาท","เหตุการณ์ความปลอดภัย","เครดิตเงินบาทในเครื่อง"},(d,i)->{
   if(i==0)confirmAdminWithPlayerPin(this::approveStarter);
   else if(i==1)confirmAdminWithPlayerPin(()->incidentPanel(false));
   else if(i==2)confirmAdminWithPlayerPin(this::creditDraftPanel);
  }).setNegativeButton("ปิด",this::playDialogClose).show();
}
private boolean matchesPlayerPin(String entered) throws Exception{
 String expected=p.getString("key","");
 return entered.matches("[0-9]{6}")&&!expected.isEmpty()&&MessageDigest.isEqual(
  hash(entered,Base64.decode(p.getString("salt",""),2)).getBytes(java.nio.charset.StandardCharsets.UTF_8),
  expected.getBytes(java.nio.charset.StandardCharsets.UTF_8));
}
void confirmAdminWithPlayerPin(Runnable action){
 if(!canConfirmAdmin())return;
 final String session=onlineSession;
 if(session==null||session.isEmpty()){notice("เข้าสู่ระบบออนไลน์ด้วยบัญชีแอดมินก่อนใช้เมนูนี้");return;}
 EditText field=new EditText(this);field.setSingleLine(true);
 field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
 field.setHint("รหัสเข้าเกม 6 หลัก");
 field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6)});
 AlertDialog dialog=new BlackDialogBuilder(this).setTitle("ยืนยันสิทธิ์แอดมินด้วยรหัสเข้าเกม").setView(field)
  .setPositiveButton("ยืนยันสิทธิ์แอดมิน",null).setNegativeButton("ยกเลิก",this::playDialogClose).create();
 dialog.setOnShowListener(d->{
  if(dialog.getWindow()!=null)dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
  dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   if(!canConfirmAdmin()||!session.equals(onlineSession)){dialog.dismiss();return;}
   if(android.os.SystemClock.elapsedRealtime()<adminPinRetryAfter){field.setError("กรุณารอ 1 นาทีแล้วลองอีกครั้ง");return;}
   String entered=field.getText().toString();
   if(!entered.matches("[0-9]{6}")){field.setError("กรอกรหัสเข้าเกมเป็นตัวเลข 6 หลัก");return;}
   try{
    if(!matchesPlayerPin(entered)){
     adminPinRetryAfter=android.os.SystemClock.elapsedRealtime()+60000;
     field.setText("");field.setError("รหัสเข้าเกมไม่ถูกต้อง");return;
    }
   }catch(Exception ignored){field.setError("ตรวจสอบรหัสเข้าเกมไม่ได้");return;}
   if(onlineBusy){field.setError("กำลังติดต่อเซิร์ฟเวอร์ กรุณาลองอีกครั้ง");return;}
   field.setText("");
   runOnline(()->onlineRpc("farm_admin_reset_allowed_v1",new org.json.JSONObject().put("p_session",session)),result->{
    if(!dialog.isShowing()||!canConfirmAdmin()||!session.equals(onlineSession))return;
    if(!Boolean.TRUE.equals(result)){
     field.setError(Boolean.FALSE.equals(result)?"ไม่มีสิทธิ์แอดมิน หรือเซสชันหมดอายุ กรุณาเข้าสู่ระบบออนไลน์ด้วยบัญชีเดิมอีกครั้ง":"ตรวจสิทธิ์กับเซิร์ฟเวอร์ไม่ได้ กรุณาลองใหม่");return;
    }
    dialog.dismiss();action.run();
   });
  });
 });dialog.show();
}

void approveStarter(){
 if(!p.getBoolean("starter_pending",false)||p.getBoolean("starter_approved",false)){notice("ไม่มีคำขอเงินตั้งต้นที่รออนุมัติ");return;}
 if(money>Integer.MAX_VALUE-START){notice("ยอดเงินบาทเต็ม");return;}
 int next=money+START;
 if(!p.edit().putBoolean("starter_approved",true).remove("starter_pending").putInt("money",next).commit()){notice("บันทึกเงินตั้งต้นไม่สำเร็จ");return;}
 money=next;page(4);notice("แอดมินอนุมัติเงินตั้งต้น "+START+" บาทแล้ว");
}

static final int LOCAL_CREDIT_AUTH=4121;
long pendingCreditSatang;
String pendingCreditAccount;
void authorizeLocalCredit(long satang,String account){
 if(!inFarm||!p.getBoolean("signed_in",false)||p.getBoolean("local_quarantine",false)||pendingCreditAccount!=null)return;
 android.app.KeyguardManager guard=(android.app.KeyguardManager)getSystemService(KEYGUARD_SERVICE);
 android.content.Intent prompt=guard!=null&&guard.isDeviceSecure()?guard.createConfirmDeviceCredentialIntent("อนุมัติเครดิตในเครื่อง","เฉพาะผู้ที่ยืนยันการล็อกหน้าจอเครื่องนี้ได้"):null;
 if(prompt==null){notice("ต้องตั้งการล็อกหน้าจอ Android ก่อนอนุมัติเครดิต");return;}
 pendingCreditSatang=satang;pendingCreditAccount=account;
 try{startActivityForResult(prompt,LOCAL_CREDIT_AUTH);}catch(android.content.ActivityNotFoundException ex){pendingCreditAccount=null;pendingCreditSatang=0;notice("เปิดการยืนยัน Android ไม่ได้");}
}
@Override protected void onActivityResult(int request,int result,android.content.Intent data){
 super.onActivityResult(request,result,data);if(request!=LOCAL_CREDIT_AUTH)return;
 long grant=pendingCreditSatang;String account=pendingCreditAccount;pendingCreditSatang=0;pendingCreditAccount=null;
 if(!inFarm||!p.getBoolean("signed_in",false)||p.getBoolean("local_quarantine",false))return;
 if(result!=RESULT_OK||grant<=0||account==null||!account.equals(p.getString("phone",""))){notice("ไม่ได้อนุมัติเครดิต");return;}
 long balance=p.getLong("local_credit_satang",0);
 if(balance<0||balance>Long.MAX_VALUE-grant){notice("ยอดเครดิตไม่ถูกต้องหรือเต็ม");return;}
 if(!p.edit().putLong("local_credit_satang",balance+grant).commit()){notice("บันทึกเครดิตไม่สำเร็จ");return;}
 logIncident("LOCAL_CREDIT_GRANTED","credit","device_credential");
 fx("credit-grant.mp3");notice("แจกเครดิตในเกมสำเร็จ · ยอด "+java.math.BigDecimal.valueOf(balance+grant,2).toPlainString()+" บาท");
}
void incidentPanel(boolean locked){
 playFarmFeedbackCue();
 long lastLock=incidentStore().getLong("admin_lock_notice_until",0L);
 String lockNotice=lastLock>0?" · มีข้อความแจ้งรหัสล็อก":"";
 String[] options=locked?new String[]{"ดูสถานะตรวจสอบ","คู่มือทีม"}:new String[]{"ดูสถานะตรวจสอบ","อ่านบันทึกเหตุการณ์"+lockNotice,"สร้างจุดกู้คืนข้อมูลพื้นฐาน","กู้ข้อมูลพื้นฐานจากจุดที่บันทึก","คู่มือทีม","ขอบเขตการป้องกัน"};
 new BlackDialogBuilder(this).setTitle("ตอบสนองเหตุผิดปกติ · ออฟไลน์").setItems(options,(d,i)->{playFarmFeedbackCue();if(i==0)showIncidentCheck();else if(locked||i==4)incidentGuide();else if(i==1)techMessage("หลักฐานในเครื่อง",(lastLock>0?"แจ้งแอดมิน: รหัสถูกล็อกหลังกรอกผิด 5 ครั้ง · สิ้นสุดการล็อกตามเวลา "+new java.util.Date(lastLock)+"\n\n":"")+evidenceSummary());else if(i==2)saveIncidentCheckpoint();else if(i==3)restoreIncidentCheckpoint();else techMessage("ขอบเขตการป้องกัน","ตรวจ SHA-256 ของสินทรัพย์ก่อนเข้าเกม · ระงับบัญชีในเครื่องเมื่อข้อมูลไม่ผ่าน · ไม่ได้พิสูจน์ว่า APK ที่ดัดแปลงเป็นของแท้ · ไม่เฝ้าดูแอปอื่นหรือส่ง IP");}).setNegativeButton("ปิด",this::playDialogClose).show();
}
void showIncidentCheck(){String problem=localStateProblem(p.getAll()),assets=assetIntegrityIssue();techMessage("ตรวจข้อมูลและไฟล์เสียง",(problem.isEmpty()?"ข้อมูลพื้นฐานผ่านการตรวจชนิดและช่วง":"ข้อมูลผิดปกติ: "+problem)+"\n"+(assets.isEmpty()?"แฮชสินทรัพย์ตรงกับรายการที่บรรจุ":"ตรวจแฮชสินทรัพย์ไม่ผ่าน:\n"+assets)+"\nไม่ระบุได้ว่าข้อมูลรั่วหรือไฟล์ทั้งหมดถูกแก้ไขหรือไม่");}
boolean checkpointKey(String k){return k.matches("money|seeds|crop|player_xp|owned_plots|plot[0-8]|(stock|goods|growing|soil|threats|weed_at|pest_at|fertilized|crop_lots|box_lots|packed)_[0-9]+");}
void saveIncidentCheckpoint(){
 java.util.Map<String,?> state=p.getAll();if(!localStateProblem(state).isEmpty()){notice("ข้อมูลไม่ผ่านการตรวจ ไม่สร้างจุดกู้คืน");return;}
 org.json.JSONObject data=new org.json.JSONObject();try{for(java.util.Map.Entry<String,?> row:state.entrySet())if(checkpointKey(row.getKey()))data.put(row.getKey(),row.getValue());boolean ok=incidentStore().edit().putString("checkpoint",data.toString()).putLong("checkpoint_time",System.currentTimeMillis()).commit();if(ok)logIncident("CHECKPOINT_SAVED","base_farm","manual");notice(ok?"บันทึกจุดกู้คืนข้อมูลพื้นฐานในเครื่องแล้ว":"บันทึกจุดกู้คืนไม่สำเร็จ");}catch(org.json.JSONException e){notice("สร้างจุดกู้คืนไม่ได้");}
}
void restoreIncidentCheckpoint(){
 playFarmFeedbackCue();
 new BlackDialogBuilder(this).setTitle("กู้ข้อมูลฟาร์มพื้นฐาน").setMessage("จะแทนที่บาทในเกม เมล็ด ผลผลิต และสถานะแปลงด้วยจุดกู้คืนในเครื่อง ไม่ใช่การกู้บัญชีหรือทั้งเกม").setPositiveButton("กู้และตรวจอีกครั้ง",(d,w)->applyIncidentCheckpoint()).setNegativeButton("ยกเลิก",this::playDialogClose).show();
}
void applyIncidentCheckpoint(){
 try{String data=incidentStore().getString("checkpoint",null);if(data==null){incidentStatus("ยังไม่มีจุดกู้คืน");return;}org.json.JSONObject snapshot=new org.json.JSONObject(data);java.util.HashMap<String,Object> values=new java.util.HashMap<>();java.util.Iterator<String> keys=snapshot.keys();while(keys.hasNext()){String k=keys.next();if(!checkpointKey(k))throw new org.json.JSONException("unexpected field");Object v=snapshot.get(k);if(k.matches("plot[0-8]|(weed_at|pest_at)_[0-9]+"))v=snapshot.getLong(k);values.put(k,v);}
 String issue=localStateProblem(values);if(!issue.isEmpty()||!assetIntegrityIssue().isEmpty()){logIncident("RESTORE_CHECK_FAILED","base_farm","validation");incidentStatus("จุดกู้คืนหรือไฟล์เสียงไม่ผ่านการตรวจ");return;}
 android.content.SharedPreferences.Editor edit=p.edit();for(String k:p.getAll().keySet())if(checkpointKey(k))edit.remove(k);
 for(java.util.Map.Entry<String,Object> row:values.entrySet()){String k=row.getKey();Object v=row.getValue();if(v instanceof Integer)edit.putInt(k,(Integer)v);else if(v instanceof Long)edit.putLong(k,(Long)v);else if(v instanceof Boolean)edit.putBoolean(k,(Boolean)v);else if(v instanceof String)edit.putString(k,(String)v);else throw new org.json.JSONException("unsupported type");}
 if(!edit.remove("local_quarantine").remove("signed_in").commit()){incidentStatus("บันทึกการกู้คืนไม่สำเร็จ");return;}logIncident("CHECKPOINT_RESTORED","base_farm","verified_types_and_assets");playFarmFeedbackCue();inFarm=false;login();Toast.makeText(this,"กู้ข้อมูลพื้นฐานแล้ว กรุณาเข้าสู่ระบบใหม่",Toast.LENGTH_LONG).show();
 }catch(org.json.JSONException ex){logIncident("RESTORE_CHECK_FAILED","base_farm","invalid_snapshot");incidentStatus("อ่านจุดกู้คืนไม่ได้");}
}
void incidentStatus(String message){if(inFarm&&feedback!=null)notice(message);else if(loginError!=null){playFarmFeedbackCue();loginError.setText(message);}}
void incidentGuide(){techMessage("คู่มือทีม · ยังไม่ส่งออก","1. แยกระบบที่ได้รับผลและเก็บหลักฐานโดยไม่ใส่ข้อมูลลับ\n2. ตรวจข้อมูลและขอบเขต ออกงานแก้ไขและแพตช์\n3. กู้จากข้อมูลที่ตรวจแล้วและตรวจซ้ำก่อนเปิดบริการ\n4. ให้ผู้รับผิดชอบพิจารณาการแจ้งผู้เล่นหรือส่งให้ฝ่ายกฎหมาย\n5. บันทึกบทเรียนและนัดฝึกซ้อมทีม\nการแจ้งทีม การบล็อก IP และการสั่งหยุดเซิร์ฟเวอร์ยังไม่เชื่อมต่อ");}
void farmTech(){
 String[] choices={"หุ่นยนต์เตรียมดินและหว่านเมล็ด","พยากรณ์อากาศและพลังงาน","คลังสินค้าอัจฉริยะ","พลังงานและกำจัดแมลงอัตโนมัติ","โรงเรือนอัจฉริยะ","สแกนสัตว์","ประวัติพันธุ์พืช","วิเคราะห์กำไร","คัดเกรดผลผลิต","เส้นทางรถไถ","กล้องเฝ้าสัตว์ป่า","แผงควบคุมอุปกรณ์ในเกม","ตรวจคุณภาพและกรองน้ำ","เทคโนโลยีชุดที่ 2"};
 new BlackDialogBuilder(this).setTitle("เทคโนโลยีในฟาร์ม").setItems(choices,(d,i)->{playFarmFeedbackCue();
  if(i==0)chooseRobotSeed();else if(i==1)farmWeather();else if(i==2)smartInventory();else if(i==3)powerControls();else if(i==4)greenhouseControls();else if(i==5)animalScan();else if(i==6)varietyHistory();else if(i==7)farmLedger();else if(i==8)gradeReport();else if(i==9)tractorRoute();else if(i==10)wildlifeCamera();else if(i==11)localDevicePanel();else if(i==12)waterQualityPanel();else techTwo();
 }).setNegativeButton("ปิด",this::playDialogClose).show();
}
void chooseRobotSeed(){
 if(p.contains("sow_robot_plot")||tillPlot!=-1||tractorOn){notice("ต้องรอให้งานเดิมเสร็จและหยุดรถไถก่อน");return;}
 int plot=pos;
 if(plot<0||plot>=owned||plots[plot]!=0){notice("เลือกแปลงว่างที่เป็นเจ้าของก่อน");return;}
 java.util.ArrayList<Integer> ids=new java.util.ArrayList<>();java.util.ArrayList<String> names=new java.util.ArrayList<>();
 for(int i=0;i<stock.length;i++)if(stock[i]>0){ids.add(i);names.add(plants[i]+" · "+stock[i]+" เมล็ด");}
 if(ids.isEmpty()||seeds<=0){notice("ไม่มีเมล็ดสำหรับหว่าน");return;}
 new BlackDialogBuilder(this).setTitle("เลือกเมล็ดสำหรับแปลง "+(plot+1)).setItems(names.toArray(new String[0]),(d,i)->{playFarmFeedbackCue();
  p.edit().putInt("sow_robot_plot",plot).putInt("sow_robot_seed",ids.get(i)).apply();tickSowingRobot();
 }).setNegativeButton("ยกเลิก",this::playDialogClose).show();
}
void tickSowingRobot(){
 int i=p.getInt("sow_robot_plot",-1);if(i<0||tillPlot!=-1)return;
 int seed=p.getInt("sow_robot_seed",-1);
 if(i>=owned||plots[i]!=0||seed<0||seed>=stock.length||stock[seed]==0||seeds<=0){clearSowingRobot();if(tractorOn)tractorAction(-1,4,"หยุดเครื่อง");notice("งานหว่านถูกยกเลิก: แปลงหรือเมล็ดไม่พร้อม");return;}
 if(soil[i]==1){if(p.getInt("tractor_wear",0)>=100){clearSowingRobot();notice("หยุดหุ่นยนต์: รถไถต้องซ่อม");return;}if(!tractorOn)tractorAction(-1,0,"สตาร์ตเครื่อง");tractorAction(i,1,"ไถพรวนดิน");return;}
 if(soil[i]==2){if(!tractorOn)tractorAction(-1,0,"สตาร์ตเครื่อง");tractorAction(i,2,"ไถยกร่อง");return;}
 if(soil[i]==3){tractorAction(i,3,"ปล่อยน้ำเข้าแปลง");return;}
 if(!canPlant(i)){clearSowingRobot();if(tractorOn)tractorAction(-1,4,"หยุดเครื่อง");notice("งานหว่านถูกยกเลิก: สภาพดินยังไม่พร้อมปลูก");return;}
 sowPlot(i,seed);save();clearSowingRobot();
 if(tractorOn)tractorAction(-1,4,"หยุดเครื่อง");if(plots[i]==1)fx("plant.wav");notice("หุ่นยนต์หว่าน"+plants[seed]+" ในแปลง "+(i+1)+(plots[i]==1?" แล้ว":" แต่เมล็ดไม่งอก"));
}
void clearSowingRobot(){p.edit().remove("sow_robot_plot").remove("sow_robot_seed").apply();}
int battery(){return p.getInt("farm_battery",0);}
long powerDay(){return Math.floorDiv(System.currentTimeMillis()-p.getLong("ambience_epoch",0),1800000L);}
int[] powerOutput(){java.util.Random r=new java.util.Random(powerDay()*48271L+614L);int cloud=r.nextInt(101),wind=r.nextInt(31);return new int[]{night()?0:(100-cloud)*(100-solarDirt())/100,wind<4?0:Math.min(100,wind*4)};}
long nextPowerTick;
void tickFarmPower(){
 long now=android.os.SystemClock.elapsedRealtime();if(now<nextPowerTick)return;nextPowerTick=now+10000;
 int[] output=powerOutput();int previous=battery(),charge=Math.min(100,previous+(output[0]+output[1])/20);
 int target=-1;if(charge>=10&&p.getBoolean("auto_pest_power",false))for(int i=0;i<owned;i++)if((threats[i]&2)!=0){target=i;break;}
 if(target>=0)charge-=10;
 if(charge!=previous)p.edit().putInt("farm_battery",charge).apply();
 if(target>=0){int selected=pos;pos=target;try{removeThreat(2);}finally{pos=selected;}}
}
void powerControls(){fx("phone-tap.wav");
 new BlackDialogBuilder(this).setTitle("พลังงานและกำจัดแมลงอัตโนมัติ").setMessage("แบตเตอรี่ "+battery()+"/100 · กำจัดแมลงครั้งละ 10 หน่วย\nสถานะ: "+(p.getBoolean("auto_pest_power",false)?"เปิด":"ปิด")).setPositiveButton("สลับเปิด/ปิด",(d,w)->{boolean on=!p.getBoolean("auto_pest_power",false);p.edit().putBoolean("auto_pest_power",on).apply();notice(on?"เปิดกำจัดแมลงอัตโนมัติ":"ปิดกำจัดแมลงอัตโนมัติ");}).setNegativeButton("ปิด",this::playDialogClose).show();
}
void greenhouseControls(){
 int hours=p.getInt("greenhouse_light_hours",12),hour=farmHour();
 boolean light=Math.floorMod(hour-6,24)<hours;
 int temperature=greenhouseTemperature(),humidity=night()?76:62;
 farmInfo("โรงเรือนอัจฉริยะ","ค่าจำลอง · อากาศ "+(humidity>=75?"ชื้น":"ปกติ")+" · "+temperature+" °C · ความชื้น "+humidity+"%\nไฟ "+(light?"เปิด":"ปิด")+" · "+hours+" ชั่วโมงจาก 06:00",()->new BlackDialogBuilder(this).setTitle("ตั้งเวลาไฟโรงเรือน").setItems(new String[]{"ไม่เปิดไฟ","8 ชั่วโมง","12 ชั่วโมง","16 ชั่วโมง"},(d,i)->{playFarmFeedbackCue();p.edit().putInt("greenhouse_light_hours",new int[]{0,8,12,16}[i]).apply();greenhouseControls();}).setNegativeButton("ปิด",this::playDialogClose).show());
}
void farmInfo(String title,String text,Runnable configure){new BlackDialogBuilder(this).setTitle(title).setMessage(text).setPositiveButton("ตั้งค่า",(d,w)->{fx("phone-tap.wav");configure.run();}).setNegativeButton("ปิด",this::playDialogClose).show();}

int farmHour(){int phase=farmPhase(),slot=phase/300000;return ((FARM_TIMES[slot]+(phase%300000)*(FARM_TIMES[slot+1]-FARM_TIMES[slot])/300000)%1440)/60;}
static final long PET_HOUR=3600000L,PET_VACCINE_WINDOW=24*PET_HOUR;
long careAge(int i,String key){return Math.max(0,System.currentTimeMillis()-p.getLong("pet_"+key+"_"+i,System.currentTimeMillis()));}
boolean petVaccinated(int i){long until=p.getLong("pet_vaccine_until_"+i,0);return until>System.currentTimeMillis();}
int petHealth(int i){int food=(int)Math.min(35,careAge(i,"meal")/PET_HOUR*5),water=(int)Math.min(45,careAge(i,"water")/PET_HOUR*8);int penalty=petVaccinated(i)?0:System.currentTimeMillis()-p.getLong("pens_clean_at",0L)<3600000L?3:10;return Math.max(0,100-food-water-penalty);}
void animalScan(){
 java.util.ArrayList<Integer> ids=new java.util.ArrayList<>();java.util.ArrayList<String> names=new java.util.ArrayList<>();
 for(int i=0;i<petOwned.length;i++)if(petOwned[i]){ids.add(i);int pet=i;android.content.SharedPreferences.Editor e=p.edit();for(String key:new String[]{"meal","water"})if(!p.contains("pet_"+key+"_"+pet))e.putLong("pet_"+key+"_"+pet,System.currentTimeMillis());e.apply();names.add(PET[i]+" · สุขภาพ "+petHealth(i)+"/100");}
 if(ids.isEmpty()){notice("ยังไม่มีสัตว์ในฟาร์ม");return;}
 new BlackDialogBuilder(this).setTitle("สแกนสุขภาพสัตว์ในเกม").setItems(names.toArray(new String[0]),(d,i)->{playFarmFeedbackCue();petCare(ids.get(i));}).setNegativeButton("ปิด",this::playDialogClose).show();
}
void petCare(int i){
 int health=petHealth(i);String status=health<45?"ต้องดูแลทันที":health<75?"ควรดูแล":"ปกติ";
 String vaccine=petVaccinated(i)?"ยังมีผล":"ถึงกำหนด";
 String info="สุขภาพ "+health+"/100 · "+status+"\nให้อาหารล่าสุด "+careAge(i,"meal")/PET_HOUR+" ชม.\nให้น้ำล่าสุด "+careAge(i,"water")/PET_HOUR+" ชม.\nวัคซีนในเกม: "+vaccine;
 new BlackDialogBuilder(this).setTitle(PET[i]).setMessage(info).setPositiveButton("ดูแล",(d,w)->petCareActions(i)).setNeutralButton("ประวัติ",(d,w)->new BlackDialogBuilder(this).setTitle("ประวัติการดูแล "+PET[i]).setMessage(p.getString("pet_care_history_"+i,"ยังไม่มีประวัติ")).setPositiveButton("กลับ",(dd,ww)->petCare(i)).show()).setNegativeButton("ปิด",this::playDialogClose).show();
}
void petCareActions(int i){
 String[] actions={"ให้อาหาร (ใช้ระบบเดิม)","เติมน้ำ","รักษาในเกม · 5 บาทในเกม","ฉีดวัคซีนในเกม · 3 บาทในเกม"};
 new BlackDialogBuilder(this).setTitle("ดูแล "+PET[i]).setItems(actions,(d,a)->{playFarmFeedbackCue();
  long now=System.currentTimeMillis();if(a==0){feedAnimal(i);return;}
  if(a==1){p.edit().putLong("pet_water_"+i,now).apply();notice("เติมน้ำให้"+PET[i]+"แล้ว");return;}
  if(a==2&&petHealth(i)>=75&&!p.getBoolean("pet_injury_"+i,false)){notice("สุขภาพปกติ ไม่ต้องรักษา");return;}if(a==3&&petVaccinated(i)){notice("วัคซีนยังมีผล");return;}
  int cost=a==2?5:3;if(money<cost){notice("บาทในเกมไม่พอ");return;}
  farmMoney(-cost);android.content.SharedPreferences.Editor e=p.edit();
  if(a==2)e.putLong("pet_meal_"+i,now).putLong("pet_water_"+i,now).remove("pet_injury_"+i).remove("pet_first_aid_"+i);else e.putLong("pet_vaccine_until_"+i,now+PET_VACCINE_WINDOW);
  String date=new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",java.util.Locale.ROOT).format(new java.util.Date(now));
  String history=date+" · "+actions[a]+"\n"+p.getString("pet_care_history_"+i,"");
  e.putString("pet_care_history_"+i,history.substring(0,Math.min(1500,history.length()))).apply();save();petCare(i);
 }).setNegativeButton("กลับ",(d,w)->{playFarmFeedbackCue();petCare(i);}).show();
}
void sowPlot(int i,int seed){int quality=consumeSeedLot(seed);stock[seed]--;seeds--;int chance=Math.max(35,Math.min(100,(quality+seedScore(i))/2+20));if(java.util.concurrent.ThreadLocalRandom.current().nextInt(100)>=chance){recordFarmEvent("เมล็ด"+plants[seed]+"ไม่งอกในแปลง "+(i+1)+" · คุณภาพล็อต "+quality+"%");return;}growing[i]=seed;recordVariety(seed);int previous=p.getInt("previous_seed_"+i,-1);boolean rotated=previous>=0&&previous!=seed;adjustMinerals(i,rotated?-1:-4,rotated?-1:-2,rotated?-1:-3);p.edit().putInt("previous_seed_"+i,seed).remove("plot_wet_until_"+i).remove("plot_wet_penalty_"+i).apply();p.edit().remove("storm_shelter_"+i).apply();if(p.getBoolean("pollinator_border_"+i,false)||p.getBoolean("hive_quiet",false)&&p.getBoolean("hive_fenced",false)&&!p.getBoolean("hive_disturbed",false))p.edit().putLong("pollination_"+i,1L).apply();plots[i]=1;earn(4);goalEvent(0);}
void recordVariety(int seed){String key="variety_sown_"+seed;long count=p.getLong(key,0);if(count<Long.MAX_VALUE)p.edit().putLong(key,count+1).apply();}
void varietyHistory(){
 StringBuilder text=new StringBuilder();
 for(int i=0;i<plants.length;i++){long count=p.getLong("variety_sown_"+i,0);if(count>0)text.append(plants[i]).append(": ").append(count).append(" แปลง\n");}
 if(text.length()==0)text.append("ยังไม่มีประวัติหลังเปิดใช้ระบบนี้");
 new BlackDialogBuilder(this).setTitle("ประวัติพันธุ์พืชที่ปลูก").setMessage(text).setPositiveButton("ปิด",this::playDialogClose).show();
}
boolean ownDebuggerReported;
void observeOwnDebugger(){
 if(!ownDebuggerReported&&(getApplicationInfo().flags&android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)==0&&android.os.Debug.isDebuggerConnected()){
  ownDebuggerReported=true;logIncident("LOCAL_DEBUGGER_ATTACHED","app_process","android_debug_status");
 }
}
long coinWindowStart=-1,coinWindowIncome;
int coinWindowCredits;
boolean coinWindowReported;
void observeCoinCredit(int delta){
 if(delta<=0)return;
 long now=android.os.SystemClock.elapsedRealtime();
 if(coinWindowStart<0||now-coinWindowStart>=10000L){coinWindowStart=now;coinWindowIncome=0;coinWindowCredits=0;coinWindowReported=false;}
 coinWindowIncome+=delta;if(coinWindowCredits<Integer.MAX_VALUE)coinWindowCredits++;
 // Advisory only: legitimate rapid sales must not lock out the player.
 if(!coinWindowReported&&(coinWindowIncome>=10000L||coinWindowCredits>=40)){
  coinWindowReported=true;logIncident("LOCAL_COIN_BURST","money","advisory_local_window");
 }
}
void farmMoney(int delta){
 long balance=(long)money+delta;if(balance<0||balance>Integer.MAX_VALUE){logIncident("LOCAL_COIN_RANGE_REJECTED","money","transaction_validation");return;}
 money=(int)balance;observeCoinCredit(delta);if(delta<0)paymentCueV20();
 String key=delta>=0?"farm_income":"farm_expense";
 long prior=p.getLong(key,0),amount=Math.abs((long)delta);
 p.edit().putLong(key,prior+Math.min(amount,Long.MAX_VALUE-prior)).apply();
}
void farmLedger(){
 long income=p.getLong("farm_income",0),expenses=p.getLong("farm_expense",0);
 new BlackDialogBuilder(this).setTitle("วิเคราะห์กำไรฟาร์ม").setMessage("นับตั้งแต่เริ่มใช้ระบบนี้\nรายรับรวม "+income+" บาทในเกม\nรายจ่ายรวม "+expenses+" บาทในเกม\nสุทธิ "+(income-expenses)+" บาทในเกม\nยอดเงินปัจจุบัน "+money+" บาทในเกม").setPositiveButton("ปิด",this::playDialogClose).show();
}
void recordGrade(int cropKind,boolean premium){String key="harvest_grade_"+cropKind+"_"+(premium?"a":"b");long count=p.getLong(key,0);if(count<Long.MAX_VALUE)p.edit().putLong(key,count+1).apply();}
void gradeReport(){
 StringBuilder text=new StringBuilder("ผลคัดเกรดสะสมตั้งแต่เริ่มใช้ระบบ\nA = ใส่ปุ๋ย · B = ไม่ใส่ปุ๋ย\n");
 for(int i=0;i<plants.length;i++){long a=p.getLong("harvest_grade_"+i+"_a",0),b=p.getLong("harvest_grade_"+i+"_b",0);if(a>0||b>0)text.append(plants[i]).append(" · A ").append(a).append(" · B ").append(b).append("\n");}
 new BlackDialogBuilder(this).setTitle("คัดเกรดผลผลิต").setMessage(text).setPositiveButton("ปิด",this::playDialogClose).show();
}
void tractorRoute(){
 java.util.ArrayList<Integer> route=new java.util.ArrayList<>();
 for(int i=0;i<owned;i++)if(plots[i]==0&&soil[i]>=1&&soil[i]<=3)route.add(i);
 if(route.isEmpty()){notice("ไม่มีแปลงที่ต้องเตรียมดิน");return;}
 StringBuilder text=new StringBuilder();int previous=pos;
 while(!route.isEmpty()){
  int best=0,distance=Integer.MAX_VALUE;
  for(int j=0;j<route.size();j++){int i=route.get(j),step=Math.abs(i/3-previous/3)+Math.abs(i%3-previous%3);if(step<distance){distance=step;best=j;}}
  int plot=route.remove(best);previous=plot;text.append("แปลง ").append(plot+1).append(" · ").append(soilLabel(plot)).append("\n");
 }
 new BlackDialogBuilder(this).setTitle("เส้นทางแนะนำจากแปลงที่เลือก").setMessage(text).setPositiveButton("ปิด",this::playDialogClose).show();
}
void tickWildlifeCamera(){
 if(!night())return;
 long day=powerDay();if(p.getLong("wild_camera_day",Long.MIN_VALUE)==day)return;
 int phase=farmPhase();java.util.Random r=new java.util.Random(day*31649L+817L);
 int seconds=1200+r.nextInt(580);if(phase/1000<seconds)return;
 String[] animals={"นกฮูก","ชะมด","กระรอกบิน"};String name=animals[r.nextInt(animals.length)];if(!p.getBoolean("hive_fenced",false)&&(!p.getBoolean("hive_quiet",false)||Math.floorMod(day,3L)==0)){p.edit().putBoolean("hive_disturbed",true).apply();recordFarmEvent("สัตว์ป่าเข้ารบกวนรังผึ้ง · ย้ายรังหรือสร้างรั้ว");}int plot=r.nextInt(owned);boolean fenced=p.getBoolean("wild_fence",false);String hit=name+" · ขอบแปลง "+(plot+1)+(fenced?" · รั้วกั้นไว้":"");if(!fenced&&plots[plot]>1&&!ready(plot)){plots[plot]+=10000;save();notice("สัตว์ป่ารบกวน พืชในแปลง "+(plot+1)+" โตช้าลง");}
 if(!p.getBoolean("wild_camera",false)){p.edit().putLong("wild_camera_day",day).apply();return;}
 String history=p.getString("wild_camera_log","");history=hit+" · คืน "+day+"\n"+history;
 p.edit().putLong("wild_camera_day",day).putString("wild_camera_log",history.substring(0,Math.min(500,history.length()))).apply();notice("กล้องตรวจพบ: "+hit);
}
void wildlifeCamera(){
 boolean enabled=p.getBoolean("wild_camera",false);
 new BlackDialogBuilder(this).setTitle("กล้องเฝ้าสัตว์ป่าในเกม").setMessage("สถานะ: "+(enabled?"เปิดเฝ้ากลางคืน":"ปิด")+"\nบันทึกการตรวจจับจำลอง ไม่ใช่ภาพสด\n"+p.getString("wild_camera_log","ยังไม่พบสัตว์")).setPositiveButton(enabled?"ปิดกล้อง":"เปิดกล้อง",(d,w)->{fx("phone-tap.wav");p.edit().putBoolean("wild_camera",!enabled).apply();wildlifeCamera();}).setNegativeButton("กลับ",this::playDialogClose).show();
}
void localDevicePanel(){fx("phone-tap.wav");
 String[] labels={"สลับรดน้ำอัตโนมัติ","สลับหุ่นยนต์เก็บเกี่ยว","สลับกำจัดแมลงอัตโนมัติ","รดน้ำตอนนี้"};
 new BlackDialogBuilder(this).setTitle("ควบคุมในเครื่อง · ไม่เชื่อมเซิร์ฟเวอร์").setItems(labels,(d,i)->{playFarmFeedbackCue();
 if(i==3){waterAll();return;}
 String key=new String[]{"sensor_watering","harvest_robot","auto_pest_power"}[i];boolean enabled=!p.getBoolean(key,false);p.edit().putBoolean(key,enabled).apply();notice(labels[i]+": "+(enabled?"เปิด":"ปิด"));
 }).setNegativeButton("ปิด",this::playDialogClose).show();
}
int rawWaterQuality(){return 40+new java.util.Random(powerDay()*93257L+357L).nextInt(61);}
boolean filterWater(){return p.getBoolean("farm_water_filter",false);}
int irrigationQuality(){return filterWater()?Math.min(100,rawWaterQuality()+35):rawWaterQuality();}
void waterQualityPanel(){
 boolean enabled=filterWater();int value=irrigationQuality();
 new BlackDialogBuilder(this).setTitle("ตรวจคุณภาพน้ำในเกม").setMessage("น้ำต้นทาง "+rawWaterQuality()+"/100\nน้ำสำหรับรดแปลง "+value+"/100\nเครื่องกรอง "+(enabled?"เปิด":"ปิด")+"\nน้ำต่ำกว่า 60 ทำให้พืชโตช้าลง").setPositiveButton(enabled?"ปิดเครื่องกรอง":"เปิดเครื่องกรอง",(d,w)->{fx("phone-tap.wav");p.edit().putBoolean("farm_water_filter",!enabled).apply();waterQualityPanel();}).setNegativeButton("ปิด",this::playDialogClose).show();
}
static final String[] TECH2_KEYS={"weed_robot","precision_fertilizer","pest_sensor","timed_feeder","animal_water"};
static final String[] TECH2_NAMES={"หุ่นยนต์ถอนวัชพืช","ฉีดปุ๋ยเฉพาะแปลง","เซนเซอร์แจ้งแมลง","ให้อาหารสัตว์ตามเวลา","เติมน้ำสัตว์อัตโนมัติ"};
void techTwo(){
 String[] names=new String[TECH2_NAMES.length+2];for(int i=0;i<TECH2_NAMES.length;i++)names[i]=TECH2_NAMES[i]+" · "+(techTwoOn(i)?"เปิด":"ปิด");names[names.length-2]="ประวัติรักษาและวัคซีนสัตว์";names[names.length-1]="อุปกรณ์เพิ่มเติม";
 new BlackDialogBuilder(this).setTitle("เทคโนโลยีชุดที่ 2").setItems(names,(d,i)->{playFarmFeedbackCue();if(i==TECH2_KEYS.length){animalScan();return;}if(i>TECH2_KEYS.length){extraTech();return;}if(i==3){feedSchedulePanel();return;}p.edit().putBoolean(TECH2_KEYS[i],!techTwoOn(i)).apply();techTwo();}).setNegativeButton("ปิด",this::playDialogClose).show();
}
boolean techTwoOn(int i){return p.getBoolean(TECH2_KEYS[i],false);}
long nextTechTwo;int pestSeen;
boolean techFeeding;
void tickTechTwo(){
 long clock=android.os.SystemClock.elapsedRealtime();if(clock<nextTechTwo)return;nextTechTwo=clock+1000;collectPondRain();tickSeedDelivery();tickProblemTwo();tickFarmDamage();
 int risk=farmHazard(),prior=p.getInt("last_farm_hazard",0);if(risk!=prior){p.edit().putInt("last_farm_hazard",risk).apply();notice(risk==2?"ไฟแดง: เสี่ยงน้ำท่วม":risk==1?"ไฟส้ม: เสี่ยงไฟไหม้":"ไฟเขียว: ความเสี่ยงกลับสู่ปกติ");}
 if(p.getBoolean("auto_pack",false))packGoods(true,true);
 int active=0;for(int i=0;i<owned;i++)if((threats[i]&2)!=0)active|=1<<i;
 int newPests=active&~pestSeen;pestSeen=techTwoOn(2)?active:0;
 if(techTwoOn(2)&&newPests!=0){StringBuilder alert=new StringBuilder("เซนเซอร์พบแมลงในแปลง");for(int i=0;i<owned;i++)if((newPests&(1<<i))!=0)alert.append(" ").append(i+1);notice(alert.toString());}
 int selected=pos;
 try{
  if(techTwoOn(0))for(int i=0;i<owned;i++)if((threats[i]&1)!=0){pos=i;removeThreat(1);break;}
  if(techTwoOn(1)&&fertilizer>0){int target=-1;long slowest=0;for(int i=0;i<owned;i++)if(plots[i]>1&&!ready(i)&&!fertilized[i]&&plots[i]>slowest){target=i;slowest=plots[i];}if(target>=0){pos=target;fertilize();}}
 }finally{pos=selected;}
 long now=System.currentTimeMillis();boolean toppedUp=false;for(int i=0;i<petOwned.length;i++)if(petOwned[i]){
  String meal="pet_meal_"+i,water="pet_water_"+i;
  if(techTwoOn(3)&&produceAt[i]==0&&money>=FEED[i]&&farmMinute()>=p.getInt("feed_minute",360)&&p.getLong("feed_day_"+i,Long.MIN_VALUE)!=powerDay()){techFeeding=true;try{feedAnimal(i);if(produceAt[i]>0)p.edit().putLong("feed_day_"+i,powerDay()).apply();}finally{techFeeding=false;}}
  if(techTwoOn(4)&&now-p.getLong(water,0)>=PET_HOUR){p.edit().putLong(water,now).apply();toppedUp=true;}
 }
 if(toppedUp)fx("water.mp3");
}
int farmMinute(){int phase=farmPhase(),slot=phase/300000;return (FARM_TIMES[slot]+(phase%300000)*(FARM_TIMES[slot+1]-FARM_TIMES[slot])/300000)%1440;}
String feedSchedulePrices(){StringBuilder prices=new StringBuilder("\nหักค่าอาหารเมื่อให้อาหารสำเร็จ:");for(int i=0;i<petOwned.length;i++)if(petOwned[i])prices.append("\n").append(PET[i]).append(" · ").append(FEED[i]).append(" บาทในเกม/ครั้ง");return prices.toString();}
void feedSchedulePanel(){fx("phone-tap.wav");
 boolean on=techTwoOn(3);int time=p.getInt("feed_minute",360);
 new BlackDialogBuilder(this).setTitle("ให้อาหารตามเวลาในเกม").setMessage(String.format(java.util.Locale.ROOT,"%02d:%02d · %s",time/60,time%60,on?"เปิด":"ปิด")+feedSchedulePrices()).setPositiveButton("ตั้งเวลา",(d,w)->{fx("phone-tap.wav");android.app.TimePickerDialog picker=new android.app.TimePickerDialog(this,(v,hour,minute)->{p.edit().putInt("feed_minute",hour*60+minute).putBoolean(TECH2_KEYS[3],true).apply();feedSchedulePanel();},time/60,time%60,true);picker.setOnCancelListener(dialog->playFarmFeedbackCue());picker.show();}).setNeutralButton(on?"ปิดระบบ":"เปิดระบบ",(d,w)->{p.edit().putBoolean(TECH2_KEYS[3],!on).apply();feedSchedulePanel();}).setNegativeButton("ปิด",this::playDialogClose).show();
}
void extraTech(){
 String[] names={"ถังน้ำและแจ้งเตือน","โดรนพ่นปุ๋ยและกำจัดแมลง","ประตูคอกตั้งเวลา","ไฟเตือนไฟไหม้และน้ำท่วม","เครื่องชั่งผลผลิตและสัตว์","วิเคราะห์แร่ธาตุในดิน","บรรจุสินค้า","แท็กติดตามสัตว์","แสงเทียมในโรงเรือน","เครื่องลดกลิ่นคอก","เตรียมสำรองข้อมูลคลาวด์","จัดกลุ่มสัตว์ตามขนาด","ประวัติแจ้งเตือนฟาร์ม","รีไซเคิลเศษพืช"};
 new BlackDialogBuilder(this).setTitle("อุปกรณ์ชุดที่ 2").setItems(names,(d,i)->{playFarmFeedbackCue();
 switch(i){case 0:tankPanel();break;case 1:sprayDrone();break;case 2:gatePanel();break;case 3:hazardPanel();break;case 4:scalePanel();break;case 5:soilMinerals();break;case 6:packPanel();break;case 7:animalTags(false);break;case 8:greenhouseControls();break;case 9:odorPanel();break;case 10:stageCloud();break;case 11:animalTags(true);break;case 12:androidAlertPanel();break;case 13:recyclePanel();break;}
 }).setNegativeButton("ปิด",this::playDialogClose).show();
}
static final String FARM_ALERT_CHANNEL="farm_events";
android.app.NotificationManager farmAlertManager(){
 android.app.NotificationManager manager=getSystemService(android.app.NotificationManager.class);
 if(manager==null)return null;
 android.app.NotificationChannel channel=new android.app.NotificationChannel(FARM_ALERT_CHANNEL,"เหตุการณ์ฟาร์ม",android.app.NotificationManager.IMPORTANCE_DEFAULT);
 channel.setDescription("การแจ้งเตือนเหตุการณ์จากเกมฟาร์มในเครื่อง");channel.setSound(null,null);manager.createNotificationChannel(channel);return manager;
}
void androidAlertPanel(){fx("phone-tap.wav");
 farmAlertManager();boolean on=p.getBoolean("farm_android_alerts",false);
 new BlackDialogBuilder(this).setTitle("แจ้งเตือน Android").setMessage((on?"เปิด":"ปิด")+" · แจ้งเหตุการณ์ขณะเกมตรวจพบ\n"+p.getString("farm_notice_log","ยังไม่มีรายการ")).setPositiveButton(on?"ปิดแจ้งเตือน":"เปิดแจ้งเตือน",(d,w)->{
 playFarmFeedbackCue();p.edit().putBoolean("farm_android_alerts",!on).apply();if(on)return;
 if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},411);return;}
 postFarmAlert("เปิดแจ้งเตือนฟาร์มแล้ว");
 }).setNeutralButton("ตั้งค่า Android",(d,w)->{fx("phone-tap.wav");startActivity(new android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()));}).setNegativeButton("ปิด",this::playDialogClose).show();
}
@Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){super.onRequestPermissionsResult(code,permissions,results);if(code==411&&results.length>0){fx("phone-tap.wav");if(results[0]==android.content.pm.PackageManager.PERMISSION_GRANTED)postFarmAlert("เปิดแจ้งเตือนฟาร์มแล้ว");}}
void postFarmAlert(String text){
 if(!p.getBoolean("farm_android_alerts",false))return;
 if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return;
 android.app.NotificationManager manager=farmAlertManager();if(manager==null||!manager.areNotificationsEnabled())return;
 android.content.Intent intent=new android.content.Intent(this,MainActivity.class).addFlags(android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP|android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP);
 android.app.PendingIntent tap=android.app.PendingIntent.getActivity(this,0,intent,android.app.PendingIntent.FLAG_IMMUTABLE|android.app.PendingIntent.FLAG_UPDATE_CURRENT);
 android.app.Notification message=new android.app.Notification.Builder(this,FARM_ALERT_CHANNEL).setSmallIcon(android.R.drawable.stat_notify_more).setContentTitle("เหตุการณ์ฟาร์ม").setContentText(text).setStyle(new android.app.Notification.BigTextStyle().bigText(text)).setContentIntent(tap).setAutoCancel(true).build();
 try{manager.notify(410+(text.hashCode()&15),message);}catch(SecurityException ignored){}
}
void techMessage(String title,String text){playFarmFeedbackCue();new BlackDialogBuilder(this).setTitle(title).setMessage(text).setPositiveButton("ปิด",this::playDialogClose).show();}
int tank(){return p.getInt("irrigation_tank",100);}
void tankPanel(){fx("phone-tap.wav");int level=tank();new BlackDialogBuilder(this).setTitle("ถังน้ำในเกม").setMessage("ระดับน้ำ "+level+"/100"+(level<=20?" · น้ำต่ำ":"")).setPositiveButton("เติมถัง",(d,w)->{p.edit().putInt("irrigation_tank",100).apply();notice("เติมถังน้ำแล้ว");}).setNegativeButton("ปิด",this::playDialogClose).show();}
void sprayDrone(){
 new BlackDialogBuilder(this).setTitle("โดรนดูแลทุกแปลงที่เป็นเจ้าของ").setItems(new String[]{"พ่นปุ๋ย (ใช้ปุ๋ยแปลงละ 1)","กำจัดแมลงที่ตรวจพบ"},(d,a)->{playFarmFeedbackCue();int selected=pos,count=0;try{for(int i=0;i<owned;i++){pos=i;if(a==0&&plots[i]!=0&&!ready(i)&&!fertilized[i]&&fertilizer>0){fertilize();count++;}else if(a==1&&(threats[i]&2)!=0){removeThreat(2);count++;}}}finally{pos=selected;}notice("โดรนดูแลแล้ว "+count+" แปลง");}).setNegativeButton("ปิด",this::playDialogClose).show();
}
boolean gateOpen(){int opens=p.getInt("gate_opens",6),closes=p.getInt("gate_closes",18),now=farmHour();return opens!=closes&&(opens<closes?now>=opens&&now<closes:now>=opens||now<closes);}
void gatePanel(){fx("phone-tap.wav");new BlackDialogBuilder(this).setTitle("ประตูคอกตั้งเวลา").setItems(new String[]{(gateOpen()?"เปิด":"ปิด")+" · ตั้งช่วง 06:00–18:00","ตั้งช่วง 08:00–16:00","ตั้งช่วง 18:00–06:00"},(d,i)->{playFarmFeedbackCue();p.edit().putInt("gate_opens",new int[]{6,8,18}[i]).putInt("gate_closes",new int[]{18,16,6}[i]).apply();notice("ตั้งเวลาประตูคอกแล้ว");}).setNegativeButton("ปิด",this::playDialogClose).show();}
int farmHazard(){java.util.Random r=new java.util.Random(powerDay()*48271L+614L);int clouds=r.nextInt(101),wind=r.nextInt(31);return clouds>=94?2:clouds<12&&wind>20?1:0;}
void hazardPanel(){int risk=farmHazard();techMessage("ไฟเตือนภัยจำลอง",risk==2?"🔴 น้ำท่วม":risk==1?"🟠 ไฟไหม้":"🟢 ปกติ");}
int animalWeight(int i){long meals=p.getLong("animal_meals_"+i,0L);int base=new int[]{1800,410000,85000,520000}[i],maxGain=new int[]{1200,110000,45000,140000}[i],gain=new int[]{30,1800,650,2200}[i];return base+(int)Math.min(maxGain,Math.min(meals,1000)*gain);}
long harvestMass(int i,boolean enriched){int kind=growing[i];return 100L+Math.min(500,seconds(kind))*3L+(mineral(i,0)+mineral(i,1)+mineral(i,2))/3+(enriched?50:0);}
String lotKey(int i,boolean packed){return (packed?"box_lots_":"crop_lots_")+i;}
org.json.JSONArray cropLots(int i,boolean packed){
 String saved=p.getString(lotKey(i,packed),null);try{if(saved!=null)return new org.json.JSONArray(saved);}catch(org.json.JSONException ignored){}
 org.json.JSONArray a=new org.json.JSONArray();long n=packed?5L*p.getInt("packed_"+i,0):goods[i];if(n>0)a.put(new org.json.JSONArray().put(0L).put(0L).put(n));return a;
}
void appendHarvestLot(int i,long grams){org.json.JSONArray a=cropLots(i,false);a.put(new org.json.JSONArray().put(System.currentTimeMillis()).put(grams).put(1));p.edit().putString(lotKey(i,false),a.toString()).apply();}
void moveLots(int i,long count,boolean fromBox,android.content.SharedPreferences.Editor transfer){
 org.json.JSONArray source=cropLots(i,fromBox),remaining=new org.json.JSONArray(),target=transfer==null?null:cropLots(i,!fromBox);
 for(int j=0;j<source.length();j++){org.json.JSONArray row=source.optJSONArray(j);if(row==null)continue;long qty=row.optLong(2),take=Math.min(count,qty);count-=take;
 if(take>0&&target!=null)target.put(new org.json.JSONArray().put(row.optLong(0)).put(row.optLong(1)).put(take));
 if(qty>take)remaining.put(new org.json.JSONArray().put(row.optLong(0)).put(row.optLong(1)).put(qty-take));}
 android.content.SharedPreferences.Editor edit=transfer==null?p.edit():transfer;edit.putString(lotKey(i,fromBox),remaining.toString());if(target!=null)edit.putString(lotKey(i,!fromBox),target.toString());else edit.apply();
}
void scalePanel(){fx("phone-tap.wav");
 StringBuilder text=new StringBuilder("น้ำหนักแยกล็อต · เก่าที่ไม่เคยชั่งจะแสดงว่าไม่ทราบ\n");
 for(int i=0;i<goods.length;i++)if(goods[i]>0||p.getInt("packed_"+i,0)>0){text.append(plants[i]).append("\n");for(int s=0;s<2;s++){org.json.JSONArray lots=cropLots(i,s==1);for(int j=0;j<lots.length();j++){org.json.JSONArray lot=lots.optJSONArray(j);if(lot==null)continue;long at=lot.optLong(0),qty=lot.optLong(2),grams=lot.optLong(1);text.append(s==1?"กล่อง · ":"ชิ้น · ").append(qty).append(" ชิ้น · ");if(at==0)text.append("น้ำหนักไม่ทราบ (สต็อกเดิม)");else text.append(grams*qty).append(" กรัม · ").append(new java.text.SimpleDateFormat("dd/MM HH:mm:ss",java.util.Locale.ROOT).format(new java.util.Date(at)));text.append("\n");}}}
 for(int i=0;i<petOwned.length;i++)if(petOwned[i])text.append(PET[i]).append(": ").append(animalWeight(i)).append(" กรัม\n");techMessage("เครื่องชั่ง",text.toString());
}
int mineral(int i,int k){return p.getInt("plot_mineral_"+i+"_"+k,60);}
void adjustMinerals(int i,int n,int ph,int k){int[] delta={n,ph,k};android.content.SharedPreferences.Editor e=p.edit();for(int j=0;j<3;j++)e.putInt("plot_mineral_"+i+"_"+j,Math.max(0,Math.min(100,mineral(i,j)+delta[j])));e.apply();}
void soilMinerals(){int i=pos;techMessage("แร่ธาตุในเกม แปลง "+(i+1),"ไนโตรเจน "+mineral(i,0)+"/100\nฟอสฟอรัส "+mineral(i,1)+"/100\nโพแทสเซียม "+mineral(i,2)+"/100\nเปลี่ยนตามการปลูก ใส่ปุ๋ย และเก็บเกี่ยว");}
void packPanel(){fx("phone-tap.wav");
 StringBuilder text=new StringBuilder("กล่องละ 5 ชิ้น\n");for(int i=0;i<goods.length;i++){int boxes=p.getInt("packed_"+i,0);if(goods[i]>0||boxes>0)text.append(plants[i]).append(": ").append(boxes).append(" กล่อง · เหลือแบบชิ้น ").append(goods[i]).append("\n");}
 new BlackDialogBuilder(this).setTitle("คลังกล่องผลผลิต").setMessage(text).setPositiveButton("บรรจุทั้งหมด",(d,w)->packGoods(true)).setNeutralButton("แกะทุกกล่อง",(d,w)->packGoods(false)).setNegativeButton(p.getBoolean("auto_pack",false)?"ปิดบรรจุอัตโนมัติ":"เปิดบรรจุอัตโนมัติ",(d,w)->{p.edit().putBoolean("auto_pack",!p.getBoolean("auto_pack",false)).apply();packPanel();}).show();
}
void packGoods(boolean pack){packGoods(pack,false);}
void packGoods(boolean pack,boolean automatic){
 android.content.SharedPreferences.Editor e=p.edit();int changed=0;
 for(int i=0;i<goods.length;i++){int boxes=p.getInt("packed_"+i,0),n=pack?Math.min(goods[i]/5,Integer.MAX_VALUE-boxes):Math.min(boxes,Math.min((Integer.MAX_VALUE-goods[i])/5,(Integer.MAX_VALUE-crop)/5));if(n<=0)continue;moveLots(i,5L*n,!pack,e);goods[i]+=pack?-5*n:5*n;crop+=pack?-5*n:5*n;e.putInt("packed_"+i,boxes+(pack?n:-n));changed++;}
 if(automatic&&changed==0)return;
 saveKinds(e);e.putInt("crop",crop).apply();draw();notice(changed==0?"ไม่มีรายการที่ทำได้":pack?"บรรจุสินค้าเข้าคลังแล้ว":"คืนสินค้าแบบชิ้นเข้าคลังแล้ว");if(!automatic){if(!pack)p.edit().putBoolean("auto_pack",false).apply();packPanel();}
}
String petLocation(int i){if(isolatedPet(i))return "คอกแยกพักฟื้น";if(p.getBoolean("pet_high_ground_"+i,false))return "จุดพักบนที่สูง";int zone=p.getInt("pet_zone_"+i,0);return zone==1?"คอกสัตว์ขนาดเล็ก":zone==2?"คอกสัตว์ขนาดใหญ่":PEN[i];}
void animalTags(boolean sort){
 StringBuilder text=new StringBuilder();for(int i=0;i<petOwned.length;i++)if(petOwned[i])text.append("TAG-").append(i+1).append(" · ").append(PET[i]).append(" · ").append(petInTransit(i)?"กำลังเดินไป ":"").append(petLocation(i)).append("\n").append(p.getString("pet_route_"+i,"")).append("\n");
 android.app.AlertDialog.Builder panel=new BlackDialogBuilder(this).setTitle(sort?"จัดสัตว์เข้าคอกตามขนาด":"แท็กติดตามการย้ายคอก").setMessage(text.length()==0?"ยังไม่มีสัตว์":text.toString()).setNegativeButton("ปิด",this::playDialogClose);
 if(sort)panel.setPositiveButton("ย้ายเข้าคอกตามขนาด",(d,w)->moveHerd(true)).setNeutralButton("กลับคอกเดิม",(d,w)->moveHerd(false));panel.show();
}
boolean petInTransit(int i){long age=System.currentTimeMillis()-p.getLong("pet_move_start_"+i,0);return age>=0&&age<6000;}
float penHomeX(int i,float w,float h){return .5f+(i%2==0?-1:1)*Math.min(w,h)*.32f/w;}
float penHomeY(int i,float w,float h){return .5f+(i<2?-1:1)*Math.min(w,h)*.32f/h;}
float petMapX(int zone){return zone==1?.5f:zone==2?.83f:.17f;}
void showPenSpacing(){
 techMessage("ผังจัดวางคอก · มาตราส่วนในเกม","เล้าไก่ (0,0) ─ 50 ม. ─ คอกวัว (50,0)\n│ 50 ม.                           │ 50 ม.\nคอกหมู (0,50) ─ 50 ม. ─ คอกควาย (50,50)\nระยะวัดจากจุดกึ่งกลางคอก คอกแนวทแยงห่างประมาณ 71 ม. คอกหมูและควายใช้เมนูดูแลสัตว์แยก");
}
class PenMap extends View {
 final android.graphics.Paint pen=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
 PenMap(){super(MainActivity.this);setContentDescription("แผนที่คอก: เล้าไก่แยกจากคอกวัว และคอกหมูกับควาย");}
 @Override protected void onDraw(Canvas c){
  float width=getWidth(),height=getHeight();c.drawColor(0xff000000);pen.setTextAlign(android.graphics.Paint.Align.CENTER);pen.setTextSize(14*getResources().getDisplayMetrics().scaledDensity);
  String[] labels={"คอกเดิม","คอกเล็ก","คอกใหญ่"};pen.setColor(0xfff4f4f4);c.drawText("ที่สูง",width*.88f,height*.075f,pen);
  float spacing=Math.min(width,height)*.64f;
  if(width<=0||height<=0)return;
  for(int i=0;i<PET.length;i++){float x=width*penHomeX(i,width,height),y=height*penHomeY(i,width,height);pen.setColor(i==0?0xfff6e8a8:0xffcbbba1);c.drawRoundRect(x-spacing*.22f,y-spacing*.22f,x+spacing*.22f,y+spacing*.22f,12,12,pen);pen.setColor(0xfff4f4f4);c.drawText(PEN[i],x,y-spacing*.24f,pen);}
  pen.setColor(0xfff4f4f4);c.drawText("ระยะระหว่างคอกติดกัน 50 ม.",width*.5f,height*.08f,pen);
  boolean moving=false;
  for(int i=0;i<petOwned.length;i++)if(petOwned[i]){int to=p.getInt("pet_zone_"+i,0),from=p.getInt("pet_from_zone_"+i,to);long age=System.currentTimeMillis()-p.getLong("pet_move_start_"+i,0);float t=Math.max(0f,Math.min(1f,age/6000f));moving|=t<1f;double roam=(System.currentTimeMillis()%12000L)/12000.0*2*Math.PI+i;long highAge=System.currentTimeMillis()-p.getLong("pet_high_move_"+i,0L);float highProgress=Math.max(0f,Math.min(1f,highAge/6000f));boolean high=p.getBoolean("pet_high_ground_"+i,false),wasHigh=p.getBoolean("pet_high_from_"+i,high);float climb=(wasHigh?1f:0f)+((high?1f:0f)-(wasHigh?1f:0f))*highProgress;moving|=highProgress<1f;float x=width*(petMapX(from)+(petMapX(to)-petMapX(from))*t+(t==1f?.055f*(float)Math.sin(roam):0)),y=height*(.39f+i*.25f+(t==1f?.065f*(float)Math.cos(roam):0)-climb*.24f);if(from==0||to==0){float startX=from==0?penHomeX(i,width,height):petMapX(from),endX=to==0?penHomeX(i,width,height):petMapX(to);float startY=from==0?penHomeY(i,width,height):.55f,endY=to==0?penHomeY(i,width,height):.55f;x=width*(startX+(endX-startX)*t);y=height*(startY+(endY-startY)*t-climb*.24f);}else y=height*(.55f-climb*.24f);x=x*(1-climb)+width*.88f*climb;pen.setColor(0xff275a40);c.drawCircle(x,y,height*.072f,pen);pen.setColor(android.graphics.Color.WHITE);c.drawText(Integer.toString(i+1),x,y+pen.getTextSize()*.32f,pen);pen.setColor(0xff233b22);c.drawText(PET[i],x,y+height*.13f,pen);}
  postInvalidateDelayed(moving?33:80);
 }
}
void moveHerd(boolean group){
 if(!gateOpen()){notice("ประตูปิด ย้ายสัตว์ไม่ได้");return;}
 boolean moved=false;
 for(int i=0;i<petOwned.length;i++)if(petOwned[i]){
 if(i==0)continue; // Chickens stay separate; high-ground evacuation still applies.
 int zone=group?(animalWeight(i)<10000?1:2):0;if(zone==p.getInt("pet_zone_"+i,0)||petInTransit(i))continue;
 String from=petLocation(i);p.edit().putInt("pet_from_zone_"+i,p.getInt("pet_zone_"+i,0)).putLong("pet_move_start_"+i,System.currentTimeMillis()).putInt("pet_zone_"+i,zone).apply();String line=String.format(java.util.Locale.ROOT,"%02d:00 %s → %s\n",farmHour(),from,petLocation(i));String log=line+p.getString("pet_route_"+i,"");p.edit().putString("pet_route_"+i,log.substring(0,Math.min(240,log.length()))).apply();
 moved=true;
 }
 if(moved){page(AREA_PAGES[1]);notice("สัตว์กำลังเดินย้ายคอก ดูตำแหน่งได้บนแผนที่คอก");}
}
void odorCareTwo(){playFarmFeedbackCue();new BlackDialogBuilder(this).setTitle("ลดกลิ่นคอก · "+penOdor()+"/100").setPositiveButton("ทำความสะอาด",(d,w)->cleanPens()).setNeutralButton("เติมจุลินทรีย์ในเกม",(d,w)->{p.edit().putLong("odor_microbes_until",System.currentTimeMillis()+3600000L).apply();notice("ลดกลิ่นด้วยจุลินทรีย์เป็นเวลา 1 ชั่วโมง");}).setNegativeButton("ปิด",this::playDialogClose).show();}
void fruitCareTwo(){int i=pos;if(plots[i]<=0||growing[i]<0||growing[i]>=plants.length||!fruitTree(growing[i])){notice("เลือกแปลงไม้ผลก่อน");return;}techMessage("ตรวจผลไม้ก่อนร่วง","ตรวจน้ำในเมนูความชื้น · ปุ๋ย "+(fertilized[i]?"ใส่แล้ว":"ยังไม่ได้ใส่")+" · แมลง "+((threats[i]&2)!=0?"พบ":"ไม่พบ")+" · ใช้เมนูรดน้ำ ใส่ปุ๋ย และกำจัดแมลงเดิม");}
void solarCareTwo(){playFarmFeedbackCue();new BlackDialogBuilder(this).setTitle("บำรุงแผงโซลาร์").setMessage("คราบลดกำลังผลิต "+solarDirt()+"%").setPositiveButton("เช็ดแผง",(d,w)->{p.edit().putLong("solar_clean_day",powerDay()).apply();notice("เช็ดแผงโซลาร์แล้ว");}).setNegativeButton("ปิด",this::playDialogClose).show();}
int solarDirt(){return (int)Math.min(60,Math.max(0,powerDay()-p.getLong("solar_clean_day",powerDay()-4))*10);}
void recipeCareTwo(){playFarmFeedbackCue();new BlackDialogBuilder(this).setTitle("ควบคุมมาตรฐานแปรรูป").setMessage("ใช้สูตรมาตรฐาน ตั้งอุณหภูมิและเวลาตามชนิดสินค้าในเกม").setPositiveButton("ศึกษาสูตรและเปิดตัวควบคุม",(d,w)->{p.edit().putBoolean("factory_recipe_control",true).apply();notice("ใช้สูตรและตัวควบคุมอัตโนมัติสำหรับล็อตถัดไป");}).setNegativeButton("ปิด",this::playDialogClose).show();}
void publicityTwo(){playFarmFeedbackCue();new BlackDialogBuilder(this).setTitle("เพิ่มชื่อเสียงฟาร์ม").setMessage("กิจกรรมจำลองในเครื่อง เพิ่มราคาที่แผงตลาด 10% ในวันเกมนี้ ไม่เผยแพร่จริง").setPositiveButton("เปิดฟาร์มให้เยี่ยมชม",(d,w)->startPublicityTwo("เปิดฟาร์มให้เยี่ยมชมแล้ว")).setNeutralButton("โฆษณาผลผลิต",(d,w)->startPublicityTwo("โฆษณาผลผลิตในเกมแล้ว")).setNegativeButton("ปิด",this::playDialogClose).show();}
void startPublicityTwo(String message){p.edit().putLong("publicity_day",powerDay()).apply();notice(message);}
int penOdor(){int odor=0;for(int i=0;i<petOwned.length;i++)if(petOwned[i])odor+=produceAt[i]>0?30:10;return Math.max(0,odor-(p.getLong("odor_microbes_until",0)>System.currentTimeMillis()?20:0)-(p.getBoolean("pen_deodorizer",false)?25:0)-(System.currentTimeMillis()-p.getLong("pens_clean_at",0L)<3600000L?30:0));}
void odorPanel(){boolean on=p.getBoolean("pen_deodorizer",false);new BlackDialogBuilder(this).setTitle("เครื่องลดกลิ่นคอก").setMessage("กลิ่นจำลอง "+penOdor()+"/100").setPositiveButton(on?"ปิดเครื่อง":"เปิดเครื่อง",(d,w)->{fx("phone-tap.wav");p.edit().putBoolean("pen_deodorizer",!on).apply();odorPanel();}).setNegativeButton("กลับ",this::playDialogClose).show();}
void stageCloud(){
 org.json.JSONObject snapshot=new org.json.JSONObject();
 try{snapshot.put("schema",1).put("savedAt",System.currentTimeMillis());org.json.JSONObject state=new org.json.JSONObject();for(java.util.Map.Entry<String,?> entry:p.getAll().entrySet()){String k=entry.getKey();if(k.matches("money|seeds|crop|player_xp|owned_plots|plot[0-9]|stock_[0-9]+|goods_[0-9]+|growing_[0-9]+|soil_[0-9]+"))state.put(k,entry.getValue());}snapshot.put("state",state);p.edit().putString("cloud_pending_snapshot",snapshot.toString()).apply();techMessage("สำรองข้อมูลในเครื่อง","จัดเก็บสแนปช็อตรอเชื่อมต่อแล้ว ยังไม่ได้อัปโหลด ไม่มีการส่งข้อมูลออกจากเครื่อง");}catch(org.json.JSONException e){notice("เตรียมข้อมูลสำรองไม่สำเร็จ");}
}
void recyclePanel(){fx("phone-tap.wav");int waste=p.getInt("farm_waste",0);new BlackDialogBuilder(this).setTitle("รีไซเคิลเศษพืช").setMessage("เศษพืช "+waste+" หน่วย · 3 หน่วยทำปุ๋ยได้ 1 หน่วย").setPositiveButton("ทำปุ๋ย",(d,w)->{int stock=p.getInt("farm_waste",0);if(stock<3||fertilizer==Integer.MAX_VALUE){notice("เศษพืชไม่พอหรือปุ๋ยเต็ม");return;}fertilizer++;p.edit().putInt("farm_waste",stock-3).apply();save();notice("ผลิตปุ๋ยแล้ว 1 หน่วย");}).setNegativeButton("ปิด",this::playDialogClose).show();}
long lightTickElapsed;
void tickGrowLight(){
 long elapsed=android.os.SystemClock.elapsedRealtime(),previous=lightTickElapsed;lightTickElapsed=elapsed;
 if(previous<=0||greenhouseBroken()||(p.getLong("outage_until",0L)>System.currentTimeMillis()&&!generatorActive()&&battery()==0)||Math.floorMod(farmHour()-6,24)>=p.getInt("greenhouse_light_hours",12))return;
 long delta=Math.min(1500,Math.max(0,elapsed-previous));if(delta==0)return;
 long now=System.currentTimeMillis();android.content.SharedPreferences.Editor e=null;
 for(int i=0;i<owned;i++)if(plots[i]>now){long bonus=Math.min(plots[i]-now,delta/10);plots[i]-=bonus;if(weedAt[i]>now)weedAt[i]=Math.max(now,weedAt[i]-bonus);if(pestAt[i]>now)pestAt[i]=Math.max(now,pestAt[i]-bonus);if(e==null)e=p.edit();e.putLong("plot"+i,plots[i]).putLong("weed_at_"+i,weedAt[i]).putLong("pest_at_"+i,pestAt[i]).putLong("lit_ms_"+i,p.getLong("lit_ms_"+i,0L)+delta);}
 if(e!=null)e.apply();
}
int observedRipe,observedThreats,observedAnimal,observedFactory,observedHunger;
void tickFarmSignals(){
 int ripe=0,threat=0,pet=0,factory=0,hungry=0;
 for(int i=0;i<owned;i++){if(ready(i))ripe|=1<<i;if(threats[i]!=0)threat|=1<<i;}
 for(int i=0;i<petOwned.length;i++)if(petOwned[i]&&productReady(i))pet|=1<<i;
 if((ripe&~observedRipe)!=0)notice("มีแปลงพร้อมเก็บเกี่ยว");if((threat&~observedThreats)!=0)notice("ตรวจพบปัญหาในแปลงปลูก");if((pet&~observedAnimal)!=0)notice("ผลผลิตสัตว์พร้อมเก็บ");
 for(int i=0;i<factoryDue.length;i++)if(factoryReady(i))factory|=1<<i;for(int i=0;i<petOwned.length;i++)if(petOwned[i]&&produceAt[i]==0)hungry|=1<<i;
 for(int i=0;i<factoryDue.length;i++)if(((factory&~observedFactory)&(1<<i))!=0)recordFarmEvent(MADE[i]+"พร้อมเก็บ");for(int i=0;i<petOwned.length;i++)if(((hungry&~observedHunger)&(1<<i))!=0)recordFarmEvent(PET[i]+"หิว");
 observedRipe=ripe;observedThreats=threat;observedAnimal=pet;observedFactory=factory;observedHunger=hungry;
}
void farmWeather(){
 long day=Math.floorDiv(System.currentTimeMillis()-p.getLong("ambience_epoch",0),1800000L);
 StringBuilder text=new StringBuilder("ค่าจำลองในเกม ไม่ใช่พยากรณ์จริง\n");
 for(int i=0;i<3;i++){
  java.util.Random weather=new java.util.Random((day+i)*48271L+614L);
  int cloud=weather.nextInt(101),wind=weather.nextInt(31);
  String sky=cloud>=75?"ฝน":cloud>=40?"เมฆมาก":"แดดจัด";
  text.append(i==0?"วันนี้":"อีก "+i+" วัน").append(": ").append(sky).append(" · ลม ").append(wind).append(" กม./ชม.");
  if(i==0)text.append("\nแผงโซลาร์ ").append(night()?0:100-cloud).append("% · กังหันลม ").append(wind<4?0:Math.min(100,wind*4)).append("% ของกำลังจำลอง");
  text.append("\n");
 }
 new BlackDialogBuilder(this).setTitle("สภาพอากาศและกำลังผลิต").setMessage(text).setPositiveButton("ปิด",this::playDialogClose).show();
}
void smartInventory(){
 StringBuilder text=new StringBuilder("เตือนเมื่อเมล็ดเหลือไม่เกิน 2 เมล็ด\n");
 for(int i=0;i<plants.length;i++)if(stock[i]>0||goods[i]>0)text.append(plants[i]).append(": เมล็ด ").append(stock[i]).append(" · ผลผลิต ").append(goods[i]).append(stock[i]<=2?" · เมล็ดเหลือน้อย":"").append("\n");
 if(text.indexOf(":")<0)text.append("ไม่มีเมล็ดหรือผลผลิตในคลัง");
 new BlackDialogBuilder(this).setTitle("คลังสินค้าอัจฉริยะ").setMessage(text).setPositiveButton("ปิด",this::playDialogClose).show();
}
void surveyDrone(){
 StringBuilder report=new StringBuilder();
 for(int i=0;i<owned;i++){
  if(i>0)report.append("\n");
  report.append(plotLabel(i));
  if((threats[i]&1)!=0)report.append(" · พบวัชพืช");
  if((threats[i]&2)!=0)report.append(" · พบแมลง");
 }
 new BlackDialogBuilder(this).setTitle("ผลสำรวจจากโดรน").setMessage(report.toString()).setPositiveButton("ปิด",this::playDialogClose).show();
}
boolean harvestRobot(){return p.getBoolean("harvest_robot",false);}
boolean harvestRobotBlockedNotified;
void tickHarvestRobot(){
 if(!harvestRobot()){harvestRobotBlockedNotified=false;return;}
 boolean canHarvest=false;
 for(int i=0;i<owned;i++)if(ready(i)){
  if(threats[i]!=0){if(!harvestRobotBlockedNotified){harvestRobotBlockedNotified=true;notice("หุ่นยนต์พักการเก็บเกี่ยว · แก้ปัญหาในแปลงก่อน");}return;}
  if(goods[growing[i]]<Integer.MAX_VALUE&&crop<Integer.MAX_VALUE)canHarvest=true;
 }
 harvestRobotBlockedNotified=false;
 if(canHarvest)harvestAll();
}
void tickMoisture(){if(sensorWatering()&&dryPlots()>0&&tank()>=(p.getBoolean("water_saver",false)?7:10))waterAll();}
void showMoisture(){
 if(moistureStatus==null)return;
 int dry=dryPlots();String status="เซ็นเซอร์ดินจำลอง: "+(dry==0?"ไม่มีแปลงที่ต้องรดน้ำ":"พบพืชต้องการน้ำ "+dry+" แปลง")+" · รดน้ำตามเซ็นเซอร์ "+(sensorWatering()?"เปิด":"ปิด");
 if(!status.contentEquals(moistureStatus.getText()))moistureStatus.setText(status);
}
void waterAll(){int count=0;long now=System.currentTimeMillis();int quality=irrigationQuality(),available=tank(),waterCost=p.getBoolean("water_saver",false)?7:10;for(int i=0;i<owned;i++){if(plots[i]!=1||available<waterCost)continue;available-=waterCost;long duration=(fertilized[i]?650L:1000L)*seconds(growing[i]);duration=duration*(125-seedScore(i)/4)/100;if(!night()&&p.getLong("shade_until_"+i,0L)<now&&hotSun()){duration=duration*110/100;wetScorch(i);}if(p.getBoolean("trimmed_"+i,false)&&!night())duration=duration*95/100;plots[i]=now+(quality<60?duration*125/100:duration);android.content.SharedPreferences.Editor wet=p.edit().putLong("lit_ms_"+i,0L);if(farmHazard()==2&&!p.getBoolean("raised_plot_"+i,false)){long penalty=duration/4;plots[i]+=penalty;wet.putLong("plot_wet_until_"+i,now+penalty).putLong("plot_wet_penalty_"+i,penalty);}wet.apply();scheduleThreats(i);earn(3);count++;}if(count==0){notice(dryPlots()>0?"น้ำในถังไม่พอ กรุณาเติมถัง":"ไม่มีแปลงที่ต้องรดน้ำ");return;}p.edit().putInt("irrigation_tank",available).apply();save();fx("water.mp3");notice("รดน้ำแล้ว "+count+" แปลง"+(available<=20?" · น้ำในถังต่ำ":""));}
void harvestAll(){
 checkThreats();
 int harvested=0,lost=0,full=0;
 for(int plot=0;plot<owned;plot++){
  if(!ready(plot))continue;
  int kind=growing[plot];
  boolean healthy=threats[plot]==0;
  if(healthy&&(goods[kind]==Integer.MAX_VALUE||crop==Integer.MAX_VALUE)){full++;continue;}
  boolean fertilizedBeforeHarvest=fertilized[plot];
  plots[plot]=0;soil[plot]=1;threats[plot]=0;weedAt[plot]=pestAt[plot]=0;fertilized[plot]=false;p.edit().remove("branch_damage_"+plot).remove("leaf_scorch_"+plot).apply();
  if(healthy){if(p.getLong("pollination_"+plot,0L)>0L&&goods[kind]<Integer.MAX_VALUE-1&&crop<Integer.MAX_VALUE-1){appendHarvestLot(kind,harvestMass(plot,fertilizedBeforeHarvest));goods[kind]++;crop++;}p.edit().remove("pollination_"+plot).apply();recordGrade(kind,fertilizedBeforeHarvest);appendHarvestLot(kind,harvestMass(plot,fertilizedBeforeHarvest));adjustMinerals(plot,-3,-2,-3);goods[kind]++;crop++;harvested++;earn(8);goalEvent(1);}else lost++;
 }
 if(harvested+lost>0){save();fx("harvest.ogg");}
 if(harvested+lost+full==0){notice("ยังไม่มีแปลงพร้อมเก็บเกี่ยว");return;}
 notice("เก็บผลผลิตเข้ากระเป๋า "+harvested+" ชิ้น"+(lost>0?" เสียผลผลิตจากวัชพืชหรือแมลง "+lost+" แปลง":"")+(full>0?" เก็บไม่ได้ "+full+" แปลงเพราะกระเป๋าเต็ม":""));
}
boolean ready(int i){return plots[i]>1&&plots[i]<=System.currentTimeMillis();} void save(){openGoals();android.content.SharedPreferences.Editor e=p.edit().putInt("money",money).putInt("seeds",seeds).putInt("crop",crop).putInt("player_xp",xp).putInt("owned_plots",owned);for(int i=0;i<9;i++)e.putLong("plot"+i,plots[i]);saveAnimals(e);saveFactories(e);saveKinds(e);saveSoil(e);saveCare(e);saveGoals(e);e.apply();draw();}
void draw(){showMoisture();showGoalNews();drawClock();String levelText="เลเวล "+level()+" · ค่าประสบการณ์ "+(xp%25)+" จาก 25 ถึงเลเวลถัดไป · รวม "+xp;if(!levelText.contentEquals(progress.getText())){progress.setText(levelText);progress.setContentDescription(levelText);}String s=(section==0?"เงิน "+money+" บาทในเกม · ":"")+"เมล็ด "+seeds+" · ผลผลิต "+crop+" · ปุ๋ย "+fertilizer+" · ไข่ "+animalGoods[0]+" · นม "+animalGoods[1];String warning="";for(int i=0;i<9;i++)if(threats[i]!=0)warning+=(warning.isEmpty()?"พบปัญหาในฟาร์ม: ":"; ")+"แปลง "+(i+1)+threatLabel(i);warning+=animalNotices(warning.isEmpty());String ready=factoryNotices();if(!ready.isEmpty())warning+=(warning.isEmpty()?"":"; ")+ready;s+=" · ขนมอบ "+processed[0]+" · ผลผลิตแปรรูป "+processed[1]+" · ชีส "+processed[2];if(!warning.contentEquals(incident.getText()))incident.setText(warning);if(!s.contentEquals(stats.getText()))stats.setText(s);if(board==null)return;for(int i=0;i<9;i++){if(spots[i]==null)continue;String a=plotLabel(i);if(!a.contentEquals(spots[i].getContentDescription()))spots[i].setContentDescription(a);spots[i].setSelected(i==pos);}board.invalidate();}
class Board extends View {
float cameraScale=1f,cameraX=.5f,cameraY=.5f;android.animation.ValueAnimator cameraMotion;
void focusPlot(int plot){if(plot<0||plot>=px.length)return;cameraX=px[plot];cameraY=py[plot];zoomTo(1.08f);}
void zoomTo(float goal){if(cameraMotion!=null)cameraMotion.cancel();cameraMotion=android.animation.ValueAnimator.ofFloat(cameraScale,goal);cameraMotion.setDuration(260);cameraMotion.addUpdateListener(a->{cameraScale=(Float)a.getAnimatedValue();invalidate();});cameraMotion.start();}

final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
final float[] px={.38f,.60f,.79f,.20f,.46f,.68f,.20f,.43f,.91f},py={.24f,.35f,.55f,.47f,.66f,.81f,.78f,.91f,.43f};
Board(Context c){super(c);}
void oval(Canvas c,int color,float x,float y,float rx,float ry){ink.setColor(color);c.drawOval(x-rx,y-ry,x+rx,y+ry,ink);}
void scenery(Canvas c,float w,float h){
c.save();c.scale(w/1000f,h/1000f);
ink.setShader(new LinearGradient(0,0,0,1000,new int[]{0xff000000,0xff000000,0xff000000,0xff000000},new float[]{0,.15f,.16f,1},Shader.TileMode.CLAMP));c.drawRect(0,0,1000,1000,ink);ink.setShader(null);
oval(c,0xffffe397,795,48,34,34);for(int x:new int[]{150,480,885}){oval(c,0xfff4fbf2,x,68,75,17);oval(c,0xfff4fbf2,x-20,55,32,23);}
oval(c,0xff80a975,180,148,290,68);oval(c,0xff659976,640,148,370,58);
Path trail=new Path();trail.moveTo(320,170);trail.cubicTo(130,300,470,390,420,540);trail.cubicTo(320,720,750,740,800,1000);ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(40);ink.setColor(0xffc6a66d);c.drawPath(trail,ink);ink.setStrokeWidth(29);ink.setColor(0xffe2c58b);c.drawPath(trail,ink);ink.setStyle(Paint.Style.FILL);
for(int x:new int[]{27,970}){ink.setColor(0xff9a6d49);ink.setStrokeWidth(13);c.drawLine(x,240,x,940,ink);for(int y=242;y<970;y+=85){c.drawRect(x-11,y-21,x+11,y+18,ink);oval(c,0xffedcb92,x,y-21,12,7);}}
oval(c,0xff507e4b,847,839,108,76);oval(c,0xffd9c695,847,831,104,74);oval(c,0xff438f9e,847,831,92,64);oval(c,0xff65bbc0,847,823,77,49);
for(int[] p:new int[][]{{95,266},{903,279},{88,697},{958,596},{894,948}}){int x=p[0],y=p[1];oval(c,0xff578449,x,y+3,37,13);ink.setColor(0xff78543b);c.drawRect(x-7,y-54,x+7,y,ink);oval(c,0xff306c4c,x,y-61,40,40);oval(c,0xff509452,x-10,y-76,29,30);oval(c,0xff7bb05a,x-18,y-86,16,17);}
for(int[] p:new int[][]{{73,382},{884,365},{124,829},{325,895},{522,935},{923,695}}){for(int j=0;j<4;j++){int x=p[0]+j*10,y=p[1]+(j%2)*12;ink.setColor(0xff497743);ink.setStrokeWidth(3);c.drawLine(x,y+16,x,y,ink);oval(c,j%2==0?0xffffdc7f:0xfff2a5a9,x,y,6,7);}}
ink.setColor(0xff79593f);ink.setStrokeWidth(8);c.drawLine(98,590,98,673,ink);c.drawLine(68,610,128,610,ink);ink.setColor(0xffd37959);c.drawRect(82,603,114,636,ink);oval(c,0xffffdb91,98,592,12,14);oval(c,0xffa96f40,98,580,21,6);c.restore();
}
protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();int viewport=c.save();c.scale(cameraScale,cameraScale,w*cameraX,h*cameraY);scenery(c,w,h);if(night())c.drawColor(0x66334070);java.util.Random rng=new java.util.Random(29);

for(int i:new int[]{0,1,3,2,4,5,6,7,8}){rng.setSeed(810L+i*97L);float x=px[i]*w,y=py[i]*h,rx=w*(.114f+(i%3)*.016f),ry=h*(.072f+(i%2)*.018f);if(i>=6){rx=w*.066f;ry=h*.049f;}if(i>=owned){oval(c,0xff5b6948,x,y,rx,ry);ink.setColor(0xfffff4d3);ink.setTextAlign(Paint.Align.CENTER);ink.setTextSize(h*.045f);c.drawText(String.valueOf(i+1),x,y+h*.014f,ink);continue;}Path pth=new Path();
for(int k=0;k<11;k++){double a=k*Math.PI*2/11;float mul=.78f+rng.nextFloat()*.33f;float xx=x+(float)Math.cos(a)*rx*mul,yy=y+(float)Math.sin(a)*ry*mul;if(k==0)pth.moveTo(xx,yy);else pth.lineTo(xx,yy);}pth.close();c.save();c.translate(0,h*.023f);ink.setColor(0xff4d3c27);c.drawPath(pth,ink);c.restore();ink.setColor(plots[i]>1?0xff6b4830:0xff88623e);c.drawPath(pth,ink);
c.save();c.clipPath(pth);for(int j=0;j<24;j++){float xx=x+(rng.nextFloat()*2-1)*rx,yy=y+(rng.nextFloat()*2-1)*ry;ink.setColor(j%4==0?0xffb09c75:0xff745236);c.drawOval(xx,yy,xx+w*.012f,yy+h*.021f,ink);}c.restore();
if(i==pos){ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(Math.max(2,w*.006f));ink.setColor(0xffffdf7a);c.drawPath(pth,ink);ink.setStyle(Paint.Style.FILL);}
if(plots[i]>0){for(int j=0;j<3;j++){float xx=x+(j-1)*rx*.32f,yy=y+ry*(rng.nextFloat()-.5f),top=yy-ry*(.6f+rng.nextFloat()*.75f);ink.setStrokeWidth(w*.009f);ink.setColor(0xff306436);c.drawLine(xx,yy,xx,top,ink);ink.setColor(p.getBoolean("leaf_scorch_"+i,false)?0xffab542c:ready(i)?0xfff6bd41:0xff4f873f);c.drawOval(xx-w*.013f,top-h*.012f,xx+w*.013f,top+h*.033f,ink);}}
ink.setColor(0xfffff4d3);ink.setTextAlign(Paint.Align.CENTER);ink.setTextSize(h*.063f);c.drawText(String.valueOf(i+1),x,y+ry*.64f,ink);
String tag=p.getString("map_plot_tag_"+i,"");boolean favorite=p.getInt("map_favorite_plot",-1)==i;
if(favorite||!tag.isEmpty()){ink.setTextSize(h*.046f);String text=android.text.TextUtils.ellipsize((favorite?"★ ":"")+tag,new android.text.TextPaint(ink),w*.20f,android.text.TextUtils.TruncateAt.END).toString();float half=ink.measureText(text)/2f;float tx=Math.max(half+4,Math.min(w-half-4,x));float ty=y-ry*.56f;ink.setColor(0xff29372c);c.drawRoundRect(tx-half-3,ty-h*.047f,tx+half+3,ty+h*.012f,4,4,ink);ink.setColor(0xfffff4d3);c.drawText(text,tx,ty,ink); }
}c.restoreToCount(viewport);}}
}
