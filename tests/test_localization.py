"""Catch incomplete resources and mismatched formatted translations before packaging."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

root = Path(__file__).parents[1]
res = root / 'app/src/main/res'
def strings(directory):
    nodes = list(ET.parse(res / directory / 'strings.xml').getroot())
    values = {node.attrib['name']: node.text or '' for node in nodes}
    assert len(nodes) == len(values), 'Duplicate string resource'
    return values

en, ko = strings('values'), strings('values-ko')
assert en.keys() == ko.keys(), 'A language is missing strings'
assert all(en.values()) and all(ko.values())
assert not any(re.search('[가-힣]', value) for value in en.values()), 'Korean text in English resources'
for key in en:
    fields = lambda value: sorted(re.findall(r'%(\d+\$[ds])', value))
    assert fields(en[key]) == fields(ko[key]), f'Format arguments differ: {key}'

java = root / 'app/src/main/java/org/traveler/therawatch'
refs = set()
for path in java.glob('*.java'):
    source = path.read_text()
    refs.update(re.findall(r'R\.string\.(\w+)', source))
    if path.name not in ('Store.java', 'Countries.java', 'L.java'):
        assert not re.search('[가-힣]', source), f'Untranslated hardcoded UI: {path.name}'
assert refs <= en.keys(), f'Undefined string references: {refs - en.keys()}'
assert '.TaxonApp' in (root / 'app/src/main/AndroidManifest.xml').read_text()
assert 'Appearance.labels()' in (java / 'MainActivity.java').read_text()
print(f'Passed: {len(en)} complete English/Korean resources, matching format arguments, no hardcoded Korean UI.')
