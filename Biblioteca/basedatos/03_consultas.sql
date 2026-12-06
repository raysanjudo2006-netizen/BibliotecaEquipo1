SELECT v.num_prestamo,
       v.codigo,
       l.titulo,
       to_char(v.fecha_prestamo, 'DD/MM/YYYY')            AS fecha_prestamo,
       to_char(v.fecha_prevista_devolucion, 'DD/MM/YYYY') AS fecha_prevista,
       v.estado
FROM v_prestamo v
JOIN libro l ON l.codigo = v.codigo
WHERE v.carne_bib = 'L-0045'
  AND v.fecha_real_devolucion IS NULL
ORDER BY v.num_prestamo;

SELECT p.num_prestamo,
       p.carne_bib,
       le.nombre || ' ' || le.apellidos                   AS lector,
       p.codigo,
       li.titulo,
       to_char(p.fecha_prestamo + 15, 'DD/MM/YYYY')       AS fecha_prevista,
       CURRENT_DATE - (p.fecha_prestamo + 15)           AS dias_atraso
FROM prestamo p
JOIN lector le ON le.carne_bib = p.carne_bib
JOIN libro  li ON li.codigo    = p.codigo
WHERE p.fecha_real_devolucion IS NULL
  AND CURRENT_DATE > p.fecha_prestamo + 15
ORDER BY dias_atraso DESC, p.num_prestamo;

SELECT COUNT(*) AS total_prestamos_activos
FROM prestamo
WHERE fecha_real_devolucion IS NULL;

SELECT le.carne_bib,
       le.nombre || ' ' || le.apellidos AS lector,
       le.estado,
       COUNT(*)                         AS prestamos_atrasados,
       MAX(v.dias_atraso)               AS mayor_atraso_dias
FROM v_prestamo v
JOIN lector le ON le.carne_bib = v.carne_bib
WHERE v.estado = 'atrasado'
GROUP BY le.carne_bib
ORDER BY mayor_atraso_dias DESC;

SELECT codigo,
       titulo,
       autor,
       categoria,
       cantidad_ejemplares,
       ejemplares_disponibles
FROM v_libro_disponibilidad
WHERE activo
  AND categoria <> 'consulta'
  AND ejemplares_disponibles > 0
ORDER BY categoria, titulo;

SELECT le.carne_bib,
       le.nombre || ' ' || le.apellidos                  AS lector,
       MAX(CURRENT_DATE - (p.fecha_prestamo + 15))     AS mayor_atraso_dias
FROM lector le
JOIN prestamo p ON p.carne_bib = le.carne_bib
WHERE le.estado = 'activo'
  AND p.fecha_real_devolucion IS NULL
  AND CURRENT_DATE - (p.fecha_prestamo + 15) > 30
GROUP BY le.carne_bib
ORDER BY mayor_atraso_dias DESC;

SELECT l.codigo,
       l.titulo,
       COUNT(p.num_prestamo) AS veces_prestado
FROM libro l
JOIN prestamo p ON p.codigo = l.codigo
GROUP BY l.codigo
ORDER BY veces_prestado DESC, l.codigo
LIMIT 5;

SELECT l.categoria,
       COUNT(*) FILTER (WHERE v.estado = 'activo')   AS activos,
       COUNT(*) FILTER (WHERE v.estado = 'atrasado') AS atrasados,
       COUNT(*) FILTER (WHERE v.estado = 'devuelto') AS devueltos,
       COUNT(*)                                      AS total
FROM v_prestamo v
JOIN libro l ON l.codigo = v.codigo
GROUP BY l.categoria
ORDER BY l.categoria;
