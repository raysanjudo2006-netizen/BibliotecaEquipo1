$script:TEXTO = @{}
$script:DIAGRAMAS = New-Object System.Collections.ArrayList

function Paquete($padre, $nombre) {
    $p = $padre.Packages.AddNew($nombre, "")
    [void]$p.Update(); [void]$padre.Packages.Refresh()
    return $p
}

function Elemento($paq, $nombre, $tipo, $estereotipo = $null, $notas = $null) {
    $e = $paq.Elements.AddNew($nombre, $tipo)
    if ($estereotipo) { $e.Stereotype = $estereotipo }
    if ($notas) { $e.Notes = $notas }
    [void]$e.Update(); [void]$paq.Elements.Refresh()
    $script:TEXTO[$e.ElementID] = New-Object System.Collections.ArrayList
    [void]$script:TEXTO[$e.ElementID].Add($nombre)
    return $e
}

function Atributo($e, $nombre, $tipo = "", $vis = "Private", $inicial = $null, [switch]$Estatico, $estereotipo = $null) {
    $pos = $e.Attributes.Count
    $a = $e.Attributes.AddNew($nombre, $tipo)
    $a.Pos = $pos
    $a.Visibility = $vis
    if ($inicial) { $a.Default = $inicial }
    if ($Estatico) { $a.IsStatic = $true }
    if ($estereotipo) { $a.Stereotype = $estereotipo }
    [void]$a.Update(); [void]$e.Attributes.Refresh()
    $t = "- " + $nombre
    if ($tipo) { $t += ": " + $tipo }
    if ($inicial) { $t += " = " + $inicial }
    if ($estereotipo) { $t = "«" + $estereotipo + "» " + $t }
    [void]$script:TEXTO[$e.ElementID].Add($t)
}

function Atributos($e, $lista) {
    foreach ($par in $lista) {
        $p = $par.Split(":")
        Atributo $e $p[0].Trim() $(if ($p.Count -gt 1) { $p[1].Trim() } else { "" })
    }
}

function Operacion($e, $firma, $vis = "Public", $estereotipo = $null, [switch]$Estatico) {
    if ($firma -notmatch '^\s*([^\(]+)\((.*)\)\s*(?::\s*(.+))?$') { throw "Firma inválida: $firma" }
    $nombre = $Matches[1].Trim(); $params = $Matches[2]; $ret = if ($Matches[3]) { $Matches[3].Trim() } else { "" }
    $pos = $e.Methods.Count
    $m = $e.Methods.AddNew($nombre, $ret)
    $m.Pos = $pos
    $m.Visibility = $vis
    if ($Estatico) { $m.IsStatic = $true }
    if ($estereotipo) { $m.Stereotype = $estereotipo }
    [void]$m.Update()
    $i = 0
    if ($params.Trim()) {
        foreach ($par in $params.Split(",")) {
            $partes = $par.Split(":")
            $pa = $m.Parameters.AddNew($partes[0].Trim(), $(if ($partes.Count -gt 1) { $partes[1].Trim() } else { "" }))
            $pa.Position = $i; [void]$pa.Update(); $i++
        }
        [void]$m.Parameters.Refresh()
    }
    [void]$e.Methods.Refresh()
    $t = "+ " + $firma
    if ($estereotipo) { $t = "«" + $estereotipo + "» " + $t }
    [void]$script:TEXTO[$e.ElementID].Add($t)
}

function Operaciones($e, $lista) {
    foreach ($f in $lista) {
        if ($f.StartsWith("-")) { Operacion $e $f.Substring(1) "Private" }
        elseif ($f.StartsWith("~")) { Operacion $e $f.Substring(1) "Package" }
        elseif ($f.StartsWith("$")) { Operacion $e $f.Substring(1) "Public" -Estatico }
        else { Operacion $e $f }
    }
}

function Literal($e, $nombre) {
    $pos = $e.Attributes.Count; $a = $e.Attributes.AddNew($nombre, ""); $a.Pos = $pos; $a.Stereotype = "enum"; [void]$a.Update(); [void]$e.Attributes.Refresh()
    [void]$script:TEXTO[$e.ElementID].Add($nombre)
}

