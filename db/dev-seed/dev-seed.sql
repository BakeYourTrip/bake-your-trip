-- Development data for local runs. Load once on a database that has only the Flyway migrations:
--   psql -U byt_app -d byt < db/dev-seed/dev-seed.sql
-- Reference data (airlines, airports, companies) comes from V1. All times are India local time.

BEGIN;
SET LOCAL search_path = core;

-- expired company codes from the previous HR system
INSERT INTO ORG_XREF (ORG_ID, CORP_CD, SRC_SYS, EFF_FROM, EFF_TO) VALUES
  (1012, 'MRDN', 'LEGACY', '2012-01-01', '2021-03-31'),
  (1019, 'CRST', 'LEGACY', '2012-01-01', '2021-03-31'),
  (1027, 'VNTG', 'LEGACY', '2012-01-01', '2021-03-31'),
  (1033, 'ARLA', 'LEGACY', '2012-01-01', '2021-03-31'),
  (1041, 'ORBX', 'LEGACY', '2012-01-01', '2021-03-31'),
  (1058, 'KSTL', 'LEGACY', '2012-01-01', '2021-03-31');

-- travellers (KC_SUB matches the users in keycloak/realm-byt.json)
INSERT INTO PAX_MST (PAX_ID, ORG_ID, FIRST_NM, LAST_NM, EMAIL_ID, MOB_NO, KC_SUB, DEL_FLG, CRT_DT) VALUES
  (100001, 4012, 'Rhea',   'Menon',   'traveller@meridianbank.example',    '9810010001', '10000000-0000-4000-8000-000000000001', 'N', '2022-03-14 10:20:00'),
  (100002, 4012, 'Aarav',  'Kapoor',  'aarav.kapoor@meridianbank.example', '9810010002', NULL, 'N', '2022-05-02 09:05:00'),
  (100003, 4012, 'Ishita', 'Bose',    'ishita.bose@meridianbank.example',  '9810010003', NULL, 'N', '2023-01-17 11:45:00'),
  (100004, 4019, 'Sameer', 'Khan',    'sameer.khan@crestlinepharma.example', '9810010004', NULL, 'N', '2022-08-22 15:30:00'),
  (100005, 4019, 'Tara',   'Nair',    'tara.nair@crestlinepharma.example', '9810010005', NULL, 'N', '2023-04-03 12:10:00'),
  (100006, 4027, 'Dev',    'Malhotra', 'dev.malhotra@vantagemotors.example', '9810010006', NULL, 'N', '2022-11-09 16:00:00'),
  (100007, 4041, 'Kiran',  'Joshi',   'kiran.joshi@orbitex.example',       '9810010007', NULL, 'N', '2023-06-28 08:40:00'),
  (100008, NULL, 'Asha',   'Sharma',  'asha.sharma@example.com',           '9810010008', '10000000-0000-4000-8000-000000000002', 'N', '2024-02-11 19:25:00'),
  (100009, NULL, 'Rohan',  'Gupta',   'rohan.gupta@example.com',           '9810010009', NULL, 'N', '2024-07-30 21:05:00'),
  (100010, NULL, 'Meera',  'Pillai',  'meera.pillai@example.com',          '9810010010', NULL, 'Y', '2023-09-12 10:00:00');

-- fare rules: category 16 penalties for every carrier and fare basis, published per booking on total fare
INSERT INTO FARE_RL (CARR_CD, FARE_BASIS, RL_CAT, CNX_PCT, CNX_CAP, RL_TXT, EFF_FROM, EFF_TO)
SELECT v.carr, v.basis, '16', v.pct, v.cap,
       format('Cancellation: %s%% of total fare, maximum INR %s per booking', trim(trailing '.' from trim(trailing '0' from v.pct::text)), to_char(v.cap / 100, 'FM99,999')),
       DATE '2024-01-01', NULL
  FROM (VALUES
    ('Z1', 'YFLX', 10.00, 300000), ('Z1', 'YSAV', 25.00, 600000), ('Z1', 'JFLX', 5.00, 300000),
    ('Z2', 'LSAV', 30.00, 500000), ('Z2', 'LFLX', 15.00, 300000),
    ('Z3', 'YFLX', 10.00, 300000), ('Z3', 'YSAV', 25.00, 600000), ('Z3', 'WFLX', 10.00, 300000),
    ('Z4', 'YFLX', 10.00, 300000), ('Z4', 'YSAV', 20.00, 550000), ('Z4', 'JFLX', 5.00, 300000),
    ('Z5', 'LSAV', 30.00, 500000), ('Z5', 'LFLX', 15.00, 300000)
  ) AS v(carr, basis, pct, cap);

