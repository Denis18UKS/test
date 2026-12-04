#version 150
#moj_import <fog.glsl>
uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
in float vertexDistance;
in vec4 vertexColor;
in vec4 lightColor;
in vec4 overlayColor;
in vec2 texCoord;
in float localHeight;
out vec4 fragColor;
float hash(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
float noise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+vec2(1,1)),f.x),f.y);}
// Voronoi facet distance (nearest vs next nearest), stable across animation.
float facets(vec2 p){vec2 i=floor(p),q=fract(p);float a=9.,b=9.;for(int y=-1;y<=1;y++){for(int x=-1;x<=1;x++){vec2 g=vec2(float(x),float(y));vec2 j=vec2(hash(i+g),hash(i+g+19.));float k=length(g+j-q);if(k<a){b=a;a=k;}else b=min(b,k);}}return b-a;}
vec3 spectrum(float h){return clamp(abs(mod(h*6.+vec3(0.,4.,2.),6.)-3.)-1.,0.,1.);}
vec2 hexCell(vec2 p){vec2 s=vec2(1.,1.73205);vec2 a=mod(p,s)-s*.5,b=mod(p-s*.5,s)-s*.5;return dot(a,a)<dot(b,b)?a:b;}
void main(){
 vec4 meta=texelFetch(Sampler0,ivec2(0,128),0);
 vec3 strength=texelFetch(Sampler0,ivec2(1,128),0).rgb;
 float dir=round(texelFetch(Sampler0,ivec2(2,128),0).r*255.);
 int style=int(round(texelFetch(Sampler0,ivec2(3,128),0).r*255.));
 vec3 c1=texelFetch(Sampler0,ivec2(4,128),0).rgb,c2=texelFetch(Sampler0,ivec2(5,128),0).rgb;
 float t=(round(meta.r*255.)+256.*round(meta.g*255.))/65535.;
 vec2 uv=clamp(texCoord,vec2(.0001),vec2(.9999));
 ivec2 px=clamp(ivec2(floor(uv*64.)),ivec2(0),ivec2(63));
 vec4 a=texelFetch(Sampler0,px,0),b=texelFetch(Sampler0,px+ivec2(0,64),0);
 float h=localHeight;
 if(dir==1.)h=1.-h;if(dir==2.)h=abs(h-.5)*2.;
 float phase=mix(-.20,1.20,t),n=noise(uv*20.+vec2(0.,t*8.)),d=h-phase;
 float fade=smoothstep(0.,.07,t)*(1.-smoothstep(.93,1.,t));
 float power=strength.g,glow=strength.r;
 float pattern=0.,softness=.065,veil=0.; vec3 tint=c1;float tintMix=0.;float bandScale=12.;
 if(style==0){d+=(n-.5)*.11;pattern=pow(1.-abs(sin((uv.x*13.+noise(vec2(uv.y*27.,t*23.))*2.8+t*8.)*3.14159)),15.);}
 else if(style==1){d+=sin(uv.x*8.+t*7.)*.025;softness=.085;vec2 star=fract(uv*26.)-.5;pattern=exp(-length(star)*16.)*step(.70,hash(floor(uv*26.)+floor(t*9.)))*2.;}
 else if(style==2){vec2 cell=floor(uv*16.);d+=(hash(cell)-.5)*.15;softness=.026;vec2 grid=abs(fract(uv*16.)-.5);pattern=smoothstep(.40,.49,max(grid.x,grid.y))*.85;}
 else if(style==3){d+=(noise(vec2(uv.x*10.,uv.y*4.-t*6.))-.5)*.26;softness=.055;pattern=pow(1.-abs(sin(uv.x*25.+noise(uv*9.+t)*9.)),7.)*.7;veil=exp(-abs(d)*6.)*.78;}
 else if(style==4){float row=floor(uv.y*36.);d+=(hash(vec2(row,floor(t*34.)))-.5)*.29;softness=.014;pattern=step(.80,hash(floor(uv*vec2(32.,60.))+floor(t*32.)))*1.6;}
 else if(style==5){d+=(noise(vec2(uv.x*24.,uv.y*7.-t*19.))-.5)*.22;pattern=pow(noise(vec2(uv.x*35.,uv.y*12.-t*22.)),2.)*1.6;veil=exp(-abs(d)*8.)*.24;}
 else if(style==6){d+=(noise(uv*8.+t*3.)-.5)*.19;softness=.12;pattern=noise(uv*16.+vec2(t*4.,-t*3.))*.65;veil=exp(-abs(d)*5.)*.8;}
 else if(style==7){d+=sin(uv.x*28.+h*38.-t*20.)*.045;softness=.09;pattern=pow(.5+.5*sin(h*95.-t*33.+uv.x*15.),8.)*1.5;}
 else if(style==8){float row=floor(uv.y*44.);float tick=floor(t*37.);float burst=step(.62,hash(vec2(row,tick)));d+=(hash(vec2(row,tick+3.))-.5)*.37;softness=.012;pattern=burst*(.4+step(.55,hash(floor(uv*vec2(22.,64.))+tick)))*1.8;int shift=int(round((hash(vec2(row,tick))-.5)*8.*burst*fade*power));ivec2 r=clamp(px+ivec2(shift,0),ivec2(0),ivec2(63)),l=clamp(px-ivec2(shift,0),ivec2(0),ivec2(63));a.r=texelFetch(Sampler0,r,0).r;a.b=texelFetch(Sampler0,l,0).b;b.r=texelFetch(Sampler0,r+ivec2(0,64),0).r;b.b=texelFetch(Sampler0,l+ivec2(0,64),0).b;}
 else if(style==9){float edge=facets(uv*19.);d+=(hash(floor(uv*17.))-.5)*.12;pattern=(1.-smoothstep(.015,.09,edge))*1.6;veil=exp(-abs(d)*6.)*.42;tintMix=.30;tint=mix(c1,c2,.55);}
 else if(style==10){vec2 q=uv*7.+vec2(t*.3,0.);float neb=noise(q)+.45*noise(q*3.);float star=step(.965,hash(floor(uv*96.)))*(.6+.4*sin(t*24.+uv.x*62.));d+=(neb-.65)*.12;pattern=neb*.75+star*2.7;tint=mix(c1,c2,clamp(neb-.3,0.,1.));tintMix=.75;bandScale=6.;}
 else if(style==11){vec2 q=fract(uv*12.)-.5;float ring=abs(length(q)-.30);pattern=(1.-smoothstep(.018,.055,ring))+.65*(1.-smoothstep(.015,.05,abs(q.x*q.y)));d+=sin(uv.x*12.+t*9.)*.025;}
 else if(style==12){vec2 cell=floor(uv*12.);d+=(hash(cell)-.5)*.27;softness=.008;vec2 q=abs(fract(uv*12.)-.5);pattern=smoothstep(.35,.47,max(q.x,q.y))*1.5;}
 else if(style==13){float ripple=noise(uv*8.+vec2(t*4.,-t*3.));d+=(ripple-.5)*.16;pattern=pow(.5+.5*sin(uv.y*29.+ripple*8.-t*15.),12.)*1.8;veil=exp(-abs(d)*5.)*.32;tint=mix(c1,c2,pattern*.5);tintMix=.48;}
 else if(style==14){vec2 grid=abs(fract(uv*16.)-.5);softness=.012;pattern=smoothstep(.45,.49,max(grid.x,grid.y))*.8+exp(-abs(d)*90.)*2.;}
 else if(style==15){float wave=sin(h*42.-t*28.);d+=wave*.055;pattern=pow(.5+.5*wave,12.)+pow(.5+.5*sin(h*23.-t*14.),18.);tint=mix(c1,c2,.5+.5*wave);tintMix=.28;}
 else if(style==16){float k=length(vec2((uv.x-.5)*.7,h-.5));d=(dir==2?k*1.5:h)-phase+(noise(uv*12.+t*5.)-.5)*.09;pattern=pow(.5+.5*sin(k*53.-t*25.),8.);veil=exp(-abs(d)*5.)*.92;bandScale=7.;}
 else if(style==17){float e=facets(uv*12.);d+=(hash(floor(uv*12.))-.5)*.15;pattern=(1.-smoothstep(.02,.10,e))*1.4+noise(uv*33.)*.3;tint=mix(c1,c2,noise(uv*15.));tintMix=.35;}
 else if(style==18){float w=sin(uv.x*19.+uv.y*11.-t*22.)+sin(uv.x*10.-uv.y*21.+t*17.);d+=w*.045;pattern=pow(.5+.5*sin(w*3.),9.);veil=exp(-abs(d)*7.)*.25;tintMix=.28;tint=mix(c1,c2,.5+.25*w);}
 else if(style==19){float v=sin(uv.x*26.+uv.y*16.-t*14.);d+=(noise(uv*15.+t*7.)-.5)*.16;pattern=pow(.5+.5*v,10.)*1.3+step(.94,hash(floor(uv*50.)+floor(t*8.)));tintMix=.22;tint=c2;}
 else if(style==20){vec2 q=hexCell(uv*18.);float edge=max(abs(q.x),dot(abs(q),vec2(.5,.8660254)));d+=(hash(floor(uv*18.-q))-.5)*.17;softness=.018;pattern=smoothstep(.39,.48,edge)*1.8;}
 else if(style==21){float crack=facets(uv*22.);d+=(noise(uv*9.+t*2.)-.5)*.22;pattern=(1.-smoothstep(.005,.045,crack))*2.;veil=exp(-abs(d)*6.)*.87;}
 else if(style==22){softness=.13;pattern=1.2;bandScale=5.;tint=c2;tintMix=.9;}
 else if(style==23){float hue=fract(uv.x*2.+h*2.-t*1.5);tint=mix(spectrum(hue),mix(c1,c2,.5),.30);tintMix=.68;d+=sin(h*24.+uv.x*25.-t*15.)*.035;pattern=.8+pow(.5+.5*sin(h*45.-t*22.),8.);}
 else if(style==24){float vine=sin(uv.y*25.+noise(uv*9.)*5.);d+=(noise(uv*13.+t*3.)-.5)*.17;pattern=pow(1.-abs(vine),12.)+step(.85,noise(uv*28.));tintMix=.26;tint=c2;}
 else if(style==25){vec2 cell=floor(uv*vec2(28.,45.));float drop=fract(cell.y*.075+t*4.+hash(vec2(cell.x,0.)));float code=step(.43,hash(cell+floor(t*16.)));d+=(hash(vec2(cell.x,0.))-.5)*.14;softness=.022;pattern=code*pow(1.-drop,3.)*2.;bandScale=8.;}
 float blend=1.-smoothstep(-softness,softness,d);
 if(t<=.015)blend=0.;if(t>=.985)blend=1.;
 float alpha=mix(a.a,b.a,blend);if(alpha<.5)discard;
 vec3 rgb=mix(a.rgb*a.a,b.rgb*b.a,blend)/max(alpha,.0001);
 float band=exp(-abs(d)*bandScale),core=exp(-abs(d)*55.);
 rgb=mix(rgb,mix(vec3(.015,.012,.025),c1,.28),veil*fade*power);
 rgb=mix(rgb,tint,clamp(tintMix*band*fade*power,0.,1.));
 vec3 emissive=(mix(mix(c1,c2,clamp(pattern*.5+core*.45,0.,1.)),tint,tintMix)*(band*.26+pattern*band*power+core*.55)*glow)*fade;
 vec4 color=vec4(rgb,1.)*vertexColor*ColorModulator;
 color.rgb=mix(overlayColor.rgb,color.rgb,overlayColor.a)*lightColor.rgb+emissive;
 fragColor=linear_fog(color,vertexDistance,FogStart,FogEnd,FogColor);
}
