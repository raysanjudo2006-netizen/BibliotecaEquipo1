SET client_min_messages = warning;

BEGIN;

TRUNCATE prestamo, lector, libro, usuario RESTART IDENTITY;

INSERT INTO libro (codigo, titulo, autor, anio_edicion, editorial, categoria, cantidad_ejemplares) VALUES
('LIT-112', 'Cecilia Valdés',                       'Cirilo Villaverde',              2014, 'Letras Cubanas',                 'literatura', 3),
('LIT-205', 'El siglo de las luces',                'Alejo Carpentier',               2004, 'Letras Cubanas',                 'literatura', 2),
('LIT-318', 'Paradiso',                             'José Lezama Lima',               1991, 'Letras Cubanas',                 'literatura', 1),
('CIE-041', 'Breve historia del tiempo',            'Stephen Hawking',                1998, 'Crítica',                        'ciencia',    2),
('CIE-077', 'El origen de las especies',            'Charles Darwin',                 2009, 'Científico-Técnica',             'ciencia',    2),
('HIS-015', 'Historia de Cuba 1492-1898',           'Eduardo Torres-Cuevas',          2001, 'Pueblo y Educación',             'historia',   3),
('HIS-033', 'Diario de campaña',                    'José Martí',                     2010, 'Centro de Estudios Martianos',   'historia',   2),
('INF-008', 'La Edad de Oro',                       'José Martí',                     2013, 'Gente Nueva',                    'infantil',   4),
('INF-019', 'El principito',                        'Antoine de Saint-Exupéry',       2015, 'Gente Nueva',                    'infantil',   2),
('INF-024', 'Cuentos de Guane',                     'Nersys Felipe',                  2008, 'Gente Nueva',                    'infantil',   1),
('CON-001', 'Diccionario de la lengua española',    'Real Academia Española',         2014, 'Espasa',                         'consulta',   2),
('CON-002', 'Diccionario de la literatura cubana',  'Instituto de Literatura y Lingüística', 1980, 'Letras Cubanas',          'consulta',   1);

INSERT INTO lector (carne_bib, carne_id, nombre, apellidos, direccion, telefono, fecha_inscripcion, estado) VALUES
('L-0012', '85031208764', 'Yamila',     'Hernández Pérez',    'Calle Martí No. 45, Viñales',              '48793215', CURRENT_DATE - 620, 'activo'),
('L-0023', '92071514321', 'Reinier',    'González Rodríguez', 'Calle Céspedes No. 12, Viñales',           '48796634', CURRENT_DATE - 580, 'activo'),
('L-0031', '78110423456', 'Odalys',     'Martínez Díaz',      'Carretera a Pinar km 2, Viñales',          NULL,       CURRENT_DATE - 540, 'activo'),
('L-0045', '01020367890', 'Daniela',    'Fernández Cruz',     'Calle Salvador Cisneros No. 88, Viñales',  '48792207', CURRENT_DATE - 410, 'activo'),
('L-0058', '95090212345', 'Yoandry',    'López Suárez',       'Calle Adela Azcuy No. 30, Viñales',        '53214587', CURRENT_DATE - 365, 'activo'),
('L-0060', '88122556789', 'Mailén',     'Ramírez Castillo',   'Reparto Las Minas, edificio 4, apto 6',    '52367841', CURRENT_DATE - 300, 'activo'),
('L-0072', '70060898765', 'Osvaldo',    'Pérez Valdés',       'Calle Rafael Trejo No. 5, Viñales',        '48795512', CURRENT_DATE - 280, 'activo'),
('L-0089', '05041943218', 'Lisandra',   'Cabrera Morales',    'Calle Celso Maragoto No. 17, Viñales',     '58743310', CURRENT_DATE - 200, 'activo');

INSERT INTO prestamo (num_prestamo, fecha_prestamo, fecha_real_devolucion, codigo, carne_bib) VALUES
(301, CURRENT_DATE - 120, CURRENT_DATE - 110, 'LIT-112', 'L-0045'),
(302, CURRENT_DATE - 112, CURRENT_DATE - 100, 'CIE-077', 'L-0023'),
(303, CURRENT_DATE - 105, CURRENT_DATE -  95, 'LIT-318', 'L-0060'),
(304, CURRENT_DATE -  98, CURRENT_DATE -  85, 'INF-024', 'L-0089'),
(305, CURRENT_DATE -  90, CURRENT_DATE -  78, 'HIS-015', 'L-0012'),
(306, CURRENT_DATE -  84, CURRENT_DATE -  66, 'LIT-205', 'L-0072'),
(307, CURRENT_DATE -  77, CURRENT_DATE -  65, 'INF-008', 'L-0031'),
(308, CURRENT_DATE -  70, CURRENT_DATE -  57, 'HIS-033', 'L-0045'),
(309, CURRENT_DATE -  63, CURRENT_DATE -  50, 'LIT-112', 'L-0058'),
(310, CURRENT_DATE -  56, CURRENT_DATE -  44, 'CIE-041', 'L-0060');

INSERT INTO prestamo (num_prestamo, fecha_prestamo, fecha_real_devolucion, codigo, carne_bib) VALUES
(311, CURRENT_DATE - 50, NULL, 'INF-008', 'L-0072'),
(312, CURRENT_DATE - 25, NULL, 'HIS-015', 'L-0031'),
(313, CURRENT_DATE -  8, NULL, 'LIT-112', 'L-0012'),
(314, CURRENT_DATE -  5, NULL, 'CIE-041', 'L-0045'),
(315, CURRENT_DATE -  4, NULL, 'INF-024', 'L-0023'),
(316, CURRENT_DATE -  2, NULL, 'INF-019', 'L-0012'),
(317, CURRENT_DATE -  1, NULL, 'HIS-033', 'L-0012');

SELECT setval(pg_get_serial_sequence('prestamo', 'num_prestamo'), 317, true);

INSERT INTO usuario (nombre_usuario, hash_contrasena, sal, rol, nombre_completo) VALUES
('bibliotecaria',
 'eb57b5c2d4c0cb83db5ec22a997d514fe0ce112717c0948267a07a06681fe29b',
 '17d5c1771abc1cdce055cfda70dc6418',
 'bibliotecaria', 'Marta González Díaz'),
('directora',
 '30992bd72e61ecd30e790fa6fb3ff5220fc8f5fc6afef60b39a4a0c777b30163',
 'd17876b49523b896787b7fa6ea9452bb',
 'directora', 'Rosa Hernández Martínez');

SELECT fn_suspender_morosos() AS lectores_suspendidos;

COMMIT;
