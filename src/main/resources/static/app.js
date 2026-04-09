const API_BASE = "";

const state = {
    token: "",
    currentUser: null,
    page: 0,
    size: 10,
    editingTaskId: null,
    tasks: [],
    pageInfo: null,
    reminderInfo: null,
    activeView: "board"
};

const elements = {
    authState: document.getElementById("authState"),
    logoutButton: document.getElementById("logoutButton"),
    currentUserCard: document.getElementById("currentUserCard"),
    currentUserName: document.getElementById("currentUserName"),
    currentUserMeta: document.getElementById("currentUserMeta"),
    messageBox: document.getElementById("messageBox"),
    loginForm: document.getElementById("loginForm"),
    registerForm: document.getElementById("registerForm"),
    taskForm: document.getElementById("taskForm"),
    taskFormTitle: document.getElementById("taskFormTitle"),
    resetTaskFormButton: document.getElementById("resetTaskFormButton"),
    taskId: document.getElementById("taskId"),
    taskTitle: document.getElementById("taskTitle"),
    taskDescription: document.getElementById("taskDescription"),
    taskPriority: document.getElementById("taskPriority"),
    taskStatus: document.getElementById("taskStatus"),
    taskDueDate: document.getElementById("taskDueDate"),
    keywordFilter: document.getElementById("keywordFilter"),
    statusFilter: document.getElementById("statusFilter"),
    priorityFilter: document.getElementById("priorityFilter"),
    dueAfterFilter: document.getElementById("dueAfterFilter"),
    dueBeforeFilter: document.getElementById("dueBeforeFilter"),
    pageSizeFilter: document.getElementById("pageSizeFilter"),
    applyFiltersButton: document.getElementById("applyFiltersButton"),
    clearFiltersButton: document.getElementById("clearFiltersButton"),
    refreshRemindersButton: document.getElementById("refreshRemindersButton"),
    reminderCount: document.getElementById("reminderCount"),
    taskTableBody: document.getElementById("taskTableBody"),
    emptyState: document.getElementById("emptyState"),
    taskCountPill: document.getElementById("taskCountPill"),
    pageInfoPill: document.getElementById("pageInfoPill"),
    prevPageButton: document.getElementById("prevPageButton"),
    nextPageButton: document.getElementById("nextPageButton"),
    tableViewButton: document.getElementById("tableViewButton"),
    boardViewButton: document.getElementById("boardViewButton"),
    tableShell: document.getElementById("tableShell"),
    boardShell: document.getElementById("boardShell"),
    metricTotalValue: document.getElementById("metricTotalValue"),
    metricTotalMeta: document.getElementById("metricTotalMeta"),
    metricOpenValue: document.getElementById("metricOpenValue"),
    metricOpenMeta: document.getElementById("metricOpenMeta"),
    metricCompletedValue: document.getElementById("metricCompletedValue"),
    metricCompletedMeta: document.getElementById("metricCompletedMeta"),
    metricDueSoonValue: document.getElementById("metricDueSoonValue"),
    metricDueSoonMeta: document.getElementById("metricDueSoonMeta"),
    boardTodo: document.getElementById("boardTodo"),
    boardInProgress: document.getElementById("boardInProgress"),
    boardCompleted: document.getElementById("boardCompleted"),
    boardCancelled: document.getElementById("boardCancelled"),
    boardTodoCount: document.getElementById("boardTodoCount"),
    boardProgressCount: document.getElementById("boardProgressCount"),
    boardCompletedCount: document.getElementById("boardCompletedCount"),
    boardCancelledCount: document.getElementById("boardCancelledCount"),
    adminPanel: document.getElementById("adminPanel"),
    auditLogList: document.getElementById("auditLogList"),
    refreshAuditLogsButton: document.getElementById("refreshAuditLogsButton")
};

document.addEventListener("DOMContentLoaded", async () => {
    bindEvents();
    await initializeSession();
});

