-- ---------------------------------------------------------------------------
-- EL DATAMART NO TIENE EL HISTORIAL DE ESTADOS, Y POR ESO NO MEDIMOS
-- EL 37% DE LOS DOMICILIOS
--
-- Se corre en el CENTRAL (172.19.0.25), esquema datamart. Idempotente.
--
-- QUE PASA
--
-- La puntualidad de la red se mide sobre despacho_real_det.hora_entrega. Pero
-- un pedido solo entra a despacho_real si alguien le da salida por la pantalla
-- de despacho. Los que no pasan por ahi quedan a nombre del usuario 180
-- ("Caja"), que no es una persona, y no tienen hora de entrega en ninguna
-- parte del central.
--
-- Medido sobre noviembre de 2026, domicilios propios (sin tercerizados):
--
--   20.139 domicilios, de los cuales solo 12.548 (62,3%) tienen hora de
--   entrega. Faltan 7.591, y 7.441 de ellos figuran a nombre de Caja.
--
-- La correlacion es exacta: de los que SI tienen despacho, 12.547 estan a
-- nombre de una persona y CERO a nombre de Caja; de los que no, 7.441 estan a
-- nombre de Caja y CERO a nombre de una persona. O sea que iddomiciliario lo
-- escribe el flujo de salida, y sin ese flujo no queda ni quien lo llevo ni a
-- que hora.
--
-- No es parejo entre tiendas: va de Niquia con 40,8% medido a Manrique con
-- 84,9% (Manrique Piloto 48,7, Envigado 56,7, Pilarica 59,6, La Mota 60,4,
-- America 60,8, San Antonio 61,0, Calasanz 65,2, Itagui 66,0, Bello 72,1).
-- Lleva seis meses clavado en el 37% de la red, asi que no es un bache.
--
-- POR QUE IMPORTA: EL NUMERO QUE REPORTAMOS NO ES EL REAL, Y FALLA EN
-- DIRECCIONES DISTINTAS SEGUN LA TIENDA
--
-- La parte invisible no se comporta igual que la medida, y no siempre para el
-- mismo lado. Noviembre de 2026, % a tiempo:
--
--   Tienda     lo que reportamos    real     diferencia
--   Manrique         91,4%          90,1%      -1,3
--   Pilarica         81,0%          78,5%      -2,5
--   Bello            80,5%          82,5%      +2,0
--   Niquia           78,6%          84,3%      +5,7
--
-- Con los numeros de hoy el orden es Manrique, Pilarica, Bello, Niquia. El
-- real es Manrique, Niquia, Bello, Pilarica: Niquia pasa de ultima a segunda y
-- Pilarica de segunda a ultima. No es un sesgo constante que uno pueda
-- descontar de memoria.
--
-- LA SALIDA
--
-- El dato SI existe, pero solo en la base de cada tienda:
-- cambios_estado_pedido guarda el paso a "En Ruta" (estado 7) y a "Entregado"
-- (estado 8). En Niquia, de los 888 domicilios sin despacho de noviembre, 888
-- tienen el cambio a Entregado y 877 el de En Ruta. Ejemplo del pedido 56124:
-- creado 17:11, En Ruta 17:26, Entregado 18:14.
--
-- Replicando esta tabla al datamart se puede medir el 100% de los domicilios
-- sin cambiar nada de la operacion ni del POS. pos_central.cambios_estado_pedido
-- existe pero esta en CERO filas; se deja quieta y se llena esta.
--
-- TAMANO: entre 326 y 541 filas por tienda y por dia (Niquia y Manrique en
-- noviembre), o sea del orden de 4.500 diarias en las once.
--
-- LA LLAVE: idcambioestado es autoincremental POR TIENDA, asi que solo con
-- idtienda queda unico en el datamart, igual que detalle_pedido.
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS datamart.cambios_estado_pedido (
	idcambioestado    INT NOT NULL,
	idpedidotienda    INT NOT NULL,
	idtienda          INT NOT NULL,
	idestadoanterior  INT NOT NULL,
	idestadoposterior INT NOT NULL,
	fechacambio       DATETIME NOT NULL,
	usuario           VARCHAR(100) NOT NULL DEFAULT '',
	PRIMARY KEY (idcambioestado, idtienda)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3
  COMMENT='Historial de estados replicado de las tiendas. Ver 2026_12_11_01.';

-- Como se va a consultar siempre: dame cuando este pedido de esta tienda paso
-- a Entregado (o a En Ruta). Con estas cuatro columnas la consulta no toca la
-- tabla, se resuelve en el indice.
SET @hay := (SELECT COUNT(*) FROM information_schema.statistics
              WHERE table_schema = 'datamart' AND table_name = 'cambios_estado_pedido'
                AND index_name = 'idx_pedido_estado');
SET @s := IF(@hay = 0,
	'ALTER TABLE datamart.cambios_estado_pedido
	   ADD INDEX idx_pedido_estado (idtienda, idpedidotienda, idestadoposterior, fechacambio)',
	'DO 0');
PREPARE p FROM @s; EXECUTE p; DEALLOCATE PREPARE p;

-- Y uno por fecha, que es como la replica pregunta "este dia ya esta".
SET @hay := (SELECT COUNT(*) FROM information_schema.statistics
              WHERE table_schema = 'datamart' AND table_name = 'cambios_estado_pedido'
                AND index_name = 'idx_tienda_fecha');
SET @s := IF(@hay = 0,
	'ALTER TABLE datamart.cambios_estado_pedido
	   ADD INDEX idx_tienda_fecha (idtienda, fechacambio)',
	'DO 0');
PREPARE p FROM @s; EXECUTE p; DEALLOCATE PREPARE p;

-- Como quedo.
SELECT index_name, GROUP_CONCAT(column_name ORDER BY seq_in_index) AS cols
  FROM information_schema.statistics
 WHERE table_schema = 'datamart' AND table_name = 'cambios_estado_pedido'
 GROUP BY index_name;
