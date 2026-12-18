#define Version "0.4.0"
[Setup]
AppId=nanulio.Chekopotam
AppName=Чекопотам
AppVersion={#Version}
AppPublisher=nanulio
AppPublisherURL=https://github.com/nanulio/habit-tracker-android
DefaultDirName={localappdata}\Programs\Chekopotam
PrivilegesRequired=lowest
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
DisableProgramGroupPage=yes
WizardStyle=modern
SetupIconFile=build\hippo.ico
UninstallDisplayIcon={app}\hippo.ico
OutputDir=build
OutputBaseFilename=Chekopotam-{#Version}-Setup-x64
Compression=lzma2/fast
SolidCompression=yes
RestartApplications=no
[Languages]
Name: "ru"; MessagesFile: "compiler:Languages\Russian.isl"
[Tasks]
Name: "desktopicon"; Description: "Создать ярлык на рабочем столе"
[Files]
Source: "build\Chekopotam-{#Version}\*"; DestDir: "{app}"; Flags: recursesubdirs ignoreversion
Source: "build\hippo.ico"; DestDir: "{app}"; Flags: ignoreversion
[Icons]
Name: "{userprograms}\Чекопотам"; Filename: "{app}\Chekopotam.exe"; IconFilename: "{app}\hippo.ico"
Name: "{userdesktop}\Чекопотам"; Filename: "{app}\Chekopotam.exe"; IconFilename: "{app}\hippo.ico"; Tasks: desktopicon
[Run]
Filename: "{app}\Chekopotam.exe"; Description: "Запустить Чекопотам"; Flags: nowait postinstall skipifsilent
