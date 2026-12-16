# Backend de RectaBags

| Recurso | Enlace |
|---|---|
| **Backend (este repositorio)** | https://github.com/fabcornejom/rectabags_backend |
| **Frontend (React)** | https://github.com/AcxelGonzalez/Rectabagsweb-React |
| **Swagger** | `http://localhost:8080/swagger-ui/index.html` |

Requiere Java 17 o compatible, PostgreSQL y una base `rectabags` con su usuario configurado.

## Configuración local

La aplicación necesita `DB_PASSWORD` y `JWT_SECRET`. No tienen valores compartidos por defecto.
Proporcionarlos mediante variables de entorno o copiar
`config/application-local.properties.example` como `config/application-local.properties`
y definir allí ambas propiedades. Ese archivo particular está ignorado por Git.

Para generar una clave JWT aleatoria en PowerShell:

```powershell
[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(48))
```

Guardar el resultado como `JWT_SECRET` en la configuración particular, sin publicarlo.
`DB_PASSWORD` debe coincidir con la contraseña propia de PostgreSQL.
Revisar también URL y usuario de la base en `src/main/resources/application.properties`.

Desde esta carpeta, ejecutar `./mvnw.cmd spring-boot:run` y abrir
`http://localhost:8080/swagger-ui/index.html`.

Si la base se creó con la versión que exigía ubicación al registrarse,
ejecutar en esa base `sql/migraciones/20261127_usuario_ubicacion_opcional.sql`
desde pgAdmin o psql. La migración permite omitir región, comuna y dirección,
como el registro actual, sin borrar datos ni ampliar columnas. En bases nuevas,
las entidades ya definen estos campos como opcionales.

Para actualizar los máximos de bases anteriores al instructivo, ejecutar
`sql/migraciones/20261127_limites_instructivo.sql`: descripción de producto
hasta 500 caracteres, apellido de usuario/boleta hasta 100 y dirección hasta
300. Las ampliaciones conservan los datos y región/comuna siguen en 30.

## Conexión con React y CORS

Los orígenes permitidos por defecto son `http://localhost:5173` (desarrollo)
y `http://localhost:4173` (vista previa). Se pueden sustituir mediante
`CORS_ALLOWED_ORIGINS`, como variable de entorno o en
`config/application-local.properties`:

```properties
CORS_ALLOWED_ORIGINS=http://localhost:5173,http://localhost:4173
```

La lista sustituye los valores predeterminados; no se añade a ellos. Usar
orígenes exactos, separados por comas, con protocolo y puerto cuando corresponda,
sin rutas ni barra final. `localhost` y `127.0.0.1` son orígenes distintos.
No usar `*`: incluir únicamente las direcciones del frontend que se autoricen.
Reiniciar Spring Boot después de cambiar esta configuración.

En React, `VITE_API_URL` debe apuntar a la dirección del backend incluyendo
`/api/v1`; por defecto es `http://localhost:8080/api/v1`. CORS controla qué
orígenes pueden hacer llamadas desde el navegador; las operaciones protegidas
siguen exigiendo JWT y los roles correspondientes.

Para comprobar la integración local, mantener este backend encendido y ejecutar
en React `npm run dev`, o bien `npm run build` seguido de `npm run preview`.
Abrir la dirección indicada por Vite. Si un puerto está ocupado y Vite elige otro,
liberarlo o autorizar explícitamente el nuevo origen. Para comprobar los puertos
previstos sin sustituciones automáticas, usar `npm run dev -- --port 5173 --strictPort`
o `npm run preview -- --port 4173 --strictPort`.

## Fecha de nacimiento opcional

Registro, alta y edición administrativa y `/usuarios/me` aceptan y devuelven
`fechaNacimiento` como fecha `AAAA-MM-DD`, sin hora. Es opcional: `null` permite
dejarla vacía o borrarla al editar. Las actualizaciones son PUT; omitir el campo
también equivale a `null`. Se rechazan fechas futuras respecto del día de
`America/Santiago`; no se exige una edad mínima. El login incluye el dato dentro
de `usuario`, y la ubicación de la cuenta continúa siendo opcional.

