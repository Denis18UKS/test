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
 gl_Position=ProjMat*ModelViewMat*vec4(Position,1.0);
 vec3 v=(ModelViewMat*vec4(Position,1.0)).xyz;
 vertexDistance=FogShape==0?length(v):max(length(v.xz),abs(v.y));
 vertexColor=minecraft_mix_light(Light0_Direction,Light1_Direction,Normal,Color);
 lightColor=texelFetch(Sampler2,UV2/16,0);
 overlayColor=texelFetch(Sampler1,UV1,0);
 texCoord=UV0;
 localHeight=dot(WavePlane,vec4(Position,1.0));
}
