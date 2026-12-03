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
 float dir=texelFetch(Sampler0,ivec2(2,128),0).r*255.;
 float time=(round(meta.r*255.)+256.*round(meta.g*255.))/65535.;
 vec2 uv=clamp(texCoord,vec2(.0001),vec2(.9999));
 // Integer fetch prevents bleeding from neighbouring atlas tiles.
 ivec2 pixel=clamp(ivec2(floor(uv*64.)),ivec2(0),ivec2(63));
 vec4 a=texelFetch(Sampler0,pixel,0);
 vec4 b=texelFetch(Sampler0,pixel+ivec2(0,64),0);
 float h=localHeight;
 if(dir>.5&&dir<1.5)h=1.-h;
 if(dir>1.5)h=abs(h-.5)*2.;
 float phase=mix(-.16,1.16,time);
 float jitter=(noise(uv*18.+vec2(0,time*9.))-.5)*.11;
 float d=h-phase+jitter;
 float blend=1.-smoothstep(-.075,.075,d);
 // Preserve cutout geometry: RGB of fully transparent outer-layer texels
 // must never leak onto the visible body.
 float coverage=mix(a.a,b.a,blend);
 if(coverage<.5)discard;
 vec3 rgb=mix(a.rgb*a.a,b.rgb*b.a,blend)/max(coverage,.0001);
 vec4 skin=vec4(rgb,1.);
 float band=exp(-abs(d)*14.);
 float path=abs(sin((uv.x*13.+noise(vec2(uv.y*27.,time*23.))*2.8+time*8.)*3.14159));
 float branches=abs(sin((uv.y*19.+noise(vec2(uv.x*31.,time*16.))*2.+time*5.)*3.14159));
 float arc=pow(1.-path,15.)+.55*pow(1.-branches,20.);
 float pulse=.65+.35*sin(time*96.+uv.y*35.);
 float fade=smoothstep(0.,.07,time)*(1.-smoothstep(.93,1.,time));
 float core=exp(-abs(d)*70.);
 float energy=(band*.32*strength.r+band*arc*1.7*strength.g+core*.65*strength.r)*pulse*fade;
 vec3 cyan=vec3(.30,.78,1.0);
 vec3 gold=vec3(1.,.61,.14);
 vec3 emissive=energy*mix(cyan,gold,clamp(strength.b*noise(uv*35.+time*17.)*1.8,0.,1.))+vec3(core*.55*fade*strength.r);
 vec4 color=skin*vertexColor*ColorModulator;
 color.rgb=mix(overlayColor.rgb,color.rgb,overlayColor.a)*lightColor.rgb+emissive;
 fragColor=linear_fog(color,vertexDistance,FogStart,FogEnd,FogColor);
}
