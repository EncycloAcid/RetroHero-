# pack.py render.png name : crop to alpha, scale to 720 wide, save as the app drawable (keeps the old one in wm/old)
import sys, os, shutil
from PIL import Image
r = Image.open(sys.argv[1]).convert('RGBA'); n = sys.argv[2]
D = '/home/user/RetroHero-/app/src/main/res/drawable-nodpi/'; O = '/tmp/claude-0/-home-user-RetroHero-/58b869d1-3c79-56a7-890c-e9bc9d99f058/scratchpad/wm/old/'
if os.path.exists(D + n + '.webp') and not os.path.exists(O + n + '.webp'): shutil.copy(D + n + '.webp', O + n + '.webp')
r = r.crop(r.getbbox()); H = round(720 * r.height / r.width)
r.resize((720, H), Image.LANCZOS).save(D + n + '.webp', quality=90, method=6); print(n, '720x%d' % H)
