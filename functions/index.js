/**
 * Cloud Functions v2 de GSM:
 * 1) Triggers Firestore -> FCM Push (asignación y chat).
 * 2) Microservicio HTTP REST (`apiSolicitudes`) con validación Bearer opcional (`REQUIRE_API_AUTH=true`).
 * 3) Proxy seguro de pagos Flow (`crearOrdenFlow`, `verificarPagoFlow`) usando secretos del servidor.
 * 4) Alerta preventiva SLA programada (`alertaSlaPreventiva`) al 75% del plazo.
 *
 * Despliegue: `firebase deploy --only functions` (requiere Firebase CLI autenticado).
 */
const { onDocumentUpdated, onDocumentCreated } = require("firebase-functions/v2/firestore");
const { onRequest } = require("firebase-functions/v2/https");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const crypto = require("crypto");
const admin = require("firebase-admin");

admin.initializeApp();

function firmarParametrosFlow(params, secretKey) {
  const payload = Object.keys(params)
    .sort()
    .map((k) => `${k}${params[k]}`)
    .join("");
  return crypto.createHmac("sha256", secretKey).update(payload).digest("hex");
}

function obtenerBaseUrlFlow() {
  return process.env.FLOW_ENVIRONMENT === "production"
    ? "https://www.flow.cl/api"
    : "https://sandbox.flow.cl/api";
}

async function verificarAuthSiRequerido(req, res) {
  if (process.env.REQUIRE_API_AUTH !== "true") return true;
  const header = String(req.headers.authorization || "");
  if (!header.startsWith("Bearer ")) {
    res.status(401).json({ error: "Token Bearer requerido." });
    return false;
  }
  try {
    req.user = await admin.auth().verifyIdToken(header.slice(7).trim());
    return true;
  } catch {
    res.status(401).json({ error: "Token inválido o expirado." });
    return false;
  }
}

exports.notificarAsignacionTicket = onDocumentUpdated("solicitudes/{codigo}", async (event) => {
  const antes = event.data.before.data();
  const despues = event.data.after.data();
  if (!antes || !despues || !despues.tecnicoId || antes.tecnicoId === despues.tecnicoId) return;

  const token = despues.tecnicoFcmToken;
  if (!token) return;

  await admin.messaging().send({
    token,
    notification: {
      title: `Ticket #${despues.codigoSeguimiento || event.params.codigo} asignado`,
      body: despues.titulo || "Tienes un nuevo ticket asignado.",
    },
    data: {
      tipo: "ASIGNACION",
      codigoSeguimiento: String(despues.codigoSeguimiento || event.params.codigo),
    },
  });
});

exports.notificarNuevoMensajeChat = onDocumentCreated("solicitudes/{codigo}/historial/{eventoId}", async (event) => {
  const msg = event.data.data();
  if (!msg || msg.esComentarioInterno) return;

  const ticketSnap = await admin.firestore().doc(`solicitudes/${event.params.codigo}`).get();
  const ticket = ticketSnap.data();
  if (!ticket) return;

  // Si el mensaje es del cliente, notifica al técnico; si es de soporte, notifica al cliente
  const tokenDestino = msg.perfilUsuario === "CLIENTE" ? ticket.tecnicoFcmToken : ticket.clienteFcmToken;
  if (!tokenDestino) return;

  const textoClaro =
    msg.comentario && !String(msg.comentario).startsWith("ENC:")
      ? String(msg.comentario)
      : "Tienes un nuevo mensaje en tu ticket.";

  await admin.messaging().send({
    token: tokenDestino,
    notification: {
      title: `Nuevo mensaje en #${ticket.codigoSeguimiento || event.params.codigo}`,
      body: textoClaro,
    },
    data: {
      tipo: "CHAT_MENSAJE",
      codigoSeguimiento: String(ticket.codigoSeguimiento || event.params.codigo),
    },
  });
});

