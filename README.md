&lt;div align=&quot;center&quot;&gt;

# 📚 Sistema de Préstamos de la Biblioteca Municipal

**Aplicación de escritorio en Java 17 y JavaFX 21 para la gestión integral de catálogos, lectores, préstamos activos y reportes bibliotecarios, respaldada por una lista enlazada simple propia y persistencia en PostgreSQL.**







*Proyecto de Curso · Ingeniería de Software II · Equipo 1 · Curso 2026–2027*
*Universidad de Pinar del Río «Hermanos Saíz Montes de Oca» · Facultad de Ciencias Técnicas · Departamento de Informática*

&lt;/div&gt;

---

## Acerca del proyecto

El **Sistema de Préstamos de la Biblioteca Municipal** digitaliza y reemplaza el libro de registro en papel tradicional para eliminar tachaduras, préstamos duplicados y demoras al consultar libros prestados o lectores atrasados.

### Qué lo distingue técnicamente
- **Estructura de datos propia en memoria:** los préstamos activos se gestionan mediante una **lista enlazada simple implementada desde cero** (`ListaPrestamos` y `NodoPrestamo`), sin utilizar colecciones de `java.util`.
- **Visualización gráfica en vivo:** la pestaña **Préstamos** dibuja la lista enlazada en tiempo real como nodos conectados por flechas (con el último nodo apuntando a `null`), diferenciando por color los préstamos en plazo, los atrasados, el último insertado y los resultados de consulta.
- **Persistencia relacional sincronizada:** toda operación se guarda en **PostgreSQL** mediante JDBC (`*DAOPostgres`). Al iniciar sesión, el sistema reconstruye automáticamente la lista enlazada en memoria desde la base de datos.
- **Instalación guiada sin configuración previa:** si PostgreSQL no tiene la base creada o faltan credenciales, un asistente gráfico integrado crea el esquema y carga los datos de ejemplo con un clic.

---

## Arquitectura y stack tecnológico

| Capa / Tecnología | Detalle | Responsabilidad |
|---|---|---|
| **Lenguaje y UI** | Java 17 · JavaFX 21.0.5 | Interfaz de escritorio en español con hojas de estilo CSS (`recursos/estilos.css`) |
| **Estructura en memoria** | `estructuras.ListaPrestamos` · `NodoPrestamo` | Lista enlazada simple propia para préstamos activos |
| **Lógica de negocio** | `servicio.*` (`BibliotecaServicio`, `ReporteServicio`, `AutenticacionServicio`) | Validación de reglas de negocio, suspensión automática y cálculo de reportes |
| **Seguridad** | `servicio.Seguridad` | Hash de contraseñas con **SHA-256 + sal** aleatoria y control de acceso por roles |
| **Persistencia** | PostgreSQL 14+ · JDBC (`42.7.4`) · Patrón DAO | Acceso independiente a datos, transacciones y manejo de errores SQL en español |
| **Pruebas** | JUnit 5 (`5.10.3`) · Maven Surefire | Pruebas unitarias, de estructura, caja negra, caja blanca e integración con PostgreSQL |

---

## Requisitos previos

| Programa | Versión | Propósito |
|---|---|---|
| **JDK** | 17 o superior | Compilar y ejecutar la aplicación |
| **IDE con Maven** | NetBeans 17+, IntelliJ IDEA, Eclipse o VS Code | Abrir, depurar y ejecutar el proyecto |
| **PostgreSQL** | 14 o superior | Motor de base de datos relacional |
| **pgAdmin 4** | Incluido con PostgreSQL *(opcional)* | Administración manual de tablas y consultas SQL |

> **Nota:** No necesita descargar JavaFX ni el driver JDBC de PostgreSQL manualmente. Maven (`pom.xml`) los descarga de forma automática la primera vez que abre o compila el proyecto (requiere internet en ese primer paso).

---

## Instalación y puesta en marcha

### 1. Configurar la base de datos

#### Opción A: Asistente automático integrado (recomendado)
Al ejecutar la aplicación por primera vez, si la base de datos no existe o las credenciales no coinciden, se abrirá automáticamente la ventana **«Conexión con PostgreSQL»**:
1. Verifique el servidor (`127.0.0.1`), puerto (`5432`), base de datos (`biblioteca_municipal`) y usuario (`postgres`), e introduzca **la contraseña de PostgreSQL de su equipo**.
2. Pulse **Probar conexión** para validar el acceso al servidor.
3. Si la base aún no ha sido creada, pulse **Crear la base y cargar los datos de ejemplo** (`InstaladorBD` creará la base y ejecutará `01_creacion.sql` y `02_datos_prueba.sql`).
4. Pulse **Guardar y entrar**. La configuración quedará almacenada en `<carpeta del usuario>/.biblioteca-municipal/db.properties`.

