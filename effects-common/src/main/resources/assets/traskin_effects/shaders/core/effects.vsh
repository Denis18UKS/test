#version 150
#moj_import <fog.glsl>
#moj_import <light.glsl>
in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;
uniform vec4 WavePlane;
uniform vec3 Light0_Direction;
uniform vec3 Light1_Direction;
out float vertexDistance;
out vec4 vertexColor;
out vec4 lightColor;
out vec4 overlayColor;
out vec2 texCoord;
out float localHeight;
void main(){
 vec3 pos=Position;
 int style=int(round(texelFetch(Sampler0,ivec2(3,128),0).r*255.));
 vec4 m=texelFetch(Sampler0,ivec2(0,128),0);
 float t=(round(m.r*255.)+256.*round(m.g*255.))/65535.;
 float strength=texelFetch(Sampler0,ivec2(1,128),0).g;
 float local=dot(WavePlane,vec4(Position,1.));
 if(style==8||style==38||style==41){
  float row=floor(local*22.),tick=floor(t*29.);
  float rnd=fract(sin(row*127.1+tick*311.7)*43758.5453);
  float fade=smoothstep(0.,.07,t)*(1.-smoothstep(.93,1.,t));
  float scale=clamp(1./max(length(WavePlane.xyz),.001),.2,100.);
  pos.x+=(rnd-.5)*step(.70,rnd)*(style==41?.14:style==38?.045:.10)*scale*fade*strength;
 }
 if(style==29||style==33||style==39||style==40){
  float env=smoothstep(.04,.25,t)*(1.-smoothstep(.75,.98,t));
  float scale=clamp(1./max(length(WavePlane.xyz),.001),.2,100.);
  float wave=sin(local*24.-t*17.);
  pos.x+=wave*(style==29?.04:style==39?.018:.012)*scale*env*strength;
 }
 if(style>=42&&style<=65){
  float env=smoothstep(.04,.25,t)*(1.-smoothstep(.76,.98,t))*strength;
  float scale=clamp(1./max(length(WavePlane.xyz),.001),.2,100.);
  vec3 axis=normalize(WavePlane.xyz+vec3(.000001,0.,0.));
  vec3 side=normalize(cross(axis,abs(axis.z)>.9?vec3(1.,0.,0.):vec3(0.,0.,1.)));
  float rnd=fract(sin(floor(local*20.)*127.1+floor(t*11.)*311.7)*43758.5453);
  float wave=sin(local*34.-t*23.);
  if(style==42||style==44)pos+=side*(rnd-.5)*env*scale*(style==44?.14:.09);
  else if(style==46)pos+=side*(floor(local*11.)/11.-local)*env*scale*.5;
  else if(style==50||style==51)pos+=side*wave*env*scale*(style==51?.055:.035);
  else if(style==60||style==61||style==64)pos+=side*sin(local*20.+t*9.)*env*scale*.026;
  else if(style==65)pos+=side*sin(local*14.+t*12.)*env*scale*.032;
 }
 gl_Position=ProjMat*ModelViewMat*vec4(pos,1.0);
 vec3 v=(ModelViewMat*vec4(Position,1.0)).xyz;
 vertexDistance=FogShape==0?length(v):max(length(v.xz),abs(v.y));
 vertexColor=minecraft_mix_light(Light0_Direction,Light1_Direction,Normal,Color);
 lightColor=texelFetch(Sampler2,UV2/16,0);
 overlayColor=texelFetch(Sampler1,UV1,0);
 texCoord=UV0;
 localHeight=dot(WavePlane,vec4(Position,1.0));
}
