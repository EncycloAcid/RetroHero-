# console3d: one-for-one 3D console models

Blender (bpy) scripts that model each console from Evan-Amos's reference photos on
Wikimedia Commons, then render it from the same camera as the photo so the two can be
compared side by side.

## Setup
- `pip install bpy` (Blender 5.x as a Python module), plus `numpy` and `pillow`.
- Reference photos are not kept in the repo. Download each console's Commons photo
  (named in the model file's header) to `refs/`.

## Pipeline for one console
1. **Mask.** `python3 refmask.py photo.jpg mask_<c>.npy` flood-fills the white backdrop.
2. **Camera.** There are two ways:
   - Silhouette fit (good for rounded handhelds):
     `S=24 ./fitrun.sh <c> photo.jpg mask_<c>.npy "" [crops]`.
     Narrow the search with `AZR=lo,hi ELR=lo,hi`.
   - Corner points (best for boxes): list `X Y Z px py` pairs in a text file, then run
     `python3 pnp.py pts.txt W H`. It prints an 8-value `CAM=` (az, el, roll, dist,
     lens, target xyz). Rendering with that value matches the photo exactly at photo
     size.
3. **Measure.** `decal.py` with a face-plane quad flattens the photo onto that face.
   `rectfix.py` fixes leftover skew. `grid.py` overlays a centimetre grid, so every part
   can be read off in cm.
4. **Printing.** `facedecal.py` cuts logos and labels from the flattened face and keys
   them (red, blue, dark, light, sat, any:hex) into crisp alpha decals.
   `kit.decal()` places them on the model.
5. **Check.** `align.py` and `sbs.py` produce side-by-side, blend and close-up crop
   sheets.

## Fitted cameras
| Console | Photo | Camera |
|---|---|---|
| NES | NES-Console-Set (front-left) | `CAM=27.6,29.5,179.2` |
| Game Boy | Game-Boy-Original | `TILT=0 CAM=4,9,100` |
| PS2 | Sony-PlayStation-2-30001-Console-FL | `CAM=25.3746,31.5404,-0.2305,255.6374,232.2674,1.3690,-3.4215,5.3220` |

Example: `S=48 RX=1280 RY=771 FIT=mask_ps2.npy CAM=... OUT=ps2.png python ps2.py`.
Omit `FIT`/`CAM` to get the default product-shot angle.
