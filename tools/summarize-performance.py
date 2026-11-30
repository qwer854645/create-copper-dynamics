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
            values=[int(r['server_window_ns']) for r in csv.DictReader(stream)]
        if len(values)!=row['ticks'] or any(n<0 for n in values): raise ValueError(f'Invalid raw tick data: {file}')
        ordered=sorted(values)
        calculated=dict(mean_ms=sum(values)/len(values)/1e6,p95_ms=ordered[math.ceil(len(values)*.95)-1]/1e6,
            p99_ms=ordered[math.ceil(len(values)*.99)-1]/1e6,max_ms=ordered[-1]/1e6)
        if any(not math.isclose(row[k],v,rel_tol=1e-9,abs_tol=1e-9) for k,v in calculated.items()):
            raise ValueError(f'JSON metrics do not match raw data: {file}')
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
        aggregates.append(result)
    summary=dict(environment=env,case_count=len(rows),sampled_ticks=sum(r['ticks'] for r in rows),
        aggregate_method='Median of per-repeat means/percentiles, not a pooled percentile; ranges retain repeat variation',
        scope='Accelerated single-server GameTest, no clients. MSPT is Pre/Post event window incl fixture work. Not actual wall TPS or client performance.',cases=aggregates)
    (root/'summary.json').write_text(json.dumps(summary,ensure_ascii=False,indent=2),encoding='utf-8')
    print(f'Validated {len(rows)} cases / {summary["sampled_ticks"]} sampled ticks. Summary: {root / "summary.json"}')
    largest=max(r['units'] for r in rows)
    for row in aggregates:
        if row['units']==largest and row['mode']=='active':
            print(f'{row["group"]}/{row["variant"]}: mean={row["mean_ms"]:.3f} ms, p99={row["p99_ms"]:.3f} ms, throughput={row["mb_per_tick"]:.1f} mB/t')

if __name__=='__main__': main()
