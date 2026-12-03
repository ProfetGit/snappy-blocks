# Writes the cutout-model test pack for scene `cutout` (addon cutout): the anvil, a block vanilla lists as solid, becomes a
# see-through plant cross whose model names "render_type": "cutout" as modded plants do. python3 dev/check/cutoutpack.py dev/cutout/resourcepacks/sbcutout.zip
import zipfile, io, sys, json
from PIL import Image, ImageDraw
im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
d = ImageDraw.Draw(im)
d.line([(7, 15), (7, 4)], fill=(60, 140, 40, 255))
d.line([(7, 11), (2, 7)], fill=(90, 180, 60, 255))
d.line([(7, 9), (13, 5)], fill=(90, 180, 60, 255))
d.rectangle([6, 1, 8, 3], fill=(235, 90, 170, 255))
png = io.BytesIO()
im.save(png, 'PNG')
z = zipfile.ZipFile(sys.argv[1], 'w')
z.writestr('pack.mcmeta', '{"pack":{"pack_format":15,"supported_formats":[15,999],"min_format":15,"max_format":999,"description":"sb cutout test"}}')
z.writestr('assets/minecraft/blockstates/anvil.json', json.dumps({"variants": {"": {"model": "minecraft:block/sb_cutout"}}}))
z.writestr('assets/minecraft/models/block/sb_cutout.json', json.dumps({"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": "minecraft:block/sb_cutout"}}))
z.writestr('assets/minecraft/textures/block/sb_cutout.png', png.getvalue())
z.close()
