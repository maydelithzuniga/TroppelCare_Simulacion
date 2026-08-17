@echo off
where mvn >nul 2>nul
if %ERRORLEVEL%==0 (
  mvn %*
  exit /b %ERRORLEVEL%
)
echo Maven no esta instalado. Instala Maven 3.9+ o ejecuta este proyecto desde un entorno con mvn disponible.
exit /b 1
