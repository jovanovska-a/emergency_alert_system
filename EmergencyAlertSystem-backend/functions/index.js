// functions/index.js
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

initializeApp();
const db = getFirestore();
const messaging = getMessaging();

/**
 * ALERTS - Sends to responders matching emergency type
 */
exports.onAlertCreated2 = onDocumentCreated(
  {
    document: "Alerts/{alertId}",
    region: "us-central1"
  },
  async (event) => {
    const alert = event.data?.data();
    if (!alert) return;

    const alertTypeRaw = alert.type || "";
    const alertType = alertTypeRaw.toLowerCase();
    const location = alert.location || "";
    const username = alert.username || "";
    const fullName = alert.fullName || "";
    const status = alert.status || "Unresolved";

    // Responders of matching emergency type
    const respondersSnap = await db
      .collection("Users")
      .where("type", "==", "Responder")
      .where("emergency", "==", alertType)
      .get();

    if (respondersSnap.empty) {
      console.log("❌ No responders found for type:", alertType);
      return;
    }

    const tokens = [];
    respondersSnap.forEach((doc) => {
      const data = doc.data();
      if (data.fcmToken) tokens.push(data.fcmToken);
    });

    if (!tokens.length) {
      console.log("❌ No FCM tokens for responders of type:", alertType);
      return;
    }

    const title = `🚨 New ${alertTypeRaw} alert`;
    const body = `${fullName || username} needs assistance at ${location}`;

    const message = {
      data: {
        category: "alert",            // identify as alert
        title,
        body,
        alertId: event.params.alertId,
        alertType: alertTypeRaw,      // explicit name
        status,
        username: username || ""
      },
      tokens,
      android: { priority: "high" },
      timeToLive: 3600
    };

    console.log("🆘 ALERT:", tokens.length, "tokens for", alertType);

    const resp = await messaging.sendEachForMulticast(message);

    resp.responses.forEach((r, idx) => {
      const token = tokens[idx];
      if (r.success) {
        console.log(`✅ ALERT success[${idx}]: ${token?.substring(0, 20)}...`);
      } else {
        console.log(`❌ ALERT error[${idx}]: ${token?.substring(0, 20)}... ${r.error?.message}`);
      }
    });

    console.log(`📤 ALERT: ${resp.successCount}/${tokens.length} delivered`);
  }
);

/**
 * INCIDENTS - Sends to ALL Users EXCEPT the creator
 */
exports.onIncidentCreated2 = onDocumentCreated(
  {
    document: "Incidents/{incidentId}",
    region: "us-central1"
  },
  async (event) => {
    const incident = event.data?.data();
    if (!incident) return;

    const incidentId = event.params.incidentId;
    const creatorUid = incident.userUid;
    if (!creatorUid) {
      console.log("❌ No creator UID found");
      return;
    }

    const location = incident.location || "";
    const incidentTypeRaw = incident.incidentType || "";
    const title = incident.title || "New incident";
    const username = incident.username || "A user";

    const usersSnap = await db
      .collection("Users")
      .where("type", "==", "User")
      .get();

    if (usersSnap.empty) {
      console.log("❌ No users found");
      return;
    }

    const tokens = [];
    usersSnap.forEach((doc) => {
      const uid = doc.id;
      const data = doc.data();

      if (uid === creatorUid) {
        console.log(`⏭️ Skipping creator: ${uid.substring(0, 8)}...`);
        return;
      }

      if (data.fcmToken) {
        tokens.push(data.fcmToken);
      }
    });

    if (!tokens.length) {
      console.log("❌ No FCM tokens for other users");
      return;
    }

    const body = `${incidentTypeRaw || "Incident"} incident at ${location}`;

    const message = {
      notification: {
        title: `🚨 New ${incidentTypeRaw} Incident`,
        body
      },
      data: {
        category: "incident",         // identify as incident
        title: `🚨 New ${incidentTypeRaw} Incident`,
        body,
        incidentId,
        incidentType: incidentTypeRaw,
        location,
        username
      },
      tokens,
      android: { priority: "high" },
      apns: {
        headers: { "apns-priority": "10" }
      }
    };

    console.log(`🚨 INCIDENT: ${tokens.length} users (excluded creator ${creatorUid.substring(0, 8)}...)`);

    try {
      const resp = await messaging.sendEachForMulticast(message);

      resp.responses.forEach((r, idx) => {
        const token = tokens[idx];
        if (r.success) {
          console.log(`✅ INCIDENT success[${idx}]: ${token?.substring(0, 20)}...`);
        } else {
          console.log(`❌ INCIDENT error[${idx}]: ${r.error?.message}`);
        }
      });

      console.log(`📤 INCIDENT: ${resp.successCount}/${tokens.length} delivered`);
    } catch (error) {
      console.error("❌ Send failed:", error);
    }
  }
);
