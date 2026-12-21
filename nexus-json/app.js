const state = {
  rol: "ORGANIZADOR",
  conectadoBD: false,
  equipos: [],
  torneos: [],
  partidas: [],
  ranking: []
};

function mostrarToast(mensaje) {
  const toast = document.getElementById("toast");
  toast.textContent = mensaje;
  toast.classList.add("show");
  setTimeout(() => toast.classList.remove("show"), 3200);
}

function puedeGestionar() {
  return state.rol === "ORGANIZADOR" || state.rol === "ADMINISTRADOR";
}

function actualizarPermisosUI() {
  const banner = document.getElementById("bannerPermisos");
  const textos = {
    JUGADOR: "Polimorfismo de Rol [JUGADOR]: puedes explorar torneos, registrar tu equipo e inscribirlo.",
    ORGANIZADOR: "Polimorfismo de Rol [ORGANIZADOR]: puedes crear torneos, programar partidas y registrar marcadores.",
    ADMINISTRADOR: "Polimorfismo de Rol [ADMINISTRADOR]: control total sobre torneos, equipos, partidas y rankings."
  };
  const estadoBD = state.conectadoBD ? " · Conectado a PostgreSQL (nexus_db)" : " · Modo sin servidor Java";
  banner.textContent = textos[state.rol] + estadoBD;

  document.getElementById("btnAbrirModalTorneo").classList.toggle("hidden", !puedeGestionar());
  document.getElementById("btnAbrirModalPartida").classList.toggle("hidden", !puedeGestionar());
}

function cambiarVista(vista) {
  document.querySelectorAll(".view").forEach((v) => v.classList.remove("active"));
  document.querySelectorAll(".nav-btn").forEach((b) => b.classList.remove("active"));

  document.getElementById(`view-${vista}`).classList.add("active");
  document.querySelector(`.nav-btn[data-view="${vista}"]`).classList.add("active");
}

function toggleForm(id, mostrar) {
  document.getElementById(id).classList.toggle("hidden", !mostrar);
}

function obtenerNombreEquipo(id) {
  const eq = state.equipos.find((e) => e.id === id);
  return eq ? eq.nombre : `Equipo #${id}`;
}

async function fetchJsonSeguro(url, fallback) {
  try {
    const res = await fetch(url);
    if (!res.ok) {
      console.warn(`NEXUS API [${url}] respondió HTTP ${res.status}`);
      return { ok: false, data: fallback };
    }
    const data = await res.json();
    return { ok: true, data };
  } catch (err) {
    console.warn(`NEXUS API [${url}] sin conexión:`, err);
    return { ok: false, data: fallback };
  }
}

async function cargarDesdeBackend() {
  const idTorneoRanking = Number(document.getElementById("rankingTorneoSelect").value || 1);

  const fallbackEquipos = [
    { id: 1, nombre: "Vanguard Esports", capitan: "lucas_gg", integrantes: ["lucas_gg"], descripcion: "Escuadra competitiva", estado: "ACTIVO" },
    { id: 2, nombre: "Nebula Gaming", capitan: "diego_mid", integrantes: ["diego_mid"], descripcion: "Roster competitivo", estado: "ACTIVO" }
  ];
  const fallbackTorneos = [
    { id: 1, nombre: "NEXUS Winter Championship", videojuego: "Valorant", modalidad: "5v5 Eliminación", maxParticipantes: 16, premio: 1500, estado: "INSCRIPCIONES", inscritos: [1, 2] }
  ];
  const fallbackPartidas = [
    { id: 1, idTorneo: 1, ronda: "Cuartos de Final", equipoLocal: 1, equipoVisitante: 2, marcadorLocal: 13, marcadorVisitante: 9, estado: "FINALIZADA", puntosGanador: 3 }
  ];

  const [estadoRes, torneosRes, equiposRes, partidasRes, rankingRes] = await Promise.all([
    fetchJsonSeguro("/api/estado", { ok: false }),
    fetchJsonSeguro("/api/torneos", fallbackTorneos),
    fetchJsonSeguro("/api/equipos", fallbackEquipos),
    fetchJsonSeguro("/api/partidas", fallbackPartidas),
    fetchJsonSeguro(`/api/ranking?idTorneo=${idTorneoRanking}`, [])
  ]);

  state.conectadoBD = Boolean(estadoRes.ok && estadoRes.data && estadoRes.data.ok);
  state.torneos = Array.isArray(torneosRes.data) ? torneosRes.data : fallbackTorneos;
  state.equipos = Array.isArray(equiposRes.data) ? equiposRes.data : fallbackEquipos;
  state.partidas = Array.isArray(partidasRes.data) ? partidasRes.data : fallbackPartidas;
  state.ranking = Array.isArray(rankingRes.data) ? rankingRes.data : [];

  renderAll();
}

