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



def ses(ad): print(ad,re.findall(r'state=PlaybackState \{state=(\d)',sh('dumpsys media_session')))
E=f'am start -n {S}/.SahteEkran'

E=f'am start -n {S}/.SahteEkran';U=f'am start -n {S}/.UsttekiEkran'
def on(): print(sh('dumpsys activity activities | grep -iE "mResumedActivity"').strip())
sh(f'settings put secure enabled_accessibility_services {S}/{S}.HomeTusu');sh('settings put secure accessibility_enabled 1')
ac();time.sleep(6)
for ad in ('izinsiz','izinli'):
    if ad=='izinli': sh(f'cmd notification allow_listener {S}/.MedyaErisimi');time.sleep(2)
    sh(E);time.sleep(3);sh('input keyevent 126');time.sleep(1);ses(ad+' uygulamada');sh('logcat -c')
    print(subprocess.run('adb emu event send EV_KEY:KEY_HOME:1 EV_KEY:KEY_HOME:0',shell=True,capture_output=True,text=True).stdout);time.sleep(4);on();g(ad+'-gercek-home')
    sh(U);time.sleep(4);on();ses(ad+' ustte');print('durdu mu:',sh('logcat -d -s SAHTE'));g(ad+'-ustte')
k(19);odak();k(22);k(22);odak();k(23);time.sleep(2);ses('karttan duraklat');k(23);time.sleep(2);ses('karttan devam')
sh('am start -a android.settings.SETTINGS');time.sleep(3);print(sh('logcat -d -s SAHTE'));ses('baska uygulama');print(sh('dumpsys activity activities | grep -c UsttekiEkran'))
ac();time.sleep(3);g('sonra')
