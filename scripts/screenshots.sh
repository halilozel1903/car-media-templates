#!/usr/bin/env bash
# Captures README screenshots of the sample's phone preview on a running emulator.
# An Android Auto head unit can't run on CI, so these are not captures of a car, and the app says so on screen.
set -euo pipefail
source "$(dirname "$0")/screenshot-lib.sh"

install_sample
set_night_mode dark
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 1
sleep 3
for scene in home library podcasts; do
  fresh_launch --es scene "$scene"
  wait_for_scene "$scene" 60
  capture "preview-$scene" "Phone preview of the catalog"
done
