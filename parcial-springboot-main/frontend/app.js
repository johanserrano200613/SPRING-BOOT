"use strict";

const apiBase = document.querySelector('meta[name="api-base"]').content.replace(/\/$/, "");
const storageKey = "campustech.session";
const statuses = {
    PROGRAMADO: "Programado",
    EN_CURSO: "En curso",
    FINALIZADO: "Finalizado",
    CANCELADO: "Cancelado"
};
const roles = { ADMIN: "Administrador", USER: "Participante" };
const formatDate = new Intl.DateTimeFormat("es-CO", { dateStyle: "medium", timeStyle: "short" });
const sections = ["catalog", "enrollments", "users"];
const byId = id => document.getElementById(id);
const dialog = byId("workshop-dialog");
const messages = {
    login: byId("login-message"),
    app: byId("app-message"),
    user: byId("user-message"),
    dialog: byId("workshop-message")
};

let session = restoreSession();
let currentView = null;
let screenRequest;
let dialogVersion = 0;

function restoreSession() {
    try {
        const stored = JSON.parse(localStorage.getItem(storageKey));
        return stored?.token && Object.hasOwn(roles, stored.role) ? stored : null;
    } catch {
        return null;
    }
}

function persistSession(value) {
    session = value;
    try {
        if (value) localStorage.setItem(storageKey, JSON.stringify(value));
        else localStorage.removeItem(storageKey);
    } catch {
        // La sesión puede continuar en memoria si el navegador bloquea el almacenamiento.
    }
}

function notice(target, message = "", kind = "success") {
    target.textContent = message;
    target.dataset.kind = kind;
    target.hidden = !message;
}

async function api(path, { method = "GET", body, signal, publicRequest = false } = {}) {
    const headers = { Accept: "application/json" };
    const activeSession = session;
    if (!publicRequest && activeSession) headers.Authorization = "Bearer " + activeSession.token;
    if (body !== undefined) headers["Content-Type"] = "application/json";

    let response;
    try {
        response = await fetch(apiBase + path, {
            method, headers, signal, body: body === undefined ? undefined : JSON.stringify(body)
        });
    } catch (error) {
        if (error.name === "AbortError") throw error;
        throw new Error("No se pudo conectar con el backend. Comprueba que CampusTechHub esté ejecutándose.");
    }

    const hasJson = response.headers.get("Content-Type")?.includes("json");
    const data = response.status !== 204 && hasJson ? await response.json() : null;
    if (response.ok) return data;

    const message = data?.message || data?.detail || (
        response.status === 403 ? "No tienes permiso para realizar esta operación." :
        "No se pudo completar la petición (HTTP " + response.status + ")."
    );
    if (response.status === 401 && !publicRequest && session === activeSession) {
        signOut("Tu sesión terminó. Inicia sesión nuevamente.");
    }
    throw Object.assign(new Error(message), { status: response.status });
}

function element(tag, className, text) {
    const item = document.createElement(tag);
    if (className) item.className = className;
    if (text !== undefined) item.textContent = text;
    return item;
}

function action(label, handler, style = "secondary", disabled = false) {
    const button = element("button", "button " + style, label);
    button.type = "button";
    button.disabled = disabled;
    button.addEventListener("click", () => handler(button));
    return button;
}

function dateLabel(value) {
    const date = new Date(value);
    return value && Number.isFinite(date.getTime()) ? formatDate.format(date) : "Fecha no disponible";
}

function localDateInput(value) {
    const date = new Date(value);
    const local = new Date(date.getTime() - date.getTimezoneOffset() * 60_000);
    return local.toISOString().slice(0, 16);
}

function signOut(message = "") {
    screenRequest?.abort();
    persistSession(null);
    currentView = null;
    closeDialog();
    byId("app-view").hidden = true;
    byId("login-view").hidden = false;
    byId("filters").reset();
    byId("user-form").reset();
    byId("login-form").reset();
    byId("workshops").replaceChildren();
    byId("enrollment-list").replaceChildren();
    notice(messages.login, message, "error");
    byId("login-form").elements.email.focus();
}

