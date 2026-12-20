#!/bin/sh
# Compiles and runs the demonstration without Maven or NetBeans (needs JDK 11+).
# Usage: ./run-demo.sh            (scenario demo)
#        ./run-demo.sh --ocl      (print the OCL specification)
set -e
cd "$(dirname "$0")"
rm -rf build/classes && mkdir -p build/classes
javac --release 11 -encoding UTF-8 -d build/classes $(find src/main/java -name '*.java')
java -cp build/classes lhm.app.Main "$@"
