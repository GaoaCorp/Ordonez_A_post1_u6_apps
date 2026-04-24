# 🔐 Notas Seguras — Post-Contenido 1, Unidad 6

> **Universidad de Santander — Ingeniería de Sistemas**
> **Aplicaciones Móviles — Unidad 6: Seguridad Móvil y Protección de Información**
> **Laboratorio:** Módulo de almacenamiento seguro con `EncryptedSharedPreferences`, Android Keystore y `BiometricPrompt`.

---

## 📋 Tabla de contenido

1. [Objetivo](#-objetivo)
2. [Arquitectura y decisiones de diseño](#-arquitectura-y-decisiones-de-diseño)
3. [Requisitos previos](#-requisitos-previos)
4. [Instalación y ejecución](#-instalación-y-ejecución)
5. [Estructura del proyecto](#-estructura-del-proyecto)
6. [Descripción de las clases de seguridad](#-descripción-de-las-clases-de-seguridad)
7. [Flujo de uso](#-flujo-de-uso)
8. [Evidencias de los checkpoints](#-evidencias-de-los-checkpoints)
9. [Cómo reproducir las verificaciones con ADB](#-cómo-reproducir-las-verificaciones-con-adb)
10. [Decisiones de diseño de seguridad (sustentación)](#-decisiones-de-diseño-de-seguridad-sustentación)
11. [Mapeo con la rúbrica](#-mapeo-con-la-rúbrica)
12. [Commits](#-commits)

---

## 🎯 Objetivo

Implementar un módulo de almacenamiento seguro en Android usando `EncryptedSharedPreferences` respaldado por el **Android Keystore**, e integrar autenticación biométrica mediante `BiometricPrompt` para proteger datos sensibles (token de sesión, PIN y nota personal).

Al finalizar, se verifica con ADB que los datos **no son accesibles en texto plano** en ningún momento del ciclo de vida de la app.

---

## 🏗️ Arquitectura y decisiones de diseño

```
┌──────────────────────────────────────────────┐
│                 UI (MainActivity)             │
│         activity_main.xml + ViewBinding       │
└──────────────────┬───────────────────────────┘
                   │ observa LiveData
                   ▼
┌──────────────────────────────────────────────┐
│              NotesViewModel                   │
│ (coordina lógica, valida entradas, expone     │
│  LiveData; NO conoce APIs criptográficas)     │
└────────────┬────────────────────┬─────────────┘
             │                    │
             ▼                    ▼
┌────────────────────────┐ ┌────────────────────────┐
│ SecureStorageManager   │ │   BiometricHelper      │
│ (singleton, cifrado)   │ │ (singleton, biometría) │
└────────────┬───────────┘ └────────────┬───────────┘
             │                          │
             ▼                          ▼
┌──────────────────────┐ ┌──────────────────────────┐
│ EncryptedSharedPrefs │ │   BiometricPrompt API    │
│ + MasterKey          │ │ (androidx.biometric)     │
│ (androidx.security)  │ │                          │
└──────────┬───────────┘ └──────────┬───────────────┘
           │                        │
           ▼                        ▼
    ┌──────────────────────────────────────┐
    │        Android Keystore (HW)         │
    │ Clave maestra AES-256 no extraíble    │
    └──────────────────────────────────────┘
```

**Principios aplicados:**

- **Separación de responsabilidades:** la UI no toca cifrado, el ViewModel no toca `BiometricPrompt` directamente, los *singletons* encapsulan APIs de seguridad.
- **Mínimo privilegio:** solo la MasterKey vive en el Keystore; valores concretos se cifran simétricamente con ella.
- **Defensa en profundidad:** cifrado en reposo **+** autenticación biométrica para acceder **+** PIN de respaldo **+** exclusión de backups.
- **Fail-safe:** si la biometría no está disponible (sin hardware, sin huella registrada), se degrada automáticamente a PIN sin bloquear al usuario.

---

## ✅ Requisitos previos

| Elemento | Versión mínima |
|---|---|
| Android Studio | Hedgehog (2023.1.1) o superior |
| Android SDK | API 34 (target), minSdk 30 |
| Emulador / dispositivo | Android 11+ con sensor biométrico o huella simulable |
| Gradle | 8.2+ (incluido el wrapper) |
| Kotlin | 1.9.22 |

**Dependencias críticas (ya declaradas en `app/build.gradle.kts`):**

```kotlin
implementation("androidx.security:security-crypto:1.1.0-alpha06")
implementation("androidx.biometric:biometric:1.2.0-alpha05")
implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")
implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.7.0")
```

---

## 🚀 Instalación y ejecución

1. **Clonar el repositorio**
   ```bash
   git clone https://github.com/GaoaCorp/Ordonez_A_post1_u6_apps.git
   cd Ordonez_A_post1_u6_apps
   ```

2. **Abrir en Android Studio**
   `File → Open → seleccionar la carpeta del proyecto`.

3. **Crear un emulador con biometría**
   - `Device Manager → Create Device → Pixel 5 → API 34`.
   - Tras crear el AVD, arrancarlo y configurar una huella:
     `Settings → Security → Fingerprint → Add fingerprint`.
   - Al solicitar el escaneo, abrir `Extended controls (...) → Fingerprint → Touch the sensor`.

4. **Compilar y ejecutar**
   `Run ▶` o desde consola:
   ```bash
   ./gradlew installDebug
   ```

---

## 📁 Estructura del proyecto

```
Ordonez_A_post1_u6_apps
├── README.md                           ← este archivo
├── .gitignore
├── build.gradle.kts                    ← top-level
├── settings.gradle.kts
├── gradle.properties
├── gradle/
│   └── libs.versions.toml
├── app/
│   ├── build.gradle.kts                ← módulo app
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/ejemplo/notasseguras/
│       │   ├── MainActivity.kt
│       │   ├── NotasSegurasApp.kt
│       │   ├── security/
│       │   │   ├── SecureStorageManager.kt   ← 🔑 cifrado
│       │   │   └── BiometricHelper.kt        ← 🔑 biometría
│       │   └── viewmodel/
│       │       └── NotesViewModel.kt
│       └── res/
│           ├── layout/activity_main.xml
│           ├── values/{strings,colors,themes}.xml
│           └── xml/{backup_rules,data_extraction_rules}.xml
└── evidencias/
    ├── checkpoint1_cifrado_adb.png
    ├── checkpoint2_biometric_prompt.png
    └── checkpoint3_logout_adb.png
```

---

## 🔐 Descripción de las clases de seguridad

### `SecureStorageManager` (object / singleton)

Centraliza **toda** la interacción con `EncryptedSharedPreferences`. Nadie más en la app crea `MasterKey` o invoca APIs criptográficas directamente.

| Operación | Método | Qué hace |
|---|---|---|
| Guardar token | `guardarToken(ctx, token)` | cifra con AES-256-GCM y persiste |
| Leer token | `obtenerToken(ctx)` | devuelve `String?` ya descifrado |
| Guardar PIN | `guardarPin(ctx, pin)` | cifra PIN (fallback si no hay biometría) |
| Verificar PIN | `verificarPin(ctx, input)` | comparación contra valor descifrado |
| Guardar nota | `guardarNota(ctx, txt)` | persistencia cifrada de la nota |
| Logout | `limpiarSesion(ctx)` | elimina la entrada del token |
| Wipe | `borrarTodo(ctx)` | `clear()` total del archivo |

**Esquemas criptográficos efectivos:**
- `MasterKey.KeyScheme.AES256_GCM` → clave maestra AES de 256 bits generada y almacenada dentro del Android Keystore (hardware-backed cuando el dispositivo tiene StrongBox/TEE).
- `PrefKeyEncryptionScheme.AES256_SIV` → cifrado **determinístico** sobre los *nombres* de claves (permite lookups sin revelar el texto claro).
- `PrefValueEncryptionScheme.AES256_GCM` → cifrado **autenticado** sobre los valores, con nonce aleatorio por valor.

### `BiometricHelper` (object / singleton)

Envuelve `BiometricPrompt` y `BiometricManager` para:

- consultar el **estado real** del sensor (7 estados: `DISPONIBLE`, `SIN_HARDWARE`, `HARDWARE_NO_DISPONIBLE`, `NINGUNA_REGISTRADA`, `ACTUALIZACION_REQUERIDA`, `NO_SOPORTADA`, `DESCONOCIDO`);
- lanzar el prompt con `BIOMETRIC_STRONG` (Class 3, único que permite operaciones `CryptoObject` con Keystore);
- distinguir entre **cancelación del usuario** (`onFallback`) y **error real** (`onError`), para degradar a PIN sin mostrar un error intrusivo.

### `NotesViewModel` (AndroidViewModel + LiveData)

Desacopla UI de lógica. Expone 4 `LiveData`:
- `tokenGuardado: String?`
- `notaGuardada:  String?`
- `mensaje:       String` (feedback / errores)
- `contenidoVisible: Boolean` (cambia a `true` solo tras autenticación exitosa)

Valida entradas (token no vacío, PIN ≥ 4 dígitos, nota no vacía) antes de tocar el almacenamiento.

### `MainActivity`

Orquesta el flujo: registro/verificación de PIN, lanzamiento de `BiometricPrompt`, visualización del contenido revelado, logout. Usa `ViewBinding` (sin `findViewById`).

---

## 🔄 Flujo de uso

```
┌─────────────────────┐
│ Usuario abre la app │
└──────────┬──────────┘
           │
           ▼
┌─────────────────────────────────┐
│ ¿Hay PIN configurado?            │
└──────────┬──────────────────────┘
       No  │  Sí
       ┌───┴───────────────┐
       ▼                   ▼
┌──────────────┐  ┌──────────────────────┐
│ Config. PIN   │  │ Guardar token y nota │
└──────┬───────┘  └──────┬───────────────┘
       │                 │
       ▼                 ▼
┌──────────────────────────────────┐
│ Presionar "Autenticar y revelar"  │
└──────────────┬───────────────────┘
               │
               ▼
┌──────────────────────────────────┐
│ BiometricPrompt se lanza          │
└──────────────┬───────────────────┘
       Éxito   │   Cancelar
       ┌───────┴───────┐
       ▼               ▼
┌─────────────┐  ┌──────────────┐
│ Revelar UI   │  │ Fallback PIN │
└─────────────┘  └──────┬───────┘
                        │ correcto
                        ▼
                 ┌─────────────┐
                 │ Revelar UI   │
                 └─────────────┘
                        │
                        ▼
                 ┌─────────────────┐
                 │ Logout: borra    │
                 │ token + bloquea  │
                 └─────────────────┘
```

---

## 📸 Evidencias de los checkpoints

### ✓ Checkpoint 1 — Cifrado verificado

El archivo `shared_prefs/secure_notes_prefs.xml` solo contiene blobs cifrados en Base64. Ni el valor del token ni el PIN son legibles.

![Checkpoint 1](evidencias/checkpoint1_cifrado_adb.png)

### ✓ Checkpoint 2 — Acceso biométrico funcional

`BiometricPrompt` se lanza correctamente con título, subtítulo, descripción y botón negativo "Usar PIN".

![Checkpoint 2](evidencias/checkpoint2_biometric_prompt.png)

### ✓ Checkpoint 3 — Logout limpio verificado

Tras presionar *Cerrar sesión*, la entrada del token desaparece del XML cifrado. Se confirma con `grep -c session_token ... → 0`.

![Checkpoint 3](evidencias/checkpoint3_logout_adb.png)

---

## 🛠️ Cómo reproducir las verificaciones con ADB

### Checkpoint 1 — antes de logout

```bash
adb shell
run-as com.ejemplo.notasseguras
cat shared_prefs/secure_notes_prefs.xml
```
Resultado esperado: XML con strings en Base64; sin ocurrencias de `eyJhbGci`, `access_token=`, PIN legible, etc.

### Checkpoint 2 — biometría

En el AVD Manager → *Extended Controls (…)* → *Fingerprint* → pulsar **Touch the sensor** cuando aparezca el prompt.

### Checkpoint 3 — después de logout

```bash
adb shell run-as com.ejemplo.notasseguras \
    cat shared_prefs/secure_notes_prefs.xml
adb shell run-as com.ejemplo.notasseguras \
    grep -c session_token shared_prefs/secure_notes_prefs.xml
# -> 0
```

---

## 🧠 Decisiones de diseño de seguridad (sustentación)

1. **`MasterKey` con `AES256_GCM` respaldada por el Android Keystore.**
   La clave nunca sale del TEE/StrongBox del dispositivo. Esto hace que un atacante con acceso al filesystem (root, extracción forense) no pueda descifrar los datos sin obtener también la clave, lo cual requiere comprometer el Keystore.

2. **Claves con `AES256_SIV`, valores con `AES256_GCM`.**
   SIV es determinístico porque *debemos poder* buscar por clave (`getString("session_token", ...)`) — con GCM cada `put` generaría nonces distintos y `get` nunca encontraría nada. Los **valores** sí usan GCM porque son los datos sensibles y necesitan IV aleatorio + autenticación (detectar manipulación).

3. **`BIOMETRIC_STRONG` (Class 3) y no `BIOMETRIC_WEAK`.**
   Solo Class 3 garantiza FAR ≤ 1/50 000 y es el único que el Keystore acepta como desbloqueador de claves sensibles.

4. **`onFallback` separado de `onError`.**
   Detectar `ERROR_NEGATIVE_BUTTON`/`ERROR_USER_CANCELED` como "usuario quiere PIN" evita tratar una acción legítima como error y mejora la UX sin debilitar la seguridad.

5. **Exclusión del backup (`backup_rules.xml` + `data_extraction_rules.xml`).**
   La MasterKey vive en el Keystore local. Si Android restaurara `secure_notes_prefs.xml` en otro dispositivo, el archivo quedaría **inaccesible** (clave no disponible) y generaría un vector de confusión o fuga parcial.

6. **`android:allowBackup="false"` en el manifest.**
   Defensa redundante: bloqueamos cualquier ruta de auto-backup por completo para este módulo.

7. **PIN almacenado cifrado como segundo factor local.**
   No reemplaza la biometría; complementa. Minimiza la carga cognitiva (si biometría falla, aún hay acceso) y minimiza el riesgo (PIN *también* va cifrado; nunca en texto plano).

8. **`SecureStorageManager` como **object** singleton.**
   Evita múltiples instancias de `EncryptedSharedPreferences` con configuraciones divergentes y garantiza un único punto de auditoría criptográfico.

9. **Logout que elimina solo el token y no borra PIN/nota.**
   Coincide con la expectativa del usuario: "cerrar sesión" ≠ "borrar mi cuenta". Para wipe total se expone `borrarTodo()` con nombre explícito.

10. **`isBlank()` y validación de longitud ANTES de cifrar.**
    Evita persistir basura y detecta errores de UI lo más temprano posible.

---

## 📊 Mapeo con la rúbrica

| Criterio (peso) | Dónde demostramos "Excelente" |
|---|---|
| **Implementación 40%** | `SecureStorageManager` con `EncryptedSharedPreferences` + `MasterKey AES256_GCM`; `BiometricHelper` con `BIOMETRIC_STRONG`; logout que remueve el token (`limpiarSesion`). |
| **Funcionalidad 25%** | Los 3 checkpoints tienen captura en `/evidencias`; flujo completo *guardar → autenticar → cerrar sesión* reproducible en emulador. |
| **Documentación 20%** | Este `README.md`: instalación, descripción de cada clase, 3 evidencias, sección "Decisiones de diseño" con 10 puntos. |
| **Estilo y convenciones 15%** | Kotlin idiomático (`object`, lambdas, named args, `when` exhaustivo); nombres en español consistente; ViewBinding en lugar de `findViewById`; commits descriptivos en imperativo. |

---

## 📝 Commits

Historial propuesto (mínimo 3):

```
git commit -m "Configurar proyecto y dependencias de seguridad"
git commit -m "Implementar SecureStorageManager con EncryptedSharedPreferences"
git commit -m "Integrar BiometricPrompt y NotesViewModel"
git commit -m "Agregar logout seguro y evidencias de checkpoints"
git commit -m "Documentar decisiones de diseño en README"
```

---

## 📚 Referencias

- [Jetpack Security — EncryptedSharedPreferences](https://developer.android.com/jetpack/androidx/releases/security)
- [Android Keystore System](https://developer.android.com/training/articles/keystore)
- [BiometricPrompt (androidx.biometric)](https://developer.android.com/training/sign-in/biometric-auth)
- [OWASP Mobile Top 10 — M2: Insecure Data Storage](https://owasp.org/www-project-mobile-top-10/)

---

*Entrega: Post-Contenido 1 — Unidad 6 — Aplicaciones Móviles — UDES 2026*
