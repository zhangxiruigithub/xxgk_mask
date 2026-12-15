@echo off
echo.
echo [信息] 打包前端工程：安装依赖，编译 dist，生成 zfxxgk.war 与 zfxxgkConsole.war
echo.
rem 用法: package-web.bat [outer或inner]，不传参则两个工程都打包
rem        需要 Node.js 14 或 16 自带的 npm，以及 JDK 的 jar 命令

%~d0
cd %~dp0
cd ..

where node >nul 2>nul
if errorlevel 1 goto no_node
where jar >nul 2>nul
if errorlevel 1 goto no_jar

set "SCOPE=%~1"
if "%SCOPE%"=="" set "SCOPE=all"

if /i not "%SCOPE%"=="all" if /i not "%SCOPE%"=="outer" if /i not "%SCOPE%"=="inner" goto bad_arg

if /i "%SCOPE%"=="inner" goto inner

call :build Samr_outer zfxxgk
if errorlevel 1 goto fail
if /i "%SCOPE%"=="outer" goto done

:inner
call :build Samr_inner zfxxgkConsole
if errorlevel 1 goto fail

:done
echo.
echo [信息] 打包完成，WAR 文件位于各前端工程目录下。
echo.
pause
exit /b 0

:build
rem 参数: 工程目录 WAR文件名
cd /d "%~dp0..\%~1"
echo.
echo [信息] 处理 %~1

rem 1) 准备环境：按 package-lock.json 安装依赖
call npm ci
if errorlevel 1 ( cd /d "%~dp0" & exit /b 1 )

rem 2) 编译：以 NODE_ENV=production 构建，脚本会先清空 dist
call npm run build:prod
if errorlevel 1 ( cd /d "%~dp0" & exit /b 1 )

rem 3) 打包：dist 内容与 WEB-INF/web.xml 一起打成 WAR，二者都必须在 WAR 根目录
if exist build_tmp rmdir /s /q build_tmp
mkdir build_tmp
xcopy /e /i /q /y "dist" "build_tmp" >nul
if errorlevel 1 ( cd /d "%~dp0" & exit /b 1 )
xcopy /e /i /q /y "WEB-INF" "build_tmp\WEB-INF" >nul
if errorlevel 1 ( cd /d "%~dp0" & exit /b 1 )
cd build_tmp
jar -cvf "..\%~2.war" .
if errorlevel 1 ( cd /d "%~dp0" & exit /b 1 )
cd ..
rmdir /s /q build_tmp
cd /d "%~dp0"
exit /b 0

:no_node
echo [错误] 未找到 node 命令，请先安装 Node.js 14 或 16 并配置 PATH。
pause
exit /b 1

:no_jar
echo [错误] 未找到 jar 命令，请先安装 JDK 并配置 PATH。
pause
exit /b 1

:bad_arg
echo [错误] 参数只能为 outer 或 inner。
pause
exit /b 1

:fail
echo.
echo [错误] 前端打包失败，请查看上方日志。
echo.
pause
exit /b 1
