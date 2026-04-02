"""
Stitches per-bone textures into a single atlas and remaps UV coordinates
in a Bedrock .geo.json file for models with food layers (half/full).

Usage:
    python stitch_atlas_food.py <geo_json> <texture_dir> <output_geo> <output_png> <geometry_id>
"""
import json
import sys
import os
from PIL import Image

BONE_TEXTURE_MAP = {
    "base":               "base.png",
    "feet":               "feet.png",
    "layer 1":            "layer_1.png",
    "layer 2":            "layer_2.png",
    "layer 3a":           "layer_3.png",
    "layer 3b":           "layer_3b.png",
    "layer 4":            "layer_4.png",
    "layer 5":            "layer_5.png",
    "layer 6":            "layer_6.png",
    "Full State":         "wheat.png",
    "Full State Layer 2": "wheat_2.png",
    "Full State Layer 3": "wheat_3.png",
    "Full State Layer 4": "wheat_4.png",
}

SLOT_UV = 16
SLOT_PX = 32

GRID_COLS = 4
GRID = [
    "base",     "feet",               "layer 1",            "layer 2",
    "layer 3a", "layer 3b",           "layer 4",            "layer 5",
    "layer 6",  "Full State",         "Full State Layer 2", "Full State Layer 3",
    "Full State Layer 4",
]


def build_atlas(texture_dir):
    rows = (len(GRID) + GRID_COLS - 1) // GRID_COLS
    atlas_w = GRID_COLS * SLOT_PX
    atlas_h = rows * SLOT_PX
    atlas = Image.new("RGBA", (atlas_w, atlas_h), (0, 0, 0, 0))

    offsets = {}
    for idx, bone_name in enumerate(GRID):
        col = idx % GRID_COLS
        row = idx // GRID_COLS
        px_x = col * SLOT_PX
        px_y = row * SLOT_PX
        uv_x = col * SLOT_UV
        uv_y = row * SLOT_UV

        fname = BONE_TEXTURE_MAP[bone_name]
        img = Image.open(os.path.join(texture_dir, fname)).convert("RGBA")
        if img.size != (SLOT_PX, SLOT_PX):
            img = img.resize((SLOT_PX, SLOT_PX), Image.NEAREST)
        atlas.paste(img, (px_x, px_y))
        offsets[bone_name] = (uv_x, uv_y)

    return atlas, offsets, GRID_COLS * SLOT_UV, rows * SLOT_UV


def offset_uv(face_uv, du, dv):
    face_uv["uv"] = [face_uv["uv"][0] + du, face_uv["uv"][1] + dv]
    return face_uv


def remap_geo(geo_path, offsets, atlas_uv_w, atlas_uv_h, geometry_id):
    with open(geo_path, "r", encoding="utf-8") as f:
        data = json.load(f)

    geom = data["minecraft:geometry"][0]
    geom["description"]["texture_width"] = atlas_uv_w
    geom["description"]["texture_height"] = atlas_uv_h
    geom["description"]["identifier"] = geometry_id
    data["format_version"] = "1.12.0"

    for bone in geom.get("bones", []):
        name = bone["name"]
        if name not in offsets:
            continue
        du, dv = offsets[name]
        for cube in bone.get("cubes", []):
            uv = cube.get("uv")
            if uv is None:
                continue
            if isinstance(uv, dict):
                for face_key in ("north", "east", "south", "west", "up", "down"):
                    if face_key in uv:
                        offset_uv(uv[face_key], du, dv)
            elif isinstance(uv, list):
                cube["uv"] = [uv[0] + du, uv[1] + dv]

    return data


def main():
    if len(sys.argv) < 6:
        print(__doc__)
        sys.exit(1)

    geo_path = sys.argv[1]
    texture_dir = sys.argv[2]
    out_geo = sys.argv[3]
    out_png = sys.argv[4]
    geometry_id = sys.argv[5]

    atlas, offsets, atlas_uv_w, atlas_uv_h = build_atlas(texture_dir)
    data = remap_geo(geo_path, offsets, atlas_uv_w, atlas_uv_h, geometry_id)

    atlas.save(out_png)
    print(f"Atlas saved: {out_png}  ({atlas.size[0]}x{atlas.size[1]} px, UV space {atlas_uv_w}x{atlas_uv_h})")

    with open(out_geo, "w", encoding="utf-8") as f:
        json.dump(data, f, indent="\t")
    print(f"Geometry saved: {out_geo}")

    print("\nAtlas layout (UV offsets):")
    for name, (u, v) in offsets.items():
        print(f"  {name:25s} -> UV +({u}, {v})")


if __name__ == "__main__":
    main()
