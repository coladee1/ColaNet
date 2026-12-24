@echo off
REM ============================================================================
REM  Construit ColaNet.exe V1.4.0 a partir de colanet_clean.py (Windows).
REM  A lancer depuis le dossier qui contient colanet_clean.py.
REM
REM  Pourquoi ce script et pas un .exe tout pret :
REM  un .exe Windows doit etre construit SUR Windows (PyInstaller ne fait pas
REM  de compilation croisee depuis Linux/Mac). Ce script fait tout le travail
REM  a ta place : il ne reste qu'a double-cliquer dessus.
REM
REM  Tout ce qui s'affiche est aussi enregistre dans build_log.txt, a cote de
REM  ce script : si quelque chose plante ou que la fenetre se ferme trop
REM  vite pour lire, ouvre ce fichier (ou envoie-le) pour voir l'erreur
REM  complete.
REM ============================================================================

if "%~1"=="__etape_interne__" goto :etape_interne

cd /d "%~dp0"
echo Construction de ColaNet V1.4.0 en cours, patiente...
echo (tout est aussi enregistre dans build_log.txt a cote de ce script)
echo.
call "%~f0" __etape_interne__ > "%~dp0build_log.txt" 2>&1
echo.
echo ============================================================
echo   Journal complet de la construction :
echo ============================================================
type "%~dp0build_log.txt"
echo ============================================================
if exist "%~dp0dist\ColaNet.exe" (
    echo   TERMINE : dist\ColaNet.exe est pret.
) else (
    echo   ECHEC : regarde le detail ci-dessus, ou envoie le fichier
    echo   build_log.txt pour obtenir de l'aide.
)
echo ============================================================
echo.
echo Appuie sur une touche pour fermer cette fenetre.
pause >nul
exit /b

:etape_interne
cd /d "%~dp0"
echo === Diagnostic de l'environnement ===
echo Date : %date% %time%
where python
python --version
echo.

where python >nul 2>nul
if errorlevel 1 (
    echo [ERREUR] Python n'est pas trouve dans le PATH.
    echo Installe Python depuis https://www.python.org/downloads/ en cochant
    echo "Add python.exe to PATH" lors de l'installation, puis relance ce script.
    exit /b 1
)

if not exist "%~dp0colanet_clean.py" (
    echo [ERREUR] colanet_clean.py est introuvable a cote de ce script.
    echo Ce .bat doit etre dans le MEME dossier que colanet_clean.py.
    echo Dossier actuel : %cd%
    exit /b 1
)

echo [1/5] Mise a jour de pip...
python -m pip install --upgrade pip
echo (code retour pip upgrade : %errorlevel%)
echo.

echo [2/5] Installation des dependances (tkintermapview + reportlab + pywinpty + customtkinter + texture2ddecoder + pillow + moderngl + numpy + PyInstaller)...
python -m pip install tkintermapview reportlab pywinpty customtkinter texture2ddecoder pillow moderngl numpy pyinstaller
echo (code retour pip install : %errorlevel%)
if errorlevel 1 (
    echo [ERREUR] L'installation des dependances a echoue. Verifie ta connexion
    echo Internet et les messages ci-dessus.
    exit /b 1
)
echo.

echo [3/5] Verification que tkinter et customtkinter sont presents...
python -c "import tkinter; print('tkinter OK')"
echo (code retour : %errorlevel%)
if errorlevel 1 (
    echo [ERREUR] Le module tkinter est absent de cette installation Python.
    echo Reinstalle Python depuis python.org - la case tcl/tk and IDLE doit
    echo rester cochee lors de l'installation - puis relance ce script.
    exit /b 1
)
python -c "import customtkinter; print('customtkinter OK')"
python -c "import reportlab; print('reportlab OK - export PDF du Limiteur')"
python -c "import texture2ddecoder; print('texture2ddecoder OK - textures BC7/ASTC/ETC UABEA')"
python -c "import PIL; print('pillow OK - rendu Scene 3D rapide')"
python -c "import moderngl; print('moderngl OK - repli Scene 3D (principal : GPU natif WGL 240 Hz sans readback)')"
python -c "import numpy; print('numpy OK - geometrie Scene GPU')"
if not exist "%~dp0colanet.ico" (
    echo [ATTENTION] colanet.ico introuvable : l'exe aura l'icone par defaut.
    echo Mets colanet.ico dans le meme dossier que ce script.
)
echo (code retour : %errorlevel%)
if errorlevel 1 (
    echo [ERREUR] customtkinter ne s'est pas installe correctement.
    echo Verifie ta connexion Internet puis relance ce script.
    exit /b 1
)
echo.

