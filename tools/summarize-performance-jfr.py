"""Summarize server-thread execution/allocation samples from separately recorded steady-state JFR windows."""
import argparse
from collections import Counter
import json
from pathlib import Path
import subprocess

p=argparse.ArgumentParser(description=__doc__)
p.add_argument('run',type=Path)
p.add_argument('--java-home',required=True,type=Path)
a=p.parse_args()
root=a.run.resolve()
tool=a.java_home/'bin'/('jfr.exe' if (a.java_home/'bin/jfr.exe').exists() else 'jfr')
environment=json.loads((root/'environment.json').read_text(encoding='utf-8'))
expected={f'{i:03d}-{r["group"]}-{r["variant"]}-{r["units"]}-{r["mode"]}-r{r["repeat"]}.jfr' for i,r in enumerate(environment['cases'])}
if {file.name for file in root.glob('*.jfr')}!=expected: raise ValueError('Incomplete JFR matrix')
rows=[]
for recording in sorted(root.glob('*.jfr')):
    raw=recording.with_suffix('.jfr.json')
    with raw.open('wb') as stream:
        subprocess.run([str(tool),'print','--json','--events','jdk.ExecutionSample,jdk.ObjectAllocationSample',str(recording)],stdout=stream,check=True)
    events=json.loads(raw.read_text(encoding='utf-8'))['recording']['events']
    inclusive=Counter();self_frames=Counter();objects=Counter();cpu=0;alloc=0
    for event in events:
        value=event['values']
        if event['type']=='jdk.ExecutionSample':
            if (value.get('sampledThread') or {}).get('javaName')!='Server thread':continue
            frames=(value.get('stackTrace') or {}).get('frames',[])
            functions=[]
            for frame in frames:
                method=frame.get('method') or {}
                cls=(method.get('type') or {}).get('name','?').replace('/','.')
                functions.append(cls+'.'+method.get('name','?'))
            if not functions:continue
            cpu+=1;self_frames[functions[0]]+=1
            for method in set(functions):inclusive[method]+=1
        elif event['type']=='jdk.ObjectAllocationSample':
            if (value.get('eventThread') or {}).get('javaName')!='Server thread':continue
            alloc+=1
            cls=(value.get('objectClass') or {}).get('name','?').replace('/','.')
            objects[cls]+=1
    def ranking(counts):return [dict(method=k,samples=n,share=n/cpu if cpu else None)for k,n in counts.most_common(20)]
    row=dict(recording=recording.name,execution_samples=cpu,allocation_samples=alloc,
        top_self_frames=ranking(self_frames),ccd_inclusive=ranking(Counter({k:n for k,n in inclusive.items()if k.startswith('dev.ccd.') and not k.startswith('dev.ccd.gametest.')})),
        fixture_inclusive=ranking(Counter({k:n for k,n in inclusive.items()if k.startswith('dev.ccd.gametest.')})),
        allocation_sample_types=[dict(type=k,samples=n)for k,n in objects.most_common(20)])
    rows.append(row)
    print(recording.name,'server CPU samples:',cpu,'allocation samples:',alloc)
    for frame in row['ccd_inclusive'][:4]:print(' ',frame['method'],f'{frame["share"]:.1%}')
if not rows:raise ValueError('No recordings found')
summary=dict(method='JFR sampled server-thread stacks. CCD inclusive shares overlap and must not be summed. Allocation class ranking counts sampling events, not objects or bytes; cross-recording weights are deliberately not aggregated. Exact allocation totals are in the normal matrix MXBean counters.',
    scope='Per-case measured windows only, excludes fixture setup, warmup and teardown. Profile timings are excluded from ordinary matrix scores.',cases=rows)
(root/'profile-summary.json').write_text(json.dumps(summary,ensure_ascii=False,indent=2),encoding='utf-8')
