"""Writes what parasites drop and every recipe: python tools/data/build.py

Everything lands in src/main/resources/data/hollowstar. Change the numbers here, not in the JSON files,
or the next run overwrites the change.
"""
import json
import shutil
from pathlib import Path

DATA = Path(__file__).resolve().parents[2] / 'src/main/resources/data/hollowstar'


def write(path, content):
    path = DATA / f'{path}.json'
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(content, indent=2) + '\n', encoding='utf-8', newline='\n')


def full(name):
    """tissue -> hollowstar:tissue, but #tags and minecraft names stay as they are."""
    return name if ':' in name else f'hollowstar:{name}'


# ---------------------------------------------------------------- drops

# One value for each of the stages 1 to 4: how likely it is, and how many there are then.
TISSUE = [(1, 2), (1, 3), (2, 4), (3, 6)]
VENOM = [(0.12, 1), (0.25, 1), (0.45, 1), (0.8, (1, 2))]
BONE = [(0.15, 1), (0.35, 1), (0.6, (1, 2)), (1, (1, 3))]
CHITIN = [(0.05, 1), (0.25, 1), (0.5, (1, 2)), (1, (2, 4))]
# Hosts that had more of it to begin with give this on top. Who they are is in tags/entity_type.
SPECIALTY = [(0.3, 1), (0.5, 1), (0.75, (1, 2)), (1, (1, 3))]
APEX = 0.25

HOSTS = {
    'bony': ['apex_people', 'apex_beasts', 'hugger', 'burrower', 'flyer', 'healer', '#minecraft:skeletons', 'minecraft:skeleton_horse', 'minecraft:wither'],
    'venomous': ['apex_wings', 'spitter', 'bloater', 'screamer', 'queen', 'infected_spider', 'minecraft:cave_spider', 'minecraft:bee', 'minecraft:pufferfish', 'minecraft:witch', 'minecraft:bogged',
                 'minecraft:slime', 'minecraft:frog', 'minecraft:snow_golem'],
    'shelled': ['apex_water', 'apex_things', 'bulwark', 'tendril', 'minecraft:armadillo', 'minecraft:turtle', 'minecraft:shulker', 'minecraft:guardian', 'minecraft:elder_guardian', 'minecraft:nautilus',
                'minecraft:zombie_nautilus', 'minecraft:silverfish', 'minecraft:endermite', 'minecraft:iron_golem', 'minecraft:ender_dragon'],
}

KNIFE = {'type': 'minecraft:entity_properties', 'entity': 'direct_attacker',
         'predicate': {'minecraft:equipment': {'mainhand': {'items': 'hollowstar:dissection_knife'}}}}


def item(name, count=1, looting=False):
    modifiers = []
    if count != 1:
        modifiers.append({'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': count[0], 'max': count[1]}})
    if looting:
        modifiers.append({'type': 'minecraft:enchanted_count_increase', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}, 'enchantment': 'minecraft:looting'})
    entry = {'type': 'minecraft:item', 'name': full(name)}
    if modifiers:
        entry['modifier'] = modifiers
    return entry


def pool(entries, *conditions):
    out = {'rolls': 1, 'entries': entries if isinstance(entries, list) else [entries]}
    if len(conditions) == 1:
        out['condition'] = conditions[0]
    elif conditions:
        out['condition'] = {'type': 'minecraft:all_of', 'terms': list(conditions)}
    return out


def chance(value, per_level=0.06):
    if value >= 1:
        return []
    return [{'type': 'minecraft:random_chance_with_enchanted_bonus', 'unenchanted_chance': value, 'enchantment': 'minecraft:looting',
             'enchanted_chance': {'type': 'minecraft:linear', 'base': round(value + per_level, 3), 'per_level_above_first': per_level}}]


def host(tag):
    return {'type': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {'minecraft:entity_type': f'#hollowstar:{tag}'}}


def table(name, pools):
    write(f'loot_table/{name}', {'type': 'minecraft:entity', 'pools': pools, 'random_sequence': f'hollowstar:{name}'})


