INSERT INTO libro (codigo, titulo, autor, anio_edicion, editorial, categoria, cantidad_ejemplares, activo)
VALUES ('LIT-999', 'Cuentos completos', 'Onelio Jorge Cardoso', 2012, 'Letras Cubanas', 'literatura', 2, TRUE);

INSERT INTO prestamo (fecha_prestamo, codigo, carne_bib)
VALUES (CURRENT_DATE, 'LIT-112', 'L-0045');

SELECT codigo, titulo, autor, anio_edicion, editorial, categoria, cantidad_ejemplares, activo
FROM libro
WHERE activo = TRUE
ORDER BY codigo;

SELECT codigo, titulo, autor, anio_edicion, editorial, categoria, cantidad_ejemplares, activo
FROM libro
WHERE codigo = 'LIT-999';

SELECT carne_bib, carne_id, nombre, apellidos, direccion, telefono, fecha_inscripcion, estado
FROM lector
WHERE estado = 'activo'
ORDER BY carne_bib;

SELECT carne_bib, carne_id, nombre, apellidos, direccion, telefono, fecha_inscripcion, estado
FROM lector
WHERE carne_bib = 'L-0045';

SELECT num_prestamo, fecha_prestamo, fecha_real_devolucion, codigo, carne_bib
FROM prestamo
WHERE fecha_real_devolucion IS NULL
ORDER BY num_prestamo;

SELECT num_prestamo, fecha_prestamo, fecha_real_devolucion, codigo, carne_bib
FROM prestamo
WHERE carne_bib = 'L-0045'
ORDER BY num_prestamo DESC;

SELECT id_usuario, nombre_usuario, rol, nombre_completo
FROM usuario
WHERE nombre_usuario = 'bibliotecaria';

UPDATE libro
SET cantidad_ejemplares = 4
WHERE codigo = 'LIT-999';

UPDATE prestamo
SET fecha_real_devolucion = CURRENT_DATE
WHERE carne_bib = 'L-0045'
  AND codigo = 'LIT-112'
  AND fecha_real_devolucion IS NULL;

UPDATE lector
SET estado = 'suspendido'
WHERE carne_bib = 'L-0089';

UPDATE lector
SET estado = 'activo'
WHERE carne_bib = 'L-0089';

DELETE FROM prestamo
WHERE carne_bib = 'L-0045'
  AND codigo = 'LIT-112'
  AND fecha_prestamo = CURRENT_DATE;

DELETE FROM libro
WHERE codigo = 'LIT-999';
