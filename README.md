# NEXORA

Aplicación Android para compartir de forma **visible y autorizada** la pantalla de un teléfono con otro dispositivo Android cercano.

> Estado: etapa de captura local autorizada. La app ya solicita el consentimiento de MediaProjection y mantiene una notificación de primer plano con acción para detener. Todavía no transmite vídeo a otro teléfono ni realiza emparejamientos reales.

## Decisiones de producto

- Android 8.0 (API 26) como mínimo.
- Interfaz en español, tema oscuro futurista y acento azul eléctrico.
- Dos acciones principales: **Compartir mi pantalla** y **Ver otra pantalla**.
- Conexión local/cercana; no se contempla acceso remoto por Internet en esta primera versión.
- Emparejamiento previsto mediante QR y PIN.
- Solo visualización, sin control remoto del teléfono.
- Toda sesión requiere aceptación explícita en el dispositivo emisor y el consentimiento del permiso de captura de Android.
- La captura se ejecuta en un servicio de primer plano de tipo `mediaProjection`, con notificación persistente y acción para detener.
- Indicador visible y notificación del sistema mientras se comparte.
- La transmisión se puede detener desde el emisor en cualquier momento.
- Audio opcional y sujeto a permisos del sistema.
- Grabación desactivada por defecto y, si se incorpora, requerirá autorización visible de ambas partes.

## Tecnología prevista

- Kotlin + Jetpack Compose para Android.
- Android MediaProjection para captura con consentimiento del sistema.
- WebRTC como candidato para transporte de audio/vídeo en tiempo real.
- Descubrimiento local mediante APIs Android compatibles; la elección final se validará en dispositivos reales, especialmente en Android 8 y teléfonos sin Google Play Services.

## Etapas

1. Base Android, identidad visual, navegación y preferencias locales.
2. Consentimiento MediaProjection y servicio de captura visible con opción de detener (implementación inicial; pendiente de prueba en dispositivo).
3. Descubrimiento local y emparejamiento mediante QR/PIN.
4. Transporte de vídeo local, adaptación de calidad y audio opcional.
5. Historial, ajustes, accesibilidad, pruebas y APK de depuración.

## Compilar

Abrir el proyecto en Android Studio con JDK 17 y Android SDK 35, o ejecutar:

```bash
gradle assembleDebug
```

El APK de depuración, cuando la compilación esté disponible, se genera en `app/build/outputs/apk/debug/app-debug.apk`.

## Seguridad y privacidad

NEXORA no debe iniciar capturas en secreto, ocultar indicadores del sistema ni permitir conexiones sin aceptación. El historial previsto guarda metadatos de sesión, no grabaciones. No se deben incluir contraseñas, PIN reales ni claves en el repositorio.
