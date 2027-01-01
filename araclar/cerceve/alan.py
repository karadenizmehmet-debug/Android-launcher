"""Çerçevelerin yükseklik, renk, pürüz ve metal haritaları (numpy)."""
import numpy as np
from scipy.ndimage import map_coordinates, gaussian_filter
W,H=1920,1080
rng=np.random.default_rng(5)
_L=[rng.random((256,256)) for _ in range(8)]
def n(x,y,k=0): return map_coordinates(_L[k%8],[y%256,x%256],order=1,mode='grid-wrap')
def sm(x,y,k=0):
    xi,yi=np.floor(x),np.floor(y);fx,fy=x-xi,y-yi;fx=fx*fx*(3-2*fx);fy=fy*fy*(3-2*fy)
    L=_L[k%8];a=lambda i,j:L[((yi+j).astype(int))%256,((xi+i).astype(int))%256]
    return (a(0,0)*(1-fx)+a(1,0)*fx)*(1-fy)+(a(0,1)*(1-fx)+a(1,1)*fx)*fy
def fbm(x,y,k=0,o=4):
    t=0;a=.5;
    for i in range(o): t=t+a*sm(x*2**i+i*17.3,y*2**i+i*9.1,k+i);a/=2
    return t/(1-.5**o)
Y,X=np.mgrid[0:H,0:W].astype(np.float64)
X+=.5;Y+=.5
DL,DR,DT,DB=X,W-X,Y,H-Y
D=np.minimum(np.minimum(DL,DR),np.minimum(DT,DB))
YAT=np.minimum(DT,DB)<=np.minimum(DL,DR)   # üst ve alt kenar
S=np.where(YAT,X-W/2,Y-H/2)                # kenar boyunca, ortadan
KEN=np.where(YAT,np.where(DT<DB,0,1),np.where(DL<DR,2,3))
def prof(pts,d):
    from scipy.interpolate import PchipInterpolator
    p=np.array(pts,float);return PchipInterpolator(p[:,0],p[:,1],extrapolate=False)(np.clip(d,p[0,0],p[-1,0]))
def boncuk(d0,r,per=None):
    per=per or 2.1*r;s=(S+per/2)%per-per/2;q=1-(s/r)**2-((D-d0)/r)**2
    return np.where(q>0,r*np.sqrt(np.maximum(q,0)),0)
def halat(d0,r,per):
    q=1-((D-d0)/r)**2;b=np.sqrt(np.maximum(q,0))*r
    return b*(.62+.38*np.abs(np.sin(np.pi*(np.abs(S)/per+(D-d0)/(2.2*r)))))
def yaprak(d0,d1,per,h):
    """İçe bakan yaprak dizisi"""
    u=np.clip((D-d0)/(d1-d0),0,1);s=((np.abs(S)+per/2)%per-per/2)/(per/2)
    en=np.sqrt(np.maximum(1-u**2.6,0))*.97
    a=np.abs(s)/np.maximum(en,1e-3);ic=(a<1)&(D>=d0)&(D<=d1)
    k=np.sqrt(np.maximum(1-a**2,0))*(.55+.45*np.sin(np.pi*np.clip(u*.9+.1,0,1)))
    k*=1-.38*np.exp(-(s/.09)**2)                       # orta damar
    k*=1-.16*(np.cos((np.abs(s)*5+u*9)*np.pi)>.55)
    return np.where(ic,h*k,0)
class Firca:
    """Kabartma: eğri boyunca kalınlaşıp incelen kubbe darbeler, en yükseği kalır"""
    def __init__(s,w,h): s.z=np.zeros((h,w))
    def nokta(s,x,y,r,h):
        H_,W_=s.z.shape;x0,x1=int(max(0,x-r-1)),int(min(W_,x+r+2));y0,y1=int(max(0,y-r-1)),int(min(H_,y+r+2))
        if x0>=x1 or y0>=y1:return
        yy,xx=np.mgrid[y0:y1,x0:x1];q=1-((xx-x)**2+(yy-y)**2)/(r*r)
        s.z[y0:y1,x0:x1]=np.maximum(s.z[y0:y1,x0:x1],np.where(q>0,h*np.sqrt(np.maximum(q,0)),0))
    def egri(s,p,r0,r1,h0,h1,bas=0):
        p=np.array(p);m=len(p)
        for i,(x,y) in enumerate(p):
            t=i/(m-1);k=np.sin(np.pi*min(1,t*1.0))**.5 if bas else 1
            s.nokta(x,y,max(.8,(r0+(r1-r0)*t)*k),(h0+(h1-h0)*t))
    def sarmal(s,cx,cy,R,a0,tur,yon,r0,r1,h):
        t=np.linspace(0,1,int(60*tur)+20);a=a0+yon*t*tur*2*np.pi;rr=R*(1-t)**.85+1
        s.egri(np.stack([cx+rr*np.cos(a),cy+rr*np.sin(a)],1),r0,r1,h,h*.8);s.nokta(cx,cy,r1*1.9,h*1.05)
    def yaprak(s,x,y,a,L,r,h,kiv=.6):
        t=np.linspace(0,1,40);b=a+kiv*t*t;dx=np.cumsum(np.cos(b))*L/40;dy=np.cumsum(np.sin(b))*L/40
        for i,tt in enumerate(t): s.nokta(x+dx[i],y+dy[i],max(.9,r*np.sin(np.pi*(tt*.86+.12))**.8),h*(1-.35*tt))
def ahsap(acik,koyu,sik=1.,por=.5,kk=0):
    s=S+KEN*733.;d=D+KEN*211.
    w=fbm(s/420,d/60,kk,3);yil=.5+.5*np.sin(2*np.pi*(d/ (15/sik)+w*6.5+.5*fbm(s/110,d/16,kk+2,2)))
    ince=fbm(s/170,d/1.7,kk+1,3);lif=fbm(s/60,d/.9,kk+3,2)
    pk=np.clip((fbm(s/26,d/1.1,kk+4,2)-.63)*9,0,1)*por
    ton=fbm(s/600,d/90,kk+5,2)
    k=np.clip(.42*yil**1.6+.38*ince+.2*lif+.35*(ton-.5),0,1)
    a,b=np.array(acik),np.array(koyu)
    c=b[None,None]+(a-b)[None,None]*(1-k)[...,None]
    c=c*(1-.55*pk)[...,None]
    return c,(-.6*pk-.18*k+.1*lif)
def cukur(z,r=6): return np.clip((gaussian_filter(z,r)-z),0,None)
def sirt(z,r=5): return np.clip((z-gaussian_filter(z,r)),0,None)
