# Sistema Gestor de Base de Datos para el Hospital

Base de datos - 27/1 - 3CM3

## Estructura de ramas

````
├── main - Versiones terminadas y funcionales.
├── dev - Pruebas de nuevas funcionalidades, correcciones, etc.
├── feat/* Ramas que implementan una nueva funcionalidad o modifican alguna ya existente
└── fix/* Ramas dedicadas para resolver un bug o error del sistema.
````

## Estructura del proyecto

````
src/main/java/.../
├── configuration/ - Configuraciones globales
├── persistance/ - Acceso a los datos de la BD
├── presentation/ - Recepción de peticiones y envío de respuestas a las peticiones atendidas.
├── service/ - Realiza las operaciones solicitadas
└── util/ - Clases auxiliares
````

## Cómo levantarlo

1. Crea o actualiza la BD con los scripts de `sgbdHospital-bd` (ver su README).
2. Define las variables de entorno de la conexión y del correo:

   | Variable | Para qué |
   |---|---|
   | `DB_USERNAME` | Usuario de SQL Server |
   | `DB_PASSWORD` | Contraseña de ese usuario |
   | `DB_URL` | Opcional. Por defecto `jdbc:sqlserver://localhost:1433;databaseName=Hospital;Encrypt=False;TrustServerCertificate=True` |
   | `RESEND_API_KEY` | Llave de [Resend](https://resend.com) para mandar los correos a pacientes. Sin ella los correos solo se escriben en el log. Pídela al equipo; no la subas al repo |
   | `CORREO_REMITENTE` | Opcional. Por defecto `Hospital <onboarding@resend.dev>` |

   En Windows (una vez, y luego reabre la terminal o IntelliJ):
   ```
   setx DB_USERNAME "sa"
   setx DB_PASSWORD "tu_contraseña"
   setx RESEND_API_KEY "la_llave_del_equipo"
   ```

   Con el remitente de prueba `onboarding@resend.dev`, Resend solo entrega a la cuenta dueña de la llave; a los demás
   correos lo rechaza y el servidor lo deja anotado en el log sin fallar la operación. Para mandar a cualquier paciente
   hay que verificar un dominio propio en Resend y ponerlo en `CORREO_REMITENTE` (p. ej. `Hospital <avisos@midominio.com>`).
   Ojo: los datos de prueba de `Llenado.sql` traen correos que parecen reales.
   En IntelliJ también se pueden poner en *Run → Edit Configurations → Environment variables*.
3. Arranca con `./mvnw spring-boot:run` (o desde IntelliJ). El servidor queda en `http://localhost:8080`.

Opcionales (en `application.properties` o como variables de entorno):

- `hospital.seguridad.jwt-secreto`: llave para firmar las sesiones. Sin ella se genera una al azar y las
  sesiones se pierden cada vez que se reinicia el servidor.
- `hospital.seguridad.duracion-sesion`: cuánto dura una sesión (por defecto `8h`).
- `hospital.pagos.cuenta-bancaria`: cuenta que se muestra para pagar las citas.
- `hospital.tareas.habilitadas=false`: apaga las tareas automáticas (vencimiento de pagos, inasistencias).

Al arrancar, Hibernate revisa que las tablas coincidan con las entidades (`ddl-auto=validate`): si falta una
migración de la BD, el servidor no arranca y dice qué columna o tabla no coincide.

Pruebas: `./mvnw test` (usan H2 en memoria, no tocan la BD).
