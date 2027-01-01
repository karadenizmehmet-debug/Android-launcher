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
sh(f'cmd notification allow_listener {S}/.MedyaErisimi')
ac();time.sleep(8);k(19);odak();g('hava-odak');k(23);time.sleep(1);g('hava');odak();k(22,22,22,22);g('hava-kaydir');k(4);time.sleep(1);odak()
k(20);k(22,22,22,22);odak();k(23);time.sleep(1);g('liste');odak();k(19);odak();k(23);time.sleep(9);odak();g('radyolar')
k(23,20,23,20,23);time.sleep(5);g('radyo-secili')
k(4);time.sleep(1);k(4);time.sleep(1);odak();g('ana');k(21);odak();k(21,21);odak();k(23);time.sleep(9);med('calma');g('caliyor');odak()
k(19);odak();k(22,22,22,22);odak();k(23);time.sleep(8);med('sonraki');odak();g('sonraki')
k(21,23);time.sleep(2);med('duraklat');g('durdu');k(23);time.sleep(7);med('devam')
sh('am start -a android.settings.SETTINGS');time.sleep(5);med('baska ekran');ac();time.sleep(3)
bas('Arka plan');g('serit');bas('Boşta ekranı');g('bosta-ayar');bas('Şimdi göster');time.sleep(3);g('bosta');k(24);time.sleep(1);g('bosta-ses');k(22);time.sleep(1);g('bosta-cikis');odak()
k(19);k(22);k(21,21,21,21);odak();k(23);time.sleep(2);med('kapat');g('kapandi')
bas('Uygulama ekle');bas('Radyo ekle');time.sleep(4);bas('Radyo ara');time.sleep(2);g('ara');sh('input text power');time.sleep(1);g('ara-yazi');sh('input keyevent 66');time.sleep(7);g('ara-sonuc');odak()
