import subprocess,time,re,os,struct
A='com.karadeniz.sadeev';no=0
def sh(c,**k): return subprocess.run(['adb','shell',c],capture_output=True,text=True,**k).stdout
def k(*x):
    for i in x: sh(f'input keyevent {i}');time.sleep(.5)
def g(ad):
    global no;no+=1;time.sleep(1.5)
    open(f'cikti/{no:02d}-{ad}.png','wb').write(subprocess.run(['adb','exec-out','screencap','-p'],capture_output=True).stdout)
def dok():
    for _ in range(4):
        sh('uiautomator dump /sdcard/u.xml');x=sh('cat /sdcard/u.xml')
        if '<node' in x:return x
        time.sleep(1)
    return ''
def bas(yazi,uzun=False):
    x=dok()
    for n in re.findall(r'<node [^>]*>',x):
        t=re.search(r' text="([^"]*)"',n)[1].replace('&apos;',"'");c=re.search(r'content-desc="([^"]*)"',n)[1]
        if t.startswith(yazi) or c.startswith(yazi):
            a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n)[1])));X,Y=(a[0]+a[2])//2,(a[1]+a[3])//2
            sh(f'input swipe {X} {Y} {X} {Y} 900' if uzun else f'input tap {X} {Y}');time.sleep(1);print('tamam',yazi);return
    print('YOK',yazi,re.findall(r' text="([^"]+)"',x))
def ac(): sh(f'am start -n {A}/.MainActivity');time.sleep(4)
def yaz(p):
    for c in p:k(7+int(c))
    time.sleep(.6)
sh('settings put global window_animation_scale 1')

def odak():
    x=dok();n=[q for q in re.findall(r'<node [^>]*>',x) if 'focused="true"' in q]
    print('odak',[(re.search(r'content-desc="([^"]*)"',q)[1],re.search(r' text="([^"]*)"',q)[1]) for q in n])
S='com.karadeniz.sadeev'


P='/data/local/tmp/'
subprocess.run(['adb','push','app/src/main/res/drawable-nodpi/duvar_gol.jpg',P+'a.jpg']);subprocess.run(['adb','push','app/src/main/res/drawable-nodpi/duvar_kumul.jpg',P+'b.jpg'])
ac();time.sleep(6)
bas('Arka plan');bas('Telefondan gönder');time.sleep(2)
u=re.search(r'http://([\d.]+):(\d+)/(\w+)',dok())
for f in 'ab':
    n=sh(f'stat -c %s {P}{f}.jpg').strip()
    print(sh(f"(printf 'POST /{u[3]}/yukle HTTP/1.1\\r\\nContent-Length: {n}\\r\\n\\r\\n'; cat {P}{f}.jpg; sleep 4) | nc {u[1]} {u[2]} | head -1"))

g('geldi');bas('Bitti');time.sleep(1)
bas('Hazır olanlar');bas('Kutup',True);g('secim');bas('Deniz');bas('Yıldızlı');bas('Yıldızlı');g('iki-secili')
bas('Yüklenenler');bas('28 Aralık');g('yuklenen-secili')
k(4);k(4);time.sleep(1);g('sure');bas('1 dakika');g('sure2');k(4,4);time.sleep(1);g('serit')
bas('Yüklenenler');bas('28 Aralık',True);g('foto-menu');k(4,4);k(4,4);time.sleep(1);g('ana')
print(sh('dumpsys activity activities | grep -i mResumed'))
# kumandayla uzun basış
ac();k(21);k(21,21);k(19);k(22,22,22);odak()
for q in range(4):
    if 'content-desc="Arka plan" checkable="false" checked="false" clickable="true" enabled="true" focusable="true" focused="true"' in dok(): break
    k(21);odak()
k(23);time.sleep(1);odak();sh('input keyevent --longpress 23');time.sleep(1);odak();g('kumanda-secim');k(22,23);g('kumanda-secim2');k(4);time.sleep(1);g('bitti');k(4);time.sleep(1)
for q in range(4):
    g(f'sira{q}');time.sleep(60)
