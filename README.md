# NEXORA

Aplicación Android para compartir de forma **visible y autorizada** la pantalla de un teléfono con otro dispositivo Android cercano.

> Estado: captura local autorizada y núcleo inicial de descubrimiento/emparejamiento Wi-Fi añadidos. La interfaz ya permite activar el teléfono emisor, mostrar un PIN temporal, buscar otros NEXORA en la misma Wi-Fi, introducir el PIN y aceptar/rechazar solicitudes. La lista también elimina los dispositivos cuando Android NSD informa que dejaron de anunciarse y descarta resultados de resolución tardíos para evitar que reaparezcan. El proyecto ya incluye una integración inicial de señalización TCP y vídeo WebRTC. La transmisión real, la captura y el cierre de sesión aún requieren pruebas en dos dispositivos físicos.

## Decisiones de producto

- Android 8.0 (API 26) como mínimo.
- Interfaz en español, tema oscuro futurista y acento azul eléctrico.
- Dos acciones principales: **Compartir mi pantalla** y **Ver otra pantalla**.
- Conexión local/cercana; no se contempla acceso remoto por Internet en esta primera versión.
- Emparejamiento previsto mediante QR y PIN.
- Solo visualización, sin control remoto del teléfono. El visor incluye un control manual «Desconectar» y una animación de cierre.
- Toda sesión requiere aceptación explícita en el dispositivo emisor y el consentimiento del permiso de captura de Android.
- La captura se ejecuta en un servicio de primer plano de tipo `mediaProjection`, con notificación persistente y acción para detener.
- Indicador visible y notificación del sistema mientras se comparte.
- La transmisión se puede detener desde el emisor en cualquier momento.
- Audio opcional y sujeto a permisos del sistema.
- Grabación desactivada por defecto y, si se incorpora, requerirá autorización visible de ambas partes.

## Tecnología prevista

- Kotlin + Jetpack Compose para Android.
- Android MediaProjection para captura con consentimiento del sistema.
- WebRTC para transporte inicial de vídeo en tiempo real; la conectividad efectiva debe validarse en dos teléfonos.
- Descubrimiento local por Android NSD (DNS-SD/mDNS) y sockets TCP para la primera fase en una misma red Wi-Fi. La compatibilidad real debe probarse en Android 8–15 y distintos routers; Wi-Fi Direct queda como fase posterior.

## Etapas

1. Base Android, identidad visual, navegación y preferencias locales.
2. Consentimiento MediaProjection y servicio de captura visible con opción de detener (implementación inicial; pendiente de prueba en dispositivo).
3. Integración inicial en la interfaz: anunciar el teléfono emisor por DNS-SD/mDNS, buscar dispositivos, introducir PIN de seis dígitos y aceptar/rechazar solicitudes. La compilación Android y las pruebas unitarias se ejecutan en GitHub Actions. El proyecto incluye señalización local y una sesión WebRTC para vídeo; todavía requiere validación física entre dos teléfonos y en distintas redes. El emparejamiento por QR sigue pendiente.
4. Validar la transmisión WebRTC entre dos teléfonos; después, añadir adaptación de calidad y audio opcional.
5. Historial, ajustes, accesibilidad, pruebas y APK de depuración.

## Compilar

Abrir el proyecto en Android Studio con JDK 17 y Android SDK 35, o ejecutar:

```bash
gradle assembleDebug
```

El APK de depuración, cuando la compilación esté disponible, se genera en `app/build/outputs/apk/debug/app-debug.apk`.

## Seguridad y privacidad

NEXORA no debe iniciar capturas en secreto, ocultar indicadores del sistema ni permitir conexiones sin aceptación. El historial previsto guarda metadatos de sesión, no grabaciones. No se deben incluir contraseñas, PIN reales ni claves en el repositorio.