def drops():
    for tag, hosts in HOSTS.items():
        write(f'tags/entity_type/{tag}', {'values': [h if h.startswith('#') else full(h) for h in hosts]})
    for stage in range(4):
        pools = [pool(item('infected_tissue', TISSUE[stage], looting=True))]
        for name, numbers, tag in (('venom_sac', VENOM, 'venomous'), ('mutated_bone', BONE, 'bony'), ('chitin_plate', CHITIN, 'shelled')):
            pools.append(pool(item(name, numbers[stage][1]), *chance(numbers[stage][0])))
            pools.append(pool(item(name, SPECIALTY[stage][1]), host(tag), *chance(SPECIALTY[stage][0])))
        pools.append(pool([item('infected_tissue'), item('venom_sac'), item('mutated_bone')], KNIFE))  # it is a tool for this
        if stage == 3:
            pools.append(pool(item('apex_core'), {'type': 'minecraft:killed_by_player'}, *chance(APEX, 0.05)))
        table(f'parasite/stage_{stage + 1}', pools)
    # Many in one leave as much as many. Each of the last three stages: tissue, venom, bone, chitin, cores of an apex, hearts of a hive.
    for stage, (tissue, venom, bone, chitin, cores, hearts) in {5: ((10, 16), (2, 4), (4, 7), (4, 7), 1, 0), 6: ((16, 26), (3, 6), (6, 10), (6, 10), 2, 1), 7: ((32, 48), (6, 12), (12, 20), (12, 20), 4, 2)}.items():
        pools = [pool(item('infected_tissue', tissue, looting=True)), pool(item('venom_sac', venom, looting=True)), pool(item('mutated_bone', bone, looting=True)), pool(item('chitin_plate', chitin, looting=True))]
        for name, tag in (('venom_sac', 'venomous'), ('mutated_bone', 'bony'), ('chitin_plate', 'shelled')):
            pools.append(pool(item(name, (2 * (stage - 4), 3 * (stage - 4))), host(tag)))
        pools.append(pool(item('apex_core', (cores, cores)) if cores > 1 else item('apex_core')))
        if hearts:
            pools.append(pool(item('hive_core', (hearts, hearts)) if hearts > 1 else item('hive_core')))
        if stage == 7:
            pools.append(pool(item('alien_metal_ingot', (6, 12))))
        table(f'parasite/stage_{stage}', pools)
    table('entities/larva', [
        pool(item('larva_sample'), {'type': 'minecraft:any_of', 'terms': [
            {'type': 'minecraft:all_of', 'terms': [KNIFE, {'type': 'minecraft:random_chance', 'chance': 0.6}]}, *chance(0.15, 0.05)]}),
        pool(item('infected_tissue'), *chance(0.3)),
    ])
    for kind in ('cow', 'pig', 'zombie', 'spider'):  # these are entities of their own, but still have the insides of their host
        table(f'entities/infected_{kind}', [pool({'type': 'minecraft:loot_table', 'value': f'minecraft:entities/{kind}'})])
    # What is left of those that never had a host, on top of what every parasite leaves.
    own = {'hugger': [pool(item('larva_sample'), *chance(0.15))], 'burrower': [pool(item('mutated_bone'), *chance(0.5))], 'spitter': [pool(item('venom_sac', (1, 2), looting=True))],
           'screamer': [pool(item('minecraft:echo_shard'), *chance(0.08, 0.03))], 'bloater': [pool(item('venom_sac'), *chance(0.5)), pool(item('minecraft:gunpowder', (0, 2), looting=True))],
           'stalker': [pool(item('minecraft:string', (1, 3), looting=True)), pool(item('larva_sample'), *chance(0.2))], 'bulwark': [pool(item('chitin_plate', (2, 4), looting=True))],
           'healer': [pool(item('infected_tissue', (2, 4), looting=True)), pool(item('minecraft:golden_apple'), *chance(0.05, 0.02))], 'flyer': [pool(item('mutated_bone', (1, 2), looting=True))],
           'queen': [pool(item('apex_core')), pool(item('venom_sac', (2, 4), looting=True)), pool(item('larva_sample', (1, 3))), pool(item('chitin_plate', (2, 5), looting=True))],
           'tendril': [pool(item('mutated_bone', (1, 3), looting=True))], 'sunface': [pool(item('mutated_bone'), *chance(0.6))],
           'ribtrap': [pool(item('mutated_bone', (1, 2), looting=True))], 'lungbloom': [pool(item('venom_sac'), *chance(0.6))]}
    for kind, pools in own.items():
        table(f'entities/{kind}', pools)
    # The star itself. The heart is not chance.
    table('entities/hive_mind', [pool(item('hive_mind_heart')), pool(item('apex_core', (4, 6))), pool(item('hive_core', (2, 3))), pool(item('alien_metal_ingot', (12, 20))), pool(item('infected_tissue', (40, 64))),
                                 pool(item('mutated_bone', (16, 28))), pool(item('chitin_plate', (16, 28))), pool(item('venom_sac', (8, 14))), pool(item('minecraft:nether_star'))])
    # The heart of a hive, and what it gives on top for every age after the first.
    table('entities/hive_heart', [pool(item('hive_core')), pool(item('infected_tissue', (6, 12), looting=True)), pool(item('venom_sac', (1, 3), looting=True)),
                                  pool(item('mutated_bone', (2, 5), looting=True)), pool(item('larva_sample'), *chance(0.5))])
    table('parasite/hive_growth', [pool(item('infected_tissue', (4, 8))), pool([item('venom_sac', (1, 2)), item('mutated_bone', (1, 3)), item('chitin_plate', (1, 3))]), pool(item('apex_core'), *chance(0.2, 0.05))])
    # A mob that parasites killed. Nothing grew in it yet.
    table('parasite/healthy_carcass', [pool(item('minecraft:bone', (0, 2)))])


