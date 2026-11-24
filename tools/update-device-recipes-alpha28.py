"""Apply the user's device crafting layouts, retaining feature conditions."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources/data/ccd/recipe'


def write(name, result, pattern=None, key=None, ingredients=None, mechanical=False):
    if ingredients is not None:
        data = {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                'ingredients': [{'item': item} for item in ingredients]}
    else:
        data = {'type': 'create:mechanical_crafting' if mechanical else 'minecraft:crafting_shaped',
                'pattern': pattern, 'key': {symbol: {'item': item} for symbol, item in key.items()}}
        if mechanical:
            data['accept_mirrored'] = False
        else:
            data['category'] = 'misc'
    data['result'] = {'id': 'ccd:' + result, 'count': 1}
    features = {result}
    items = ingredients if ingredients is not None else key.values()
    features.update(item.split(':', 1)[1] for item in items if item.startswith('ccd:'))
    data['neoforge:conditions'] = [{'type': 'ccd:content_enabled', 'feature': feature} for feature in sorted(features)]
    (ROOT / (name + '.json')).write_text(json.dumps(data, indent=2) + '\n', encoding='utf-8')


def shaped(result, pattern, **key):
    write(result, result, pattern, key)


write('booster_pump', 'booster_pump', ingredients=['create:gearbox', 'create:fluid_pipe'])
write('bidirectional_fluid_pump', 'bidirectional_fluid_pump', ingredients=['create:brass_sheet', 'ccd:booster_pump'])
shaped('redstone_fluid_pump', ['PT', 'I '], P='ccd:bidirectional_fluid_pump', T='minecraft:redstone_torch', I='create:iron_sheet')
shaped('redstone_fluid_valve', ['PI', 'R '], P='create:fluid_pipe', I='create:iron_sheet', R='minecraft:redstone')
shaped('buffer_pump', ['P', 'D'], P='create:mechanical_pump', D='create:item_drain')
shaped('portable_fluid_pump', ['PG', 'CK'], P='create:fluid_pipe', G='create:golden_sheet', C='create:hand_crank', K='minecraft:dried_kelp')
shaped('fluid_transmitter', [' B ', 'PHP', ' T '], B='create:brass_sheet', P='create:fluid_pipe', H='minecraft:hopper', T='create:electron_tube')
shaped('fluid_access_port', ['C', 'P', 'T'], C='create:copper_casing', P='create:fluid_pipe', T='create:electron_tube')
write('fluid_bridge', 'fluid_bridge', ingredients=['ccd:fluid_access_port', 'ccd:fluid_access_port'])
shaped('smart_fluid_tank', [' C ', 'TFT', ' C '], C='create:railway_casing', T='create:electron_tube', F='create:fluid_tank')
shaped('horizontal_smart_fluid_tank', [' T ', 'CFC', ' T '], C='create:railway_casing', T='create:electron_tube', F='create:fluid_tank')
shaped('smart_faucet', ['FB', 'T '], F='ccd:faucet', B='create:brass_sheet', T='create:electron_tube')
shaped('smart_fluid_hatch', ['HB', 'T '], H='ccd:fluid_hatch', B='create:brass_sheet', T='create:electron_tube')
shaped('copper_collection_grate', ['D', 'C', 'P'], D='create:item_drain', C='create:chute', P='create:fluid_pipe')
shaped('smart_collection_grate', ['B', 'G', 'T'], B='create:brass_sheet', G='ccd:copper_collection_grate', T='create:electron_tube')
shaped('fluid_atomizer', [' T ', 'CFC', ' S '], T='create:electron_tube', C='create:copper_sheet', F='create:encased_fan', S='create:fluid_tank')
write('copper_water_supply', 'copper_water_supply', [' CCC ', 'CWPWC', 'CPOPC', 'CWBWC', ' CCC '],
      {'C': 'create:copper_casing', 'W': 'minecraft:water_bucket', 'P': 'create:mechanical_pump', 'O': 'minecraft:conduit', 'B': 'ccd:copper_water_basin'}, mechanical=True)
shaped('copper_water_basin', ['FW ', 'CTC', ' C '], F='ccd:faucet', W='minecraft:water_bucket', C='create:copper_sheet', T='create:fluid_tank')
shaped('flow_meter', ['SCR'], S='create:stressometer', C='create:copper_casing', R='create:speedometer')
shaped('fluid_packager', [' I ', 'CTC', 'RCR'], I='minecraft:iron_ingot', C='minecraft:copper_ingot', T='create:fluid_tank', R='minecraft:redstone')
shaped('fluid_repackager', ['B', 'P'], B='create:brass_ingot', P='ccd:fluid_packager')
write('fluid_gauge', 'fluid_gauge', ingredients=['create:factory_gauge', 'create:mechanical_pump'])
shaped('tank_blaze_burner', ['B', 'T'], B='create:blaze_burner', T='create:fluid_tank')

pumps = ['booster_pump', 'turning_booster_pump', 'vertical_turning_booster_pump']
existing = {
    ('booster_pump', 'turning_booster_pump'): 'turning_booster_pump',
    ('turning_booster_pump', 'booster_pump'): 'booster_pump_from_turning',
    ('turning_booster_pump', 'vertical_turning_booster_pump'): 'vertical_turning_booster_pump_from_turning_booster_pump',
    ('vertical_turning_booster_pump', 'turning_booster_pump'): 'turning_booster_pump_from_vertical_turning_booster_pump',
}
for source in pumps:
    for target in pumps:
        if source != target:
            write(existing.get((source, target), target + '_from_' + source), target, ingredients=['ccd:' + source])
write('smart_fluid_tank_conversion', 'smart_fluid_tank', ingredients=['ccd:horizontal_smart_fluid_tank'])
write('horizontal_smart_fluid_tank_conversion', 'horizontal_smart_fluid_tank', ingredients=['ccd:smart_fluid_tank'])