/**
 * Microservicio HTTP REST propio (`GET` / `POST`) para consultas e integración externa de solicitudes.
 * - GET `?codigo=SOL-...` -> detalle JSON de un ticket o 404.
 * - GET `[?estado=RECIBIDA]` -> listado paginado (máx. 50) ordenado por `fechaCreacion` desc.
 * - POST `{ titulo, descripcion, referencia, [categoria], [prioridad], [clienteId] }` -> crea ticket `RECIBIDA` (201).
 */
exports.apiSolicitudes = onRequest({ cors: true }, async (req, res) => {
  if (!(await verificarAuthSiRequerido(req, res))) return;
  const db = admin.firestore();
  const col = db.collection("solicitudes");

  try {
    if (req.method === "GET") {
      const codigo = req.query.codigo ? String(req.query.codigo).trim() : "";
      if (codigo) {
        const snap = await col.doc(codigo).get();
        if (!snap.exists) {
          return res.status(404).json({ error: "Solicitud no encontrada", codigo });
        }
        return res.status(200).json({ id: snap.id, ...snap.data() });
      }

      let query = col.orderBy("fechaCreacion", "desc");
      if (req.query.estado) {
        query = col.where("estado", "==", String(req.query.estado).trim().toUpperCase())
          .orderBy("fechaCreacion", "desc");
      }
      const listSnap = await query.limit(50).get();
      const items = listSnap.docs.map((doc) => ({ id: doc.id, ...doc.data() }));
      return res.status(200).json({ total: items.length, solicitudes: items });
    }

    if (req.method === "POST") {
      const body = req.body && typeof req.body === "object" ? req.body : {};
      const titulo = String(body.titulo || "").trim();
      const descripcion = String(body.descripcion || "").trim();
      const referencia = String(body.referencia || "").trim();

      if (!titulo || !descripcion || !referencia) {
        return res.status(400).json({
          error: "Campos obligatorios faltantes: titulo, descripcion y referencia son requeridos."
        });
      }

      const ahora = Date.now();
      const codigoSeguimiento = String(body.codigoSeguimiento || `SOL-API-${ahora}`).trim();
      const nuevoTicket = {
        codigoSeguimiento,
        titulo,
        descripcion,
        referencia,
        categoria: String(body.categoria || "SOPORTE_GENERAL").toUpperCase(),
        estado: "RECIBIDA",
        prioridad: String(body.prioridad || "MEDIA").toUpperCase(),
        clienteId: Number(body.clienteId || 1),
        esSolicitudRemota: Boolean(body.esSolicitudRemota),
        fechaCreacion: ahora,
        fechaActualizacion: ahora,
      };

      await col.doc(codigoSeguimiento).set(nuevoTicket, { merge: true });
      return res.status(201).json({ mensaje: "Solicitud registrada", solicitud: nuevoTicket });
    }

    return res.status(405).json({ error: `Método ${req.method} no permitido. Usa GET o POST.` });
  } catch (err) {
    console.error("Error en apiSolicitudes:", err);
    return res.status(500).json({ error: "Error interno del microservicio GSM." });
  }
});

/**
 * Proxy seguro para crear órdenes de pago en Flow Chile sin exponer FLOW_SECRET_KEY en el APK.
 * Requiere configurar FLOW_API_KEY y FLOW_SECRET_KEY como secretos/variables de entorno en Cloud Functions.
 */
