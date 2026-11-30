"""Render a validated run as one self-contained Codex Canvas (no network or external data imports)."""
import argparse
import json
from pathlib import Path

p=argparse.ArgumentParser(description=__doc__)
p.add_argument('run',type=Path)
p.add_argument('canvas',type=Path)
p.add_argument('--baseline',type=Path,help='Compare with a validated run using the same workload and configuration')
p.add_argument('--allow-origin-shift',action='store_true',help='Explicitly allow exploratory comparison at different GameTest origins; display a warning')
a=p.parse_args()
root=a.run.resolve()
s=json.loads((root/'summary.json').read_text(encoding='utf-8'))
info=json.loads((root/'run-info.json').read_text(encoding='utf-8'))
payload=dict(cases=s['cases'],case_count=s['case_count'],sampled_ticks=s['sampled_ticks'],
    warmup=s['environment']['warmup_ticks'],ticks=s['environment']['sample_ticks'],java=s['environment']['java'],
    mods=s['environment']['mods'],source=info['source_commit'],fingerprint=info['source_tree_sha256'],started=info['started_utc'],
    path=root.as_posix(),realtime=s['environment'].get('realtime',False),
    timelines=[dict(variant=r['variant'],points=r.get('observations',[]),ticks=r['ticks'],end_seconds=r['wall_seconds'],
        end_heap=r['heap_end_bytes'],end_gc=r['gc_count'],end_pending=r.get('pending_packages',0))
        for r in json.loads((root/'results.json').read_text(encoding='utf-8')) if r['units']>0])
payload['comparison']=[]
payload['baseline_path']=''
payload['baseline_fingerprint']=''
payload['origin_warning']=''
if a.baseline:
    before=a.baseline.resolve()
    old=json.loads((before/'summary.json').read_text(encoding='utf-8'))
    for key in ['java','vm','os','processors','max_heap_bytes','seed','fixture_origin','warmup_ticks','sample_ticks','cases','realtime','mods','timing','network']:
        if old['environment'].get(key)!=s['environment'].get(key):
            if key=='fixture_origin' and a.allow_origin_shift:
                payload['origin_warning']=f"参考对照：场景原点不同（前 {old['environment'][key]}；后 {s['environment'][key]}），区块边界对齐和位置哈希可能影响耗时及分配。不能将差值全部归因于优化。"
                continue
            raise ValueError(f'Baseline environment/workload differs: {key}')
    for name in ['PerformanceSuiteTests.java.snapshot','PerformanceGameTestPacingMixin.java.snapshot']:
        if (before/name).read_bytes()!=(root/name).read_bytes():
            raise ValueError(f'Benchmark implementation differs: {name}')
    for run in [before,root]:
        recorded=json.loads((run/'run-info.json').read_text(encoding='utf-8'))
        if recorded.get('exit_code')!=0 or recorded.get('validation_exit_code')!=0:
            raise ValueError(f'Run has not completed validation: {run}')
    def configs(run):
        return {p.relative_to(run/'configs').as_posix():p.read_bytes() for p in (run/'configs').rglob('*.toml')}
    if not configs(root) or configs(before)!=configs(root):
        raise ValueError('Generated CCD/Create configurations differ or are absent')
    def case_key(row): return row['group'],row['variant'],row['units'],row['mode']
    previous={case_key(r):r for r in old['cases']}
    if previous.keys()!={case_key(r) for r in s['cases']}: raise ValueError('Baseline case matrix differs')
    payload['baseline_path']=before.as_posix()
    payload['baseline_fingerprint']=json.loads((before/'run-info.json').read_text(encoding='utf-8'))['source_tree_sha256']
    for row in s['cases']:
        prior=previous[case_key(row)]
        metrics={}
        for metric in ['mean_ms','p95_ms','p99_ms','allocated_bytes_per_tick','mb_per_tick','pending_packages']:
            x,y=prior[metric],row[metric]
            metrics[metric]=dict(before=x,after=y,change_percent=None if x in (None,0) or y is None else (y/x-1)*100)
        payload['comparison'].append(dict(group=row['group'],variant=row['variant'],units=row['units'],mode=row['mode'],metrics=metrics))
    (root/'comparison.json').write_text(json.dumps(dict(baseline=payload['baseline_path'],current=payload['path'],
        baseline_fingerprint=payload['baseline_fingerprint'],current_fingerprint=payload['fingerprint'],
        scope='Separate JVM runs with identical benchmark snapshots, workload and generated configs; repeats within a JVM are not independent processes or a confidence interval',
        origin_warning=payload['origin_warning'],
        cases=payload['comparison']),ensure_ascii=False,indent=2),encoding='utf-8')
