# USB Charge Guard

App Android (Kotlin) que evita el diálogo **"Ninguna aplicación instalada funciona
con este accesorio USB"** que aparece al conectar el coche y mantiene el puerto
USB en **modo solo carga**, con Android Auto desactivado.

## El problema

Cuando el coche hace el handshake AOA (Android Open Accessory) y anuncia
`model=Android Auto`, el sistema busca una actividad que atienda
`android.hardware.usb.action.USB_ACCESSORY_ATTACHED`. Si no encuentra ninguna,
SystemUI muestra ese diálogo (ver `UsbProfileGroupSettingsManager#resolveActivity`).

## La solución

1. `AccessorySinkActivity` declara ese intent-filter con un filtro
   `usb-accessory` que acepta cualquier accesorio (`.*`). El sistema la considera
   el handler y **nunca muestra el diálogo**.
2. Nada más recibir el accesorio, pide a **Shizuku** ejecutar
   `svc usb setFunctions` (equivalente a "No transferencia de datos") y se cierra
   sin dibujar nada.
3. `BootReceiver` reaplica el modo carga tras un reinicio si Shizuku está activo.

## Requisitos

- **Shizuku** instalado y su servicio activo (vía ADB o root).
- Conceder el permiso de Shizuku a esta app (botón en la pantalla principal).

## Compilar

```bash
./gradlew assembleRelease
```

La APK queda en `app/build/outputs/apk/release/`.

## Firma (CI)

El workflow `.github/workflows/build.yml` firma la APK con el keystore guardado
en secretos del repositorio. Secretos necesarios:

| Secreto                   | Contenido                                   |
| ------------------------- | ------------------------------------------- |
| `SIGNING_KEYSTORE_BASE64` | El archivo `release.jks` codificado en base64 |
| `SIGNING_STORE_PASSWORD`  | Contraseña del keystore                     |
| `SIGNING_KEY_ALIAS`       | Alias de la clave (p. ej. `usbchargeguard`)  |
| `SIGNING_KEY_PASSWORD`    | Contraseña de la clave                      |

Si los secretos no están definidos, la build local usa el keystore de debug.

## Uso rápido con ADB (sin la app)

```bash
adb shell pm disable-user --user 0 com.google.android.projection.gearhead
adb shell svc usb setFunctions
```

## Licencia

Apache-2.0
