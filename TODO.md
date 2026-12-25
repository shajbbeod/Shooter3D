# TODO — NEXORA

## Descubrimiento local

- [x] Anunciar el emisor mediante Android NSD y mostrar un PIN temporal.
- [x] Buscar dispositivos NEXORA en la misma red Wi-Fi.
- [x] Solicitar emparejamiento mediante PIN de seis dígitos y requerir aceptación explícita.
- [x] Retirar de la lista los dispositivos cuando NSD informa que su servicio desapareció.
- [x] Ignorar resultados de resolución NSD que llegan después de perder el servicio (con prueba unitaria).
- [ ] Probar descubrimiento, emparejamiento, transmisión y desaparición de dispositivos en dos teléfonos Android y diferentes routers.
- [ ] Añadir emparejamiento por QR.

## Transmisión

- [x] Integrar captura autorizada, señalización TCP local y transporte de vídeo WebRTC (pendiente de validación física entre teléfonos).
- [ ] Añadir controles de calidad y audio opcional.

## Validación y entrega

- [x] Añadir control manual «Desconectar» en el visor y reutilizar la animación de cierre.
- [x] Ejecutar la inicialización y liberación de `SurfaceViewRenderer` en el hilo principal de Android para evitar `Not on main thread!`.
- [ ] Probar captura MediaProjection, transmisión WebRTC, desconexión manual/automática y detención desde la notificación en dispositivos físicos.
- [ ] Verificar Android 8–15 y documentar compatibilidad.
- [ ] Preparar APK de depuración después de las pruebas físicas.

> Una tarea solo se marca como terminada cuando existe implementación y una validación apropiada. La compilación CI no sustituye las pruebas entre dispositivos.

- [x] Iniciar automáticamente el permiso de captura Android después de aceptar el emparejamiento.
- [ ] Validar emparejamiento, permiso de captura y vídeo en dos teléfonos físicos.

- [x] Configurar servidor STUN para ayudar a negociar rutas ICE y tolerar estados DISCONNECTED transitorios.
- [ ] Verificar negociación ICE, recepción de pista de vídeo y visualización continua en dos teléfonos reales.
