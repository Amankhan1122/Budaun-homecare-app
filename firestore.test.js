const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_UID = "customer_101";
const OTHER_UID = "other_202";
const PARTNER_UID = "partner_303";
const ADMIN_UID = "admin_999";
const ADMIN_EMAIL = "akhan96252100@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function makeUserPayload(uid, overrides = {}) {
  const ts = pastDate();
  return {
    userId: uid,
    name: "Rahul Verma",
    email: "rahul@example.com",
    mobile: "9876543210",
    address: "Civil Lines, Budaun",
    role: "CUSTOMER",
    accountStatus: "ACTIVE",
    preferredLang: "hi",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function makePartnerPayload(uid, overrides = {}) {
  const ts = pastDate();
  return {
    userId: uid,
    fullName: "Arif Mechanic",
    mobile: "9123456789",
    address: "Station Road, Budaun",
    categoryId: "car_mechanic",
    experienceYears: 6,
    serviceArea: "Civil Lines, Indira Chowk",
    idDocType: "Aadhaar Card",
    idDocNumber: "XXXX-XXXX-4321",
    payoutMethod: "UPI",
    upiOrAccount: "arif@upi",
    approvalStatus: "PENDING",
    completedJobs: 0,
    totalEarnings: 0,
    pendingPayout: 0,
    rating: 4.8,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function makeBookingPayload(customerId, overrides = {}) {
  const ts = pastDate();
  return {
    customerId,
    partnerId: "",
    serviceId: "svc_car_tune",
    categoryId: "car_mechanic",
    serviceTitleHi: "कार सर्विस और जांच",
    serviceTitleEn: "Car Service & Checkup",
    customerName: "Rahul Verma",
    customerMobile: "9876543210",
    address: "House 12, Civil Lines, Budaun",
    area: "Civil Lines",
    bookingDate: "2026-12-25",
    preferredTime: "10:00 AM - 12:00 PM",
    problemDescription: "Engine sound issue",
    basePrice: 1000,
    discountAmount: 100,
    customerFeePercent: 1.0,
    customerFeeAmount: 9.0,
    partnerCommissionPercent: 1.0,
    partnerCommissionAmount: 9.0,
    finalPrice: 909.0,
    partnerNetEarning: 891.0,
    paymentMethod: "CASH",
    paymentStatus: "PENDING",
    status: "NEW",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function makeOpenJobPayload(customerId, overrides = {}) {
  const ts = pastDate();
  return {
    customerId,
    categoryId: "car_mechanic",
    serviceTitleHi: "कार सर्विस और जांच",
    serviceTitleEn: "Car Service & Checkup",
    area: "Civil Lines",
    bookingDate: "2026-12-25",
    preferredTime: "10:00 AM - 12:00 PM",
    problemSummary: "Engine sound issue",
    estimatedPayout: 891.0,
    paymentMethod: "CASH",
    status: "OPEN",
    assignedPartnerId: "",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(unauth.collection("service_catalog").get());
  await assertFails(unauth.collection("bookings").where("customerId", "==", CUSTOMER_UID).get());
  await assertFails(unauth.collection("open_jobs").where("status", "==", "OPEN").get());
  await assertFails(unauth.collection("partners").doc(PARTNER_UID).set(makePartnerPayload(PARTNER_UID)));
});

test("User profile isolation, role escalation prevention, and admin email spoofing guard", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const realAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Valid customer profile create (NO @DocumentId `id` field)
  await assertSucceeds(custDb.collection("users").doc(CUSTOMER_UID).set(makeUserPayload(CUSTOMER_UID)));

  // Reject self-assigning ADMIN role
  await assertFails(
    otherDb.collection("users").doc(OTHER_UID).set(makeUserPayload(OTHER_UID, { role: "ADMIN" }))
  );

  // Reject ghost field / @DocumentId id key
  await assertFails(
    otherDb.collection("users").doc(OTHER_UID).set(makeUserPayload(OTHER_UID, { id: OTHER_UID }))
  );

  // Reject future timestamp
  await assertFails(
    otherDb.collection("users").doc(OTHER_UID).set(
      makeUserPayload(OTHER_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Reject cross-user read and listing all users
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(custDb.collection("users").get());

  // Spoofed unverified admin email CANNOT list users or read others
  await assertFails(spoofAdminDb.collection("users").get());
  await assertFails(spoofAdminDb.collection("users").doc(CUSTOMER_UID).get());

  // Verified admin CAN list users and suspend
  await assertSucceeds(realAdminDb.collection("users").get());
  await assertSucceeds(
    realAdminDb.collection("users").doc(CUSTOMER_UID).update({
      accountStatus: "SUSPENDED",
      updatedAt: pastDate(1000),
    })
  );
});

test("Catalog, offers, categories, and settings are admin-write only", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const ts = pastDate();

  const serviceDoc = {
    categoryId: "car_mechanic",
    titleHi: "कार सर्विस",
    titleEn: "Car Service",
    descriptionHi: "पूर्ण जांच",
    descriptionEn: "Full inspection",
    basePrice: 1200,
    discountPercent: 10,
    durationLabel: "60-90 min",
    popular: true,
    active: true,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(custDb.collection("service_catalog").doc("svc_1").set(serviceDoc));
  await assertSucceeds(adminDb.collection("service_catalog").doc("svc_1").set(serviceDoc));
  await assertSucceeds(custDb.collection("service_catalog").get());

  const settingsDoc = {
    customerFeePercent: 1.0,
    partnerCommissionPercent: 1.0,
    supportPhone: "+919876543210",
    supportEmail: "support@budaunhomecare.in",
    updatedAt: ts,
  };
  await assertFails(custDb.collection("platform_settings").doc("config").set(settingsDoc));
  await assertSucceeds(adminDb.collection("platform_settings").doc("config").set(settingsDoc));
  await assertSucceeds(custDb.collection("platform_settings").doc("config").get());
});

test("Partner KYC registration blocks self-approval and isolates PII", async () => {
  const partnerDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Cannot self-approve
  await assertFails(
    partnerDb.collection("partners").doc(PARTNER_UID).set(makePartnerPayload(PARTNER_UID, { approvalStatus: "APPROVED" }))
  );

  // Valid PENDING registration succeeds
  await assertSucceeds(partnerDb.collection("partners").doc(PARTNER_UID).set(makePartnerPayload(PARTNER_UID)));

  // Other users cannot read partner KYC or bank details
  await assertFails(otherDb.collection("partners").doc(PARTNER_UID).get());
  await assertFails(otherDb.collection("partners").get());

  // Partner cannot change own approvalStatus or earnings
  await assertFails(
    partnerDb.collection("partners").doc(PARTNER_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: pastDate(1000),
    })
  );

  // Partner CAN update own address/UPI
  await assertSucceeds(
    partnerDb.collection("partners").doc(PARTNER_UID).update({
      upiOrAccount: "arif.new@upi",
      updatedAt: pastDate(1000),
    })
  );

  // Admin approves partner
  await assertSucceeds(
    adminDb.collection("partners").doc(PARTNER_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: pastDate(500),
    })
  );
});

test("Booking lifecycle: aligned queries, approval gate, no double payment, terminal lock", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const partnerDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Seed pending partner
  await assertSucceeds(partnerDb.collection("partners").doc(PARTNER_UID).set(makePartnerPayload(PARTNER_UID)));

  // Customer creates booking + open_job
  await assertSucceeds(custDb.collection("bookings").doc("bk_1").set(makeBookingPayload(CUSTOMER_UID)));
  await assertSucceeds(custDb.collection("open_jobs").doc("bk_1").set(makeOpenJobPayload(CUSTOMER_UID)));

  // Invalid mobile number fails
  await assertFails(
    custDb.collection("bookings").doc("bk_bad").set(makeBookingPayload(CUSTOMER_UID, { customerMobile: "12345" }))
  );

  // Unfiltered booking list fails for customer & partner
  await assertFails(custDb.collection("bookings").get());
  await assertFails(partnerDb.collection("bookings").get());

  // Aligned filtered queries succeed
  await assertSucceeds(custDb.collection("bookings").where("customerId", "==", CUSTOMER_UID).get());
  await assertSucceeds(partnerDb.collection("bookings").where("partnerId", "==", PARTNER_UID).get());
  await assertSucceeds(partnerDb.collection("open_jobs").where("status", "==", "OPEN").get());

  // Unapproved partner CANNOT accept booking or read customer PII
  await assertFails(partnerDb.collection("bookings").doc("bk_1").get());
  await assertFails(
    partnerDb.collection("bookings").doc("bk_1").update({
      partnerId: PARTNER_UID,
      partnerName: "Arif",
      partnerMobile: "9123456789",
      status: "ACCEPTED",
      updatedAt: pastDate(1000),
    })
  );

  // Admin approves partner
  await assertSucceeds(
    adminDb.collection("partners").doc(PARTNER_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: pastDate(1000),
    })
  );

  // Now approved partner CAN accept open booking & assign open_job
  await assertSucceeds(
    partnerDb.collection("bookings").doc("bk_1").update({
      partnerId: PARTNER_UID,
      partnerName: "Arif Mechanic",
      partnerMobile: "9123456789",
      status: "ACCEPTED",
      updatedAt: pastDate(800),
    })
  );
  await assertSucceeds(
    partnerDb.collection("open_jobs").doc("bk_1").update({
      status: "ASSIGNED",
      assignedPartnerId: PARTNER_UID,
      updatedAt: pastDate(800),
    })
  );

  // Other customer still CANNOT read bk_1
  await assertFails(otherDb.collection("bookings").doc("bk_1").get());

  // Customer marks payment PAID once
  await assertSucceeds(
    custDb.collection("bookings").doc("bk_1").update({
      paymentMethod: "UPI",
      paymentStatus: "PAID",
      paymentReference: "UPI123456",
      updatedAt: pastDate(600),
    })
  );

  // Double payment attempt rejected!
  await assertFails(
    custDb.collection("bookings").doc("bk_1").update({
      paymentMethod: "UPI",
      paymentStatus: "PAID",
      paymentReference: "UPI999999",
      updatedAt: pastDate(500),
    })
  );

  // Partner moves status to ON_THE_WAY -> WORK_STARTED -> COMPLETED
  await assertSucceeds(
    partnerDb.collection("bookings").doc("bk_1").update({
      status: "ON_THE_WAY",
      updatedAt: pastDate(400),
    })
  );
  await assertSucceeds(
    partnerDb.collection("bookings").doc("bk_1").update({
      status: "COMPLETED",
      updatedAt: pastDate(300),
    })
  );

  // Terminal state lock: non-admin cannot mutate COMPLETED booking
  await assertFails(
    partnerDb.collection("bookings").doc("bk_1").update({
      status: "WORK_STARTED",
      updatedAt: pastDate(200),
    })
  );
  await assertFails(
    custDb.collection("bookings").doc("bk_1").update({
      status: "CANCELLED",
      cancelledReason: "Too late",
      updatedAt: pastDate(200),
    })
  );

  // Admin can list all bookings and override if needed
  await assertSucceeds(adminDb.collection("bookings").get());
});

test("T&C acceptances and transaction ledger enforce immutability, isolation, and zero-commission cancellation", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const partnerDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const ts = pastDate();

  // Customer T&C acceptance (10% customer fee, 15% partner commission snapshot)
  await assertSucceeds(
    custDb.collection("tc_acceptances").doc("tc_cust_1").set({
      userId: CUSTOMER_UID,
      userName: "Rahul Verma",
      userEmail: "rahul@example.com",
      role: "CUSTOMER",
      tcVersion: "v2.0-10-15",
      customerFeePercentSnapshot: 10.0,
      partnerCommissionPercentSnapshot: 15.0,
      acceptedAt: ts,
    })
  );

  // Other user cannot read or list customer's T&C record
  await assertFails(otherDb.collection("tc_acceptances").doc("tc_cust_1").get());
  await assertFails(otherDb.collection("tc_acceptances").get());

  // Immutable: cannot update or delete T&C acceptance
  await assertFails(
    custDb.collection("tc_acceptances").doc("tc_cust_1").update({ tcVersion: "tampered" })
  );
  await assertFails(custDb.collection("tc_acceptances").doc("tc_cust_1").delete());

  // Owner & Admin can read T&C acceptance
  await assertSucceeds(custDb.collection("tc_acceptances").where("userId", "==", CUSTOMER_UID).get());
  await assertSucceeds(adminDb.collection("tc_acceptances").get());

  // Cancelled booking transaction with non-zero partnerDeduction MUST fail
  await assertFails(
    custDb.collection("transactions").doc("tx_bad_cancel").set({
      bookingId: "bk_cancel",
      customerId: CUSTOMER_UID,
      partnerId: PARTNER_UID,
      serviceTitleHi: "कार वॉश",
      serviceTitleEn: "Car Wash",
      type: "BOOKING_CANCELLED_NO_COMMISSION",
      paymentMethod: "CASH",
      reference: "CANCELLED",
      grossServiceAmount: 1000,
      applicableCustomerCharge: 0,
      customerPaidTotal: 0,
      partnerDeduction: 150,
      partnerNetEarning: 0,
      note: "Should fail",
      createdAt: ts,
    })
  );

  // Valid zero-commission cancellation transaction succeeds
  await assertSucceeds(
    custDb.collection("transactions").doc("tx_cancel_ok").set({
      bookingId: "bk_cancel",
      customerId: CUSTOMER_UID,
      partnerId: PARTNER_UID,
      serviceTitleHi: "कार वॉश",
      serviceTitleEn: "Car Wash",
      type: "BOOKING_CANCELLED_NO_COMMISSION",
      paymentMethod: "CASH",
      reference: "CANCELLED",
      grossServiceAmount: 1000,
      applicableCustomerCharge: 0,
      customerPaidTotal: 0,
      partnerDeduction: 0,
      partnerNetEarning: 0,
      note: "No commission charged on cancelled job",
      createdAt: ts,
    })
  );

  // Scoping & immutability on transactions (non-admin cannot update or delete)
  await assertFails(otherDb.collection("transactions").doc("tx_cancel_ok").get());
  await assertSucceeds(partnerDb.collection("transactions").where("partnerId", "==", PARTNER_UID).get());
  await assertFails(custDb.collection("transactions").doc("tx_cancel_ok").update({ note: "edited" }));
  await assertFails(custDb.collection("transactions").doc("tx_cancel_ok").update({ settlementStatus: "SETTLED" }));
  await assertFails(custDb.collection("transactions").doc("tx_cancel_ok").delete());
  await assertSucceeds(adminDb.collection("transactions").doc("tx_cancel_ok").update({ settlementStatus: "SETTLED" }));
  await assertSucceeds(adminDb.collection("transactions").get());
});

test("Final 0%/15% policy booking with problemPhotoUri and notifications isolation", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const ts = pastDate();

  // ₹1000 service -> customer pays ₹1000 (0% fee), partner commission ₹150 (15%), partner net ₹850
  await assertSucceeds(
    custDb.collection("bookings").doc("bk_final").set(
      makeBookingPayload(CUSTOMER_UID, {
        problemPhotoUri: "content://media/picker/123",
        basePrice: 1000,
        discountAmount: 0,
        customerFeePercent: 0.0,
        customerFeeAmount: 0.0,
        partnerCommissionPercent: 15.0,
        partnerCommissionAmount: 150.0,
        finalPrice: 1000.0,
        partnerNetEarning: 850.0,
        settlementStatus: "PENDING",
      })
    )
  );

  // Notification creation and strict recipient privacy
  await assertSucceeds(
    custDb.collection("notifications").doc("n_1").set({
      userId: CUSTOMER_UID,
      bookingId: "bk_final",
      titleHi: "नई बुकिंग",
      titleEn: "New Booking",
      bodyHi: "आपकी बुकिंग दर्ज हुई।",
      bodyEn: "Your booking was created.",
      type: "NEW_BOOKING",
      read: false,
      createdAt: ts,
    })
  );
  await assertFails(otherDb.collection("notifications").doc("n_1").get());
  await assertFails(otherDb.collection("notifications").get());
  await assertSucceeds(custDb.collection("notifications").where("userId", "==", CUSTOMER_UID).get());
  await assertSucceeds(custDb.collection("notifications").doc("n_1").update({ read: true }));
  await assertFails(custDb.collection("notifications").doc("n_1").update({ titleEn: "hacked" }));
  await assertFails(custDb.collection("notifications").doc("n_1").delete());
  await assertSucceeds(adminDb.collection("notifications").doc("n_1").delete());
});