# ---------------------------------------------------------------- blocks of the hive

HIVE = {  # what they give without silk touch
    'hive_flesh': [pool(item('infected_tissue'), {'type': 'minecraft:random_chance', 'chance': 0.25})],
    'dead_flesh': [pool(item('minecraft:bone_meal'), {'type': 'minecraft:random_chance', 'chance': 0.35})],
    'hive_bone': None,
    'hive_skin': [],
    'hive_tendril': [],
    'hive_sac': [pool(item('infected_tissue', (1, 2))), pool(item('venom_sac'), {'type': 'minecraft:random_chance', 'chance': 0.25})],
    'hive_knot': [pool(item('infected_tissue', (2, 4))), pool(item('venom_sac', (1, 2)))],
}
SOFT = [name for name in HIVE if name != 'hive_bone']
# What the ground of a hive is made from. Ground that burnt is not in it, so fire keeps a hive small.
EATEN = ['#dirt', '#mud', '#moss_blocks', '#grass_blocks', 'podzol', 'mycelium', 'farmland', 'dirt_path', '#sand', 'gravel', 'clay', 'snow_block', 'sandstone', 'red_sandstone', '#base_stone_overworld', '#base_stone_nether',
         '#nylium', 'soul_sand', 'soul_soil', '#terracotta', 'cobblestone', 'mossy_cobblestone', '#logs', '#planks', '#wooden_stairs', '#wooden_slabs', '#wooden_fences', '#wool', '#wool_carpets', 'hay_block', 'pumpkin', 'melon']

