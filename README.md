# Life OS

Aplicativo Android nativo para organização diária, com foco em simplicidade e baixo consumo de recursos.

## Estado atual
MVP inicial: painel diário e lista de tarefas em memória (os dados ainda não persistem após fechar o app).

## Requisitos
- Android Studio
- JDK 17
- Android SDK 35

## Build
```bash
gradle --no-daemon :app:assembleDebug
```

APK esperado: `app/build/outputs/apk/debug/app-debug.apk`.

## Identificação
- Package: `com.lifeos.app`
- Min SDK: 26 (Android 8.0)
- Target SDK: 35
