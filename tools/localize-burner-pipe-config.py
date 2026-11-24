from pathlib import Path
import json
root=Path(__file__).resolve().parents[1]
for loc in ['zh_cn','en_us']:
 p=root/f'src/main/resources/assets/ccd/lang/{loc}.json';d=json.loads(p.read_text(encoding='utf-8'))
 d['ccd.configuration.content.vanilla_burner_pipe_fueling']='原版燃烧室管道供液' if loc=='zh_cn' else 'Original Blaze Burner Pipe Fueling'
 d['ccd.configuration.content.vanilla_burner_pipe_fueling.tooltip']='默认关闭。允许 CCD 为原版烈焰人燃烧室提供管道液体燃料接口。不影响其他模组的接口、移液臂供料或储罐燃烧室。重启游戏或服务器后生效。' if loc=='zh_cn' else 'Off by default. Adds CCD pipe fluid-fuel access to the original Blaze Burner. Other mods’ interfaces, Fluid Arm fueling and the Tank Blaze Burner are unaffected. Restart the game or server to apply.'
 p.write_text(json.dumps(d,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
