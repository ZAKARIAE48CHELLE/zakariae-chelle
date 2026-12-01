@echo off
title Portfolio Back Office (Phone LAN mode)
cd /d "%~dp0"
where node >nul 2>nul || (echo Node.js is required: https://nodejs.org & pause & exit /b 1)
set ADMIN_LAN=1
echo Starting the back office in LAN mode for phone + desktop access...
node admin\server.js
pause
