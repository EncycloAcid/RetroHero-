. work/gc_env.sh
run() { env $B HIDE="$HID" RECOLOR="$REC" SPLITBOX="$SPL" CUTBOX="$CUT" ADDCYL="$CYL" ADDBOX="$BOX" LIDEXTRA=addbox2 "$@" ../bl/bin/python sfmodel.py 2>&1 | grep -E "rror|Trace"; }
run S=64 CAM=0,40,80 FIT=work/m_1200x1500.npy CAMSAVE=work/gc_cam.json ROTOBJ="$(rot -100)" LIDDEG=-100 OUT=gc_full.png
run S=64 CAMLOAD=work/gc_cam.json HIDEPOST=gc_lid,gc_lid2,Gamecube_Purple_6,addbox2 OUT=gc_body.png
run S=48 CAMLOAD=work/gc_cam.json OUT=gc_closed.png
for A in -100 -83 -67 -50 -33 -17 0; do
  run S=48 CAMLOAD=work/gc_cam.json ROTOBJ="$(rot $A)" LIDDEG=$A ONLY="gc_lid gc_lid2 Gamecube_Purple_6 addbox2" OUT=gc_lid_$A.png
done
echo ALLDONE
