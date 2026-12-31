[Setup]
AppName=STELLMINE Fabric SDK
AppVersion=0.1.1
DefaultDirName={userdocs}\STELLMINE-SDK
PrivilegesRequired=lowest
OutputDir=..\dist
OutputBaseFilename=STELLMINE-Setup
Compression=lzma2
SolidCompression=yes
Uninstallable=no
[Files]
Source: "..\sdk\*"; DestDir: "{app}"; Flags: recursesubdirs createallsubdirs ignoreversion
