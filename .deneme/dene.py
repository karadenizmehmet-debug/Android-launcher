import urllib.request,urllib.parse,json,io,subprocess,time
import sys;print(subprocess.run([sys.executable,'-m','pip','install','-q','--break-system-packages','--target','/tmp/pil','pillow'],capture_output=True,text=True).stderr[-300:]);sys.path.insert(0,'/tmp/pil')
from PIL import Image
Image.MAX_IMAGE_PIXELS=None
UA={'User-Agent':'KLauncherBuild/1.0 (https://github.com/karadenizmehmet-debug/Android-launcher)'}
L={
'mona':['Mona Lisa, by Leonardo da Vinci, from C2RMF retouched.jpg'],
'yildizli':['Van Gogh - Starry Night - Google Art Project.jpg'],
'inci':['1665 Girl with a Pearl Earring.jpg','Meisje met de parel.jpg','Johannes Vermeer (1632-1675) - The Girl With The Pearl Earring (1665).jpg'],
'ciglik':['Edvard Munch, 1893, The Scream, oil, tempera and pastel on cardboard, 91 x 73 cm, National Gallery of Norway.jpg','The Scream.jpg'],
'dalga':['Tsunami by hokusai 19th century.jpg','Great Wave off Kanagawa2.jpg'],
'opucuk':['The Kiss - Gustav Klimt - Google Cultural Institute.jpg','Gustav Klimt 016.jpg'],
'gece':['The Night Watch - HD.jpg','La ronda de noche, por Rembrandt van Rijn.jpg'],
'yemek':['The Last Supper - Leonardo Da Vinci - High Resolution 32x16.jpg','Última Cena - Da Vinci 5.jpg','Leonardo da Vinci (1452-1519) - The Last Supper (1495-1498).jpg'],
'izlenim':['Monet - Impression, Sunrise.jpg','Claude Monet, Impression, soleil levant.jpg'],
'kaplumbaga':['Osman Hamdi Bey - The Tortoise Trainer - Google Art Project.jpg','Osman Hamdi Bey - The Tortoise Trainer - WGA.jpg','The Tortoise Trainer (Kaplumbağa Terbiyecisi) by Osman Hamdi Bey (1906).jpg'],
}
def al(u):
    for i in range(4):
        try: return urllib.request.urlopen(urllib.request.Request(u,headers=UA),timeout=180).read()
        except Exception as e: h=e;time.sleep(6*(i+1))
    raise h
def api(**q):
    q.update(action='query',format='json',formatversion=2);return json.loads(al('https://commons.wikimedia.org/w/api.php?'+urllib.parse.urlencode(q)))
for k,ad in L.items():
    ok=False
    for a in ad:
        try:
            p=api(titles='File:'+a,prop='imageinfo',iiprop='url|size|extmetadata',iiurlwidth=3840)['query']['pages'][0]
            if 'imageinfo' not in p: print(k,'yok',a);continue
            i=p['imageinfo'][0];m=i['extmetadata'];u=i['thumburl'] if i['width']>3840 else i['url']
            im=Image.open(io.BytesIO(al(u))).convert('RGB');im.thumbnail((2600,2600),Image.LANCZOS);im.save(f'cikti/{k}.png.jpg',quality=95)
            print(k,i['width'],i['height'],im.size,m.get('LicenseShortName',{}).get('value'),'|',a,flush=True);ok=True;break
        except Exception as e: print(k,a,repr(e),flush=True)
    if not ok:
        r=api(list='search',srnamespace=6,srlimit=8,srsearch={'kaplumbaga':'Osman Hamdi Bey Tortoise Trainer','yemek':'Last Supper Leonardo da Vinci','inci':'Girl with a Pearl Earring Vermeer','izlenim':'Monet Impression Sunrise'}.get(k,k+' painting'));print([x['title'] for x in r['query']['search']])
