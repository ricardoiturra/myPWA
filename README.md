# My Index

My Index guarda sitios web favoritos en Android. Puedes agregar, editar y eliminar favoritos y abrir sus páginas HTTPS en un visor integrado.

## Opciones por favorito

- **Aceptar input** permite usar los enlaces y formularios. Si lo desactivas, puedes dejar el sitio visible como un panel sin interacción.
- **Modo pantalla completa** abre el sitio sin barras y mantiene la pantalla encendida. Pulsa **Atrás** para recuperar los controles.
- **Brillo de pantalla** usa el brillo del sistema o un nivel entre 1 y 100 %. El nivel se aplica a la ventana del visor. Al salir, Android recupera su configuración habitual.

Los favoritos y sus opciones se guardan en el dispositivo. El visor permite solicitar la versión de escritorio del sitio desde su barra de controles.

## Instalar y compilar

Descarga el APK de prueba en [Releases](../../releases/latest). Se requiere Android 6.0 o posterior.

Para compilar se necesita JDK 17, plataforma Android API 35, Build Tools 35.0.1 y `zip`. Configura `JAVA_HOME` y `ANDROID_HOME`, y ejecuta estos comandos desde la raíz del proyecto.

```sh
./build.sh
adb install -r My-Index.apk
```

El script verifica la firma del APK de depuración. La compilación se probó en macOS y el flujo principal se verificó por ADB en Android 14.
