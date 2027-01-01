import numpy as np
from alan import *
def sabit(c): return np.ones((H,W,3))*np.array(c)
def varak(z,renk,kir,bole,kirg=1.,asin=.5):
    """Varak: küçük ton farkları, çukurlarda kir, sırtlarda aşınma"""
    v=.9+.2*fbm(S/50+KEN*9,D/50,1,3);ek=sm(np.floor(S/92)+KEN*7,np.floor(D/92),3)*.1
    c=sabit(renk)*(v+ek-.05)[...,None];m=np.ones((H,W));r=.24+.2*fbm(S/26,D/26,2,3)
    k=np.clip(cukur(z)*.34*kirg+cukur(z,2.2)*.35*kirg+1.1*kirg*np.clip(fbm(S/38,D/38,4,4)-.56,0,1),0,.92)
    a=np.clip(sirt(z)*.5-1.3+2.2*(fbm(S/15,D/15,6,4)-.35),0,1)*asin
    c=c*(1-k)[...,None]+sabit(kir)*k[...,None];c=c*(1-a)[...,None]+sabit(bole)*a[...,None]
    return c,np.clip(r+.45*k+.25*a,0,1),np.clip(1-k*.9-a*.9,0,1)
def siyah():
    f=40;z=prof([(0,20),(3,25),(32,25),(36,24),(40,17)],D);c,b=ahsap((.03,.03,.032),(.012,.012,.013),1,.7)
    return f,z,c,np.full((H,W),.42)+.1*fbm(S/30,D/3,1),0,b*.9
def ceviz():
    f=68;z=prof([(0,14),(4,23),(14,29),(28,30),(42,24),(50,16),(53,15),(55,19),(60,20),(64,18),(68,11)],D)
    c,b=ahsap((.215,.098,.043),(.058,.023,.010),1.,.8);return f,z,c*(1-.5*np.clip(cukur(z,4)*.3,0,.8))[...,None],np.full((H,W),.36)+.12*fbm(S/40,D/2,1),0,b
def mese():
    f=56;z=prof([(0,20),(2,23),(50,23),(53,22),(56,15)],D)
    c,b=ahsap((.62,.42,.235),(.36,.205,.095),.8,1.,2);return f,z,c,np.full((H,W),.52)+.1*fbm(S/40,D/2,1),0,b*1.5
def maun():
    f=80;z=prof([(0,10),(5,20),(20,33),(38,36),(56,30),(64,21),(67,20),(69,24),(74,24),(80,13)],D)
    c,b=ahsap((.135,.032,.017),(.034,.008,.005),1.2,.5,4)
    ic=(D>66)&(D<76);g,r,m=varak(z,(.95,.63,.25),(.1,.05,.02),(.3,.07,.03))
    c=np.where(ic[...,None],g,c);return f,z,c,np.where(ic,r,.17+.05*fbm(S/40,D/2,1)),np.where(ic,m,0),b*np.where(ic,0,.25)
def altin():
    f=98;z=prof([(0,8),(4,17),(9,18),(12,14),(17,15),(40,38),(54,40),(62,32),(70,17),(77,14),(88,13),(92,15),(98,7)],D)
    z=z+boncuk(83,5.2)*1.1+.9*np.where((D>17)&(D<62),yaprak(20,61,58,7.5),0)
    return (f,z)+varak(z,(1.,.66,.25),(.1,.05,.018),(.34,.08,.035),.9,.35)+(0.4*fbm(S/9,D/9,1),)
def barok():
    f=132;z=prof([(0,10),(5,20),(12,21),(17,13),(24,13),(62,26),(98,15),(104,13),(108,17),(122,17),(126,15),(132,7)],D)
    # bir kenar boyu asma dalı; ortadan iki yana simetrik
    per=210;T=Firca(per*2,120);mid=60
    x=np.linspace(0,2*per,420);y=mid+17*np.sin(2*np.pi*x/per/1.0);T.egri(np.stack([x,y],1),5.6,5.6,12,12)
    for i in range(-1,5):
        c=per/2*i+per/4;u=1 if i%2==0 else -1
        T.sarmal(c+4,mid-u*7,24,np.pi/2*u,1.45,-u,5.2,2.6,13)
        for a,L,r in [(u*.5,40,8.5),(u*1.0,33,8),(u*1.6,28,7.5),(u*2.3,29,7)]: T.yaprak(c+20,mid+u*13,a,L,r,12.5,-u*.9)
        for a,L,r in [(np.pi-u*.5,30,7),(np.pi-u*1.1,28,7)]: T.yaprak(c-20,mid-u*4,a,L,r,11,u*.8)
    s=np.abs(S);band=map_coordinates(T.z,[D-60+60,(s+per/4)%(2*per)],order=1)
    kd=np.minimum(DL,DR);kb=np.minimum(DT,DB);kose=np.hypot(kd,kb)
    sol=np.clip((np.maximum(kd,kb)-205)/12,0,1);ort=np.clip((s-118)/10,0,1)
    z=z+np.where((D>14)&(D<104),band*sol*ort,0)
    # köşe ve orta: yelpaze palmet
    K=Firca(230,230)
    for t in np.linspace(-1.05,1.05,11):
        a=np.pi/4+np.pi+t;K.yaprak(104,104,a,118*(1-.18*abs(t)),8.5,21-4*abs(t),.35*np.sign(t)*abs(t))
    for q in (0,1):
        for a,L in [(.12,112),(-.12,100),(.42,80)]:
            P=Firca(230,230);P.yaprak(96,62,a,L,9,17,-.5 if a>0 else .4);P.sarmal(168,46,25,np.pi*.6,1.5,1,6,3,15)
            K.z=np.maximum(K.z,P.z if q==0 else P.z.T)
    K.nokta(92,92,20,27)
    for i in range(7): K.nokta(92+25*np.cos(i*.9),92+25*np.sin(i*.9),5,20)
    kk=map_coordinates(K.z,[np.clip(kb,0,229),np.clip(kd,0,229)],order=1,mode='constant');z=z+np.where((kd<228)&(kb<228)&(D<128),kk,0)
    O=Firca(260,132)
    for t in np.linspace(-1.25,1.25,11): O.yaprak(130,96,-np.pi/2+t,86*(1-.12*abs(t)),8.5,20-3*abs(t),.5*t)
    for u in (-1,1):
        O.sarmal(130+u*74,68,27,np.pi/2,1.5,-u,6,3,16);O.yaprak(130+u*30,98,0 if u>0 else np.pi,80,9,16,-u*.5)
    O.nokta(130,92,18,25)
    z=z+np.where((s<129)&(D<128),map_coordinates(O.z,[np.clip(D,0,131),np.clip(S+130,0,259)],order=1),0)
    z=z+boncuk(115,5.4)*1.1
    z=gaussian_filter(z,.7)
    return (f,z)+varak(z,(1.,.62,.22),(.075,.036,.014),(.32,.075,.03),1.25,.45)+(0.5*fbm(S/9,D/9,1),)
