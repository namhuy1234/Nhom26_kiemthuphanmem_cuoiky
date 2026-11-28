@echo off
setlocal
chcp 65001 >nul
REM =====================================================================
REM  Nhom 26 - R01 Spring PetClinic + K01 Property-Based Testing (jqwik)
REM  Chay P1-P22 + B01-B20 va do do phu JaCoCo tren BAN SAO cua du an,
REM  khong dung vao ma nguon goc. Ket qua duoc chep vao thu muc ket_qua.
REM =====================================================================
set "ROOT=%~dp0"
set "RUN=%ROOT%run"
set "OUT=%ROOT%ket_qua"
set "P=%RUN%\spring-petclinic"
set "COMMIT=500158f732419217507c7656904b8e6aa1bcc0d6"

REM --- JDK 17: dung JAVA_HOME san co, neu chua co thi thu duong dan mac dinh cua Temurin
if not defined JAVA_HOME set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot"
if not exist "%JAVA_HOME%\bin\java.exe" (
  echo [LOI] Khong tim thay JDK 17. Hay cai JDK 17 va dat bien JAVA_HOME roi chay lai.
  exit /b 1
)
set "PATH=%JAVA_HOME%\bin;%PATH%"

REM --- Tranh loi "Unable to establish loopback connection" khi duong dan co dau cach
if not exist "C:\Users\Public\jtmp" mkdir "C:\Users\Public\jtmp"
set "JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\Users\Public\jtmp -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8"

if not exist "%OUT%" mkdir "%OUT%"
echo [1/4] Lay ma nguon spring-petclinic dung commit %COMMIT% ...
if not exist "%P%\gradlew.bat" (
  if exist "%RUN%" rmdir /S /Q "%RUN%"
  mkdir "%RUN%"
  if exist "%ROOT%spring-petclinic.zip" (
    tar -xf "%ROOT%spring-petclinic.zip" -C "%RUN%"
  ) else (
    git clone https://github.com/spring-projects/spring-petclinic.git "%P%"
    git -C "%P%" checkout %COMMIT%
  )
)
if not exist "%P%\gradlew.bat" (
  echo [LOI] Khong lay duoc ma nguon. Dat spring-petclinic.zip canh file nay hoac cai Git.
  exit /b 1
)

echo [2/4] Chep 4 file test, cau hinh jqwik va build.gradle cua nhom ...
copy /Y "%ROOT%test\*.java" "%P%\src\test\java\org\springframework\samples\petclinic\owner\" >nul
if not exist "%P%\src\test\resources" mkdir "%P%\src\test\resources"
copy /Y "%ROOT%test\junit-platform.properties" "%P%\src\test\resources\" >nul
copy /Y "%ROOT%build.gradle" "%P%\build.gradle" >nul

echo [3/4] Chay gradlew test (vai phut). Hay dung bootRun va dong VS Code truoc khi chay ...
cd /d "%P%"
call "%P%\gradlew.bat" test --tests "*PropertyTests" --tests "*BehaviorTests" jacocoTestReport --no-daemon --console=plain > "%OUT%\gradle_test.log" 2>&1
echo EXIT_CODE=%ERRORLEVEL% >> "%OUT%\gradle_test.log"

echo [4/4] Chep ket qua vao thu muc ket_qua ...
xcopy /Y /I "%P%\build\test-results\test\*.xml" "%OUT%\xml\" >nul
if exist "%P%\build\reports\jacoco\test\jacocoTestReport.csv" copy /Y "%P%\build\reports\jacoco\test\jacocoTestReport.csv" "%OUT%\" >nul
if exist "%P%\build\reports\jacoco\test\html" xcopy /E /Y /I "%P%\build\reports\jacoco\test\html" "%OUT%\html_jacoco\" >nul
if exist "%P%\build\reports\tests\test" xcopy /E /Y /I "%P%\build\reports\tests\test" "%OUT%\html_tests\" >nul
echo XONG - mo ket_qua\html_tests\index.html va ket_qua\html_jacoco\index.html de xem ket qua.
endlocal