function showApp() {
    byId("login-view").hidden = true;
    byId("app-view").hidden = false;
    byId("account-name").textContent = session.name;
    byId("account-initial").textContent = Array.from(session.name.trim())[0]?.toUpperCase() || "?";
    byId("account-role").textContent = roles[session.role];
    for (const target of document.querySelectorAll("[data-role]")) {
        target.hidden = target.dataset.role !== session.role;
    }
    showView("catalog");
}

function showView(view) {
    currentView = view;
    for (const section of sections) byId(section).hidden = section !== view;
    for (const button of document.querySelectorAll("[data-view]")) {
        if (button.dataset.view === view) button.setAttribute("aria-current", "page");
        else button.removeAttribute("aria-current");
    }
    notice(messages.app);
    notice(messages.user);
    byId("app-main").focus();
    void refresh();
}

async function refresh() {
    screenRequest?.abort();
    if (!session || currentView === "users") return;

    const controller = new AbortController();
    screenRequest = controller;
    const view = currentView;
    const { signal } = controller;
    const isCatalog = view === "catalog";
    const container = byId(isCatalog ? "workshops" : "enrollment-list");
    const status = byId(isCatalog ? "catalog-status" : "enrollments-status");
    status.textContent = "Cargando…";
    container.replaceChildren();
    container.setAttribute("aria-busy", "true");

    try {
        if (isCatalog) {
            const data = new FormData(byId("filters"));
            const query = new URLSearchParams();
            for (const [key, value] of data) {
                if (value.trim()) query.set(key, value.trim());
            }
            const workshopPath = "/workshops" + (query.size ? "?" + query : "");
            const [workshops, enrollments] = await Promise.all([
                api(workshopPath, { signal }),
                session.role === "USER" ? api("/enrollments/my", { signal }) : []
            ]);
            if (signal.aborted) return;
            const enrolled = new Set(enrollments.filter(enrollment => !enrollment.cancelledAt)
                .map(enrollment => enrollment.workshopId));
            status.textContent = workshops.length === 1 ? "1 taller" : workshops.length + " talleres";
            for (const workshop of workshops) container.append(workshopCard(workshop, enrolled.has(workshop.id)));
            if (!workshops.length) container.append(element("p", "empty", "No hay talleres con estos filtros."));
        } else {
            const enrollments = await api("/enrollments/my", { signal });
            if (signal.aborted) return;
            status.textContent = enrollments.length === 1 ? "1 inscripción" : enrollments.length + " inscripciones";
            for (const enrollment of enrollments) {
                container.append(enrollmentRow(enrollment));
            }
            if (!enrollments.length) container.append(element("p", "empty", "Aún no tienes inscripciones."));
        }
    } catch (error) {
        if (!signal.aborted && session) {
            status.textContent = "";
            notice(messages.app, error.message, "error");
            container.append(action("Volver a intentar", () => refresh()));
        }
    } finally {
        if (!signal.aborted) container.removeAttribute("aria-busy");
    }
}

function statusBadge(status) {
    const badge = element("span", "badge", statuses[status] || status);
    badge.dataset.status = status;
    return badge;
}

function workshopInfo(workshop) {
    const meta = element("div", "meta");
    meta.append(
        element("p", "", "Mentor: " + workshop.mentorName),
        element("p", "", dateLabel(workshop.scheduledAt)),
        element("p", "", "Cupos disponibles: " + workshop.availableSpots + " de " + workshop.maxCapacity)
    );
    return meta;
}

