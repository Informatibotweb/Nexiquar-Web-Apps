package app.nexiquar.webapp;
import android.app.*; import android.content.*; import android.graphics.*; import android.media.*; import android.media.session.*; import android.net.wifi.*; import android.os.*; import android.webkit.*;
import java.io.*; import java.net.*;
public class MusicService extends Service {
 public static WebView web; public static boolean playing=false;
 static String title="NexiMusic",artist="Nexiquar",artUrl=""; static Bitmap art=null;
 MediaSession session; PowerManager.WakeLock wake; WifiManager.WifiLock wifi;
 public IBinder onBind(Intent i){return null;}
 void js(String code){WebView w=web;if(w!=null)w.post(()->{try{w.evaluateJavascript(code,null);}catch(Exception ignored){}});}
 void control(String a){
  if(a.equals("toggle"))js("if(window.Player)Player.toggle();");
  else if(a.equals("next"))js("if(window.Player)Player.next();");
  else if(a.equals("prev"))js("if(window.Player)Player.prev();");
  else if(a.equals("stop")){js("if(window.Player&&Player.playing)Player.toggle();");playing=false;stopForeground(true);stopSelf();}
 }
 public void onCreate(){super.onCreate();
  NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
  if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel("neximusic","NexiMusic",NotificationManager.IMPORTANCE_LOW));
  session=new MediaSession(this,"NexiMusic");
  session.setCallback(new MediaSession.Callback(){
   public void onPlay(){control("toggle");} public void onPause(){control("toggle");}
   public void onSkipToNext(){control("next");} public void onSkipToPrevious(){control("prev");}
   public void onStop(){control("stop");}
  });
  session.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS|MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
  session.setActive(true);
  PowerManager pm=(PowerManager)getSystemService(POWER_SERVICE);
  wake=pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"NexiMusic:playback");wake.setReferenceCounted(false);
  try{wifi=((WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE)).createWifiLock(WifiManager.WIFI_MODE_FULL_LOW_LATENCY,"NexiMusic");wifi.setReferenceCounted(false);}catch(Exception ignored){}
 }
 PendingIntent pi(String a,int code){Intent i=new Intent(this,MusicService.class).setAction(a);
  return PendingIntent.getService(this,code,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 void show(){
  session.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,title)
   .putString(MediaMetadata.METADATA_KEY_ARTIST,artist).putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART,art).build());
  session.setPlaybackState(new PlaybackState.Builder()
   .setActions(PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_SKIP_TO_NEXT|PlaybackState.ACTION_SKIP_TO_PREVIOUS|PlaybackState.ACTION_STOP)
   .setState(playing?PlaybackState.STATE_PLAYING:PlaybackState.STATE_PAUSED,PlaybackState.PLAYBACK_POSITION_UNKNOWN,playing?1f:0f).build());
  Intent open=new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
  PendingIntent content=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"neximusic"):new Notification.Builder(this);
  b.setContentTitle(title).setContentText(artist).setSmallIcon(android.R.drawable.ic_media_play)
   .setContentIntent(content).setVisibility(Notification.VISIBILITY_PUBLIC).setOngoing(playing)
   .addAction(android.R.drawable.ic_media_previous,"Precedente",pi("prev",1))
   .addAction(playing?android.R.drawable.ic_media_pause:android.R.drawable.ic_media_play,playing?"Pausa":"Play",pi("toggle",2))
   .addAction(android.R.drawable.ic_media_next,"Successiva",pi("next",3))
   .addAction(android.R.drawable.ic_menu_close_clear_cancel,"Stop",pi("stop",4))
   .setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0,1,2));
  if(art!=null)b.setLargeIcon(art);
  Notification n=b.build();
  if(Build.VERSION.SDK_INT>=29)startForeground(7,n,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
  else startForeground(7,n);
  if(playing){try{if(!wake.isHeld())wake.acquire(4*60*60*1000L);}catch(Exception ignored){}
   try{if(wifi!=null&&!wifi.isHeld())wifi.acquire();}catch(Exception ignored){}}
  else{try{if(wake.isHeld())wake.release();}catch(Exception ignored){}
   try{if(wifi!=null&&wifi.isHeld())wifi.release();}catch(Exception ignored){}}
 }
 public int onStartCommand(Intent i,int flags,int id){
  if(i!=null&&i.getAction()!=null&&!i.getAction().equals("update")){control(i.getAction());if(!i.getAction().equals("stop"))show();return START_STICKY;}
  if(i!=null){String t=i.getStringExtra("title");if(t!=null&&!t.isEmpty())title=t;
   String a=i.getStringExtra("artist");if(a!=null)artist=a;
   playing=i.getBooleanExtra("playing",playing);
   String u=i.getStringExtra("art");
   if(u!=null&&!u.isEmpty()&&!u.equals(artUrl)){artUrl=u;new Thread(()->{try{
     HttpURLConnection c=(HttpURLConnection)new URL(artUrl).openConnection();c.setConnectTimeout(5000);c.setReadTimeout(5000);
     try(InputStream in=c.getInputStream()){Bitmap bmp=BitmapFactory.decodeStream(in);if(bmp!=null){art=bmp;new Handler(Looper.getMainLooper()).post(this::show);}}
    }catch(Exception ignored){}}).start();}}
  show();return START_STICKY;
 }
 public void onDestroy(){try{if(wake!=null&&wake.isHeld())wake.release();}catch(Exception ignored){}
  try{if(wifi!=null&&wifi.isHeld())wifi.release();}catch(Exception ignored){}
  if(session!=null){session.setActive(false);session.release();}super.onDestroy();}
}
