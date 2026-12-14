"""Check locale coverage and printf argument consistency without an Android device."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1] / 'app/src/main/res'
def read(folder):
    return {(node.tag, node.attrib['name']): node for node in ET.parse(root / folder / 'strings.xml').getroot()}
def placeholders(text):
    return sorted(re.findall(r'%(?:\d+\$)?[sd]', text or ''))

base = read('values')
for language in ('pl', 'es', 'de', 'pt', 'it', 'ko', 'ja'):
    translated = read(f'values-{language}')
    assert translated.keys() == base.keys(), f'{language}: resource names differ'
    for key, node in translated.items():
        source = base[key]
        if node.tag == 'plurals':
            for item in node:
                equivalent = source.find(f"item[@quantity='{item.attrib['quantity']}']")
                if equivalent is None:
                    equivalent = source.find("item[@quantity='other']")
                expected = placeholders(equivalent.text)
                assert placeholders(item.text) == expected, (language, key, item.attrib)
        else:
            assert placeholders(node.text) == placeholders(source.text), (language, key)
    print(f'{language}: {len(translated)} resources and format arguments verified')
