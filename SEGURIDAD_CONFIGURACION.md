# Configuración privada del entorno

Esta rama requiere `DB_PASSWORD` como variable de entorno con la contraseña propia de PostgreSQL. No se incluye una contraseña compartida en `application.properties`.

Configure las variables en el proceso que iniciará Spring Boot, o en la configuración de ejecución privada de su IDE. No publique valores en archivos del proyecto, capturas, commits o Pull Requests. El usuario y la URL de PostgreSQL se ajustan al entorno correspondiente.

Las credenciales que estuvieron publicadas deben considerarse expuestas y renovarse en cualquier entorno que todavía las utilice. Retirarlas de esta versión no las elimina del historial ni de copias anteriores. Este cambio no reescribe el historial compartido.
