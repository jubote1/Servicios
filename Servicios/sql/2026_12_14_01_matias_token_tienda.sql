-- Como quedo cada tienda en la ultima renovacion del token de factura electronica.
-- Base: pizzaamericana (central). Se puede correr varias veces.
CREATE TABLE IF NOT EXISTS matias_token_tienda (
  idtienda        INT          NOT NULL,
  tienda          VARCHAR(100) NULL,
  estado          VARCHAR(20)  NOT NULL,
  intentos        INT          NOT NULL DEFAULT 0,
  pendiente_desde DATETIME     NULL,
  ultimo_intento  DATETIME     NOT NULL,
  PRIMARY KEY (idtienda)
);
