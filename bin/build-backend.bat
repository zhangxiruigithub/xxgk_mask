@echo off
chcp 65001 >nul
setlocal
echo.
echo ============================================
echo  后端编译打包（Samr-admin）
echo  同时产出 jar（本地运行）与 war（AAS 部署）
echo  用法: build-backend.bat [dev^|prod]   默认 dev
echo ============================================
echo.

cd /d "%~dp0.."
set "ROOT=%CD%"
set "ART=%ROOT%\bin\artifacts"
if not exist "%ART%" mkdir "%ART%"

set "PROFILE=%~1"
if "%PROFILE%"=="" set "PROFILE=dev"
if /I not "%PROFILE%"=="dev" if /I not "%PROFILE%"=="prod" (
  echo [错误] profile 只能是 dev 或 prod
  pause
  exit /b 1
)
echo 当前 profile: %PROFILE%
echo.

echo [1/4] install 公共依赖模块到本地仓库（pom-war.xml 为独立 pom，不继承主 reactor）...
call mvn clean install -DskipTests -pl Samr-common,Samr-system,Samr-framework,Samr-xxgk
if errorlevel 1 goto :fail

echo.
echo [2/4] 打可执行 jar（pom.xml，spring-boot repackage）...
call mvn clean package -DskipTests -P%PROFILE%
if errorlevel 1 goto :fail
if not exist "%ROOT%\Samr-admin\target\Samr-admin.jar" (
  echo [错误] 未找到 Samr-admin.jar
  goto :fail
)
copy /Y "%ROOT%\Samr-admin\target\Samr-admin.jar" "%ART%\Samr-admin.jar" >nul

echo.
echo [3/4] 打部署 WAR（pom-war.xml，外部 AAS 容器）...
call mvn -f Samr-admin/pom-war.xml clean package -DskipTests -P%PROFILE%
if errorlevel 1 goto :fail
if not exist "%ROOT%\Samr-admin\target\Samr-admin.war" (
  echo [错误] 未找到 Samr-admin.war
  goto :fail
)
copy /Y "%ROOT%\Samr-admin\target\Samr-admin.war" "%ART%\Samr-admin.war" >nul

echo.
echo [4/4] 校验产物内容（用 JDK 自带 jar 解包，无需 unzip）...
set "CHK=%TEMP%\samr_war_check"
if exist "%CHK%" rmdir /s /q "%CHK%"
mkdir "%CHK%"
pushd "%CHK%"
jar xf "%ART%\Samr-admin.war" WEB-INF/classes/application.yml WEB-INF/classes/application-druid.yml
echo -- WAR 内 profile 配置（应为 druid,%PROFILE%） --
findstr /C:"active:" "WEB-INF\classes\application.yml" 2>nul
echo -- WAR 内数据源地址（生产不得为 localhost） --
findstr /C:"jdbc:dm" "WEB-INF\classes\application-druid.yml" 2>nul
popd
rmdir /s /q "%CHK%"

echo.
echo ============================================
echo [完成] 产物已汇总到 bin\artifacts：
echo   %ART%\Samr-admin.jar
echo   %ART%\Samr-admin.war
echo 说明: 打包 profile=%PROFILE% 是默认值；本地运行时可用
echo       -Dspring.profiles.active=druid,prod 覆盖（见 run.bat）。
echo ============================================
echo.
pause
exit /b 0

:fail
echo.
echo [失败] 后端构建中断，请检查上方 Maven 报错
echo.
pause
exit /b 1