def gumus():
    f=92;z=prof([(0,10),(5,20),(13,21),(18,15),(40,33),(56,34),(68,24),(74,15),(86,14),(92,7)],D)+halat(80,6.5,13)
    z=z+np.where((D>20)&(D<66),3.2*np.cos(D/46*2*np.pi*3.)*np.clip((D-20)/5,0,1)*np.clip((66-D)/5,0,1),0)
    return (f,z)+varak(z,(.80,.77,.70),(.07,.06,.05),(.22,.10,.06),1.2,.5)+(0.4*fbm(S/9,D/9,1),)
def beyaz():
    f=64;z=prof([(0,15),(4,24),(18,27),(36,25),(44,18),(47,17),(50,21),(56,21),(64,11)],D)
    return f,z,sabit((.82,.81,.78))*(.97+.05*fbm(S/200,D/40,1))[...,None],np.full((H,W),.3),0,.35*fbm(S/90,D/2,2,3)
def eskitme():
    f=84;z=prof([(0,13),(5,22),(16,24),(20,18),(25,18),(44,31),(58,30),(66,20),(72,19),(76,22),(84,11)],D)
    t,b=ahsap((.34,.20,.10),(.13,.065,.03),1,.8,1)
    a=np.clip(sirt(z,4)*.55+2.6*(fbm(S/60,D/7,3,4)-.55)+1.2*(fbm(S/14,D/5,5,3)-.5),0,1);a=np.clip((a-.45)*6,0,1)
    k=np.clip(cukur(z,4)*.18,0,.5)
    c=sabit((.70,.68,.60))*(.9+.16*fbm(S/80,D/20,2))[...,None]*(1-k)[...,None];c=c*(1-a)[...,None]+t*a[...,None]
    return f,z,c,np.full((H,W),.62),0,b*.6-1.3*a+.5*fbm(S/40,D/2,6,3)
def siyahaltin():
    f=88;z=prof([(0,12),(5,22),(24,32),(44,31),(56,20),(60,18),(64,19),(67,25),(74,26),(80,20),(88,10)],D)
    ic=(D>62);g,r,m=varak(z,(1.,.66,.26),(.08,.04,.016),(.3,.07,.03));z2=z+np.where(ic,boncuk(83.5,3.2),0)
    c=np.where(ic[...,None],g,sabit((.014,.013,.014)));return f,z2,c,np.where(ic,r,.2+.1*fbm(S/60,D/4,1)),np.where(ic,m,0),np.where(ic,.3*fbm(S/9,D/9,1),.25*fbm(S/80,D/2,2,3))
def bronz():
    f=36;z=prof([(0,20),(2.5,24),(30,24),(33,23),(36,15)],D);l=fbm(S/150,D/.8,1,3)
    return f,z,sabit((.52,.34,.18))*(.85+.3*l)[...,None],.3+.18*l,1,1.3*l
def hasir():
    f=76;z=prof([(0,16),(4,24),(12,25),(16,19),(60,19),(64,23),(70,23),(76,12)],D)
    p=11.;i,j=np.floor((S+KEN*3)/p),np.floor(D/p);a=((S+KEN*3)/p-i-.5),(D/p-j-.5);e=(i+j)%2==0
    o=np.where(e,np.cos(a[1]*np.pi)**.5*(1-.5*(2*a[0])**2),np.cos(a[0]*np.pi)**.5*(1-.5*(2*a[1])**2))*5.5
    ic=(D>16)&(D<60);z=z+np.where(ic,o,0);t,b=ahsap((.44,.25,.12),(.20,.10,.045),1,.8,3)
    u=.8+.35*np.where(e,sm(S/40,D/2.2,2),sm(S/2.2,D/40,2));h=sabit((.60,.42,.22))*u[...,None]*(1-.6*np.clip(1-o/5.5,0,1)**2)[...,None]
    return f,z,np.where(ic[...,None],h,t),np.where(ic,.6,.45),0,np.where(ic,u,b)
LISTE=dict(siyah=siyah,ceviz=ceviz,mese=mese,maun=maun,altin=altin,barok=barok,gumus=gumus,beyaz=beyaz,eskitme=eskitme,siyahaltin=siyahaltin,bronz=bronz,hasir=hasir)
