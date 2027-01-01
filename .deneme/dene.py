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






def med(ad): print(ad,re.findall(r'state=PlaybackState \{state=(\d)|description=([^\n]*)',sh('dumpsys media_session'))[:4],'acik:',sh('dumpsys activity services com.karadeniz.sadeev | grep -c RadyoCalar').strip())



ac();time.sleep(8);k(22);k(19);odak();k(22);odak();g('kucuk');k(23);time.sleep(9);odak();g('liste')
def metin(): return [t for t in re.findall(r' text="([^"]+)"',dok())]
for q in range(16):
    k(23);time.sleep(9);m=metin()
    for z in ('Çalıyor','Çalmıyor','Bağlanıyor'):
        if z in m and (z!='Çalmıyor' or True):
            for a,b in zip(m,m[1:]):
                if b==z: print(q,a,'->',b)
    if q==2: g('liste-caliyor')
    k(20)
k(19);k(19);k(23);time.sleep(6)
k(4);time.sleep(3);odak();med('kart');g('kart');k(21);odak();g('kapat-odak');k(22,22);odak();g('degistir-odak');k(21);k(23);time.sleep(2);med('duraklat');g('durdu');k(21);k(23);time.sleep(3);odak();med('kapandi');g('kuculdu')
k(23);time.sleep(.3);g('buyuyor');time.sleep(7);med('tekrar');odak();g('buyudu')
k(19);k(22,22,22);odak();k(23);time.sleep(1);g('ayarlar');k(20);k(23);time.sleep(1);g('bosta-ayar');k(4);k(4);time.sleep(1);odak()
print(sh('logcat -d -s radyo | cut -c1-200'))
