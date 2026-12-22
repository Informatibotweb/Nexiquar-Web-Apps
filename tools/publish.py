#!/usr/bin/env python3
import sys,pathlib,base64,json
sys.path.insert(0,str(pathlib.Path.home()/'workspace/custom-connectors/custom.github-releases/bin'))
from gh import req,upload_asset
OWNER='Informatibotweb'
def ensure_repo(name,desc):
 st,j=req('GET',f'https://api.github.com/repos/{OWNER}/{name}')
 if st==200:return j
 st,j=req('POST','https://api.github.com/user/repos',{'name':name,'description':desc,'private':False,'auto_init':True})
 print('create',name,st);assert st in (200,201),j;return j
def put_file(repo,path,content,msg):
 st,j=req('GET',f'https://api.github.com/repos/{OWNER}/{repo}/contents/{path}')
 data={'message':msg,'content':base64.b64encode(content).decode()}
 if st==200 and isinstance(j,dict) and 'sha' in j:data['sha']=j['sha']
 st,j=req('PUT',f'https://api.github.com/repos/{OWNER}/{repo}/contents/{path}',data)
 print('put',repo,path,st);assert st in (200,201),str(j)[:400]
def release(repo,tag,name,body,files):
 st,j=req('GET',f'https://api.github.com/repos/{OWNER}/{repo}/releases/tags/{tag}')
 if st==200:
  rel=j
 else:
  st,j=req('POST',f'https://api.github.com/repos/{OWNER}/{repo}/releases',{'tag_name':tag,'name':name,'body':body,'draft':False,'prerelease':False})
  print('release',repo,tag,st);assert st in (200,201),j;rel=j
 existing={a['name'] for a in rel.get('assets',[])}
 for f in files:
  f=pathlib.Path(f)
  if f.name in existing:print('skip',f.name);continue
  st,j=upload_asset(rel['upload_url'],str(f),f.name)
  print('upload',f.name,st);assert st in (200,201),str(j)[:400]
 st,j=req('GET',f'https://api.github.com/repos/{OWNER}/{repo}/releases/tags/{tag}')
 print(repo,tag,'assets',len(j.get('assets',[])),j.get('html_url'))
 return j
if __name__=='__main__':
 root=pathlib.Path(__file__).resolve().parent.parent;out=pathlib.Path.home()/'workspace/your_files/nexiquar-web-apps'
 ensure_repo('Nexiquar-Web-Apps','App browser per tutti i siti Nexiquar, preview offline')
 for rel in ['README.md','apps.json','android/MainActivity.java','desktop/Main.java','tools/build.py','tools/make_icons.py','tools/publish.py']:
  put_file('Nexiquar-Web-Apps',rel,(root/rel).read_bytes(),'Nexiquar Web Apps 1.0.1 loghi Liquid Composer Orbli TV')
 for p in sorted((root/'assets').glob('*.png')):put_file('Nexiquar-Web-Apps','assets/'+p.name,p.read_bytes(),'Icone app web')
 for p in sorted((root/'basi').glob('*.png')):put_file('Nexiquar-Web-Apps','basi/'+p.name,p.read_bytes(),'Basi loghi Liquid Composer')
 files=[p for p in sorted(out.iterdir()) if p.is_file() and ('1.0.1' in p.name or p.name=='SHA256SUMS.txt')]
 release('Nexiquar-Web-Apps','v1.0.1','Nexiquar Web Apps 1.0.1','App browser per tutti i siti Nexiquar (Orbli, LinkLoopChat, Nexiquar TV, NexiCloud, NexiAgent, Music, Mail, Maps, Meet, Weather, Dev, Docs, Nexiquar). Android APK per sito con preview offline salvata; Linux/Windows/macOS Intel+Apple Silicon con tutte le app e preview offline. Loghi Orbli e Nexiquar TV esportati da Liquid Composer, senza sfondo nero.',files)
 # launcher 1.1.1
 lroot=pathlib.Path.home()/'workspace/nexiquar-suite-launcher';lout=pathlib.Path.home()/'workspace/your_files/nexiquar-suite-launcher'
 for rel in ['desktop/Main.java','android/MainActivity.java','tools/build.py']:
  put_file('Nexiquar-Suite-Launcher',rel,(lroot/rel).read_bytes(),'Launcher 1.1.1 loghi Liquid Composer Orbli TV')
 for p in sorted((lroot/'assets').glob('*.png')):put_file('Nexiquar-Suite-Launcher','assets/'+p.name,p.read_bytes(),'Icone launcher 1.1.1')
 lfiles=[lout/f'Nexiquar-Suite-Launcher-1.1.1-{s}' for s in ['Android.apk','Linux-x64.deb','Linux-x64.tar.gz','Windows-x64.zip']]
 release('Nexiquar-Suite-Launcher','v1.1.1','Nexiquar Suite Launcher 1.1.1','Loghi Orbli e Nexiquar TV esportati da Liquid Composer, senza sfondo nero. App browser installabili e Quar AI nativa.',lfiles)
