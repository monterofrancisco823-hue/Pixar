#!/usr/bin/env python3
"""Genera datos, texturas y música originales del mod. Uso:
   uv run --with numpy --with soundfile tools/generate.py <jar-de-minecraft>"""
import json, math, random, shutil, struct, sys, zipfile, zlib
from pathlib import Path
import numpy as np
import soundfile as sf

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources"
A = ROOT / "assets/omniverso"
D = ROOT / "data/omniverso"

# id, nombre, cuerpo, color1, color2, cielo, agua, temp, poder, arma, comida, reliquia, 10 regiones
W = [
 ("desvan","Desván de Cuerda","biped",0xd9534f,0xf0c94d,0x9fd3ff,0x3f76e4,0.8,"jump","Espada de Bloques","Galleta de Lata","Llave de Cuerda",
  ["Alfombra Infinita","Baúl Olvidado","Estante de Canicas","Fuerte de Cojines","Tren de Hojalata","Caja de Música","Castillo de Naipes","Rincón del Polvo","Feria de Resortes","Habitación Lunar"]),
 ("asfalto","Ruta Relámpago","car",0x2f6fd0,0xe8452f,0xffc48a,0x44aff5,1.2,"dash","Llave Inglesa Turbo","Batido de Aceite","Copa del Cometa",
  ["Desierto de Neón","Óvalo del Trueno","Cañón de Curvas","Pueblo Gasolinera","Autopista Fantasma","Taller Central","Salinas Veloces","Puerto de Camiones","Pista Nevada","Mirador del Atardecer"]),
 ("animo","Archipiélago del Ánimo","blob",0xffd93b,0x6a7bff,0xd7b8ff,0x8a6bff,0.7,"heal","Cetro del Coraje","Gominola de Alegría","Perla de Recuerdo",
  ["Isla de la Risa","Bahía Melancolía","Volcán del Enfado","Bosque del Recelo","Cueva del Temor","Faro de la Calma","Biblioteca de Recuerdos","Estación de Sueños","Jardín de la Nostalgia","Mirador del Asombro"]),
 ("velas","Valle de las Velas","biped",0xf28c28,0x7b2cbf,0x2b1b4f,0x1fa7a0,0.6,"night","Guadaña de Papel","Pan de Azahar","Retrato de Familia",
  ["Puente de Pétalos","Barrio de Farolillos","Cementerio Festivo","Mercado de los Abuelos","Torre de las Guitarras","Lago de Cirios","Callejón del Eco","Huerto de Cempasúchil","Plaza de los Nombres","Cumbre del Recuerdo"]),
 ("chatarra","Yermo Oxidado","robot",0xb5651d,0x8d99ae,0xc9a66b,0x6b705c,1.5,"magnet","Brazo Compactador","Célula Solar","Engranaje Maestro",
  ["Montañas de Latas","Ciudad Compactada","Silos Caídos","Desguace Orbital","Dunas de Tornillos","Invernadero Perdido","Torre de Antenas","Río de Cables","Plataforma de Despegue","Cráter de Neumáticos"]),
 ("arrecife","Arrecife Susurrante","fish",0xff7f50,0x20b2aa,0x7fdbff,0x00d4c8,0.9,"breath","Tridente de Coral","Alga Crujiente","Concha Cantora",
  ["Laguna de Anémonas","Bosque de Kelp Azul","Fosa Luminosa","Barco Dormido","Corriente Exprés","Banco de Perlas","Playa de los Cangrejos","Cuevas de Burbujas","Meseta de Esponjas","Atolón Escondido"]),
 ("bruma","Tierras Altas de Bruma","biped",0x2e6b4f,0xa83232,0xaab7c4,0x3b6978,0.4,"strength","Arco de Fresno","Tarta de Moras","Broche del Clan",
  ["Círculo de Piedras","Cañada de las Luciérnagas","Castillo del Acantilado","Pinar de las Lechuzas","Páramo de Brezo","Lago Espejo","Juegos del Clan","Molino del Río Frío","Cascada de Niebla","Colina de los Menhires"]),
 ("elementos","Urbe Elemental","blob",0xff5a1f,0x2bb3ff,0xffb3c6,0x3da5ff,1.0,"fire","Lanza de Vapor","Carbón Picante","Frasco de Chispa",
  ["Barrio de Brasas","Canales de Cristal Líquido","Terrazas Flotantes","Arboleda de Barro","Presa Mayor","Estadio del Viento","Mercado Humeante","Fuente Central","Puerto de Nubes","Forja Azul"]),
 ("pesadillas","Barrio de las Pesadillas Amables","blob",0x4cc96b,0x9b5de5,0x5b5f97,0x57cc99,0.7,"invisible","Silbato de Risas","Rosquilla Moteada","Sonajero Lunar",
  ["Molino de Cosquillas","Almacén de Almohadas","Escuela de Sombras","Avenida Tentáculo","Cafetería Peluda","Parque Ciclópeo","Sótano Crujiente","Azotea de Cuernos","Desván de Susurros","Pueblo de las Mantas"]),
 ("arcano","Reino del Conjuro","biped",0x3a0ca3,0x4cc9f0,0x8e7dff,0x5e60ce,0.5,"spell","Báculo de Aprendiz","Hidromiel de Duende","Gema de Alborada",
  ["Posada del Grifo Tuerto","Sendero de los Faroles","Abismo sin Fondo","Ruinas del Gremio","Pradera de Unicornios","Torre del Archimago","Pantano de Runas","Bosque Hongo","Ciudad Hada","Montaña de Obsidiana"]),
 ("prodigio","Metrópolis Prodigio","biped",0xd62828,0x222222,0x87bfff,0x2a9df4,0.8,"elastic","Guantelete Elástico","Barrita Heroica","Antifaz Legendario",
  ["Centro de Cristal","Fortín Sombrío","Taller de Artilugios","Suburbio Tranquilo","Muelle de Carga","Monorraíl Elevado","Banco Central","Selva Secreta","Azoteas Nocturnas","Cuartel de Héroes"]),
 ("sazon","Distrito Sazón","biped",0xffffff,0xc1440e,0xffd6a5,0x48a9a6,0.9,"speed","Sartén de Hierro","Guiso del Chef","Recetario Dorado",
  ["Callejón de las Especias","Gran Cocina","Azoteas de Albahaca","Río del Caldo","Mercado de Quesos","Panadería Alta","Bodega Fresca","Plaza del Banquete","Huerta Urbana","Puente de los Fideos"]),
 ("diminuto","Jardín Diminuto","bug",0x70a830,0x6b3fa0,0xbde0fe,0x52b788,0.8,"tiny","Aguijón de Pino","Gota de Néctar","Hoja Mapa",
  ["Hormiguero Mayor","Charca de Nenúfares","Selva de Césped","Feria de Escarabajos","Tronco Hueco","Campo de Dientes de León","Ciudad de Latón","Seta Gigante","Orilla del Saltamontes","Colina de Semillas"]),
 ("estelar","Frontera Estelar","robot",0xeeeeee,0x6a4c93,0x10002b,0x7209b7,0.3,"float","Bláster de Juguete","Ración Orbital","Cristal de Salto",
  ["Base Lunar","Anillo de Asteroides","Colonia Marciana","Puerto Hiperluz","Nebulosa Rosa","Observatorio","Nave Varada","Cráter Cristalino","Jardín Gravitacional","Puerta del Vacío"]),
 ("selva","Selva Perdida","bug",0x1b7f3b,0xffb703,0xffe8a1,0x2d9c7a,1.1,"glide","Bastón de Explorador","Fruta Cascada","Insignia de Aventura",
  ["Saltos de Jade","Mesetas Esculpidas","Nidal de Tucanes","Campamento de las Canoas","Laberinto de Lianas","Valle de Flores","Río Serpiente","Ruinas del Explorador","Cumbre Nublada","Claro de las Cometas"]),
]
ROLES = [("guia","Guía"),("mercader","Mercader"),("constructor","Constructor"),("guardian","Guardián"),
         ("explorador","Explorador"),("habitante","Habitante"),("villano","Villano")]