-- bookings (TOT_AMT is filled in below from the segments)
INSERT INTO BKG_HDR (BKG_ID, PNR, CORP_CD, PAX_ID, BKG_STAT_CD, BKG_CHNL, TOT_AMT, CNV_FEE, CRT_DT, UPD_DT, DEL_FLG) VALUES
  (200001, 'K7Q2ZP', 'MRDN', 100001, 'HK', 'CORP', 0, 35000, '2026-11-02 10:14:05', NULL, 'N'),
  (200002, 'M4XZ7P', 'MRDN', 100002, 'HK', 'CORP', 0, 0,     '2026-11-05 14:22:41', '2026-11-30 09:00:00', 'N'),
  (200003, 'R9T5NB', 'CRST', 100004, 'HK', 'CORP', 0, 0,     '2026-11-08 09:48:10', NULL, 'N'),
  (200004, 'T2D8KW', 'VNTG', 100006, 'TK', 'CORP', 0, 0,     '2026-11-10 17:03:55', '2026-11-27 06:15:00', 'N'),
  (200005, 'W6H3QC', 'ORBX', 100007, 'UN', 'CORP', 0, 0,     '2026-11-12 11:30:20', '2026-11-28 04:50:00', 'N'),
  (200006, 'B8N4VF', NULL,   100008, 'HK', 'WEB',  0, 19900, '2026-11-14 20:11:09', NULL, 'N'),
  (200007, 'D3J7XM', NULL,   100009, 'XX', 'APP',  0, 19900, '2026-11-15 08:25:33', '2026-11-29 16:40:00', 'N'),
  (200008, 'F5L9RG', 'MRDN', 100003, 'RF', 'CORP', 0, 0,     '2026-11-16 13:05:47', '2026-11-30 11:20:00', 'N'),
  (200009, 'G2V6SZ', 'CRST', 100005, 'HK', 'CORP', 0, 0,     '2026-11-18 15:40:12', '2026-11-30 10:05:00', 'N'),
  (200010, 'H4P8TY', NULL,   100008, 'HK', 'WEB',  0, 39900, '2026-11-20 22:18:30', NULL, 'N'),
  (200011, 'J7C2LN', 'MRDN', 100001, 'HK', 'CORP', 0, 0,     '2026-11-24 09:12:02', NULL, 'N'),
  (200012, 'N9S5DB', NULL,   100009, 'HK', 'AGT',  0, 39900, '2026-11-26 12:34:56', NULL, 'N');

