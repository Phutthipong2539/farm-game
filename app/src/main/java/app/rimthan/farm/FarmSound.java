package app.rimthan.farm;
import android.os.*;
import android.media.*;
import android.content.res.AssetFileDescriptor;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.widget.*;

public class FarmSound extends FarmUpdater {
 private final Handler clock=new Handler(Looper.getMainLooper());
 private MediaPlayer background,music;
 private boolean active,wasNight;
 private final Runnable cycle=new Runnable(){public void run(){if(active){refreshSound();clock.postDelayed(this,1000);}}};
 // Two minutes of day, one minute of night; phase remains stable between launches.
 boolean night(){long epoch=getSharedPreferences("farm",0).getLong("ambience_epoch",0);return epoch>0&&Math.floorMod(System.currentTimeMillis()-epoch,180000L)>=120000L;}
 float ambienceVolume(){return getSharedPreferences("farm",0).getFloat("ambience_volume",.22f);}
 boolean farmPlaying(){return false;}
 @Override protected void onResume(){super.onResume();if(!getSharedPreferences("farm",0).contains("ambience_epoch"))getSharedPreferences("farm",0).edit().putLong("ambience_epoch",System.currentTimeMillis()).apply();active=true;cycle.run();}
 @Override protected void onPause(){active=false;clock.removeCallbacks(cycle);releaseAmbience();super.onPause();}
 void toggleAmbience(){boolean enable=ambienceVolume()==0;getSharedPreferences("farm",0).edit().putFloat("ambience_volume",enable?.22f:0f).apply();refreshSound();}
 private void releaseAmbience(){if(background!=null){background.release();background=null;}if(music!=null){music.release();music=null;}}
 private void refreshSound(){float volume=ambienceVolume();if(!farmPlaying()){releaseAmbience();return;}boolean now=night();if(wasNight!=now){releaseAmbience();wasNight=now;}if(volume==0&&background!=null){background.release();background=null;}if(!musicOn()&&music!=null){music.release();music=null;}if(volume>0&&background==null)background=playLoop(now?"farm-night.ogg":"farm-day.ogg",volume);if(musicOn()&&music==null)music=playLoop(now?"music-night.ogg":"music-day.ogg",.09f);
 }
 private MediaPlayer playLoop(String file,float volume){
  MediaPlayer player=new MediaPlayer();
  try(AssetFileDescriptor fd=getAssets().openFd(file)){
   player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());player.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());player.setLooping(true);player.setVolume(volume,volume);player.setOnPreparedListener(m->{if(active&&(background==m||music==m))m.start();});player.setOnErrorListener((m,w,e)->{if(background==m)background=null;if(music==m)music=null;m.release();return true;});player.prepareAsync();return player;
  }catch(Exception e){player.release();return null;}
 }
 void brand(TextView title){Drawable logo=getDrawable(getResources().getIdentifier("farm_mark","drawable",getPackageName()));if(logo!=null){int n=Math.round(32*getResources().getDisplayMetrics().density);logo.setBounds(0,0,n,n);title.setCompoundDrawables(logo,null,null,null);title.setCompoundDrawablePadding(n/4);}}
 boolean musicOn(){return getSharedPreferences("farm",0).getBoolean("music_enabled",true);}
 void toggleMusic(){getSharedPreferences("farm",0).edit().putBoolean("music_enabled",!musicOn()).apply();refreshSound();}
 void musicButton(Button b){String name=musicOn()?"ปิดเพลงพื้นหลัง":"เปิดเพลงพื้นหลัง";b.setText(name);b.setContentDescription(name);}
 void ambienceButton(Button b){String name=ambienceVolume()==0?"เปิดเสียงบรรยากาศฟาร์ม":"ปิดเสียงบรรยากาศฟาร์ม";b.setText(name);b.setContentDescription(name);}
}
