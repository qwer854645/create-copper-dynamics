"""Run the isolated native-engine matrix and preserve the exact source/environment fingerprint."""
from __future__ import annotations
import argparse
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path
import platform
import re
import shutil
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]

def git(*args: str) -> str:
    return subprocess.check_output(['git', *args], cwd=ROOT, text=True, encoding='utf-8').strip()

def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--smoke', action='store_true', help='1 unit, 100 warmup ticks, 200 measured ticks, 1 repeat; validation only')
    parser.add_argument('--sizes', default='16,64,256')
    parser.add_argument('--groups', default='transport,storage,logistics')
    parser.add_argument('--modes', default='idle,active,starved,blocked')
    parser.add_argument('--variants', default='', help='Optional comma-separated workload variant filter')
    parser.add_argument('--realtime', action='store_true', help='Pace GameTest ticks at 20 Hz; this is still not a dedicated multiplayer server')
    parser.add_argument('--verification', action='store_true', help='Run the isolated ccd_opt functional regression namespace instead of the performance matrix')
    parser.add_argument('--baseline-commit', help='Compile selected baseline Java files from Git without modifying working sources')
    parser.add_argument('--baseline-file', action='append', default=[], help='Repository-relative Java source to replace from --baseline-commit; repeatable')
    parser.add_argument('--warmup', type=int, default=1200)
    parser.add_argument('--ticks', type=int, default=6000)
    parser.add_argument('--repeats', type=int, default=3)
    parser.add_argument('--seed', type=int, default=20261130)
    parser.add_argument('--jfr', action='store_true', help='Profile run, do not merge with uninstrumented score runs')
    parser.add_argument('--java-home', default=os.environ.get('JAVA_HOME'))
    parser.add_argument('--output', type=Path)
    args = parser.parse_args()
    if bool(args.baseline_commit)!=bool(args.baseline_file): parser.error('--baseline-commit and --baseline-file must be used together')
    stamp = datetime.now(timezone.utc).strftime('%Y%m%dT%H%M%SZ')
    output = (args.output or ROOT / 'outputs/performance' / stamp).resolve()
    if output.exists() and any(output.iterdir()):
        parser.error(f'Output must be new or empty: {output}')
    output.mkdir(parents=True, exist_ok=True)
    game_directory = ROOT / 'runs/performance' / output.name
    if game_directory.exists(): parser.error(f'Game directory must be new for repeatability: {game_directory}')
    sizes, warmup, ticks, repeats = ('1', 100, 200, 1) if args.smoke else (args.sizes, args.warmup, args.ticks, args.repeats)
    replacements={}
    if args.baseline_commit:
        baseline_commit=git('rev-parse', '--verify', args.baseline_commit+'^{commit}')
        for name in args.baseline_file:
            relative=Path(name)
            if relative.is_absolute() or '..' in relative.parts or not relative.as_posix().startswith('src/main/java/') or relative.suffix!='.java':
                parser.error(f'Baseline file must be a relative main Java source: {name}')
            if not (ROOT/relative).is_file(): parser.error(f'Baseline replacement must exist in the working source tree: {name}')
            replacements[relative.as_posix()]=subprocess.check_output(['git','show',f'{baseline_commit}:{relative.as_posix()}'],cwd=ROOT)
            target=output/'baseline-sources'/relative.relative_to('src/main/java')
            target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(replacements[relative.as_posix()])
    fingerprint = hashlib.sha256()
    manifest={}
    sources = sorted(p for p in (ROOT / 'src').rglob('*') if p.is_file()) + [ROOT / 'build.gradle', ROOT / 'gradle.properties']
    for path in sources:
        relative=path.relative_to(ROOT).as_posix()
        content=replacements.get(relative,path.read_bytes())
        fingerprint.update(relative.encode()); fingerprint.update(content)
        manifest[relative]=hashlib.sha256(content).hexdigest()
    (output/'source-manifest.json').write_text(json.dumps(manifest,indent=2),encoding='utf-8')
    command = [str(ROOT / ('gradlew.bat' if os.name == 'nt' else 'gradlew')), 'runPerformanceServer', '--offline',
        f'-PperfOutput={output}', f'-PperfGameDirectory={game_directory}', f'-PperfSizes={sizes}', f'-PperfWarmup={warmup}', f'-PperfTicks={ticks}',
        f'-PperfRepeats={repeats}', f'-PperfSeed={args.seed}', f'-PperfGroups={args.groups}', f'-PperfModes={args.modes}',
        f'-PperfJfr={str(args.jfr).lower()}', f'-PperfVariants={args.variants}', f'-PperfRealtime={str(args.realtime).lower()}']
    if replacements: command.append(f'-PperfBaselineSources={output / "baseline-sources"}')
    if args.verification: command.append('-PperfNamespaces=ccd_opt')
    metadata = dict(started_utc=stamp, source_commit=git('rev-parse', 'HEAD'), source_tree_sha256=fingerprint.hexdigest(),
        source_dirty=git('-c', 'core.safecrlf=false', 'status', '--porcelain', '--untracked-files=no'),
        platform=platform.platform(), processor=platform.processor(), command=command, game_directory=str(game_directory),
        smoke=args.smoke, profiler=args.jfr, realtime=args.realtime,verification=args.verification,
        baseline_commit=baseline_commit if replacements else None,baseline_files=sorted(replacements),
        scope=('20 Hz paced GameTest' if args.realtime else 'Accelerated GameTest')+' native-engine server workloads; not a dedicated multiplayer server, no clients or actual packet counts')
    if args.verification: metadata['scope']='Isolated ccd_opt functional regressions; no performance scores'
    info = output / 'run-info.json'
    info.write_text(json.dumps(metadata, ensure_ascii=False, indent=2), encoding='utf-8')
    shutil.copy2(ROOT / 'src/main/java/dev/ccd/gametest/PerformanceSuiteTests.java', output / 'PerformanceSuiteTests.java.snapshot')
    shutil.copy2(ROOT / 'src/main/java/dev/ccd/mixin/PerformanceGameTestPacingMixin.java', output / 'PerformanceGameTestPacingMixin.java.snapshot')
    shutil.copy2(ROOT / 'src/main/java/dev/ccd/gametest/OptimizationRegressionTests.java', output / 'OptimizationRegressionTests.java.snapshot')
    for name in ['SmartTankClusterInventory','SmartTankInventory']:
        relative=f'src/main/java/dev/ccd/content/{name}.java'
        (output/f'{name}.java.snapshot').write_bytes(replacements.get(relative,(ROOT/relative).read_bytes()))
    for name in ['FluidAccess','FluidStockScope']:
        relative=f'src/main/java/dev/ccd/logistics/{name}.java'
        (output/f'{name}.java.snapshot').write_bytes(replacements.get(relative,(ROOT/relative).read_bytes()))
    env = os.environ.copy()
    if args.java_home:
        env['JAVA_HOME'] = args.java_home
        env['PATH'] = str(Path(args.java_home) / 'bin') + os.pathsep + env.get('PATH', '')
    print(f'Performance run: {output}', flush=True)
    with (output / 'console.log').open('w', encoding='utf-8') as log:
        completed = subprocess.run(command, cwd=ROOT, env=env, stdout=log, stderr=subprocess.STDOUT)
    metadata['exit_code'] = completed.returncode
    metadata['finished_utc'] = datetime.now(timezone.utc).isoformat()
    info.write_text(json.dumps(metadata, ensure_ascii=False, indent=2), encoding='utf-8')
    config_output = output / 'configs'
    config_output.mkdir(exist_ok=True)
    for source in game_directory.rglob('*.toml'):
        if source.name.startswith(('ccd-', 'create-')):
            target = config_output / source.relative_to(game_directory)
            target.parent.mkdir(parents=True, exist_ok=True); shutil.copy2(source, target)
    if completed.returncode:
        print((output / 'console.log').read_text(encoding='utf-8')[-7000:], file=sys.stderr)
        return completed.returncode
    if args.verification:
        log_text=(output/'console.log').read_text(encoding='utf-8')
        counts=re.findall(r'All (\d+) required tests passed',log_text)
        if not counts or int(counts[-1])<1:
            metadata['validation_exit_code']=1
            info.write_text(json.dumps(metadata,ensure_ascii=False,indent=2),encoding='utf-8')
            raise RuntimeError('Missing successful functional test count')
        metadata['functional_tests_passed']=int(counts[-1]);metadata['validation_exit_code']=0
        info.write_text(json.dumps(metadata,ensure_ascii=False,indent=2),encoding='utf-8')
        print(f'Functional regressions passed: {counts[-1]}')
        return 0
    validation = subprocess.call([sys.executable, str(ROOT / 'tools/summarize-performance.py'), str(output)], cwd=ROOT)
    metadata['validation_exit_code'] = validation
    info.write_text(json.dumps(metadata, ensure_ascii=False, indent=2), encoding='utf-8')
    return validation

if __name__ == '__main__':
    raise SystemExit(main())
