-- Mercado Libre, etapa 1: credenciales de la aplicación por empresa, cuenta conectada (tokens cifrados) y pedidos recibidos.
-- Cada empresa (cliente) registra su propia aplicación en Mercado Libre; App ID y Secret se capturan en la pantalla Empresa.
CREATE TABLE IF NOT EXISTS MercadoLibreConfig (
  idMercadoLibreConfig INT NOT NULL AUTO_INCREMENT,
  idEmpresa INT NOT NULL,
  appId VARCHAR(40) NOT NULL,
  secretKey TEXT NOT NULL,            -- cifrado (AES-GCM, AMX_CRYPTO_KEY)
  creado DATETIME NOT NULL,
  actualizado DATETIME NOT NULL,
  PRIMARY KEY (idMercadoLibreConfig),
  UNIQUE KEY uq_mlcfg_empresa (idEmpresa),
  UNIQUE KEY uq_mlcfg_app (appId),
  CONSTRAINT fk_mlcfg_empresa FOREIGN KEY (idEmpresa) REFERENCES Empresa (idEmpresa) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3;

CREATE TABLE IF NOT EXISTS MercadoLibreCuenta (
  idMercadoLibreCuenta INT NOT NULL AUTO_INCREMENT,
  idEmpresa INT NOT NULL,
  mlUserId BIGINT NOT NULL,
  accessToken TEXT NOT NULL,          -- cifrado (AES-GCM, AMX_CRYPTO_KEY)
  refreshToken TEXT NOT NULL,         -- cifrado
  accessExpira DATETIME NOT NULL,
  conectadoPor INT DEFAULT NULL,
  creado DATETIME NOT NULL,
  actualizado DATETIME NOT NULL,
  PRIMARY KEY (idMercadoLibreCuenta),
  UNIQUE KEY uq_mlc_empresa (idEmpresa),
  UNIQUE KEY uq_mlc_user (mlUserId),
  CONSTRAINT fk_mlc_empresa FOREIGN KEY (idEmpresa) REFERENCES Empresa (idEmpresa) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3;

CREATE TABLE IF NOT EXISTS MercadoLibrePedido (
  idMercadoLibrePedido INT NOT NULL AUTO_INCREMENT,
  idEmpresa INT NOT NULL,
  idPedidoMl BIGINT NOT NULL,
  estado VARCHAR(40) DEFAULT NULL,
  total DECIMAL(14,2) DEFAULT NULL,
  moneda VARCHAR(8) DEFAULT NULL,
  avisado BIT(1) NOT NULL DEFAULT b'0',
  datos MEDIUMTEXT,                   -- JSON del pedido tal como lo devolvió Mercado Libre (para la etapa 2)
  creado DATETIME NOT NULL,
  actualizado DATETIME NOT NULL,
  PRIMARY KEY (idMercadoLibrePedido),
  UNIQUE KEY uq_mlp_pedido (idPedidoMl),
  KEY idx_mlp_empresa (idEmpresa),
  CONSTRAINT fk_mlp_empresa FOREIGN KEY (idEmpresa) REFERENCES Empresa (idEmpresa) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3;
