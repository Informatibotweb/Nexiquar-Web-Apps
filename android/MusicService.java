package app.nexiquar.webapp;
import android.app.*; import android.content.*; import android.graphics.*; import android.media.*; import android.media.session.*; import android.net.wifi.*; import android.os.*; import android.webkit.*;
import java.io.*; import java.net.*; import java.util.*;
import org.json.*;
public class MusicService extends Service {
 public static WebView web; public static boolean playing=false;
 public static volatile int posMs=0,durMs=0;
 static String title="NexiMusic",artist="Nexiquar",artUrl="",previewUrl=""; static Bitmap art=null;
 static List<String[]> queue=new ArrayList<>(); static int qIndex=-1;
 MediaSession session; PowerManager.WakeLock wake; WifiManager.WifiLock wifi; MediaPlayer mp; AudioManager am;
 public IBinder onBind(Intent i){return null;}
 void js(String code){WebView w=web;if(w!=null)w.post(()->{try{w.evaluateJavascript(code,null);}catch(Exception ignored){}});}
 void ensurePlayer(){
  if(mp!=null)return;
  mp=new MediaPlayer();
  mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
  mp.setWakeMode(getApplicationContext(),PowerManager.PARTIAL_WAKE_LOCK);
  mp.setOnPreparedListener(p->{durMs=p.getDuration();p.start();playing=true;show();js("if(window.Player){Player.playing=true;Player.updatePlayIcons();}");});
  mp.setOnCompletionListener(p->{playing=false;posMs=0;nextNative();});
  mp.setOnErrorListener((p,w,e)->{playing=false;show();return true;});
 }
 void playCurrent(){
  if(previewUrl==null||previewUrl.isEmpty()){show();return;}
  ensurePlayer();
  try{mp.reset();mp.setDataSource(previewUrl);posMs=0;durMs=0;playing=true;show();mp.prepareAsync();}
  catch(Exception e){playing=false;show();}
 }
 void setTrack(String[] t){title=t[0];artist=t[1];artUrl=t[2];previewUrl=t[3];art=null;loadArt();playCurrent();
  js("if(window.Player&&Player.cur){Player.cur.name="+JSONObject.quote(title)+";Player.cur.artist="+JSONObject.quote(artist)+";Player.playing=true;Player.updateUI(Player.cur);}");}
 void nextNative(){
  if(qIndex+1<queue.size()){qIndex++;setTrack(queue.get(qIndex));}
  else{playing=false;show();js("if(window.Player){Player.playing=false;Player.updatePlayIcons();}");}
 }
 void prevNative(){
  if(mp!=null&&mp.getCurrentPosition()>3000){mp.seekTo(0);return;}
  if(qIndex>0){qIndex--;setTrack(queue.get(qIndex));}
  else if(mp!=null)mp.seekTo(0);
 }
 void toggleNative(){
  ensurePlayer();
  try{
   if(mp.isPlaying()){mp.pause();playing=false;}
   else if(durMs>0){mp.start();playing=true;}
   else{playCurrent();return;}
  }catch(Exception e){playCurrent();return;}
  show();js("if(window.Player){Player.playing="+playing+";Player.updatePlayIcons();}");
 }
 void control(String a){
  if(a.equals("toggle"))toggleNative();
  else if(a.equals("next"))nextNative();
  else if(a.equals("prev"))prevNative();
  else if(a.equals("stop")){try{if(mp!=null){mp.stop();}}catch(Exception ignored){}playing=false;posMs=0;stopForeground(true);stopSelf();
   js("if(window.Player){Player.playing=false;Player.updatePlayIcons();}");}
 }
 void loadArt(){
  final String u=artUrl;if(u==null||u.isEmpty())return;
  new Thread(()->{try{
   HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();c.setConnectTimeout(5000);c.setReadTimeout(5000);
   try(InputStream in=c.getInputStream()){Bitmap bmp=BitmapFactory.decodeStream(in);
    if(bmp!=null&&u.equals(artUrl)){art=bmp;new Handler(Looper.getMainLooper()).post(this::show);}}
  }catch(Exception ignored){}}).start();
 }
 public void onCreate(){super.onCreate();
  NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
  if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel("neximusic","NexiMusic",NotificationManager.IMPORTANCE_LOW));
  am=(AudioManager)getSystemService(AUDIO_SERVICE);
  session=new MediaSession(this,"NexiMusic");
  session.setCallback(new MediaSession.Callback(){
   public void onPlay(){if(!playing)toggleNative();} public void onPause(){if(playing)toggleNative();}
   public void onSkipToNext(){nextNative();} public void onSkipToPrevious(){prevNative();}
   public void onStop(){control("stop");}
   public void onSeekTo(long p){if(mp!=null)try{mp.seekTo((int)p);}catch(Exception ignored){}}
  });
  session.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS|MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
  session.setActive(true);
  PowerManager pm=(PowerManager)getSystemService(POWER_SERVICE);
  wake=pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"NexiMusic:playback");wake.setReferenceCounted(false);
  try{wifi=((WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE)).createWifiLock(WifiManager.WIFI_MODE_FULL_LOW_LATENCY,"NexiMusic");wifi.setReferenceCounted(false);}catch(Exception ignored){}
  // aggiorna posizione per la UI web
  new Handler(Looper.getMainLooper()).postDelayed(new Runnable(){public void run(){
   try{if(mp!=null&&durMs>0)posMs=mp.getCurrentPosition();}catch(Exception ignored){}
   new Handler(Looper.getMainLooper()).postDelayed(this,500);}},500);
 }
 PendingIntent pi(String a,int code){Intent i=new Intent(this,MusicService.class).setAction(a);
  return PendingIntent.getService(this,code,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 void show(){
  session.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,title)
   .putString(MediaMetadata.METADATA_KEY_ARTIST,artist).putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART,art)
   .putLong(MediaMetadata.METADATA_KEY_DURATION,durMs).build());
  session.setPlaybackState(new PlaybackState.Builder()
   .setActions(PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_SKIP_TO_NEXT|PlaybackState.ACTION_SKIP_TO_PREVIOUS|PlaybackState.ACTION_STOP|PlaybackState.ACTION_SEEK_TO)
   .setState(playing?PlaybackState.STATE_PLAYING:PlaybackState.STATE_PAUSED,posMs,playing?1f:0f).build());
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
  if(i!=null&&i.getAction()!=null){
   String a=i.getAction();
   if(a.equals("play")){
    title=i.getStringExtra("title");artist=i.getStringExtra("artist");
    artUrl=i.getStringExtra("art");previewUrl=i.getStringExtra("preview");art=null;
    queue=new ArrayList<>();qIndex=0;
    queue.add(new String[]{title,artist,artUrl,previewUrl});
    String q=i.getStringExtra("queue");
    if(q!=null&&!q.isEmpty())try{JSONArray arr=new JSONArray(q);
     for(int k=0;k<arr.length();k++){JSONObject o=arr.getJSONObject(k);
      String pv=o.optString("preview");if(pv.isEmpty())continue;
      queue.add(new String[]{o.optString("name","NexiMusic"),o.optString("artist",""),o.optString("img",""),pv});}
    }catch(Exception ignored){}
    loadArt();playCurrent();return START_STICKY;
   }
   if(a.equals("seek")){if(mp!=null)try{mp.seekTo(i.getIntExtra("ms",0));}catch(Exception ignored){}return START_STICKY;}
   if(!a.equals("update")){control(a);if(!a.equals("stop"))show();return START_STICKY;}
  }
  if(i!=null){String t=i.getStringExtra("title");if(t!=null&&!t.isEmpty())title=t;
   String ar=i.getStringExtra("artist");if(ar!=null)artist=ar;
   // update legacy: non toccare playing se il MediaPlayer nativo sta suonando
   if(mp==null||durMs==0)playing=i.getBooleanExtra("playing",playing);
   String u=i.getStringExtra("art");
   if(u!=null&&!u.isEmpty()&&!u.equals(artUrl)){artUrl=u;loadArt();}}
  show();return START_STICKY;
 }
 public void onDestroy(){try{if(mp!=null){mp.release();mp=null;}}catch(Exception ignored){}
  try{if(wake!=null&&wake.isHeld())wake.release();}catch(Exception ignored){}
  try{if(wifi!=null&&wifi.isHeld())wifi.release();}catch(Exception ignored){}
  if(session!=null){session.setActive(false);session.release();}super.onDestroy();}
}
