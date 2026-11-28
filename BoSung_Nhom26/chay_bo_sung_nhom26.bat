@echo off
setlocal
chcp 65001 >nul
REM =====================================================================
REM  Nhom 26 - phan bo sung: sua loi, test moi, JaCoCo, PIT.
REM  Tu tim JDK 17. Chi lam viec tren ban sao trong thu muc run.
REM    chay_bo_sung_nhom26.bat        chay tren ma DA SUA
REM    chay_bo_sung_nhom26.bat goc    chay tren ma GOC (se co ca FAIL)
REM    chay_bo_sung_nhom26.bat pit    them kiem thu dot bien PIT
REM =====================================================================
set "ROOT=%~dp0"
set "RUN=%ROOT%run"
set "OUT=%ROOT%ket_qua"
set "P=%RUN%\spring-petclinic"
set "COMMIT=500158f732419217507c7656904b8e6aa1bcc0d6"
set "OWNER=src\test\java\org\springframework\samples\petclinic\owner"
set "VET=src\test\java\org\springframework\samples\petclinic\vet"

REM --- Tim JDK 17: JAVA_HOME truoc, sau do cac thu muc cai dat thuong gap
set "JDK="
if defined JAVA_HOME call :kiemtra "%JAVA_HOME%"
for %%B in ("%ProgramFiles%\Eclipse Adoptium" "%LOCALAPPDATA%\Programs\Eclipse Adoptium" "%ProgramFiles%\Java" "%ProgramFiles%\Microsoft" "%ProgramFiles%\Amazon Corretto" "%ProgramFiles%\Zulu" "%USERPROFILE%\.jdks") do (
  for /d %%D in ("%%~B\*17*") do call :kiemtra "%%~D"
)
if not defined JDK (
  echo [LOI] Khong tim thay JDK 17. Hay cai JDK 17 hoac dat bien JAVA_HOME.
  exit /b 1
)
set "JAVA_HOME=%JDK%"
set "PATH=%JDK%\bin;%PATH%"
echo Dung JDK 17: %JDK%

if not exist "C:\Users\Public\jtmp" mkdir "C:\Users\Public\jtmp"
set "JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\Users\Public\jtmp -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8"

echo [1/4] Lay ma nguon spring-petclinic dung commit %COMMIT% ...
if not exist "%P%\gradlew.bat" (
  git clone https://github.com/spring-projects/spring-petclinic.git "%P%"
  git -C "%P%" checkout %COMMIT%
)
if not exist "%P%\gradlew.bat" (
  echo [LOI] Khong lay duoc ma nguon. Kiem tra Git va ket noi mang.
  exit /b 1
)
cd /d "%P%"

echo [2/4] Chuan bi ma nguon va chep test ...
set "DASUA="
git apply --reverse --check --ignore-whitespace "%ROOT%sua_loi.patch" >nul 2>&1 && set "DASUA=1"
if /i "%~1"=="goc" (
  if defined DASUA git apply --reverse --ignore-whitespace "%ROOT%sua_loi.patch"
  echo     Che do MA GOC: khong ap ban sua.
) else (
  if not defined DASUA git apply --ignore-whitespace "%ROOT%sua_loi.patch" || goto :loi_patch
  echo     Da ap ban sua loi.
)
copy /Y "%ROOT%test\owner\*.java" "%OWNER%\" >nul
copy /Y "%ROOT%test\vet\*.java" "%VET%\" >nul
if not exist "src\test\resources" mkdir "src\test\resources"
copy /Y "%ROOT%test\junit-platform.properties" "src\test\resources\" >nul
copy /Y "%ROOT%build.gradle" "build.gradle" >nul

set "PIT="
if /i "%~1"=="pit" set "PIT=pitest"
if exist "%OUT%" rmdir /S /Q "%OUT%"
mkdir "%OUT%"

echo [3/4] Chay kiem thu (vai phut). Hay dung bootRun va dong VS Code truoc khi chay ...
call "%P%\gradlew.bat" clean test jacocoTestReport %PIT% --no-daemon --console=plain > "%OUT%\gradle_test.log" 2>&1
set "MA=%ERRORLEVEL%"
echo EXIT_CODE=%MA% >> "%OUT%\gradle_test.log"

echo [4/4] Chep ket qua vao thu muc ket_qua ...
xcopy /Y /I /Q "build\test-results\test\*.xml" "%OUT%\xml\" >nul
if exist "build\reports\jacoco\test\jacocoTestReport.csv" copy /Y "build\reports\jacoco\test\jacocoTestReport.csv" "%OUT%\" >nul
if exist "build\reports\jacoco\test\html" xcopy /E /Y /I /Q "build\reports\jacoco\test\html" "%OUT%\html_jacoco\" >nul
if exist "build\reports\tests\test" xcopy /E /Y /I /Q "build\reports\tests\test" "%OUT%\html_tests\" >nul
if exist "build\reports\pitest" xcopy /E /Y /I /Q "build\reports\pitest" "%OUT%\pitest\" >nul
findstr /C:"tests completed" /C:"BUILD " "%OUT%\gradle_test.log"
echo XONG - xem ket_qua\html_tests\index.html va ket_qua\html_jacoco\index.html
exit /b %MA%

:loi_patch
echo [LOI] Khong ap duoc sua_loi.patch. Xoa thu muc run roi chay lai.
exit /b 1

:kiemtra
if defined JDK exit /b 0
if not exist "%~1\bin\javac.exe" exit /b 0
findstr /R "^JAVA_VERSION=.17[^0-9]" "%~1\release" >nul 2>&1 && set "JDK=%~1"
exit /b 0
