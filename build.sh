#!/bin/sh
cd "$(dirname "$0")" || exit 1
rm -rf .build
mkdir .build
trap 'rm -rf .build' EXIT
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -d .build src/*.java || exit 1
jar cfe CAPETERYA.jar Main -C .build . || exit 1
echo "Build OK. Run with ./run.sh"
