(() => {
    "use strict";

    const POLL_INTERVAL_MS = 30000;

    const toastContainer = document.getElementById("toast-container");
    const enableButton = document.getElementById("enable-notifications-btn");
    const remindersList = document.getElementById("reminders-list");

    let checkingNotifications = false;

    async function fetchJson(url, options = {}) {
        const response = await fetch(url, {
            ...options,
            headers: { Accept: "application/json", ...(options.headers || {}) }
        });

        if (response.status === 401) {
            window.location.assign("/login");
            throw new Error("Требуется авторизация");
        }

        if (!response.ok) {
            throw new Error(`Ошибка ${response.status}`);
        }

        if (response.status === 204) {
            return null;
        }

        return response.json();
    }

    function formatDateTime(value) {
        if (!value) {
            return "";
        }
        const date = new Date(value);
        if (Number.isNaN(date.getTime())) {
            return value;
        }
        return date.toLocaleString("ru-RU", {
            day: "2-digit",
            month: "2-digit",
            year: "numeric",
            hour: "2-digit",
            minute: "2-digit"
        });
    }

    function showToast(title, message, type, duration) {
        if (!toastContainer) {
            return;
        }

        const toast = document.createElement("div");
        toast.className = `toast toast-${type}`;

        const heading = document.createElement("strong");
        heading.textContent = title;
        toast.appendChild(heading);

        if (message) {
            const text = document.createElement("span");
            text.className = "toast-message";
            text.textContent = message;
            toast.appendChild(text);
        }

        toast.addEventListener("click", () => toast.remove());
        toastContainer.appendChild(toast);
        setTimeout(() => toast.remove(), duration || 8000);
    }

    function updateNotificationButton(permission) {
        if (!enableButton) {
            return;
        }

        if (!("Notification" in window)) {
            enableButton.disabled = true;
            enableButton.textContent = "Уведомления не поддерживаются";
            return;
        }

        const current = permission || Notification.permission;
        if (current === "granted") {
            enableButton.disabled = true;
            enableButton.textContent = "Уведомления включены";
        } else if (current === "denied") {
            enableButton.disabled = true;
            enableButton.textContent = "Уведомления запрещены";
            enableButton.title = "Разрешите уведомления в настройках сайта в браузере";
        } else {
            enableButton.disabled = false;
            enableButton.textContent = "Включить уведомления в браузере";
        }
    }

    function setupNotificationButton() {
        updateNotificationButton();
        if (!enableButton) {
            return;
        }

        enableButton.addEventListener("click", async () => {
            if (!("Notification" in window)) {
                updateNotificationButton();
                return;
            }

            try {
                const permission = await Notification.requestPermission();
                if (permission === "granted") {
                    showToast(
                        "Уведомления включены",
                        "Браузерные уведомления будут появляться при наступлении напоминаний.",
                        "success",
                        5000
                    );
                } else if (permission === "denied") {
                    showToast(
                        "Уведомления запрещены",
                        "Напоминания будут показываться прямо на странице.",
                        "error",
                        7000
                    );
                }
                updateNotificationButton(permission);
            } catch (error) {
                console.warn("Не удалось запросить разрешение на уведомления:", error);
            }
        });
    }

    function updateReminderStatuses(reminders) {
        if (!remindersList) {
            return;
        }

        for (const reminder of reminders) {
            const card = remindersList.querySelector(`[data-reminder-id="${reminder.id}"]`);
            if (!card) {
                continue;
            }

            const status = card.querySelector(".reminder-status");
            if (!status) {
                continue;
            }

            const emailSent = Boolean(reminder.emailSent);
            const browserNotified = Boolean(reminder.browserNotified);
            const emailChanged = emailSent && status.dataset.emailSent !== "true";
            const browserChanged = browserNotified && status.dataset.browserNotified !== "true";

            status.dataset.emailSent = String(emailSent);
            status.dataset.browserNotified = String(browserNotified);
            status.textContent = `Email: ${emailSent ? "отправлено" : "не отправлено"} · ` +
                `Браузер: ${browserNotified ? "показано" : "не показано"}`;

            if (emailChanged || browserChanged) {
                status.classList.add("status-updated");
                setTimeout(() => status.classList.remove("status-updated"), 3000);
            }
        }
    }

    async function refreshReminderStatuses() {
        if (!remindersList) {
            return;
        }

        const eventId = remindersList.dataset.eventId;
        if (!eventId) {
            return;
        }

        const reminders = await fetchJson(`/api/events/${eventId}/reminders`);
        updateReminderStatuses(reminders);
    }

    async function refreshReminderStatusesSafely() {
        try {
            await refreshReminderStatuses();
        } catch (error) {
            console.warn("Не удалось обновить статусы напоминаний:", error.message || error);
        }
    }

    async function acknowledge(reminderId) {
        try {
            await fetchJson(`/api/notifications/${reminderId}/ack`, { method: "POST" });
            await refreshReminderStatusesSafely();
        } catch (error) {
            console.warn("Не удалось подтвердить уведомление:", error.message || error);
        }
    }

    async function showPendingNotification(item) {
        const title = `Напоминание: ${item.eventTitle}`;
        const time = formatDateTime(item.eventDateTime);
        const body = time ? `${item.message}\nСобытие: ${time}` : item.message;

        if ("Notification" in window && Notification.permission === "granted") {
            try {
                const browserNotification = new Notification(title, {
                    body,
                    tag: `calendar-reminder-${item.reminderId}`
                });
                browserNotification.onclick = () => {
                    window.focus();
                    browserNotification.close();
                };
            } catch (error) {
                console.warn("Не удалось показать браузерное уведомление:", error);
            }
        }

        showToast(title, body, "notification", 12000);
        await acknowledge(item.reminderId);
    }

    async function checkPendingNotifications() {
        if (checkingNotifications) {
            return;
        }

        checkingNotifications = true;
        try {
            const pending = await fetchJson("/api/notifications/pending");
            for (const item of pending) {
                await showPendingNotification(item);
            }
        } catch (error) {
            console.warn("Не удалось проверить уведомления:", error.message || error);
        } finally {
            checkingNotifications = false;
        }
    }

    async function poll() {
        await checkPendingNotifications();
        await refreshReminderStatusesSafely();
    }

    setupNotificationButton();
    poll();
    setInterval(poll, POLL_INTERVAL_MS);

    document.addEventListener("visibilitychange", () => {
        if (!document.hidden) {
            poll();
        }
    });
})();
