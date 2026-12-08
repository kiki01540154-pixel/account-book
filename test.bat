@echo off
chcp 65001 > nul
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java test\*.java > sources.txt
javac -encoding UTF-8 -d out @sources.txt
if errorlevel 1 goto end
java -cp out ledger.AccountBookTest
:end
del sources.txt
pause