function bindEvents() {
    elements.registerForm.addEventListener("submit", handleRegister);
    elements.loginForm.addEventListener("submit", handleLogin);
    elements.logoutButton.addEventListener("click", () => void handleLogout());
    elements.boardViewButton.addEventListener("click", () => setViewMode("board"));
    elements.tableViewButton.addEventListener("click", () => setViewMode("table"));
    elements.taskForm.addEventListener("submit", handleTaskSubmit);
    elements.resetTaskFormButton.addEventListener("click", resetTaskForm);
    elements.applyFiltersButton.addEventListener("click", () => {
        state.page = 0;
        void loadTasks();
    });
    elements.clearFiltersButton.addEventListener("click", clearFilters);
    elements.refreshRemindersButton.addEventListener("click", () => void loadReminders());
    elements.refreshAuditLogsButton.addEventListener("click", () => void loadAuditLogs());
    elements.prevPageButton.addEventListener("click", () => changePage(-1));
    elements.nextPageButton.addEventListener("click", () => changePage(1));
    elements.pageSizeFilter.addEventListener("change", () => {
        state.size = Number(elements.pageSizeFilter.value);
        state.page = 0;
        void loadTasks();
    });
    elements.taskTableBody.addEventListener("click", handleTaskTableClick);
    elements.taskTableBody.addEventListener("change", event => {
        void handleStatusSelectChange(event);
    });
    elements.boardShell.addEventListener("click", handleTaskTableClick);
    elements.boardShell.addEventListener("change", event => {
        void handleStatusSelectChange(event);
    });
}

async function initializeSession() {
    renderAuthState();
    syncViewMode();
    if (!state.token) {
        const restored = await refreshSession(true);
        if (!restored) {
            renderTasks(null);
            renderAuditLogs([]);
            renderMetrics();
            return;
        }
    }

    try {
        await loadProfile();
        await Promise.all([loadTasks(), loadReminders(), loadAuditLogs()]);
    } catch (error) {
        clearSession();
        showMessage(error.message || "Session expired. Please login again.", "error");
    }
}

async function handleRegister(event) {
    event.preventDefault();
    const payload = {
        username: document.getElementById("registerUsername").value.trim(),
        displayName: document.getElementById("registerDisplayName").value.trim(),
        password: document.getElementById("registerPassword").value
    };

    try {
        const response = await fetchJson("/api/auth/register", {
            method: "POST",
            body: JSON.stringify(payload)
        });
        applyAuthPayload(response.data);
        showMessage(response.message || "Registration successful.", "success");
        elements.registerForm.reset();
        await Promise.all([loadProfile(), loadTasks(), loadReminders(), loadAuditLogs()]);
    } catch (error) {
        showMessage(error.message, "error");
    }
}

async function handleLogin(event) {
    event.preventDefault();
    const payload = {
        username: document.getElementById("loginUsername").value.trim(),
        password: document.getElementById("loginPassword").value
    };

    try {
        const response = await fetchJson("/api/auth/login", {
            method: "POST",
            body: JSON.stringify(payload)
        });
        applyAuthPayload(response.data);
        showMessage(response.message || "Login successful.", "success");
        elements.loginForm.reset();
        await Promise.all([loadProfile(), loadTasks(), loadReminders(), loadAuditLogs()]);
    } catch (error) {
        showMessage(error.message, "error");
    }
}

async function handleLogout() {
    try {
        if (state.token) {
            await fetchJson("/api/auth/logout", {
                method: "DELETE"
            }, false);
        }
    } catch (error) {
        console.warn("Logout request failed:", error.message);
    } finally {
        clearSession();
        showMessage("Logged out successfully.", "success");
    }
}

async function handleTaskSubmit(event) {
    event.preventDefault();
    if (!state.token) {
        showMessage("Please login before managing tasks.", "error");
        return;
    }

    const payload = {
        title: elements.taskTitle.value.trim(),
        description: elements.taskDescription.value.trim(),
        priority: elements.taskPriority.value,
        status: elements.taskStatus.value,
        dueDate: formatDateTimeLocalValue(elements.taskDueDate.value)
    };

    if (!payload.description) {
        delete payload.description;
    }
    if (!payload.dueDate) {
        delete payload.dueDate;
    }
    if (!state.editingTaskId) {
        delete payload.status;
    }

    try {
        const response = state.editingTaskId
            ? await fetchJson(`/api/tasks/${state.editingTaskId}`, {
                method: "PUT",
                body: JSON.stringify(payload)
            })
            : await fetchJson("/api/tasks", {
                method: "POST",
                body: JSON.stringify(payload)
            });

        showMessage(response.message || (state.editingTaskId ? "Task updated." : "Task created."), "success");
        resetTaskForm();
        await Promise.all([loadTasks(), loadReminders(), loadAuditLogs()]);
    } catch (error) {
        showMessage(error.message, "error");
    }
}