# What stays when something as large as a house walks over it. Everything else was built, or has grown, and is in the way.
GROUND = ['#dirt', '#mud', '#grass_blocks', '#moss_blocks', 'podzol', 'mycelium', 'farmland', 'dirt_path', '#sand', 'gravel', 'clay', 'sandstone', 'red_sandstone', '#base_stone_overworld', '#base_stone_nether', '#nylium', 'soul_sand', 'soul_soil',
          '#terracotta', '#ice', 'snow_block', 'powder_snow', 'calcite', 'dripstone_block', 'smooth_basalt', 'obsidian', 'crying_obsidian', 'bedrock', 'end_stone', 'magma_block', 'bone_block', 'water', 'lava', '#coal_ores', '#iron_ores', '#copper_ores', '#gold_ores',
          '#redstone_ores', '#lapis_ores', '#diamond_ores', '#emerald_ores', 'nether_quartz_ore', 'nether_gold_ore', 'ancient_debris', 'end_portal_frame', 'end_portal', 'nether_portal', 'reinforced_deepslate', 'barrier']


def add_to_tag(name, blocks):
    """The tags of the game itself, which already hold other blocks of the mod."""
    path = DATA.parent / f'minecraft/tags/{name}.json'
    old = json.loads(path.read_text(encoding='utf-8'))['values'] if path.exists() else []
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps({'values': old + [full(b) for b in blocks if full(b) not in old]}, indent=2) + '\n', encoding='utf-8', newline='\n')


def hive():
    whole = {'type': 'minecraft:item', 'condition': 'minecraft:tool/can_silk_touch'}
    for name, pools in HIVE.items():
        if pools is None:
            pools = [pool(item(name), {'type': 'minecraft:survives_explosion'})]
        else:
            pools = [pool({**whole, 'name': full(name)})] + [{**p, 'entries': [{**e, 'condition': {'type': 'minecraft:inverted', 'term': 'minecraft:tool/can_silk_touch'}} for e in p['entries']]} for p in pools]
        write(f'loot_table/blocks/{name}', {'type': 'minecraft:block', 'pools': pools, 'random_sequence': f'hollowstar:blocks/{name}'})
    write('tags/block/holds_apex', {'values': [('#minecraft:' + b[1:]) if b.startswith('#') else 'minecraft:' + b for b in GROUND]})
    write('tags/block/hive_eats', {'values': [('#minecraft:' + b[1:]) if b.startswith('#') else 'minecraft:' + b for b in EATEN]})
    add_to_tag('block/mineable/hoe', SOFT)
    add_to_tag('block/mineable/pickaxe', ['hive_bone'])
    write('damage_type/flame', {'message_id': 'hollowstar.flame', 'exhaustion': 0.1, 'scaling': 'never', 'effects': 'burning'})
    add_to_tag('damage_type/is_fire', ['flame'])
    add_to_tag('damage_type/no_knockback', ['flame'])


# ---------------------------------------------------------------- recipes

RECIPES = 0


def recipe(name, category, content, unlock):
    """unlock: the item that makes the recipe show up in the recipe book."""
    global RECIPES
    RECIPES += 1
    write(f'recipe/{name}', {**content, 'category': category})
    write(f'advancement/recipes/{name}', {
        'parent': 'minecraft:recipes/root',
        'criteria': {
            'has_material': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': full(unlock)}]}},
            'has_the_recipe': {'trigger': 'minecraft:recipe_unlocked', 'conditions': {'recipes': f'hollowstar:{name}'}},
        },
        'requirements': [['has_the_recipe', 'has_material']],
        'rewards': {'recipes': [f'hollowstar:{name}']},
    })


def result(name, count):
    return {'id': full(name)} | ({'count': count} if count > 1 else {})


def shaped(name, pattern, key, unlock, category='misc', count=1):
    recipe(name, category, {'type': 'minecraft:crafting_shaped', 'pattern': pattern, 'key': {k: full(v) for k, v in key.items()}, 'result': result(name, count)}, unlock)


def shapeless(name, ingredients, unlock, category='misc', count=1):
    recipe(name, category, {'type': 'minecraft:crafting_shapeless', 'ingredients': [full(i) for i in ingredients], 'result': result(name, count)}, unlock)


