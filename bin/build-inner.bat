@echo off
chcp 65001 >nul
setlocal
echo.
echo ============================================
echo  政务内网办件管理端（Samr_inner）编译打包
echo  产物: zfxxgkConsole.war（dist/* + WEB-INF/web.xml）
echo ============================================
echo.

cd /d "%~dp0.."
set "ROOT=%CD%"
set "ART=%ROOT%\bin\artifacts"
if not exist "%ART%" mkdir "%ART%"

cd /d "%ROOT%\Samr_inner"

echo [1/4] npm install（首次或依赖变更时执行）...
call npm install
if errorlevel 1 goto :fail

echo.
echo [2/4] 生产构建 npm run build:prod ...
call npm run build:prod
if errorlevel 1 goto :fail
if not exist "dist\index.html" (
  echo [错误] 未找到 dist\index.html
  goto :fail
)

echo.
echo [3/4] 校验 index.html 资源前缀（应为 /zfxxgkConsole/）...
findstr /C:"/zfxxgkConsole/" "dist\index.html" >nul
if errorlevel 1 (
  echo [警告] index.html 中未发现 /zfxxgkConsole/ 前缀，请核对 .env.production 的 VUE_APP_PUBLIC_PATH
) else (
  echo 资源前缀校验通过
)

echo.
echo [4/4] 打 WAR 包...
if exist "build_tmp" rmdir /s /q "build_tmp"
mkdir "build_tmp"
xcopy /E /I /Y "dist\*" "build_tmp\" >nul
if errorlevel 1 goto :fail
xcopy /E /I /Y "WEB-INF\*" "build_tmp\WEB-INF\" >nul
if errorlevel 1 goto :fail
pushd "build_tmp"
jar -cvf "%ART%\zfxxgkConsole.war" . >nul
set "RC=%ERRORLEVEL%"
popd
if not "%RC%"=="0" goto :fail
rmdir /s /q "build_tmp"

echo.
echo [完成] 产物: %ART%\zfxxgkConsole.war
echo AAS 应用名 zfxxgkConsole，访问前缀 /zfxxgkConsole/
echo.
pause
exit /b 0

:fail
echo.
echo [失败] 政务内网办件管理端构建中断
echo.
pause
exit /b 1
