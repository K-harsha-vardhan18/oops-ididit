@REM ----------------------------------------------------------------------------
@REM Apache Maven Wrapper startup batch script, version 3.3.2
@REM ----------------------------------------------------------------------------

@IF NOT "%MAVEN_PROJECTBASEDIR%"=="" GOTO endDetectBaseDir
SET "MAVEN_PROJECTBASEDIR=%~dp0"
:endDetectBaseDir

SET "WRAPPER_JAR=%MAVEN_PROJECTBASEDIR%.mvn\wrapper\maven-wrapper.jar"

IF NOT EXIST "%WRAPPER_JAR%" (
  echo Could not find %WRAPPER_JAR%
  exit /B 1
)

@java -Dfile.encoding=UTF-8 -Dmaven.multiModuleProjectDirectory=%MAVEN_PROJECTBASEDIR% -classpath "%WRAPPER_JAR%" org.apache.maven.wrapper.MavenWrapperMain %*
