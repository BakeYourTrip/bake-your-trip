CREATE TABLE WS_USER (
  WS_USR_ID VARCHAR(10) PRIMARY KEY,
  PWD_HASH  TEXT NOT NULL,
  ACTV_FLG  CHAR(1) NOT NULL DEFAULT 'Y'
);

CREATE TABLE APP_PARAM (
  PARAM_NM  VARCHAR(40) PRIMARY KEY,
  PARAM_VAL TEXT,
  UPD_BY    VARCHAR(40),
  UPD_DT    TIMESTAMP
);

CREATE TABLE FAQ_KB (
  FAQ_ID   INTEGER PRIMARY KEY,
  KEYWORDS TEXT NOT NULL,
  ANSWER   TEXT NOT NULL,
  ACTV_FLG CHAR(1) NOT NULL DEFAULT 'Y'
);

INSERT INTO APP_PARAM (PARAM_NM, PARAM_VAL, UPD_BY, UPD_DT) VALUES
  ('ASK_BYT_MODE', 'legacy', 'system', '2021-06-01 00:00:00'),
  ('ASK_BYT_DESK_URL', '', 'system', '2021-06-01 00:00:00'),
  ('ASK_BYT_DESK_TIMEOUT_MS', '8000', 'system', '2021-06-01 00:00:00');

INSERT INTO FAQ_KB (FAQ_ID, KEYWORDS, ANSWER, ACTV_FLG) VALUES
  (1, 'cancel,cancellation,cancel ticket,cancel booking',
   'You can cancel a booking from My trips until the flight departs. The airline''s cancellation penalty is deducted from the base fare and the rest is refunded to your original payment method.', 'Y'),
  (2, 'refund,money back,refund status,refund time',
   'Approved refunds are posted to your original payment method within 7 working days. You can follow the status of each refund on the trip page.', 'Y'),
  (3, 'baggage,luggage,check-in baggage,cabin baggage',
   'Baggage allowance depends on your fare. It is printed on your e-ticket. Low-cost carriers charge for check-in baggage that was not added at booking.', 'Y'),
  (4, 'web check-in,online check-in,boarding pass,check in',
   'Web check-in opens 48 hours before departure and closes 2 hours before departure on domestic flights and 3 hours before on international flights.', 'Y'),
  (5, 'change date,reschedule,change flight,reissue',
   'Date and flight changes are made with the airline. A change fee from the fare rules plus any fare difference applies. Contact BYT care to start a change.', 'Y'),
  (6, 'flight delayed,flight cancelled,schedule change,disruption',
   'If your airline delays or cancels a flight we update your booking and notify you. For a cancelled flight you can request a full refund without penalty.', 'Y'),
  (7, 'invoice,gst,tax invoice,receipt',
   'Tax invoices are e-mailed after the flight departs. Company bookings are invoiced to the company on its billing cycle.', 'Y'),
  (8, 'name change,wrong name,correct name,spelling',
   'A passenger name can be corrected by the airline for minor spelling mistakes only. Contact BYT care with a copy of the passport.', 'Y');
