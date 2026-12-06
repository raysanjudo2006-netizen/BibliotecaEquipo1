# Sistema de préstamos de la Biblioteca Municipal

Proyecto final del **Equipo 1** · Universidad de Pinar del Río «Hermanos Saíz Montes de Oca» ·
Facultad de Ciencias Técnicas · Departamento de Informática · Curso 2026-2027.

Aplicación de escritorio en **Java 17 + JavaFX** que registra los libros, los lectores y los
préstamos de una biblioteca. Los préstamos activos se guardan en memoria en una **lista enlazada
simple hecha a mano** (sin colecciones de `java.util`) y se conservan en **PostgreSQL**, desde
donde la lista se reconstruye cada vez que se inicia el programa.

**Integrantes:** Yaisel Pinos Durán · Merlyn Sosa Borges · Geonel Sánchez ·
Jorge Luis Reyes Pérez · Ray Sanjudo Mesa.

---

## 1. Qué hace falta instalar

| Programa | Versión | Para qué |
|---|---|---|
| JDK | 17 o superior | Compilar y ejecutar |
| Un IDE con Maven | NetBeans 17+, IntelliJ IDEA, Eclipse o VS Code | Abrir y ejecutar el proyecto |
| PostgreSQL | 14 o superior | Base de datos |
| pgAdmin 4 | el que trae PostgreSQL | Ver y administrar la base de datos (opcional) |

**No hace falta instalar JavaFX ni el driver de PostgreSQL:** el proyecto es Maven y los descarga
solo la primera vez que se abre (hace falta internet ese primer momento). Maven viene incluido en
NetBeans, IntelliJ IDEA y Eclipse.

## 2. Abrir y ejecutar

La clase principal es **`vista.Lanzador`** (no extiende `Application`, por eso se puede ejecutar
como una clase normal desde cualquier IDE).

### NetBeans
1. **File → Open Project** y elegir la carpeta `Biblioteca` (tiene el icono de Maven).
2. Esperar a que termine «Resolving dependencies» en la barra de abajo.
3. Pulsar **Run Project (F6)**. El archivo `nbactions.xml` hace que NetBeans use `javafx:run`.
   **Debug** también funciona (`javafx:run@debug`).

### IntelliJ IDEA
1. **File → Open** y elegir la carpeta `Biblioteca` (o su `pom.xml`) → *Open as Project*.
2. Esperar a que Maven termine de importar.
3. Elegir la configuración **Biblioteca Municipal** (carpeta `.run`) y pulsar **Run**, o clic
   derecho en `src/vista/Lanzador.java` → **Run 'Lanzador.main()'**.
   También está la configuración **Maven javafx:run**.

### Eclipse
1. **File → Import → Maven → Existing Maven Projects** y elegir la carpeta `Biblioteca`.
2. Clic derecho en `src/vista/Lanzador.java` → **Run As → Java Application**.

### VS Code
1. Abrir la carpeta `Biblioteca` con las extensiones *Extension Pack for Java*.
2. Pulsar **F5** (configuración «Biblioteca Municipal (F5)») o usar *Terminal → Ejecutar tarea…*.

### Terminal
```
mvn javafx:run
```

### Sin IDE y sin internet
`mvn package` crea `ejecutable/biblioteca-municipal.jar` con todo incluido. Se abre con
`ejecutable/ejecutar.bat` (doble clic) o con `java -jar biblioteca-municipal.jar`.
Solo necesita Java 17 o superior. Ese `.jar` lleva el JavaFX **de Windows**.

## 3. La base de datos

### La primera vez: el asistente de conexión
Si el programa no puede entrar a la base de datos (no existe, la contraseña es otra o faltan las
tablas), **no se cierra**: abre la ventana **«Conexión con PostgreSQL»**.

1. Escriba el servidor (`127.0.0.1`), el puerto (`5432`), la base (`biblioteca_municipal`), el usuario
   (`postgres`) y **la contraseña de PostgreSQL de su computadora**.
2. Pulse **Probar conexión** para comprobar los datos.
3. Si la base todavía no existe, pulse **Crear la base y cargar los datos de ejemplo**: crea la base
   y ejecuta `01_creacion.sql` y `02_datos_prueba.sql`, que van dentro del programa.
