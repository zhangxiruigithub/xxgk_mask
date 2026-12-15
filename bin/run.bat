@echo off
echo.
echo [信息] 使用 Jar 命令运行 Web工程，内置 Tomcat，无需 AAS 容器。
echo.
rem 用法: run.bat [JVM 参数]，例如 run.bat -Dspring.profiles.active=druid,dev
rem        需先执行 package.bat 生成 Samr-admin\target\Samr-admin.jar

%~d0
cd %~dp0
cd ..

set "JAR_FILE=Samr-admin\target\Samr-admin.jar"
if not exist "%JAR_FILE%" (
    echo [错误] 未找到 %JAR_FILE%，请先执行 bin\package.bat。
    pause
    exit /b 1
)

set "JAVA_OPTS=-Xms256m -Xmx1024m -XX:MetaspaceSize=128m -XX:MaxMetaspaceSize=512m"

java %JAVA_OPTS% %* -jar %JAR_FILE%

pause
