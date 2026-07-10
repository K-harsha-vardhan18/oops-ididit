@REM ----------------------------------------------------------------------------
@REM Apache Maven Wrapper startup batch script, version 3.3.2
@REM ----------------------------------------------------------------------------

@IF NOT "%MAVEN_PROJECTBASEDIR%"=="" GOTO endDetectBaseDir
SET "MAVEN_PROJECTBASEDIR=%~dp0"
:endDetectBaseDir

IF NOT EXIST "%MAVEN_PROJECTBASEDIR%.mvn\wrapper\maven-wrapper.jar" (
  echo Could not find "%MAVEN_PROJECTBASEDIR%.mvn\wrapper\maven-wrapper.jar"
  exit /B 1
)

@REM Use pushd so Java sees paths without spaces in -classpath / -D properties.
pushd "%MAVEN_PROJECTBASEDIR%" >nul
@java -Dfile.encoding=UTF-8 "-Dmaven.multiModuleProjectDirectory=%CD%" -classpath ".mvn\wrapper\maven-wrapper.jar" org.apache.maven.wrapper.MavenWrapperMain %*
set EXIT_CODE=%ERRORLEVEL%
popd >nul
exit /B %EXIT_CODE%
