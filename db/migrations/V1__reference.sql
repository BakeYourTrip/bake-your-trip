CREATE TABLE AIRLINE_MST (
  CARR_CD  CHAR(2) PRIMARY KEY,
  CARR_NM  VARCHAR(60) NOT NULL,
  CARR_TYP CHAR(1) NOT NULL,
  TKT_PFX  CHAR(3) NOT NULL,
  ACTV_FLG CHAR(1) NOT NULL DEFAULT 'Y'
);

CREATE TABLE ARPT_MST (
  ARPT_CD  CHAR(3) PRIMARY KEY,
  CITY_NM  VARCHAR(60),
  CNTRY_CD CHAR(2),
  TZ_NM    VARCHAR(40)
);

CREATE TABLE CORP_ACCT (
  CORP_CD  CHAR(4) PRIMARY KEY,
  CORP_NM  VARCHAR(80) NOT NULL,
  TIER_CD  CHAR(1) NOT NULL,
  BILL_CYC CHAR(1),
  ACTV_FLG CHAR(1) NOT NULL DEFAULT 'Y',
  CRT_DT   TIMESTAMP NOT NULL
);

CREATE TABLE ORG_XREF (
  ORG_ID   INTEGER PRIMARY KEY,
  CORP_CD  CHAR(4) NOT NULL REFERENCES CORP_ACCT,
  SRC_SYS  VARCHAR(10) NOT NULL,
  EFF_FROM DATE NOT NULL,
  EFF_TO   DATE
);

CREATE INDEX IX_ORG_XREF_CORP ON ORG_XREF (CORP_CD);

COMMENT ON COLUMN AIRLINE_MST.CARR_TYP IS 'F full, L low cost';

INSERT INTO AIRLINE_MST (CARR_CD, CARR_NM, CARR_TYP, TKT_PFX, ACTV_FLG) VALUES
  ('Z1', 'Zephyr Air',      'F', '901', 'Y'),
  ('Z2', 'Sparrow Jet',     'L', '902', 'Y'),
  ('Z3', 'Monsoon Airways', 'F', '903', 'Y'),
  ('Z4', 'Himal Connect',   'F', '904', 'Y'),
  ('Z5', 'Coastline Air',   'L', '905', 'Y');

INSERT INTO ARPT_MST (ARPT_CD, CITY_NM, CNTRY_CD, TZ_NM) VALUES
  ('DEL', 'Delhi',     'IN', 'Asia/Kolkata'),
  ('BOM', 'Mumbai',    'IN', 'Asia/Kolkata'),
  ('BLR', 'Bengaluru', 'IN', 'Asia/Kolkata'),
  ('HYD', 'Hyderabad', 'IN', 'Asia/Kolkata'),
  ('MAA', 'Chennai',   'IN', 'Asia/Kolkata'),
  ('CCU', 'Kolkata',   'IN', 'Asia/Kolkata'),
  ('AMD', 'Ahmedabad', 'IN', 'Asia/Kolkata'),
  ('PNQ', 'Pune',      'IN', 'Asia/Kolkata'),
  ('GOI', 'Goa',       'IN', 'Asia/Kolkata'),
  ('JAI', 'Jaipur',    'IN', 'Asia/Kolkata'),
  ('DXB', 'Dubai',     'AE', 'Asia/Dubai'),
  ('SIN', 'Singapore', 'SG', 'Asia/Singapore'),
  ('LHR', 'London',    'GB', 'Europe/London');

INSERT INTO CORP_ACCT (CORP_CD, CORP_NM, TIER_CD, BILL_CYC, ACTV_FLG, CRT_DT) VALUES
  ('MRDN', 'Meridian Bank',     'P', 'M', 'Y', '2014-06-02 10:00:00'),
  ('CRST', 'Crestline Pharma',  'G', 'M', 'Y', '2016-02-15 11:30:00'),
  ('VNTG', 'Vantage Motors',    'G', 'F', 'Y', '2017-09-04 09:45:00'),
  ('ARLA', 'Aurelia Hotels',    'S', 'M', 'Y', '2018-11-19 14:10:00'),
  ('ORBX', 'Orbitex Systems',   'P', 'F', 'Y', '2019-07-08 16:20:00'),
  ('KSTL', 'Kestrel Logistics', 'S', 'M', 'Y', '2020-01-27 12:05:00');

INSERT INTO ORG_XREF (ORG_ID, CORP_CD, SRC_SYS, EFF_FROM, EFF_TO) VALUES
  (4012, 'MRDN', 'HRMS', '2021-04-01', NULL),
  (4019, 'CRST', 'HRMS', '2021-04-01', NULL),
  (4027, 'VNTG', 'HRMS', '2021-04-01', NULL),
  (4033, 'ARLA', 'HRMS', '2021-04-01', NULL),
  (4041, 'ORBX', 'HRMS', '2021-04-01', NULL),
  (4058, 'KSTL', 'HRMS', '2021-04-01', NULL);
