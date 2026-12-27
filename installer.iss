[Setup]
AppId={{483C3D7C-0F63-4B01-91C9-6437FA1D2294}
AppName=Standard Procedures Mod Manager
AppVersion=0.1.6
DefaultDirName={localappdata}\Programs\SPModManager
DefaultGroupName=SP Mod Manager
PrivilegesRequired=lowest
OutputDir=output
OutputBaseFilename=SPModManager-Setup
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
ChangesAssociations=yes
UninstallDisplayIcon={app}\SPModManager.exe
[Languages]
Name: "russian"; MessagesFile: "compiler:Languages\Russian.isl"
Name: "english"; MessagesFile: "compiler:Default.isl"
[Tasks]
Name: "desktopicon"; Description: "Create a desktop shortcut"; Flags: unchecked
[Files]
Source: "dist\SPModManager\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs
[Icons]
Name: "{group}\SP Mod Manager"; Filename: "{app}\SPModManager.exe"
Name: "{group}\SP Mod Manager (Safe Mode)"; Filename: "{app}\SPModManager.exe"; Parameters: "--safe-mode"
Name: "{autodesktop}\SP Mod Manager"; Filename: "{app}\SPModManager.exe"; Tasks: desktopicon
[Registry]
Root: HKCU; Subkey: "Software\Classes\.spmm"; ValueType: string; ValueData: "SPModManager.Collection"; Flags: uninsdeletevalue
Root: HKCU; Subkey: "Software\Classes\SPModManager.Collection"; ValueType: string; ValueData: "SP Mod Manager Collection"; Flags: uninsdeletekey
Root: HKCU; Subkey: "Software\Classes\SPModManager.Collection\DefaultIcon"; ValueType: string; ValueData: "{app}\SPModManager.exe,0"
Root: HKCU; Subkey: "Software\Classes\SPModManager.Collection\shell\open\command"; ValueType: string; ValueData: """{app}\SPModManager.exe"" ""%1"""
[UninstallDelete]
Type: files; Name: "{app}\SPModManager-Setup.exe"
[Run]
Filename: "{app}\SPModManager.exe"; Parameters: """{param:SPMMCOLLECTION|}"""; Description: "Launch SP Mod Manager"; Flags: nowait postinstall skipifsilent
[Code]
procedure CurStepChanged(CurStep: TSetupStep);
begin
  if CurStep = ssPostInstall then
    if not FileCopy(ExpandConstant('{srcexe}'), ExpandConstant('{app}\SPModManager-Setup.exe'), False) then
      Log('Could not cache installer for self-extracting collections');
end;
