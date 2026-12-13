@echo off
chcp 65001 >nul
title 文凡云 - 安卓一键安装
set "ADB=%~dp0adb\adb.exe"
if not exist "%ADB%" set "ADB=adb"
echo.
echo  文凡云 安卓一键安装（通过 USB，不弹系统安装验证密码）
echo  ---------------------------------------------------------------
"%ADB%" start-server >nul 2>&1
"%ADB%" devices
echo.
echo  如果上面列表里没有设备：请在手机上打开 开发者选项 - USB调试，插好数据线，
echo  手机上点「允许USB调试」后按任意键继续。
pause >nul
"%ADB%" devices | findstr /r /c:"device$" >nul
if errorlevel 1 (
  echo  [X] 没有检测到已授权设备，请检查数据线 / USB调试 / 手机弹窗授权。
  pause
  exit /b 1
)
if not exist "%~dp0WenFanCloud-android.apk" (
  echo  [X] 同目录下找不到 WenFanCloud-android.apk
  pause
  exit /b 1
)
echo  正在安装，请在手机上留意是否弹出确认...
"%ADB%" install -r -d "%~dp0WenFanCloud-android.apk"
if errorlevel 1 (
  echo.
  echo  [X] 安装失败。常见原因：
  echo      - 华为/荣耀：开发者选项里打开「仅充电模式下允许ADB调试」，或先退出纯净模式
  echo      - 小米：开发者选项里打开「USB安装」「USB调试（安全设置）」
  echo      - 首次安装需在手机上点「继续安装」
  pause
  exit /b 1
)
echo.
echo  [OK] 安装完成，手机桌面已出现「文凡云」。
pause