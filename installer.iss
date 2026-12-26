[Setup]
AppId={{483C3D7C-0F63-4B01-91C9-6437FA1D2294}
AppName=Standard Procedures Mod Manager
AppVersion=0.1.0
DefaultDirName={localappdata}\Programs\SPModManager
DefaultGroupName=SP Mod Manager
PrivilegesRequired=lowest
OutputDir=output
OutputBaseFilename=SPModManager-Setup
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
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
Name: "{autodesktop}\SP Mod Manager"; Filename: "{app}\SPModManager.exe"; Tasks: desktopicon
[Run]
Filename: "{app}\SPModManager.exe"; Description: "Launch SP Mod Manager"; Flags: nowait postinstall skipifsilent
