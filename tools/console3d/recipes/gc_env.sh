HID="Controller,Start_,Z_purple,R_Purple,ABXYC,X_0,B_0,C_0,A_0,Y_0,O+_,Styrspak,Plusknapp,L_Purple,Gamecube_Purple_1"
B="GLTF=../sf/models/gc_15/scene.gltf UNIT=6 LENS=30 NOFLOOR=1 TARGET=0,0,3.8 FRONT=500 SWEEP=1.2 WORLD=0.5 PYHOOK=hooks/gc_lid.py RX=1200 RY=1500"
REC="Lila_plast_Gamecube:#4A2292:0.55"
SPL="Gamecube_Purple_0:-0.60:0.61:-0.56:0.80:1.20:1.31:gc_lid:cut,Gamecube_Purple_0:-0.50:0.51:-0.69:-0.56:1.20:1.31:gc_lid2:cut"
CUT="Inside_Purple_0:-1:1:-1:1:1.2:1.3"
CYL="0.005:-0.105:1.04:1.075:0.47:#141416:0.6,0.005:-0.105:1.075:1.09:0.13:#2E2E32:0.5,0.005:-0.105:1.075:1.125:0.06:#A0A0A8:0.25"
BOX="-0.59:0.60:-0.64:0.78:1.02:1.045:#26262A,0.28:0.40:-0.20:-0.05:1.075:1.09:#101012,-0.615:0.625:-0.715:0.79:1.195:1.212:#3A2C80"
rot() { echo "gc_lid:0:0.80:1.29:x:$1,gc_lid2:0:0.80:1.29:x:$1,Gamecube_Purple_6:0:0.80:1.29:x:$1"; }
