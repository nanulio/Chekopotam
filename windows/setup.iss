#define Version "0.4.2"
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
UninstallDisplayIcon={app}\hippo-041.ico
OutputDir=build
OutputBaseFilename=Chekopotam-{#Version}-Setup-x64
Compression=lzma2/fast
SolidCompression=yes
RestartApplications=no
[Languages]
Name: "ru"; MessagesFile: "compiler:Languages\Russian.isl"
[Tasks]
Name: "desktopicon"; Description: "Создать ярлык на рабочем столе"
Name: "homesync"; Description: "Разрешить синхронизацию в частной сети (Windows запросит права администратора)"
[Files]
Source: "build\Chekopotam-{#Version}\*"; DestDir: "{app}"; Flags: recursesubdirs ignoreversion
Source: "build\hippo.ico"; DestDir: "{app}"; DestName: "hippo-041.ico"; Flags: ignoreversion
[Icons]
Name: "{userprograms}\Чекопотам"; Filename: "{app}\Chekopotam.exe"; IconFilename: "{app}\hippo-041.ico"
Name: "{userdesktop}\Чекопотам"; Filename: "{app}\Chekopotam.exe"; IconFilename: "{app}\hippo-041.ico"; Tasks: desktopicon
[Run]
Filename: "{app}\Chekopotam.exe"; Description: "Запустить Чекопотам"; Flags: nowait postinstall skipifsilent


[Code]
const
  RuleName = 'Chekopotam LAN Sync TCP 47831';

function HasRule(Name: String): Boolean;
var
  Rule: Variant;
  Policy: Variant;
begin
  Result := False;
  try
    Policy := CreateOleObject('HNetCfg.FwPolicy2');
    Rule := Policy.Rules.Item(Name);
    Result := (CompareText(Rule.ApplicationName, ExpandConstant('{app}\Chekopotam.exe')) = 0)
      and (Rule.LocalPorts = '47831') and (Rule.Protocol = 6) and (Rule.Direction = 1)
      and (Rule.Action = 1) and (Rule.Profiles = 2) and Rule.Enabled;
  except
    Log('No matching firewall rule: ' + Name);
  end;
end;

procedure ConfigureRule(Removing: Boolean);
var
  Params, Exe: String;
  Code: Integer;
begin
  Exe := ExpandConstant('{app}\Chekopotam.exe');
  if Removing then begin
    if not HasRule(RuleName) then exit;
    Params := 'delete rule';
  end else begin
    if HasRule(RuleName) or HasRule('Chekopotam - home sync') then exit;
    Params := 'add rule';
  end;
  Params := 'advfirewall firewall ' + Params + ' name="' + RuleName +
    '" program="' + Exe + '" dir=in protocol=TCP localport=47831 profile=private remoteip=localsubnet';
  if not Removing then Params := Params + ' action=allow enable=yes edge=no';
  if not ShellExec('runas', ExpandConstant('{sys}\netsh.exe'), Params,
    ExpandConstant('{sys}'), SW_HIDE, ewWaitUntilTerminated, Code) or (Code <> 0) then
    SuppressibleMsgBox('Windows не удалось изменить правило для Чекопотама. Проверь настройки брандмауэра для TCP 47831.', mbInformation, MB_OK, IDOK);
end;

procedure CurStepChanged(CurStep: TSetupStep);
begin
  if (CurStep = ssPostInstall) and WizardIsTaskSelected('homesync') and not WizardSilent then
    ConfigureRule(False);
end;

procedure CurUninstallStepChanged(CurUninstallStep: TUninstallStep);
begin
  if CurUninstallStep = usUninstall then ConfigureRule(True);
end;
