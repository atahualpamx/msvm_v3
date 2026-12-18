-- Tabla de tokens de renovación del API móvil (solo se guarda el hash SHA-256 del token).
CREATE TABLE IF NOT EXISTS ApiRefreshToken (
  idApiRefreshToken INT NOT NULL AUTO_INCREMENT,
  idUsuario INT NOT NULL,
  familia CHAR(36) NOT NULL,
  tokenHash CHAR(64) NOT NULL,
  dispositivo VARCHAR(100) DEFAULT NULL,
  ip VARCHAR(45) DEFAULT NULL,
  creado DATETIME NOT NULL,
  expira DATETIME NOT NULL,
  usado DATETIME DEFAULT NULL,
  revocado BIT(1) NOT NULL DEFAULT b'0',
  PRIMARY KEY (idApiRefreshToken),
  UNIQUE KEY uq_art_hash (tokenHash),
  KEY idx_art_familia (familia),
  KEY idx_art_usuario (idUsuario),
  KEY idx_art_expira (expira),
  CONSTRAINT fk_art_usuario FOREIGN KEY (idUsuario) REFERENCES Usuario (idUsuario) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3;
