#!/bin/bash
# pack.sh: the pictures of lake.html as webp for the app. Needs ffmpeg.
cd "$(dirname "$0")"; O=../app/src/main/assets/lake; I="${1:-.}"
# The terrain noise repeats itself in one small patch, as fine stripes: covered here with the slope beside it.
fix="split[a][b];[b]crop=80:56:1286:470,format=rgba,geq=r='r(X,Y)':g='g(X,Y)':b='b(X,Y)':a='255*clip((1-hypot((X-40)/40,(Y-28)/28))*4,0,1)'[p];[a][p]overlay=1238:505:format=gbrp,format=rgb24"
for s in dawn day dusk night cloud snow rain cloudn snown rainn; do
  ffmpeg -v error -y -i "$I/l-$s.png" -filter_complex "$fix" -c:v libwebp -quality 90 -compression_level 6 $O/l-$s.webp &
  ffmpeg -v error -y -i "$I/s-$s.png" -c:v libwebp -quality 95 -compression_level 6 $O/s-$s.webp &
done; wait
ffmpeg -v error -y -i "$I/stars.png" -c:v libwebp -quality 90 $O/stars.webp
for f in mask noise moon; do ffmpeg -v error -y -i "$I/$f.png" -pix_fmt bgra -c:v libwebp -lossless 1 $O/$f.webp; done