#### Opción B: Configuración manual con pgAdmin 4
1. Conéctese a su servidor PostgreSQL con el usuario `postgres`.
2. Cree la base de datos `biblioteca_municipal` con codificación `UTF8` (o ejecute `basedatos/00_crear_base.sql` sobre la base `postgres`).
3. Seleccione `biblioteca_municipal`, abra **Tools → Query Tool** y ejecute en orden `basedatos/01_creacion.sql` y `basedatos/02_datos_prueba.sql`.
4. *(Opcional)* Puede probar las consultas de reporte (`C1`–`C8`) abriendo `basedatos/03_consultas.sql`.

#### Prioridad de archivos de configuración
El sistema lee los parámetros de conexión en el siguiente orden (el último nivel prevalece):
1. `recursos/db.properties` *(valores internos por defecto)*
2. `<carpeta del usuario>/.biblioteca-municipal/db.properties` *(generado por el asistente)*
3. `config/db.properties` en el directorio de trabajo *(puede copiar `config/db.properties.ejemplo`)*
4. Variables de entorno: `BIBLIOTECA_DB_URL`, `BIBLIOTECA_DB_USER`, `BIBLIOTECA_DB_PASSWORD`

### 2. Abrir y ejecutar el proyecto

La clase de arranque es `vista.Lanzador` (no hereda de `Application`, por lo que puede ejecutarse como cualquier clase Java estándar).

| Entorno | Pasos para ejecutar |
|---|---|
| **NetBeans** | **File → Open Project** → seleccionar `Biblioteca` → esperar *Resolving dependencies* → **Run Project (F6)** (`nbactions.xml` usa `javafx:run`; **Debug** también funciona). |
| **IntelliJ IDEA** | **File → Open** → seleccionar `Biblioteca` (o `pom.xml`) → elegir la configuración **Biblioteca Municipal** (carpeta `.run/`) y pulsar **Run**, o clic derecho en `src/vista/Lanzador.java` → **Run 'Lanzador.main()'**. |
| **Eclipse** | **File → Import → Maven → Existing Maven Projects** → seleccionar `Biblioteca` → clic derecho en `src/vista/Lanzador.java` → **Run As → Java Application**. |
| **VS Code** | Abrir la carpeta `Biblioteca` con *Extension Pack for Java* → pulsar **F5** (configuración en `.vscode/launch.json`). |
| **Terminal (Maven)** | Ejecutar `mvn javafx:run` dentro de la carpeta `Biblioteca`. |
| **Sin IDE ni internet (Windows)** | Hacer doble clic en `ejecutable/ejecutar.bat` o ejecutar `java -jar ejecutable/biblioteca-municipal.jar` (requiere Java 17+; incluye JavaFX para Windows). |

---

## Guía de uso paso a paso

### Paso 1: Iniciar sesión y roles de acceso
Al abrir la aplicación aparecerá la pantalla de inicio de sesión. Ingrese uno de los usuarios de prueba incluidos y pulse **Entrar**:

| Usuario | Contraseña | Rol | Módulos disponibles |
|---|---|---|---|
| `bibliotecaria` | `biblio2026` | **Bibliotecaria** | Libros, Lectores, Préstamos y Reportes |
| `directora` | `directora2026` | **Directora** | Solo Reportes (consulta) |

Al iniciar como **Bibliotecaria**, la aplicación reconstruye la lista enlazada de préstamos activos desde PostgreSQL y ejecuta una revisión automática de mora: si algún lector tiene préstamos con **más de 30 días de atraso**, lo suspende automáticamente y lo notifica en la barra inferior de estado.

---

### Paso 2: Gestionar préstamos y observar la lista enlazada (pestaña `Préstamos`)
Esta es la pantalla principal de operación diaria. Se divide en el panel superior de acciones, la representación gráfica en vivo de la lista enlazada y la tabla detallada de préstamos.

- **Registrar un nuevo préstamo:**
  1. En el bloque **Nuevo préstamo**, escriba el carné del lector (ejemplo: `L-0045`) y el código del libro (ejemplo: `LIT-112`).
  2. Pulse **Registrar préstamo**.
  3. El sistema valida las reglas de negocio, asigna el número consecutivo (ej. `318`), calcula la fecha prevista de devolución (**+15 días**), descuenta `1` ejemplar disponible del libro e inserta el nuevo nodo **al final de la lista enlazada**.