NAMES = {"desvan":"de Cuerda","asfalto":"de la Ruta","animo":"del Ánimo","velas":"de las Velas","chatarra":"del Yermo",
 "arrecife":"del Arrecife","bruma":"de la Bruma","elementos":"Elemental","pesadillas":"Pesadilla","arcano":"del Conjuro",
 "prodigio":"Prodigio","sazon":"del Sazón","diminuto":"Diminuto","estelar":"Estelar","selva":"de la Selva"}

def slug(s):
    for a, b in zip("áéíóúñü", "aeiounu"):
        s = s.lower().replace(a, b)
    return s.replace(" ", "_")

def wj(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=1))

def png(path, px):
    """px: array HxWx4 uint8"""
    h, w, _ = px.shape
    raw = b"".join(b"\0" + px[y].tobytes() for y in range(h))
    def chunk(t, d): return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))

def rgb(c): return np.array([c >> 16 & 255, c >> 8 & 255, c & 255], float)

def noisy(c, n, rng, amp=14):
    img = np.zeros((n, n, 4), np.uint8)
    base = rgb(c)
    for y in range(n):
        for x in range(n):
            img[y, x, :3] = np.clip(base + rng.uniform(-amp, amp), 0, 255); img[y, x, 3] = 255
    return img

def rect(img, x, y, w, h, c):
    img[y:y+h, x:x+w, :3] = rgb(c).astype(np.uint8); img[y:y+h, x:x+w, 3] = 255