INSERT INTO BKG_SEG (SEG_ID, BKG_ID, SEG_NO, CARR_CD, FLT_NO, ORIG, DEST, DEP_DT, ARR_DT, FARE_BASIS, CABIN_CD, BASE_FARE, TAX_AMT, SEG_STAT_CD, TKT_NO) VALUES
  (550901, 200001, 1, 'Z1', 'Z1 412', 'DEL', 'BOM', '2026-12-04 07:10:00', '2026-12-04 09:20:00', 'YFLX', 'Y',  820000, 125000, 'HK', '9012345678901'),
  (550902, 200001, 2, 'Z1', 'Z1 417', 'BOM', 'DEL', '2026-12-08 18:30:00', '2026-12-08 20:40:00', 'YFLX', 'Y',  740000, 125000, 'HK', '9012345678902'),
  (550903, 200002, 1, 'Z2', 'Z2 614', 'BLR', 'HYD', '2026-12-10 08:05:00', '2026-12-10 09:25:00', 'LSAV', 'Y',  310000,  55000, 'HK', '9020000000103'),
  (550904, 200003, 1, 'Z4', 'Z4 203', 'BOM', 'DXB', '2026-12-12 10:00:00', '2026-12-12 13:20:00', 'JFLX', 'J', 2200000, 380000, 'HK', '9040000000204'),
  (550905, 200004, 1, 'Z3', 'Z3 318', 'DEL', 'GOI', '2026-12-15 06:45:00', '2026-12-15 09:30:00', 'YSAV', 'Y',  520000,  90000, 'TK', '9030000000305'),
  (550906, 200005, 1, 'Z5', 'Z5 721', 'CCU', 'DEL', '2026-12-02 11:00:00', '2026-12-02 13:15:00', 'LSAV', 'Y',  480000,  70000, 'UN', '9050000000406'),
  (550907, 200006, 1, 'Z1', 'Z1 842', 'DEL', 'SIN', '2026-12-20 22:10:00', '2026-12-21 04:00:00', 'YFLX', 'Y', 1650000, 310000, 'HK', '9010000000507'),
  (550908, 200006, 2, 'Z1', 'Z1 843', 'SIN', 'DEL', '2027-01-03 05:00:00', '2027-01-03 10:40:00', 'YFLX', 'Y', 1590000, 310000, 'HK', '9010000000508'),
  (550909, 200007, 1, 'Z2', 'Z2 505', 'MAA', 'BLR', '2026-12-09 09:00:00', '2026-12-09 10:05:00', 'LSAV', 'Y',  210000,  40000, 'XX', '9020000000609'),
  (550910, 200008, 1, 'Z1', 'Z1 233', 'HYD', 'DEL', '2026-12-06 15:40:00', '2026-12-06 17:55:00', 'YSAV', 'Y',  600000,  95000, 'RF', '9010000000710'),
  (550911, 200009, 1, 'Z3', 'Z3 190', 'PNQ', 'BOM', '2026-12-11 12:20:00', '2026-12-11 13:05:00', 'YSAV', 'Y',  180000,  35000, 'HK', '9030000000811'),
  (550912, 200010, 1, 'Z4', 'Z4 105', 'DEL', 'LHR', '2026-12-18 02:30:00', '2026-12-18 11:30:00', 'YFLX', 'Y', 3100000, 820000, 'HK', '9040000000912'),
  (550913, 200010, 2, 'Z4', 'Z4 106', 'LHR', 'DEL', '2027-01-02 19:30:00', '2027-01-03 07:00:00', 'YFLX', 'Y', 3000000, 800000, 'HK', '9040000000913'),
  (550914, 200011, 1, 'Z4', 'Z4 301', 'DEL', 'BLR', '2026-12-03 06:30:00', '2026-12-03 09:20:00', 'YFLX', 'Y',  600000, 110000, 'HK', '9040000001014'),
  (550915, 200012, 1, 'Z5', 'Z5 744', 'GOI', 'DEL', '2026-12-14 16:50:00', '2026-12-14 19:20:00', 'LFLX', 'Y',  390000,  60000, 'HK', '9050000001115');

UPDATE BKG_HDR h
   SET TOT_AMT = h.CNV_FEE + (SELECT sum(s.BASE_FARE + s.TAX_AMT) FROM BKG_SEG s WHERE s.BKG_ID = h.BKG_ID);

-- payments
INSERT INTO PYMT_TXN (TXN_ID, BKG_ID, PG_CD, AMT, TXN_STS, TXN_DT)
SELECT 300000 + h.BKG_ID - 200000, h.BKG_ID, CASE WHEN h.CORP_CD IS NULL THEN 'RZP' ELSE 'CORP' END, h.TOT_AMT, 'S', h.CRT_DT
  FROM BKG_HDR h;
INSERT INTO PYMT_TXN (TXN_ID, BKG_ID, PG_CD, AMT, TXN_STS, TXN_DT) VALUES
  (300101, 200007, 'RZP', 269900, 'F', '2026-11-15 08:23:10'),
  (300102, 200006, 'PAYU', 0,     'P', '2026-11-14 20:09:40');

