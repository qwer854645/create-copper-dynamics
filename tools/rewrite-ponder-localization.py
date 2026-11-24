"""Regenerate only CCD scene text from the rebuilt storyboards."""
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / 'src/main/java/dev/ccd/client/ponder/CCDPonderScenes.java'
TEXT = {
    'tank_burner': ['使用储罐烈焰人燃烧室', '通常，烈焰人燃烧室需要手动添加燃料', '通过底部的储罐，烈焰人可以直接喝到燃料了', '使用动力泵输入液体燃料，烈焰人便会开始燃烧', '也可以添加固体燃料，或使用流体机械臂补充储罐中的燃料'],
    'redstone_pump': ['使用红石双向动力泵', '红石双向动力泵可以通过红石信号切换输送方向', '没有红石信号时，朝仪表盘上绿色方向输送液体', '接收到红石信号时，向仪表盘上红色方向输送液体'],
    'booster_pumping': ['使用增压泵输送流体', '为增压泵提供动力，流体便会沿箭头方向输送', '更高的压力和更远的输送距离，需要消耗更多应力', '使用扳手调转泵头，可以反转流体的输送方向'],
    'bidirectional_pump': ['通过转向控制输送方向', '双向动力泵的输送方向随转动方向改变', '反转动力，流体的输送方向也会随之改变'],
    'turning_pump': ['转角输送流体', '两个相邻的管口，可以在输送时改变流体的流向', '传动轴与两个管口处在同一平面上', '使用扳手调整朝向，使管口和传动轴与装置相连'],
    'vertical_turning_pump': ['为转角泵连接动力', '两个相邻的管口，可以在输送时改变流体的流向', '贯穿的传动轴垂直于两个管口所在的平面', '使用扳手调整朝向，使管口和传动轴与装置相连'],
    'portable_pump': ['手动操作便携泵', '右击便携泵，可以手动使其短暂转动', '潜行时操作，可以朝相反方向转动', '需要持续输送时，也可以连接传动轴'],
    'buffered_delivery': ['输出缓冲泵中的流体', '使用容器或流体管道向缓冲泵中装入流体', '接入动力，储存的流体便会从出口送出', '缓冲泵可以储存两桶流体，耗尽后需要重新补充'],
    'creative_supply': ['选择无限供应的流体', '使用装有流体的容器选择种类，储罐便会持续供应这种流体', '通过侧面的设置，也可以允许储罐向世界中放置流体', '使用扳手调整出口朝向'],
    'fluid_switching': ['切换流体通路', '银色管口是两条通路共用的入口', '没有红石信号时，流体可以直通另一端', '接入红石信号，共用管口便会连向侧面的支路'],
    'redstone_valving': ['开关流体通路', '没有红石信号时，流体可以通过阀门', '接入红石信号，就能关闭这条通路', '撤去信号，通路重新打开；流体仍需要动力泵输送'],
    'omni_pumping': ['为全向泵分配管口', '使用扳手点击各个面，设置对应的用途', '为传动轴口接入动力，流体便会从输入口送往输出口', '关闭输出口，泵也会停止从来源容器取液'],
    'flow_metering': ['观察管道中的流量', '将流量计接在管道中，就能观察流体的流动', '通过的流体越多，指针偏转越大；工程师护目镜可以显示具体流量', '流体停止流动后，指针也会回到零位'],
    'fluid_transfer': ['在容器之间传递流体', '将流体传送器从一个容器朝向另一个容器', '它不需要旋转动力，就能分批传递流体', '接入红石信号，可以暂停传递'],
    'fluid_hatches': ['通过流体舱口存取流体', '流体舱口可以存取背后容器中的流体', '手持容器右击正面，即可取出或放回流体'],
    'smart_hatch': ['选择通过舱口的流体', '在智能流体舱口上设置流体样本或流体过滤器', '只有符合条件的流体，才能通过这个舱口'],
    'fluid_access': ['为容器增加流体连接', '将流体接口贴在容器上，就能增加连接管道的位置', '其余各面都能存取同一个容器中的流体', '接入红石信号，可以断开这些连接'],
    'fluid_bridge': ['连接两个流体容器', '流体桥可以同时存取两端的容器', '为两端设置过滤条件，可以将不同流体分别送入对应容器', '两端需要直接连接容器，接口和流体桥不能互相延长'],
    'smart_tanks': ['在同一储罐中存放多种流体', '将储罐堆叠起来，就能合并储存空间', '多种流体可以共用一个储罐，它们的总量占用储罐容量', '使用扳手，可以打开或关闭观察窗'],
    'horizontal_tanks': ['搭建横向储罐', '沿水平方向摆放，可以延长这个储罐', '多种流体可以共用一个储罐，它们的总量占用储罐容量', '使用扳手，可以打开或关闭观察窗'],
    'fluid_faucets': ['用龙头倒出流体', '打开龙头，背后容器中的流体就会倒入下方的容器', '可以手动关闭龙头，也可以用红石信号暂停出液'],
    'smart_faucet': ['使用智能龙头灌注物品', '将智能龙头放在置物台或传送带上方两格处', '长按右键打开过滤槽设置，选择流体过滤或产物过滤', '符合灌注配方时，下方的空瓶便会被灌满'],
    'fluid_atomizing': ['使用雾化器洗涤物品', '为雾化器装入水并接入动力，吹出的气流就能洗涤物品', '粉碎铁矿石洗涤后会得到铁粒，也有机会洗出红石', '过滤槽为空时，每次红石脉冲都会循环切换该流体可用的加工方式'],
    'atomizer_output_filter': ['选择雾化器的加工产物', '如果配方不能产出选中的物品，原料就会留在原处', '选中铁粒后就能继续洗涤，红石仍有机会作为副产物出现', '过滤器选择加工产物，装入的流体决定加工方式'],
    'fluid_collection': ['收集上方的流体', '流体接触集液栅后，就会被收集到下方的容器中'],
    'smart_collection': ['选择收集的流体', '流体接触集液栅后，就会被收集到下方的容器中', '设置流体样本或流体过滤器，就能选择收集的种类', '红色标记亮起时，红石信号暂停了收集和排液'],
    'water_supply': ['自动为容器供水', '供水箱可以不断向相邻容器补充水', '接入红石信号会暂停自动供水，仍可用桶或管道取水'],
    'water_basin': ['从水盆中取水', '水盆中的水不会用完，可以直接用容器取水', '也可以通过管道，用动力泵抽出水', '潜行时向水盆倒入流体，可以将它丢弃'],
    'fluid_packaging': ['打包与拆包流体', '将流体打包机背面对接到需要取液的容器', '接入红石信号，流体便会装入铜包裹', '将铜包裹送入流体打包机，可以把其中的流体存入容器', '背后是物品容器时，黄铜包裹中的物品会存入其中，流体则分装成铜包裹送出'],
    'fluid_repackaging': ['将同一订单重新打包', '在重打包机背后的容器中，收集同一订单的包裹', '订单完整后，物品和流体可以一同装入黄铜包裹', '重新打包的包裹会保留地址，继续前往目的地'],
    'fluid_arm_setup': ['设置流体机械臂的搬运位置', '手持流体机械臂，选中需要取液的舱口', '再次点击另一个舱口，将其设为输出', '放置机械臂并接入动力，它便会在选中的位置之间搬运流体', '南北两面的设置选择调度方式，东西两面的槽位设置过滤和灌注模式'],
    'arm_filling': ['使用流体机械臂灌注物品', '将置物台或传送带选为机械臂的输出', '长按右键打开过滤槽设置，选择灌注物品；该槽位也会切换为产物过滤', '灌注仅消耗配方所需的流体，剩余流体仍保留在机械臂中'],
    'fluid_ordering': ['为容器维持流体库存', '使用流体仪表点击库存链接器，选择对应的物流网络', '将仪表装在收货的打包机上，选择流体和需要维持的数量', '送达的包裹会补足缺少的流体，运输途中的包裹也会计入库存', '将目标数量设为零，可以只查看库存'],
    'fluid_filtering': ['设置流体过滤条件', '手持流体过滤器打开界面，用装有流体的容器复制样本', '选择允许或拒绝这些流体，再把过滤器放入设备的槽位', '流体属性过滤器还可以按标签或来源模组等属性筛选'],
    'metal_buckets': ['携带更多流体', '手持桶右击容器，可以从中取出流体', '铜桶和黄铜桶可以容纳多桶同一种流体', '潜行右击可以将流体倒回容器，向世界中放置时每次倒出一桶'],
}


