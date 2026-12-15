@echo off
echo.
echo [信息] 打包Web工程：安装亚信 SDK，公共模块 install，生成 Samr-admin.war 与 Samr-admin.jar
echo.
rem 用法: package.bat [prod或test或dev]，不传参默认 prod，决定包内固化的 Spring profile

%~d0
cd %~dp0
cd ..

set "PROFILE=%~1"
if "%PROFILE%"=="" set "PROFILE=prod"

rem 1) 亚信统一认证 SDK 不在公共仓库，用随附的 pom 按 1.0.0 坐标安装
rem    jar 文件名与内嵌版本为 1.0.0-SNAPSHOT，与代码声明的 1.0.0 不一致，必须带 -DpomFile
set "SDK_DIR=doc\第三方接口文档\统一身份认证对接资料"
if exist "%SDK_DIR%\tacs-prod-sdk-1.0.0-SNAPSHOT.jar" (
    call mvn install:install-file "-Dfile=%SDK_DIR%\tacs-prod-sdk-1.0.0-SNAPSHOT.jar" "-DpomFile=%SDK_DIR%\tacs-prod-sdk.pom"
    if errorlevel 1 goto fail
) else (
    echo [警告] 未找到随附的亚信 SDK，跳过安装，请确认私服或本地仓库已有 gov.zwfw.iam:tacs-prod-sdk:1.0.0
)

rem 2) 公共模块 install 到本地仓库：pom-war.xml 是独立 pom，不会从 reactor 解析这些模块
call mvn clean install -DskipTests -pl Samr-common,Samr-system,Samr-framework,Samr-xxgk
if errorlevel 1 goto fail

rem 3) 打 WAR：不能用根 pom 打 war，否则会带入多版本 BouncyCastle
call mvn -f Samr-admin\pom-war.xml clean package -DskipTests -P%PROFILE%
if errorlevel 1 goto fail

rem 4) 生成可执行 jar，供 run.bat 不依赖 AAS 容器直接运行
rem    不加 clean，否则会删除上一步的 WAR；profile 与 WAR 保持一致
call mvn package -DskipTests -pl Samr-admin -P%PROFILE%
if errorlevel 1 goto fail

echo.
echo [信息] 打包完成: Samr-admin\target\Samr-admin.war 与 Samr-admin\target\Samr-admin.jar  profile=%PROFILE%
echo.
pause
exit /b 0

:fail
echo.
echo [错误] 打包失败，请查看上方 Maven 日志。
echo.
pause
exit /b 1