function workshopCard(workshop, isEnrolled) {
    const card = element("article", "card");
    const header = element("div", "card-top");
    header.append(element("span", "category", workshop.category), statusBadge(workshop.status));
    const actions = element("div", "actions");
    actions.append(action("Ver detalle", () => showDetail(workshop.id)));

    if (session.role === "ADMIN") {
        actions.append(
            action("Editar", () => editWorkshop(workshop)),
            action("Cambiar estado", () => editStatus(workshop), "secondary",
                workshop.status === "CANCELADO" || workshop.status === "FINALIZADO"),
            action("Ver asistentes", () => showAttendees(workshop), "quiet")
        );
    } else {
        const scheduled = enrollmentIsOpen(workshop.status, workshop.scheduledAt);
        const open = scheduled && workshop.availableSpots > 0;
        const label = isEnrolled ? "Ya inscrito" : open ? "Inscribirme" :
            scheduled ? "Sin cupos" : "Inscripción cerrada";
        actions.append(action(label, button => changeEnrollment(button, workshop.id, "POST"),
            "primary", isEnrolled || !open));
    }

    card.append(header, element("h3", "", workshop.title), element("p", "card-copy", workshop.description),
        workshopInfo(workshop), actions);
    return card;
}

function enrollmentIsOpen(status, scheduledAt) {
    return status === "PROGRAMADO" && new Date(scheduledAt).getTime() > Date.now();
}

function enrollmentRow(enrollment) {
    const row = element("article", "list-item");
    const info = element("div");
    info.append(element("h3", "", enrollment.workshopTitle),
        element("p", "muted", "Inscripción: " + dateLabel(enrollment.enrolledAt)));
    info.append(element("p", "muted", "Taller: " + dateLabel(enrollment.scheduledAt)));
    if (enrollment.cancelledAt) {
        info.append(element("p", "muted", "Cancelada: " + dateLabel(enrollment.cancelledAt)));
    }
    const actions = element("div", "actions");
    actions.append(statusBadge(enrollment.workshopStatus));
    actions.append(action("Ver detalle", () => showDetail(enrollment.workshopId)));
    if (!enrollment.cancelledAt && enrollmentIsOpen(enrollment.workshopStatus, enrollment.scheduledAt)) {
        actions.append(action("Cancelar inscripción", button => changeEnrollment(button, enrollment.workshopId, "DELETE")));
    }
    row.append(info, actions);
    return row;
}

async function changeEnrollment(button, workshopId, method) {
    const creating = method === "POST";
    if (!creating && !window.confirm("¿Quieres cancelar tu inscripción a este taller?")) return;
    button.disabled = true;
    try {
        await api("/workshops/" + workshopId + "/enroll", { method });
        if (!session) return;
        notice(messages.app, creating ? "Inscripción confirmada." : "Inscripción cancelada.");
        await refresh();
    } catch (error) {
        if (!session) return;
        notice(messages.app, error.message, "error");
        if (error.status === 409) await refresh();
    } finally {
        button.disabled = false;
    }
}

function beginDialog(title, panel) {
    const version = ++dialogVersion;
    byId("workshop-title").textContent = title;
    for (const id of ["workshop-detail", "workshop-form", "status-form"]) byId(id).hidden = id !== panel;
    byId("workshop-detail").replaceChildren();
    notice(messages.dialog);
    if (!dialog.open) dialog.showModal();
    return version;
}

function closeDialog() {
    if (dialog.open) dialog.close();
    dialogVersion++;
}

async function showDetail(workshopId) {
    const version = beginDialog("Detalle del taller", "workshop-detail");
    const detail = byId("workshop-detail");
    detail.append(element("p", "muted", "Cargando…"));
    try {
        const workshop = await api("/workshops/" + workshopId);
        if (version !== dialogVersion) return;
        byId("workshop-title").textContent = workshop.title;
        const top = element("div", "card-top");
        top.append(element("span", "category", workshop.category), statusBadge(workshop.status));
        detail.replaceChildren(top, element("p", "card-copy", workshop.description), workshopInfo(workshop));
    } catch (error) {
        if (version === dialogVersion) {
            detail.replaceChildren();
            notice(messages.dialog, error.message, "error");
        }
    }
}

