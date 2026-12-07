@echo off
setlocal
cd /d "%~dp0" || exit /b 1

rem Close the application before resetting its SQLite database.
for %%F in (data\clinic.db data\clinic.db-wal data\clinic.db-shm data\clinic.db-journal) do (
    if exist "%%F" (
        del /f /q "%%F"
        if exist "%%F" (
            echo Could not delete %%F. Close the app and check file permissions, then retry.
            exit /b 1
        )
    )
)
echo Database reset. Start the app again and import availability with option 1.