# What infected ores turned into, and what fire makes of it again: (product, how many, experience)
BURNT = {'black_lung': ('coal', 1, 0.1), 'iron_molar': ('iron_ingot', 1, 0.7), 'copper_nerve': ('copper_ingot', 1, 0.7), 'golden_eye': ('gold_ingot', 1, 1), 'living_clot': ('redstone', 1, 0.3), 'blue_tongue': ('lapis_lazuli', 1, 0.2),
         'unborn_diamond': ('diamond', 1, 1), 'emerald_gall': ('emerald', 1, 1), 'milk_teeth': ('quartz', 1, 0.2), 'gilded_grub': ('gold_nugget', 3, 0.3), 'old_vertebra': ('netherite_scrap', 1, 2)}
ORES = ['#coal_ores', '#iron_ores', '#copper_ores', '#gold_ores', '#redstone_ores', '#lapis_ores', '#diamond_ores', '#emerald_ores', 'nether_quartz_ore', 'nether_gold_ore', 'gilded_blackstone', 'ancient_debris']


def ores():
    write('tags/block/turning_ores', {'values': [('#minecraft:' + b[1:]) if b.startswith('#') else 'minecraft:' + b for b in ORES]})
    for name, (product, count, experience) in BURNT.items():
        for how in ('smelting', 'blasting'):
            recipe(f'{product}_from_{how}_{name}', 'misc', {'type': f'minecraft:{how}', 'group': product, 'ingredient': full(name), 'result': result(f'minecraft:{product}', count), 'experience': experience, 'cookingtime': 200}, name)
    # half as long again as coal
    write('context_int_provider/cooking/time_black_lung', {'type': 'minecraft:div', 'left': 2400, 'right': {'type': 'minecraft:conditional', 'condition': 'minecraft:block/fast_cooking',
          'on_false': 'minecraft:cooking/normal_burn_time_reduction_factor', 'on_true': 'minecraft:cooking/fast_burn_time_reduction_factor'}})
    # what is made of them
    shaped('gnawer', ['MTM', ' B ', ' B '], {'M': 'iron_molar', 'T': 'milk_teeth', 'B': 'mutated_bone'}, 'iron_molar', 'equipment')
    shaped('nerve_lash', ['  N', ' N ', 'BN '], {'N': 'copper_nerve', 'B': 'mutated_bone'}, 'copper_nerve', 'equipment')
    shaped('spine_blade', [' V ', ' V ', 'TST'], {'V': 'old_vertebra', 'T': 'infected_tissue', 'S': 'mutated_bone_sword'}, 'old_vertebra', 'equipment')
    shaped('watching_eye', [' N ', 'TET', ' N '], {'N': 'copper_nerve', 'T': 'infected_tissue', 'E': 'golden_eye'}, 'golden_eye', 'equipment')
    shaped('breathing_lung', ['LNL', 'LCL'], {'L': 'black_lung', 'N': 'copper_nerve', 'C': 'living_clot'}, 'black_lung', 'equipment')
    shaped('speaking_tongue', ['UUU', 'UCU', ' V '], {'U': 'blue_tongue', 'C': 'living_clot', 'V': 'venom_sac'}, 'blue_tongue', 'equipment')
    shaped('second_heart', ['CNC', 'CAC', ' C '], {'C': 'living_clot', 'N': 'copper_nerve', 'A': 'apex_core'}, 'living_clot', 'equipment')
    shaped('surrogate', ['GSG', 'GDG', 'GTG'], {'G': 'minecraft:glass', 'S': 'suppressant', 'D': 'unborn_diamond', 'T': 'infected_tissue'}, 'unborn_diamond', 'equipment')
    shapeless('bitter_gall', ['minecraft:glass_bottle', 'minecraft:glass_bottle', 'emerald_gall', 'venom_sac'], 'emerald_gall', count=2)
    for tag, parts in {'iron_teeth': ['iron_molar', 'milk_teeth'], 'nerves': ['copper_nerve'], 'spine': ['old_vertebra']}.items():
        write(f'tags/item/repairs_{tag}', {'values': [full(p) for p in parts]})
    add_to_tag('item/pickaxes', ['gnawer'])
    add_to_tag('item/swords', ['nerve_lash', 'spine_blade'])


