#!/usr/bin/env python3
"""Checks that every ingredient of every machine recipe can be obtained.
Run from the project folder:  python3 tools/audit_progression.py"""
import json, glob, os, sys
R = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'data', 'mineralworks', 'recipe')
# things the player gets without this mod (vanilla / Create, farmable or mineable)
BASE = {'minecraft:sand','minecraft:gravel','minecraft:cobblestone','minecraft:obsidian','minecraft:glowstone_dust',
        'minecraft:bone_meal','minecraft:iron_nugget','minecraft:water_bucket','minecraft:lava_bucket','minecraft:diamond',
        'minecraft:bone_block','minecraft:bone','create:brass_sheet','create:electron_tube','create:brass_casing',
        'create:precision_mechanism','create:shaft','create:polished_rose_quartz','minecraft:netherite_ingot'}
made = {}
def add(item, src): made.setdefault(item, []).append(src)
for f in glob.glob(R + '/machine/*.json'):
    d = json.load(open(f)); n = os.path.basename(f)[:-5]
    add(d['output'], d['machine'] + ':' + n)
    for r in d.get('refunds', []): add(r['item'], d['machine'] + ':' + n + ' (refund)')
for f in glob.glob(R + '/*.json'):
    d = json.load(open(f)); n = os.path.basename(f)[:-5]
    res = d.get('result')
    if isinstance(res, dict): add(res.get('id') or res.get('item'), 'crafting:' + n)
    for r in d.get('results', []) or []:
        add(r.get('id') or r.get('item'), 'crafting:' + n)
bad = 0
print('%-48s %s' % ('machine recipe input', 'comes from'))
for f in sorted(glob.glob(R + '/machine/*.json')):
    d = json.load(open(f))
    for i in d['inputs']:
        it = i['item']
        src = 'base game' if it in BASE else ', '.join(made.get(it, []))
        if not src:
            src = '*** NOWHERE ***'; bad += 1
        print('%-48s %s' % (os.path.basename(f)[:-5] + ' <- ' + it.split(':')[1], src))
print('\nPROBLEMS:', bad)
sys.exit(1 if bad else 0)