function Columna($t, $nombre, $tipo, $largo = $null, [switch]$Pk, [switch]$NoNulo, [switch]$Unico, [switch]$Fk) {
    $pos = $t.Attributes.Count
    $a = $t.Attributes.AddNew($nombre, $tipo)
    $a.Pos = $pos
    $a.Stereotype = "column"
    if ($largo) { $a.Length = $largo }
    $a.IsOrdered = [bool]$Pk; $a.AllowDuplicates = [bool]($NoNulo -or $Pk); $a.IsStatic = [bool]$Unico; $a.IsCollection = [bool]$Fk
    $a.Visibility = "Public"
    [void]$a.Update(); [void]$t.Attributes.Refresh()
    $txt = "«column» " + $nombre + ": " + $tipo
    if ($largo) { $txt += "(" + $largo + ")" }
    [void]$script:TEXTO[$t.ElementID].Add("PK FK " + $txt)
}

function Restriccion($t, $nombre, $estereotipo, $columnas) {
    $m = $t.Methods.AddNew($nombre, ""); $m.Stereotype = $estereotipo; $m.Visibility = "Public"; [void]$m.Update()
    $i = 0
    foreach ($c in $columnas) { $pa = $m.Parameters.AddNew($c, ""); $pa.Position = $i; [void]$pa.Update(); $i++ }
    [void]$m.Parameters.Refresh(); [void]$t.Methods.Refresh()
    [void]$script:TEXTO[$t.ElementID].Add("«" + $estereotipo + "» + " + $nombre + "(" + ($columnas -join ", ") + ")")
}

function Diagrama($paq, $nombre, $tipo, $archivo, [switch]$SinDetalle, $estilo = "") {
    $d = $paq.Diagrams.AddNew($nombre, $tipo)
    $d.ExtendedStyle = $estilo
    if ($SinDetalle) { $d.ExtendedStyle = "HideAtts=1;HideOps=1;" + $estilo }
    [void]$d.Update(); [void]$paq.Diagrams.Refresh()
    [void]$script:DIAGRAMAS.Add(@($d.DiagramID, $archivo))
    return $d
}

function Medidas($e, [switch]$SoloNombre) {
    $lineas = $script:TEXTO[$e.ElementID]
    $max = 0
    $usar = if ($SoloNombre) { @($lineas[0]) } else { $lineas }
    foreach ($l in $usar) { if ($l.Length -gt $max) { $max = $l.Length } }
    $ancho = [int][math]::Max(120, $max * 6.4 + 34)
    $cuerpo = if ($SoloNombre) { 0 } else { $lineas.Count - 1 }
    $alto = 44 + 15 * $cuerpo
    if ($e.Stereotype -or $e.Type -eq "Interface" -or $e.Type -eq "Enumeration") { $alto += 14 }
    if (-not $SoloNombre -and $e.Attributes.Count -gt 0) { $alto += 8 }
    if (-not $SoloNombre -and $e.Methods.Count -gt 0) { $alto += 8 }
    return @($ancho, $alto)
}

function Poner($d, $e, $x, $y, $w = 0, $h = 0) {
    if ($w -eq 0) {
        $m = Medidas $e -SoloNombre:($d.ExtendedStyle -like "*HideOps=1*"); $w = $m[0]; $h = $m[1]
        if ($e.PackageID -ne $d.PackageID) {
            $largo = ($repo.GetPackageByID($e.PackageID).Name.Length + 2 + $e.Name.Length) * 7.4 + 40
            if ($largo -gt $w) { $w = [int]$largo }
        }
    }
    $o = $d.DiagramObjects.AddNew("l=$x;r=$($x + $w);t=$y;b=$($y + $h);", "")
    $o.ElementID = $e.ElementID
    $script:ULTIMO = $o
    [void]$o.Update(); [void]$d.DiagramObjects.Refresh()
    return @($x, $y, $w, $h)
}

function Fondo($seq) { $script:ULTIMO.Sequence = $seq; [void]$script:ULTIMO.Update() }

function Unir($a, $b, $tipo, $nombre = "", $estereotipo = $null, $cardA = $null, $cardB = $null, $rolB = $null, [switch]$Navegable, $subtipo = $null) {
    $c = $a.Connectors.AddNew($nombre, $tipo)
    $c.SupplierID = $b.ElementID
    if ($estereotipo) { $c.Stereotype = $estereotipo }
    if ($subtipo) { $c.Subtype = $subtipo }
    if ($cardA) { $c.ClientEnd.Cardinality = $cardA }
    if ($cardB) { $c.SupplierEnd.Cardinality = $cardB }
    if ($rolB) { $c.SupplierEnd.Role = $rolB }
    if ($Navegable) { $c.Direction = "Source -> Destination"; $c.SupplierEnd.Navigable = "Navigable"; $c.ClientEnd.Navigable = "Non-Navigable" }
    [void]$c.ClientEnd.Update(); [void]$c.SupplierEnd.Update()
    [void]$c.Update(); [void]$a.Connectors.Refresh()
    return $c
}

