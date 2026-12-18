# Life OS — Android 0.3.1

Aplicativo Android nativo em Kotlin + Jetpack Compose, com interface escura e armazenamento local.

## Recursos
- Painel diário e tarefas: criar, concluir e excluir.
- Hábitos com marcação diária.
- Matérias e sessões de estudo com duração.
- Registro de treinos.
- Estatísticas calculadas a partir dos dados locais.
- Lembretes pontuais com AlarmManager inexacto.
- Reagendamento de lembretes após reinicialização.
- Ícone adaptativo e ícone vetorial de notificação.

## Baixo consumo
Room/SQLite mantém os dados no aparelho. O aplicativo não usa serviço em primeiro plano nem processo permanente. Alarmes são pontuais e podem atrasar devido às políticas de economia de bateria do Android.

## Compilação
Requisitos: JDK 17, Android SDK Platform 35 e Gradle 8.11.1.

```bash
gradle --no-daemon :app:assembleDebug
```

APK debug: `app/build/outputs/apk/debug/app-debug.apk`.

Package: `com.lifeos.app` · Min SDK 26 · Target SDK 35.
