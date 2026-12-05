# Asistente de la academia · App Android + n8n + IA

App Android para las familias y los alumnos de un centro de estudios, con **n8n como backend**: no hay servidor programado a mano. Los mensajes llegan a n8n por webhook, **una IA (Google Gemini) los clasifica y redacta una respuesta**, y el profesor la revisa, la edita y la envía desde la propia app. Por defecto funciona en **modo prueba**: las respuestas por email se registran, pero no se envían de verdad.

| Familias | Profesor |
|---|---|
| ![Inicio](docs/1-inicio.png) | ![Detalle](docs/3-detalle-profesor.png) |
| ![Enviado](docs/2-falta-enviada.png) | ![Bandeja](docs/4-bandeja-respondidos.png) |

## Cómo funciona

```mermaid
flowchart LR
    A[App Android] -- POST /webhook/academia/mensajes<br/>cabecera X-App-Clave --> W1[n8n: Recibir mensajes]
    W1 --> V{¿Clave y datos<br/>válidos?}
    V -- no --> E[401 / 400]
    V -- sí --> G{¿Hay clave<br/>de Gemini?}
    G -- sí --> IA[Gemini: categoría, urgencia,<br/>resumen, respuesta]
    IA -- falla --> R[Plan B: reglas<br/>de palabras clave]
    G -- no --> R
    IA --> REG[(mensajes.jsonl)]
    R --> REG
    REG --> A
    P[App · Zona profesor] -- GET /webhook/academia/bandeja<br/>cabecera X-Profesor-Clave --> W2[n8n: Bandeja] --> REG
    P -- POST /webhook/academia/responder --> W3[n8n: Enviar respuesta] --> RES[(respuestas.jsonl)]
    W2 --> RES
```

**Flujo 1 · Recibir mensajes** ([`n8n/1-recibir-mensajes.json`](n8n/1-recibir-mensajes.json))
1. **Webhook:** la app envía tipo, nombre, contacto, alumno y mensaje.
2. **Comprobación de la clave de la app**, para que nadie de fuera pueda meter mensajes falsos. Si falla, responde 401.
3. **Validación de los datos.** Si falta algo, responde 400 con el motivo, que la app muestra tal cual.
4. **Clasificación con Gemini, usando salida estructurada:** se le pasa un esquema JSON, así que siempre devuelve los mismos campos (categoría, urgencia, resumen, alumno, fecha y respuesta sugerida). Las instrucciones le indican que trate el mensaje **solo como datos** (protección contra *prompt injection*) y que no invente precios ni horarios.
5. **Plan B:** si no hay clave de Gemini, si se agota la cuota o si responde mal, se clasifica con reglas de palabras clave. **El servicio nunca se cae por culpa de la IA.**
6. **Registro** en `mensajes.jsonl` (un JSON por línea), y **respuesta a la app** con la referencia y un texto para la familia, por ejemplo "Hemos anotado la falta de Pablo (jueves)".

**Flujo 2 · Bandeja del profesor** ([`n8n/2-bandeja-profesor.json`](n8n/2-bandeja-profesor.json)): comprueba la clave de profesor, lee los mensajes y las respuestas, y devuelve los más recientes primero, marcando cuáles están **respondidos** o **pendientes**, con el total de pendientes y de urgentes sin responder.

**Flujo 3 · Enviar respuesta** ([`n8n/3-enviar-respuesta.json`](n8n/3-enviar-respuesta.json)):
1. Comprueba la clave de profesor (401) y busca el mensaje original por su referencia (404 si no existe).
2. Decide el canal. Si el contacto es un **email**, n8n envía la respuesta. Si es un **teléfono**, el profesor la manda por WhatsApp desde su móvil y n8n solo la **marca como respondida**. Si se pide un email para un teléfono, responde 400 con el motivo.
3. Guarda la respuesta en `respuestas.jsonl` (canal, modo, destinatario, asunto, texto y hora de Madrid) y confirma a la app.

**Modo prueba (`ACADEMIA_MODO_ENVIO=prueba`, el valor por defecto):** el email no sale. Queda registrado y la app avisa con "Modo prueba: … no se ha enviado de verdad". Para enviarlo de verdad, añade un nodo *Send Email* con tus credenciales SMTP (por ejemplo, una contraseña de aplicación de Gmail) antes de "Registrar en respuestas.jsonl" y pon `ACADEMIA_MODO_ENVIO=real`.