async function showAttendees(workshop) {
    const version = beginDialog("Asistentes · " + workshop.title, "workshop-detail");
    const detail = byId("workshop-detail");
    detail.append(element("p", "muted", "Cargando…"));
    try {
        const attendees = await api("/workshops/" + workshop.id + "/enrollments");
        if (version !== dialogVersion) return;
        const list = element("div", "list");
        for (const attendee of attendees) {
            const row = element("div", "list-item");
            row.append(element("strong", "", attendee.name), element("span", "muted", attendee.email));
            list.append(row);
        }
        detail.replaceChildren(attendees.length ? list : element("p", "empty", "Aún no hay asistentes inscritos."));
    } catch (error) {
        if (version === dialogVersion) {
            detail.replaceChildren();
            notice(messages.dialog, error.message, "error");
        }
    }
}

function editWorkshop(workshop) {
    const form = byId("workshop-form");
    form.reset();
    form.dataset.id = workshop?.id || "";
    form.dataset.originalLocal = workshop ? localDateInput(workshop.scheduledAt) : "";
    form.dataset.originalInstant = workshop?.scheduledAt || "";
    if (workshop) {
        for (const field of ["title", "description", "mentorName", "category", "maxCapacity"]) {
            form.elements[field].value = workshop[field];
        }
        form.elements.scheduledAt.value = form.dataset.originalLocal;
    }
    beginDialog(workshop ? "Editar taller" : "Crear taller", "workshop-form");
}

function editStatus(workshop) {
    const form = byId("status-form");
    form.dataset.id = workshop.id;
    form.elements.status.value = workshop.status;
    beginDialog("Cambiar estado · " + workshop.title, "status-form");
}

function handleForm(id, messageTarget, callback) {
    const form = byId(id);
    form.addEventListener("submit", async event => {
        event.preventDefault();
        const button = form.querySelector('button[type="submit"]');
        notice(messageTarget);
        button.disabled = true;
        try {
            await callback(Object.fromEntries(new FormData(form)), form);
        } catch (error) {
            if (id === "login-form" || session) notice(messageTarget, error.message, "error");
        } finally {
            button.disabled = false;
        }
    });
}

handleForm("login-form", messages.login, async (values, form) => {
    const account = await api("/auth/login", { method: "POST", body: values, publicRequest: true });
    persistSession(account);
    form.reset();
    showApp();
});

handleForm("user-form", messages.user, async (values, form) => {
    const created = await api("/users", { method: "POST", body: values });
    form.reset();
    notice(messages.user, "Cuenta creada para " + created.email + ".");
});

handleForm("workshop-form", messages.dialog, async (values, form) => {
    const { id, originalLocal, originalInstant } = form.dataset;
    values.scheduledAt = values.scheduledAt === originalLocal
        ? originalInstant : new Date(values.scheduledAt).toISOString();
    values.maxCapacity = Number(values.maxCapacity);
    await api(id ? "/workshops/" + id : "/workshops", { method: id ? "PUT" : "POST", body: values });
    closeDialog();
    notice(messages.app, id ? "Taller actualizado." : "Taller creado.");
    await refresh();
});

handleForm("status-form", messages.dialog, async (values, form) => {
    await api("/workshops/" + form.dataset.id + "/status", { method: "PATCH", body: values });
    closeDialog();
    notice(messages.app, "Estado actualizado.");
    await refresh();
});

for (const button of document.querySelectorAll("[data-view]")) {
    button.addEventListener("click", () => showView(button.dataset.view));
}

byId("filters").addEventListener("submit", event => {
    event.preventDefault();
    notice(messages.app);
    void refresh();
});
byId("filters").addEventListener("reset", () => queueMicrotask(() => {
    if (session && currentView === "catalog") {
        notice(messages.app);
        void refresh();
    }
}));
byId("new-workshop").addEventListener("click", () => editWorkshop());
byId("logout").addEventListener("click", () => signOut());
byId("close-dialog").addEventListener("click", closeDialog);
dialog.addEventListener("cancel", event => {
    event.preventDefault();
    closeDialog();
});

if (session) showApp();
