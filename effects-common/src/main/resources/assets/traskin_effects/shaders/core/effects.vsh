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
 gl_Position=ProjMat*ModelViewMat*vec4(pos,1.0);
 vec3 v=(ModelViewMat*vec4(Position,1.0)).xyz;
 vertexDistance=FogShape==0?length(v):max(length(v.xz),abs(v.y));
 vertexColor=minecraft_mix_light(Light0_Direction,Light1_Direction,Normal,Color);
 lightColor=texelFetch(Sampler2,UV2/16,0);
 overlayColor=texelFetch(Sampler1,UV1,0);
 texCoord=UV0;
 localHeight=dot(WavePlane,vec4(Position,1.0));
}