function renderStats() {
  const stats = [
    { valor: state.torneos.length, label: "Torneos en BD" },
    { valor: state.equipos.length, label: "Equipos Registrados" },
    { valor: state.partidas.length, label: "Partidas Programadas" },
    {
      valor: `$${state.torneos.reduce((acc, t) => acc + Number(t.premio || 0), 0)}`,
      label: "Premios Acumulados"
    }
  ];

  document.getElementById("statsGrid").innerHTML = stats
    .map((s) => `<div class="stat-box"><strong>${s.valor}</strong><span>${s.label}</span></div>`)
    .join("");
}

function renderTorneos() {
  const tarjetaHTML = (t) => `
    <article class="card">
      <div style="display:flex;justify-content:space-between;align-items:center;gap:.5rem;">
        <span class="badge">${t.videojuego}</span>
        <span class="badge ok">${t.estado}</span>
      </div>
      <h3 style="margin-top:.75rem;">${t.nombre}</h3>
      <div class="card-meta">
        <span>Modalidad: <strong>${t.modalidad}</strong></span>
        <span>Cupos: <strong>${(t.inscritos || []).length} / ${t.maxParticipantes} equipos</strong></span>
        <span>Premio: <strong>$${Number(t.premio || 0).toFixed(2)} USD</strong></span>
      </div>
    </article>
  `;

  document.getElementById("inicioTorneosGrid").innerHTML = state.torneos.map(tarjetaHTML).join("");
  document.getElementById("torneosGrid").innerHTML = state.torneos.map(tarjetaHTML).join("");
}

function renderEquipos() {
  document.getElementById("equiposGrid").innerHTML = state.equipos
    .map(
      (e) => `
      <article class="card">
        <div style="display:flex;justify-content:space-between;align-items:center;">
          <span class="badge ok">${e.estado}</span>
          <span style="font-size:.8rem;color:var(--text-muted);">ID #${e.id}</span>
        </div>
        <h3 style="margin-top:.75rem;">${e.nombre}</h3>
        <p class="subtitle" style="margin:.5rem 0;">${e.descripcion || ""}</p>
      </article>
    `
    )
    .join("");
}

function renderPartidas() {
  document.getElementById("partidasGrid").innerHTML = state.partidas
    .map((p) => {
      const torneo = state.torneos.find((t) => t.id === p.idTorneo);
      const ganadorTexto =
        p.estado === "FINALIZADA"
          ? p.marcadorLocal > p.marcadorVisitante
            ? `Ganador: ${obtenerNombreEquipo(p.equipoLocal)}`
            : `Ganador: ${obtenerNombreEquipo(p.equipoVisitante)}`
          : "Pendiente de resultado";

      return `
        <article class="card">
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <span class="badge">${torneo ? torneo.nombre : "Torneo #" + p.idTorneo}</span>
            <span class="badge ${p.estado === "FINALIZADA" ? "ok" : ""}">${p.ronda} · ${p.estado}</span>
          </div>
          <div class="match-score">
            <span>${obtenerNombreEquipo(p.equipoLocal)}</span>
            <span>${p.marcadorLocal} - ${p.marcadorVisitante}</span>
            <span>${obtenerNombreEquipo(p.equipoVisitante)}</span>
          </div>
          <p class="subtitle">${ganadorTexto}</p>
          ${
            puedeGestionar()
              ? `<div class="score-inputs">
                  <input type="number" id="ml-${p.id}" min="0" value="${p.marcadorLocal}" />
                  <span>vs</span>
                  <input type="number" id="mv-${p.id}" min="0" value="${p.marcadorVisitante}" />
                  <button class="btn btn-primary" onclick="guardarMarcador(${p.id})">Guardar en BD</button>
                </div>`
              : ""
          }
        </article>
      `;
    })
    .join("");
}

async function guardarMarcador(idPartida) {
  const ml = Number(document.getElementById(`ml-${idPartida}`).value);
  const mv = Number(document.getElementById(`mv-${idPartida}`).value);

  if (ml === mv) {
    mostrarToast("No se permiten empates para definir ganador.");
    return;
  }

  const res = await fetch("/api/partidas", {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ idPartida, marcadorLocal: ml, marcadorVisitante: mv, puntosGanador: 3 })
  });

  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    mostrarToast(data.error || "Error al guardar resultado.");
    return;
  }

  await cargarDesdeBackend();
  mostrarToast("Resultado guardado en PostgreSQL y ranking actualizado.");
}