def recipes():
    iron, stick, pane = 'minecraft:iron_ingot', 'minecraft:stick', 'minecraft:glass_pane'
    # treatment
    shaped('empty_syringe', ['N', 'G', 'I'], {'N': 'minecraft:iron_nugget', 'G': pane, 'I': iron}, 'infected_tissue', count=2)
    shapeless('suppressant', ['minecraft:glass_bottle', 'infected_tissue', '#minecraft:coals', '#minecraft:small_flowers'], 'infected_tissue')
    shapeless('curative_serum', ['sampling_syringe', 'venom_sac', 'minecraft:golden_carrot'], 'sampling_syringe')
    shapeless('vaccine', ['minecraft:glass_bottle', 'larva_sample', 'venom_sac', 'minecraft:gold_ingot'], 'larva_sample')
    # gear
    shaped('infection_scanner', ['IEI', 'RGR', 'IMI'], {'I': iron, 'E': 'infected_tissue', 'R': 'minecraft:redstone', 'G': pane, 'M': 'meteorite_shard'},
           'meteorite_shard', 'equipment')
    shaped('infection_mask', ['LLL', 'GIG', 'C C'], {'L': 'minecraft:leather', 'G': pane, 'I': iron, 'C': '#minecraft:coals'}, 'infected_tissue', 'equipment')
    shaped('dissection_knife', [' I', 'S '], {'I': iron, 'S': stick}, 'infected_tissue', 'equipment')
    shaped('mutated_bone_sword', [' B ', ' B ', 'TST'], {'B': 'mutated_bone', 'T': 'infected_tissue', 'S': stick}, 'mutated_bone', 'equipment')
    shapeless('alien_metal_ingot', ['meteorite_shard'] * 4 + [iron] * 4, 'meteorite_shard')
    shaped('alien_metal_axe', ['AA', 'AS', ' S'], {'A': 'alien_metal_ingot', 'S': stick}, 'alien_metal_ingot', 'equipment')
    # fire
    shaped('flamethrower', ['AAF', 'CTI', 'I  '], {'A': 'alien_metal_ingot', 'F': 'minecraft:flint_and_steel', 'C': 'minecraft:copper_ingot', 'T': 'fuel_tank', 'I': iron}, 'alien_metal_ingot', 'equipment')
    shaped('fuel_tank', ['NTN', 'TCT', 'NTN'], {'N': 'minecraft:iron_nugget', 'T': 'infected_tissue', 'C': '#minecraft:coals'}, 'infected_tissue', count=2)
    shapeless('parasite_journal', ['minecraft:book', 'infected_tissue', 'minecraft:feather'], 'infected_tissue')
    shapeless('purge_grenade', ['minecraft:glass_bottle', 'venom_sac', 'minecraft:gunpowder', '#minecraft:coals'], 'venom_sac', 'equipment', count=2)
    shaped('hive_lure', ['TAT', 'HCH', 'TAT'], {'T': 'infected_tissue', 'A': 'apex_core', 'H': 'hive_core', 'C': 'alien_metal_ingot'}, 'apex_core')
    for piece, pattern in {'helmet': ['CCC', 'C C'], 'chestplate': ['C C', 'CCC', 'CCC'], 'leggings': ['CCC', 'C C', 'C C'], 'boots': ['C C', 'C C']}.items():
        shaped(f'chitin_{piece}', pattern, {'C': 'chitin_plate'}, 'chitin_plate', 'equipment')


if __name__ == '__main__':
    for folder in ('recipe', 'advancement/recipes', 'loot_table/parasite', 'loot_table/entities'):
        shutil.rmtree(DATA / folder, ignore_errors=True)  # all of it comes from this script
    drops()
    hive()
    recipes()
    ores()
    print(f'{RECIPES} recipes, drops for 7 stages, larvae and carcasses')