function Fila($d, $elementos, $x0, $y, $hueco = 70) {
    $x = $x0; $max = 0; $pos = @()
    foreach ($e in $elementos) { $p = Poner $d $e $x $y; $pos += , $p; $x += $p[2] + $hueco; if ($p[3] -gt $max) { $max = $p[3] } }
    return , @($x, $max, $pos)
}

function Mensaje($d, $a, $b, $texto, [switch]$Retorno) {
    $c = $a.Connectors.AddNew($texto, "Sequence")
    $c.SupplierID = $b.ElementID; $c.DiagramID = $d.DiagramID; $c.SequenceNo = $script:ORDEN
    [void]$c.Update(); [void]$a.Connectors.Refresh()
    if ($Retorno) { $repo.Execute("UPDATE t_connector SET PDATA4 = '1' WHERE Connector_ID = " + $c.ConnectorID) }
    $script:ORDEN++
}

function Lineas($d, $elementos, $x0 = 30, $paso = 175, $alto = 560) {
    $script:ORDEN = 1
    $x = $x0
    foreach ($e in $elementos) {
        $w = if ($e.Type -eq "Actor") { 40 } else { [int][math]::Max(110, $e.Name.Length * 6.6 + 24) }
        [void](Poner $d $e ($x + [int](($paso - 20 - $w) / 2)) 40 $w $alto)
        $x += $paso
    }
}

function Caja($paq, $d, $nombre, $tipo, $x, $y, $w, $h, $estereotipo = $null, $seq = 0, $notas = $null) {
    $e = Elemento $paq $nombre $tipo $estereotipo $notas
    [void](Poner $d $e $x $y $w $h)
    if ($seq) { Fondo $seq }
    return $e
}

function NodoEstado($paq, $d, $subtipo, $x, $y, $lado = 22) {
    $e = Elemento $paq "" "StateNode"
    $e.Subtype = $subtipo; [void]$e.Update()
    [void](Poner $d $e $x $y $lado $lado)
    return $e
}

function Flujo($a, $b, $guarda = "") {
    $texto = if ($guarda) { "[" + $guarda + "]" } else { "" }
    $c = $a.Connectors.AddNew($texto, "ControlFlow")
    $c.SupplierID = $b.ElementID
    [void]$c.Update(); [void]$a.Connectors.Refresh()
}

function Transicion($a, $b, $texto) {
    $c = $a.Connectors.AddNew($texto, "StateFlow")
    $c.SupplierID = $b.ElementID
    [void]$c.Update(); [void]$a.Connectors.Refresh()
}

function Calles($paq, $d, $alto) {
    [void](Caja $paq $d "Bibliotecaria" "ActivityPartition" 20 20 330 $alto $null 9)
    [void](Caja $paq $d "Sistema" "ActivityPartition" 350 20 620 $alto $null 9)
}

function Accion($paq, $d, $texto, $x, $y, $w = 200, $h = 50) { return Caja $paq $d $texto "Action" $x $y $w $h }
function Pregunta($paq, $d, $texto, $x, $y) { return Caja $paq $d $texto "Decision" $x $y 40 40 }

function Vida($paq, $nombre, $estereotipo = $null) { return Elemento $paq $nombre "Sequence" $estereotipo }

function Exportar($repo, $carpeta) {
    $resultado = @()
    foreach ($par in $script:DIAGRAMAS) {
        $ruta = Join-Path $carpeta $par[1]
        try {
            $dg = $repo.GetDiagramByID([int]$par[0]); [void]$dg.Update()
            [void]$repo.OpenDiagram($dg.DiagramID)
            [void]$repo.GetProjectInterface().SaveDiagramImageToFile([string]$ruta)
            [void]$repo.CloseDiagram($dg.DiagramID)
            $resultado += "exportado " + $par[1]
        } catch {
            $resultado += "ERROR " + $par[1] + ": " + $_.Exception.Message
        }
    }
    return $resultado
}