-- refund requests, one per status
INSERT INTO RFND_REQ (RFND_REF, BKG_ID, SEG_IDS, REQ_AMT, PNLTY_AMT, STS, RSN_CD, CLNT_REF, REQ_BY, APPR_BY, REQ_DT, UPD_DT, DEL_FLG) VALUES
  ('RF00048201', 200003, '550904',        2470000, 110000, 'P', 'VOL', NULL, 'desk',    NULL,       '2026-11-29 10:15:00', NULL, 'N'),
  ('RF00048202', 200002, '550903',         272000,  93000, 'A', 'VOL', '8f14e45f-ea2c-4c3e-9b1d-1b2f6c8a0d11', 'desk', 'auto', '2026-11-30 09:00:00', '2026-11-30 09:00:00', 'N'),
  ('RF00048203', 200010, '550912,550913', 7120000, 600000, 'R', 'VOL', NULL, 'agent1',  'finance1', '2026-11-25 14:00:00', '2026-11-26 10:30:00', 'N'),
  ('RF00048204', 200008, '550910',         545000, 150000, 'D', 'VOL', NULL, 'agent2',  'finance1', '2026-11-29 12:10:00', '2026-11-30 11:20:00', 'N'),
  ('RF00048205', 200007, '550909',         187000,  63000, 'A', 'VOL', NULL, 'agent1',  'finance1', '2026-11-28 18:45:00', '2026-11-29 09:10:00', 'N'),
  ('RF00048206', 200005, '550906',         550000,      0, 'D', 'SCH', NULL, 'agent2',  'auto',     '2026-11-28 05:05:00', '2026-11-28 08:20:00', 'N'),
  ('RF00048207', 200009, '550911',         170000,  45000, 'X', 'VOL', NULL, 'agent1',  NULL,       '2026-11-29 16:00:00', '2026-11-30 10:05:00', 'N');

INSERT INTO RFND_LDGR (LDGR_ID, RFND_REF, BKG_ID, TXN_TYP, CR_AMT, POST_STS, POST_DT, PG_REF) VALUES
  (400001, 'RF00048204', 200008, 'CR', 545000, 'P', '2026-11-30 11:20:00', 'PGR-77120'),
  (400002, 'RF00048205', 200007, 'CR', 187000, 'F', '2026-11-30 11:20:00', NULL),
  (400003, 'RF00048206', 200005, 'CR', 550000, 'P', '2026-11-28 09:00:00', 'PGR-77101'),
  (400004, 'RF00048206', 200005, 'RV', 550000, 'P', '2026-11-28 15:10:00', 'PGR-77109'),
  (400005, 'RF00048206', 200005, 'CR', 550000, 'P', '2026-11-29 09:00:00', 'PGR-77133');

-- flight status
INSERT INTO FLT_STAT (CARR_CD, FLT_NO, DEP_DATE, STS_CD, DLY_MIN, UPD_DT) VALUES
  ('Z1', 'Z1 412', '2026-12-04', 'ONT',   0, '2026-11-30 06:00:00'),
  ('Z1', 'Z1 417', '2026-12-08', 'ONT',   0, '2026-11-30 06:00:00'),
  ('Z2', 'Z2 614', '2026-12-10', 'ONT',   0, '2026-11-30 06:00:00'),
  ('Z4', 'Z4 203', '2026-12-12', 'DLY',  45, '2026-11-30 06:20:00'),
  ('Z3', 'Z3 318', '2026-12-15', 'DLY', 120, '2026-11-27 06:15:00'),
  ('Z5', 'Z5 721', '2026-12-02', 'CNX',   0, '2026-11-28 04:50:00'),
  ('Z1', 'Z1 842', '2026-12-20', 'ONT',   0, '2026-11-30 06:00:00'),
  ('Z2', 'Z2 505', '2026-12-09', 'ONT',   0, '2026-11-30 06:00:00'),
  ('Z1', 'Z1 233', '2026-12-06', 'ONT',   0, '2026-11-30 06:00:00'),
  ('Z3', 'Z3 190', '2026-12-11', 'DLY',  20, '2026-11-30 06:40:00'),
  ('Z4', 'Z4 105', '2026-12-18', 'ONT',   0, '2026-11-30 06:00:00'),
  ('Z4', 'Z4 301', '2026-12-03', 'ONT',   0, '2026-11-30 06:00:00'),
  ('Z5', 'Z5 744', '2026-12-14', 'ONT',   0, '2026-11-30 06:00:00');

COMMIT;