function renderSelectores() {
  const opcionesTorneos = state.torneos
    .map((t) => `<option value="${t.id}">${t.nombre}</option>`)
    .join("");
  document.getElementById("pTorneo").innerHTML = opcionesTorneos;

  const selectRanking = document.getElementById("rankingTorneoSelect");
  const valorPrevio = selectRanking.value || String(state.torneos[0]?.id || 1);
  selectRanking.innerHTML = opcionesTorneos;
  selectRanking.value = valorPrevio;

  const opcionesEquipos = state.equipos
    .map((e) => `<option value="${e.id}">${e.nombre}</option>`)
    .join("");
  document.getElementById("pLocal").innerHTML = opcionesEquipos;
  document.getElementById("pVisitante").innerHTML = opcionesEquipos;
}

function renderRanking() {
  const filas = state.ranking.length ? state.ranking : [];
  document.getElementById("rankingBody").innerHTML = filas
    .map(
      (fila) => `
      <tr>
        <td><strong>#${fila.posicion}</strong></td>
        <td>${fila.nombreEquipo}</td>
        <td><strong style="color:var(--purple);">${fila.puntos} pts</strong></td>
        <td>${fila.victorias}</td>
        <td>${fila.derrotas}</td>
        <td><span class="badge ok">ACTIVO</span></td>
      </tr>
    `
    )
    .join("");
}

function renderAll() {
  actualizarPermisosUI();
  renderStats();
  renderTorneos();
  renderEquipos();
  renderPartidas();
  renderSelectores();
  renderRanking();
}

document.querySelectorAll(".nav-btn").forEach((btn) => {
  btn.addEventListener("click", () => cambiarVista(btn.dataset.view));
});

document.getElementById("rolActivo").addEventListener("change", (e) => {
  state.rol = e.target.value;
  renderAll();
});

document.getElementById("btnAbrirModalTorneo").addEventListener("click", () => toggleForm("formTorneoCard", true));
document.getElementById("btnAbrirModalEquipo").addEventListener("click", () => toggleForm("formEquipoCard", true));
document.getElementById("btnAbrirModalPartida").addEventListener("click", () => toggleForm("formPartidaCard", true));
document.getElementById("rankingTorneoSelect").addEventListener("change", cargarDesdeBackend);

document.getElementById("formTorneo").addEventListener("submit", async (e) => {
  e.preventDefault();
  const payload = {
    nombre: document.getElementById("tNombre").value.trim(),
    videojuego: document.getElementById("tJuego").value.trim(),
    modalidad: document.getElementById("tModalidad").value.trim(),
    maxParticipantes: Number(document.getElementById("tMax").value),
    premio: Number(document.getElementById("tPremio").value),
    estado: document.getElementById("tEstado").value
  };

  const res = await fetch("/api/torneos", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload)
  });

  const data = await res.json().catch(() => ({}));
  if (res.ok) {
    e.target.reset();
    toggleForm("formTorneoCard", false);
    await cargarDesdeBackend();
    mostrarToast("Torneo guardado en PostgreSQL.");
  } else {
    mostrarToast(data.error || "No se pudo crear el torneo en la BD.");
  }
});

document.getElementById("formEquipo").addEventListener("submit", async (e) => {
  e.preventDefault();
  const payload = {
    nombre: document.getElementById("eNombre").value.trim(),
    descripcion: document.getElementById("eDescripcion").value.trim()
  };

  const res = await fetch("/api/equipos", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload)
  });

  const data = await res.json().catch(() => ({}));
  if (res.ok) {
    e.target.reset();
    toggleForm("formEquipoCard", false);
    await cargarDesdeBackend();
    mostrarToast("Equipo registrado en PostgreSQL.");
  } else {
    mostrarToast(data.error || "No se pudo registrar el equipo.");
  }
});

document.getElementById("formPartida").addEventListener("submit", async (e) => {
  e.preventDefault();
  const local = Number(document.getElementById("pLocal").value);
  const visitante = Number(document.getElementById("pVisitante").value);

  if (local === visitante) {
    mostrarToast("Selecciona dos equipos distintos.");
    return;
  }

  const payload = {
    idTorneo: Number(document.getElementById("pTorneo").value),
    ronda: document.getElementById("pRonda").value.trim(),
    equipoLocal: local,
    equipoVisitante: visitante
  };

  const res = await fetch("/api/partidas", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload)
  });

  const data = await res.json().catch(() => ({}));
  if (res.ok) {
    e.target.reset();
    toggleForm("formPartidaCard", false);
    await cargarDesdeBackend();
    mostrarToast("Partida guardada en PostgreSQL.");
  } else {
    mostrarToast(data.error || "No se pudo programar la partida.");
  }
});

cargarDesdeBackend();