function handleTaskTableClick(event) {
    const actionButton = event.target.closest("button[data-action]");
    if (!actionButton) {
        return;
    }

    const taskId = Number(actionButton.dataset.taskId);
    const task = state.tasks.find(item => item.id === taskId);
    if (!task) {
        return;
    }

    if (actionButton.dataset.action === "edit") {
        enterEditMode(task);
    }

    if (actionButton.dataset.action === "delete") {
        void deleteTask(taskId);
    }
}

async function handleStatusSelectChange(event) {
    if (!event.target.matches("select[data-status-task-id]")) {
        return;
    }

    const taskId = Number(event.target.dataset.statusTaskId);
    const status = event.target.value;
    try {
        const response = await fetchJson(`/api/tasks/${taskId}/status`, {
            method: "PATCH",
            body: JSON.stringify({ status })
        });
        showMessage(response.message || "Task status updated.", "success");
        await Promise.all([loadTasks(), loadReminders(), loadAuditLogs()]);
    } catch (error) {
        showMessage(error.message, "error");
    }
}

async function deleteTask(taskId) {
    try {
        const response = await fetchJson(`/api/tasks/${taskId}`, {
            method: "DELETE",
            body: JSON.stringify({})
        });
        showMessage(response.message || "Task deleted.", "success");
        await Promise.all([loadTasks(), loadReminders(), loadAuditLogs()]);
    } catch (error) {
        showMessage(error.message, "error");
    }
}

async function loadProfile() {
    const response = await fetchJson("/api/auth/me");
    const user = response.data;
    state.currentUser = user;
    elements.currentUserCard.classList.remove("hidden");
    elements.currentUserName.textContent = `${user.displayName} (@${user.username})`;
    elements.currentUserMeta.textContent = `Role: ${user.role} | Created at: ${formatDateTime(user.createdAt)}`;
    renderAuthState(true);
    toggleAdminPanel(user.role === "ADMIN");
}

async function loadTasks() {
    if (!state.token) {
        renderTasks(null);
        renderMetrics();
        return;
    }

    const params = new URLSearchParams({
        page: String(state.page),
        size: String(state.size)
    });

    if (elements.keywordFilter.value.trim()) {
        params.set("keyword", elements.keywordFilter.value.trim());
    }
    if (elements.statusFilter.value) {
        params.set("status", elements.statusFilter.value);
    }
    if (elements.priorityFilter.value) {
        params.set("priority", elements.priorityFilter.value);
    }

    const dueAfter = formatDateTimeLocalValue(elements.dueAfterFilter.value);
    const dueBefore = formatDateTimeLocalValue(elements.dueBeforeFilter.value);
    if (dueAfter) {
        params.set("dueAfter", dueAfter);
    }
    if (dueBefore) {
        params.set("dueBefore", dueBefore);
    }

    const response = await fetchJson(`/api/tasks?${params.toString()}`);
    const data = response.data;
    state.tasks = data.content || [];
    state.pageInfo = data;
    renderTasks(data);
    renderMetrics();
}

async function loadReminders() {
    if (!state.token) {
        state.reminderInfo = null;
        elements.reminderCount.textContent = "Login to view deadline reminders";
        renderMetrics();
        return;
    }

    const response = await fetchJson("/api/tasks/reminders/upcoming?hours=24");
    const data = response.data;
    state.reminderInfo = data;
    elements.reminderCount.textContent = `${data.count} tasks due within 24 hours`;
    renderMetrics();
}

async function loadAuditLogs() {
    if (!state.currentUser || state.currentUser.role !== "ADMIN") {
        renderAuditLogs([]);
        return;
    }

    const response = await fetchJson("/api/admin/audit-logs?page=0&size=6");
    renderAuditLogs(response.data.content || []);
}

