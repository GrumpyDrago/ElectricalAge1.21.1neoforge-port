"""Exports the .blend models under src/main/resources to the .obj files the mod reads.

Run it with Blender 4.0 or newer, from the root of the repository:

    blender --background --python script/blender_export.py
        Exports every .blend whose .obj is missing or older.
    blender --background --python script/blender_export.py -- path/to/model.blend ...
        Exports only these, whatever their dates.
    blender --background --python script/blender_export.py -- --output-dir DIR path/to/model.blend ...
        Writes the .obj and .mtl into DIR instead, to compare them with the ones in use. Approves nothing.

The models come out as the mod's model loader (Obj3D) reads them: an `o` line per Blender object, whose name is the
part name the code asks for, triangles only, and the texture file names in the .mtl without folders. They come out in
the same place and orientation as the exports made with Blender 2.6, which the code is written for. Where the model's
current .obj names a part the Blender 2.6 way (object_mesh), that name is kept.

The .blend files of the original models were made with Blender 2.6. Newer Blenders drop their textures (the images
were assigned per face, not through materials) when opening them, so an export of one would come out untextured: they
are skipped, unless --force is given.

Every model folder exported here is added to script/approved_models.txt, so script/expansion_models.py, which
generates the models of the expansion, leaves it alone from then on.
"""
import argparse
import os
import sys

import bpy

REPO = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
RESOURCES = os.path.join(REPO, 'src', 'main', 'resources')
ASSETS = os.path.join(RESOURCES, 'assets', 'eln')
APPROVED = os.path.join(REPO, 'script', 'approved_models.txt')


def arguments():
    argv = sys.argv[sys.argv.index('--') + 1:] if '--' in sys.argv else []
    parser = argparse.ArgumentParser(prog='blender --background --python script/blender_export.py --')
    parser.add_argument('--output-dir', help='write the exports here instead, and approve nothing')
    parser.add_argument('--force', action='store_true', help='export .blend files made before Blender 2.80 too')
    parser.add_argument('blends', nargs='*', help='.blend files to export (default: every one that changed)')
    return parser.parse_args(argv)


def stale_blends():
    for dirpath, _, filenames in os.walk(RESOURCES):
        for name in sorted(filenames):
            if name.endswith('.blend'):
                src = os.path.join(dirpath, name)
                obj = src[:-len('.blend')] + '.obj'
                if not os.path.exists(obj) or os.path.getmtime(obj) < os.path.getmtime(src):
                    yield src


def read_textures(mtl_path):
    """{material: texture line} of a .mtl file."""
    textures, material = {}, None
    if os.path.exists(mtl_path):
        for line in open(mtl_path, encoding='utf-8', errors='replace'):
            words = line.split()
            if words and words[0] == 'newmtl':
                material = words[1]
            elif words and words[0] == 'map_Kd' and material:
                textures[material] = line.strip()
    return textures


def keep_old_textures(mtl_path, old):
    """Puts back the textures of the old .mtl for the materials that lost theirs."""
    if not old or not os.path.exists(mtl_path):
        return []
    lines = open(mtl_path, encoding='utf-8').read().splitlines()
    out, material, has_texture, kept = [], None, False, []

    def close():
        if material in old and not has_texture:
            out.append(old[material])
            kept.append(material)

    for line in lines:
        words = line.split()
        if words and words[0] == 'newmtl':
            close()
            material, has_texture = words[1], False
        elif words and words[0] == 'map_Kd':
            has_texture = True
        out.append(line)
    close()
    open(mtl_path, 'w', encoding='utf-8', newline='\n').write('\n'.join(out) + '\n')
    return kept


def read_parts(obj_path):
    """The part names of an .obj file."""
    if not os.path.exists(obj_path):
        return set()
    return {line.split()[1] for line in open(obj_path, encoding='utf-8', errors='replace')
            if line.startswith('o ') and len(line.split()) > 1}


def keep_old_part_names(obj_path, old_parts):
    """Renames the parts the current .obj calls object_mesh, as Blender 2.6 did, back to that name."""
    rename = {}
    for ob in bpy.data.objects:
        if ob.data is None:
            continue
        new = ob.name.replace(' ', '_')
        legacy = (ob.name if ob.data.name == ob.name else ob.name + '_' + ob.data.name).replace(' ', '_')
        if legacy != new and legacy in old_parts and new not in old_parts:
            rename[new] = legacy
    if not rename:
        return
    lines = open(obj_path, encoding='utf-8').read().splitlines()
    lines = ['o ' + rename.get(line[2:], line[2:]) if line.startswith('o ') else line for line in lines]
    open(obj_path, 'w', encoding='utf-8', newline='\n').write('\n'.join(lines) + '\n')


def export(blend, output_dir=None, force=False):
    name = os.path.splitext(os.path.basename(blend))[0]
    folder = output_dir or os.path.dirname(blend)
    obj = os.path.join(folder, name + '.obj')
    mtl = os.path.join(folder, name + '.mtl')
    current = os.path.join(os.path.dirname(blend), name)
    old_textures = read_textures(current + '.mtl')
    old_parts = read_parts(current + '.obj')

    bpy.ops.wm.open_mainfile(filepath=blend)
    if tuple(bpy.data.version) < (2, 80, 0) and not force:
        print('skipped %s: made with Blender %d.%d, an export would lose its textures (use --force to export anyway)'
              % (os.path.relpath(blend, REPO), bpy.data.version[0], bpy.data.version[1]))
        return None
    os.makedirs(folder, exist_ok=True)
    bpy.ops.wm.obj_export(
        filepath=obj,
        # Gives the same coordinates as the Blender 2.6 exporter with forward -Z and up X, which the code is written
        # for (checked against advancedenergymeter.obj): Blender 4+ reads the axis settings differently.
        forward_axis='Y',
        up_axis='X',
        export_triangulated_mesh=True,
        apply_modifiers=True,
        export_selected_objects=False,
        export_uv=True,
        export_normals=False,  # Obj3D works out its own normals.
        export_materials=True,
        path_mode='STRIP',  # just the texture's file name, next to the model
    )
    keep_old_part_names(obj, old_parts)
    kept = keep_old_textures(mtl, old_textures)
    print('exported %s%s' % (os.path.relpath(obj, REPO), ' (kept old textures: %s)' % ', '.join(kept) if kept else ''))
    return os.path.dirname(blend)


def approve(folders):
    """Adds the model folders to script/approved_models.txt."""
    lines = open(APPROVED, encoding='utf-8').read().splitlines() if os.path.exists(APPROVED) else []
    have = {l.strip() for l in lines if l.strip() and not l.lstrip().startswith('#')}
    new = []
    for folder in folders:
        rel = os.path.relpath(folder, ASSETS).replace(os.sep, '/')
        if rel.startswith('model/') and rel not in have:
            have.add(rel)
            new.append(rel)
    if new:
        header = [l for l in lines if l.lstrip().startswith('#') or not l.strip()]
        open(APPROVED, 'w', encoding='utf-8', newline='\n').write('\n'.join(header + sorted(have)) + '\n')
        print('approved: %s' % ', '.join(new))


def main():
    args = arguments()
    blends = [os.path.abspath(b) for b in args.blends] or list(stale_blends())
    if not blends:
        print('nothing to export')
        return
    folders = [f for f in (export(b, args.output_dir, args.force) for b in blends) if f]
    if not args.output_dir:
        approve(folders)


main()
