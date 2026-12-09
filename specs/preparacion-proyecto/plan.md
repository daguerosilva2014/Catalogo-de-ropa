# Plan técnico

- Usar Java 21, Maven y Spring Boot 3.5.16 para el backend; configurar JDBC y el controlador PostgreSQL por entorno.
- Usar React y Vite para el frontend. El servidor de desarrollo redirige `/api` al backend para mantener un mismo origen en el navegador.
- Ofrecer PostgreSQL mediante Docker Compose, limitado a la computadora local, con un volumen persistente y credenciales exclusivamente de desarrollo.
- Agregar un endpoint sencillo que permita comprobar la comunicación y documentar la ejecución. Las funcionalidades privadas y sus mecanismos de seguridad se implementarán en la etapa de acceso.