function renderTasks(data) {
    elements.taskTableBody.innerHTML = "";
    renderBoard([]);

    if (!data || !data.content || data.content.length === 0) {
        elements.emptyState.classList.remove("hidden");
        elements.emptyState.textContent = state.token ? "No tasks matched the current filters." : "Login to load your task list.";
        elements.taskCountPill.textContent = "0 tasks";
        elements.pageInfoPill.textContent = "Page 1";
        elements.prevPageButton.disabled = true;
        elements.nextPageButton.disabled = true;
        return;
    }

    elements.emptyState.classList.add("hidden");

    data.content.forEach(task => {
        const row = document.createElement("tr");
        row.innerHTML = `
            <td>
                <strong>${escapeHtml(task.title)}</strong>
                <p>${escapeHtml(task.description || "No description")}</p>
            </td>
            <td>
                <span class="pill ${statusPillClass(task.status)}">${statusText(task.status)}</span>
                <div class="compact-select">
                    <select data-status-task-id="${task.id}">
                        ${renderStatusOptions(task.status)}
                    </select>
                </div>
            </td>
            <td><span class="priority-badge ${priorityBadgeClass(task.priority)}">${priorityText(task.priority)}</span></td>
            <td>${renderDueBlock(task)}</td>
            <td>${formatDateTime(task.updatedAt)}</td>
            <td>
                <div class="task-actions">
                    <button type="button" data-action="edit" data-task-id="${task.id}">Edit</button>
                    <button type="button" data-action="delete" data-task-id="${task.id}">Delete</button>
                </div>
            </td>
        `;
        elements.taskTableBody.appendChild(row);
    });

    renderBoard(data.content);

    elements.taskCountPill.textContent = `${data.totalElements} tasks`;
    elements.pageInfoPill.textContent = `Page ${data.page + 1} / ${Math.max(data.totalPages, 1)}`;
    elements.prevPageButton.disabled = data.page <= 0;
    elements.nextPageButton.disabled = data.last;
}

function renderAuditLogs(logs) {
    if (!state.currentUser || state.currentUser.role !== "ADMIN") {
        toggleAdminPanel(false);
        return;
    }

    toggleAdminPanel(true);
    elements.auditLogList.innerHTML = "";

    if (!logs.length) {
        elements.auditLogList.innerHTML = '<div class="empty-state compact">No audit events captured yet.</div>';
        return;
    }

    logs.forEach(log => {
        const item = document.createElement("div");
        item.className = "audit-item";
        item.innerHTML = `
            <strong>${escapeHtml(log.action)} / ${escapeHtml(log.targetType)}</strong>
            <div class="audit-meta">
                <span>${escapeHtml(log.actorUsername || "anonymous")}</span>
                <span>${escapeHtml(log.success ? "success" : "failure")}</span>
                <span>${escapeHtml(log.targetId || "-")}</span>
                <span>${escapeHtml(formatDateTime(log.createdAt))}</span>
            </div>
            <p>${escapeHtml(log.details || "No details")}</p>
        `;
        elements.auditLogList.appendChild(item);
    });
}

function enterEditMode(task) {
    state.editingTaskId = task.id;
    elements.taskFormTitle.textContent = `Edit task #${task.id}`;
    elements.resetTaskFormButton.classList.remove("hidden");
    elements.taskId.value = task.id;
    elements.taskTitle.value = task.title;
    elements.taskDescription.value = task.description || "";
    elements.taskPriority.value = task.priority;
    elements.taskStatus.value = task.status;
    elements.taskDueDate.value = toDateTimeInputValue(task.dueDate);
    window.scrollTo({ top: 0, behavior: "smooth" });
}

function resetTaskForm() {
    state.editingTaskId = null;
    elements.taskFormTitle.textContent = "Create Task";
    elements.resetTaskFormButton.classList.add("hidden");
    elements.taskForm.reset();
    elements.taskPriority.value = "MEDIUM";
    elements.taskStatus.value = "TODO";
}

function clearFilters() {
    elements.keywordFilter.value = "";
    elements.statusFilter.value = "";
    elements.priorityFilter.value = "";
    elements.dueAfterFilter.value = "";
    elements.dueBeforeFilter.value = "";
    elements.pageSizeFilter.value = "10";
    state.size = 10;
    state.page = 0;
    void loadTasks();
}

function changePage(delta) {
    if (!state.pageInfo) {
        return;
    }
    const nextPage = state.page + delta;
    if (nextPage < 0 || nextPage >= state.pageInfo.totalPages) {
        return;
    }
    state.page = nextPage;
    void loadTasks();
}

function applyAuthPayload(data) {
    state.token = data.accessToken;
    state.currentUser = data.user;
    renderAuthState(true);
    toggleAdminPanel(data.user && data.user.role === "ADMIN");
}

function clearSession() {
    state.token = "";
    state.currentUser = null;
    state.page = 0;
    state.tasks = [];
    state.pageInfo = null;
    state.reminderInfo = null;
    resetTaskForm();
    renderAuthState(false);
    elements.currentUserCard.classList.add("hidden");
    renderTasks(null);
    renderAuditLogs([]);
    elements.reminderCount.textContent = "Login to view deadline reminders";
    renderMetrics();
}

