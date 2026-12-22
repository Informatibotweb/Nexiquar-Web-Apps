package app.nexiquar.webapp;
import javax.swing.*; import java.awt.*; import java.io.*; import java.net.*; import java.nio.file.*; import java.time.*; import java.time.format.*; import java.util.*;
public class Main {
 static String name="Nexiquar",url="https://nexiquar.netlify.app",slug="nexiquar";
 static Color c1=new Color(124,58,237),c2=new Color(8,145,178);
 static JLabel status; static JEditorPane pane; static Path cache;
 public static void main(String[] a)throws Exception{
  if(a.length>0)slug=a[0];
  try(var in=Main.class.getResourceAsStream("/apps/"+slug+".properties")){if(in!=null){Properties p=new Properties();p.load(in);
   name=p.getProperty("name",name);url=p.getProperty("url",url);
   c1=Color.decode(p.getProperty("c1","#7C3AED"));c2=Color.decode(p.getProperty("c2","#0891B2"));}}
  cache=Path.of(System.getProperty("user.home"),".nexiquar-web-apps",slug);Files.createDirectories(cache);
  SwingUtilities.invokeLater(Main::ui);
 }
 static JPanel glassPanel(int alpha,int r){return new JPanel(){protected void paintComponent(Graphics g){Graphics2D g2=(Graphics2D)g;g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
  g2.setColor(new Color(255,255,255,alpha));g2.fillRoundRect(0,0,getWidth(),getHeight(),r,r);
  g2.setColor(new Color(255,255,255,190));g2.drawRoundRect(1,1,getWidth()-3,getHeight()-3,r,r);
  g2.setColor(new Color(255,255,255,70));g2.fillRoundRect(8,6,getWidth()-16,Math.max(18,getHeight()/4),r,r);}};}
 static void ui(){
  JFrame f=new JFrame(name+" — Nexiquar");f.setDefaultCloseOperation(3);f.setSize(980,700);f.setLocationRelativeTo(null);
  try(var in=Main.class.getResourceAsStream("/assets/"+slug+".png")){if(in!=null)f.setIconImage(new ImageIcon(in.readAllBytes()).getImage());}catch(Exception ignored){}
  JPanel root=new JPanel(new BorderLayout(10,10)){protected void paintComponent(Graphics g){Graphics2D g2=(Graphics2D)g;
   g2.setPaint(new GradientPaint(0,0,c1,getWidth(),getHeight(),c2));g2.fillRect(0,0,getWidth(),getHeight());
   g2.setColor(new Color(255,255,255,45));g2.fillOval(-140,-180,520,360);g2.fillOval(getWidth()-320,getHeight()-240,520,360);}};
  root.setBorder(BorderFactory.createEmptyBorder(14,14,14,14));
  JPanel bar=glassPanel(70,30);bar.setOpaque(false);bar.setLayout(new BorderLayout(12,0));bar.setBorder(BorderFactory.createEmptyBorder(12,16,12,16));
  try(var in=Main.class.getResourceAsStream("/assets/"+slug+".png")){if(in!=null){ImageIcon ic=new ImageIcon(in.readAllBytes());bar.add(new JLabel(new ImageIcon(ic.getImage().getScaledInstance(56,56,Image.SCALE_SMOOTH))),BorderLayout.WEST);}}catch(Exception ignored){}
  JLabel title=new JLabel("<html><b style='font-size:20px'>"+name+"</b><br><small>"+url+"</small></html>");title.setForeground(Color.WHITE);bar.add(title,BorderLayout.CENTER);
  JPanel btns=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,8));btns.setOpaque(false);
  JButton open=new JButton("Apri app nel browser");open.setFont(new Font("SansSerif",Font.BOLD,14));
  open.addActionListener(e->{try{Desktop.getDesktop().browse(URI.create(url));}catch(Exception ex){status.setText("Errore: "+ex.getMessage());}});
  JButton refresh=new JButton("↻ Aggiorna preview");refresh.addActionListener(e->fetch());
  btns.add(refresh);btns.add(open);bar.add(btns,BorderLayout.EAST);
  root.add(bar,BorderLayout.NORTH);
  JPanel card=glassPanel(235,30);card.setOpaque(false);card.setLayout(new BorderLayout());card.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));
  pane=new JEditorPane();pane.setEditable(false);pane.setContentType("text/html");
  JScrollPane sp=new JScrollPane(pane);sp.setBorder(null);card.add(sp,BorderLayout.CENTER);
  root.add(card,BorderLayout.CENTER);
  status=new JLabel("Preview offline pronta · aggiorno…");status.setForeground(Color.WHITE);status.setFont(new Font("SansSerif",Font.BOLD,13));
  root.add(status,BorderLayout.SOUTH);
  f.setContentPane(root);f.setVisible(true);
  showCache();fetch();
 }
 static void showCache(){
  Path html=cache.resolve("preview.html");
  if(Files.exists(html)){try{pane.setText(Files.readString(html));pane.setCaretPosition(0);
   status.setText("📴 Preview salvata "+DateTimeFormatter.ofPattern("dd/MM HH:mm").format(LocalDateTime.ofInstant(Files.getLastModifiedTime(html).toInstant(),ZoneId.systemDefault()))+" · aggiorno…");return;}catch(Exception ignored){}}
  pane.setText("<html><body style='font-family:sans-serif;padding:24px'><h1>"+name+"</h1><p>Carico la preview… Offline vedrai qui la pagina salvata.</p></body></html>");
 }
 static void fetch(){
  new Thread(()->{try{
   HttpURLConnection c=(HttpURLConnection)URI.create(url).toURL().openConnection();
   c.setRequestProperty("User-Agent","NexiquarWebApp/1.0");c.setConnectTimeout(8000);c.setReadTimeout(12000);
   String html;try(var in=c.getInputStream()){html=new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);}
   String tmp=html.replaceAll("(?is)<script.*?</script>","").replaceAll("(?is)<style.*?</style>","");
   if(!tmp.toLowerCase().contains("<base"))tmp=tmp.replaceFirst("(?i)<head>","<head><base href='"+url+"'>");
   final String clean=tmp;
   Files.writeString(cache.resolve("preview.html"),clean);
   SwingUtilities.invokeLater(()->{pane.setText(clean);pane.setCaretPosition(0);status.setText("Online · preview salvata per offline · Apri app nel browser per usarla intera");});
  }catch(Exception e){SwingUtilities.invokeLater(()->status.setText("📴 Offline · vedi la preview salvata, l'app risponde quando torna internet"));}}).start();
 }
}
