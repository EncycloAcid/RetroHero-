# usage: fitrun.sh model photo mask cam crops...
m=$1; p=$2; k=$3; c=$4; shift 4
read W H < <(python3 -c "from PIL import Image; im=Image.open('$p'); print(*im.size)")
S=${S:-24} RX=$W RY=$H FIT=$k CAM=$c OUT=fit_$m.png ../bl/bin/python $m.py 2>&1 | grep -E "FIT|Error|Traceback" -A3
python3 align.py $p fit_$m.png $k cmp/$m "$@"
