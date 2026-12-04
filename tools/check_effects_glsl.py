from pathlib import Path
import tempfile, subprocess
p=Path("effects-common/src/main/resources/assets/traskin_effects/shaders/core")
fog="vec4 linear_fog(vec4 c,float d,float a,float b,vec4 f){return mix(c,f,clamp((d-a)/max(b-a,0.001),0.0,1.0));}"
light="vec4 minecraft_mix_light(vec3 a,vec3 b,vec3 n,vec4 c){return c*max(0.1,dot(n,a)*0.3+dot(n,b)*0.3+0.4);}"
with tempfile.TemporaryDirectory() as td:
    v=Path(td)/"effects.vert"; f=Path(td)/"effects.frag"
    for src,dst in [(p/"effects.vsh",v),(p/"effects.fsh",f)]:
        dst.write_text(src.read_text().replace("#moj_import <fog.glsl>",fog).replace("#moj_import <light.glsl>",light))
    subprocess.run(["glslangValidator","-l",str(v),str(f)],check=True)