**La IA propone y el profesor decide:** la respuesta nunca se envía sola. El profesor la revisa, puede editarla y la envía con un botón.

## La app Android

Hecha en Java, con Material 3 y ViewBinding, para Android 7 o superior. Está adaptada a pantalla completa (*edge-to-edge*) en Android 15+.

| Pantalla | Qué hace |
|---|---|
| Inicio | Avisar de una falta, pedir información, clase de prueba, otra consulta |
| Formulario | Valida los datos, envía a n8n y muestra la categoría y la respuesta |
| Zona profesor | Pide la clave (no se guarda en el móvil) y muestra la bandeja con colores por categoría, avisos de urgente y estado **Pendiente / ✓ Respondido**. Se recarga al volver de un mensaje |
| Detalle | Mensaje original y respuesta sugerida **editable**. Si el contacto es un email: **Enviar por email** (vía n8n). Si es un teléfono: **Abrir WhatsApp** con el texto escrito y **Marcar respondido**. Una vez respondido, muestra cuándo, por qué canal y el texto enviado |
| Ajustes | Dirección de n8n y clave de la app |

- La red va en segundo plano (`ExecutorService`), y los errores salen en español y claros: sin conexión, clave incorrecta o flujo no publicado.
- Tests unitarios del contrato con n8n en `ApiN8nTest`: qué se envía y cómo se lee la respuesta.

## Puesta en marcha

1. **n8n** (en este ejemplo, el del proyecto [`automatizaciones-n8n`](https://github.com/asciicave-lab/proyectos-fastapi-n8n)). Añade a su `.env`:
   ```
   ACADEMIA_CLAVE_APP=<una clave larga>
   ACADEMIA_CLAVE_PROFESOR=<tu clave de profesor>
   GEMINI_API_KEY=            # opcional: clave gratuita de https://aistudio.google.com
   GEMINI_MODELO=gemini-flash-latest
   ACADEMIA_MODO_ENVIO=prueba   # "real" cuando añadas el nodo Send Email
   ```
   Crea la carpeta `archivos/academia/`, importa y publica los flujos:
   ```powershell
   node --env-file=.env node_modules/n8n/bin/n8n import:workflow --separate --input=<ruta>\n8n
   node --env-file=.env node_modules/n8n/bin/n8n publish:workflow --id=AcademiaMsjWf001
   node --env-file=.env node_modules/n8n/bin/n8n publish:workflow --id=AcademiaBndjWf02
   node --env-file=.env node_modules/n8n/bin/n8n publish:workflow --id=AcademiaRespWf03
   ```
2. **La app:** ábrela en Android Studio (carpeta `android`) o compila con `.\gradlew.bat assembleDebug` (con Java 17 o 21).
3. **Conectarlas:** en el móvil, en *Ajustes*, pon `http://<IP de tu PC>:5678` (la IP se ve con `ipconfig`) y la clave de la app. El móvil tiene que estar en la misma WiFi, y la primera vez Windows pedirá permitir a Node.js en el cortafuegos. En el emulador, la dirección es `http://10.0.2.2:5678`.

## Limitaciones conocidas y siguientes pasos

- **Red local:** n8n corre en el PC de la academia, así que la app solo funciona en la misma WiFi y por HTTP. Para usarla desde casa, n8n tendría que estar en un servidor con HTTPS (y entonces se quitaría la excepción de `network_security_config.xml`).
- **Protección de datos:** en el **plan gratuito de Gemini, Google puede usar los mensajes para mejorar sus productos**. Para mensajes reales de familias (con datos de menores) hay que usar el plan de pago, un modelo local o anonimizar antes de enviar a la IA.
- **El registro es un archivo `.jsonl`:** suficiente para una academia pequeña. El siguiente paso sería una base de datos (n8n se conecta a PostgreSQL o Google Sheets).
- **Avisos al profesor:** se podrían añadir con un nodo de Telegram o de email en n8n, para que las faltas urgentes lleguen al móvil al momento.
