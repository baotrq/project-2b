; SimpMusic for Windows, as one setup.exe (Inno Setup 6). Built by scripts/build-windows-setup.sh:
;   ISCC.exe /DAppVersion=2.7.0.2 desktopApp\installer\simpmusic.iss
; It packs what `:desktopApp:createReleaseDistributable` leaves in
; desktopApp\build\compose\binaries\main-release\app\SimpMusic (the app, its Java runtime and libmpv).

#ifndef AppVersion
  #define AppVersion "0.0.0"
#endif
; The name people see. The exe, the folder and AppId keep SimpMusic, so an install updates in place.
; This file is saved with a byte order mark, or Inno Setup would garble the accents.
#define AppName "Nhạc Nhẽo"
#define OldName "SimpMusic"
#define AppExe "SimpMusic.exe"
#define Root "..\.."
#define Dist Root + "\desktopApp\build\compose\binaries\main-release\app\SimpMusic"

[Setup]
; Never change AppId: it is how a newer setup.exe finds the copy it updates.
AppId={{7C1E5B0A-93D4-4F6E-A2B8-5D0F3E6C9A41}
AppName={#AppName}
AppVersion={#AppVersion}
AppVerName={#AppName} {#AppVersion}
AppPublisher=baotrq
AppPublisherURL=https://nhacnheo.pages.dev
; Per-user install: no admin prompt, and the in-app updater can replace the files by itself.
PrivilegesRequired=lowest
DefaultDirName={localappdata}\Programs\{#OldName}
DisableProgramGroupPage=yes
DisableDirPage=yes
OutputDir={#Root}\build\windows
OutputBaseFilename=NhacNheo-{#AppVersion}-setup
SetupIconFile={#Root}\composeApp\icon\circle_app_icon.ico
UninstallDisplayIcon={app}\{#AppExe}
UninstallDisplayName={#AppName}
Compression=lzma2/max
SolidCompression=yes
WizardStyle=modern
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
MinVersion=10.0
; The app is closed in PrepareToInstall below: closing its window only hides it to the tray.
CloseApplications=no

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"

[InstallDelete]
; Every jar carries a hash in its name, so an update would otherwise leave the old ones beside the new.
Type: filesandordirs; Name: "{app}\app"
Type: filesandordirs; Name: "{app}\runtime"
; The shortcuts under the old name.
Type: files; Name: "{autoprograms}\{#OldName}.lnk"
Type: files; Name: "{autodesktop}\{#OldName}.lnk"

[Files]
Source: "{#Dist}\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\{#AppName}"; Filename: "{app}\{#AppExe}"
Name: "{autodesktop}\{#AppName}"; Filename: "{app}\{#AppExe}"; Tasks: desktopicon

[Run]
; Also runs after the in-app updater's silent install, so the app comes back by itself.
Filename: "{app}\{#AppExe}"; Description: "{cm:LaunchProgram,{#AppName}}"; Flags: nowait postinstall

[UninstallDelete]
Type: filesandordirs; Name: "{app}"

[Code]
// A running SimpMusic holds its files open and lives on in the tray, so it is ended first. This ends
// every SimpMusic.exe, a copy installed another way (the earlier .msix) included.
function PrepareToInstall(var NeedsRestart: Boolean): String;
var
  ResultCode: Integer;
begin
  Result := '';
  Exec(ExpandConstant('{sys}\taskkill.exe'), '/F /IM {#AppExe}', '', SW_HIDE, ewWaitUntilTerminated, ResultCode);
  Sleep(800);
end;