def entity_tex(w, ri, rng):
    c1, c2 = w[3], w[4]
    base = c1 if ri not in (1, 4) else c2
    img = noisy(base, 64, rng, 10)
    # franja de rol en la zona del cuerpo
    accent = [0xffffff, 0xffd700, 0xff8c00, 0x3366cc, 0x33aa55, c2, 0x330000][ri]
    rect(img, 0, 22, 64, 3, accent)
    img[32:] = noisy(c2 if base == c1 else c1, 64, rng, 10)[32:]
    # cara: frente de la cabeza en (8,8)-(16,16)
    eye = 0xff2020 if ri == 6 else 0x101010
    for ex in (9, 13):
        rect(img, ex, 10, 2, 2, 0xffffff); rect(img, ex + (1 if ex == 9 else 0), 11, 1, 1, eye)
    if ri == 6:
        rect(img, 9, 9, 2, 1, 0x101010); rect(img, 13, 9, 2, 1, 0x101010); rect(img, 10, 14, 4, 1, 0x101010)
    else:
        rect(img, 10, 13, 4, 1, 0x702020); rect(img, 9, 12, 1, 1, 0x702020); rect(img, 14, 12, 1, 1, 0x702020)
    return img

def icon16(shape, c1, c2):
    img = np.zeros((16, 16, 4), np.uint8)
    def p(x, y, c):
        if 0 <= x < 16 and 0 <= y < 16: img[y, x, :3] = rgb(c).astype(np.uint8); img[y, x, 3] = 255
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            if shape == "weapon":
                if abs(x + y - 15) <= 1 and x > 5: p(x, y, c1)
                if abs(x + y - 15) <= 0 and x <= 5: p(x, y, 0x6b4a2b)
                if abs(x - y + 5 - 5 - 0) <= 0 and 3 <= x <= 8 and abs(x + y - 11) <= 6: pass
                if x - y == -5 + 0 and 3 <= x <= 8: p(x, y, c2)
            elif shape == "food":
                if dx*dx + dy*dy < 30: p(x, y, c1 if dx + dy < 2 else c2)
            elif shape == "relic":
                if abs(dx) + abs(dy) < 7: p(x, y, c2 if abs(dx) + abs(dy) < 3.5 else c1)
            elif shape == "power":
                r = math.hypot(dx, dy)
                if r < 3 or 5 < r < 6.8: p(x, y, c1 if r < 3 else c2)
            elif shape == "coin":
                if dx*dx + dy*dy < 36: p(x, y, 0xffd700 if dx*dx + dy*dy > 12 else 0xb8860b)
            elif shape == "book":
                if 3 <= x <= 12 and 2 <= y <= 13: p(x, y, c1 if x > 4 else c2)
                if 7 <= x <= 9 and 6 <= y <= 8: p(x, y, 0xffd700)
            elif shape == "egg":
                if (dx/5.0)**2 + (dy/6.5)**2 < 1: p(x, y, c2 if (x*7 + y*3) % 9 < 2 else c1)
            elif shape == "kart":
                if 2 <= x <= 13 and 7 <= y <= 11: p(x, y, c1)
                if 6 <= x <= 10 and 4 <= y <= 6: p(x, y, c2)
                if (x - 4)**2 + (y - 12)**2 <= 4 or (x - 11)**2 + (y - 12)**2 <= 4: p(x, y, 0x222222)
    return img

