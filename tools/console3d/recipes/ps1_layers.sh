B="GLTF=../sf/models/ps1_2/scene.gltf UNIT=1.62 LENS=30 NOFLOOR=1 TARGET=0,0,4 RX=1440 RY=1080"
HID="$(cat work/ps1_hide.txt)"
LIDH=$(for n in $(cat work/ps1_lid.txt); do printf '=%s,' $n; done)
env $B S=64 CAM=0,38,80 FIT=work/m_1440x1080.npy CAMSAVE=work/ps1_cam.json HIDE="$HID" ROTOBJ="$(bash work/ps1_rot.sh -78)" OUT=ps1_full.png ../bl/bin/python sfmodel.py 2>&1 | grep "ROOT\|rror"
env $B S=64 CAMLOAD=work/ps1_cam.json HIDE="$HID,${LIDH%,}" OUT=ps1_body.png ../bl/bin/python sfmodel.py 2>&1 | grep "rror"
for A in -78 -65 -52 -39 -26 -13 0; do
  env $B S=48 CAMLOAD=work/ps1_cam.json HIDE="$HID" ROTOBJ="$(bash work/ps1_rot.sh $A)" ONLY=@work/ps1_lid.txt OUT=ps1_lid_$A.png ../bl/bin/python sfmodel.py 2>&1 | grep "rror"
done
echo ALLDONE
