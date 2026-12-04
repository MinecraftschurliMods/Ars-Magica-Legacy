"""Build a local-only native regression addon against an existing server runtime."""
from pathlib import Path
import argparse
import subprocess
import zipfile

parser = argparse.ArgumentParser()
parser.add_argument('--runtime', type=Path, required=True)
parser.add_argument('--javac', type=Path, required=True)
args = parser.parse_args()
here = Path(__file__).resolve().parent
runtime = args.runtime.resolve()
patched = list((runtime / 'libraries/net/neoforged/minecraft-server-patched').rglob('*.jar'))
if len(patched) != 1:
    raise ValueError('Expected one patched NeoForge Minecraft server JAR')
jars = patched + [p for folder in ('libraries', 'mods') for p in (runtime / folder).rglob('*.jar')
                  if p not in patched and '/net/minecraft/server/' not in p.as_posix()]
classes = here / 'build/classes'
classes.mkdir(parents=True, exist_ok=True)
import os
arguments = ['-encoding', 'UTF-8', '-proc:none', '--release', '25', '-classpath',
             os.pathsep.join(str(p) for p in jars), '-d', str(classes), str(here / 'LifeGuardianMoonTest.java')]
argfile = here / 'build/javac.args'
argfile.write_text('\n'.join('"' + arg.replace('\\', '/') + '"' for arg in arguments))
subprocess.run([str(args.javac.resolve()), '@' + str(argfile)], check=True)
with zipfile.ZipFile(here / 'build/life-guardian-test.jar', 'w', zipfile.ZIP_DEFLATED) as jar:
    jar.writestr('META-INF/neoforge.mods.toml', 'modLoader="javafml"\nloaderVersion="[1,)"\nlicense="MIT"\n'
                 '[[mods]]\nmodId="ars_life_guardian_test"\nversion="1"\n')
    for path in classes.rglob('*.class'):
        jar.write(path, path.relative_to(classes).as_posix())
