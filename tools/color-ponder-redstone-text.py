"""Color captions following lever activation without changing their text or timing."""
import json
from pathlib import Path

root = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/ccd/ponder/imported'
targets = {
    'bidirectional_fluid_pump_1': 'legacy_9',
    'copper_collection_grate_1': 'legacy_24',
    'fluid_access_port_1': 'legacy_23',
    'fluid_atomizer_1': 'legacy_18',
    'fluid_atomizer_3': 'legacy_12',
    'fluid_bridge_1': 'legacy_20',
    'fluid_transmitter_1': 'legacy_11',
}
for name, step_id in targets.items():
    path = root / f'{name}.json'
    data = json.loads(path.read_text(encoding='utf-8'))
    step = next(step for step in data['steps'] if step['id'] == step_id)
    assert step['type'] == 'text'
    step['color'] = 'red'
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
