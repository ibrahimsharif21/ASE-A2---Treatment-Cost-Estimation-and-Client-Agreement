#!/bin/sh
# Compiles the application and the JUnit 4 tests and runs every test without Maven
# (needs JDK 11+). JUnit and Hamcrest are included in lib/.
set -e
cd "$(dirname "$0")"
CP_LIBS="lib/junit-4.13.2.jar:lib/hamcrest-core-1.3.jar"
rm -rf build && mkdir -p build/classes build/test-classes
javac --release 11 -encoding UTF-8 -d build/classes $(find src/main/java -name '*.java')
javac --release 11 -encoding UTF-8 -d build/test-classes -cp "build/classes:$CP_LIBS" $(find src/test/java -name '*.java')
TESTS=$(cd src/test/java && find . -name '*Test.java' | sed 's|^\./||; s|\.java$||; s|/|.|g' | sort)
java -cp "build/classes:build/test-classes:$CP_LIBS" org.junit.runner.JUnitCore $TESTS
