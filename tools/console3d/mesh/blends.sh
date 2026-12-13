#!/bin/bash
# Saves a closed-lid .blend per console for mesh/export.py (lid object names in mesh/bl/<id>_lid.txt)
cd "$(dirname "$0")/.."
PY=../bl/bin/python
S() { id=$1; shift; env "$@" S=1 OUT=mesh/bl/${id}_x.png RIGSAVE=mesh/bl/${id}.blend timeout 1200 $PY "${SCRIPT:-sfmodel.py}" > mesh/bl/${id}.log 2>&1; echo "$id $(grep -c Error mesh/bl/${id}.log) $(ls mesh/bl/${id}.blend 2>/dev/null)"; }
case "$1" in
saturn) S saturn GLTF=../sf/models/saturn_1/scene.gltf UNIT=1 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 PYHOOK=hooks/lid.py PREHOOK=hooks/fix_ior.py LIDSPLIT=defaultMaterial,defaultMaterial.001 LIDRECT=-7.0:6.95:-7.15:5.55:2.5:5.7 LIDHINGE=5.6:6.1 LIDBAY=0:-0.8:5.0:6.0:-6.9:6.8:-7.0:5.4:0.29 LIDDEG=0 LIDNAMES=mesh/bl/saturn_lid.txt CAM=22,40,106 ;;
dc) S dc GLTF=../sf/models/dc_2/scene.gltf UNIT=10 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.15 PYHOOK=hooks/lid.py PREHOOK=hooks/rough.py NONORMAL=Case,Door_and_ports VALMUL="Case:1.15,Door_and_ports:1.15" HIDE="Disc_Disc_0" LIDOBJ="Door_Door and ports_0" LIDHINGE=12.6:11.0 LIDDEG=0 LIDNAMES=mesh/bl/dc_lid.txt CAM=34,40,172 ;;
segacd) S segacd GLTF=../sf/models/genesis_2/scene.gltf UNIT=0.0448 HIDE="Cap 1,Cap 2" LENS=30 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 PYHOOK=hooks/lid.py PREHOOK=hooks/segacd.py SCDWELL=1 FONTS_DIR=../fonts LIDGRAB=6.4:21.7:-7.3:9.2:5.0 LIDHINGE=9.1:5.2 LIDBAY=14.05:0.95:4.0:6.3:6.85:21.25:-6.85:8.75:1.0 LIDDEG=0 LIDNAMES=mesh/bl/segacd_lid.txt CAM=10,34,90 TARGET=0,0,2 ;;
psx) S psx GLTF=../sf/models/ps1_2/scene.gltf UNIT=1.62 LENS=30 NOFLOOR=1 TARGET=0,0,4 RX=1440 RY=1080 CAM=0,38,80 HIDE="$(cat work/ps1_hide.txt)" ;;
gc) . work/gc_env.sh; S gc $B HIDE="$HID" RECOLOR="$REC" SPLITBOX="$SPL" CUTBOX="$CUT" ADDCYL="$CYL" ADDBOX="$BOX" LIDEXTRA=addbox2 CAM=0,40,80 ;;
ps2) SCRIPT=ps2.py S ps2 SWEEP=2.5 ;;
proc) for p in atari7800 coleco gg jaguar neogeo ngp pce vb ws; do SCRIPT=proc/$p.py S $p; done ;;
wii) S wii GLTF=../sf/models/wii_61/scene.gltf UNIT=17.9 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 CAM=-35,25,120 ;;
wiiu) S wiiu GLTF=../sf/models/wii_63/scene.gltf UNIT=21.6 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 CAM=-35,25,120 ;;
psvita) S psvita GLTF=../sf/models/vita_m/scene.gltf UNIT=9.1 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 CAM=-30,40,90 ;;
sg1000) S sg1000 GLTF=../sf/models/sg1k/scene.gltf UNIT=100 HIDEOUT=-0.08:0.08:-0.02:0.07:-1:1 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 CAM=-30,35,90 ;;
intellivision) S intellivision GLTF=../sf/models/intv/scene.gltf UNIT=9 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 CAM=-30,35,140 ;;
vectrex) S vectrex GLTF=../sf/models/vec_s/scene.gltf UNIT=278 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 CAM=-30,25,160 ;;
msx) S msx GLTF=../sf/models/msx_a/scene.gltf UNIT=2.07 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 CAM=-30,35,130 ;;
c64) S c64 GLTF=../sf/models/c64_i/scene.gltf UNIT=8.4 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 CAM=-30,35,130 ;;
amiga) S amiga GLTF=../sf/models/a500/scene.gltf UNIT=10 HIDEOUT=-2.5:2.5:-1.6:1.6:-1:1 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 CAM=-30,35,140 ;;
channelf) S channelf GLTF=../sf/models/chf/scene.gltf UNIT=5 ROTZ=-90 HIDEOUT=-3.3:4:-4:4:-2:2 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 CAM=-30,35,140 ;;
amstradcpc) S amstradcpc GLTF=../sf/models/cpc/scene.gltf UNIT=6.7 HIDEOUT=-4:4:-1.6:1.5:-2:3 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 CAM=-30,35,140 ;;
cdi) S cdi GLTF=../sf/models/cdi/scene.gltf UNIT=100 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 CAM=-30,35,120 ;;
pc98) S pc98 GLTF=../sf/models/pc98/scene.gltf UNIT=0.4 HIDEOUT=-60:60:-15:85:-5:32 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 CAM=-30,35,140 ;;
x68000) S x68000 GLTF=../sf/models/x68/scene.gltf UNIT=87 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 CAM=-30,25,160 ;;
gw) S gw GLTF=../sf/models/gw_o/scene.gltf UNIT=4.2 HIDE=prop_ PYHOOK=hooks/pca.py PCABODY=framework_lambert3_0 PCAFACE=0,1,0.5 PCAUP=0,-0.5,1 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 CAM=-30,40,90 ;;
zxspectrum) S zxspectrum GLTF=../sf/models/zx48/scene.gltf UNIT=2.54 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 CAM=-30,35,110 ;;
atarist) S atarist GLTF=../sf/models/ste/scene.gltf UNIT=0.092 PYHOOK=hooks/pca.py PCABODY=* PCAFACE=0,0,1 PCAUP=0,1,0 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 CAM=-30,35,140 ;;
proc2) for p in 3do atari5200 odyssey2 pcfx supervision pokemini; do SCRIPT=proc/$p.py S $p; done ;;
esac
