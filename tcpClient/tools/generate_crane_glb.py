"""Generate a small procedural tower-crane GLB when the course model zip is absent.

The node names intentionally match the course task book:
  Plane002
    Plane002_Material_#44_0001  (trolley)
    Plane002_Material_#44_0002  (hook)
    Plane002_Material_#44_0003  (rope)

Run:
  python tools/generate_crane_glb.py public/tdcfv2.glb
"""
import json
import struct
import sys

UNSIGNED_SHORT = 5123
FLOAT = 5126
ARRAY_BUFFER = 34962
ELEMENT_ARRAY_BUFFER = 34963

# Material palette (baseColorFactor RGBA, metallicFactor, roughnessFactor)
MATERIALS = [
    {"name": "CraneYellow", "pbrMetallicRoughness": {"baseColorFactor": [0.95, 0.61, 0.05, 1.0], "metallicFactor": 0.15, "roughnessFactor": 0.65}},
    {"name": "SteelDark", "pbrMetallicRoughness": {"baseColorFactor": [0.18, 0.20, 0.22, 1.0], "metallicFactor": 0.55, "roughnessFactor": 0.55}},
    {"name": "SteelLight", "pbrMetallicRoughness": {"baseColorFactor": [0.62, 0.66, 0.70, 1.0], "metallicFactor": 0.35, "roughnessFactor": 0.60}},
    {"name": "SafetyOrange", "pbrMetallicRoughness": {"baseColorFactor": [0.88, 0.25, 0.06, 1.0], "metallicFactor": 0.15, "roughnessFactor": 0.60}},
]


def add_box(positions, normals, indices, center, size):
    """Append an axis-aligned box (24 vertices / 36 indices) to the buffers."""
    cx, cy, cz = center
    hx, hy, hz = size[0] / 2.0, size[1] / 2.0, size[2] / 2.0
    # (normal, four corners in CCW order when viewed from outside)
    faces = [
        ((1, 0, 0), [(cx + hx, cy - hy, cz - hz), (cx + hx, cy - hy, cz + hz), (cx + hx, cy + hy, cz + hz), (cx + hx, cy + hy, cz - hz)]),
        ((-1, 0, 0), [(cx - hx, cy - hy, cz + hz), (cx - hx, cy - hy, cz - hz), (cx - hx, cy + hy, cz - hz), (cx - hx, cy + hy, cz + hz)]),
        ((0, 1, 0), [(cx - hx, cy + hy, cz - hz), (cx + hx, cy + hy, cz - hz), (cx + hx, cy + hy, cz + hz), (cx - hx, cy + hy, cz + hz)]),
        ((0, -1, 0), [(cx - hx, cy - hy, cz + hz), (cx + hx, cy - hy, cz + hz), (cx + hx, cy - hy, cz - hz), (cx - hx, cy - hy, cz - hz)]),
        ((0, 0, 1), [(cx - hx, cy - hy, cz + hz), (cx + hx, cy - hy, cz + hz), (cx + hx, cy + hy, cz + hz), (cx - hx, cy + hy, cz + hz)]),
        ((0, 0, -1), [(cx + hx, cy - hy, cz - hz), (cx - hx, cy - hy, cz - hz), (cx - hx, cy + hy, cz - hz), (cx + hx, cy + hy, cz - hz)]),
    ]
    for normal, corners in faces:
        base = len(positions)
        positions.extend(corners)
        normals.extend([normal] * 4)
        indices.extend([base, base + 1, base + 2, base, base + 2, base + 3])


