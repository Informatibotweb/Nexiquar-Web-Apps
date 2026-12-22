package app.nexiquar.webapp;
import java.io.*; import java.net.*; import java.nio.file.*; import java.util.*;
/**
 * Nexiquar Web Apps (desktop): apre il sito nel motore browser vero del sistema,
 * in finestra "app" senza barra degli indirizzi (Chromium/Chrome/Edge/Brave --app).
 * Prima si usava JEditorPane rimuovendo <style> e <script>: CSS e JS rotti.
 * La preview offline viene salvata in background (HTML completo, non ripulito);
 * se non c'e' rete si apre la copia salvata.
 */
public class Main {
 static String name="Nexiquar",url="https://nexiquar.netlify.app",slug="nexiquar";
 static Path cache;
 public static void main(String[] a)throws Exception{
  if(a.length>0)slug=a[0];
  try(var in=Main.class.getResourceAsStream("/apps/"+slug+".properties")){if(in!=null){Properties p=new Properties();p.load(in);
   name=p.getProperty("name",name);url=p.getProperty("url",url);}}
  cache=Path.of(System.getProperty("user.home"),".nexiquar-web-apps",slug);Files.createDirectories(cache);
  boolean online=reachable();
  String target=online?url:previewUri();
  // salva/aggiorna la preview in background senza bloccare l'apertura
  Thread saver=new Thread(Main::savePreview);saver.setDaemon(true);saver.start();
  if(!launchBrowser(target)){
   // nessun browser trovato: apri col gestore predefinito del sistema
   try{java.awt.Desktop.getDesktop().browse(URI.create(target));}
   catch(Exception e){System.err.println("Nessun browser trovato per aprire "+target);}
  }
  saver.join(15000);
 }
 static String previewUri(){
  Path html=cache.resolve("preview.html");
  return Files.exists(html)?html.toUri().toString():url;
 }
 static boolean reachable(){
  try{HttpURLConnection c=(HttpURLConnection)URI.create(url).toURL().openConnection();
   c.setRequestMethod("HEAD");c.setConnectTimeout(3500);c.setReadTimeout(3500);
   c.setRequestProperty("User-Agent","NexiquarWebApp/1.0.8");
   int code=c.getResponseCode();return code>=200&&code<500;
  }catch(Exception e){return false;}
 }
 static void savePreview(){
  try{HttpURLConnection c=(HttpURLConnection)URI.create(url).toURL().openConnection();
   c.setRequestProperty("User-Agent","NexiquarWebApp/1.0.8");c.setConnectTimeout(8000);c.setReadTimeout(15000);
   String html;try(var in=c.getInputStream()){html=new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);}
   if(!html.toLowerCase().contains("<base"))
    html=html.replaceFirst("(?i)<head>","<head><base href='"+url+"'>");
   Files.writeString(cache.resolve("preview.html"),html);
  }catch(Exception ignored){}
 }
 static String os(){return System.getProperty("os.name","").toLowerCase();}
 static List<String> chromiumCandidates(){
  List<String> out=new ArrayList<>();
  if(os().contains("win")){
   for(String base:new String[]{System.getenv("ProgramFiles"),System.getenv("ProgramFiles(x86)"),System.getenv("LOCALAPPDATA")}){
    if(base==null)continue;
    out.add(base+"\\Microsoft\\Edge\\Application\\msedge.exe");
    out.add(base+"\\Google\\Chrome\\Application\\chrome.exe");
    out.add(base+"\\BraveSoftware\\Brave-Browser\\Application\\brave.exe");
   }
  }else if(os().contains("mac")){
   out.add("/Applications/Google Chrome.app/Contents/MacOS/Google Chrome");
   out.add("/Applications/Microsoft Edge.app/Contents/MacOS/Microsoft Edge");
   out.add("/Applications/Brave Browser.app/Contents/MacOS/Brave Browser");
   out.add("/Applications/Chromium.app/Contents/MacOS/Chromium");
  }else{
   out.addAll(List.of("chromium","chromium-browser","google-chrome","google-chrome-stable",
    "brave-browser","microsoft-edge","microsoft-edge-stable","vivaldi","opera",
    "/usr/bin/chromium","/usr/bin/chromium-browser","/usr/bin/google-chrome",
    "/snap/bin/chromium","/var/lib/flatpak/exports/bin/org.chromium.Chromium",
    "/var/lib/flatpak/exports/bin/com.google.Chrome"));
  }
  return out;
 }
 static boolean launchBrowser(String target){
  Path profile=cache.resolve("browser-profile");
  try{Files.createDirectories(profile);}catch(Exception ignored){}
  for(String exe:chromiumCandidates()){
   try{
    List<String> cmd=new ArrayList<>(List.of(exe,
     "--app="+target,
     "--user-data-dir="+profile,
     "--class=nexiquar-"+slug,
     "--no-first-run","--no-default-browser-check",
     "--window-size=1180,800"));
    new ProcessBuilder(cmd).redirectErrorStream(true)
     .redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
    return true;
   }catch(Exception ignored){}
  }
  // Firefox: profilo dedicato, finestra normale (niente modalita' app)
  for(String exe:new String[]{"firefox","firefox-esr","/usr/bin/firefox",
      "C:\\Program Files\\Mozilla Firefox\\firefox.exe",
      "/Applications/Firefox.app/Contents/MacOS/firefox"}){
   try{
    new ProcessBuilder(exe,"--profile",profile.resolve("firefox").toString(),
     "--new-window",target).redirectErrorStream(true)
     .redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
    return true;
   }catch(Exception ignored){}
  }
  if(os().contains("mac")){
   try{new ProcessBuilder("open","-a","Safari",target).start();return true;}catch(Exception ignored){}
  }
  return false;
 }
}
