#!/bin/bash
# Makes the iOS copies of the game's .ogg audio in ios/data/audio: a .wav of each sound, an .m4a of the music.
# Run again after changing an .ogg in android/assets/audio. Needs ffmpeg.
set -e
cd "$(dirname "$0")/../.."
mkdir -p ios/data/audio
for f in android/assets/audio/*.ogg; do
	name=$(basename "$f" .ogg)
	if [ "$name" = music ]; then
		ffmpeg -v error -y -i "$f" -map 0:a -map_metadata -1 -c:a aac -b:a 96k ios/data/audio/music.m4a
	else
		ffmpeg -v error -y -i "$f" -map 0:a -map_metadata -1 -fflags +bitexact -c:a pcm_s16le "ios/data/audio/$name.wav"
	fi
done
