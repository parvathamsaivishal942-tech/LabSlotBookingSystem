@echo off
rem Starts LabSlot for local development.
rem Loads LABSLOT_* settings saved as Windows user environment variables, so it works even in
rem terminals (like VS Code's) that were opened before the variables were created.
setlocal
pushd "%~dp0"

for %%V in (LABSLOT_DB_PASSWORD LABSLOT_DB_USERNAME LABSLOT_DB_URL LABSLOT_ADMIN_EMAIL LABSLOT_ADMIN_PASSWORD LABSLOT_COLLEGE_PASSWORD) do (
    for /f "skip=2 tokens=2,*" %%A in ('reg query HKCU\Environment /v %%V 2^>nul') do set "%%V=%%B"
)

if not defined LABSLOT_DB_PASSWORD (
    echo.
    echo LABSLOT_DB_PASSWORD is not set. See step 3 of "Run it locally" in README.md.
    echo.
    popd
    exit /b 1
)

echo Starting LabSlot on http://localhost:8081  (press Ctrl+C to stop)
call "%~dp0mvnw.cmd" spring-boot:run %*
popd