def music(path, seed):
    """Bucle original: progresión y melodía pentatónica aleatorias por mundo."""
    rng = random.Random(seed)
    sr, beat = 22050, 60 / rng.choice([72, 84, 92, 104, 116])
    root = rng.choice([196.0, 220.0, 246.9, 261.6, 174.6])
    scale = rng.choice([[0,2,4,7,9], [0,3,5,7,10], [0,2,5,7,10]])
    out = np.zeros(int(sr * beat * 64) + sr)
    def tone(at, dur, semi, amp, harm):
        n = int(sr * dur); t = np.arange(n) / sr; f = root * 2 ** (semi / 12)
        env = np.minimum(1, t / 0.02) * np.exp(-2.2 * t / dur)
        s = sum(a * np.sin(2 * math.pi * f * (k + 1) * t) for k, a in enumerate(harm))
        i = int(sr * at); out[i:i+n] += amp * env * s
    prog = [0] + [rng.choice([5, 7, 9, 3, 2]) for _ in range(3)]
    idx = 5
    for bar in range(16):
        ch = prog[bar % 4]
        for k, iv in enumerate((0, 7, 12)):
            tone((bar*4 + k*0.1) * beat, beat*4, ch + iv - 12, 0.09, [1, .3])
        t = 0
        while t < 4:
            d = rng.choice([0.5, 1, 1, 2]); d = min(d, 4 - t)
            idx = max(0, min(9, idx + rng.choice([-2,-1,-1,1,1,2])))
            tone((bar*4 + t) * beat, d*beat*1.3, scale[idx % 5] + 12*(idx//5), 0.16, [1, .4, .1])
            t += d
    path.parent.mkdir(parents=True, exist_ok=True)
    sf.write(path, (out / np.abs(out).max() * 0.6).astype(np.float32), sr, format="OGG", subtype="VORBIS")

def main(mcjar):
    for p in (A, D, ROOT / "data/minecraft"):
        shutil.rmtree(p, ignore_errors=True)
    rng = random.Random(7)
    es, en = {}, {}
    def lang(k, v, e=None): es[k] = v; en[k] = e or v

    worlds_java, all_biomes, sounds = [], [], {}
    mc = zipfile.ZipFile(mcjar)
    noise = json.loads(mc.read("data/minecraft/worldgen/noise_settings/overworld.json"))
    surface = []
    # Orden global fijo de vegetación: evita ciclos de orden entre biomas
    veg = ["minecraft:trees_plains","minecraft:trees_birch","minecraft:trees_taiga","minecraft:trees_sparse_jungle",
           "minecraft:flower_default","minecraft:flower_flower_forest","minecraft:patch_grass_plain","minecraft:patch_pumpkin",
           "minecraft:brown_mushroom_normal","minecraft:red_mushroom_normal"]
    ores = ["minecraft:ore_dirt","minecraft:ore_gravel","minecraft:ore_coal_upper","minecraft:ore_coal_lower",
            "minecraft:ore_iron_upper","minecraft:ore_iron_middle","minecraft:ore_iron_small","minecraft:ore_gold",
            "minecraft:ore_redstone","minecraft:ore_diamond","minecraft:ore_lapis","minecraft:ore_copper"]
    flora = {"desvan":[0,4],"asfalto":[7],"animo":[1,5,6],"velas":[4,5],"chatarra":[],"arrecife":[3,6],"bruma":[2,6],
             "elementos":[0,8],"pesadillas":[8,9],"arcano":[2,8,9],"prodigio":[0,6],"sazon":[0,6,7],"diminuto":[5,6,9],
             "estelar":[],"selva":[3,4,6]}

    for wi, w in enumerate(W):
        wid, name, body, c1, c2, sky, water, temp, power, weapon, food, relic, regions = w
        lang(f"world.omniverso.{wid}", name)
        floor, brick = f"{wid}_suelo", f"{wid}_ladrillo"
        biome_ids = []
        for bi, reg in enumerate(regions):
            bid = f"{wid}_{slug(reg)}"; biome_ids.append(bid); all_biomes.append(bid)
            lang(f"biome.omniverso.{bid}", reg)
            shade = lambda c: int("%02x%02x%02x" % tuple(np.clip(rgb(c) * (0.8 + bi * 0.045), 0, 255).astype(int)), 16)
            spawners = {k: [] for k in ["monster","creature","ambient","axolotls","underground_water_creature","water_creature","water_ambient","misc"]}
            for ri, (rid, _) in enumerate(ROLES):
                ent = f"omniverso:{wid}_{rid}"
                if rid == "villano":
                    spawners["monster"].append({"type": ent, "weight": 50, "minCount": 1, "maxCount": 2})
                else:
                    spawners["creature"].append({"type": ent, "weight": 12 if rid == "habitante" else 6, "minCount": 1, "maxCount": 2})
            feats = [[] for _ in range(11)]
            feats[4] = [f"omniverso:estructura_{wid}"]
            feats[6] = ores
            feats[9] = [veg[i] for i in flora[wid] if (bi + i) % 4 != 0]
            wj(D / f"worldgen/biome/{bid}.json", {
                "has_precipitation": temp < 1.0, "temperature": temp, "downfall": 0.5,
                "creature_spawn_probability": 0.12, "spawners": spawners, "spawn_costs": {},
                "carvers": {"air": ["minecraft:cave"]}, "features": feats,
                "effects": {"sky_color": shade(sky), "fog_color": shade(sky), "water_color": water, "water_fog_color": water,
                    "grass_color": shade(c1 if bi % 2 else c2), "foliage_color": shade(c2 if bi % 2 else c1),
                    "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0},
                    "music": {"sound": f"omniverso:music.{wid}", "min_delay": 1200, "max_delay": 4800, "replace_current_music": True}}})
        wj(D / f"worldgen/configured_feature/estructura_{wid}.json", {"type": "omniverso:estructura", "config": {"world": wi}})
        wj(D / f"worldgen/placed_feature/estructura_{wid}.json", {"feature": f"omniverso:estructura_{wid}", "placement": [
            {"type": "minecraft:rarity_filter", "chance": 45}, {"type": "minecraft:in_square"},
            {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"}, {"type": "minecraft:biome"}]})
        surface.append({"type": "minecraft:condition",
            "if_true": {"type": "minecraft:biome", "biome_is": [f"omniverso:{b}" for b in biome_ids]},
            "then_run": {"type": "minecraft:condition",
                "if_true": {"type": "minecraft:stone_depth", "offset": 0, "add_surface_depth": False, "secondary_depth_range": 0, "surface_type": "floor"},
                "then_run": {"type": "minecraft:condition", "if_true": {"type": "minecraft:water", "offset": -1, "add_stone_depth": False, "surface_depth_multiplier": 0},
                    "then_run": {"type": "minecraft:block", "result_state": {"Name": f"omniverso:{floor}"}}}}})

        # bloques
        for blk, col, label in ((floor, c1, "Suelo"), (brick, c2, "Ladrillo")):
            img = noisy(col, 16, rng, 18)
            if label == "Ladrillo":
                dark = (rgb(col) * 0.6).astype(np.uint8)
                img[::4, :, :3] = dark
                for y in range(16):
                    img[y, (4 if (y // 4) % 2 else 12), :3] = dark
            png(A / f"textures/block/{blk}.png", img)
            wj(A / f"blockstates/{blk}.json", {"variants": {"": {"model": f"omniverso:block/{blk}"}}})
            wj(A / f"models/block/{blk}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"omniverso:block/{blk}"}})
            wj(A / f"models/item/{blk}.json", {"parent": f"omniverso:block/{blk}"})
            lang(f"block.omniverso.{blk}", f"{label} {NAMES[wid]}")
            wj(D / f"loot_tables/blocks/{blk}.json", {"type": "minecraft:block", "pools": [{"rolls": 1,
                "entries": [{"type": "minecraft:item", "name": f"omniverso:{blk}"}],
                "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

        # objetos
        for kind, label, handheld in (("arma", weapon, True), ("comida", food, False), ("reliquia", relic, False), ("poder", "Emblema " + NAMES[wid], False)):
            iid = f"{wid}_{kind}"
            png(A / f"textures/item/{iid}.png", icon16({"arma":"weapon","comida":"food","reliquia":"relic","poder":"power"}[kind], c1, c2))
            wj(A / f"models/item/{iid}.json", {"parent": "minecraft:item/" + ("handheld" if handheld else "generated"), "textures": {"layer0": f"omniverso:item/{iid}"}})
            lang(f"item.omniverso.{iid}", label)

        for ri, (rid, rname) in enumerate(ROLES):
            eid = f"{wid}_{rid}"
            png(A / f"textures/entity/{eid}.png", entity_tex(w, ri, rng))
            lang(f"entity.omniverso.{eid}", f"{rname} {NAMES[wid]}")
            png(A / f"textures/item/{eid}_huevo.png", icon16("egg", c1, c2 if ri != 6 else 0x200000))
            wj(A / f"models/item/{eid}_huevo.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"omniverso:item/{eid}_huevo"}})
            lang(f"item.omniverso.{eid}_huevo", f"Huevo: {rname} {NAMES[wid]}")

        wj(D / f"loot_tables/chests/{wid}.json", {"type": "minecraft:chest", "pools": [
            {"rolls": {"min": 2, "max": 5}, "entries": [
                {"type": "minecraft:item", "name": "omniverso:ficha", "weight": 10},
                {"type": "minecraft:item", "name": f"omniverso:{wid}_comida", "weight": 8},
                {"type": "minecraft:item", "name": f"omniverso:{floor}", "weight": 4},
                {"type": "minecraft:item", "name": f"omniverso:{wid}_arma", "weight": 2},
                {"type": "minecraft:item", "name": f"omniverso:{wid}_poder", "weight": 1},
                {"type": "minecraft:item", "name": f"omniverso:{wid}_reliquia", "weight": 2}]}]})

        music(A / f"sounds/music/{wid}.ogg", 1000 + wi)
        sounds[f"music.{wid}"] = {"sounds": [{"name": f"omniverso:music/{wid}", "stream": True}]}
        worlds_java.append({"id": wid, "name": name, "body": body, "power": power, "color1": c1, "color2": c2})

    # ficha, códice, karts
    for iid, label, shape, col in (("ficha","Ficha del Omniverso","coin",0xffd700), ("codice","Códice del Omniverso","book",0x5a189a),
                                   ("kart_rojo","Kart Rojo","kart",0xd62828), ("kart_azul","Kart Azul","kart",0x2f6fd0),
                                   ("kart_verde","Kart Verde","kart",0x38a169), ("kart_dorado","Kart Dorado","kart",0xe0a800)):
        png(A / f"textures/item/{iid}.png", icon16(shape, col, 0xeeeeee))
        wj(A / f"models/item/{iid}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"omniverso:item/{iid}"}})
        lang(f"item.omniverso.{iid}", label)
        if shape == "kart":
            img = noisy(col, 64, rng, 8); img[32:] = noisy(0x222222, 64, rng, 12)[32:]
            png(A / f"textures/entity/{iid}.png", img)
    lang("entity.omniverso.kart", "Kart", "Kart")
    for k, v, e in (("itemGroup.omniverso", "Omniverso Infinito", "Infinite Omniverse"),
                    ("effect.omniverso.turbo", "Turbo", "Turbo"), ("effect.omniverso.chispa", "Chispa", "Spark")):
        lang(k, v, e)
    png(A / "textures/mob_effect/turbo.png", icon16("kart", 0xff5a1f, 0xffd700))
    png(A / "textures/mob_effect/chispa.png", icon16("power", 0xffd93b, 0x6a7bff))
    big = icon16("power", 0x6a4c93, 0xffd700)
    png(A / "icon.png", big.repeat(8, 0).repeat(8, 1))

    # recetas para conseguir lo básico en supervivencia
    def recipe(name, pattern, key, result, count=1):
        wj(D / f"recipes/{name}.json", {"type": "minecraft:crafting_shaped", "pattern": pattern,
           "key": {k: {"item": v} for k, v in key.items()}, "result": {"item": result, "count": count}})
    recipe("codice", ["PF"], {"P": "minecraft:paper", "F": "omniverso:ficha"}, "omniverso:codice")
    for color, dye in (("rojo","red"),("azul","blue"),("verde","green"),("dorado","yellow")):
        recipe(f"kart_{color}", [" D ", "III", "F F"], {"D": f"minecraft:{dye}_dye", "I": "minecraft:iron_ingot", "F": "omniverso:ficha"}, f"omniverso:kart_{color}")

    wj(A / "sounds.json", sounds)
    wj(A / "lang/es_es.json", es); wj(A / "lang/es_mx.json", es); wj(A / "lang/en_us.json", en)
    wj(ROOT / "omniverso_worlds.json", {"worlds": worlds_java, "biomes": all_biomes})

    noise["surface_rule"] = {"type": "minecraft:sequence", "sequence": [
        {"type": "minecraft:condition", "if_true": {"type": "minecraft:above_preliminary_surface"},
         "then_run": {"type": "minecraft:sequence", "sequence": surface}}, noise["surface_rule"]]}
    wj(D / "worldgen/noise_settings/omniverso.json", noise)
    preset = json.loads(mc.read("data/minecraft/worldgen/world_preset/normal.json"))
    preset["dimensions"]["minecraft:overworld"]["generator"] = {"type": "minecraft:noise", "settings": "omniverso:omniverso",
        "biome_source": {"type": "omniverso:regiones", "region_size": 384,
                         "biomes": [f"omniverso:{b}" for b in all_biomes]}}
    wj(ROOT / "data/minecraft/worldgen/world_preset/normal.json", preset)
    print(len(W), "mundos", len(all_biomes), "biomas", len(W) * len(ROLES), "entidades")

if __name__ == "__main__":
    main(sys.argv[1])