- **Registrar una devolución:**
  1. En el bloque **Devolución**, escriba el número de préstamo (ejemplo: `318`).
  2. Pulse **Registrar devolución**.
  3. El nodo se elimina de la lista enlazada, se guarda la fecha real de devolución en PostgreSQL y el libro recupera `1` ejemplar disponible.

- **Consultar la lista enlazada:**
  - **Préstamos del lector:** escriba un carné (ej. `L-0012`) y pulse **Préstamos del lector** para filtrar y resaltar en la lista los préstamos activos de esa persona.
  - **Atrasados a esa fecha:** pulse **Atrasados a esa fecha** para listar únicamente los préstamos vencidos.
  - **Mostrar todos los activos:** restablece la vista completa de la lista enlazada.

- **Cómo leer el diagrama en vivo de la lista enlazada:**
  - **Verde claro / borde verde:** préstamo activo dentro del plazo.
  - **Rojo claro / borde rojo:** préstamo atrasado.
  - **Borde dorado:** último nodo insertado en la lista.
  - **Borde azul:** nodos que coinciden con la consulta actual.
  - El último nodo siempre apunta a **`null`**, reflejando la estructura real en memoria.

---

### Paso 3: Administrar el catálogo (pestaña `Libros`)
- **Buscar:** escriba en la barra superior para filtrar en tiempo real por código, título, autor, editorial o categoría.
- **Registrar un libro:** pulse **Nuevo libro**, complete código (`AAA-000`), título, autor, año de edición (`1450`–`2100`), editorial, categoría (`literatura`, `ciencia`, `historia`, `infantil` o `consulta`) y cantidad de ejemplares.
- **Modificar o dar de baja:** seleccione una fila de la tabla y pulse **Modificar** para actualizar datos/existencias, o **Dar de baja** para desactivarlo lógicamente sin perder el historial de préstamos. Use **Actualizar** para recargar la tabla desde la base de datos.

---

### Paso 4: Administrar lectores (pestaña `Lectores`)
- **Buscar:** filtre por carné de biblioteca (`L-0000`), carné de identidad (`11 dígitos`), nombre, apellidos o dirección.
- **Inscribir o modificar:** pulse **Inscribir lector** para registrar un nuevo usuario (teléfono de `8 dígitos` es opcional) o seleccione uno y pulse **Modificar**.
- **Suspender o reactivar:** seleccione un lector y pulse **Suspender** o **Reactivar** según corresponda.
- **Ver historial:** seleccione un lector y pulse **Ver historial** para abrir una ventana con todos sus préstamos históricos (activos, atrasados y devueltos).

---

### Paso 5: Generar reportes (pestaña `Reportes`)
Disponible tanto para la **Bibliotecaria** como para la **Directora**:
1. Seleccione el reporte en el desplegable **Reporte**:
   - *Préstamos atrasados*
   - *Lectores morosos*
   - *Total de préstamos activos*
   - *Libros disponibles para préstamo a domicilio*
   - *Los 5 libros más prestados*
   - *Préstamos por categoría y estado*
2. Si el reporte depende de una fecha de corte (atrasados, morosos o por categoría), ajuste el selector **Fecha**.
3. Pulse **Generar reporte** para visualizar los resultados en la tabla y el resumen cuantitativo.

---

### Tutorial rápido con los datos de prueba
Para comprobar el flujo completo del enunciado y las validaciones del sistema tras iniciar sesión como `bibliotecaria`:

1. **Caso principal (préstamo y devolución):** en **Préstamos**, registre `L-0045` con `LIT-112` (*«Cecilia Valdés»*). Aparecerá el nodo **318** al final de la lista y el libro pasará de 2 a 1 disponible. Luego devuelva el préstamo `318` para ver cómo desaparece el nodo y el libro vuelve a 2 disponibles.
2. **Validaciones de reglas de negocio (intentos rechazados con mensaje claro):**
   - `L-0072`: lector **suspendido**.
   - `L-0012`: lector que ya tiene **3 préstamos activos** (límite alcanzado).
   - `CON-001`: libro de categoría **consulta** (no prestable).
   - `INF-024`: libro con **0 ejemplares disponibles**.

---

## Reglas de negocio y modelo de datos

### Reglas de negocio implementadas
- **Máximo de préstamos (`RN`):** máximo 3 préstamos activos por lector.
- **Plazo fijo:** 15 días naturales entre la fecha del préstamo y la fecha prevista de devolución.
- **Restricciones de préstamo:** no se prestan libros de categoría `consulta`, libros dados de baja ni libros sin ejemplares disponibles; tampoco a lectores suspendidos.
- **Mora crítica:** más de 30 días de atraso provoca la suspensión automática del lector.