exports.crearOrdenFlow = onRequest({ cors: true }, async (req, res) => {
  if (req.method !== "POST") return res.status(405).json({ error: "Usa POST." });
  if (!(await verificarAuthSiRequerido(req, res))) return;

  const apiKey = process.env.FLOW_API_KEY;
  const secretKey = process.env.FLOW_SECRET_KEY;
  if (!apiKey || !secretKey) {
    return res.status(503).json({ error: "Credenciales Flow no configuradas en el servidor." });
  }

  const body = req.body && typeof req.body === "object" ? req.body : {};
  const amount = Number(body.amount);
  const email = String(body.email || "").trim();
  const commerceOrder = String(body.commerceOrder || "").trim();
  if (!commerceOrder || !email || !Number.isFinite(amount) || amount <= 0) {
    return res.status(400).json({ error: "Parámetros inválidos: commerceOrder, email y amount > 0 requeridos." });
  }

  const params = {
    apiKey,
    commerceOrder,
    subject: String(body.subject || "Suscripción GSM"),
    currency: "CLP",
    amount: String(Math.round(amount)),
    email,
    urlConfirmation: String(body.urlConfirmation || "https://example.com/flow/confirm"),
    urlReturn: String(body.urlReturn || "https://example.com/flow/return"),
  };
  params.s = firmarParametrosFlow(params, secretKey);

  try {
    const resp = await fetch(`${obtenerBaseUrlFlow()}/payment/create`, {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams(params).toString(),
    });
    const data = await resp.json();
    return res.status(resp.status).json(data);
  } catch (err) {
    console.error("Error en crearOrdenFlow:", err);
    return res.status(502).json({ error: "No se pudo conectar con Flow." });
  }
});

/**
 * Proxy seguro para verificar estado de pago Flow (`GET ?token=...`).
 */
exports.verificarPagoFlow = onRequest({ cors: true }, async (req, res) => {
  if (req.method !== "GET") return res.status(405).json({ error: "Usa GET." });
  if (!(await verificarAuthSiRequerido(req, res))) return;

  const apiKey = process.env.FLOW_API_KEY;
  const secretKey = process.env.FLOW_SECRET_KEY;
  const token = String(req.query.token || "").trim();
  if (!apiKey || !secretKey) {
    return res.status(503).json({ error: "Credenciales Flow no configuradas en el servidor." });
  }
  if (!token) return res.status(400).json({ error: "Query param 'token' requerido." });

  const params = { apiKey, token };
  params.s = firmarParametrosFlow(params, secretKey);

  try {
    const url = `${obtenerBaseUrlFlow()}/payment/getStatus?${new URLSearchParams(params).toString()}`;
    const resp = await fetch(url);
    const data = await resp.json();
    return res.status(resp.status).json(data);
  } catch (err) {
    console.error("Error en verificarPagoFlow:", err);
    return res.status(502).json({ error: "No se pudo consultar el estado en Flow." });
  }
});

/**
 * Alerta preventiva SLA: cada 30 min notifica por FCM al técnico cuando un ticket activo
 * alcanza >= 75% de su ventana SLA antes de quedar atrasado.
 */
exports.alertaSlaPreventiva = onSchedule("every 30 minutes", async () => {
  const db = admin.firestore();
  const ahora = Date.now();
  const estadosActivos = ["RECIBIDA", "EN_REVISION", "ASIGNADA", "EN_PROCESO", "PENDIENTE_INFORMACION"];
  const snap = await db.collection("solicitudes").where("estado", "in", estadosActivos).get();

  const promesas = snap.docs.map(async (doc) => {
    const t = doc.data();
    if (!t || t.alertaSla75Enviada || !t.fechaCreacion || !t.fechaLimite || !t.tecnicoFcmToken) return;
    const ventana = t.fechaLimite - t.fechaCreacion;
    if (ventana <= 0 || ahora < t.fechaCreacion + ventana * 0.75 || ahora >= t.fechaLimite) return;

    await admin.messaging().send({
      token: t.tecnicoFcmToken,
      notification: {
        title: `SLA próximo a vencer: #${t.codigoSeguimiento || doc.id}`,
        body: `${t.titulo || "Ticket activo"} superó el 75% de su plazo SLA.`,
      },
      data: {
        tipo: "SLA_PREVENTIVO",
        codigoSeguimiento: String(t.codigoSeguimiento || doc.id),
      },
    });
    await doc.ref.set({ alertaSla75Enviada: true }, { merge: true });
  });

  await Promise.allSettled(promesas);
});
