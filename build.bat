@echo off
rem Compile, run SelfTest, then package dist\GroupExpenseSplitting.jar (needs JDK 17+)
setlocal
cd /d "%~dp0"
if exist out rmdir /s /q out
if exist dist rmdir /s /q dist
mkdir out dist
dir /s /b src\*.java > out\app-sources.txt
javac -encoding UTF-8 --release 17 -d out\app @out\app-sources.txt || exit /b 1
javac -encoding UTF-8 --release 17 -cp out\app -d out\test test\SelfTest.java || exit /b 1
java -cp out\app;out\test SelfTest || exit /b 1
jar --create --file dist\GroupExpenseSplitting.jar --main-class Main -C out\app . || exit /b 1
echo Built dist\GroupExpenseSplitting.jar