echo [4/5] Recuperation de l'installeur officiel nmap (nmap.org), pour qu'il soit
echo integre directement dans ColaNet.exe : pas de reimplementation maison, le
echo vrai nmap s'installe tout seul (en silencieux) au premier lancement de la
echo commande "nmap" dans le terminal integre, si besoin...
if not exist "%~dp0nmap_bundle" mkdir "%~dp0nmap_bundle"
> "%~dp0_dl_nmap.ps1" echo $ErrorActionPreference = 'Stop'
>>"%~dp0_dl_nmap.ps1" echo try {
>>"%~dp0_dl_nmap.ps1" echo     $page = Invoke-WebRequest -UseBasicParsing -Uri 'https://nmap.org/download.html'
>>"%~dp0_dl_nmap.ps1" echo     $m = [regex]::Match($page.Content, 'dist/nmap-[\d.]+-setup\.exe')
>>"%~dp0_dl_nmap.ps1" echo     if ($m.Success) { $url = 'https://nmap.org/' + $m.Value } else { $url = 'https://nmap.org/dist/nmap-7.993-setup.exe' }
>>"%~dp0_dl_nmap.ps1" echo     Write-Host "URL nmap : $url"
>>"%~dp0_dl_nmap.ps1" echo     Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile '%~dp0nmap_bundle\nmap-setup.exe'
>>"%~dp0_dl_nmap.ps1" echo } catch {
>>"%~dp0_dl_nmap.ps1" echo     Write-Host "[ATTENTION] Telechargement de nmap impossible : $_"
>>"%~dp0_dl_nmap.ps1" echo     exit 1
>>"%~dp0_dl_nmap.ps1" echo }
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0_dl_nmap.ps1"
del "%~dp0_dl_nmap.ps1" >nul 2>nul

set "NMAP_DATA="
if exist "%~dp0nmap_bundle\nmap-setup.exe" (
    echo Installeur nmap recupere avec succes.
    set "NMAP_DATA=--add-data nmap_bundle;nmap_bundle"
) else (
    echo [ATTENTION] nmap ne sera pas integre a cet exe cette fois-ci ^(pas
    echo d'acces a nmap.org maintenant ? connexion/pare-feu ?^). ColaNet
    echo fonctionnera normalement quand meme ; tu pourras relancer ce script
    echo plus tard, ou installer nmap toi-meme depuis
    echo https://nmap.org/download.html pour que ColaNet le detecte.
)
echo.

echo [5/5] Construction de ColaNet.exe (peut prendre 1 a 3 minutes)...
python -m PyInstaller --onefile --windowed --name ColaNet --clean --icon colanet.ico --add-data "colanet.ico;." --collect-all winpty --collect-all customtkinter --collect-all reportlab --collect-all texture2ddecoder --collect-all PIL --collect-all moderngl --collect-all glcontext --collect-all numpy %NMAP_DATA% colanet_clean.py
echo (code retour PyInstaller : %errorlevel%)

if exist "%~dp0dist\ColaNet.exe" (
    echo.
    echo dist\ColaNet.exe a bien ete cree.
) else (
    echo.
    echo [ERREUR] PyInstaller n'a pas produit dist\ColaNet.exe. Voir le detail
    echo ci-dessus (section traceback Python, si presente).
)
exit /b
