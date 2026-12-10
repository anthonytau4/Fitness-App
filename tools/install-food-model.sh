#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
dest=app/src/main/assets/food
mkdir -p "$dest"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
curl -fLsS --retry 2 'https://www.kaggle.com/api/v1/models/google/aiy/tfLite/vision-classifier-food-v1/1/download' -o "$tmp/model.tgz"
tar -xOzf "$tmp/model.tgz" 1.tflite > "$tmp/food.tflite"
echo "03dd6d9129501f97be00775d9e17b5d9ad13be730149352adb8f4ca953b7a650  $tmp/food.tflite" | sha256sum -c -
unzip -p "$tmp/food.tflite" probability-labels-en.txt > "$dest/labels.txt"
mv "$tmp/food.tflite" "$dest/food.tflite"
