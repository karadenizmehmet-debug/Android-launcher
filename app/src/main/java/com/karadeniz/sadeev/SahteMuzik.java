package com.karadeniz.sadeev;
import android.app.*;import android.content.*;import android.graphics.*;import android.media.*;import android.media.session.*;import android.os.*;
public class SahteMuzik extends Service {
  MediaSession s;int n=0;boolean c=true;AudioTrack t;
  public IBinder onBind(Intent i){return null;}
  public int onStartCommand(Intent i,int f,int id){
    if(s!=null){if(i!=null&&"dur".equals(i.getAction())){c=false;y();}else if(i!=null&&!c){c=true;y();}return START_STICKY;}
    s=new MediaSession(this,"sahte");
    s.setCallback(new MediaSession.Callback(){public void onPlay(){android.util.Log.i("SAHTE","onPlay");c=true;y();}public void onPause(){c=false;y();}public void onSkipToNext(){n++;t.pause();s.setPlaybackState(new PlaybackState.Builder().setState(0,0,1f).build());s.setActive(false);new Handler().postDelayed(new Runnable(){public void run(){s.setActive(true);y();}},4000);}public void onSkipToPrevious(){n--;y();}});
    s.setFlags(3);s.setActive(true);y();
    short[] b=new short[44100];for(int k=0;k<b.length;k++)b[k]=(short)(3000*Math.sin(k*.06));
    t=new AudioTrack(AudioManager.STREAM_MUSIC,44100,4,2,88200,AudioTrack.MODE_STATIC);t.write(b,0,b.length);t.setLoopPoints(0,44100,-1);t.play();
    return START_STICKY;}
  void y(){
    Bitmap b=Bitmap.createBitmap(400,400,Bitmap.Config.ARGB_8888);Canvas k=new Canvas(b);Paint p=new Paint(1);
    p.setShader(new LinearGradient(0,0,400,400,n==0?0xFFE8505B:0xFF14B1AB,n==0?0xFF4B2C82:0xFFF9D56E,Shader.TileMode.CLAMP));k.drawRect(0,0,400,400,p);p.setShader(null);p.setColor(0x88FFFFFF);k.drawCircle(200,200,90,p);
    s.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,n==0?"Deneme şarkısı, uzun adı olan bir parça":"İkinci şarkı").putString(MediaMetadata.METADATA_KEY_ARTIST,"Deneme sanatçısı").putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART,b).putLong(MediaMetadata.METADATA_KEY_DURATION,200000).build());
    s.setPlaybackState(new PlaybackState.Builder().setActions(566).setState(c?3:2,70000,1f).build());
    if(t!=null){if(c)t.play();else t.pause();}
  }
}
