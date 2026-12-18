-- Dispositivos Android registrados para notificaciones push (token de Firebase Cloud Messaging).
-- Un token pertenece a un solo usuario a la vez (si otro usuario inicia sesión en el mismo teléfono, se reasigna).
CREATE TABLE IF NOT EXISTS ApiDispositivoPush (
  idDispositivoPush INT NOT NULL AUTO_INCREMENT,
  idUsuario INT NOT NULL,
  tokenFcm VARCHAR(255) NOT NULL,
  dispositivo VARCHAR(100) DEFAULT NULL,
  notifVenta BIT(1) NOT NULL DEFAULT b'1',
  notifCorte BIT(1) NOT NULL DEFAULT b'1',
  creado DATETIME NOT NULL,
  actualizado DATETIME NOT NULL,
  PRIMARY KEY (idDispositivoPush),
  UNIQUE KEY uq_adp_token (tokenFcm),
  KEY idx_adp_usuario (idUsuario),
  CONSTRAINT fk_adp_usuario FOREIGN KEY (idUsuario) REFERENCES Usuario (idUsuario) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3;