4. Pulse **Guardar y entrar**. Los datos quedan guardados en
   `<carpeta del usuario>/.biblioteca-municipal/db.properties` y no se vuelven a pedir.

La configuración se lee en este orden (lo último gana): la interna del programa →
`<carpeta del usuario>/.biblioteca-municipal/db.properties` → `config/db.properties` (carpeta de
trabajo) → variables de entorno `BIBLIOTECA_DB_URL`, `BIBLIOTECA_DB_USER` y `BIBLIOTECA_DB_PASSWORD`.
Ningún archivo con contraseñas se entrega ni se sube a GitHub.

### Con pgAdmin 4 (también se puede)
1. Conéctese al servidor **PostgreSQL** (usuario `postgres`).
2. Clic derecho en **Databases → Create → Database…**, nombre `biblioteca_municipal`, codificación `UTF8`
   (o ejecute `basedatos/00_crear_base.sql` en la Query Tool de la base `postgres`).
3. Seleccione `biblioteca_municipal` → **Tools → Query Tool**.
4. Abra `basedatos/01_creacion.sql` y pulse **F5**; después `basedatos/02_datos_prueba.sql` y **F5**.
5. En `basedatos/03_consultas.sql` seleccione una consulta y pulse **F5**.

Préstamo es una entidad fuerte: su llave es `num_prestamo` y lleva `carne_bib` y `codigo` como
llaves foráneas. Los datos de ejemplo dejan el próximo préstamo en el
**318**, con fechas relativas al día de hoy.

## 4. Usuarios de prueba

| Usuario | Contraseña | Qué ve |
|---|---|---|
| `bibliotecaria` | `biblio2026` | Libros, Lectores, Préstamos y Reportes |
| `directora` | `directora2026` | Solo Reportes |

Las contraseñas se guardan como **SHA-256 con sal**, nunca en texto plano.

### Probar el ejemplo del enunciado
1. Entre como `bibliotecaria` y abra la pestaña **Préstamos**.
2. En «Nuevo préstamo» escriba `L-0045` y `LIT-112` y pulse **Registrar préstamo**: aparece el
   nodo **318** al final de la lista, resaltado. En **Libros**, «Cecilia Valdés» pasa de 2 a 1 disponible.
3. En «Devolución» escriba `318` y pulse **Registrar devolución**: el nodo desaparece y el libro
   vuelve a tener 2 disponibles.

Otros casos: `L-0072` (suspendido), `L-0012` (ya tiene 3 préstamos), `CON-001` (libro de consulta)
e `INF-024` (sin ejemplares).

## 5. Pruebas

```
mvn test
```

Las pruebas de integración con PostgreSQL solo se ejecutan si existe la variable `BIBLIOTECA_IT=1`
(vuelven a cargar los datos de ejemplo en la base configurada):

```
set BIBLIOTECA_IT=1
mvn test
```

## 6. Organización

```
Biblioteca/
├── pom.xml              Maven: Java 17, JavaFX 21, PostgreSQL, JUnit 5
├── nbactions.xml        acciones Run/Debug de NetBeans
├── .run/                configuraciones de ejecución de IntelliJ IDEA
├── .vscode/             F5 y tareas de VS Code
├── basedatos/           00 crear base · 01 tablas · 02 datos de ejemplo · 03 consultas C1–C8
├── config/              db.properties.ejemplo
├── recursos/            estilos.css y configuración interna
├── src/                 un paquete por carpeta
│   ├── modelo/              Libro, Lector, Prestamo, Usuario, enumerados, Validar
│   ├── estructuras/         NodoPrestamo y ListaPrestamos (lista enlazada propia)
│   ├── excepciones/         excepciones con mensajes en español
│   ├── datos/               ConexionBD, InstaladorBD, DAO e implementaciones PostgreSQL
│   ├── servicio/            reglas del negocio, inicio de sesión y reportes
│   └── vista/               interfaz JavaFX, asistente de conexión y Lanzador (main)
├── pruebas/             pruebas JUnit 5 con la misma organización
└── ejecutable/          biblioteca-municipal.jar y ejecutar.bat
```

La documentación (informe, casos de prueba, normalización, diagramas y modelo de Enterprise
Architect) está en la carpeta hermana `Documentación`.
