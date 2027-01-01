from PIL import Image
import os
R='/home/claude/android-launcher/app/src/main/res/drawable-nodpi/';t=0
V=Image.open(R+'duvar_vadi.jpg').convert('RGB').resize((1920,1080))
for a in 'siyah ceviz mese maun altin barok gumus beyaz eskitme siyahaltin bronz hasir'.split():
    o=Image.open('/tmp/cer/'+a+'.png').convert('RGBA');tam=o.size==(1920,1080);o=o.resize((1920,1080))
    o.save(R+f'cerceve_{a}.webp',quality=88,alpha_quality=90,method=6)
    b=Image.new('RGB',(1920,1080),(150,160,165));b.paste(V);b.paste(o,(0,0),o);b.resize((256,144),Image.LANCZOS).save(R+f'cercevek_{a}.webp',quality=82)
    s=os.path.getsize(R+f'cerceve_{a}.webp');t+=s;print(a,tam,s//1024)
print('toplam KB',t//1024)
