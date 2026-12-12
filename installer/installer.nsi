; Java 問題集 — Windows インストーラー (NSIS)
; 作り方: makensis -DVERSION=0.1.0 -DSRC=<配布フォルダ> -DOUT=<出力 exe> installer.nsi
;   <配布フォルダ> には java-browser.exe, lib\, problems\, LICENSE, README.txt を置く。
;
; 管理者権限なしで、ユーザーごとにインストールする。
; JDK 17 以上が見つからなければ、Eclipse Temurin JDK 17 をダウンロードしてアプリのフォルダ内 (jdk\) に導入する。

Unicode true
!include "MUI2.nsh"
!include "FileFunc.nsh"

!ifndef VERSION
  !define VERSION "0.0.0"
!endif
!define APP_NAME "Java 問題集"
!define APP_DIR  "JavaMondaishu"
!define UNINST_KEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\${APP_DIR}"

Name "${APP_NAME}"
OutFile "${OUT}"
RequestExecutionLevel user
InstallDir "$LOCALAPPDATA\Programs\${APP_DIR}"
InstallDirRegKey HKCU "${UNINST_KEY}" "InstallLocation"
SetCompressor /SOLID lzma
BrandingText "${APP_NAME} ${VERSION}"

VIProductVersion "${VERSION}.0"
VIAddVersionKey /LANG=1041 "ProductName" "${APP_NAME}"
VIAddVersionKey /LANG=1041 "FileDescription" "${APP_NAME} インストーラー"
VIAddVersionKey /LANG=1041 "FileVersion" "${VERSION}"
VIAddVersionKey /LANG=1041 "LegalCopyright" "MPL-2.0"

!define MUI_ABORTWARNING
!define MUI_FINISHPAGE_RUN "$INSTDIR\java-browser.exe"
!define MUI_FINISHPAGE_RUN_TEXT "${APP_NAME} を起動する"
!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "Japanese"

Section "アプリ本体" SecApp
  SectionIn RO
  SetOutPath "$INSTDIR"
  File "${SRC}\java-browser.exe"
  File "${SRC}\LICENSE"
  File "${SRC}\README.txt"
  SetOutPath "$INSTDIR\lib"
  File /r "${SRC}\lib\*.*"
  SetOutPath "$INSTDIR\problems"
  File /r "${SRC}\problems\*.*"

  SetOutPath "$INSTDIR"
  WriteUninstaller "$INSTDIR\uninstall.exe"

  CreateDirectory "$SMPROGRAMS\${APP_NAME}"
  CreateShortcut "$SMPROGRAMS\${APP_NAME}\${APP_NAME}.lnk" "$INSTDIR\java-browser.exe" "" "$INSTDIR\java-browser.exe" 0
  CreateShortcut "$SMPROGRAMS\${APP_NAME}\アンインストール.lnk" "$INSTDIR\uninstall.exe"
  CreateShortcut "$DESKTOP\${APP_NAME}.lnk" "$INSTDIR\java-browser.exe" "" "$INSTDIR\java-browser.exe" 0

  WriteRegStr HKCU "${UNINST_KEY}" "DisplayName" "${APP_NAME}"
  WriteRegStr HKCU "${UNINST_KEY}" "DisplayVersion" "${VERSION}"
  WriteRegStr HKCU "${UNINST_KEY}" "InstallLocation" "$INSTDIR"
  WriteRegStr HKCU "${UNINST_KEY}" "DisplayIcon" "$INSTDIR\java-browser.exe"
  WriteRegStr HKCU "${UNINST_KEY}" "UninstallString" '"$INSTDIR\uninstall.exe"'
  WriteRegDWORD HKCU "${UNINST_KEY}" "NoModify" 1
  WriteRegDWORD HKCU "${UNINST_KEY}" "NoRepair" 1
SectionEnd

; 依存関係: JDK 17 以上 (コンパイラ入り)。無ければ取得する。
Section "JDK 17 (必要な場合のみ)" SecJdk
  DetailPrint "JDK 17 以上を確認しています..."
  nsExec::ExecToStack '"$INSTDIR\java-browser.exe" --check-java'
  Pop $0   ; 終了コード
  Pop $1   ; 出力 (見つかった java のパス)
  ${If} $0 == 0
    DetailPrint "使える JDK が見つかりました: $1"
    Return
  ${EndIf}

  DetailPrint "使える JDK が見つかりません。"
  ${IfNot} ${Silent}
    MessageBox MB_YESNO|MB_ICONQUESTION \
      "${APP_NAME} の実行には JDK 17 以上が必要ですが、見つかりませんでした。$\r$\n$\r$\nEclipse Temurin JDK 17 (約 180 MB) をダウンロードして、このアプリ専用に導入しますか?$\r$\n(他のソフトには影響しません。インターネット接続が必要です)" \
      IDYES download IDNO skip
  ${EndIf}
  download:
    InitPluginsDir
    File "/oname=$PLUGINSDIR\install-jdk.ps1" "${SRC}\install-jdk.ps1"
    DetailPrint "JDK をダウンロードして導入します (数分かかることがあります)..."
    nsExec::ExecToLog 'powershell.exe -NoProfile -ExecutionPolicy Bypass -File "$PLUGINSDIR\install-jdk.ps1" -Dest "$INSTDIR\jdk"'
    Pop $0
    ${If} $0 != 0
      ${IfNot} ${Silent}
        MessageBox MB_OK|MB_ICONEXCLAMATION \
          "JDK の導入に失敗しました。$\r$\n$\r$\nhttps://adoptium.net/ から JDK 17 以上を手動でインストールしてください。インストール後は、そのまま ${APP_NAME} を起動できます。"
      ${EndIf}
      DetailPrint "JDK の導入に失敗しました (終了コード $0)。"
    ${EndIf}
    Return
  skip:
    DetailPrint "JDK の導入をスキップしました。JDK 17 以上を別途インストールしてください。"
SectionEnd

Section "Uninstall"
  Delete "$DESKTOP\${APP_NAME}.lnk"
  Delete "$SMPROGRAMS\${APP_NAME}\${APP_NAME}.lnk"
  Delete "$SMPROGRAMS\${APP_NAME}\アンインストール.lnk"
  RMDir "$SMPROGRAMS\${APP_NAME}"

  Delete "$INSTDIR\java-browser.exe"
  Delete "$INSTDIR\LICENSE"
  Delete "$INSTDIR\README.txt"
  Delete "$INSTDIR\uninstall.exe"
  RMDir /r "$INSTDIR\lib"
  RMDir /r "$INSTDIR\problems"
  RMDir /r "$INSTDIR\jdk"
  RMDir "$INSTDIR"   ; 空のときだけ消える

  DeleteRegKey HKCU "${UNINST_KEY}"
SectionEnd
