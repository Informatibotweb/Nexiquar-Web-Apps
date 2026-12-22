#!/usr/bin/env python3
import os,pathlib,shutil,subprocess,tarfile,zipfile,hashlib,json
from PIL import Image
ROOT=pathlib.Path(__file__).resolve().parent.parent;WS=ROOT.parent
OUT=WS/'your_files'/'nexiquar-web-apps';BUILD=ROOT/'build';VERSION='1.0.5'
APPS=json.loads((ROOT/'apps.json').read_text())
JDK=pathlib.Path.home()/'tools'/'jdk17'/'bin';SDK=pathlib.Path.home()/'tools'/'android-sdk';BT=SDK/'build-tools'/'35.0.0';AJ=SDK/'platforms'/'android-35'/'android.jar'
def run(c):
 print('+',' '.join(map(str,c)));env=dict(os.environ);env['JAVA_HOME']=str(JDK.parent);env['PATH']=str(JDK)+os.pathsep+env.get('PATH','')
 subprocess.run([str(x) for x in c],check=True,env=env)
def jre(name):
 base=WS/'nexiquar-drive-app'/'build'/'jre'/name;return [p for p in base.iterdir() if p.is_dir()][0]

def adaptive(logo,canvas):
 from PIL import ImageFilter
 # sfondo: logo ingrandito e sfocato, continua i colori fino ai bordi della maschera
 bg=logo.resize((int(canvas*1.25),int(canvas*1.25))).filter(ImageFilter.GaussianBlur(canvas*0.06))
 bg=bg.crop(((bg.width-canvas)//2,(bg.height-canvas)//2,(bg.width+canvas)//2,(bg.height+canvas)//2)).convert('RGBA')
 # foreground: logo intero dentro la safe zone 66/108, niente crop/zoom
 fg=Image.new('RGBA',(canvas,canvas),(0,0,0,0));art=logo.resize((int(canvas*0.64),int(canvas*0.64)))
 fg.alpha_composite(art,((canvas-art.width)//2,(canvas-art.height)//2))
 return bg,fg
def props(a):return f"name={a['name']}\nslug={a['slug']}\nurl={a['url']}\nc1=#{a['c1'][0]:02X}{a['c1'][1]:02X}{a['c1'][2]:02X}\nc2=#{a['c2'][0]:02X}{a['c2'][1]:02X}{a['c2'][2]:02X}\n"
def main():
 if BUILD.exists():shutil.rmtree(BUILD)
 BUILD.mkdir(parents=True);OUT.mkdir(parents=True,exist_ok=True)
 # desktop jar
 cls=BUILD/'classes';cls.mkdir();run([JDK/'javac','-encoding','UTF-8','-d',cls,ROOT/'desktop'/'Main.java'])
 jar_dir=BUILD/'jar';shutil.copytree(cls,jar_dir);shutil.copytree(ROOT/'assets',jar_dir/'assets')
 (jar_dir/'apps').mkdir()
 for a in APPS:(jar_dir/'apps'/(a['slug']+'.properties')).write_text(props(a))
 mf=BUILD/'MANIFEST.MF';mf.write_text('Main-Class: app.nexiquar.webapp.Main\n')
 jar=BUILD/'nexiquar-web-apps.jar';run([JDK/'jar','--create','--file',jar,'--manifest',mf,'-C',jar_dir,'.'])
 # linux stage all apps
 stage=BUILD/'linux'/'Nexiquar-Web-Apps';stage.mkdir(parents=True)
 shutil.copytree(jre('linux-x64'),stage/'runtime',symlinks=True);shutil.copy(jar,stage/'nexiquar-web-apps.jar')
 shutil.copytree(ROOT/'assets',stage/'icons')
 for a in APPS:
  sh=stage/f"nexiquar-{a['slug']}";sh.write_text(f'#!/bin/sh\nSELF="$(readlink -f "$0" 2>/dev/null || echo "$0")"\nDIR="$(CDPATH= cd -- "$(dirname -- "$SELF")" && pwd)"\nexec "$DIR/runtime/bin/java" -jar "$DIR/nexiquar-web-apps.jar" {a["slug"]} "$@"\n');sh.chmod(0o755)
 (stage/'install.sh').write_text('#!/bin/sh\nset -e\nSRC="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"\nDEST="$HOME/.local/opt/nexiquar-web-apps"\nmkdir -p "$DEST" "$HOME/.local/share/applications" "$HOME/.local/share/icons/hicolor/512x512/apps"\ncp -r "$SRC/." "$DEST/"\nfor d in "$DEST"/desktop/*.desktop; do sed "s|/opt/nexiquar-web-apps|$DEST|g" "$d" > "$HOME/.local/share/applications/$(basename "$d")"; done\ncp "$DEST"/icons/*.png "$HOME/.local/share/icons/hicolor/512x512/apps/" 2>/dev/null || true\nchmod 755 "$DEST"/nexiquar-* "$DEST/runtime/bin/java"\necho Installate le app Nexiquar nel menu\n');(stage/'install.sh').chmod(0o755)
 (stage/'desktop').mkdir()
 for a in APPS:
  (stage/'desktop'/f"nexiquar-{a['slug']}.desktop").write_text(f"[Desktop Entry]\nType=Application\nName={a['name']}\nComment={a['desc']}\nExec=/opt/nexiquar-web-apps/nexiquar-{a['slug']}\nIcon=nexiquar-{a['slug']}\nTerminal=false\nCategories=Network;\n")
 with tarfile.open(OUT/f'Nexiquar-Web-Apps-{VERSION}-Linux-x64.tar.gz','w:gz') as t:t.add(stage,arcname='Nexiquar-Web-Apps')
 # deb
 deb=BUILD/'deb';opt=deb/'opt'/'nexiquar-web-apps';shutil.copytree(stage,opt)
 appsdir=deb/'usr'/'share'/'applications';appsdir.mkdir(parents=True)
 icons=deb/'usr'/'share'/'icons'/'hicolor'/'512x512'/'apps';icons.mkdir(parents=True)
 (deb/'usr'/'local'/'bin').mkdir(parents=True)
 for a in APPS:
  shutil.copy(stage/'desktop'/f"nexiquar-{a['slug']}.desktop",appsdir/f"nexiquar-{a['slug']}.desktop")
  shutil.copy(ROOT/'assets'/(a['slug']+'.png'),icons/f"nexiquar-{a['slug']}.png")
  os.symlink(f"/opt/nexiquar-web-apps/nexiquar-{a['slug']}",deb/'usr'/'local'/'bin'/f"nexiquar-{a['slug']}")
 (deb/'DEBIAN').mkdir();kb=sum(p.stat().st_size for p in deb.rglob('*') if p.is_file() and not p.is_symlink())//1024
 (deb/'DEBIAN'/'control').write_text(f'Package: nexiquar-web-apps\nVersion: {VERSION}\nSection: web\nPriority: optional\nArchitecture: amd64\nInstalled-Size: {kb}\nMaintainer: Nexiquar\nDescription: App browser siti Nexiquar\n Orbli LinkLoopChat Nexiquar TV e tutta la suite, con preview offline.\n')
 for p in deb.rglob('*'):
  if p.is_symlink():continue
  p.chmod(0o755 if p.is_dir() or os.access(p,os.X_OK) else 0o644)
 run(['dpkg-deb','--build','--root-owner-group',deb,OUT/f'Nexiquar-Web-Apps-{VERSION}-Linux-x64.deb'])
 # windows
 wst=BUILD/'windows'/'Nexiquar-Web-Apps';wst.mkdir(parents=True)
 shutil.copytree(jre('windows-x64'),wst/'runtime',symlinks=True);shutil.copy(jar,wst/'nexiquar-web-apps.jar');shutil.copytree(ROOT/'assets',wst/'icons')
 for a in APPS:
  (wst/(a['name'].replace(' ','')+'.bat')).write_text(f'@echo off\r\nstart "" "%~dp0runtime\\bin\\javaw.exe" -jar "%~dp0nexiquar-web-apps.jar" {a["slug"]}\r\n')
 (wst/'LEGGIMI.txt').write_text('App browser Nexiquar per Windows\r\nDoppio clic sul .bat dell app (Orbli, NexiquarTV...). Runtime incluso.\r\n')
 with zipfile.ZipFile(OUT/f'Nexiquar-Web-Apps-{VERSION}-Windows-x64.zip','w',zipfile.ZIP_DEFLATED) as z:
  for p in wst.rglob('*'):
   if p.is_file():z.write(p,p.relative_to(wst.parent))
 # macos both
 for label,jname in [('AppleSilicon','mac-aarch64'),('Intel','mac-x64')]:
  mst=BUILD/f'mac-{label}'/'Nexiquar-Web-Apps';mst.mkdir(parents=True)
  shutil.copytree(jre(jname),mst/'runtime',symlinks=True);shutil.copy(jar,mst/'nexiquar-web-apps.jar')
  for a in APPS:
   app=mst/(a['name']+'.app')/'Contents';(app/'MacOS').mkdir(parents=True);(app/'Resources').mkdir(parents=True)
   shutil.copy(ROOT/'assets'/(a['slug']+'.png'),app/'Resources'/'icon.png')
   (app/'Info.plist').write_text(f'<?xml version="1.0" encoding="UTF-8"?>\n<plist version="1.0"><dict><key>CFBundleName</key><string>{a["name"]}</string><key>CFBundleDisplayName</key><string>{a["name"]}</string><key>CFBundleIdentifier</key><string>{a["pkg"]}</string><key>CFBundleVersion</key><string>{VERSION}</string><key>CFBundleExecutable</key><string>run</string><key>CFBundleIconFile</key><string>icon</string></dict></plist>\n')
   runsh=app/'MacOS'/'run';runsh.write_text(f'#!/bin/sh\nDIR="$(CDPATH= cd -- "$(dirname -- "$0")/../../.." && pwd)"\nexec "$DIR/runtime/bin/java" -jar "$DIR/nexiquar-web-apps.jar" {a["slug"]}\n');runsh.chmod(0o755)
  (mst/'LEGGIMI.txt').write_text('App browser Nexiquar per macOS\nTieni la cartella unita: runtime + app. Tasto destro > Apri la prima volta (non firmate).\n')
  with zipfile.ZipFile(OUT/f'Nexiquar-Web-Apps-{VERSION}-macOS-{label}.zip','w',zipfile.ZIP_DEFLATED) as z:
   for p in mst.rglob('*'):
    if p.is_file() or p.is_symlink():z.write(p,p.relative_to(mst.parent))
 # android one APK per site
 out=BUILD/'android';out.mkdir();cls2=out/'classes';cls2.mkdir()
 run([JDK/'javac','-encoding','UTF-8','-cp',AJ,'-d',cls2,ROOT/'android'/'MainActivity.java',ROOT/'android'/'MusicService.java'])
 cjar=out/'classes.jar';run([JDK/'jar','--create','--file',cjar,'-C',cls2,'.'])
 run([BT/'d8','--lib',AJ,'--min-api','26','--output',out,cjar])
 ks=WS/'nexiquar-drive-app'/'build'/'nexiquar-drive.keystore'
 for a in APPS:
  adir=out/a['slug'];adir.mkdir();res=adir/'res';logo=Image.open(ROOT/'assets'/(a['slug']+'.png')).convert('RGBA')
  for nm,px in {'mdpi':48,'hdpi':72,'xhdpi':96,'xxhdpi':144,'xxxhdpi':192}.items():
   d=res/f'mipmap-{nm}';d.mkdir(parents=True);canvas=int(px*108/48)
   bg,fg=adaptive(logo,canvas);bg.save(d/'ic_launcher_background.png');fg.save(d/'ic_launcher_foreground.png')
   logo.resize((px,px)).save(d/'ic_launcher.png');logo.resize((px,px)).save(d/'ic_launcher_round.png')
  anyd=res/'mipmap-anydpi-v26';anyd.mkdir(parents=True)
  xml='<?xml version="1.0" encoding="utf-8"?>\n<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android"><background android:drawable="@mipmap/ic_launcher_background"/><foreground android:drawable="@mipmap/ic_launcher_foreground"/></adaptive-icon>\n'
  (anyd/'ic_launcher.xml').write_text(xml);(anyd/'ic_launcher_round.xml').write_text(xml)
  manifest=adir/'AndroidManifest.xml'
  music_perms='''<uses-permission android:name="android.permission.FOREGROUND_SERVICE"/>
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK"/>
<uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>
<uses-permission android:name="android.permission.WAKE_LOCK"/>''' if a['slug']=='music' else ''
  music_svc='<service android:name="app.nexiquar.webapp.MusicService" android:exported="false" android:foregroundServiceType="mediaPlayback"/>' if a['slug']=='music' else ''
  manifest.write_text(f'''<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="{a['pkg']}">
<uses-permission android:name="android.permission.INTERNET"/>
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE"/>
{music_perms}
<application android:label="{a['name']}" android:icon="@mipmap/ic_launcher" android:roundIcon="@mipmap/ic_launcher_round" android:theme="@android:style/Theme.Material.NoActionBar" android:allowBackup="true" android:usesCleartextTraffic="true">
<activity android:name="app.nexiquar.webapp.MainActivity" android:exported="true" android:configChanges="orientation|screenSize|keyboardHidden"><intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter></activity>
{music_svc}\n</application></manifest>''')
  run([BT/'aapt2','compile','--dir',res,'-o',adir/'res.zip'])
  unsigned=adir/'unsigned.apk';run([BT/'aapt2','link','-o',unsigned,'-I',AJ,'--manifest',manifest,'--min-sdk-version','26','--target-sdk-version','35','--version-code','6','--version-name',VERSION,adir/'res.zip'])
  with zipfile.ZipFile(unsigned,'a',zipfile.ZIP_DEFLATED) as z:
   z.write(out/'classes.dex','classes.dex');z.writestr('assets/app.properties',props(a));z.write(ROOT/'assets'/(a['slug']+'.png'),'assets/icon.png')
  aligned=adir/'aligned.apk';run([BT/'zipalign','-f','4',unsigned,aligned])
  apk=OUT/f"{a['name'].replace(' ','')}-{VERSION}-Android.apk"
  run([BT/'apksigner','sign','--ks',ks,'--ks-pass','pass:nexiquar-drive','--key-pass','pass:nexiquar-drive','--out',apk,aligned])
 run([BT/'apksigner','verify','--print-certs',OUT/f'Orbli-{VERSION}-Android.apk'])
 lines=[]
 for p in sorted(OUT.iterdir()):
  if p.is_file() and VERSION in p.name:lines.append(f"{hashlib.sha256(p.read_bytes()).hexdigest()}  {p.name}")
 (OUT/'SHA256SUMS.txt').write_text('\n'.join(lines)+'\n')
 print('\n'.join(lines))
if __name__=='__main__':main()