page='''import { H1, H2, Text, Row, Select, Table, BarChart, LineChart, useState, useHostTheme } from "cursor/canvas";
const data = __DATA__;
const labels: Record<string,string> = {
 native_pump:"原生动力泵",booster_pump:"增压泵",omni_pump:"万向泵",native_single:"原生单罐",
 smart_single:"智能单罐 / 单流体",smart_four:"智能单罐 / 四流体",smart_cube_four:"智能八方块罐 / 四流体",
 direct:"物流 / 直接访问",bridge:"物流 / 桥接器",empty:"空场景"
};
const modes=[{value:"active",label:"持续工作"},{value:"idle",label:"空闲 / 监控"},{value:"starved",label:"缺料"},{value:"blocked",label:"堵塞"}];
const groups=[{value:"all",label:"全部分组"},{value:"transport",label:"输送"},{value:"storage",label:"储存"},{value:"logistics",label:"物流"}];
const f=(n:number)=>n.toFixed(3);
type ComparedMetric={before:number|null;after:number|null;change_percent:number|null};
type ComparedCase={group:string;variant:string;units:number;mode:string;metrics:Record<string,ComparedMetric>};
const comparisons:ComparedCase[]=data.comparison;
const delta=(m:ComparedMetric)=>m.change_percent===null?"—":`${m.change_percent>0?"+":""}${m.change_percent.toFixed(1)}%`;
const availableModes=modes.filter(m=>data.cases.some(r=>r.units>0&&r.mode===m.value));
const availableGroups=groups.filter(g=>g.value==="all"||data.cases.some(r=>r.group===g.value));
export default function PerformanceBaseline(){
 const t=useHostTheme();
 const [group,setGroup]=useState("all"),[mode,setMode]=useState(availableModes[0].value),[units,setUnits]=useState(String(Math.max(...data.cases.map(r=>r.units))));
 const rows=data.cases.filter(r=>r.units===Number(units)&&r.mode===mode&&(group==="all"||r.group===group));
 const comparedRows=comparisons.filter(r=>r.group==="control"||(r.units===Number(units)&&r.mode===mode&&(group==="all"||r.group===group)));
 const baseline=data.cases.find(r=>r.group==="control")!;
 const hasCadence=data.cases.every(r=>"observed_tick_hz" in r);
 const timelines: {variant:string;points:{ticks:number;heap_bytes:number;recent_p99_ms?:number}[];ticks:number;end_heap:number}[]=data.timelines.filter(r=>r.points.length>0);
 const latencyTimelines=timelines.filter(r=>r.points.every(o=>typeof o.recent_p99_ms==="number"));
 const sizes=[...new Set(data.cases.filter(r=>r.units>0).map(r=>r.units))].sort((a,b)=>a-b);
 return <main style={{background:t.bg.editor,color:t.text.primary,padding:28,maxWidth:1220,margin:"0 auto",lineHeight:1.65,fontSize:14}}>
 <H1>{data.realtime?"CCD 服务端性能复测 · 20 Hz 节拍":"CCD 服务端性能基线 · 第一阶段"}</H1>
 <Text>2026-11-30 · Create 6.0.10 · NeoForge 21.1.219 · Java {data.java} · 独立基础环境</Text>
 <div style={{display:"flex",gap:36,flexWrap:"wrap",padding:"20px 0",borderBottom:`1px solid ${t.stroke.primary}`}}>
   <div><strong style={{color:t.accent.primary,fontSize:22}}>{data.case_count}</strong><div>有效组合，守恒校验全部通过</div></div>
   <div><strong style={{fontSize:22}}>{data.sampled_ticks.toLocaleString()}</strong><div>逐 tick 计时样本</div></div>
   <div><strong style={{fontSize:22}}>{Math.max(...data.cases.map(r=>r.repeats))} 轮</strong><div>同 JVM，固定种子打乱场景顺序</div></div>
 </div>
 <p style={{color:t.text.secondary}}>{data.realtime?"这是按 20 Hz 节拍运行的 GameTest，等待置于工作计时之外；实际节拍经逐 tick 间隔校验。它仍不是多人专用服务器，也不代表客户端或真实网络表现。":"这是加速 GameTest，不能把采样 tick 数换算成同长度墙钟长时测试，不能把加速速度当作正常 TPS。"} 工作窗口包含周期供料、库存读取与原生接口取货，不等于完整 tickServer 方法计时。每组预热 {data.warmup} tick、采样 {data.ticks} tick。</p>
 <Row gap={12} wrap><Select value={group} onChange={setGroup} options={availableGroups}/><Select value={mode} onChange={setMode} options={availableModes}/><Select value={units} onChange={setUnits} options={sizes.map(n=>({value:String(n),label:`${n} 组`} ))}/></Row>
 {comparisons.length>0&&<section>
 <H2>优化前后：工作窗口与线程分配</H2>
 <Text>两次独立 JVM 运行，测试与节拍实现、场景参数、CCD/Create 配置一致。每组合各 {Math.max(...data.cases.map(r=>r.repeats))} 轮，每轮采样 {data.ticks} tick；{data.realtime?`20 Hz 下每轮约 ${data.ticks/20} 秒` : "加速运行，实际墙钟见结果 JSON"}。百分比为（优化后 / 优化前 − 1），不代表统计置信区间。空场景单独列出，未从设备耗时中扣除。</Text>
 {data.origin_warning&&<p style={{color:t.text.primary}}><strong>{data.origin_warning}</strong></p>}
 <Text size="small">横轴：场景；纵轴：P99 工作窗口耗时（ms）。来源：两次 summary.json；前次 {data.baseline_path.split("/").pop()}，本次 {data.path.split("/").pop()}，2026-11-30。</Text>
 <BarChart categories={comparedRows.map(r=>labels[r.variant])} series={[{name:"优化前 P99 / ms",data:comparedRows.map(r=>r.metrics.p99_ms.before!),tone:"neutral"},{name:"优化后 P99 / ms",data:comparedRows.map(r=>r.metrics.p99_ms.after!),tone:"info"}]} height={280} valueSuffix=" ms"/>
 <Table headers={["场景","均值 前→后 ms","均值变化","P99 前→后 ms","P99变化","分配 前→后 kB/t","分配变化","产出 前→后 mB/t"]}
 rows={comparedRows.map(r=>[labels[r.variant],`${f(r.metrics.mean_ms.before!)} → ${f(r.metrics.mean_ms.after!)}`,delta(r.metrics.mean_ms),`${f(r.metrics.p99_ms.before!)} → ${f(r.metrics.p99_ms.after!)}`,delta(r.metrics.p99_ms),r.metrics.allocated_bytes_per_tick.before===null||r.metrics.allocated_bytes_per_tick.after===null?"未测量":`${(r.metrics.allocated_bytes_per_tick.before/1000).toFixed(1)} → ${(r.metrics.allocated_bytes_per_tick.after/1000).toFixed(1)}`,delta(r.metrics.allocated_bytes_per_tick),`${r.metrics.mb_per_tick.before} → ${r.metrics.mb_per_tick.after}`])} striped/>
 <Text size="small">优化前源码指纹：{data.baseline_fingerprint}。本次指纹及范围限制见下方；两次均包含启动时工作区已有修改。</Text>
 </section>}
 <H2>同规模场景：耗时与吞吐量</H2>
 <p style={{color:t.text.secondary}}>横轴：设备与负载变体；纵轴：服务端工作窗口耗时（ms）。图中为重复结果的中位数；P99 是各轮 P99 的中位数。空场景均值 {f(baseline.mean_ms)} ms，仅作背景参考，未从设备结果直接扣除。</p>
 <BarChart categories={rows.map(r=>labels[r.variant])} series={[{name:"平均窗口耗时 / ms",data:rows.map(r=>r.mean_ms),tone:"info"},{name:"P99 窗口耗时 / ms",data:rows.map(r=>r.p99_ms),tone:"neutral"}]} height={330} valueSuffix=" ms"/>
 <Text size="small">来源：{data.path.split("/").pop()}；起始 UTC {data.started}；采样时段见每组 CSV 与 results.json；组数、配置、原始数据均已归档。</Text>
 <Table headers={["场景","均值 ms","均值轮间范围 ms","P95 ms","P99 ms","实际产出 mB/t","线程分配 kB/t","未取包裹",...(hasCadence?["实际节拍 Hz"]:[])]}
 rows={rows.map(r=>[labels[r.variant],f(r.mean_ms),r.mean_ms_range.map(f).join(" – "),f(r.p95_ms),f(r.p99_ms),r.mb_per_tick.toFixed(1),r.allocated_bytes_per_tick===null?"未测量":(r.allocated_bytes_per_tick/1000).toFixed(1),r.pending_packages,...(hasCadence&&"observed_tick_hz" in r?[Number(r.observed_tick_hz).toFixed(3)]:[])])}
 columnAlign={["left","right","right","right","right","right","right","right","right"]} striped/>
 {data.realtime&&latencyTimelines.length>0&&<section>
 <H2>滚动尾延迟：每 600 tick 的 P99 工作窗口</H2>
 <Text size="small">横轴：采样 tick；纵轴：对应 600 tick 窗口内的 P99（ms）。不同于上表整段 P99；只显示完整的中途检查窗口。</Text>
 <LineChart categories={latencyTimelines[0].points.map(o=>String(o.ticks))}
 series={latencyTimelines.map(r=>({name:labels[r.variant],data:r.points.map(o=>o.recent_p99_ms!)}))} height={280} valueSuffix=" ms"/>
 <Text size="small">来源：本次 results.json 的 recent_p99_ms，按相同 tick 对齐；各场景顺序执行，不代表同一时刻。</Text>
 </section>}
 {data.realtime&&timelines.length>0&&<section>
 <H2>堆用量趋势：周期回收与库存稳定性</H2>
 <Text size="small">横轴：采样 tick（20 Hz 下每 600 tick 约 30 秒）；纵轴：JVM 堆用量 MiB。按相同 tick 对齐，实际墙钟见记录。采样末尾补入最终堆读数。GC 前后锯齿不等于泄漏，短时采样不能证明长期稳定性。</Text>
 <LineChart categories={[...timelines[0].points.map(o=>String(o.ticks)),String(timelines[0].ticks)]}
 series={timelines.map(r=>({name:labels[r.variant],data:[...r.points.map(o=>o.heap_bytes/1048576),r.end_heap/1048576]}))} height={280} valueSuffix=" MiB"/>
 <Text size="small">来源：本次 results.json 的每 600 tick 观察记录及期末值；各场景顺序执行，曲线不是同时运行的数据。</Text>
 </section>}
 <H2>如何解读</H2>
 <div style={{display:"grid",gridTemplateColumns:"repeat(auto-fit,minmax(300px,1fr))",gap:24}}>
 <section><strong>先确认相同工作量</strong><p>原生单罐与单流体智能单罐可直接对照。四流体组每周期执行四倍流体 IO；八方块组在 256 组时实际有 2,048 个储罐方块。增压泵流量也高于原生泵，不能把更高的总开销直接视为更差效率。</p></section>
 <section><strong>观察尾延迟与分配</strong><p>表中保留轮间均值范围。分配是服务端线程在观测窗口内的分配量，包含测试驱动和采样成本；GC 为整个 JVM。起止堆差值不能证明内存泄漏。JFR 热点运行另外记录，不混入此图。</p></section>
 </div>
 <H2>覆盖范围与尚未覆盖</H2>
 <ul><li>本次实测变体：{[...new Set(data.cases.filter(r=>r.units>0).map(r=>labels[r.variant]))].join("、")}。仅代表所选工作负载与规模。</li>
 <li>尚未覆盖：仪表自身完整调度、承诺与实物运输收货循环、合装拆包、分支/环路/阀门持续切换、多玩家网络、小时级运行、可选模组矩阵及客户端渲染。</li>
 <li>此次测试基于工作区内容，包含既有未提交修改。原始指纹优先于仅看提交号。源基线：{data.source.slice(0,7)}；源码与资源 SHA-256：{data.fingerprint}。</li></ul>
 <p><a href={data.path+"/summary.json"} style={{color:t.text.link}}>完整汇总 JSON</a> · <a href={data.path+"/results.json"} style={{color:t.text.link}}>逐轮结果 JSON</a> · <a href="F:/others/create-copper-dynamics/docs/performance-suite.md" style={{color:t.text.link}}>方法、限制与复测命令</a></p>
 </main>;
}
'''.replace('__DATA__',json.dumps(payload,ensure_ascii=False,separators=(',',':')))
a.canvas.write_text(page,encoding='utf-8')
print(a.canvas.resolve())
