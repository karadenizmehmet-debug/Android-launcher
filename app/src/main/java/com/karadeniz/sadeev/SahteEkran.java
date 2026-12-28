package com.karadeniz.sadeev;
import android.app.*;import android.content.*;import android.os.*;
public class SahteEkran extends Activity {
  protected void onCreate(Bundle b){super.onCreate(b);startService(new Intent(this,SahteMuzik.class));}
  protected void onStop(){super.onStop();android.util.Log.i("SAHTE","ekran durdu");startService(new Intent(this,SahteMuzik.class).setAction("dur"));}
}
