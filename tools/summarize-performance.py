"""Validate complete raw runs and aggregate repeated cases without discarding individual samples."""
import argparse
import csv
from collections import defaultdict
import json
import math
from pathlib import Path
from statistics import median

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('run', type=Path)
    args=parser.parse_args()
    root=args.run.resolve()
    env=json.loads((root/'environment.json').read_text(encoding='utf-8'))
    rows=json.loads((root/'results.json').read_text(encoding='utf-8'))
    expected={(r['group'],r['variant'],r['units'],r['mode'],r['repeat']) for r in env['cases']}
    actual={(r['group'],r['variant'],r['units'],r['mode'],r['repeat']) for r in rows}
    if actual!=expected or len(rows)!=len(actual): raise ValueError('Incomplete or duplicate matrix; do not publish as completed')
    if not all(r['conservation'] and r['ticks']==env['sample_ticks'] for r in rows): raise ValueError('Invalid samples or failed fluid conservation')
    for index,row in enumerate(rows):
        file=root/f'{index:03d}-{row["group"]}-{row["variant"]}-{row["units"]}-{row["mode"]}-r{row["repeat"]}.csv'
        with file.open(encoding='utf-8',newline='') as stream:
            raw=list(csv.DictReader(stream))
            values=[int(r['server_window_ns']) for r in raw]
        if len(values)!=row['ticks'] or any(n<0 for n in values): raise ValueError(f'Invalid raw tick data: {file}')
        ordered=sorted(values)
        calculated=dict(mean_ms=sum(values)/len(values)/1e6,p95_ms=ordered[math.ceil(len(values)*.95)-1]/1e6,
            p99_ms=ordered[math.ceil(len(values)*.99)-1]/1e6,max_ms=ordered[-1]/1e6)
        if any(not math.isclose(row[k],v,rel_tol=1e-9,abs_tol=1e-9) for k,v in calculated.items()):
            raise ValueError(f'JSON metrics do not match raw data: {file}')
        if 'observed_tick_hz' in row:
            intervals=sorted(int(r['server_start_interval_ns']) for r in raw if int(r['server_start_interval_ns'])>0)
            hz=1e9/(sum(intervals)/len(intervals))
            if not math.isclose(hz,row['observed_tick_hz'],rel_tol=1e-9): raise ValueError(f'Invalid cadence: {file}')
            cadence=dict(mean_start_interval_ms=sum(intervals)/len(intervals)/1e6,
                p99_start_interval_ms=intervals[math.ceil(len(intervals)*.99)-1]/1e6,max_start_interval_ms=intervals[-1]/1e6)
            if any(not math.isclose(row[k],v,rel_tol=1e-9,abs_tol=1e-9) for k,v in cadence.items()):
                raise ValueError(f'Interval metrics do not match raw data: {file}')
            if env.get('realtime') and not 19 <= hz <= 20.5: raise ValueError(f'Paced test missed 20 Hz cadence: {hz}: {file}')
        if not all(o['conservation'] for o in row.get('observations',[])): raise ValueError(f'Failed rolling balance: {file}')
        if env.get('realtime'):
            observations=row.get('observations',[])
            if [o['ticks'] for o in observations]!=list(range(600,row['ticks'],600)):
                raise ValueError(f'Missing rolling observations: {file}')
            if any(o['delivered_mb']>row['delivered_mb'] for o in observations):
                raise ValueError(f'Rolling observations belong to another case: {file}')
            if any(b['wall_seconds']<=a['wall_seconds'] or b['delivered_mb']<a['delivered_mb'] for a,b in zip(observations,observations[1:])):
                raise ValueError(f'Invalid rolling observation order: {file}')
            for observation in observations:
                window=values[observation['ticks']-600:observation['ticks']]
                recent=dict(recent_mean_ms=sum(window)/600/1e6,
                    recent_p99_ms=sorted(window)[math.ceil(600*.99)-1]/1e6)
                if any(not math.isclose(observation[k],v,rel_tol=1e-9,abs_tol=1e-9) for k,v in recent.items()):
                    raise ValueError(f'Rolling metrics do not match raw data: {file}')
    groups=defaultdict(list)
    for row in rows: groups[(row['group'],row['variant'],row['units'],row['mode'])].append(row)
    aggregates=[]
    for (group,variant,units,mode), samples in sorted(groups.items()):
        result=dict(group=group,variant=variant,units=units,mode=mode,repeats=len(samples))
        for metric in ['mean_ms','p95_ms','p99_ms','max_ms']:
            values=[r[metric] for r in samples]
            result[metric]=median(values); result[metric+'_range']=[min(values),max(values)]
        result['mb_per_tick']=median(r['delivered_mb']/r['ticks'] for r in samples)
        result['allocated_bytes_per_tick']=median(r['allocated_bytes']/r['ticks'] for r in samples) if all(r.get('allocated_bytes') is not None for r in samples) else None
        result['gc_count']=sum(r['gc_count'] for r in samples)
        result['pending_packages']=median(r.get('pending_packages',0) for r in samples)
        result['ops_per_tick']=median(r['operations']/r['ticks'] for r in samples)
        if all('observed_tick_hz' in r for r in samples): result['observed_tick_hz']=median(r['observed_tick_hz'] for r in samples)
        aggregates.append(result)
    summary=dict(environment=env,case_count=len(rows),sampled_ticks=sum(r['ticks'] for r in rows),
        aggregate_method='Median of per-repeat means/percentiles, not a pooled percentile; ranges retain repeat variation',
        scope=('20 Hz paced' if env.get('realtime') else 'Accelerated')+' single-server GameTest, no clients. MSPT is Pre/Post event window incl fixture work. Not a dedicated multiplayer server or client performance.',cases=aggregates)
    (root/'summary.json').write_text(json.dumps(summary,ensure_ascii=False,indent=2),encoding='utf-8')
    print(f'Validated {len(rows)} cases / {summary["sampled_ticks"]} sampled ticks. Summary: {root / "summary.json"}')
    largest=max(r['units'] for r in rows)
    for row in aggregates:
        if row['units']==largest and row['mode']=='active':
            print(f'{row["group"]}/{row["variant"]}: mean={row["mean_ms"]:.3f} ms, p99={row["p99_ms"]:.3f} ms, throughput={row["mb_per_tick"]:.1f} mB/t')

if __name__=='__main__': main()
