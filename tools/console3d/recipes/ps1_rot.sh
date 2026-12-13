# usage: ps1_rot ANGLE -> ROTOBJ spec for all lid parts
A=$1; S=""; for n in $(cat work/ps1_lid.txt); do S="$S,$n:0:4.75:5.0:x:$A"; done; echo ${S#,}
