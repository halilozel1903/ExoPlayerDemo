#!/usr/bin/env bash
source "$(dirname "$0")/lib.sh"

# Android explains full screen the first time. Not in the pictures.
adb shell settings put secure immersive_mode_confirmations confirmed

launch
sleep 10
tap "Stream"
shot streams "Tears of Steel DASH HD (H264)"
tap "Tears of Steel DASH HD (H264)"
# The first seconds of the movie are black.
sleep 45
shot playing "Subtitles"
tap "Video"
shot quality "Auto (adaptive)"
tap "Cancel"

adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 1
sleep 10
adb exec-out screencap -p > screenshots/landscape.png
