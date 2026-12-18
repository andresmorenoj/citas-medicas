-- Datos iniciales para pruebas
INSERT INTO medicos (nombre, especialidad, consultorio) VALUES ('Laura Gomez', 'Medicina General', 'C-101');
INSERT INTO medicos (nombre, especialidad, consultorio) VALUES ('Carlos Rodriguez', 'Pediatria', 'C-102');
INSERT INTO medicos (nombre, especialidad, consultorio) VALUES ('Ana Martinez', 'Cardiologia', 'C-201');

INSERT INTO pacientes (nombre, documento, telefono, correo) VALUES ('Juan Perez', '1012345678', '3001234567', 'juan.perez@correo.com');
INSERT INTO pacientes (nombre, documento, telefono, correo) VALUES ('Maria Lopez', '1023456789', '3109876543', 'maria.lopez@correo.com');

INSERT INTO citas (fecha, hora, estado, paciente_id, medico_id) VALUES (DATEADD('DAY', 1, CURRENT_DATE), '08:00:00', 'PROGRAMADA', 1, 1);
INSERT INTO citas (fecha, hora, estado, paciente_id, medico_id) VALUES (DATEADD('DAY', 2, CURRENT_DATE), '10:30:00', 'PROGRAMADA', 2, 2);