La columna `usuario.fecha_nacimiento` es `DATE` y admite NULL. Para una base
anterior se incluye `sql/migraciones/20261129_usuario_fecha_nacimiento.sql`;
es idempotente y no inventa fechas para los usuarios existentes. La configuración
local `ddl-auto=update` también crea la columna al iniciar esta versión.

## Pruebas

El backend cuenta con pruebas automatizadas utilizando JUnit y Mockito,
que permiten verificar la lógica de negocio, autenticación, seguridad,
controladores y persistencia de datos.

Las pruebas se encuentran en `src/test/java/com/rectabags/backend/`
y sus dependencias están configuradas en `pom.xml`.

### Ejecutar todas las pruebas

**Windows:**

```powershell
.\mvnw.cmd test
```

**Linux:**

```bash
./mvnw test
```

En Linux, si el archivo no tiene permisos de ejecución:

```bash
chmod +x mvnw
```

### Ejecutar pruebas individuales

| Prueba | Windows | Linux |
|---|---|---|
| JWT | `.\mvnw.cmd test "-Dtest=JwtUtilTest"` | `./mvnw test -Dtest=JwtUtilTest` |
| Autenticación | `.\mvnw.cmd test "-Dtest=AuthServiceTest"` | `./mvnw test -Dtest=AuthServiceTest` |
| CORS | `.\mvnw.cmd test "-Dtest=CorsHttpTest"` | `./mvnw test -Dtest=CorsHttpTest` |
| Configuración CORS | `.\mvnw.cmd test "-Dtest=CorsConfiguracionTest"` | `./mvnw test -Dtest=CorsConfiguracionTest` |
| Productos | `.\mvnw.cmd test "-Dtest=ProductoServiceTest"` | `./mvnw test -Dtest=ProductoServiceTest` |
| Categorías | `.\mvnw.cmd test "-Dtest=CategoriaServiceTest"` | `./mvnw test -Dtest=CategoriaServiceTest` |
| Usuarios | `.\mvnw.cmd test "-Dtest=UsuarioServiceTest"` | `./mvnw test -Dtest=UsuarioServiceTest` |
| Boletas | `.\mvnw.cmd test "-Dtest=BoletaServiceTest"` | `./mvnw test -Dtest=BoletaServiceTest` |
| Reportes | `.\mvnw.cmd test "-Dtest=ReporteServiceTest"` | `./mvnw test -Dtest=ReporteServiceTest` |

### Ejecutar una prueba específica

También es posible ejecutar un método de prueba dentro de una clase.
Por ejemplo, comprobar que un token JWT vencido sea rechazado.

**Windows:**

```powershell
.\mvnw.cmd test "-Dtest=JwtUtilTest#tokenVencido_esRechazado"
```

**Linux:**

```bash
./mvnw test -Dtest=JwtUtilTest#tokenVencido_esRechazado
```

### Resultados de las pruebas

Al finalizar la ejecución, Maven muestra un resumen en la terminal:

- `Tests run`: cantidad de pruebas ejecutadas.
- `Failures`: pruebas que no obtuvieron el resultado esperado.
- `Errors`: errores ocurridos durante la ejecución.
- `Skipped`: pruebas omitidas.
- `BUILD SUCCESS`: ejecución completada correctamente.
- `BUILD FAILURE`: ejecución finalizada con errores.

Los informes detallados se generan en `target/surefire-reports/`.

Actualmente, el backend no tiene configurada una herramienta de medición
de cobertura de código como JaCoCo.

Si una credencial estuvo versionada, retirarla del archivo actual no la elimina
del historial: debe renovarse. Cambiar la clave JWT invalida los tokens anteriores
y exige iniciar sesión nuevamente. No modificar el historial compartido sin coordinar al equipo.
