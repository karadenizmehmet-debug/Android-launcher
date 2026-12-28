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




ac();time.sleep(8);g('bir-satir');k(22);g('ikinci-kutu')
sh(f'cmd notification allow_listener {S}/.MedyaErisimi');sh(f'am startservice -n {S}/.SahteMuzik');time.sleep(5);g('muzik')
k(19);odak();k(21,21,21);odak();g('kapak');k(22);k(22);odak();g('duraklat');k(22);odak();g('sonraki-odak');k(23);time.sleep(2);odak();g('gecis');time.sleep(4);odak();g('gecis-sonra')
k(19);odak();g('ust');k(20,20);odak()
for q in range(6): k(22)
odak();k(23);time.sleep(1);g('liste');odak();k(19);odak();k(23);time.sleep(1);odak();g('liste2')
k(23,20,23,20,23,20,23);g('liste2-secili');k(4);time.sleep(1);odak();g('iki-satir')
for q in range(6): k(21)
odak();k(20);odak();g('iki-satir-alt');k(19);odak();k(19);odak();k(20);k(20);odak()
sh('input keyevent --longpress 23');time.sleep(1);g('menu');k(4);time.sleep(1);odak()
print(sh('dumpsys gfxinfo com.karadeniz.sadeev | grep -E "Janky|Total frames"'))
