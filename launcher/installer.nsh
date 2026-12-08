; Pagina extra del instalador: "Iniciar Bonth Client con Windows" (marcada por defecto).
; En las actualizaciones silenciosas no se muestra y no se toca lo que el usuario ya eligio.
!include nsDialogs.nsh
!include LogicLib.nsh
!ifndef BUILD_UNINSTALLER
Var BonthAutoCheck
Var BonthAutoState
!endif

!macro customPageAfterChangeDir
  Page custom BonthAutoPageCreate BonthAutoPageLeave
!macroend

!ifndef BUILD_UNINSTALLER
Function BonthAutoPageCreate
  ; Textos en el idioma que se eligio en el instalador (1033 ingles, 1046 portugues de Brasil, el resto espanol)
  StrCpy $R1 "Opciones de inicio"
  StrCpy $R2 "Iniciar Bonth Client con Windows"
  StrCpy $R3 "Asi el launcher se actualiza solo y siempre esta listo. Puedes cambiarlo despues en Ajustes."
  ${If} $LANGUAGE == 1033
    StrCpy $R1 "Startup options"
    StrCpy $R2 "Start Bonth Client with Windows"
    StrCpy $R3 "This way the launcher updates itself and is always ready. You can change it later in Settings."
  ${ElseIf} $LANGUAGE == 1046
    StrCpy $R1 "Opcoes de inicializacao"
    StrCpy $R2 "Iniciar o Bonth Client com o Windows"
    StrCpy $R3 "Assim o launcher se atualiza sozinho e esta sempre pronto. Voce pode mudar depois em Configuracoes."
  ${EndIf}
  GetDlgItem $R0 $HWNDPARENT 1037
  SendMessage $R0 ${WM_SETTEXT} 0 "STR:Bonth Client"
  GetDlgItem $R0 $HWNDPARENT 1038
  SendMessage $R0 ${WM_SETTEXT} 0 "STR:$R1"
  nsDialogs::Create 1018
  Pop $0
  ${If} $0 == error
    Abort
  ${EndIf}
  ${NSD_CreateCheckbox} 0 10u 100% 12u "$R2"
  Pop $BonthAutoCheck
  ${NSD_Check} $BonthAutoCheck
  ${NSD_CreateLabel} 0 28u 100% 24u "$R3"
  Pop $0
  nsDialogs::Show
FunctionEnd

Function BonthAutoPageLeave
  ${NSD_GetState} $BonthAutoCheck $BonthAutoState
FunctionEnd
!endif

!macro customInstall
  ${If} $BonthAutoState == "1"
    WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Run" "BonthClient" '"$INSTDIR\${APP_EXECUTABLE_FILENAME}" --hidden'
  ${ElseIf} $BonthAutoState == "0"
    DeleteRegValue HKCU "Software\Microsoft\Windows\CurrentVersion\Run" "BonthClient"
  ${EndIf}
!macroend

!macro customUnInstall
  ${IfNot} ${isUpdated}
    DeleteRegValue HKCU "Software\Microsoft\Windows\CurrentVersion\Run" "BonthClient"
  ${EndIf}
!macroend