function toggleAdminPanel(visible) {
    elements.adminPanel.classList.toggle("hidden", !visible);
}

function renderAuthState(isLoggedIn = Boolean(state.token)) {
    document.body.classList.toggle("is-authenticated", isLoggedIn);
    if (isLoggedIn && state.currentUser) {
        elements.authState.textContent = `Logged in as ${state.currentUser.role}`;
    } else {
        elements.authState.textContent = "Logged out";
    }
    elements.logoutButton.classList.toggle("hidden", !isLoggedIn);
}

function setViewMode(view) {
    state.activeView = view;
    syncViewMode();
}

function syncViewMode() {
    const isBoard = state.activeView === "board";
    elements.boardViewButton.classList.toggle("active", isBoard);
    elements.tableViewButton.classList.toggle("active", !isBoard);
    elements.boardShell.classList.toggle("hidden", !isBoard);
    elements.tableShell.classList.toggle("hidden", isBoard);
}

async function fetchJson(path, options = {}, allowRefresh = true) {
    const headers = {
        ...(options.body ? { "Content-Type": "application/json" } : {}),
        ...(options.headers || {})
    };

    if (state.token) {
        headers.Authorization = `Bearer ${state.token}`;
    }

    const response = await fetch(`${API_BASE}${path}`, {
        ...options,
        headers,
        credentials: "same-origin"
    });

    if (response.status === 401 && allowRefresh && shouldTryRefresh(path)) {
        const refreshed = await refreshSession();
        if (refreshed) {
            return fetchJson(path, options, false);
        }
    }

    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
        throw new Error(data.message || data.error || `Request failed with status ${response.status}`);
    }
    return data;
}

function shouldTryRefresh(path) {
    return path !== "/api/auth/login" &&
        path !== "/api/auth/register" &&
        path !== "/api/auth/refresh";
}

async function refreshSession(silent = false) {
    const response = await fetch(`${API_BASE}/api/auth/refresh`, {
        method: "POST",
        credentials: "same-origin"
    });

    const data = await response.json().catch(() => ({}));
    if (!response.ok || !data.success || !data.data) {
        if (!silent) {
            clearSession();
        }
        return false;
    }

    applyAuthPayload(data.data);
    return true;
}

function showMessage(message, type) {
    elements.messageBox.textContent = message;
    elements.messageBox.className = `message ${type}`;
}

function renderMetrics() {
    const tasks = state.tasks || [];
    const totalMatched = state.pageInfo?.totalElements || 0;
    const openCount = tasks.filter(task => task.status === "TODO" || task.status === "IN_PROGRESS").length;
    const completedCount = tasks.filter(task => task.status === "COMPLETED").length;
    const dueSoonCount = state.reminderInfo?.count || 0;

    elements.metricTotalValue.textContent = totalMatched;
    elements.metricTotalMeta.textContent = totalMatched ? "Tasks matching current filters" : "No tasks match the current filter set";

    elements.metricOpenValue.textContent = openCount;
    elements.metricOpenMeta.textContent = openCount ? "Actionable work on the current page" : "Nothing active on this page";

    elements.metricCompletedValue.textContent = completedCount;
    elements.metricCompletedMeta.textContent = completedCount ? "Completed tasks in the visible result set" : "No completed items in view";

    elements.metricDueSoonValue.textContent = dueSoonCount;
    elements.metricDueSoonMeta.textContent = dueSoonCount ? "Tasks due within the next 24 hours" : "No urgent deadline pressure right now";
}

function formatDateTime(value) {
    if (!value) {
        return "Not set";
    }
    return new Intl.DateTimeFormat("en-GB", {
        year: "numeric",
        month: "2-digit",
        day: "2-digit",
        hour: "2-digit",
        minute: "2-digit"
    }).format(new Date(value));
}

function toDateTimeInputValue(value) {
    if (!value) {
        return "";
    }
    const date = new Date(value);
    const offset = date.getTimezoneOffset();
    const adjusted = new Date(date.getTime() - offset * 60 * 1000);
    return adjusted.toISOString().slice(0, 16);
}

function formatDateTimeLocalValue(value) {
    if (!value) {
        return null;
    }
    return value.length === 16 ? `${value}:00` : value;
}

function statusText(status) {
    return {
        TODO: "Todo",
        IN_PROGRESS: "In progress",
        COMPLETED: "Completed",
        CANCELLED: "Cancelled"
    }[status] || status;
}