### Esquema relacional en PostgreSQL (3FN)
El modelo físico (`basedatos/01_creacion.sql`) implementa cuatro tablas principales, vistas (`v_prestamo`, `v_libro_disponibilidad`), índices parciales para préstamos activos, restricciones `CHECK`, disparadores y secuencia automática (`prestamo_num_prestamo_seq`, inicializada para que el próximo préstamo sea el `318`):

- `libro(codigo PK, titulo, autor, anio_edicion, editorial, categoria, cantidad_ejemplares, activo)`
- `lector(carne_bib PK, carne_id UNIQUE, nombre, apellidos, direccion, telefono, fecha_inscripcion, estado)`
- `prestamo(num_prestamo PK, fecha_prestamo, fecha_real_devolucion, codigo FK, carne_bib FK)`
- `usuario(id_usuario PK, nombre_usuario UNIQUE, hash_contrasena, sal, rol, nombre_completo)`

---

## Pruebas automatizadas

El directorio `pruebas/` incluye **23 clases de prueba en JUnit 5**:
- **Estructura de datos (`ListaPrestamosTest`):** lista vacía, lista con un único elemento y con múltiples nodos.
- **Caja blanca (camino básico):** `InsertarFinalCajaBlancaTest`, `EliminarCajaBlancaTest`, `BuscarPorLectorCajaBlancaTest`, `ObtenerAtrasadosCajaBlancaTest` y `RegistrarPrestamoCajaBlancaTest`.
- **Caja negra por caso de uso:** suites dedicadas para `CU-00` a `CU-05`.
- **Modelo, seguridad y datos:** `ModeloTest`, `SeguridadTest`, `InstaladorBDTest` e `IntegracionPostgresTest`.

### Ejecutar pruebas unitarias (sin necesidad de PostgreSQL)
```bash
mvn test
```

### Ejecutar incluyendo pruebas de integración con PostgreSQL
*(Vuelve a cargar los datos de ejemplo en la base configurada; ejecuta **179 pruebas** con 0 fallos)*:

```bash
# Windows (cmd)
set BIBLIOTECA_IT=1
mvn test
```
```bash
# Linux / macOS / Git Bash
BIBLIOTECA_IT=1 mvn test
```

---

## Estructura del repositorio

```text
├── Biblioteca/
│   ├── pom.xml                  Configuración Maven (Java 17, JavaFX 21, PostgreSQL, JUnit 5)
│   ├── nbactions.xml            Acciones Run / Debug para NetBeans
│   ├── .run/                    Configuraciones de ejecución para IntelliJ IDEA
│   ├── .vscode/                 Configuraciones de depuración y tareas para VS Code
│   ├── basedatos/               Scripts SQL (00 crear base, 01 tablas, 02 datos, 03 consultas)
│   ├── config/                  Plantilla db.properties.ejemplo
│   ├── recursos/                Hoja de estilos estilos.css y db.properties por defecto
│   ├── ejecutable/              JAR autocontenido (biblioteca-municipal.jar) y ejecutar.bat
│   ├── src/                     47 clases Java organizadas por capas:
│   │   ├── modelo/              Libro, Lector, Prestamo, Usuario, TablaReporte, enumerados y Validar
│   │   ├── estructuras/         NodoPrestamo y ListaPrestamos (lista enlazada simple propia)
│   │   ├── excepciones/         Excepciones de dominio y acceso a datos con mensajes en español
│   │   ├── datos/               ConexionBD, InstaladorBD, ErroresSQL, interfaces DAO y *DAOPostgres
│   │   ├── servicio/            BibliotecaServicio, AutenticacionServicio, ReporteServicio y Seguridad
│   │   └── vista/               Interfaz JavaFX, pestañas, ListaEnlazadaVista, asistente y Lanzador
│   └── pruebas/                 23 archivos de prueba JUnit 5 (datos, estructuras, modelo, servicio)
└── Documentación/
    ├── Informe Completo Biblioteca.pdf   Informe completo de análisis, diseño, BD, código y pruebas
    ├── Base de Datos/                    Scripts SQL, DER.png, Modelo de Datos Fisico.png y documentación
    └── Modelo_EA/                        Modelo Enterprise Architect (.eap), scripts .ps1 y casos de prueba
```

---

## Equipo de desarrollo

Proyecto realizado por el **Equipo 1** de Ingeniería de Software II (Curso 2026–2027) — Universidad de Pinar del Río «Hermanos Saíz Montes de Oca»:

- **Yaisel Pinos Durán**
- **Merlyn Sosa Borges**
- **Geonel Sánchez**
- **Jorge Luis Reyes Pérez**
- **Ray Sanjudo Mesa**