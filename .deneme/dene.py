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
sh('mkdir -p /sdcard/Download');print(subprocess.run(['adb','push','/tmp/dik.jpg','/sdcard/Download/dik.jpg'],capture_output=True,text=True).stdout)
sh(f'pm grant {A} android.permission.READ_EXTERNAL_STORAGE');ac();time.sleep(6)
bas('Arka plan');bas('Yüklenenler');bas('Gelen dosyaları');time.sleep(7);k(4);k(4);bas('Arka plan');bas('Yüklenenler');g('yuklu')
x=dok();n=[q for q in re.findall(r'<node [^>]*>',x) if 'content-desc="' in q and 'clickable="true"' in q];print([re.search(r'content-desc="([^"]*)"',q)[1] for q in n][-3:])
a=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]*)"',n[-1])[1])));sh(f'input tap {(a[0]+a[2])//2} {(a[1]+a[3])//2}');time.sleep(3);k(4);k(4);k(4)
bas('Ayarlar');bas('Tablo modu');bas('Şimdi');time.sleep(4);g('dik_ceviz');k(22);k(22);time.sleep(4);g('dik_altin');k(4);k(4);time.sleep(1)
bas('Arka plan');bas('Sırayla');bas('1 dakika');k(4);k(4);k(4)
bas('Ayarlar');bas('Tablo modu')
for _ in range(5): bas('Süre')
g('sure');k(4);k(4);k(4);k(20);t0=time.time();time.sleep(184);g('otomatik');time.sleep(62);g('sirayla');k(23);time.sleep(1);g('donus');odak()
print('COKME',sh('logcat -d | grep -A12 "FATAL EXCEPTION"'))
