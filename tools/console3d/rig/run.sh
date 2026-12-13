#!/bin/bash
# rig extraction: same env as the final renders, RIGSAVE stops before rendering
cd "$(dirname "$0")/.."
B=../bl/bin/python
R() { id=$1; shift; env "$@" S=1 OUT=rig/${id}_x.png RIGSAVE=rig/${id}.blend timeout 900 $B sfmodel.py > rig/${id}.log 2>&1; echo "$id $(grep -c Error rig/${id}.log) $(ls rig/${id}.blend 2>/dev/null)"; }
R genesis GLTF=../sf/models/genesis_2/scene.gltf UNIT=0.0448 LENS=30 NOFLOOR=1 HIDE="Cap 1,Cap 2" TARGET=0,0,2 RX=1440 RY=1100 CAM=0,42,70 FIT=work/m_1440x1100.npy
R nes GLTF=../sf/models/nes_15/scene.gltf UNIT=100 LENS=30 NOFLOOR=1 RECOLOR="NesPlasticLight:#C9C6BE:0.5,NesPlasticDark:#3C3C3E:0.45" HIDE="Object_38,Object_40,Object_42,Object_44,Object_46,Object_48,Object_50,Object_52,Object_55,Object_57" ROTOBJ="Object_21:0:-0.0985:0.0432:x:80:y:lt:-0.0975,Object_23:0:-0.0985:0.0432:x:80" TARGET=0,0,4 RX=1440 RY=950 CAM=-6,30,80 FIT=work/m_1440x950.npy
R snes GLTF=../sf/models/snes_2/scene.gltf UNIT=0.05 LENS=30 NOFLOOR=1 TARGET=0,0,1.5 RX=1440 RY=920 CAM=0,38,70 FIT=work/m_1440x920.npy
Y=-9.48
R n64 GLTF=../sf/models/n64_ele/scene.gltf UNIT=0.4 LENS=30 NOFLOOR=1 TARGET=0,0,1.3 RX=1440 RY=900 CAM=0,35,70 FRONT=500 SWEEP=1.0 WORLD=0.5 RECOLOR="initialShadingGroup:#2E2E31:0.5" DECAL="decals/n64_window_clean.png|-1.85,$Y,3.55;1.85,$Y,3.55;1.85,$Y,1.0;-1.85,$Y,1.0|0.15|-0.02#decals/n64_led.png|-0.26,$Y,0.75;0.26,$Y,0.75;0.26,$Y,0.5;-0.26,$Y,0.5|0.2|-0.02" FIT=work/m_1440x900.npy
R switch GLTF=../sf/models/sw_laser/scene.gltf UNIT=0.06 LENS=30 NOFLOOR=1 TARGET=0,0,3 RX=1440 RY=800 CAM=0,24,70 FRONT=500 SWEEP=1.5 WORLD=0.5 PYHOOK=hooks/switch_neon.py ADDBOX="82.5:105.5:10.3:11.8:61.0:70.5:#1A1A1C,83.5:104.5:3.2:10.2:60.95:61.2:#060606" FIT=work/m_1440x900.npy
R gb GLTF=../sf/models/gb_lok/scene.gltf UNIT=100 LENS=50 NOFLOOR=1 HIDE=cartridge,chip FRONT=300 SWEEP=1.2 WORLD=0.5 RX=1000 RY=1500 FIT=hh/z_1000x1500.npy CAM=22,14,100
R gbc GLTF=../sf/models/gbc_wik2/scene.gltf UNIT=7.5 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 RX=1000 RY=1500 FIT=hh/z_1000x1500.npy CAM=22,14,100 CUTBOX="defaultMaterial.002:-0.6:0.6:-0.06:0.3:0.80:1.0"
R gba GLTF=../sf/models/gba_raf/scene.gltf UNIT=1 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 RX=1500 RY=1000 FIT=hh/z_1500x1000.npy CAM=18,22,100 PYHOOK=hooks/smooth.py SMOOTHDEG=50 RECOLOR="blinn2:#262B27:0.12,lambert10:#262B27:0.12"
R nds GLTF=../sf/models/nds_cia2/scene.gltf UNIT=0.1 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 PYHOOK=hooks/fix_ior.py ROTOBJ="Clamshell:0:19:18:x:-40,Glass:0:19:18:x:-40" RX=1440 RY=1196 FIT=hh/z_nds.npy CAM=22,52,100
H="Touchpen,$(seq 21 37 | sed 's/^/=Object_/' | paste -sd,)"
R 3ds GLTF=../sf/models/3ds_bro/scene.gltf UNIT=1 ROTZ=180 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 PYHOOK=hooks/tint.py HIDE="$H" MOVEOBJ="Object_12:0.69:0.70:0,Object_13:-0.69:-0.70:0" TINT="$(cat hh/3ds_tint.txt)" RX=1440 RY=1304 FIT=hh/z_3ds.npy CAM=20,52,64
R psp GLTF=../sf/models/psp2/scene.gltf UNIT=1 LENS=80 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 PYHOOK=hooks/fix_ior.py HIDE=ground RX=1440 RY=650 FIT=hh/z_psp.npy CAM=4.2,23.3,49.6
R dc GLTF=../sf/models/dc_2/scene.gltf UNIT=10 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.15 LIGHTMUL="fill:0.35,key:1.7,top:1.2" PYHOOK=hooks/rough.py NONORMAL=Case,Door_and_ports VALMUL="Case:1.15,Door_and_ports:1.15" HIDE="Disc_Disc_0" RX=1440 RY=1048 FIT=hh/z_dc.npy CAM=34,40,172
R saturn GLTF=../sf/models/saturn_1/scene.gltf UNIT=1 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 PYHOOK=hooks/fix_ior.py RX=1440 RY=952 FIT=hh/z_saturn.npy CAM=22,40,106
R segacd GLTF=../sf/models/genesis_2/scene.gltf UNIT=0.0448 HIDE="Cap 1,Cap 2" LENS=30 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 PYHOOK=hooks/segacd.py FONTS_DIR=../fonts RX=1440 RY=816 FIT=hh/z_segacd.npy CAM=10,34,90 TARGET=0,0,2
R atari2600 GLTF=../sf/models/a26_vm/scene.gltf UNIT=100 HIDE=controller,cable LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 PYHOOK=hooks/fix_ior.py RX=1440 RY=880 FIT=hh/z_atari2600.npy CAM=31,36.2,142
R sms GLTF=../sf/models/sms_igo/scene.gltf UNIT=100 HIDE="cable,card,cartridge,control_pad,floor" LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 PYHOOK=hooks/fix_ior.py RX=1440 RY=702 FIT=hh/z_sms.npy CAM=24,35.5,172
R lynx GLTF=../sf/models/lynx_prix/scene.gltf UNIT=100 PYHOOK=hooks/rotroot.py ROOTRX=-90 DARKGLASS=Screen_geo_AtariLynx_mat_0 LENS=50 RX=1440 RY=894 FIT=hh/z_lynx.npy CAM=14,52,136
R 32x GLTF=../sf/models/genesis_2/scene.gltf UNIT=0.0448 HIDE="Cap 1,Cap 2" PYHOOK=hooks/s32x.py FONTS_DIR=fonts LENS=50 RX=1440 RY=1138 FIT=hh/z_32x.npy CAM=22,36,110
