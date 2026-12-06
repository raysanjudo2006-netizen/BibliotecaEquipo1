param(
    [string]$Modelo = (Join-Path $PSScriptRoot "Biblioteca_Equipo1.eap"),
    [string]$Imagenes = (Join-Path (Split-Path $PSScriptRoot -Parent) "Diagramas"),
    [string]$Sql = (Join-Path (Split-Path (Split-Path $PSScriptRoot -Parent) -Parent) "Biblioteca\basedatos\03_consultas.sql")
)
$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "funciones_ea.ps1")
if (Test-Path $Modelo) { Remove-Item $Modelo -Force }
New-Item -ItemType Directory -Force $Imagenes | Out-Null
$repo = New-Object -ComObject EA.Repository

try {
    if (-not $repo.CreateModel(0, $Modelo, 0)) { throw "No se pudo crear $Modelo" }
    if (-not $repo.OpenFile($Modelo)) { throw "No se pudo abrir $Modelo" }
    $raiz = $repo.Models.AddNew("Biblioteca Municipal - Equipo 1", ""); [void]$raiz.Update(); [void]$repo.Models.Refresh()


    $pCU = Paquete $raiz "1. Casos de uso"
    $pDis = Paquete $raiz "2. Diseño del CU-03 Gestionar préstamos"
    $kVista = Paquete $pDis "vista"
    $kServ = Paquete $pDis "servicio"
    $kEstr = Paquete $pDis "estructuras"
    $kDatos = Paquete $pDis "datos"
    $kMod = Paquete $pDis "modelo"
    $kExc = Paquete $pDis "excepciones"
    $kExt = Paquete $pDis "javafx"
    $pSeq = Paquete $pDis "Secuencias"
    $pBD = Paquete $raiz "3. Base de datos"

    $d = Diagrama $pCU "Diagrama de casos de uso" "Use Case" "01_casos_de_uso.png"
    $limite = Elemento $pCU "Sistema de préstamos de la Biblioteca Municipal" "Boundary"
    [void](Poner $d $limite 300 0 330 790)
    $usu = Elemento $pCU "Usuario" "Actor" $null "Actor generalizado: personal autorizado que accede con credenciales. De él heredan Bibliotecaria y Directora."
    $bib = Elemento $pCU "Bibliotecaria" "Actor" $null "Opera el sistema en el mostrador: libros, lectores, préstamos, devoluciones y consultas."
    $dir = Elemento $pCU "Directora" "Actor" $null "No registra operaciones; consulta los reportes de préstamos y de lectores morosos."
    [void](Poner $d $bib 90 150 45 90); [void](Poner $d $usu 90 360 45 90); [void](Poner $d $dir 90 580 45 90)
    [void](Unir $bib $usu "Generalization"); [void](Unir $dir $usu "Generalization")
    $desc = @{}
    $desc["CU-00"] = @'
Actor: Usuario (Bibliotecaria o Directora)
Propósito: Que solo usen el sistema las personas autorizadas, cada una con las funciones de su rol.
Resumen: El usuario escribe su usuario y contraseña; el sistema compara el resumen SHA-256 con sal, reconstruye la lista desde PostgreSQL, aplica la regla RN-07 de suspensión automática y abre la ventana principal según el rol.
Referencias: RF-00, RN-07, RNF-09, RNF-G07
Precondiciones: La aplicación está abierta y conectada a PostgreSQL (si no lo está, se abre el asistente de conexión).
Alcance y operaciones incluidas: Autenticar al personal autorizado y habilitar el acceso según su rol. Lo usan la Bibliotecaria y la Directora, que heredan del actor Usuario.

Flujo normal de eventos:
   Actor: 1. Escribe su usuario y su contraseña y pulsa «Entrar».
   Sistema: 2. Busca el usuario y compara el resumen SHA-256 de la contraseña con la sal guardada.
   Sistema: 3. Reconstruye la lista de préstamos activos desde PostgreSQL y aplica la suspensión automática (RN-07).
   Sistema: 4. Abre la ventana principal: Libros, Lectores, Préstamos y Reportes para la bibliotecaria; solo Reportes para la directora. Da la bienvenida y el total de préstamos activos en la barra de estado.
   Actor: 5. Pulsa «Cerrar sesión» al terminar.
   Sistema: 6. Cierra la sesión y vuelve a la pantalla de inicio.
Flujos alternos:
   1a. Usuario o contraseña vacíos: «Escriba el usuario y la contraseña.»
   2a. El usuario no existe o la contraseña no coincide: «Usuario o contraseña incorrectos.» (el mismo mensaje en los dos casos).
   3a. Falla PostgreSQL: se muestra qué pasó y qué revisar; no se abre la ventana principal.

Poscondiciones: Hay una sesión abierta y la lista de préstamos activos está en memoria.
'@
    $desc["CU-01"] = @'
Actor: Bibliotecaria
Propósito: Mantener actualizado el fondo bibliográfico.
Resumen: La bibliotecaria incorpora, modifica, consulta y da de baja libros. La baja es lógica para no perder el historial.
Referencias: RF-01, RF-02, RNF-01, RNF-02
Precondiciones: La bibliotecaria inició sesión (CU-00) y hay conexión con PostgreSQL. La pestaña Libros está abierta.
Alcance y operaciones incluidas: Incorporar libros al fondo bibliográfico, modificar sus datos, consultarlos y darlos de baja.

Sección 1: Incorporar libro
  Flujo normal de eventos:
   Actor: 1. Pulsa «Nuevo libro».
   Sistema: 2. Muestra el formulario vacío.
   Actor: 3. Escribe código, título, autor, año de edición, editorial, categoría y cantidad, y pulsa «Guardar».
   Sistema: 4. Valida cada dato, comprueba que el código no exista, guarda el libro como activo (todos sus ejemplares disponibles) y muestra «Libro LIT-300 agregado al fondo.»
  Flujos alternos:
   4a. Dato incorrecto (código sin el formato LIT-112, campo vacío, año fuera de 1450–2100, sin categoría): el formulario muestra el motivo y no guarda.
   4b. Código repetido: «Ya existe un libro con el código LIT-112.»

Sección 2: Modificar libro
  Flujo normal de eventos:
   Actor: 1. Selecciona un libro y pulsa «Modificar».
   Sistema: 2. Muestra el formulario con los datos del libro.
   Actor: 3. Cambia los datos y pulsa «Guardar».
   Sistema: 4. Valida y guarda; muestra «Libro LIT-205 modificado.»
  Flujos alternos:
   4a. Cantidad menor que los ejemplares prestados: «El libro LIT-112 tiene 1 ejemplar(es) prestado(s); la cantidad no puede ser menor que 1.»

Sección 3: Consultar libros
  Flujo normal de eventos:
   Actor: 1. Escribe en el buscador un código, título, autor, editorial o categoría.
   Sistema: 2. Filtra la tabla al momento y muestra ejemplares, prestados y disponibles de cada libro.
  Flujos alternos:
   2a. Nada coincide: la tabla queda vacía («Mostrando 0 de 9 libros»).

Sección 4: Dar de baja libro
  Flujo normal de eventos:
   Actor: 1. Selecciona un libro y pulsa «Dar de baja».
   Sistema: 2. Pide confirmación.
   Actor: 3. Confirma.
   Sistema: 4. Marca el libro como inactivo y muestra «Libro LIT-205 dado de baja.»
  Flujos alternos:
   4a. Tiene ejemplares prestados: «No se puede dar de baja «…»: tiene 1 ejemplar(es) prestado(s). Espere a que se devuelvan.»
   4b. Ya estaba de baja: «El libro LIT-205 ya estaba dado de baja.»

Poscondiciones: El libro queda insertado, modificado o dado de baja en la tabla libro.
'@
    $desc["CU-02"] = @'
Actor: Bibliotecaria
Propósito: Mantener el registro de lectores y su estado.
Resumen: La bibliotecaria inscribe, modifica, consulta, suspende y reactiva lectores, y consulta su historial de préstamos.
Referencias: RF-03, RF-04, RNF-03, RNF-04
Precondiciones: La bibliotecaria inició sesión (CU-00) y hay conexión con PostgreSQL. La pestaña Lectores está abierta.
Alcance y operaciones incluidas: Inscribir lectores, modificar sus datos, consultarlos y suspenderlos manualmente (y reactivarlos cuando corresponda).

Sección 1: Inscribir lector
  Flujo normal de eventos:
   Actor: 1. Pulsa «Inscribir lector».
   Sistema: 2. Muestra el formulario (la fecha de inscripción es hoy).
   Actor: 3. Escribe carné, carné de identidad, nombre, apellidos, dirección y teléfono, y pulsa «Guardar».
   Sistema: 4. Valida cada dato, comprueba que el carné y el carné de identidad no existan, guarda al lector como activo y muestra «Lector L-0090 inscrito.»
  Flujos alternos:
   4a. Formato incorrecto (carné L-0000, carné de identidad de 11 dígitos, teléfono de 8 dígitos o vacío) o campo vacío: el formulario muestra el motivo.
   4b. Carné repetido: «Ya existe un lector con el carné L-0045.»
   4c. Carné de identidad de otro lector: «El carné de identidad 01020367890 ya pertenece al lector L-0045 (Daniela Fernández Cruz).»

Sección 2: Modificar lector
  Flujo normal de eventos:
   Actor: 1. Selecciona un lector y pulsa «Modificar».
   Sistema: 2. Muestra sus datos.
   Actor: 3. Cambia los datos y pulsa «Guardar».
   Sistema: 4. Valida, conserva el estado y muestra «Lector L-0058 modificado.»
  Flujos alternos:
   4a. Dato incorrecto o carné de identidad de otro lector: el formulario muestra el motivo.

Sección 3: Consultar lectores
  Flujo normal de eventos:
   Actor: 1. Escribe en el buscador un carné, carné de identidad, nombre, apellidos o dirección.
   Sistema: 2. Filtra la tabla al momento.
   Actor: 3. Selecciona un lector y pulsa «Ver historial».
   Sistema: 4. Muestra todos sus préstamos, activos y devueltos, con fechas y estado.

Sección 4: Suspender lector
  Flujo normal de eventos:
   Actor: 1. Selecciona un lector activo y pulsa «Suspender».
   Sistema: 2. Pide confirmación.
   Actor: 3. Confirma.
   Sistema: 4. Cambia el estado a suspendido y muestra «Lector L-0058 suspendido.»
  Flujos alternos:
   4a. Ya estaba suspendido: «El lector L-0072 ya está suspendido.»

Sección 5: Reactivar lector
  Flujo normal de eventos:
   Actor: 1. Selecciona un lector suspendido y pulsa «Reactivar».
   Sistema: 2. Comprueba que no tenga préstamos atrasados más de 30 días, lo activa y muestra «Lector L-0058 reactivado: ya puede recibir préstamos.»
  Flujos alternos:
   2a. Tiene un préstamo atrasado más de 30 días (RN-07): «No se puede reactivar a … : el préstamo 311 («La Edad de Oro») lleva 35 días de atraso. Debe devolverlo primero.»
   2b. Ya estaba activo: «El lector L-0045 ya está activo.»

Poscondiciones: El lector queda inscrito, modificado, suspendido o reactivado en la tabla lector.
'@
    $desc["CU-03"] = @'
Actor: Bibliotecaria
Propósito: Controlar los préstamos activos: prestar, recibir devoluciones y saber qué libros están fuera y quién está atrasado.
Resumen: La bibliotecaria registra préstamos y devoluciones sobre la lista enlazada de préstamos activos, localiza los préstamos de un lector, lista los atrasados y consulta el total. En cada operación el sistema aplica las reglas RN-01 a RN-07 y redibuja la lista.
Referencias: RF-05, RF-06, RN-01 a RN-07, RNF-05, RNF-06, RNF-07, RNF-G03
Precondiciones: La bibliotecaria inició sesión (CU-00) y hay conexión con PostgreSQL. La pestaña Préstamos está abierta.
Alcance y operaciones incluidas: Registrar préstamos (al final de la lista de préstamos activos), registrar devoluciones (retirando el préstamo de la lista y recuperando disponibilidad), localizar los préstamos activos de un lector por carné, listar los atrasados y consultar el total de préstamos activos. La suspensión automática (RN-07) es una regla que el sistema aplica en este caso de uso y al iniciar sesión, no un caso de uso aparte.

Sección 1: Registrar préstamo
  Flujo normal de eventos:
   Actor: 1. Escribe el carné del lector (L-0045) y el código del libro (LIT-112) y pulsa «Registrar préstamo».
   Sistema: 2. Valida el formato de los dos datos.
   Sistema: 3. Busca al lector y comprueba que esté activo (RN-01) y sin préstamos atrasados más de 30 días (RN-07).
   Sistema: 4. Cuenta en la lista sus préstamos activos: deben ser menos de 3 (RN-02).
   Sistema: 5. Busca el libro: debe estar activo, no ser de consulta (RN-04) y tener ejemplares disponibles (RN-03).
   Sistema: 6. Guarda el préstamo en PostgreSQL, que le asigna el número 318; la fecha prevista es hoy + 15 días (RN-05).
   Sistema: 7. Inserta el préstamo al final de la lista (RN-06), la redibuja con el nodo 318 resaltado y muestra «Préstamo 318 registrado: …».
   Actor: 8. Entrega el libro al lector.
  Flujos alternos:
   2a. Formato incorrecto: «El carné de la biblioteca «45» no es válido: debe ser L, un guion y cuatro dígitos (por ejemplo, L-0045).»
   3a. El lector no existe: «No existe ningún lector con el carné L-9999.»
   3b. El lector está suspendido: «El lector L-0072 (Osvaldo Pérez Valdés) está suspendido y no puede recibir préstamos.»
   3c. Tiene un préstamo atrasado más de 30 días: se suspende y se rechaza el préstamo.
   4a. Ya tiene 3 préstamos activos: «El lector L-0012 ya tiene 3 préstamos activos; nadie puede tener más de 3.»
   5a. El libro no existe, está de baja, es de consulta o no tiene ejemplares: se muestra el motivo.
   6a. Falla PostgreSQL: se muestra el motivo y la lista no cambia.

Sección 2: Registrar devolución
  Flujo normal de eventos:
   Actor: 1. Escribe el número de préstamo (318) y pulsa «Registrar devolución».
   Sistema: 2. Busca el préstamo en la lista y pide confirmación mostrando el lector y el libro.
   Actor: 3. Confirma.
   Sistema: 4. Guarda la fecha real de devolución en PostgreSQL.
   Sistema: 5. Elimina el nodo 318 de la lista; el libro recupera un ejemplar disponible.
   Sistema: 6. Redibuja la lista y muestra «Devolución registrada: préstamo 318 («Cecilia Valdés»). El libro recupera un ejemplar disponible.»
  Flujos alternos:
   2a. No es un número: «El campo el número de préstamo debe ser un número entero (se escribió «abc»).»
   2b. No hay un préstamo activo con ese número: «No hay ningún préstamo activo con el número 999.»
   3a. No confirma: no cambia nada.
   4a. Falla PostgreSQL: se muestra el problema y el nodo sigue en la lista.

Sección 3: Localizar préstamos activos de un lector
  Flujo normal de eventos:
   Actor: 1. Escribe el carné del lector en la consulta y pulsa «Préstamos del lector».
   Sistema: 2. Recorre la lista (buscarPorLector) y muestra «Préstamos activos del lector L-0012 (3)», marcando esos nodos.
  Flujos alternos:
   2a. Formato incorrecto o lector inexistente: se muestra el motivo.
   2b. Sin préstamos activos: la tabla queda vacía (0).

Sección 4: Listar préstamos atrasados
  Flujo normal de eventos:
   Actor: 1. Elige una fecha (por defecto, hoy) y pulsa «Atrasados a esa fecha».
   Sistema: 2. Recorre la lista (obtenerAtrasados) comparando la fecha prevista con la elegida y muestra los atrasados; en el dibujo tienen otro color.
  Flujos alternos:
   1a. Fecha vacía: «Falta indicar la fecha.»
   2a. Ninguno está atrasado: la tabla queda vacía.

Sección 5: Consultar total de préstamos activos
  Flujo normal de eventos:
   Actor: 1. Abre la pestaña o termina cualquier operación.
   Sistema: 2. Muestra «Total de préstamos activos: 7» (el tamaño de la lista).
  Flujos alternos:
   2a. Lista vacía: «La lista está vacía (0 préstamos)» y la cabeza apunta a null.

Poscondiciones: La lista enlazada y PostgreSQL quedan iguales (consultas) o actualizados (préstamo o devolución), y el dibujo refleja la lista.
'@
    $desc["CU-04"] = @'
Actor: Directora
Propósito: Seguir la situación de los préstamos de la biblioteca sin modificar ningún dato.
Resumen: La directora elige en la pestaña Reportes uno de los cinco reportes de préstamos y, cuando el reporte lo usa, una fecha. El sistema ejecuta en PostgreSQL la consulta SQL de ese reporte y muestra el resultado en una tabla con su título y sus columnas. Solo consulta: no registra ni modifica nada.
Referencias: RF-07, RNF-08
Precondiciones: La directora inició sesión (CU-00): la ventana principal le muestra solo la pestaña Reportes. Hay conexión con PostgreSQL.
Alcance y operaciones incluidas: Generar y visualizar reportes consolidados de préstamos para el seguimiento de la dirección, sin registrar ni modificar nada.

Sección 1: Préstamos atrasados
  Flujo normal de eventos:
   Actor: 1. Elige «Préstamos atrasados», la fecha (por defecto, hoy) y pulsa «Generar reporte».
   Sistema: 2. Busca en PostgreSQL los préstamos sin devolver cuya fecha prevista (fecha del préstamo + 15 días) es anterior a la fecha elegida.
   Sistema: 3. Muestra «Préstamos atrasados al dd/mm/aaaa» con número, carné, lector, código, título, fecha prevista y días de atraso, del mayor atraso al menor. Con los datos de ejemplo salen el 311 (35 días) y el 312 (10 días).
  Flujos alternos:
   1a. Fecha vacía: se usa la fecha de hoy.
   3a. Ningún préstamo está atrasado a esa fecha: la tabla queda vacía.
   2a. Falla PostgreSQL: se muestra qué pasó y qué revisar; no se muestra la tabla.

Sección 2: Total de préstamos activos
  Flujo normal de eventos:
   Actor: 1. Elige «Total de préstamos activos» y pulsa «Generar reporte» (este reporte no usa fecha).
   Sistema: 2. Cuenta en PostgreSQL los préstamos sin fecha real de devolución y muestra una tabla con ese total (7 con los datos de ejemplo).
  Flujos alternos:
   2a. No hay préstamos activos: el total es 0.

Sección 3: Libros disponibles para préstamo a domicilio
  Flujo normal de eventos:
   Actor: 1. Elige «Libros disponibles para préstamo a domicilio» y pulsa «Generar reporte».
   Sistema: 2. Consulta la vista v_libro_disponibilidad y muestra los libros activos que no son de consulta y tienen al menos un ejemplar disponible, por categoría y título: código, título, autor, categoría, ejemplares y disponibles.
  Flujos alternos:
   2a. Ningún libro tiene ejemplares disponibles: la tabla queda vacía.

Sección 4: Los 5 libros más prestados
  Flujo normal de eventos:
   Actor: 1. Elige «Los 5 libros más prestados» y pulsa «Generar reporte».
   Sistema: 2. Cuenta los préstamos de cada libro (activos y devueltos) y muestra los cinco con más préstamos: código, título y veces prestado. Con los datos de ejemplo, LIT-112 «Cecilia Valdés» va primero.
  Flujos alternos:
   2a. Hay menos de cinco libros prestados alguna vez: se muestran solo esos.

Sección 5: Préstamos por categoría y estado
  Flujo normal de eventos:
   Actor: 1. Elige «Préstamos por categoría y estado», la fecha y pulsa «Generar reporte».
   Sistema: 2. Agrupa los préstamos por la categoría del libro y cuenta, a esa fecha, los activos, los atrasados, los devueltos y el total de cada categoría.
  Flujos alternos:
   1a. Fecha vacía: se usa la fecha de hoy.

Poscondiciones: No cambia ningún dato; la tabla del reporte queda en pantalla.
'@
    $desc["CU-05"] = @'
Actor: Directora
Propósito: Saber qué lectores deben libros, cuántos y con cuánto atraso, sin modificar ningún dato.
Resumen: La directora elige el reporte «Lectores morosos» y una fecha. El sistema busca en PostgreSQL los préstamos sin devolver que ya pasaron su fecha prevista, los agrupa por lector y muestra el estado de cada lector, cuántos préstamos atrasados tiene y su mayor atraso.
Referencias: RF-08, RN-07, RNF-10
Precondiciones: La directora inició sesión (CU-00): la ventana principal le muestra solo la pestaña Reportes. Hay conexión con PostgreSQL.
Alcance y operaciones incluidas: Consultar y visualizar el listado de lectores con préstamos atrasados o en mora, incluidos los que superan 30 días, sin registrar ni modificar nada.

Flujo normal de eventos:
   Actor: 1. Elige «Lectores morosos» en la lista de reportes.
   Sistema: 2. Habilita la fecha y propone la de hoy.
   Actor: 3. Deja la fecha o elige otra y pulsa «Generar reporte».
   Sistema: 4. Busca en PostgreSQL los préstamos sin devolver cuya fecha prevista es anterior a esa fecha y los agrupa por lector.
   Sistema: 5. Muestra «Lectores morosos al dd/mm/aaaa» con carné, nombre, estado (activo o suspendido), préstamos atrasados y mayor atraso en días, del mayor atraso al menor. Con los datos de ejemplo salen L-0072, suspendido, y L-0031.
   Sistema: 6. Un lector con un préstamo atrasado más de 30 días aparece como suspendido, porque el sistema le aplica la regla RN-07.
Flujos alternos:
   3a. Fecha vacía: se usa la fecha de hoy.
   5a. No hay morosos a esa fecha: la tabla queda vacía.
   4a. Falla PostgreSQL: se muestra qué pasó y qué revisar; no se muestra la tabla.

Poscondiciones: No cambia ningún dato; la tabla de morosos queda en pantalla.
'@
    $cu = @{}
    $cu["CU-00"] = Elemento $pCU "CU-00 Iniciar sesión" "UseCase" $null $desc["CU-00"]
    $cu["CU-01"] = Elemento $pCU "CU-01 Gestionar libros" "UseCase" $null $desc["CU-01"]
    $cu["CU-02"] = Elemento $pCU "CU-02 Gestionar lectores" "UseCase" $null $desc["CU-02"]
    $cu["CU-03"] = Elemento $pCU "CU-03 Gestionar préstamos" "UseCase" $null $desc["CU-03"]
    $cu["CU-04"] = Elemento $pCU "CU-04 Consultar reportes de préstamos" "UseCase" $null $desc["CU-04"]
    $cu["CU-05"] = Elemento $pCU "CU-05 Consultar lectores morosos" "UseCase" $null $desc["CU-05"]
    $posCU = @{ "CU-01" = 40; "CU-02" = 160; "CU-03" = 280; "CU-00" = 400; "CU-04" = 540; "CU-05" = 660 }
    foreach ($k in $posCU.Keys) { [void](Poner $d $cu[$k] 380 $posCU[$k] 170 90) }
    foreach ($k in "CU-01", "CU-02", "CU-03") { [void](Unir $bib $cu[$k] "Association") }
    [void](Unir $usu $cu["CU-00"] "Association")
    foreach ($k in "CU-04", "CU-05") { [void](Unir $dir $cu[$k] "Association") }

    $cLista = Elemento $kEstr "ListaPrestamos" "Class"
    Atributos $cLista @("cabeza: NodoPrestamo", "tamano: int")
    Operaciones $cLista @("ListaPrestamos()", "insertarFinal(prestamo: Prestamo): void", "eliminar(numero: int): Prestamo", "buscar(numero: int): Prestamo",
        "contiene(numero: int): boolean", "-buscarNodo(numero: int): NodoPrestamo", "buscarPorLector(carneBib: String): ListaPrestamos",
        "contarPorLector(carneBib: String): int", "obtenerAtrasados(fecha: LocalDate): ListaPrestamos", "-anexarSinVerificar(prestamo: Prestamo): void",
        "tamano(): int", "estaVacia(): boolean", "getCabeza(): NodoPrestamo", "vaciar(): void")
    $cNodo = Elemento $kEstr "NodoPrestamo" "Class"
    Atributos $cNodo @("dato: Prestamo", "siguiente: NodoPrestamo")
    Operaciones $cNodo @("NodoPrestamo(dato: Prestamo)", "getDato(): Prestamo", "getSiguiente(): NodoPrestamo", "~setSiguiente(siguiente: NodoPrestamo): void")
    $cPrest = Elemento $kMod "Prestamo" "Class"
    Atributo $cPrest "DIAS_PLAZO" "int" "Public" "15" -Estatico; Atributo $cPrest "DIAS_PARA_SUSPENDER" "int" "Public" "30" -Estatico
    Atributos $cPrest @("numero: int", "carneBib: String", "codigoLibro: String", "fechaPrestamo: LocalDate", "fechaRealDevolucion: LocalDate")
    Operaciones $cPrest @("Prestamo(numero: int, carneBib: String, codigoLibro: String, fechaPrestamo: LocalDate)", "getFechaPrevistaDevolucion(): LocalDate",
        "estaAtrasado(hoy: LocalDate): boolean", "getEstado(hoy: LocalDate): EstadoPrestamo", "diasAtraso(hoy: LocalDate): long",
        "provocaSuspension(hoy: LocalDate): boolean", "registrarDevolucion(fecha: LocalDate): void")
    $cEstP = Elemento $kMod "EstadoPrestamo" "Enumeration"; foreach ($l in @("ACTIVO", "ATRASADO", "DEVUELTO")) { Literal $cEstP $l }
    $cLec = Elemento $kMod "Lector" "Class"
    Atributos $cLec @("carneBib: String", "carneId: String", "nombre: String", "apellidos: String", "estado: EstadoLector")
    Operaciones $cLec @("getNombreCompleto(): String", "estaActivo(): boolean", "suspender(): void", "reactivar(): void")
    $cEstL = Elemento $kMod "EstadoLector" "Enumeration"; foreach ($l in @("ACTIVO", "SUSPENDIDO")) { Literal $cEstL $l }
    $cLib = Elemento $kMod "Libro" "Class"
    Atributos $cLib @("codigo: String", "titulo: String", "categoria: Categoria", "cantidadEjemplares: int", "ejemplaresPrestados: int", "activo: boolean")
    Operaciones $cLib @("getEjemplaresDisponibles(): int", "hayEjemplaresDisponibles(): boolean", "sePuedePrestar(): boolean")
    $cCat = Elemento $kMod "Categoria" "Enumeration"; foreach ($l in @("LITERATURA", "CIENCIA", "HISTORIA", "INFANTIL", "CONSULTA")) { Literal $cCat $l }
    $cVal = Elemento $kMod "Validar" "Class"
    Operaciones $cVal @('$carneBiblioteca(valor: String): String', '$codigoLibro(valor: String): String', '$entero(valor: String, campo: String): int', '$numeroPrestamo(numero: int): int')
    $cRun = Elemento $kExc "RuntimeException" "Class"
    $exc = @{}
    foreach ($n in @("DatoInvalidoException", "ReglaNegocioException", "ElementoNoEncontradoException", "AccesoDatosException")) {
        $x = Elemento $kExc $n "Class"; Operacion $x ("" + $n + "(mensaje: String)"); [void](Unir $x $cRun "Generalization"); $exc[$n] = $x
    }
    [void](Unir $cLista $cNodo "Association" "" $null "1" "0..1" "cabeza" -Navegable)
    [void](Unir $cNodo $cNodo "Association" "" $null "1" "0..1" "siguiente" -Navegable)
    [void](Unir $cNodo $cPrest "Association" "" $null "1" "1" "dato" -Navegable)
    [void](Unir $cPrest $cEstP "Dependency")
    [void](Unir $cLec $cEstL "Association" "" $null "0..*" "1" "estado" -Navegable)
    [void](Unir $cLib $cCat "Association" "" $null "0..*" "1" "categoria" -Navegable)
    [void](Unir $cLista $exc["DatoInvalidoException"] "Dependency" "" "throws")
    [void](Unir $cLista $exc["ElementoNoEncontradoException"] "Dependency" "" "throws")
    [void](Unir $cVal $exc["DatoInvalidoException"] "Dependency" "" "throws")
    $d = Diagrama $pDis "Clases del CU-03: modelo, estructura de datos y excepciones" "Logical" "02_clases_CU03_modelo_y_estructura_de_datos.png" -estilo "OpParams=3;"
    $p1 = Poner $d $cLista 20 20
    $p2 = Poner $d $cNodo ($p1[0] + $p1[2] + 100) 20
    $p3 = Poner $d $cPrest ($p2[0] + $p2[2] + 100) 20
    [void](Poner $d $cEstP ($p3[0] + 40) ($p3[1] + $p3[3] + 50))
    $y2 = [math]::Max($p1[3], $p3[3] + 150) + 90
    $fa = Fila $d @($cLec, $cEstL, $cLib, $cCat, $cVal) 20 $y2 60
    $y3 = $y2 + $fa[1] + 90
    $pr = Poner $d $cRun 500 $y3
    [void](Fila $d @($exc["DatoInvalidoException"], $exc["ReglaNegocioException"], $exc["ElementoNoEncontradoException"], $exc["AccesoDatosException"]) 20 ($y3 + $pr[3] + 80) 40)

    $cServ = Elemento $kServ "BibliotecaServicio" "Class"
    Atributo $cServ "MAXIMO_PRESTAMOS_ACTIVOS" "int" "Public" "3" -Estatico
    Atributos $cServ @("libroDAO: LibroDAO", "lectorDAO: LectorDAO", "prestamoDAO: PrestamoDAO", "reloj: Clock", "lista: ListaPrestamos")
    Operaciones $cServ @("hoy(): LocalDate", "iniciar(): int", "getLista(): ListaPrestamos", "registrarPrestamo(carneBib: String, codigoLibro: String): Prestamo",
        "registrarDevolucion(numero: int): Prestamo", "prestamosDeLector(carneBib: String): ListaPrestamos", "prestamosAtrasados(fecha: LocalDate): ListaPrestamos",
        "totalPrestamosActivos(): int", "aplicarSuspensiones(): int", "-primerPrestamoQueSuspende(carne: String): Prestamo")
    function Interfaz($n, $ops) { $i = Elemento $kDatos $n "Interface"; Operaciones $i $ops; return $i }
    $iLib = Interfaz "LibroDAO" @("buscar(codigo: String): Optional<Libro>")
    $iLec = Interfaz "LectorDAO" @("buscar(carneBib: String): Optional<Lector>", "cambiarEstado(carneBib: String, estado: EstadoLector): void")
    $iPre = Interfaz "PrestamoDAO" @("cargarActivos(): ListaPrestamos", "insertar(carneBib: String, codigoLibro: String, fechaPrestamo: LocalDate): int",
        "registrarDevolucion(numero: int, fechaDevolucion: LocalDate): void")
    $impl = @()
    foreach ($par in @(@("LibroDAOPostgres", $iLib), @("LectorDAOPostgres", $iLec), @("PrestamoDAOPostgres", $iPre))) {
        $m = Elemento $kDatos $par[0] "Class"; Atributo $m "conexion" "ConexionBD"; [void](Unir $m $par[1] "Realisation"); $impl += $m
    }
    $cCon = Elemento $kDatos "ConexionBD" "Class"
    Atributos $cCon @("url: String", "usuario: String", "contrasena: String")
    Operaciones $cCon @("abrir(): Connection")
    $cErr = Elemento $kDatos "ErroresSQL" "Class"
    Operaciones $cErr @('$traducir(e: SQLException, accion: String): RuntimeException')
    foreach ($m in $impl) { [void](Unir $m $cCon "Association" "" $null "0..*" "1" "conexion" -Navegable); [void](Unir $m $cErr "Dependency") }
    [void](Unir $cServ $iLib "Association" "" $null "1" "1" "libroDAO" -Navegable)
    [void](Unir $cServ $iLec "Association" "" $null "1" "1" "lectorDAO" -Navegable)
    [void](Unir $cServ $iPre "Association" "" $null "1" "1" "prestamoDAO" -Navegable)
    [void](Unir $cServ $cLista "Association" "" $null "1" "1" "lista" -Navegable)
    [void](Unir $cServ $cVal "Dependency")
    $cPPre = Elemento $kVista "PrestamosPestana" "Class"
    Atributos $cPPre @("servicio: BibliotecaServicio", "dibujo: ListaEnlazadaVista", "campoCarne: TextField", "campoCodigo: TextField", "campoNumero: TextField")
    Operaciones $cPPre @("-registrarPrestamo(): void", "-registrarDevolucion(): void", "-consultarPorLector(): void", "-consultarAtrasados(): void", "refrescar(): void")
    $cDib = Elemento $kVista "ListaEnlazadaVista" "Class"; Operaciones $cDib @("dibujar(lista: ListaPrestamos, hoy: LocalDate, resaltado: int, marcados: ListaPrestamos): void")
    $cDlg = Elemento $kVista "Dialogos" "Class"; Operaciones $cDlg @('$ejecutar(accion: Supplier<T>): Optional<T>', '$mostrarError(e: RuntimeException): void', '$mensajeDe(e: RuntimeException): String', '$confirmar(titulo: String, mensaje: String): boolean')
    $xTab = Elemento $kExt "Tab" "Class"
    [void](Unir $cPPre $xTab "Generalization")
    [void](Unir $cPPre $cServ "Association" "" $null "1" "1" "servicio" -Navegable)
    [void](Unir $cPPre $cDib "Association" "" $null "1" "1" "dibujo" -Navegable)
    [void](Unir $cPPre $cDlg "Dependency")
    $d = Diagrama $pDis "Clases del CU-03: interfaz, servicio y acceso a datos" "Logical" "03_clases_CU03_interfaz_servicio_y_datos.png" -estilo "OpParams=3;"
    $f1 = Fila $d @($cPPre, $cDib, $cDlg, $xTab) 20 20 60
    $y2 = $f1[1] + 100
    $ps = Poner $d $cServ 20 $y2
    [void](Poner $d $cLista ($ps[0] + $ps[2] + 120) $y2)
    $y3 = $y2 + $ps[3] + 100
    $fi = Fila $d @($iLib, $iLec, $iPre) 20 $y3 70
    $y4 = $y3 + $fi[1] + 90
    for ($k = 0; $k -lt $impl.Count; $k++) { [void](Poner $d $impl[$k] $fi[2][$k][0] $y4) }
    [void](Fila $d @($cCon, $cErr) 20 ($y4 + 130) 120)

    $d = Diagrama $pSeq "Secuencia del CU-03: registrar préstamo (flujo normal)" "Sequence" "04_secuencia_CU03_registrar_prestamo.png"
    $bib = Elemento $pSeq "Bibliotecaria" "Actor"; $ui = Vida $pSeq ":PrestamosPestana" "boundary"; $dl = Vida $pSeq ":Dialogos" "boundary"
    $sv = Vida $pSeq ":BibliotecaServicio" "control"; $va = Vida $pSeq ":Validar"; $le = Vida $pSeq ":LectorDAOPostgres"; $li = Vida $pSeq "lista: ListaPrestamos" "entity"
    $lb = Vida $pSeq ":LibroDAOPostgres"; $pd = Vida $pSeq ":PrestamoDAOPostgres"; $pp = Vida $pSeq "p: Prestamo" "entity"; $dv = Vida $pSeq ":ListaEnlazadaVista" "boundary"
    Lineas $d @($bib, $ui, $dl, $sv, $va, $le, $li, $lb, $pd, $pp, $dv) 20 160 860
    Mensaje $d $bib $ui "pulsa Registrar préstamo (L-0045, LIT-112)"
    Mensaje $d $ui $dl "ejecutar(() -> registrarPrestamo(...))"
    Mensaje $d $dl $sv "registrarPrestamo(""L-0045"", ""LIT-112"")"
    Mensaje $d $sv $va "carneBiblioteca(""L-0045"")"
    Mensaje $d $va $sv "L-0045 (formato correcto)" -Retorno
    Mensaje $d $sv $va "codigoLibro(""LIT-112"")"
    Mensaje $d $va $sv "LIT-112 (formato correcto)" -Retorno
    Mensaje $d $sv $le "buscar(""L-0045"")"
    Mensaje $d $le $sv "lector (existe y está activo)" -Retorno
    Mensaje $d $sv $sv "primerPrestamoQueSuspende(""L-0045"") (RN-07)"
    Mensaje $d $sv $li "contarPorLector(""L-0045"")"
    Mensaje $d $li $sv "1 (menos de 3)" -Retorno
    Mensaje $d $sv $lb "buscar(""LIT-112"")"
    Mensaje $d $lb $sv "libro (activo, no es de consulta, 2 disponibles)" -Retorno
    Mensaje $d $sv $pd "insertar(""L-0045"", ""LIT-112"", hoy)"
    Mensaje $d $pd $sv "318 (número asignado por PostgreSQL)" -Retorno
    Mensaje $d $sv $pp "«create» Prestamo(318, ""L-0045"", ""LIT-112"", hoy)"
    Mensaje $d $sv $li "insertarFinal(p)"
    Mensaje $d $sv $dl "p (préstamo 318)" -Retorno
    Mensaje $d $dl $ui "Optional(p)" -Retorno
    Mensaje $d $ui $ui "refrescar()"
    Mensaje $d $ui $dv "dibujar(lista, hoy, 318, null)"

    $d = Diagrama $pSeq "Secuencia del CU-03: validación de entradas y manejo de errores" "Sequence" "05_secuencia_CU03_validaciones_y_errores.png"
    $bib = Elemento $pSeq "Bibliotecaria" "Actor"; $ui = Vida $pSeq ":PrestamosPestana" "boundary"; $dl = Vida $pSeq ":Dialogos" "boundary"
    $sv = Vida $pSeq ":BibliotecaServicio" "control"; $va = Vida $pSeq ":Validar"; $le = Vida $pSeq ":LectorDAOPostgres"; $li = Vida $pSeq "lista: ListaPrestamos" "entity"
    $lb = Vida $pSeq ":LibroDAOPostgres"; $pd = Vida $pSeq ":PrestamoDAOPostgres"; $er = Vida $pSeq ":ErroresSQL"; $al = Vida $pSeq ":Alert" "boundary"
    Lineas $d @($bib, $ui, $dl, $sv, $va, $le, $li, $lb, $pd, $er, $al) 20 160 900
    Mensaje $d $bib $ui "pulsa Registrar préstamo (carné, código)"
    Mensaje $d $ui $dl "ejecutar(() -> registrarPrestamo(...))"
    Mensaje $d $dl $sv "registrarPrestamo(carné, código)"
    Mensaje $d $sv $va "carneBiblioteca(carné)"
    Mensaje $d $va $va "[no es L-0000] lanzar DatoInvalidoException(""... por ejemplo, L-0045"")"
    Mensaje $d $sv $va "codigoLibro(código)"
    Mensaje $d $va $va "[no es AAA-000] lanzar DatoInvalidoException(""... por ejemplo, LIT-112"")"
    Mensaje $d $sv $le "buscar(carné)"
    Mensaje $d $sv $sv "[no existe] lanzar ElementoNoEncontradoException(""No existe ningún lector..."")"
    Mensaje $d $sv $sv "[suspendido o atraso > 30 días] lanzar ReglaNegocioException(""...está suspendido..."")"
    Mensaje $d $sv $li "contarPorLector(carné)"
    Mensaje $d $sv $sv "[3 o más] lanzar ReglaNegocioException(""...ya tiene 3 préstamos activos"")"
    Mensaje $d $sv $lb "buscar(código)"
    Mensaje $d $sv $sv "[no existe] lanzar ElementoNoEncontradoException(""No existe ningún libro..."")"
    Mensaje $d $sv $sv "[de baja, de consulta o sin ejemplares] lanzar ReglaNegocioException(motivo)"
    Mensaje $d $sv $pd "insertar(carné, código, hoy)"
    Mensaje $d $pd $er "[falla PostgreSQL] traducir(e, ""registrar el préstamo"")"
    Mensaje $d $er $pd "excepción (P0001 -> ReglaNegocio, 23505 -> DatoInvalido, 08xxx -> AccesoDatos)" -Retorno
    Mensaje $d $sv $dl "excepción (cualquiera de las anteriores; la lista no cambia)" -Retorno
    Mensaje $d $dl $dl "mostrarError(e)"
    Mensaje $d $dl $al "«create» Alert(tipo, título según la excepción, mensaje)"
    Mensaje $d $al $bib "muestra el mensaje claro (espera Aceptar)"

    $d = Diagrama $pSeq "Secuencia del CU-03: registrar devolución" "Sequence" "06_secuencia_CU03_registrar_devolucion.png"
    $bib = Elemento $pSeq "Bibliotecaria" "Actor"
    $v = @($bib, (Vida $pSeq ":PrestamosPestana" "boundary"), (Vida $pSeq ":Validar"), (Vida $pSeq "lista: ListaPrestamos" "entity"), (Vida $pSeq ":Dialogos" "boundary"),
        (Vida $pSeq ":BibliotecaServicio" "control"), (Vida $pSeq ":PrestamoDAOPostgres"), (Vida $pSeq "p: Prestamo" "entity"), (Vida $pSeq ":ListaEnlazadaVista" "boundary"))
    Lineas $d $v 20 170 720
    Mensaje $d $v[0] $v[1] "escribe 318 y pulsa Registrar devolución"
    Mensaje $d $v[1] $v[2] "entero(""318"", ""el número de préstamo"")"
    Mensaje $d $v[2] $v[1] "318" -Retorno
    Mensaje $d $v[1] $v[3] "buscar(318)"
    Mensaje $d $v[3] $v[1] "p (o ElementoNoEncontradoException)" -Retorno
    Mensaje $d $v[1] $v[4] "confirmar(""¿Registrar la devolución del préstamo 318?"", ...)"
    Mensaje $d $v[4] $v[1] "true" -Retorno
    Mensaje $d $v[1] $v[5] "registrarDevolucion(318)"
    Mensaje $d $v[5] $v[6] "registrarDevolucion(318, hoy)"
    Mensaje $d $v[5] $v[3] "eliminar(318)"
    Mensaje $d $v[5] $v[7] "registrarDevolucion(hoy)"
    Mensaje $d $v[5] $v[1] "p (devuelto)" -Retorno
    Mensaje $d $v[1] $v[1] "refrescar(); avisar(""Devolución registrada: préstamo 318 ..."")"
    Mensaje $d $v[1] $v[8] "dibujar(lista, hoy, 0, null)"

    $pCon = Paquete $pBD "Modelo conceptual"
    $pFis = Paquete $pBD "Modelo físico (PostgreSQL)"
    $kTab = Paquete $pFis "Tablas"
    $kVis = Paquete $pFis "Vistas"
    $kFun = Paquete $pFis "Funciones"
    $kSec = Paquete $pFis "Secuencias"
    $kCon = Paquete $pFis "Consultas"

    $dDER = Diagrama $pCon "Diagrama entidad-relación" "Logical" "07_DER.png"
    $dDER.StyleEx = $(if ($dDER.StyleEx -match "MDGDgm=") { $dDER.StyleEx -replace "MDGDgm=[^;]*;", "MDGDgm=ERD_dp::ERD_DP;" } else { $dDER.StyleEx + "MDGDgm=ERD_dp::ERD_DP;" }); [void]$dDER.Update()
    function Entidad($n, $x, $y) {
        $e = Elemento $pCon $n "Class"; $e.StereotypeEx = "ERD::ERD_Entity"; [void]$e.Update(); [void]$e.SynchTaggedValues("ERD", "ERD_Entity")
        [void](Poner $dDER $e $x $y 130 60); return $e
    }
    function AtributoDER($ent, $n, $x, $y, $w, $h, $tipo = "normal") {
        $e = Elemento $pCon $n "Class"; $e.StereotypeEx = "ERD::ERD_Attribute"; [void]$e.Update(); [void]$e.SynchTaggedValues("ERD", "ERD_Attribute")
        $e.TaggedValues.Refresh(); foreach ($tv in $e.TaggedValues) { if ($tv.Name -eq "attributeType") { $tv.Value = $tipo; [void]$tv.Update() } }
        [void](Poner $dDER $e $x $y $w $h)
        $c = $ent.Connectors.AddNew("", "Association"); $c.SupplierID = $e.ElementID; $c.StereotypeEx = "ERD::ERD_Connector"; [void]$c.Update()
    }
    function RelacionDER($a, $b, $n, $cardA, $cardB) {
        $c = $a.Connectors.AddNew($n, "Association"); $c.SupplierID = $b.ElementID; $c.StereotypeEx = "ERD::ERD_Relationship"
        $c.ClientEnd.Cardinality = $cardA; $c.SupplierEnd.Cardinality = $cardB; [void]$c.ClientEnd.Update(); [void]$c.SupplierEnd.Update(); [void]$c.Update()
    }
    $ePreD = Entidad "Préstamo" 491 239
    $eLibD = Entidad "Libro" 225 403
    $eLecD = Entidad "Lector" 774 394
    RelacionDER $eLibD $ePreD "Libro-Préstamo" "1" "m"
    RelacionDER $eLecD $ePreD "Lector-Préstamo" "1" "n"
    AtributoDER $ePreD "Número de préstamo" 638 102 120 82 "primaryKey"
    AtributoDER $ePreD "Fecha del préstamo" 698 205 120 76
    AtributoDER $ePreD "Fecha real de devolución" 345 106 120 76
    AtributoDER $ePreD "Fecha prevista de devolución" 489 76 120 84 "derived"
    AtributoDER $ePreD "Estado del préstamo" 301 207 120 60 "derived"
    AtributoDER $eLibD "Código" 74 323 120 60 "primaryKey"
    AtributoDER $eLibD "Título" 83 410 120 60
    AtributoDER $eLibD "Autor" 145 269 120 60
    AtributoDER $eLibD "Editorial" 262 487 120 60
    AtributoDER $eLibD "Año de edición" 136 482 109 60
    AtributoDER $eLibD "Categoría" 370 380 120 60
    AtributoDER $eLibD "Cantidad de ejemplares" 387 453 120 60
    AtributoDER $eLibD "Ejemplares disponibles" 263 300 120 60 "derived"
    AtributoDER $eLibD "Activo" 5 478 115 60
    AtributoDER $eLecD "Carné de biblioteca" 921 463 120 75 "primaryKey"
    AtributoDER $eLecD "Carné de identidad" 949 388 120 60
    AtributoDER $eLecD "Nombre" 847 255 120 76
    AtributoDER $eLecD "Apellidos" 940 312 120 60
    AtributoDER $eLecD "Dirección" 720 288 120 60
    AtributoDER $eLecD "Teléfono" 628 398 120 60
    AtributoDER $eLecD "Fecha de inscripción" 795 484 120 60
    AtributoDER $eLecD "Estado del lector" 661 474 120 60

    $sqlCreacion = Get-Content (Join-Path (Split-Path $Sql -Parent) "01_creacion.sql") -Raw -Encoding UTF8
    function SqlDe($patron) { $m = [regex]::Match($sqlCreacion, $patron, "Singleline"); if (-not $m.Success) { throw "No se encontró en 01_creacion.sql: $patron" }; return ($m.Value.Trim() -replace "\r?\n", "`r`n") }
    function ObjetoBD($paq, $n, $estereotipo, $codigo) { $o = Elemento $paq $n "Class" $estereotipo $codigo; $o.Gentype = "PostgreSQL"; [void]$o.Update(); return $o }
    function Tabla($n) { $t = Elemento $kTab $n "Table"; $t.Gentype = "PostgreSQL"; $t.Notes = (SqlDe ("CREATE TABLE " + $n + " \(.*?\n\);")); [void]$t.Update(); return $t }
    $tLib = Tabla "libro"
    Columna $tLib "codigo" "VARCHAR" 10 -Pk; Columna $tLib "titulo" "VARCHAR" 150 -NoNulo; Columna $tLib "autor" "VARCHAR" 100 -NoNulo
    Columna $tLib "anio_edicion" "SMALLINT" -NoNulo; Columna $tLib "editorial" "VARCHAR" 100 -NoNulo; Columna $tLib "categoria" "VARCHAR" 15 -NoNulo
    Columna $tLib "cantidad_ejemplares" "SMALLINT" -NoNulo; Columna $tLib "activo" "BOOLEAN" -NoNulo
    Restriccion $tLib "pk_libro" "PK" @("codigo"); Restriccion $tLib "ck_libro_codigo" "check" @("codigo")
    Restriccion $tLib "ck_libro_titulo" "check" @("titulo"); Restriccion $tLib "ck_libro_autor" "check" @("autor"); Restriccion $tLib "ck_libro_editorial" "check" @("editorial")
    Restriccion $tLib "ck_libro_anio" "check" @("anio_edicion"); Restriccion $tLib "ck_libro_categoria" "check" @("categoria")
    Restriccion $tLib "ck_libro_cantidad" "check" @("cantidad_ejemplares")
    Restriccion $tLib "trg_validar_cantidad_libro" "trigger" @()
    $tLec = Tabla "lector"
    Columna $tLec "carne_bib" "VARCHAR" 10 -Pk; Columna $tLec "carne_id" "CHAR" 11 -NoNulo -Unico; Columna $tLec "nombre" "VARCHAR" 50 -NoNulo
    Columna $tLec "apellidos" "VARCHAR" 80 -NoNulo; Columna $tLec "direccion" "VARCHAR" 150 -NoNulo; Columna $tLec "telefono" "CHAR" 8
    Columna $tLec "fecha_inscripcion" "DATE" -NoNulo; Columna $tLec "estado" "VARCHAR" 10 -NoNulo
    Restriccion $tLec "pk_lector" "PK" @("carne_bib"); Restriccion $tLec "uq_lector_carne_id" "unique" @("carne_id")
    Restriccion $tLec "ck_lector_carne_bib" "check" @("carne_bib"); Restriccion $tLec "ck_lector_carne_id" "check" @("carne_id")
    Restriccion $tLec "ck_lector_nombre" "check" @("nombre"); Restriccion $tLec "ck_lector_apellidos" "check" @("apellidos"); Restriccion $tLec "ck_lector_direccion" "check" @("direccion")
    Restriccion $tLec "ck_lector_telefono" "check" @("telefono"); Restriccion $tLec "ck_lector_estado" "check" @("estado")
    $tPre = Tabla "prestamo"
    Columna $tPre "num_prestamo" "INTEGER" -Pk; Columna $tPre "fecha_prestamo" "DATE" -NoNulo; Columna $tPre "fecha_real_devolucion" "DATE"
    Columna $tPre "codigo" "VARCHAR" 10 -NoNulo -Fk; Columna $tPre "carne_bib" "VARCHAR" 10 -NoNulo -Fk
    Restriccion $tPre "pk_prestamo" "PK" @("num_prestamo")
    Restriccion $tPre "fk_prestamo_libro" "FK" @("codigo"); Restriccion $tPre "fk_prestamo_lector" "FK" @("carne_bib")
    Restriccion $tPre "ck_prestamo_fechas" "check" @("fecha_prestamo", "fecha_real_devolucion")
    Restriccion $tPre "ix_prestamo_lector" "index" @("carne_bib"); Restriccion $tPre "ix_prestamo_libro" "index" @("codigo")
    Restriccion $tPre "ix_prestamo_activo_lector" "index" @("carne_bib"); Restriccion $tPre "ix_prestamo_activo_libro" "index" @("codigo")
    Restriccion $tPre "trg_validar_prestamo" "trigger" @()
    $tUsu = Tabla "usuario"
    Columna $tUsu "id_usuario" "INTEGER" -Pk; Columna $tUsu "nombre_usuario" "VARCHAR" 30 -NoNulo -Unico; Columna $tUsu "hash_contrasena" "CHAR" 64 -NoNulo
    Columna $tUsu "sal" "VARCHAR" 64 -NoNulo; Columna $tUsu "rol" "VARCHAR" 15 -NoNulo; Columna $tUsu "nombre_completo" "VARCHAR" 100 -NoNulo
    Restriccion $tUsu "pk_usuario" "PK" @("id_usuario"); Restriccion $tUsu "uq_usuario_nombre" "unique" @("nombre_usuario")
    Restriccion $tUsu "ck_usuario_nombre" "check" @("nombre_usuario"); Restriccion $tUsu "ck_usuario_hash" "check" @("hash_contrasena")
    Restriccion $tUsu "ck_usuario_sal" "check" @("sal"); Restriccion $tUsu "ck_usuario_rol" "check" @("rol"); Restriccion $tUsu "ck_usuario_nombre_completo" "check" @("nombre_completo")
    [void](Unir $tPre $tLib "Association" "fk_prestamo_libro" "FK" "0..*" "1")
    [void](Unir $tPre $tLec "Association" "fk_prestamo_lector" "FK" "0..*" "1")
    $vPre = ObjetoBD $kVis "v_prestamo" "view" (SqlDe "CREATE VIEW v_prestamo AS.*?;")
    $vLib = ObjetoBD $kVis "v_libro_disponibilidad" "view" (SqlDe "CREATE VIEW v_libro_disponibilidad AS.*?;")
    [void](Unir $vPre $tPre "Dependency"); [void](Unir $vLib $tLib "Dependency"); [void](Unir $vLib $tPre "Dependency")
    $fVal = ObjetoBD $kFun "fn_validar_prestamo()" "function" (SqlDe "CREATE FUNCTION fn_validar_prestamo\(\).*?\$\$;")
    $fCan = ObjetoBD $kFun "fn_validar_cantidad_libro()" "function" (SqlDe "CREATE FUNCTION fn_validar_cantidad_libro\(\).*?\$\$;")
    $fSus = ObjetoBD $kFun "fn_suspender_morosos(p_fecha DATE)" "function" (SqlDe "CREATE FUNCTION fn_suspender_morosos\(.*?\$\$;")
    $sNum = ObjetoBD $kSec "prestamo_num_prestamo_seq" "dbsequence" (SqlDe "CREATE SEQUENCE prestamo_num_prestamo_seq.*?;")
    [void](Unir $tPre $fVal "Dependency" "trg_validar_prestamo"); [void](Unir $tLib $fCan "Dependency" "trg_validar_cantidad_libro")
    [void](Unir $fVal $sNum "Dependency"); [void](Unir $fSus $tLec "Dependency"); [void](Unir $fSus $tPre "Dependency")
    $dF = Diagrama $pFis "Modelo de datos físico (PostgreSQL)" "Logical" "08_modelo_de_datos_fisico.png" -estilo "OpParams=3;"
    $ft = Fila $dF @($tLib, $tPre, $tLec, $tUsu) 30 30 80
    $y2 = 30 + $ft[1] + 90
    $fv = Fila $dF @($vPre, $vLib, $sNum) 30 $y2 80
    [void](Fila $dF @($fVal, $fCan, $fSus) 30 ($y2 + $fv[1] + 70) 80)

    $dQ = Diagrama $pFis "Consultas SQL modeladas" "Logical" "09_consultas_SQL.png" -SinDetalle
    $contenidoSql = Get-Content $Sql -Raw -Encoding UTF8
    $sentencias = @([regex]::Split($contenidoSql, ';\s*\r?\n') | Where-Object { $_.Trim() -match '^SELECT' })
    $titulos = @("C1 Préstamos activos de un lector", "C2 Préstamos atrasados con días de atraso", "C3 Total de préstamos activos",
        "C4 Lectores morosos", "C5 Libros disponibles para préstamo a domicilio", "C6 Lectores activos que deben suspenderse",
        "C7 Los 5 libros más prestados", "C8 Préstamos por categoría y estado")
    $usa = @(@($vPre, $tLib), @($tPre, $tLec, $tLib), @($tPre), @($vPre, $tLec), @($vLib), @($tLec, $tPre), @($tLib, $tPre), @($vPre, $tLib))
    if ($sentencias.Count -ne 8) { throw "03_consultas.sql debe tener 8 consultas" }
    $fb = Fila $dQ @($tLib, $tPre, $tLec, $vPre, $vLib) 40 260 70
    for ($k = 0; $k -lt 8; $k++) {
        $q = ObjetoBD $kCon $titulos[$k] "view" (($sentencias[$k].Trim() + ";") -replace "\r?\n", "`r`n")
        foreach ($u in $usa[$k]) { [void](Unir $q $u "Dependency") }
        $x = 40 + ($k % 4) * 300; $y = $(if ($k -lt 4) { 40 } else { 480 })
        [void](Poner $dQ $q $x $y 270 60)
    }

    [void]$repo.Execute("UPDATE t_object SET GenType = 'Java' WHERE Object_Type IN ('Class', 'Interface', 'Enumeration') AND (Stereotype IS NULL OR Stereotype NOT IN ('table', 'view', 'function', 'dbsequence'))")
    $resultado = Exportar $repo $Imagenes
    for ($i = $repo.Models.Count - 1; $i -ge 0; $i--) {
        if ($repo.Models.GetAt($i).Name -ne "Biblioteca Municipal - Equipo 1") { $repo.Models.DeleteAt($i, $false) }
    }
    [void]$repo.Models.Refresh()
    $resultado
} finally {
    $repo.CloseFile()
    $repo.Exit()
}
