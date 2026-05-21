@echo off
echo === Log Agent Integration Test ===

set PROJECT_ROOT=%~dp0..\..
set AGENT_JAR=%PROJECT_ROOT%\target\log-agent-1.0.0.jar
set TEST_APP_DIR=%~dp0test-app
set MOCK_SERVER_DIR=%~dp0mock-server

echo Project root: %PROJECT_ROOT%
echo Agent JAR: %AGENT_JAR%

REM 检查agent jar是否存在
if not exist "%AGENT_JAR%" (
    echo Building log-agent...
    cd /d "%PROJECT_ROOT%"
    call mvn clean package -DskipTests
)

REM 构建mock server
echo Building mock-server...
cd /d "%MOCK_SERVER_DIR%"
call mvn clean package -DskipTests
set MOCK_SERVER_JAR=%MOCK_SERVER_DIR%\target\mock-server-1.0.0.jar

REM 构建test app
echo Building test-app...
cd /d "%TEST_APP_DIR%"
call mvn clean package -DskipTests
set TEST_APP_JAR=%TEST_APP_DIR%\target\test-app-1.0.0.jar

echo.
echo === Build Complete ===
echo.
echo To run the test manually:
echo.
echo 1. Start mock-server:
echo    java -jar "%MOCK_SERVER_JAR%"
echo.
echo 2. In a new terminal, start test-app with agent:
echo    java -javaagent:"%AGENT_JAR%" -jar "%TEST_APP_JAR%"
echo.
echo 3. Test endpoints:
echo    curl http://localhost:8081/api/test?name=John
echo    curl http://localhost:8081/api/error
echo    curl http://localhost:8324/api/logs/count
echo.

pause
