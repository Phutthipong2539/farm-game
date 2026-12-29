package app.rimthan.farm;
import android.app.*;import android.os.*;import android.content.*;import android.view.*;import android.widget.*;import android.graphics.*;import android.text.method.PasswordTransformationMethod;import java.security.SecureRandom;import java.security.MessageDigest;import javax.crypto.SecretKeyFactory;import javax.crypto.spec.PBEKeySpec;import android.util.Base64;
public class MainActivity extends Activity{
 static final int START=20, PRICE=3, SALE=7;static final long GROW=60000; android.content.SharedPreferences p;LinearLayout root; int pos=0;TextView stats;Board board;Button[] spots=new Button[6];Handler h=new Handler(Looper.getMainLooper());long[] plots=new long[6];int money,seeds,crop;String phone="",pin="";final Runnable tick=new Runnable(){public void run(){if(stats!=null)draw();h.postDelayed(this,1000);}};
 android.media.SoundPool audio; final java.util.HashMap<String,Integer> sample=new java.util.HashMap<>();
 void initAudio(){audio=new android.media.SoundPool.Builder().setMaxStreams(4).setAudioAttributes(new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_GAME).build()).build(); audio.setOnLoadCompleteListener((pool,id,status)->{Integer launch=sample.get("launch.ogg");if(status==0&&launch!=null&&id==launch)fx("launch.ogg");}); for(String f:new String[]{"launch.ogg","button.ogg","plant.ogg","water.mp3","harvest.ogg","buy.ogg","sell.ogg"})try(android.content.res.AssetFileDescriptor fd=getAssets().openFd(f)){sample.put(f,audio.load(fd,1));}catch(java.io.IOException ex){android.util.Log.w("FarmAudio","Missing asset: "+f,ex);}}
 void fx(String f){Integer id=sample.get(f);if(id!=null&&volume>0)audio.play(id,volume,volume,1,0,1f);}
 public void onCreate(Bundle b){super.onCreate(b);initAudio();p=getSharedPreferences("farm",0);if(p.contains("key")&&p.getBoolean("signed_in",false))farm();else login();h.post(tick);} protected void onDestroy(){h.removeCallbacks(tick);if(audio!=null)audio.release();super.onDestroy();}
 void screen(){ScrollView sc=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(20,20,20,20);sc.addView(root);setContentView(sc);} TextView label(String s){TextView v=new TextView(this);v.setTextSize(19);v.setText(s);root.addView(v);return v;} Button add(LinearLayout to,String s,Runnable r){Button b=new Button(this);b.setText(s);b.setContentDescription(s);b.setMinHeight((int)(48*getResources().getDisplayMetrics().density));b.setSoundEffectsEnabled(false);b.setOnClickListener(v->{fx("button.ogg");r.run();});if(to.getOrientation()==0)to.addView(b,new LinearLayout.LayoutParams(0,-2,1));else to.addView(b);return b;} LinearLayout row(){LinearLayout l=new LinearLayout(this);root.addView(l);return l;}
 String hash(String code,byte[] salt)throws Exception{PBEKeySpec spec=new PBEKeySpec(code.toCharArray(),salt,210000,256);try{return Base64.encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(),2);}finally{spec.clearPassword();}}
 LinearLayout loginKeyboard; boolean pinStage, registering; Button inputTarget; TextView loginError;
 void login(){phone="";pin="";showLoginStep(false);}
 void signOut(){p.edit().remove("signed_in").commit();login();}
 void showLoginStep(boolean pass){
 inFarm=false;stats=null;pinStage=pass;registering=!p.contains("key");
 LinearLayout frame=new LinearLayout(this);frame.setOrientation(LinearLayout.VERTICAL);
 ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(20,20,20,20);scroll.addView(root);frame.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
 TextView title=label("KK Farm Thailand");if(Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
 TextView step=label(pass?(registering?"ตั้งรหัสผ่าน 6 หลัก":"ใส่รหัสผ่าน 6 หลัก"):(registering?"สมัครด้วยเบอร์โทร 10 หลัก":"เข้าสู่เกมด้วยเบอร์โทร 10 หลัก"));if(Build.VERSION.SDK_INT>=28)step.setAccessibilityHeading(true);
 inputTarget=add(root,"",()->{loginKeyboard.setVisibility(View.VISIBLE);refreshLoginInput();});
 loginError=label("");loginError.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
 if(pass){add(root,registering?"สมัครและเข้าเกม":"เข้าสู่เกม",this::submitLogin);add(root,"กลับไปแก้เบอร์โทร",()->{pin="";showLoginStep(false);});}
 loginKeyboard=new LinearLayout(this);loginKeyboard.setOrientation(LinearLayout.VERTICAL);loginKeyboard.setPadding(12,4,12,8);loginKeyboard.setBackgroundColor(0xffe7f0da);
 for(int i=0;i<12;i+=3){LinearLayout rr=new LinearLayout(this);loginKeyboard.addView(rr);for(int j=i;j<i+3;j++){final String d=j<9?""+(j+1):j==9?"ลบ":j==10?"0":"ซ่อนแป้น";add(rr,d,()->loginDigit(d));}}
 frame.addView(loginKeyboard,new LinearLayout.LayoutParams(-1,-2));loginKeyboard.setVisibility(View.GONE);setContentView(frame);refreshLoginInput();
 if(pass){step.setFocusableInTouchMode(true);step.requestFocus();step.sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_VIEW_FOCUSED);}
 }
 void refreshLoginInput(){String display=pinStage?(pin.isEmpty()?"แตะเพื่อใส่รหัสผ่าน":"••••••".substring(0,pin.length())):(phone.isEmpty()?"แตะเพื่อใส่เบอร์โทร":phone);inputTarget.setText(display);inputTarget.setContentDescription(pinStage?"ช่องรหัสผ่าน กรอก "+pin.length()+" จาก 6 หลัก แตะเพื่อเปิดแป้นตัวเลข":"ช่องเบอร์โทร "+(phone.isEmpty()?"ยังไม่กรอก":phone)+" แตะเพื่อเปิดแป้นตัวเลข");}
 void loginDigit(String d){if(d.equals("ซ่อนแป้น")){loginKeyboard.setVisibility(View.GONE);inputTarget.requestFocus();return;}loginError.setText("");if(pinStage){pin=edit(pin,d,6);}else{phone=edit(phone,d,10);if(phone.length()==10&&!d.equals("ลบ")){showLoginStep(true);return;}}refreshLoginInput();}
 void submitLogin(){if(phone.length()!=10||pin.length()!=6){loginError.setText("กรุณาใส่รหัสตัวเลขให้ครบ 6 หลัก");return;}
 try{android.content.SharedPreferences.Editor out=p.edit();if(registering){byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);out.putString("phone",phone).putString("salt",Base64.encodeToString(salt,2)).putString("key",hash(pin,salt));}
 else if(!phone.equals(p.getString("phone",""))||!MessageDigest.isEqual(hash(pin,Base64.decode(p.getString("salt",""),2)).getBytes(java.nio.charset.StandardCharsets.UTF_8),p.getString("key","").getBytes(java.nio.charset.StandardCharsets.UTF_8))){pin="";refreshLoginInput();loginError.setText("เบอร์โทรหรือรหัสไม่ถูกต้อง");return;}
 if(!out.putBoolean("signed_in",true).commit()){loginError.setText("บันทึกการเข้าสู่ระบบไม่ได้");return;}pin="";phone="";farm();}
 catch(Exception ex){loginError.setText("เข้าเกมไม่ได้");}}
 String edit(String s,String d,int max){return d.equals("ลบ")?s.substring(0,Math.max(0,s.length()-1)):s.length()<max?s+d:s;}
 boolean inFarm; int section; TextView feedback; float volume=0.85f;
 void farm(){money=p.getInt("money",START);seeds=p.getInt("seeds",0);crop=p.getInt("crop",0);for(int i=0;i<6;i++)plots[i]=p.getLong("plot"+i,0);volume=p.getFloat("volume",0.85f);inFarm=true;openSection(0);}
 void notice(String text){feedback.setText(text);}
 void navBack(){openSection(0);}
 void openSection(int page){section=page;board=null;screen();TextView header=label("KK Farm Thailand");if(Build.VERSION.SDK_INT>=28)header.setAccessibilityHeading(true);stats=label("");if(page!=0)add(root,"กลับเมนูฟาร์ม",this::navBack);switch(page){
 case 0:
 label("เมนูฟาร์ม");add(root,"1. ร้านเมล็ด",()->openSection(1));add(root,"2. จัดการแปลง",()->openSection(2));add(root,"3. ขายผลผลิต",()->openSection(3));add(root,"วิธีเล่นและเสียง",()->openSection(4));add(root,"ออกจากระบบ",this::signOut);break;
 case 1:
 label("ร้านเมล็ดข้าวโพด");add(root,"ซื้อเมล็ด 3 เหรียญ",()->{if(money<PRICE){notice("เงินไม่พอซื้อเมล็ด");return;}money-=PRICE;seeds++;save();fx("buy.ogg");notice("ซื้อเมล็ดข้าวโพด 1 เมล็ดแล้ว");});add(root,"ไปจัดการแปลง",()->openSection(2));break;
 case 2:
 label("จัดการแปลงข้าวโพด");board=new Board(this);board.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);root.addView(board,new LinearLayout.LayoutParams(-1,(int)(165*getResources().getDisplayMetrics().density)));
 for(int i=0;i<6;i+=3){LinearLayout r=row();for(int j=i;j<i+3;j++){final int k=j;spots[j]=add(r,"แปลง "+(j+1),()->{pos=k;draw();notice("เลือกแปลง "+(k+1));});}}
 LinearLayout r=row();add(r,"ปลูก",()->{if(plots[pos]!=0||seeds==0){notice("ต้องมีเมล็ดและเลือกแปลงว่าง");return;}seeds--;plots[pos]=1;save();fx("plant.ogg");notice("ปลูกแล้ว ขั้นต่อไปคือรดน้ำ");});add(r,"รดน้ำ",()->{if(plots[pos]!=1){notice("เลือกแปลงที่ปลูกแล้วและยังไม่ได้รดน้ำ");return;}plots[pos]=System.currentTimeMillis()+GROW;save();fx("water.mp3");notice("รดน้ำแล้ว รอ 60 วินาที");});add(r,"เก็บเกี่ยว",()->{if(!ready(pos)){notice("แปลงนี้ยังไม่พร้อมเก็บ");return;}plots[pos]=0;crop++;save();fx("harvest.ogg");notice("เก็บข้าวโพด 1 ฝักแล้ว");});add(root,"ดูสถานะแปลงที่เลือก",()->notice(plotLabel(pos)));add(root,"ไปขายผลผลิต",()->openSection(3));break;
 case 3:
 label("ตลาดขายข้าวโพด");add(root,"ขายผลผลิต ฝักละ 7 เหรียญ",()->{if(crop==0){notice("ยังไม่มีผลผลิตให้ขาย");return;}int sold=crop;money+=crop*SALE;crop=0;save();fx("sell.ogg");notice("ขาย "+sold+" ฝัก ได้ "+(sold*SALE)+" เหรียญ");});add(root,"กลับไปซื้อเมล็ด",()->openSection(1));break;
 default:
 label("ซื้อเมล็ด เลือกแปลงว่าง ปลูก รดน้ำ รอ 60 วินาที เก็บเกี่ยว แล้วขายที่ตลาด");LinearLayout levels=row();add(levels,"ลดเสียงเกม",()->changeVolume(-0.2f));add(levels,"เพิ่มเสียงเกม",()->changeVolume(0.2f));break;
 }feedback=label("");draw();}
 void changeVolume(float delta){volume=Math.max(0f,Math.min(1f,volume+delta));p.edit().putFloat("volume",volume).apply();notice("ระดับเสียงเกม "+Math.round(volume*100)+" เปอร์เซ็นต์");}
 String plotLabel(int i){return "แปลง "+(i+1)+" แถว "+(1+i/3)+" ช่อง "+(1+i%3)+(i==pos?" เลือกอยู่":"")+" "+(plots[i]==0?"ว่าง":plots[i]==1?"รอน้ำ":ready(i)?"เก็บได้":"กำลังโต");}
 @Override public void onBackPressed(){if(inFarm&&section!=0)navBack();else if(!inFarm&&loginKeyboard!=null&&loginKeyboard.getVisibility()==View.VISIBLE)loginKeyboard.setVisibility(View.GONE);else if(!inFarm&&pinStage){pin="";showLoginStep(false);}else super.onBackPressed();}

 boolean ready(int i){return plots[i]>1&&plots[i]<=System.currentTimeMillis();} void save(){android.content.SharedPreferences.Editor e=p.edit().putInt("money",money).putInt("seeds",seeds).putInt("crop",crop);for(int i=0;i<6;i++)e.putLong("plot"+i,plots[i]);e.apply();draw();}
 void draw(){String s="เงิน "+money+" เหรียญ · เมล็ด "+seeds+" · ผลผลิต "+crop;if(!s.contentEquals(stats.getText()))stats.setText(s);if(board==null)return;for(int i=0;i<6;i++){String a=plotLabel(i);if(!a.contentEquals(spots[i].getContentDescription()))spots[i].setContentDescription(a);spots[i].setSelected(i==pos);}board.invalidate();}
 class Board extends View {
 final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
 final float[] px={.38f,.60f,.79f,.20f,.46f,.68f},py={.24f,.35f,.55f,.47f,.66f,.81f};
 Board(Context c){super(c);}

 void oval(Canvas c,int color,float x,float y,float rx,float ry){ink.setColor(color);c.drawOval(x-rx,y-ry,x+rx,y+ry,ink);}
 void scenery(Canvas c,float w,float h){
 c.save();c.scale(w/1000f,h/1000f);
 ink.setShader(new LinearGradient(0,0,0,1000,new int[]{0xff8dd8eb,0xffffedbd,0xff9ec26b,0xff729b50},new float[]{0,.15f,.16f,1},Shader.TileMode.CLAMP));c.drawRect(0,0,1000,1000,ink);ink.setShader(null);
 oval(c,0xffffe397,795,48,34,34);for(int x:new int[]{150,480,885}){oval(c,0xfff4fbf2,x,68,75,17);oval(c,0xfff4fbf2,x-20,55,32,23);}
 oval(c,0xff80a975,180,148,290,68);oval(c,0xff659976,640,148,370,58);oval(c,0xff8eb568,520,190,630,61);
 Path trail=new Path();trail.moveTo(320,170);trail.cubicTo(130,300,470,390,420,540);trail.cubicTo(320,720,750,740,800,1000);ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(40);ink.setColor(0xffc6a66d);c.drawPath(trail,ink);ink.setStrokeWidth(29);ink.setColor(0xffe2c58b);c.drawPath(trail,ink);ink.setStyle(Paint.Style.FILL);
 for(int x:new int[]{27,970}){ink.setColor(0xff9a6d49);ink.setStrokeWidth(13);c.drawLine(x,240,x,940,ink);for(int y=242;y<970;y+=85){c.drawRect(x-11,y-21,x+11,y+18,ink);oval(c,0xffedcb92,x,y-21,12,7);}}
 oval(c,0xff507e4b,847,839,108,76);oval(c,0xffd9c695,847,831,104,74);oval(c,0xff438f9e,847,831,92,64);oval(c,0xff65bbc0,847,823,77,49);ink.setColor(0xffc5ebe0);ink.setStrokeWidth(3);for(int y=808;y<859;y+=18)c.drawLine(823,y,876,y,ink);
 for(int[] p:new int[][]{{95,266},{903,279},{88,697},{958,596},{894,948}}){int x=p[0],y=p[1];oval(c,0xff578449,x,y+3,37,13);ink.setColor(0xff78543b);c.drawRect(x-7,y-54,x+7,y,ink);oval(c,0xff306c4c,x,y-61,40,40);oval(c,0xff509452,x-10,y-76,29,30);oval(c,0xff7bb05a,x-18,y-86,16,17);}
 for(int[] p:new int[][]{{73,382},{884,365},{124,829},{325,895},{522,935},{923,695}}){for(int j=0;j<4;j++){int x=p[0]+j*10,y=p[1]+(j%2)*12;ink.setColor(0xff497743);ink.setStrokeWidth(3);c.drawLine(x,y+16,x,y,ink);oval(c,j%2==0?0xffffdc7f:0xfff2a5a9,x,y,6,7);}}
 ink.setColor(0xff79593f);ink.setStrokeWidth(8);c.drawLine(98,590,98,673,ink);c.drawLine(68,610,128,610,ink);ink.setColor(0xffd37959);c.drawRect(82,603,114,636,ink);oval(c,0xffffdb91,98,592,12,14);oval(c,0xffa96f40,98,580,21,6);c.restore();
 }
 protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();scenery(c,w,h);java.util.Random rng=new java.util.Random(29);
 for(int j=0;j<85;j++){float x=rng.nextFloat()*w,y=(.21f+rng.nextFloat()*.79f)*h;ink.setColor(j%3==0?0xff738e4b:0xff93ab65);c.drawOval(x,y,x+w*(.006f+rng.nextFloat()*.012f),y+h*.018f,ink);}
 for(int i:new int[]{0,1,3,2,4,5}){rng.setSeed(810L+i*97L);float x=px[i]*w,y=py[i]*h,rx=w*(.114f+(i%3)*.016f),ry=h*(.072f+(i%2)*.018f);Path pth=new Path();
 for(int k=0;k<11;k++){double a=k*Math.PI*2/11;float mul=.78f+rng.nextFloat()*.33f;float xx=x+(float)Math.cos(a)*rx*mul,yy=y+(float)Math.sin(a)*ry*mul;if(k==0)pth.moveTo(xx,yy);else pth.lineTo(xx,yy);}pth.close();c.save();c.translate(0,h*.023f);ink.setColor(0xff4d3c27);c.drawPath(pth,ink);c.restore();ink.setColor(plots[i]>1?0xff6b4830:0xff88623e);c.drawPath(pth,ink);
 c.save();c.clipPath(pth);for(int j=0;j<24;j++){float xx=x+(rng.nextFloat()*2-1)*rx,yy=y+(rng.nextFloat()*2-1)*ry;ink.setColor(j%4==0?0xffb09c75:0xff745236);c.drawOval(xx,yy,xx+w*.012f,yy+h*.021f,ink);}c.restore();
 if(i==pos){ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(Math.max(2,w*.006f));ink.setColor(0xffffdf7a);c.drawPath(pth,ink);ink.setStyle(Paint.Style.FILL);}
 if(plots[i]>0){for(int j=0;j<3;j++){float xx=x+(j-1)*rx*.32f,yy=y+ry*(rng.nextFloat()-.5f),top=yy-ry*(.6f+rng.nextFloat()*.75f);ink.setStrokeWidth(w*.009f);ink.setColor(0xff306436);c.drawLine(xx,yy,xx,top,ink);ink.setColor(ready(i)?0xfff6bd41:0xff4f873f);c.drawOval(xx-w*.013f,top-h*.012f,xx+w*.013f,top+h*.033f,ink);}}
 ink.setColor(0xfffff4d3);ink.setTextAlign(Paint.Align.CENTER);ink.setTextSize(h*.063f);c.drawText(String.valueOf(i+1),x,y+ry*.64f,ink);
 }}}
}