def build():
    source = SOURCE.read_text(encoding='utf-8')
    methods = dict(re.findall(r'(?:public|private) static void (\w+)\([^\n]*\)\{\n(.*?)(?=\n    (?:public|private) static|\n\})', source, re.S))
    conditional = {
        'turning_pump': ('corner', False), 'vertical_turning_pump': ('corner', True),
        'smart_tanks': ('storage', False), 'horizontal_tanks': ('storage', True),
        'fluid_faucets': ('faucetScene', False), 'smart_faucet': ('faucetScene', True),
        'fluid_collection': ('collect', False), 'smart_collection': ('collect', True),
    }
    english = {}
    for name, body in methods.items():
        if name in {v[0] for v in conditional.values()}:
            variants = [(key, flag) for key, (method, flag) in conditional.items() if method == name]
        else:
            match = re.search(r'start\(b,"([^"]+)",', body)
            if not match:
                continue
            variants = [(match[1], False)]
        for scene, flag in variants:
            expanded = re.sub(r'(?:vertical|horizontal|smart)\?"([^"]+)":"([^"]+)"', lambda m: '"' + m[1 if flag else 2] + '"', body)
            if name == 'faucetScene':
                a, b = expanded.split('if(!smart){', 1)[1].split('else{', 1)
                expanded = expanded.split('if(!smart){', 1)[0] + (b if flag else a)
            if name == 'collect' and not flag:
                expanded = expanded.split('if(smart){', 1)[0]
            header = re.search(r'start\(b,"[^"]+","([^"]+)"\)', expanded)[1]
            lines = re.findall(r'say\(s,u,[^;]*?,"([^"]+)"\)', expanded)
            assert len(TEXT[scene]) == len(lines) + 1, (scene, lines)
            english[scene] = [header, *lines]
    assert english.keys() == TEXT.keys(), TEXT.keys() - english.keys()
    for locale, entries in [('en_us', english), ('zh_cn', TEXT)]:
        path = ROOT / f'src/main/resources/assets/ccd/lang/{locale}.json'
        data = json.loads(path.read_text(encoding='utf-8'))
        data = {key: value for key, value in data.items() if not key.startswith('ccd.ponder.')}
        for scene, lines in entries.items():
            for i, text in enumerate(lines):
                data[f'ccd.ponder.{scene}.' + ('header' if i == 0 else f'text_{i}')] = text
        path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(f'Localized {len(english)} scenes, {sum(len(v)-1 for v in english.values())} captions per language')


if __name__ == '__main__':
    build()
