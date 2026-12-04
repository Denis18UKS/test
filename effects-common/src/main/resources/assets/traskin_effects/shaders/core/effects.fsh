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
 float pattern=0.,softness=.065,veil=0.;
 if(style==0){d+=(n-.5)*.11;pattern=pow(1.-abs(sin((uv.x*13.+noise(vec2(uv.y*27.,t*23.))*2.8+t*8.)*3.14159)),15.);}
 else if(style==1){d+=sin(uv.x*8.+t*7.)*.025;softness=.085;vec2 star=fract(uv*26.)-.5;pattern=exp(-length(star)*16.)*step(.70,hash(floor(uv*26.)+floor(t*9.)))*2.;}
 else if(style==2){vec2 cell=floor(uv*16.);d+=(hash(cell)-.5)*.15;softness=.026;vec2 grid=abs(fract(uv*16.)-.5);pattern=smoothstep(.40,.49,max(grid.x,grid.y))*.85;}
 else if(style==3){d+=(noise(vec2(uv.x*10.,uv.y*4.-t*6.))-.5)*.26;softness=.055;pattern=pow(1.-abs(sin(uv.x*25.+noise(uv*9.+t)*9.)),7.)*.7;veil=exp(-abs(d)*6.)*.78;}
 else if(style==4){float row=floor(uv.y*36.);d+=(hash(vec2(row,floor(t*34.)))-.5)*.29;softness=.014;pattern=step(.80,hash(floor(uv*vec2(32.,60.))+floor(t*32.)))*1.6;}
 else if(style==5){d+=(noise(vec2(uv.x*24.,uv.y*7.-t*19.))-.5)*.22;pattern=pow(noise(vec2(uv.x*35.,uv.y*12.-t*22.)),2.)*1.6;veil=exp(-abs(d)*8.)*.24;}
 else if(style==6){d+=(noise(uv*8.+t*3.)-.5)*.19;softness=.12;pattern=noise(uv*16.+vec2(t*4.,-t*3.))*.65;veil=exp(-abs(d)*5.)*.8;}
 else {d+=sin(uv.x*28.+h*38.-t*20.)*.045;softness=.09;pattern=pow(.5+.5*sin(h*95.-t*33.+uv.x*15.),8.)*1.5;}
 float blend=1.-smoothstep(-softness,softness,d);
 if(t<=.015)blend=0.;if(t>=.985)blend=1.;
 float alpha=mix(a.a,b.a,blend);if(alpha<.5)discard;
 vec3 rgb=mix(a.rgb*a.a,b.rgb*b.a,blend)/max(alpha,.0001);
 float band=exp(-abs(d)*12.),core=exp(-abs(d)*55.);
 rgb=mix(rgb,mix(vec3(.015,.012,.025),c1,.28),veil*fade*power);
 vec3 emissive=(mix(c1,c2,clamp(pattern*.5+core*.45,0.,1.))*(band*.26+pattern*band*power+core*.55)*glow)*fade;
 vec4 color=vec4(rgb,1.)*vertexColor*ColorModulator;
 color.rgb=mix(overlayColor.rgb,color.rgb,overlayColor.a)*lightColor.rgb+emissive;
 fragColor=linear_fog(color,vertexDistance,FogStart,FogEnd,FogColor);
}
