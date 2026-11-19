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
├── persistence/ - Acceso a los datos de la BD
├── presentation/ - Recepción de peticiones y envío de respuestas a las peticiones atendidas.
├── service/ - Realiza las operaciones solicitadas
└── util/ - Clases auxiliares
````

