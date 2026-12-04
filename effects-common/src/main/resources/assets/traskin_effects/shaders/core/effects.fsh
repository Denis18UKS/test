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
float fbm(vec2 p){return noise(p)*.55+noise(p*2.03+13.)*.28+noise(p*4.11-7.)*.12+noise(p*8.01)*.05;}
float ridge(float x,float w){return exp(-abs(x)*w);}
float glyph(vec2 q,float digit){vec2 p=abs(q-.5);float zero=max(p.x/.28,p.y/.40);float z=1.-smoothstep(.06,.23,abs(zero-1.));float one=(1.-smoothstep(.05,.13,abs(q.x-.52)))*step(.12,q.y)*step(q.y,.88);one=max(one,(1.-smoothstep(.05,.13,abs(q.y-.86)))*step(.24,q.x)*step(q.x,.78));return mix(z,one,digit);}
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
 float pattern=0.,softness=.065,veil=0.; vec3 tint=c1;float tintMix=0.;float bandScale=12.; float dissolve=0.,hot=0.,mask=1.;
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
 else if(style>=26){
 // Three phases: gather, reveal, release. Preserve first and final skin exactly.
 float reveal=smoothstep(.08,.88,t);
 phase=mix(-.24,1.24,reveal);
 d=h-phase;
 float build=smoothstep(.02,.23,t)*(1.-smoothstep(.75,.98,t));
 float flow=fbm(uv*10.+vec2(t*4.,-t*7.));
 float fine=fbm(uv*33.+vec2(-t*8.,t*4.));
 float strike=exp(-pow((t-.86)*12.,2.));
 if(style==26){
  float a1=sin(uv.x*38.+h*30.-t*22.),a2=sin(uv.x*35.-h*24.+t*19.);
  d+=(flow-.5)*.24;pattern=ridge(a1+a2,6.)*2.+fine*.45;hot=ridge(a1-a2,8.)*build*.6+strike*.45;
  tint=mix(c1,c2,.5+.5*a1);tintMix=.58;veil=build*.25;bandScale=7.;
 }else if(style==27){
  float pulse=.55+.45*sin(h*37.-t*24.);
  d+=(fine-.5)*.12;pattern=pulse*.8+ridge(facets(uv*20.),24.)*.9+step(.92,hash(floor(uv*64.)))*.7;
  tint=mix(c1,c2,clamp(fine+pulse*.3,0.,1.));tintMix=.5;hot=strike*.3;bandScale=6.;
 }else if(style==28){
  float row=sin(h*165.-t*30.);float scan=ridge(fract(h*3.-t*2.)-.5,20.);
  d+=(flow-.5)*.06;pattern=.3+.65*max(row,0.)+scan;softness=.04;bandScale=5.;tintMix=.8;tint=mix(c1,c2,scan);
  dissolve=build*power*.55*ridge(d,4.)*(.25+.75*step(.0,row));
 }else if(style==29){
  float split=abs(sin(uv.x*13.+flow*4.+h*8.-t*5.));d+=(flow-.5)*.35;softness=.023;pattern=ridge(split,15.)*2.2+ridge(facets(uv*9.),20.);veil=build*.52;hot=strike*.5;bandScale=7.;
 }else if(style==30){
  vec2 grain=floor(uv*64.);float g=hash(grain);d+=(g-.5)*.27+(flow-.5)*.18;softness=.024;pattern=step(.73,g)*(.4+fine)+ridge(sin(h*39.+uv.x*21.-t*20.),7.)*.45;veil=build*.25;tintMix=.55;tint=mix(c1,c2,g);
  dissolve=build*.46*power*ridge(d,5.)*step(.43,g);
 }else if(style==31){
  float filament=sin(uv.x*35.+flow*8.-t*16.)+sin(h*28.+fine*5.+t*8.);d+=(flow-.5)*.23;pattern=ridge(filament,8.)*2.+fine*.75;hot=ridge(filament,18.)*.55+strike*.35;tintMix=.4;bandScale=7.;
 }else if(style==32){
  float edge=facets(uv*10.);float facet=hash(floor(uv*11.));d+=(facet-.5)*.26;softness=.018;pattern=ridge(edge,32.)*1.7+pow(.5+.5*sin(facet*20.-t*8.),10.);tintMix=.6;tint=mix(c1,c2,facet);hot=ridge(edge,65.)*.3;dissolve=build*.25*power*ridge(d,5.)*step(.7,facet);
 }else if(style==33){
  float wave=sin(h*72.-t*28.+uv.x*7.);float beat=.6+.4*sin(t*24.);d+=wave*.05;pattern=pow(.5+.5*wave,13.)*beat*1.5+ridge(sin(h*25.+t*12.),10.)*.7;hot=strike*.25;bandScale=6.;
 }else if(style==34){
  float crack=facets(uv*17.+flow*.3);d+=(flow-.5)*.2;pattern=ridge(crack,35.)*2.3;veil=build*.65;hot=ridge(crack,80.)*.65; tintMix=.35;tint=mix(c1,c2,pattern*.35);
 }else if(style==35){
  float stream=sin(h*24.+uv.x*18.+flow*5.-t*19.);d+=(flow-.5)*.12;softness=.1;pattern=pow(.5+.5*stream,11.)+fine*.4;tintMix=.32;tint=c2;bandScale=8.;
 }else if(style==36){
  float corona=ridge(d,18.)*(.6+.4*fine);d+=(flow-.5)*.07;pattern=corona*1.7+ridge(sin(uv.x*31.+t*7.),12.)*.4;veil=build*.92;tintMix=.23;tint=c1;hot=strike*.48;bandScale=7.;
 }else if(style==37){
  vec2 q=uv*vec2(20.,32.);vec2 cell=floor(q);float bit=step(.5,hash(cell+floor(t*8.)));
  d+=(hash(cell)-.5)*.13;softness=.016;float trail=pow(1.-fract(cell.y*.12+t*3.+hash(vec2(cell.x,0.))),2.);pattern=glyph(fract(q),bit)*trail*2.2+ridge(d,70.)*.3;tintMix=.35;bandScale=7.;
 }else if(style==38||style==41){
  float row=floor(uv.y*48.);float tick=floor(t*(style==41?12.:19.));float fault=hash(vec2(row,tick));float burst=smoothstep(.56,.85,fault);
  d+=(fault-.5)*(style==41?.45:.24);softness=.015;int dx=int(round((fault-.5)*burst*fade*power*(style==41?12.:7.)));
  ivec2 rr=clamp(px+ivec2(dx,0),ivec2(0),ivec2(63)),ll=clamp(px-ivec2(dx,0),ivec2(0),ivec2(63));
  a.r=texelFetch(Sampler0,rr,0).r;a.b=texelFetch(Sampler0,ll,0).b;b.r=texelFetch(Sampler0,rr+ivec2(0,64),0).r;b.b=texelFetch(Sampler0,ll+ivec2(0,64),0).b;
  float scan=step(.65,fract(uv.y*57.));float snow=hash(floor(uv*64.)+tick);
  pattern=burst*(scan*.65+step(.84,snow)*.85)+ridge(d,40.)*.6;veil=style==41?build*.4:build*.12;tintMix=style==41?.6:.24;hot=strike*.3;
  dissolve=style==41?build*.36*power*ridge(d,5.)*burst:0.;
 }else if(style==39){
  float spirit=fbm(uv*7.+vec2(t*.7,-t*4.));d+=(spirit-.5)*.18;softness=.11;pattern=pow(.5+.5*sin(h*33.+spirit*8.-t*9.),6.)+fine*.5;tintMix=.82;veil=build*.3;bandScale=5.;
  dissolve=build*.62*power*ridge(d,3.)*(.35+.65*spirit);
 }else if(style==40){
  float field=sin(uv.x*21.+h*17.+flow*3.-t*14.);d+=field*.06;pattern=ridge(field,10.)*1.7+ridge(facets(uv*15.),27.)*.55;tint=mix(c1,c2,.5+.5*sin(uv.x*8.+t*5.));tintMix=.45;hot=strike*.4;
 }
 // Energy is locally concentrated at the transition, with a restrained final pulse.
 hot*=fade*power;dissolve*=fade;
 }
 float blend=1.-smoothstep(-softness,softness,d);
 if(t<=.015)blend=0.;if(t>=.985)blend=1.;
 float alpha=mix(a.a,b.a,blend);if(alpha<.5)discard;
 // Stable screen-space ordered coverage approximates translucency without changing the base opaque render pass.
 if(dissolve>0.){vec2 q=mod(floor(gl_FragCoord.xy),4.);float threshold=mod(q.x*2.+q.y*3.+mod(q.x+q.y,2.)*5.,16.)/16.;if(threshold<dissolve)discard;}
 vec3 rgb=mix(a.rgb*a.a,b.rgb*b.a,blend)/max(alpha,.0001);
 float band=exp(-abs(d)*bandScale),core=exp(-abs(d)*55.);
 rgb=mix(rgb,mix(vec3(.015,.012,.025),c1,.28),veil*fade*power);
 rgb=mix(rgb,tint,clamp(tintMix*band*fade*power,0.,1.));
 vec3 emissive=(mix(mix(c1,c2,clamp(pattern*.5+core*.45,0.,1.)),tint,tintMix)*(band*.26+pattern*band*power+core*.55)*glow)*fade;
 emissive+=mix(c2,vec3(1.),.35)*hot*glow*exp(-abs(d)*5.);
 vec4 color=vec4(rgb,1.)*vertexColor*ColorModulator;
 color.rgb=mix(overlayColor.rgb,color.rgb,overlayColor.a)*lightColor.rgb+emissive;
 fragColor=linear_fog(color,vertexDistance,FogStart,FogEnd,FogColor);
}
