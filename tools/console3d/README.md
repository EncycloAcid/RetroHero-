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
| SNES (PAL / Super Famicom) | app's console_snes.webp, unsquashed x1/0.8 | `CAM=0,32,63` (mask `mask_snes_80.npy`) |
| PS2 | Sony-PlayStation-2-30001-Console-FL | `SWEEP=2.5 CAM=25.3746,31.5404,-0.2305,255.6374,232.2674,1.3690,-3.4215,6.0456` |

Example: `S=48 RX=1280 RY=771 FIT=mask_ps2.npy CAM=... OUT=ps2.png python ps2.py`.
Omit `FIT`/`CAM` to get the default product-shot angle.

## Lighting switches

- `NOFLOOR=1` hides the shadow-catcher floor (for cut-outs like the app's console images).
- `SWEEP=<strength>` adds a white studio floor in front that only shows in reflections, giving
  glossy front faces the same highlights as the Evan-Amos photos.
- `FRONT=<watts>` adds a softbox from the front.

## App drop-ins

`app/console_ps2.webp` is the PS2 render made with the same camera and crop as
`res/drawable-nodpi/console_ps2.webp` (photo bbox (86,72)-(1201,703), scaled to 720x406),
so the tray coordinates in `PhotoPs2TrayStage` stay valid. Render at 2x and crop:

    SWEEP=2.5 S=128 RX=2560 RY=1542 NOFLOOR=1 CAM=<PS2 CAM> OUT=app_ps2.png python ps2.py
    # crop (172,144,2402,1406) -> resize 720x406 -> webp

It was never wired in. The app now uses the downloaded-model render instead (see "PlayStation 2 (3D
render)" below).

`app/console_snes.webp` is the SNES render matched to the app's `console_snes.webp`. That image's
source photo is unknown and looks squashed vertically (about x0.8): with that factor undone, the
outline, the 24.2 cm body depth and the button proportions all agree on one camera (31-32 deg
up). The render is made at the unsquashed size, scaled to the app image's width and squashed
back by 0.8. `TOPLIT` (0..1) moves light from the front softboxes overhead and `WORLD` sets the
environment strength; the SNES defaults to `TOPLIT=0.7 WORLD=0.2` to match that photo's top light.

## Downloaded models (`sfmodel.py`)

Some consoles are rendered from existing 3D models instead of being built here. `sfmodel.py`
loads a glTF through the same lighting and camera kit. Extra switches:

- `GLTF=<path>` the model; `UNIT=<n>` scales metres to kit units (100 = cm).
- `HIDE=a,b` hides meshes whose names contain these strings.
- `RECOLOR=mat:#hex[:rough],...` replaces a material's base colour (texture unlinked).
- `ADDBOX=x0:x1:y0:y1:z0:z1:#hex,...` adds boxes in the model's own coordinates (slot cavities etc).

### Game Boy Color (in the app)

Model: "Game boy color" by movartD on Sketchfab
(https://sketchfab.com/3d-models/4c1e8354ac6d486da09a9030d0cd2dd4), licence CC BY 4.0.
Recoloured to the Grape shell, the cartridge hidden, and a dark cavity box plus a gold connector
added below the back-shell ledge so the slot reads as open:

    GLTF=gbc/scene.gltf UNIT=100 LENS=25 NOFLOOR=1 HIDE=default.001 \
    ADDBOX="-0.0445:0.0445:-0.0534:-0.0376:0.0256:0.0565:#0A0A0C,-0.04:0.04:-0.049:-0.042:0.0256:0.031:#B08A3A" \
    RECOLOR=Cheap_Toy_Plastic:#9A22C9:0.3,Cheap_Toy_Plastic.003:#9A22C9:0.3,Cheap_Toy_Plastic.004:#9A22C9:0.3,Cheap_Toy_Plastic.001:#9A22C9:0.3 \
    ROTZ=180 FRONT=500 SWEEP=1.5 WORLD=0.45 \
    TARGET=0,0,10 S=64 RX=1440 RY=1200 CAM=0,58,70 FIT=<zero mask 1200x1440> OUT=gbc.png python sfmodel.py
    # (turned round so the softbox and sweep light the back; #9A22C9 lands at hue 274 after AgX)
    # crop to the alpha bbox -> 720 wide -> res/drawable-nodpi/console_gbc.webp (720x717)

The slot lip (where the cart disappears) is at 40% of the image height and the opening spans
13%..87% of its width; `GameBoyGbaPhotoRearSlotStage` uses those numbers.

### Sega Genesis (in the app)

Model: "Sega Genesis Model 2 / Sega Mega Drive" by zerescas on Sketchfab
(https://sketchfab.com/3d-models/d8feaa413cc847a599e6a484cc4ed2b6), licence CC BY 4.0.
Textures as shipped, the two slot dust flaps hidden so the slot is open:

    GLTF=genesis2/scene.gltf UNIT=0.0448 LENS=30 NOFLOOR=1 HIDE="Cap 1,Cap 2" TARGET=0,0,2 \
    S=32 RX=1440 RY=1100 CAM=0,42,70 FIT=<zero mask 1100x1440> OUT=gen.png python sfmodel.py
    # crop (42,95)-(1398,1005) -> 720x483 -> res/drawable-nodpi/console_genesis.webp

Slot centred, near lip at 28.8% of the height, opening 44.6% of the width; the red power LED
(in the vent between POWER and RESET) at (0.50, 0.69).

### Nintendo DS Lite (in the app)

Model: "Nintendo DS Lite" by ivo_hr on Sketchfab
(https://sketchfab.com/3d-models/20b04ca556084032995684d8b387fd9e), licence CC BY 4.0.
The model has one untextured material; it is made glossy Polar White and a dark cavity plus
gold pins are added inside Slot-1. The stylus and power switch are on the right side of a real
DS Lite, not the back, so the back shows only L, R and the centred Slot-1.

    ROTZ=180 FRONT=600 SWEEP=2 WORLD=0.5 GLTF=dslite/scene.gltf UNIT=2.77 LENS=30 NOFLOOR=1 RECOLOR="Scene_-_Root:#EDEDF0:0.1" \
    ADDBOX="-0.79:0.47:0.5:1.27:-0.205:-0.035:#121215,-0.7:0.38:0.5:0.56:-0.16:-0.08:#B8923F" \
    TARGET=0,0,1 S=96 RX=1440 RY=700 CAM=0,26,60 FIT=<zero mask 700x1440> OUT=nds.png python sfmodel.py
    # (model turned round so the front softbox and white sweep give the gloss on the back)
    # levels rgb = (rgb - 18) * 1.22; crop (42,105)-(1398,595) -> 720x260 -> res/drawable-nodpi/console_nds.webp

Slot-1 top edge at 88.3% of the height, 37.1%..63.4% of the width.

### NES (in the app)

Model: "Nintendo Entertainment System" by greenestbanana on Sketchfab
(https://sketchfab.com/3d-models/c2332d623b364132bd780720eb74bddf), licence CC BY 4.0.
Controller, cables and floor hidden; plastics warmed to real NES grey. The cartridge door's
front plate (and its label) is swung 80 degrees up into the bay about its top edge, leaving the
top lip in place. `ROTOBJ`/`CUTOBJ` in `sfmodel.py` do that.

    COMMON='GLTF=nes/scene.gltf UNIT=100 LENS=30 NOFLOOR=1 RECOLOR=NesPlasticLight:#C9C6BE:0.5,NesPlasticDark:#3C3C3E:0.45
      HIDE=Object_38,Object_40,Object_42,Object_44,Object_46,Object_48,Object_50,Object_52,Object_55,Object_57
      TARGET=0,0,4 S=96 RX=1440 RY=950 CAM=-6,30,80 FIT=<zero mask 950x1440>'
    env $COMMON ROTOBJ="Object_21:0:-0.0985:0.0432:x:80:y:lt:-0.0975,Object_23:0:-0.0985:0.0432:x:80" OUT=nes_open.png python sfmodel.py
    env $COMMON OUT=nes_closed.png python sfmodel.py
    # crop (42,33)-(1398,917) -> 720x469: open -> console_nes.webp;
    # closed, transparent outside (195,462)-(1035,690) -> console_nes_door.webp (faded in as the door shuts)

Bay mouth centred at 42.8% of the width, its lower edge at 60.7% of the height; power LED at
(0.151, 0.893).

### PlayStation (in the app)

Model: "Playstation 1 with Crash Bandicoot Disc" by Sheyk940 on Sketchfab
(https://sketchfab.com/3d-models/93dbf6c499d84ae2ae2c7b07aa537a11), licence CC BY 4.0.
An original SCPH-1001 with the real disc bay (laser sled, spindle). Controller, cable, plugs and
the disc are hidden (`recipes/ps1_hide.txt`); the lid parts (`recipes/ps1_lid.txt`) are swung on
the rear hinge with `ROTOBJ` (`recipes/ps1_rot.sh <deg>`).

`recipes/ps1_layers.sh` renders, all through one locked camera (`CAMSAVE`/`CAMLOAD`):
the console with the lid up, the body with no lid, and the lid alone at -78..0 degrees
(`ONLY=` makes everything else a holdout, so the body still hides the hinge). Every layer is
cropped to (180,27)-(1260,1053), scaled to 720x684 and colour-corrected to the real PS1 grey
(RGB x 0.885/0.868/0.868, measured against Evan-Amos's PSX-Console-wController photo):
console_ps1 (lid up), console_ps1_body, console_ps1_lid (7 lid frames stacked, placed at
(151,3) 419x578), console_ps1_closed (body + shut lid, for previews).

The disc ellipse comes from projecting the model's own disc seat: centre (0.50, 0.645), radii
0.212 x 0.136 of the image.

## Game Boy, Game Boy Color, Game Boy Advance (3D renders)

All three are rendered from downloaded models, seen from the front-right and slightly above.
Shared settings: `LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 S=64`. `FIT=` takes a zero mask
of 1000x1500 (GB, GBC) or 1500x1000 (GBA).

| Console | Model | Licence | Settings |
|---|---|---|---|
| Game Boy | "Nintendo Game Boy (Original 1989)" by lokeig, uid ad2f6be906e948f793fe722bbae5d29c | CC BY-NC 4.0 | `UNIT=100 HIDE=cartridge,chip CAM=22,14,100` |
| Game Boy Color (Teal) | "Game Boy Color" by wikiti, uid 03c6fe28d45244d2acd55486e3cfee19 | CC BY 4.0 | `UNIT=7.5 CAM=22,14,100 CUTBOX="defaultMaterial.002:-0.6:0.6:-0.06:0.3:0.80:1.0"` |
| Game Boy Advance (Indigo) | "Gameboy Advance" by rafaelfrsy, uid 5e3a8a7ba87d4a9b913ae3ac7c491883 | CC BY 4.0 | `UNIT=1 CAM=18,22,100 PYHOOK=hooks/smooth.py SMOOTHDEG=50 RECOLOR="blinn2:#262B27:0.12,lambert10:#262B27:0.12"` |

Model fixes:

- **Game Boy:** the two cartridges are hidden.
- **GBC:** the `CUTBOX` removes the cart left in the slot. The game screenshot on the screen is
  painted over with an off-LCD colour (#343A32) in a copy of the glass texture, and the
  emissive map is blanked.
- **GBA:** the low-poly shell is smoothed by `hooks/smooth.py` (clear custom normals, smooth by
  angle). The white screen is recoloured to a dark LCD.

`recipes/pack.py` crops each render to its alpha and scales it to 720 wide: GB 720x1195, GBC
720x1194, GBA 720x508.

`recipes/frac.py` projects model points into the crop, giving these fractions:

| Console | Slot centre (x) | Slot top (y) | Power lamp |
|---|---|---|---|
| GB | 0.546 | 0.012 | BATTERY lamp (0.113, 0.249) |
| GBC | 0.54 | 0.006 | POWER (0.100, 0.183) |
| GBA | 0.497 | 0.055 | POWER (0.800, 0.290) |

In the app (`GameBoyGbaPhotoRearSlotStage`, the `GB_FRONT_*` constants), the cart is drawn
behind the render and sticks out of the slot by the real amount: about 22 mm on DMG/GBC, 12 mm
on GBA. Stock hues for recolouring editions are GBC 180 (teal) and GBA 226.

## Super Nintendo (US)

- **Model:** "Super Nintendo Game Console" by Laserdesign on Sketchfab
  (uid 1a6e9379d2de450c84523846668ef082). It's a laser scan of a real console with a baked
  colour texture.
- **Licence:** CC BY-NC 4.0, so non-commercial use only.

    GLTF=snes2/scene.gltf UNIT=0.05 LENS=30 NOFLOOR=1 TARGET=0,0,1.5 S=64 RX=1440 RY=920 \
    CAM=0,38,70 FIT=<zero mask 920x1440> OUT=snes.png python sfmodel.py

The render is cropped to (212,17)-(1227,902) and scaled to 720x628.

- **Slot:** the flaps meet at y 0.24, the front edge of the opening is at 0.275, and it's
  centred. The cart's lip clip uses 0.275.
- **Power LED:** (0.099, 0.878).

## Nintendo 64

- **Model:** "N64" by eleksri0 on Sketchfab (uid 9e8ae956b60946638b2b7ccd24431d5e). It's
  untextured, but the geometry is detailed.
- **Licence:** CC BY 4.0.
- **Colour:** recoloured charcoal `#2E2E31`, roughness 0.5.

The model has no front logo window. `decals/n64_window.png` rebuilds it:

- A black glossy panel.
- The "N" cube logo, lifted and perspective-corrected from Evan-Amos's public-domain photo
  `File:N64-Console-Set.png`.
- "NINTENDO⁶⁴" set in Jost Bold.

`decals/n64_led.png` is the LED lens. Both go on as 3D decals, using the `DECAL` option in
`sfmodel.py`, on the front face (`y = -9.48`, import coords):

    Y=-9.48; GLTF=n64/scene.gltf UNIT=0.4 LENS=30 NOFLOOR=1 TARGET=0,0,1.3 S=64 RX=1440 RY=900 \
    CAM=0,35,70 FRONT=500 SWEEP=1.0 WORLD=0.5 RECOLOR="initialShadingGroup:#2E2E31:0.5" \
    DECAL="decals/n64_window.png|-1.85,$Y,3.55;1.85,$Y,3.55;1.85,$Y,1.0;-1.85,$Y,1.0|0.15|-0.02#decals/n64_led.png|-0.26,$Y,0.75;0.26,$Y,0.75;0.26,$Y,0.5;-0.26,$Y,0.5|0.2|-0.02" \
    FIT=<zero mask 900x1440> OUT=n64.png python sfmodel.py

The render is cropped to (32,47)-(1407,852) and scaled to 720x422.

- **Slot:** lip at 0.25, centre x 0.49.
- **LED:** (0.500, 0.971).

## Nintendo Switch

- **Model:** "Nintendo Switch 3D Scan in Full Color" by Laserdesign on Sketchfab
  (uid d342eadd37684f4ca36252e2ee0289d5). It's a laser scan of a grey-Joy-Con Switch.
- **Licence:** CC BY-NC 4.0.

`hooks/switch_neon.py`, run through the new `PYHOOK` option, works on the scan's single mesh by
position:

- It tints the Joy-Con shells neon blue (`x < -54.6 mm`) and neon red (`x > 118.7 mm`).
- It leaves the raised sticks and buttons dark.
- It makes the front glass glossy black.

`ADDBOX` adds the game-card flap, standing open, and the black slot opening at the real spot on
the top edge (x 82–105 mm):

    GLTF=switch/scene.gltf UNIT=0.06 LENS=30 NOFLOOR=1 TARGET=0,0,3 S=64 RX=1440 RY=800 CAM=0,24,70 \
    FRONT=500 SWEEP=1.5 WORLD=0.5 PYHOOK=hooks/switch_neon.py \
    ADDBOX="82.5:105.5:10.3:11.8:61.0:70.5:#1A1A1C,83.5:104.5:3.2:10.2:60.95:61.2:#060606" \
    FIT=<zero mask 900x1440> OUT=switch.png python sfmodel.py

The render is cropped to (34,98)-(1406,703) and scaled to 720x317.

- **Flap:** x 0.714–0.808, centre 0.761.
- **Card lip:** 0.123, at the front edge of the top.
- **Screen glow rect:** (0.220, 0.233, 0.564, 0.637).

## 3DS, DS Lite and PSP-1000 (3D renders)

Rendered from downloaded models with `LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 S=64`
(PSP: `LENS=80`), framed to match the photos they replace.

| Console | Model | Licence |
|---|---|---|
| 3DS (Aqua Blue) | "Nintendo 3DS" by Broeach8972, uid 3409850b12cb4b4ea662784e1d78eab7 | CC BY 4.0 |
| DS Lite (Black) | "Nintendo DS Lite" by Cianon, uid ca529eb7208746e89b7a28fd2246659d | CC BY 4.0 |
| PSP-1000 | "Sony PSP" by Ilya Ostrovsky (strov), uid dca89d10ec304d0cab76837750df7761 | CC BY 4.0 |

**3DS:** `UNIT=1 ROTZ=180 PYHOOK=hooks/tint.py`, `CAM=20,52,64` (the angle a silhouette fit to the old photo found).

- `HIDE="Touchpen,=Object_21,...,=Object_37"` drops the duplicate shells that darkened the top
  screen.
- `MOVEOBJ="Object_12:0.69:0.70:0,Object_13:-0.69:-0.70:0"` puts two swapped parts back.
- `TINT="$(cat recipes/3ds_tint.txt)"` shifts the body to Aqua Blue.
- The render is 720x677. The power LED is at (0.686, 0.970), on the front edge under POWER.
  The stock hue is 199.

**DS Lite:** `UNIT=0.1 CAM=22,52,100`. The lid is opened 40° wider to about 150° with
`ROTOBJ="Clamshell:0:19:18:x:-40,Glass:0:19:18:x:-40"`.

- In a copy of the model, the two screen images in `03_-_Default_baseColor` (x 1622-2007,
  y 1474-2019) are filled with off-LCD grey (118,120,116), and the emissive map is blanked.
- The render is 720x674. The power LED is at (0.825, 0.578), on the hinge's right end.

**PSP:** `UNIT=1 HIDE=ground CAM=4.2,23.3,49.6`, straight on.

- In a copy of the model, the XMB screen in `sony_psp_baseColor` (x 41-1628, y 1520-2407) is
  filled near-black. The same island gets a flat normal and an even roughness (G=40) so the
  glass doesn't look smudged, and the emissive map is blanked.
- The render is 720x325. The POWER lamp is at (0.966, 0.632).

`hooks/tint.py` holds the `TINT` and `MOVEOBJ` options and then runs `fix_ior.py`.

In the app, the card or UMD drops in behind the console and is hidden once it's in: the
DS/3DS card behind the upper screen, the UMD behind the PSP, where its back door is.

## PlayStation 2 (3D render)

`console_ps2.webp` (720x427) comes from "Sony PlayStation 2" by Dolgov (Dolgov12), uid
b53f858aa1584229a7f906239fc158a2 (Sketchfab, CC BY 4.0), with `UNIT=100 LENS=50 CAM=30,34,100`.

- **Accessories:** the model has a controller, a cable and a memory card in one mesh
  (`PS2_Details_M_PS2_Details_0`). The `CUTBOX` list in `recipes/ps2_cut.txt` deletes every face
  of it above the lid, in front of the face, past either end, and plugged into the ports. The
  tray door and the PS logo stay. `HIDE=PS2_Box` drops the retail box.
- **Finish:** `PYHOOK=hooks/rough.py ROUGH="M_PS2_Body:0:0.30,M_PS2_Details:0:0.30"
  VALMUL="M_PS2_Body:0.8"`. This sets a constant roughness of 0.30 and darkens the body by 20%,
  so the scuffed roughness map doesn't turn the lid grey.
- **Tray:** the mouth and slide in `PhotoPs2TrayStage` come from `recipes/frac.py`, with ROOT
  (-0.017349, -9.281853, 0.071599) at scale 100. The mouth runs from x -0.005 to 0.125 at
  z 0.066, on the groove above the PS logo, which gives render px (248,258)-(501,344). A 12 cm
  slide gives (-148,152). The RESET lamp is at (523,341).

## Dreamcast (3D render)

`console_dc.webp` (720x578) comes from "Sega Dreamcast" by Zerescas, uid
f82d99e4739e42f4abfc37cb97918cfc (Sketchfab, CC BY 4.0).

- **Shell:** the model's case material is dark glass: base colour factor 0.18, transmission 1,
  alpha blend. A copy of `scene.gltf` sets the factor to 1, drops the transmission extension and
  makes the material opaque. `HIDE=Disc_Disc_0` hides the disc.
- **Settings:** `UNIT=10 CAM=34,40,172 WORLD=0.15 LIGHTMUL="fill:0.35,key:1.7,top:1.2"
  PYHOOK=hooks/rough.py NONORMAL=Case,Door_and_ports VALMUL="Case:1.15,Door_and_ports:1.15"`.
  `LIGHTMUL` (in `kit.py`) scales the named studio lights, so the white shell gets some shape.
- **Lid:** `recipes/circ.py` projects a circle onto the crop. The lid rim is centre (0, 0) and
  radius 1.12 at z 1.05, in import units, with ROOT (0, -1.20156, -0.02226) at scale 10. That gives
  the `PhotoLidSpec` oval (133,96)-(575,368). The power lamp is the triangle at the front of the
  lid, (238,338).

## Sega Saturn (3D render)

`console_saturn.webp` (720x521) comes from "Sega Saturn" by evansharp, uid
12050d94b9264056968994a207e127fc (Sketchfab, CC BY 4.0). It is the later model, with round
buttons.

- **Settings:** `UNIT=1 CAM=22,40,106`, the defaults otherwise.
- **Lid:** the `PhotoLidSpec` rounded rectangle is (172,86)-(562,324) with corner 84, around the
  CD door.
- **Lamp:** the power lamp is just inside the power button, at (165,298).

## Sega CD Model 2 (built around the Genesis model)

No downloadable Sega CD model exists. Sketchfab, CGTrader, TurboSquid, Free3D and yeggi were all
searched. So `hooks/segacd.py` builds a Model 2 drive in Blender around zerescas's Genesis
Model 2 model, in cm with the front at -y:

- **Genesis:** shifted 6.35 cm left and lifted onto a base plate. The plate runs under both
  units, with a soft front lip and a large front-right radius.
- **Drive:** about as wide as the Genesis. A glossy grey band runs across the lower front, under
  a black upper shell with a soft top edge.
- **Lid:** an inset satin lid with the grey oval grip near its front.
- **Printing:** the SEGA/CD logo at the back, the compact disc mark, and ACCESS and OPEN on the
  band. There's a back vent grille, the ACCESS lamp and the OPEN button.

    GLTF=genesis_2/scene.gltf UNIT=0.0448 HIDE="Cap 1,Cap 2" PYHOOK=hooks/segacd.py FONTS_DIR=fonts \
    LENS=30 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 TARGET=0,0,2 CAM=10,34,90 \
    S=64 RX=1440 RY=816 FIT=<zero mask 408x720> OUT=scd.png python sfmodel.py

The camera is nearly frontal, so the lid comes out close to an axis-aligned rectangle for
`PhotoLidSpec`. The crop is 720x315.

- **Lid:** `recipes/circ.py` with root `0,0,0,1` (the hook's geometry is in world cm) projects
  the lid corners. That gives the rounded rectangle (422,36)-(692,196), corner 26.
- **Lamp:** the ACCESS lamp is at (422,251).

## Atari 2600 and Master System (3D renders)

These two use `DrawnConsoleLayout` in `ConsoleDrawings.kt`, not a `PhotoLidSpec`. The layout
gives the slot centre and lip and the lamp position as fractions of the 720-wide crop.

- **`console_atari2600.webp` (720x437):** "Atari 2600" by vm-models, uid
  d02fe33dee524447b7dd00e7ca939cc4 (Sketchfab, CC BY 4.0). This is the four-switch woodgrain
  model.
  - Settings: `UNIT=100 HIDE=controller,cable LENS=50 CAM=31,36.2,142` with a zero mask.
  - Layout: slot (0.55, 0.30), lamp (0.31, 0.165).
- **`console_sms.webp` (720x364):** "Sega Master System" by dark_igorek, uid
  0ec998c9b9de4e7f956cab56bbca3c0f (Sketchfab, CC BY 4.0).
  - Settings: `UNIT=100 HIDE="cable,card,cartridge,control_pad,floor" CAM=24,35.5,172`.
  - Layout: slot (0.68, 0.20), lamp (0.115, 0.465).

## Atari Lynx (3D render)

`console_lynx.webp` (720x447) comes from "Atari Lynx" by theprixstudios, uid
19163d8c9a464eda85977f245b3e6525 (Sketchfab, CC BY 4.0). This is the first model; the old
picture was a Lynx II.

The model stands upright with its face toward -y. `hooks/rotroot.py` with `ROOTRX=-90` lays it
on its back and puts it back on the floor. `DARKGLASS=Screen_geo_AtariLynx_mat_0` swaps the worn
screen texture for dark glass.

- **Settings:** `UNIT=100 LENS=50 CAM=14,52,136` with a zero mask.
- **Layout:** slot (0.70, 0.28) on the back edge right of centre, lamp (0.31, 0.335) by ON.

## Built from scratch: PC Engine, Neo Geo AES, Atari 7800, ColecoVision, Jaguar, Game Gear, Neo Geo Pocket Color, WonderSwan, Virtual Boy, 32X

No downloadable 3D model of these consoles exists. Sketchfab, CGTrader, TurboSquid, Free3D and
yeggi were all searched. So each one is built in Blender from measurements and reference photos,
by a script in `proc/`. All of them use the helpers in `proc/pk.py`: extruded outlines and side
profiles, lofts, boolean cuts, grilles, tubes, a gradient material, and text on top, front and
sloped faces.

Run one as `FONTS_DIR=fonts S=64 RX=.. RY=.. FIT=<zero mask> CAM=az,el,dist OUT=x.png python proc/<id>.py`.

| Console | Size (cm) | Camera | Crop | Slot | Lamp |
|---|---|---|---|---|---|
| `pce` (white PC Engine) | 14 x 14 x 3.7 | 30.8,29,114.4 | 720x453 | (0.54, 0.31) | power slider (0.086, 0.655) |
| `neogeo` (AES) | 32.5 x 23.7 x 6 | 30,34,90 | 720x462 | (0.55, 0.29) | power knob (0.18, 0.32) |
| `atari7800` | 32 x 23.5 x 5.8 | 26,36,95 | 720x526 | (0.53, 0.36) | power (0.088, 0.477) |
| `coleco` | 36 x 21 x 5.6 | 31,34,150 with `WORLD=0.45` | 720x376 | (0.54, 0.53) | power (0.40, 0.475) |
| `jaguar` | 25 x 24 x 6.5 | 32,30,80 | 720x424 | (0.585, 0.205) | power button (0.337, 0.653) |
| `gg` (Game Gear, face up) | 21 x 11 x 3.2 | 6,62,86 | 720x436 | top edge (0.524, 0.10) | POWER lamp (0.288, 0.277) |
| `ngp` (Pocket Color, carbon) | 13 x 8.7 x 2.5 | 18,50,80 | 720x511 | top edge (0.61, 0.135) | (0.314, 0.094) |
| `ws` (WonderSwan, smoke) | 12.1 x 7.4 x 2.3 | 14,55,70 | 720x509 | top edge (0.608, 0.139) | (0.75, 0.62) |
| `vb` (Virtual Boy on its stand) | visor 21.5 x 11 x 9.6, 22 tall | 34,16,110 | 720x720 | top hump (0.49, 0.05) | (0.092, 0.303) |

The handhelds lie face up with +y as the top edge, where the cartridge goes. The only Virtual Boy
models found online are a raw scan and an untextured model whose stand is in loose pieces, so it
is built here too. `checkmat` gives
the Pocket Color its carbon dot pattern.

**32X:** `hooks/s32x.py` builds the 32X in the cartridge slot of zerescas's Genesis Model 2
(the same base as the Sega CD). The parts are a stem in the slot, a lofted mushroom cap, and a
ridge with the top slot and the GENESIS 32X badge. Run it as `GLTF=genesis_2 UNIT=0.0448
HIDE="Cap 1,Cap 2" PYHOOK=hooks/s32x.py CAM=22,36,110` with a zero mask. The crop is 720x569,
the slot is at (0.58, 0.134), and the Genesis power lamp is at (0.186, 0.61).

`recipes/circ.py` with root `0,0,0,1` projects the slot centre and the lamp. The scripts work in
world cm.

## GameCube (DOL-001)

- **Model:** "Gamecube With Controller" by ZodaSG on Sketchfab
  (uid adfb4f6ce4ca4b97a7ef9c96fd10632d), licence CC BY 4.0.
- **Setup:** copy `recipes/gc_env.sh` and `recipes/gc_layers.sh` into `work/`, and
  `hooks/fix_ior.py` and `hooks/gc_lid.py` into `hooks/`. `work/m_1200x1500.npy` is
  `np.zeros((1500, 1200))`.

The model's lid is welded to the top shell, so it's cut free first:

- `SPLITBOX ...:cut` slices the shell along the lid's outline (`bisect_plane` on all six faces
  of the box) before moving the lid's faces into `gc_lid` and its front tab into `gc_lid2`.
  Without the slice, big triangles spanning the seam either went missing or left shards.
- The controller and the orange strip lamp are hidden. `Inside_Purple`'s cover is cut away.
- A disc recess, spindle, lens and floor are added with `ADDCYL`/`ADDBOX` (the model has no
  drive). The recess is 0.47 units in radius, about 82 mm across, the size of a GameCube disc.
- An indigo plate (`addbox2`) closes the lid's hollow underside. `hooks/gc_lid.py` swings it
  with the lid, since `ROTOBJ` only reaches imported meshes.
- `hooks/fix_ior.py` resets the model's IOR of 1000, which had turned the plastic into a tinted
  mirror.
- The shell is `#4A2292` at roughness 0.55. The top renders (96, 89, 160) against (101, 90, 168)
  measured on Evan-Amos's GameCube-Console-Set photo.

New `sfmodel.py` options used here:

- `SPLITBOX=name:x0:x1:y0:y1:z0:z1:newname[:cut]`, `ADDCYL=x:y:z0:z1:r:#hex[:rough]`.
- `HIDEPOST=a,b` hides parts made after import (split parts, added boxes) by exact name.
- `ONLY=` now runs after those parts exist, so added boxes become holdouts too.
- `CAMSAVE` also saves the model's placement, and `CAMLOAD` restores it. A swung lid changes
  the bounding box, which used to nudge the framing between layers.

`recipes/gc_layers.sh` renders the lid open at -100 degrees, the body without the lid, the
closed console, and the lid alone at -100..0 in 7 steps. `recipes/gc_pack.py` crops all of them
to (236,38)-(964,1462) and scales them to 720x1408. That gives:

- `console_gc`: lid open.
- `console_gc_body`: no lid.
- `console_gc_closed`: for previews.
- `console_gc_lid`: 7 frames of 566x972, placed at (77,6).

`recipes/gcproj.py` projects the recess through the saved camera. The bay is centred at
(0.50, 0.625), radii 0.276 of the width and 0.090 of the height. The real power lamp is amber,
beside POWER on the top: (0.139, 0.507). The stock hue for editions is 246.

## Insertion rigs: cartridges and cards (`rig/`)

The insert animation draws the real media in 3D through the camera of the console's own render,
so it goes into the actual slot. Nothing is painted over the picture.

1. `rig/run.sh` reruns each console's final render with `RIGSAVE=rig/<id>.blend`.
   - `kit.render()` then saves the finished scene and `<path>.json` (camera P, w, h), and stops before rendering.
2. Find the slot with the helpers. Each runs under Blender's python, or `python3` where it only reads images:
   - `rig/hmap.py X.blend out.png z|y|Y` ray-casts a heightmap of the meshes under `root`.
   - `rig/hview.py` colours it, with grid labels.
   - `rig/prof.py hm.png x|y value lo hi` prints a height profile.
   - `rig/hole.py` finds hole boxes.
   - `rig/probe.py X.blend objs ox,oy,oz,dx,dy,dz` prints world bounding boxes and ray hits.
3. `rig/build.py` holds one spec per console. Its fields:
   - The render and crop.
   - `k`: centimetres per world unit.
   - The slot opening point, and the media frame: `TOP`, `BACKUP`, `EDGE_DOWN`, or explicit `V` and `N`.
   - Media width, thickness and insertion depth, in cm.
   - The approach path.
   - Extra clip planes: `clipn`, `clipz`, and `walls`, which are planes through the camera centre.
   - Whether the media draws in front of or behind the console.

   `python3 rig/build.py check id,id` writes overlays: green is seated, red is the start, cyan is the clip point. `python3 rig/build.py kt` writes `MediaRigs.kt`.
4. `MediaRigStage.kt` draws it:
   - The media is a box posed along the path and clipped by the slot planes (Sutherland-Hodgman).
   - Each face is mapped with `Matrix.setPolyToPoly`.
   - The thickness is a stack of shell-tinted silhouette slices.

The PC Engine model now has its HuCard slit in the back wall of the card channel at y = 1.0, instead of a hole in the floor. The card drops into the channel and slides back into the slit.

## Insertion rigs: disc lids (`lidr/`, `hooks/lid.py`)

`hooks/lid.py` makes a model's lid swing (`LIDDEG`, negative opens) on a hinge (`LIDHINGE=y:z`, axis along x). It also adds a dark disc well with a spindle and lens under the lid (`LIDBAY`). The lid is picked out in one of three ways:

- `LIDSPLIT` + `LIDRECT`: faces of a mesh inside a rounded rectangle.
- `LIDOBJ`: whole objects.
- `LIDGRAB`: objects inside a box.

`LIDNAMES` writes the lid's object names, one per line, for `ONLY=@file`. The Sega CD hook cuts a real well into its shell when `SCDWELL=1`.

`lidr/run.sh saturn|dc|segacd` renders:

- the lid open at -75 degrees, fitted and saved with `CAMSAVE`;
- the body without the lid;
- the lid alone at 7 angles from -75 to 0.

All of them use one camera. `lidr/pack.py` crops them alike to 720 wide, giving `console_<id>_open`, `_body` and `_lid` (a strip). It also prints the Kotlin `DiscRig` entries:

- the camera matrix in picture pixels;
- the spindle seat;
- the disc radius (6 cm / k);
- the bay opening and its height;
- the LED.

`lidr/pack_old.py` does the same for the earlier PS1 and GameCube lid layers.

| Console | Seat (world) | k (cm/unit) | Bay opening | Lid hinge |
|---|---|---|---|---|
| Saturn | (0, -0.8, 5.3) | 1.14 | rounded rect x -7.0..6.95, y -7.15..5.55, r 2.5, z 6.0 | y 5.6, z 6.1 |
| Dreamcast | (0, 0.33, 9.25) | 0.71 | circle r 11.5 at (0, 0.3), z 9.5 | y 12.6, z 11.0 |
| Sega CD | (14.05, 0.95, 4.3) | 1 | rounded rect x 6.85..21.25, y -6.85..8.75, z 5.05 | y 9.1, z 5.2 |
| PS1 | (-0.1, 0.1, 5.13) | 1.11 | circle r 7.45, z 4.91 | y 4.75, z 5.0 |
| GameCube | spindle, 8 cm disc | ~1.65 | the lid split box, z 1.2 (model units) | y 0.80, z 1.29 |

`DiscRigStage.kt` draws the scene in this order:

1. The open render.
2. The disc, mapped flat through the camera onto its square. It is tilted toward the viewer while held, then lowered onto the spindle, and clipped to the bay opening once it is below the rim.
3. Once the lid starts to close, the body plus the rendered lid frames.

While the lid is higher than the camera's elevation, it stands behind the disc. Below that, it passes in front of the disc.

## Real 3D meshes in the app (`mesh/`)

The 3D stage draws real, textured meshes made from the same Blender scenes, instead of
procedural boxes. Each console ships `app/src/main/assets/console3d/<id>.bin` (RHM1 mesh),
`<id>.webp` (baked colour) and `<id>_mask.png` (which texels are shell plastic, for edition
repaints).

1. `mesh/blends.sh <id>` saves a closed-lid `.blend` per console to `mesh/bl/`.
2. `mesh/exportall.sh <id>...` runs `mesh/export.py` on each one:
   - it decimates to a triangle budget (`TRIS`), and
   - samples the full model's own corner normals;
   - it bakes diffuse colour into a smart-UV texture (`TEX`), and
   - casts per-vertex AO rays against the full model;
   - it splits the lid into part 1 with a hinge joint (`PARTFILE`, `JOINTS`).
   - Options for dense models:
     - `PLANAR=deg` merges near-flat faces first.
     - `BUDGET=sqrt` gives each part triangles in proportion to the square root of its count, so a dense part can't starve the shell.
     - `NODEC=name,...` keeps named parts undecimated.
     - The GameCube uses all three.
3. `mesh/install.py <id>...` copies the files into the app's assets.
4. `mesh/viewbin.py` is a numpy reference renderer for a `.bin`. `mesh/dims.py` checks
   the width : depth : height ratios against published sizes.

The proportions were checked against [dimensions.com](https://www.dimensions.com),
[Wikipedia](https://en.wikipedia.org/wiki/Wii) and
[Nintendo's Wii U spec page](https://www.nintendo.co.jp/wiiu/hardware/specs/index.html).
Every checked console is within 7%, except that the GameCube's carry handle adds depth
beyond the published size.

### Wii and Wii U

- "Nintendo Wii (RVL-001)" by Djsigksj on Sketchfab (uid 84d7958819f34ab6ad4d30dbbaed11c3),
  licence CC BY 4.0. Its faces are wound inconsistently, so the app draws it double-sided.
- "Nintendo Wii U" by joshuagoldenburgh on Sketchfab (uid 2b1d5f3a3c1e4ee59cd40d50ba1e2922),
  licence CC BY 4.0. It is exported with `ENGROTY=-90`.

### More systems from downloaded models

All of these are CC BY 4.0 on Sketchfab. Each is cut down to the console itself
(`HIDEOUT` box or `HIDE`) and set up in `mesh/blends.sh`.

| System | App id | Model | Author | Sketchfab uid |
|---|---|---|---|---|
| PlayStation Vita (PCH-1000) | `psvita` | "PS Vita" | mxiv | d0241d08cee04a169148c275cecc1a5b |
| SG-1000 | `sg1000` | "Sega SG-1000" | marcllobet | 3efdf97d1d6c48c98bdaa01d100f95bd |
| Intellivision | `intellivision` | "Matel - Intellivision" | digitalheritageaustralia | 28b8c481499244f7a6259893bb29e077 |
| Vectrex | `vectrex` | "Vectrex From Sanic R" | sanicteam | 190b8da905b14a6e8cb02b39ec98920a |
| MSX (Daewoo DPC-200) | `msx` | "MSX DCP-200" | adelin | 37e420cf17ba4092a1e817c998522555 |
| Commodore 64 | `c64` | "Commodore 64 \|\| Computer" | dark_igorek | 3da4b1bade284fdb94d34573e9ff7002 |
| Amiga 500 | `amiga` | "Commodore Amiga 500 \|\| Computer" | dark_igorek | 9c21f636edd44371ac81ce1c3ff6c987 |
| Philips CD-i 450 | `cdi` | "Philips CD-i 450 (Low Poly)" | jappawakka | 3186b09a0d67448b957ce7958300c4c6 |
| Channel F System II | `channelf` | "Fairchild CHANNEL F Sytem II" | denisstephane | 065f8fdd4a7a434baaa7e6026936e9d3 |
| Amstrad CPC 6128 | `amstradcpc` | "AMSTRAD CPC 6128" | denisstephane | 877bbe563043437b9db029bf867ed0f0 |
| Atari 1040 STE | `atarist` | "Atari 1040 STe" | comPVter | 97ee081591da4cba96cd9b8849b53c73 |
| Sharp X68000 | `x68000` | "Sharp X68000" | hendanagugar | 6f3785f6d89b4907a1830d4ec921cbcd |
| NEC PC-9801UX | `pc98` | "PC-9801UX" | darekagomi | 2befdff3817c4b1f86373149f3328e2f |
| Game & Watch Octopus (OC-22) | `gw` | "Nintendo Game & Watch Octopus Oc-22" | Natali_Voitova | db5974c776744a16b9e0fe4dca5abaf0 |

Notes:
- **`hooks/pca.py`** squares up models that were saved at an angle, using the principal axes of their vertices.
  - The Game & Watch and the Atari STE use it.
  - `PCAFACE` and `PCAUP` hint which way the face and the top edge point.
- **`install.py`'s `LIFT`** raises the black level of sources whose black plastic baked as pure black: the Vectrex, Channel F and ZX Spectrum.
- **`export.py`'s `JOIN=1`** joins a scan that arrives in many chunks into one mesh before decimating, so the chunks are not decimated separately. The Atari STE (a 3.2M-vertex scan) needs it.

### Built from scratch: 3DO, Atari 5200, Odyssey², PC-FX, Supervision, Pokémon mini, ZX Spectrum

These are `proc/3do.py`, `proc/atari5200.py`, `proc/odyssey2.py`, `proc/pcfx.py`, `proc/supervision.py` and `proc/pokemini.py`.
- They are modelled from Evan-Amos's public-domain photos on Wikimedia Commons:
  - 3DO-FZ1-Console-Set
  - Atari-5200-4-Port-Console-FL
  - Magnavox-Odyssey-2-Console-Set
  - PC-FX-Console-Set
  - Watara-Supervision-Tilted
- The Pokémon mini is modelled from the Commons photo PokemonMini.JPG.
- The ZX Spectrum 48K (`proc/zxspectrum.py`) is built from its published size (233 x 144 x 30 mm) and keyboard layout. The downloadable scan's rubber keys fell apart when decimated.
- Build them with `mesh/blends.sh proc2` and `mesh/blends.sh zxspectrum`.
