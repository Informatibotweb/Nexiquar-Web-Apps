package app.nexiquar.webapp;
import android.app.*; import android.content.*; import android.graphics.*; import android.graphics.drawable.*; import android.net.*; import android.os.*; import android.view.*; import android.webkit.*; import android.widget.*;
import java.io.*; import java.util.*;
public class MainActivity extends Activity {
 String name="Nexiquar",url="https://nexiquar.netlify.app"; int c1=0xFF7C3AED,c2=0xFF0891B2;
 WebView web; TextView status; ValueCallback<Uri[]> fileCb; boolean offlineShown=false; long lastSave=0;
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable glass(int a,int r){GradientDrawable d=new GradientDrawable();d.setColor(Color.argb(a,255,255,255));d.setCornerRadius(dp(r));d.setStroke(dp(1),Color.argb(200,255,255,255));return d;}
 protected void onCreate(Bundle b){super.onCreate(b);
  try{Properties p=new Properties();try(var in=getAssets().open("app.properties")){p.load(in);}
   name=p.getProperty("name",name);url=p.getProperty("url",url);
   c1=Color.parseColor(p.getProperty("c1","#7C3AED"));c2=Color.parseColor(p.getProperty("c2","#0891B2"));}catch(Exception ignored){}
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);
  root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{c1,c2}));
  // barra vetro
  LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(dp(14),dp(10),dp(10),dp(10));bar.setBackground(glass(70,26));
  LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-1,-2);bl.setMargins(dp(10),dp(10),dp(10),dp(6));bar.setLayoutParams(bl);
  ImageView iv=new ImageView(this);try(var in=getAssets().open("icon.png")){iv.setImageBitmap(BitmapFactory.decodeStream(in));}catch(Exception ignored){}
  bar.addView(iv,new LinearLayout.LayoutParams(dp(38),dp(38)));
  LinearLayout texts=new LinearLayout(this);texts.setOrientation(1);texts.setPadding(dp(10),0,0,0);
  TextView t=new TextView(this);t.setText(name);t.setTextColor(Color.WHITE);t.setTextSize(18);t.setTypeface(Typeface.DEFAULT_BOLD);texts.addView(t);
  status=new TextView(this);status.setText("Caricamento…");status.setTextColor(Color.argb(220,255,255,255));status.setTextSize(12);texts.addView(status);
  bar.addView(texts,new LinearLayout.LayoutParams(0,-2,1));
  Button reload=new Button(this);reload.setText("↻");reload.setTextColor(Color.WHITE);reload.setBackground(glass(110,20));
  reload.setOnClickListener(v->{offlineShown=false;status.setText("Ricarico…");web.loadUrl(url);});bar.addView(reload);
  root.addView(bar);
  web=new WebView(this);
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setDatabaseEnabled(true);
  s.setCacheMode(WebSettings.LOAD_DEFAULT);s.setMediaPlaybackRequiresUserGesture(false);
  s.setAllowFileAccess(true);s.setLoadWithOverviewMode(true);s.setUseWideViewPort(true);
  s.setUserAgentString(s.getUserAgentString()+" NexiquarWebApp/1.0");
  CookieManager.getInstance().setAcceptCookie(true);CookieManager.getInstance().setAcceptThirdPartyCookies(web,true);
  web.setWebChromeClient(new WebChromeClient(){
   public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams fp){
    fileCb=cb;try{startActivityForResult(fp.createIntent(),42);return true;}catch(Exception e){fileCb=null;return false;}}
   public void onProgressChanged(WebView w,int pr){if(pr<100)status.setText("Caricamento "+pr+"%");}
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
    status.setText("Online · preview salvata per offline");
    savePreview();
   }
   public void onReceivedError(WebView w,WebResourceRequest r,WebResourceError e){
    if(r.isForMainFrame())showOffline();
   }
  });
  LinearLayout.LayoutParams wl=new LinearLayout.LayoutParams(-1,0,1);wl.setMargins(dp(10),0,dp(10),dp(10));
  web.setBackground(glass(255,26));web.setClipToOutline(true);
  root.addView(web,wl);setContentView(root);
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
  status.setText("📴 Offline · preview salvata");
  if(mht.exists()&&mht.length()>0){web.loadUrl("file://"+mht.getAbsolutePath());return;}
  String img=png.exists()?"<img src='file://"+png.getAbsolutePath()+"' style='width:100%;border-radius:24px'>":"";
  web.loadDataWithBaseURL(null,"<html><meta name='viewport' content='width=device-width'><body style='font-family:sans-serif;background:linear-gradient(135deg,#7C3AED,#0891B2);color:white;padding:24px'><h1>📴 Sei offline</h1><p>"+name+" si vede in preview. L'app risponde quando torna internet.</p>"+img+"</body></html>","text/html","UTF-8",null);
 }
 protected void onActivityResult(int req,int res,Intent data){
  if(req==42&&fileCb!=null){Uri[] r=null;
   if(res==RESULT_OK&&data!=null){if(data.getClipData()!=null){r=new Uri[data.getClipData().getItemCount()];for(int i=0;i<r.length;i++)r[i]=data.getClipData().getItemAt(i).getUri();}
    else if(data.getData()!=null)r=new Uri[]{data.getData()};}
   fileCb.onReceiveValue(r);fileCb=null;}
 }
 public void onBackPressed(){if(web.canGoBack()&&!offlineShown)web.goBack();else super.onBackPressed();}
 protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);web.saveState(b);}
 protected void onPause(){super.onPause();CookieManager.getInstance().flush();}
}
