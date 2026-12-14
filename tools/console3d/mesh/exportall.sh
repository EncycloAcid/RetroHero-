#!/bin/bash
# mesh/exportall.sh id... : export each console to mesh/out/<id>.{bin,_tex.npy}
cd "$(dirname "$0")/.."
PY=../bl/bin/python
X() { id=$1; src=$2; shift 2; env TRIS=${TRIS:-18000} TEX=${TEX:-1024} "$@" timeout 1500 $PY mesh/export.py $src mesh/out/$id > mesh/out/$id.log 2>&1; echo "$id $(grep -E 'WROTE|Error' mesh/out/$id.log | tail -1)"; }
for id in "$@"; do case $id in
saturn) X saturn mesh/bl/saturn.blend PARTFILE=1=@mesh/bl/saturn_lid.txt JOINTS="1:x:5.6:6.1:-75" ;;
dc) X dc mesh/bl/dc.blend PARTFILE=1=@mesh/bl/dc_lid.txt JOINTS="1:x:12.6:11.0:-75" ;;
segacd) X segacd mesh/bl/segacd.blend PARTFILE=1=@mesh/bl/segacd_lid.txt JOINTS="1:x:9.1:5.2:-75" ;;
psx) X psx mesh/bl/psx.blend PARTFILE=1=@mesh/bl/psx_lid.txt JOINTS="1:x:4.75:5.0:-78" ;;
atarist) X atarist mesh/bl/atarist.blend TRIS=14000 JOIN=1 ;;
zxspectrum) X zxspectrum mesh/bl/zxspectrum.blend TRIS=14000 ;;
gc) TRIS=16000 X gc mesh/bl/gc.blend NODEC=Gamecube_Purple_0 BUDGET=sqrt PLANAR=1 PARTFILE=1=@mesh/bl/gc_lid.txt JOINTS="1:x:0.80:1.29:-100" ;;
wiiu) X wiiu mesh/bl/wiiu.blend TRIS=${TRIS:-14000} ENGROTY=-90 ;;
wii|ps2|atari7800|coleco|gg|jaguar|neogeo|ngp|pce|vb|ws|sg1000|intellivision|vectrex|msx|c64|amiga|cdi|channelf|amstradcpc|x68000|pc98|supergrafx|3do|atari5200|odyssey2|pcfx) X $id mesh/bl/$id.blend TRIS=${TRIS:-14000} ;;
psvita|gw|supervision|pokemini) X $id mesh/bl/$id.blend TRIS=${TRIS:-15000} ;;
gb|gbc|gba|nds|3ds|psp|lynx) X $id rig/$id.blend TRIS=${TRIS:-15000} ;;
*) X $id rig/$id.blend ;;
esac; done
