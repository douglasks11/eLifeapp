@echo off
rem Atalho para dev.ps1 que funciona mesmo com scripts PowerShell bloqueados.
rem Uso: dev [up|down|status|reset-db|test]   (duplo clique = up)
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0dev.ps1" %*
if "%~1"=="" pause