def build_glb(output_path):
    chunks = []          # list of (positions, normals, indices, material_idx, name)
    def part(name, boxes, material):
        pos, nor, idx = [], [], []
        for center, size in boxes:
            add_box(pos, nor, idx, center, size)
        chunks.append((name, pos, nor, idx, material))

    # All coordinates are in millimetres; Plane002 scales the whole crane by 0.01.
    part("TowerBase", [((0, 70, 0), (620, 140, 620)), ((-300, 150, -300), (80, 160, 80)), ((300, 150, 300), (80, 160, 80))], 2)
    part("TowerMast", [((0, 1480, 0), (180, 2620, 180)), ((0, 1780, 0), (230, 90, 230)), ((0, 2380, 0), (230, 90, 230))], 0)
    part("CraneCab", [((0, 2870, 0), (280, 190, 240)), ((140, 2870, 0), (70, 90, 190))], 2)
    part("Jib", [((0, 2960, 0), (7000, 90, 110)), ((0, 3060, 0), (7000, 70, 70))], 0)
    part("CounterJib", [((-3280, 2920, 0), (520, 150, 150)), ((-3280, 2650, 0), (430, 300, 240))], 1)
    part("JibTie", [((0, 3110, 0), (2800, 40, 40)), ((0, 3250, 0), (4200, 30, 30))], 2)

    # Movable parts: their mesh origin is the node origin, positioned by app.js.
    part("Plane002_Material_#44_0001", [((0, 2880, 0), (280, 120, 190))], 3)
    part("Plane002_Material_#44_0003", [((0, 0, 0), (12, 4000, 12))], 1)
    part("Plane002_Material_#44_0002", [((0, -10, 0), (130, 130, 90)), ((0, -105, 0), (40, 70, 40)), ((0, -155, 0), (120, 35, 50))], 1)

    bin_data = bytearray()
    buffer_views = []
    accessors = []
    meshes = []
    nodes = [{"name": "CraneSceneRoot", "children": [1]},
             {"name": "Plane002", "children": [], "translation": [0.0, -14.0, 14.0], "scale": [0.01, 0.01, 0.01]}]

    def append_view(data, target):
        while len(bin_data) % 4:
            bin_data.append(0)
        offset = len(bin_data)
        bin_data.extend(data)
        buffer_views.append({"buffer": 0, "byteOffset": offset, "byteLength": len(data), "target": target})
        return len(buffer_views) - 1

    for node_name, positions, normals, indices, material in chunks:
        pos_bytes = struct.pack("<%df" % (len(positions) * 3), *[c for p in positions for c in p])
        nor_bytes = struct.pack("<%df" % (len(normals) * 3), *[c for n in normals for c in n])
        idx_bytes = struct.pack("<%dH" % len(indices), *indices)
        pos_view = append_view(pos_bytes, ARRAY_BUFFER)
        nor_view = append_view(nor_bytes, ARRAY_BUFFER)
        idx_view = append_view(idx_bytes, ELEMENT_ARRAY_BUFFER)

        xs = [p[0] for p in positions]; ys = [p[1] for p in positions]; zs = [p[2] for p in positions]
        accessors.append({"bufferView": pos_view, "componentType": FLOAT, "count": len(positions), "type": "VEC3", "min": [min(xs), min(ys), min(zs)], "max": [max(xs), max(ys), max(zs)]})
        pos_acc = len(accessors) - 1
        accessors.append({"bufferView": nor_view, "componentType": FLOAT, "count": len(normals), "type": "VEC3"})
        nor_acc = len(accessors) - 1
        accessors.append({"bufferView": idx_view, "componentType": UNSIGNED_SHORT, "count": len(indices), "type": "SCALAR"})
        idx_acc = len(accessors) - 1

        meshes.append({"name": node_name, "primitives": [{"attributes": {"POSITION": pos_acc, "NORMAL": nor_acc}, "indices": idx_acc, "material": material}]})
        nodes.append({"name": node_name, "mesh": len(meshes) - 1})
        nodes[1]["children"].append(len(nodes) - 1)

    while len(bin_data) % 4:
        bin_data.append(0)

    gltf = {
        "asset": {"version": "2.0", "generator": "tcpClient procedural crane generator"},
        "scene": 0,
        "scenes": [{"name": "CraneScene", "nodes": [0]}],
        "nodes": nodes,
        "meshes": meshes,
        "materials": MATERIALS,
        "accessors": accessors,
        "bufferViews": buffer_views,
        "buffers": [{"byteLength": len(bin_data)}],
    }
    json_bytes = json.dumps(gltf, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
    while len(json_bytes) % 4:
        json_bytes += b" "

    total = 12 + 8 + len(json_bytes) + 8 + len(bin_data)
    with open(output_path, "wb") as f:
        f.write(struct.pack("<4sII", b"glTF", 2, total))
        f.write(struct.pack("<I4s", len(json_bytes), b"JSON"))
        f.write(json_bytes)
        f.write(struct.pack("<I4s", len(bin_data), b"BIN\x00"))
        f.write(bin_data)
    print("generated", output_path, total, "bytes,", len(meshes), "meshes")


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "public/tdcfv2.glb"
    build_glb(out)