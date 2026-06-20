@echo off
setlocal
set GRADLE_VERSION=8.5
set SCRIPT_DIR=%~dp0
set GRADLE_DIR=%SCRIPT_DIR%\.gradle\gradle-%GRADLE_VERSION%

if not exist "%GRADLE_DIR%\bin\gradle.bat" (
  echo Downloading Gradle %GRADLE_VERSION%...
  set DOWNLOAD_URL=https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip
  set OUT=%TEMP%\gradle-%GRADLE_VERSION%.zip

  rem Try curl
  where curl >nul 2>&1
  if %ERRORLEVEL%==0 (
    curl -L -o "%OUT%" "%DOWNLOAD_URL%"
  ) else (
    rem Try certutil
    where certutil >nul 2>&1
    if %ERRORLEVEL%==0 (
      certutil -urlcache -split -f "%DOWNLOAD_URL%" "%OUT%"
    ) else (
      rem Try PowerShell (older systems)
      where powershell >nul 2>&1
      if %ERRORLEVEL%==0 (
        powershell -Command "(New-Object System.Net.WebClient).DownloadFile('%DOWNLOAD_URL%', '%OUT%')"
      ) else (
        echo ERROR: No download utility found (curl, certutil, or PowerShell). Please download %DOWNLOAD_URL% manually and place it at %OUT%.
        goto :END
      )
    )
  )

  rem Extract archive using tar if available, else try PowerShell Expand-Archive
  where tar >nul 2>&1
  if %ERRORLEVEL%==0 (
    tar -xf "%OUT%" -C "%SCRIPT_DIR%\.gradle"
  else (
    where powershell >nul 2>&1
    if %ERRORLEVEL%==0 (
      powershell -Command "Expand-Archive -Path '%OUT%' -DestinationPath '%SCRIPT_DIR%\\.gradle' -Force"
    ) else (
      echo ERROR: No tool to extract zip found (tar or PowerShell). Please extract %OUT% into %SCRIPT_DIR%\.gradle manually.
      goto :END
    )
  )

  del /f /q "%OUT%" >nul 2>&1
)

"%GRADLE_DIR%\bin\gradle.bat" %*

:END
