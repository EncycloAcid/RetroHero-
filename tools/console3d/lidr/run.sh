#!/bin/bash
# Disc-lid layers: open (fit + camsave), body (lid hidden), 7 lid frames (-75..0, lid only), all one camera.
cd "$(dirname "$0")/.."
B=../bl/bin/python
S=${S:-24}
L() {  # id, then model env
  id=$1; shift
  env "$@" LIDDEG=-75 LIDNAMES=lidr/${id}_names.txt S=$S RX=1440 RY=1200 FIT=lidr/z_1440x1200.npy CAMSAVE=lidr/${id}_cam.json OUT=lidr/${id}_open.png timeout 1500 $B sfmodel.py > lidr/${id}_open.log 2>&1
  env "$@" LIDDEG=-75 S=$S RX=1440 RY=1200 CAMLOAD=lidr/${id}_cam.json HIDEPOST="$(paste -sd, lidr/${id}_names.txt)" OUT=lidr/${id}_body.png timeout 1500 $B sfmodel.py > lidr/${id}_body.log 2>&1
  for i in 0 1 2 3 4 5 6; do
    d=$(python3 -c "print(-75 + 12.5 * $i)")
    env "$@" LIDDEG=$d S=$S RX=1440 RY=1200 CAMLOAD=lidr/${id}_cam.json ONLY=@lidr/${id}_names.txt OUT=lidr/${id}_lid$i.png timeout 1500 $B sfmodel.py > lidr/${id}_lid$i.log 2>&1
  done
  echo "$id done $(ls lidr/${id}_*.png | wc -l)"
}
case "$1" in
saturn) L saturn GLTF=../sf/models/saturn_1/scene.gltf UNIT=1 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 PYHOOK=hooks/lid.py PREHOOK=hooks/fix_ior.py LIDSPLIT=defaultMaterial,defaultMaterial.001 LIDRECT=-7.0:6.95:-7.15:5.55:2.5:5.7 LIDHINGE=5.6:6.1 LIDBAY=0:-0.8:5.0:6.0:-6.9:6.8:-7.0:5.4:0.29 CAM=22,40,106 ;;
dc) L dc GLTF=../sf/models/dc_2/scene.gltf UNIT=10 LENS=50 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.15 LIGHTMUL="fill:0.35,key:1.7,top:1.2" PYHOOK=hooks/lid.py PREHOOK=hooks/rough.py NONORMAL=Case,Door_and_ports VALMUL="Case:1.15,Door_and_ports:1.15" HIDE="Disc_Disc_0" LIDOBJ="Door_Door and ports_0" LIDHINGE=12.6:11.0 CAM=34,40,172 ;;
segacd) L segacd GLTF=../sf/models/genesis_2/scene.gltf UNIT=0.0448 HIDE="Cap 1,Cap 2" LENS=30 NOFLOOR=1 FRONT=300 SWEEP=1.2 WORLD=0.5 PYHOOK=hooks/lid.py PREHOOK=hooks/segacd.py SCDWELL=1 FONTS_DIR=../fonts LIDGRAB=6.4:21.7:-7.3:9.2:5.0 LIDHINGE=9.1:5.2 LIDBAY=14.05:0.95:4.0:6.3:6.85:21.25:-6.85:8.75:1.0 CAM=10,34,90 TARGET=0,0,2 ;;
esac
