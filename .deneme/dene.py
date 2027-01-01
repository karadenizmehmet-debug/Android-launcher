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










def iz(ad): g(ad);print(ad,re.findall(r' text="([^"]+)"',dok())[:14])
ac();time.sleep(8);odak();iz('ana');k(19);odak();k(23);time.sleep(6);iz('radyolar');k(23);time.sleep(12);iz('caliyor');odak();med('radyo')
k(4);bas('Saatlik hava');iz('tahmin');k(4)
bas('Kaynak');iz('kaynak');k(4)
bas('Ayarlar');iz('ayarlar');bas('Kutucuk boyutu');bas('Kutucuk boyutu');bas('Kutucuk boyutu');k(4)
bas('Arka plan');bas('Vadi');bas('Yüklenenler');iz('yuklenen');k(4);k(4)
bas('Arka plan');bas('Sırayla');iz('sira');k(4);k(4);k(4)
k(20);odak();bas('Ekle');iz('ekle');bas('+ Satır');bas('Satır ekle');k(4);time.sleep(1);iz('satir2');k(19);odak();k(20);odak()
k(19);bas('Play Store',True);bas('Google Play Store',True);iz('menu');bas('PIN ile');k(8,8,8,8);time.sleep(1);k(8,8,8,8);time.sleep(1);iz('kilit')
bas('Google Play Store');iz('pin');k(8,8,8,8);time.sleep(4);g('acildi');k(3);ac()
bas('Arka plan');bas('Telefondan');iz('qr');k(4);k(4)
bas('Ayarlar');bas('Boşta');bas('Şimdi');time.sleep(2);g('bosta');k(4);time.sleep(1);iz('donus');odak()
print('COKME',sh('logcat -d | grep -A12 "FATAL EXCEPTION"'))
