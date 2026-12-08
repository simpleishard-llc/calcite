@echo off
rem bin\pgwire-calcite.cmd of the Windows bundle of the generic server.
setlocal
for %%i in ("%~dp0..") do set "HERE=%%~fi"
rem The classpath is the jars directory itself; what the server writes goes to the state directory.
set "PGWIRE_CALCITE_CLASSPATH_DIR=%HERE%\jars"
if not defined PGWIRE_CALCITE_STATE_DIR set "PGWIRE_CALCITE_STATE_DIR=%LOCALAPPDATA%\pgwire-calcite"
rem The Calcite JVM starts from the runtime this bundle carries.
set "PGWIRE_CALCITE_JAVA_HOME=%HERE%\jre"
rem cpython\Scripts\python.exe reads pyvenv.cfg's `home` line at every start; relocate_venv.py
rem points it at this install's interpreter, and is safe to run from launches started together.
set "PYHOME="
for /d %%d in ("%HERE%\python\cpython-*") do set "PYHOME=%%~fd"
if not defined PYHOME echo pgwire: the install has no bundled interpreter under its python directory 1>&2
if not defined PYHOME exit /b 1
"%PYHOME%\python.exe" -I -B "%HERE%\bin\relocate_venv.py" "%HERE%\cpython\pyvenv.cfg" "%PYHOME%"
if errorlevel 1 exit /b 1
"%HERE%\jre\bin\java.exe" "-Dpgwire.python=%HERE%\cpython\Scripts\python.exe" -jar "%HERE%\pgwire-launcher.jar" %*
