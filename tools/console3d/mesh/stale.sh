#!/bin/bash
# Re-export every console whose mesh predates the current exporter, in two lanes.
cd "$(dirname "$0")/.."
ALL="32x 3ds atari2600 atari7800 coleco dc gb gba gbc gc genesis gg jaguar lynx n64 nds neogeo nes ngp pce ps2 psp psx saturn segacd sms snes switch vb wii wiiu ws"
S=(); for id in $ALL; do [ mesh/out/$id.bin -nt mesh/export.py ] || S+=($id); done
echo "stale: ${S[*]}"
A=(); B=(); for i in "${!S[@]}"; do if (( i % 2 )); then B+=(${S[$i]}); else A+=(${S[$i]}); fi; done
./mesh/exportall.sh "${A[@]}" > mesh/out/stA.log 2>&1 &
./mesh/exportall.sh "${B[@]}" > mesh/out/stB.log 2>&1 &
wait; echo STALE DONE
