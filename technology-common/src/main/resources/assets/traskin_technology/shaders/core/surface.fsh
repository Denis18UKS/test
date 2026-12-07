#version 150
#moj_import <fog.glsl>
uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform float ScanProgress;
uniform float ScanSide;
uniform float ScanMode;
uniform float Intensity;
uniform vec3 Primary;
uniform vec3 Secondary;
in float vertexDistance;
in vec4 vertexColor;
in vec4 lightColor;
in vec4 overlayColor;
in vec2 texCoord;
in float localHeight;
out vec4 fragColor;
void main(){
 vec4 texel=texture(Sampler0,texCoord);
 if(texel.a<.1)discard;
 float t=clamp(ScanProgress,0.,1.);
 float phase=mix(-.20,1.20,t);
 float d=localHeight-phase;
 // Complementary height masks: old above the scan, incoming below.
 // At the endpoints all old/all incoming are visible, even for taller armor.
 if(ScanSide<-.5&&(t>=.995||(t>.005&&d<0.)))discard;
 if(ScanSide>.5&&(t<=.005||(t<.995&&d>=0.)))discard;
 float fade=smoothstep(0.,.07,t)*(1.-smoothstep(.93,1.,t));
 vec2 grid=abs(fract(texCoord*16.)-.5);
 // Identical surface pattern and scan falloff from TRASkin Effects style 14.
 float pattern=smoothstep(.45,.49,max(grid.x,grid.y))*.8+exp(-abs(d)*90.)*2.;
 float band=exp(-abs(d)*12.),core=exp(-abs(d)*55.);
 vec3 rgb=texel.rgb;
 if(ScanMode>.5){
   float scanLine=pow(.5+.5*sin(localHeight*165.-t*30.),7.);
   float holo=exp(-abs(d)*7.)*(.30+.24*scanLine)*fade*Intensity;
   rgb=mix(rgb,mix(Primary,Secondary,core*.5),holo);
   pattern+=scanLine*.45;
 }
 vec3 emissive=mix(Primary,Secondary,clamp(pattern*.5+core*.45,0.,1.))*(band*.26+pattern*band*Intensity+core*.55)*Intensity*fade;
 vec4 color=vec4(rgb,texel.a)*vertexColor*ColorModulator;
 color.rgb=mix(overlayColor.rgb,color.rgb,overlayColor.a)*lightColor.rgb+emissive;
 fragColor=linear_fog(color,vertexDistance,FogStart,FogEnd,FogColor);
}
