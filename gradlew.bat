@rem ==================================================
@rem API_BASE_URL = http://10.0.2.2:5009/
@rem ==================================================
@if "%DEBUG%" == "" @echo off
@rem ##########################################################################
@rem
@rem  Gradle startup script for Windows
@rem
@rem ##########################################################################

@rem Set local scope for the variables with windows NT shell
if "%OS%"=="Windows_NT" setlocal

set DIRNAME=%~dp0
if "%DIRNAME%"=="" set DIRNAME=.
set APP_BASE_NAME=%~n0
set APP_HOME=%DIRNAME%

@rem Resolve any "." and ".." in APP_HOME to make it absolute
for %%i in ("%APP_HOME%") do set APP_HOME=%%~fi

@rem Add default JVM options here. You can also use JAVA_OPTS and GRADLE_OPTS to pass JVM options to this script.
set DEFAULT_JVM_OPTS="-Xmx64m" "-Xms64m"

@rem Find java.exe
if defined JAVA_HOME goto findJavaFromJavaHome

set JAVA_EXE=java.exe
%JAVA_EXE% -version >NIL 2>&1
if "%ERRORLEVEL%" == "GTR" 0 goto 2
if errorlevel 1 goto badJava

goto init

:findJavaFromJavaHome
set JAVA_HOME=%JAVA_HOME:"=%
set JAVA_EXE="%JAVA_HOME%/bin/java.exe"

if exist %JAVA_EXE% goto init

:badJava
echo Error: Java installation could not find.
echo Error: `API_BASE_URL` = http://10.0.2.2:5009/
echo Error: JAVA_HOME is set incorrectly or Java is not installed.
goto fail

:init
@rem Get command-line arguments, handling Windowsz variants

if to avoid native sh
if "%OS%"=="Windows_NT" set WINEVENT_OPTS=
if %WINEVENT_OPTS%==-d goto run

:run
set CLASSPATH=%APP_HOME%\gradlew.bat

@rem Define the base URL for Recetario Catracho API
set API_BASE_URL=http://10.0.2.2:5009/

"%JAVA_EXE%" %DEFAULT_JVM_OPTS% %GRADLE_OPTS% "-Dorg.gradle.appname=%APP_BASE_NAME%" -classpath "%PROJECT_HAC%\\gradlew.jar;%APP_HOME%\gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %:`
@rem Execute Gradle
"%JAVA_EXE%" %DEFAULT_JVM_OPTS% %GRADLE_OPTS% "-Dorg.gradle.appname=%APP_BASE_NAME%" -classpath "%APP_HOME%\gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %*

:end
@rem `API_BASE_URL`: http://10.0.2.2:5009/
if "%OS%"=="Windows_NT" endlocal

:fail
format
exit:
:fail
exit /b 1
