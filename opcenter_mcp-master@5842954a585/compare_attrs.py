import xml.etree.ElementTree as ET
from collections import defaultdict

# Parse both files
export_tree = ET.parse('Import XML R&D/Subclass PN/With New Table/Export/export.xml')
generated_tree = ET.parse('Import XML R&D/Subclass PN/With New Table/Generated/generated_fixed8.xml')

export_root = export_tree.getroot()
generated_root = generated_tree.getroot()

# Build field dictionaries keyed by (CDOName, FieldName)
def get_all_fields(root):
    fields = {}
    for cdo_def in root.findall('.//CDODefinition'):
        # Get the CDO name
        cdo_name_elem = cdo_def.find('.//CDOName')
        if cdo_name_elem is None or not cdo_name_elem.text:
            continue
        cdo_name = cdo_name_elem.text.strip()

        # Get field definitions
        field_defs = cdo_def.find('.//CDOFieldDefinitions')
        if field_defs is None:
            continue

        for field in field_defs.findall('CDOFieldDefinition'):
            attrs = field.find('Attributes')
            if attrs is None:
                continue

            # Get field name
            field_name_elem = attrs.find('CDOFieldName')
            if field_name_elem is None or not field_name_elem.text:
                continue
            field_name = field_name_elem.text.strip()

            key = (cdo_name, field_name)

            # Build dict of all attributes
            field_dict = {}
            for child in attrs:
                if child.text:
                    field_dict[child.tag] = child.text.strip()
                else:
                    field_dict[child.tag] = ''
            fields[key] = field_dict
    return fields

export_fields = get_all_fields(export_root)
generated_fields = get_all_fields(generated_root)

print(f'Found {len(export_fields)} fields in export')
print(f'Found {len(generated_fields)} fields in generated')
print()

# Compare field attributes
mismatches = []
missing_in_generated = []
extra_in_generated = []

for key in export_fields:
    if key not in generated_fields:
        missing_in_generated.append(key)
    else:
        exp = export_fields[key]
        gen = generated_fields[key]

        # Compare all attributes
        all_attrs = set(exp.keys()) | set(gen.keys())
        for attr in all_attrs:
            exp_val = exp.get(attr, '')
            gen_val = gen.get(attr, '')
            if exp_val != gen_val:
                mismatches.append({
                    'cdo': key[0],
                    'field': key[1],
                    'attr': attr,
                    'export': exp_val,
                    'generated': gen_val
                })

for key in generated_fields:
    if key not in export_fields:
        extra_in_generated.append(key)

print('=== ATTRIBUTE-LEVEL COMPARISON ===')
print()

if missing_in_generated:
    print(f'Missing in generated ({len(missing_in_generated)}):')
    for cdo, name in sorted(missing_in_generated)[:10]:
        print(f'  - {cdo}.{name}')
    if len(missing_in_generated) > 10:
        print(f'  ... and {len(missing_in_generated) - 10} more')
    print()

if extra_in_generated:
    print(f'Extra in generated ({len(extra_in_generated)}):')
    for cdo, name in sorted(extra_in_generated)[:10]:
        print(f'  - {cdo}.{name}')
    if len(extra_in_generated) > 10:
        print(f'  ... and {len(extra_in_generated) - 10} more')
    print()

if mismatches:
    print(f'Attribute mismatches ({len(mismatches)}):')
    # Group by attribute type
    by_attr = defaultdict(list)
    for m in mismatches:
        by_attr[m['attr']].append(m)

    for attr, items in sorted(by_attr.items()):
        print(f'\n  {attr} ({len(items)} mismatches):')
        for m in items[:5]:
            print(f'    {m["cdo"]}.{m["field"]}:')
            print(f'      Export:    "{m["export"]}"')
            print(f'      Generated: "{m["generated"]}"')
        if len(items) > 5:
            print(f'    ... and {len(items) - 5} more')
else:
    print('NO ATTRIBUTE MISMATCHES FOUND!')

print()
print('=== SUMMARY ===')
print(f'Fields in export: {len(export_fields)}')
print(f'Fields in generated: {len(generated_fields)}')
print(f'Missing: {len(missing_in_generated)}')
print(f'Extra: {len(extra_in_generated)}')
print(f'Attribute mismatches: {len(mismatches)}')

if not mismatches and not missing_in_generated and not extra_in_generated:
    print('\n*** ALL FIELDS AND ATTRIBUTES MATCH PERFECTLY! ***')
