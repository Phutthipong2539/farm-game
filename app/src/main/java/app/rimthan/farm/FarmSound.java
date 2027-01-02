package app.rimthan.farm;
import android.os.*;
import android.media.*;
import android.content.res.AssetFileDescriptor;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.widget.*;

public class FarmSound extends FarmUpdater {
 private final Handler clock=new Handler(Looper.getMainLooper());
 private MediaPlayer background;
 private boolean active;
 private String backgroundFile;
 private final Runnable cycle=new Runnable(){public void run(){if(active){refreshSound();clock.postDelayed(this,1000);}}};
 // Two minutes of day, one minute of night; phase remains stable between launches.
 private long farmPhase(){long epoch=getSharedPreferences("farm",0).getLong("ambience_epoch",0);return epoch>0?Math.floorMod(System.currentTimeMillis()-epoch,180000L):0L;}
 boolean night(){return farmPhase()>=120000L;}
 String ambienceFile(){long phase=farmPhase();return phase>=120000L?"night-crickets-recorded.mp3":phase<15000L||phase>=105000L?"birds-recorded.mp3":"wind-trees-recorded.mp3";}
 float ambienceVolume(){return getSharedPreferences("farm",0).getFloat("ambience_volume",.20f);}
 boolean farmPlaying(){return false;}
 @Override protected void onResume(){super.onResume();if(!getSharedPreferences("farm",0).contains("ambience_epoch"))getSharedPreferences("farm",0).edit().putLong("ambience_epoch",System.currentTimeMillis()).apply();active=true;cycle.run();}
 @Override protected void onPause(){active=false;clock.removeCallbacks(cycle);releaseAmbience();super.onPause();}
 void toggleAmbience(){boolean enable=ambienceVolume()==0;getSharedPreferences("farm",0).edit().putFloat("ambience_volume",enable?.20f:0f).apply();refreshSound();}
 final void releaseAmbience(){if(background!=null){background.release();background=null;}}
 private void refreshSound(){
  if(!farmPlaying()){releaseAmbience();return;}
  String file=ambienceFile();float volume=ambienceVolume();
  if("wind-trees-recorded.mp3".equals(file))volume*=(float)(.42+.30*Math.sin(farmPhase()/4300.0));
  if(!file.equals(backgroundFile)||volume<=0){releaseAmbience();backgroundFile=file;}
  if(volume>0&&background==null)background=playLoop(file,volume);else if(background!=null)background.setVolume(volume,volume);
 }
 private MediaPlayer playLoop(String file,float volume){
  MediaPlayer player=new MediaPlayer();
  try(AssetFileDescriptor fd=getAssets().openFd(file)){
   player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());player.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());player.setLooping(true);player.setVolume(volume,volume);player.setOnPreparedListener(m->{if(active&&background==m)m.start();});player.setOnErrorListener((m,w,e)->{if(background==m)background=null;m.release();return true;});player.prepareAsync();return player;
  }catch(Exception e){player.release();return null;}
 }
 void brand(TextView title){Drawable logo=getDrawable(getResources().getIdentifier("farm_mark","drawable",getPackageName()));if(logo!=null){int n=Math.round(32*getResources().getDisplayMetrics().density);logo.setBounds(0,0,n,n);title.setCompoundDrawables(logo,null,null,null);title.setCompoundDrawablePadding(n/4);}}
 void ambienceButton(Button b){String name=ambienceVolume()==0?"เปิดเสียงบรรยากาศฟาร์ม":"ปิดเสียงบรรยากาศฟาร์ม";b.setText(name);b.setContentDescription(name);}
}