function priorityText(priority) {
    return {
        LOW: "Low",
        MEDIUM: "Medium",
        HIGH: "High",
        URGENT: "Urgent"
    }[priority] || priority;
}

function statusPillClass(status) {
    return {
        TODO: "todo",
        IN_PROGRESS: "progress",
        COMPLETED: "done",
        CANCELLED: "cancel"
    }[status] || "todo";
}

function renderStatusOptions(current) {
    return ["TODO", "IN_PROGRESS", "COMPLETED", "CANCELLED"]
        .map(status => `<option value="${status}" ${status === current ? "selected" : ""}>${statusText(status)}</option>`)
        .join("");
}

function renderBoard(tasks) {
    updateBoardColumn(elements.boardTodo, elements.boardTodoCount, tasks.filter(task => task.status === "TODO"), "No todo tasks in this view.");
    updateBoardColumn(elements.boardInProgress, elements.boardProgressCount, tasks.filter(task => task.status === "IN_PROGRESS"), "No active tasks right now.");
    updateBoardColumn(elements.boardCompleted, elements.boardCompletedCount, tasks.filter(task => task.status === "COMPLETED"), "No completed tasks in this view.");
    updateBoardColumn(elements.boardCancelled, elements.boardCancelledCount, tasks.filter(task => task.status === "CANCELLED"), "No cancelled tasks in this view.");
}

function updateBoardColumn(container, countElement, tasks, emptyMessage) {
    container.innerHTML = "";
    countElement.textContent = String(tasks.length);

    if (!tasks.length) {
        container.innerHTML = `<div class="empty-state compact">${escapeHtml(emptyMessage)}</div>`;
        return;
    }

    tasks.forEach(task => {
        const card = document.createElement("article");
        card.className = "kanban-card";
        card.innerHTML = `
            <div class="kanban-card-top">
                <span class="pill ${statusPillClass(task.status)}">${statusText(task.status)}</span>
                <span class="priority-badge ${priorityBadgeClass(task.priority)}">${priorityText(task.priority)}</span>
            </div>
            <div>
                <strong>${escapeHtml(task.title)}</strong>
                <p>${escapeHtml(task.description || "No description")}</p>
            </div>
            <div class="kanban-meta">
                <span>${renderDueText(task)}</span>
                <span>Updated ${formatDateTime(task.updatedAt)}</span>
            </div>
            <div class="compact-select">
                <select data-status-task-id="${task.id}">
                    ${renderStatusOptions(task.status)}
                </select>
            </div>
            <div class="task-actions">
                <button type="button" data-action="edit" data-task-id="${task.id}">Edit</button>
                <button type="button" data-action="delete" data-task-id="${task.id}">Delete</button>
            </div>
        `;
        container.appendChild(card);
    });
}

function renderDueBlock(task) {
    const deadline = deadlineMeta(task);
    return `
        <div class="due-block">
            <span class="due-indicator ${deadline.className}">${deadline.label}</span>
            <small>${deadline.detail}</small>
        </div>
    `;
}

function renderDueText(task) {
    const deadline = deadlineMeta(task);
    return `${deadline.label} | ${deadline.detail}`;
}

function deadlineMeta(task) {
    if (!task.dueDate) {
        return {
            className: "none",
            label: "No deadline",
            detail: "Not scheduled"
        };
    }

    const dueDate = new Date(task.dueDate);
    const now = new Date();
    const diff = dueDate.getTime() - now.getTime();

    if (diff < 0 && task.status !== "COMPLETED" && task.status !== "CANCELLED") {
        return {
            className: "overdue",
            label: "Overdue",
            detail: formatDateTime(task.dueDate)
        };
    }

    if (diff <= 24 * 60 * 60 * 1000 && task.status !== "COMPLETED" && task.status !== "CANCELLED") {
        return {
            className: "soon",
            label: "Due soon",
            detail: formatDateTime(task.dueDate)
        };
    }

    return {
        className: "normal",
        label: "Scheduled",
        detail: formatDateTime(task.dueDate)
    };
}

function priorityBadgeClass(priority) {
    return {
        LOW: "low",
        MEDIUM: "medium",
        HIGH: "high",
        URGENT: "urgent"
    }[priority] || "medium";
}

function escapeHtml(value) {
    return String(value)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll("\"", "&quot;")
        .replaceAll("'", "&#039;");
}
