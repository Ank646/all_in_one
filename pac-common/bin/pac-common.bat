::#############################################################
::# Set correct working directory (handle double click from
::# Eclipse and run batch file from Command Prompt)
::#############################################################
IF NOT EXIST "%CD%\pac-common.bat" (
    SET WORKING_DIR=%~dp0..
 ) ELSE (
    SET WORKING_DIR=%CD%\..
 )

::#############################################################
::# Build Classpath
::#############################################################
set CP=
:: The following classpath entries will be effective if the script is started from within Eclipse
set CP=%CP%;%WORKING_DIR%\target\classes
set CP=%CP%;%WORKING_DIR%\lib\*
set CP=%CP%;%WORKING_DIR%\target\lib\compile\*
set CP=%CP%;%WORKING_DIR%\target\lib\runtime\*
:: The following classpath entries will be effective if the script is started from an extracted ZAR file

::#############################################################
::# Only needed if DLLs are required
::#############################################################
SET DLL_REGISTRATION=-Djava.library.path="%WORKING_DIR%\lib"

::#############################################################
::# set system properties for the JVM
::#############################################################
SET PROPERTY_FILE=-Dde.znt.util.PropertyHelper.fileName="%WORKING_DIR%\config\properties\application.properties"
SET RUNTIME_SETTINGS=-Duser.language=en -Duser.home="%WORKING_DIR%" -DAppDir="%WORKING_DIR%"

::#############################################################
::# start JVM
::#############################################################
IF DEFINED JAVA_HOME (
    set JAVA_COMMAND=%JAVA_HOME%\bin\java
) ELSE (
    set JAVA_COMMAND=java
)
"%JAVA_COMMAND%" -verbose:gc -Xms32m -Xmx256m -classpath "%CP%" %PROPERTY_FILE% %DLL_REGISTRATION% %RUNTIME_SETTINGS% de.znt.pac.ProcessAutomationController