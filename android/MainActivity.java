package app.nexiquar.webapp;
import android.app.*; import android.content.*; import android.graphics.*; import android.graphics.drawable.*; import android.net.*; import android.os.*; import android.view.*; import android.webkit.*; import android.widget.*;
import java.io.*; import java.util.*;
public class MainActivity extends Activity {
 String name="Nexiquar",url="https://nexiquar.netlify.app",slug=""; boolean musicPlaying=false; int c1=0xFF7C3AED,c2=0xFF0891B2;
 WebView web; ValueCallback<Uri[]> fileCb; boolean offlineShown=false; long lastSave=0;
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable glass(int a,int r){GradientDrawable d=new GradientDrawable();d.setColor(Color.argb(a,255,255,255));d.setCornerRadius(dp(r));d.setStroke(dp(1),Color.argb(200,255,255,255));return d;}
 protected void onCreate(Bundle b){super.onCreate(b);
  try{Properties p=new Properties();try(var in=getAssets().open("app.properties")){p.load(in);}
   name=p.getProperty("name",name);url=p.getProperty("url",url);slug=p.getProperty("slug","");
   c1=Color.parseColor(p.getProperty("c1","#7C3AED"));c2=Color.parseColor(p.getProperty("c2","#0891B2"));}catch(Exception ignored){}
  FrameLayout root=new FrameLayout(this);root.setBackgroundColor(Color.WHITE);
  web=new WebView(this);
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setDatabaseEnabled(true);
  s.setCacheMode(WebSettings.LOAD_DEFAULT);s.setMediaPlaybackRequiresUserGesture(false);
  s.setAllowFileAccess(true);s.setLoadWithOverviewMode(true);s.setUseWideViewPort(true);
  s.setUserAgentString(s.getUserAgentString()+" NexiquarWebApp/1.0.6");
  CookieManager.getInstance().setAcceptCookie(true);CookieManager.getInstance().setAcceptThirdPartyCookies(web,true);
  if(slug.equals("music")){MusicService.web=web;
   web.addJavascriptInterface(new Object(){
    @JavascriptInterface public void update(String t,String a,String img,boolean playing){musicPlaying=playing;
     Intent i=new Intent(MainActivity.this,MusicService.class).setAction("update")
      .putExtra("title",t).putExtra("artist",a).putExtra("art",img).putExtra("playing",playing);
     if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);}
    @JavascriptInterface public void playNative(String t,String a,String img,String preview,String queue){musicPlaying=true;
     Intent i=new Intent(MainActivity.this,MusicService.class).setAction("play")
      .putExtra("title",t).putExtra("artist",a).putExtra("art",img).putExtra("preview",preview).putExtra("queue",queue);
     if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);}
    @JavascriptInterface public void toggleNative(){
     Intent i=new Intent(MainActivity.this,MusicService.class).setAction("toggle");
     if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);}
    @JavascriptInterface public void seekNative(int ms){
     Intent i=new Intent(MainActivity.this,MusicService.class).setAction("seek").putExtra("ms",ms);
     if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);}
    @JavascriptInterface public int getPosition(){return MusicService.posMs;}
    @JavascriptInterface public int getDuration(){return MusicService.durMs;}
    @JavascriptInterface public boolean isPlaying(){return MusicService.playing;}
   },"NexiMusicNative");
   if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)
    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},7);
  }
  web.setWebChromeClient(new WebChromeClient(){
   public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams fp){
    fileCb=cb;try{startActivityForResult(fp.createIntent(),42);return true;}catch(Exception e){fileCb=null;return false;}}
   
  });
  web.setDownloadListener((u,ua,cd,mime,len)->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u))));
  web.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){
    String u=r.getUrl().toString();
    if(u.startsWith("http://")||u.startsWith("https://"))return false;
    try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));}catch(Exception ignored){}
    return true;}
   public void onPageFinished(WebView w,String u){
    if(offlineShown)return;
    if(slug.equals("music"))w.evaluateJavascript(
     "(function(){if(window.__nexiBg)return;window.__nexiBg=1;"+
     "try{Object.defineProperty(document,'hidden',{get:function(){return false}});"+
     "Object.defineProperty(document,'visibilityState',{get:function(){return 'visible'}});}catch(e){}"+
     "var last='';setInterval(function(){try{if(window.Player&&Player.cur&&window.NexiMusicNative){"+
     "var k=Player.cur.name+'|'+Player.cur.artist+'|'+Player.playing;"+
     "if(k!==last){last=k;NexiMusicNative.update(Player.cur.name||'NexiMusic',Player.cur.artist||'',Player.cur.img||'',!!Player.playing);}}}catch(e){}},1000);"+
     "try{if('mediaSession' in navigator){navigator.mediaSession.setActionHandler('play',function(){Player.toggle()});"+
     "navigator.mediaSession.setActionHandler('pause',function(){Player.toggle()});"+
     "navigator.mediaSession.setActionHandler('nexttrack',function(){Player.next()});"+
     "navigator.mediaSession.setActionHandler('previoustrack',function(){Player.prev()});}}catch(e){}})();",null);
    savePreview();
   }
   public void onReceivedError(WebView w,WebResourceRequest r,WebResourceError e){
    if(r.isForMainFrame())showOffline();
   }
  });
  root.addView(web,new FrameLayout.LayoutParams(-1,-1));setContentView(root);
  if(b!=null)web.restoreState(b);else web.loadUrl(url);
 }
 void savePreview(){
  long now=System.currentTimeMillis();if(now-lastSave<15000)return;lastSave=now;
  try{File dir=new File(getFilesDir(),"preview");dir.mkdirs();
   web.saveWebArchive(new File(dir,"preview.mht").getAbsolutePath());
   // screenshot preview
   web.postDelayed(()->{try{Bitmap bmp=Bitmap.createBitmap(Math.max(1,web.getWidth()/2),Math.max(1,web.getHeight()/2),Bitmap.Config.ARGB_8888);
    Canvas cv=new Canvas(bmp);cv.scale(0.5f,0.5f);web.draw(cv);
    try(var o=new FileOutputStream(new File(dir,"preview.png"))){bmp.compress(Bitmap.CompressFormat.PNG,90,o);}
   }catch(Exception ignored){}},1200);
  }catch(Exception ignored){}
 }
 void showOffline(){
  if(offlineShown)return;offlineShown=true;
  File mht=new File(getFilesDir(),"preview/preview.mht");
  File png=new File(getFilesDir(),"preview/preview.png");
  if(mht.exists()&&mht.length()>0){web.loadUrl("file://"+mht.getAbsolutePath());return;}
  String img=png.exists()?"<img src='file://"+png.getAbsolutePath()+"' style='width:100%;border-radius:24px'>":"";
  web.loadDataWithBaseURL(null,"<html><meta name='viewport' content='width=device-width'><body style='font-family:sans-serif;background:white;margin:0;padding:0'>"+img+"</body></html>","text/html","UTF-8",null);
 }
 protected void onActivityResult(int req,int res,Intent data){
  if(req==42&&fileCb!=null){Uri[] r=null;
   if(res==RESULT_OK&&data!=null){if(data.getClipData()!=null){r=new Uri[data.getClipData().getItemCount()];for(int i=0;i<r.length;i++)r[i]=data.getClipData().getItemAt(i).getUri();}
    else if(data.getData()!=null)r=new Uri[]{data.getData()};}
   fileCb.onReceiveValue(r);fileCb=null;}
 }
 public void onBackPressed(){if(slug.equals("music")&&musicPlaying){moveTaskToBack(true);return;}if(web.canGoBack()&&!offlineShown)web.goBack();else super.onBackPressed();}
 protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);web.saveState(b);}
 protected void onPause(){super.onPause();CookieManager.getInstance().flush();
  if(slug.equals("music")){web.resumeTimers();web.onResume();}}
 protected void onDestroy(){if(slug.equals("music")&&!musicPlaying)stopService(new Intent(this,MusicService.class));super.onDestroy();}
}
