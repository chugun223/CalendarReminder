(() => {
    "use strict";

    // Подтверждение удаления в стилизованном диалоге
    const deleteDialog = document.getElementById("delete-dialog");
    const deleteMessage = document.getElementById("delete-dialog-message");
    const deleteCancel = document.getElementById("delete-dialog-cancel");
    const deleteConfirm = document.getElementById("delete-dialog-confirm");
    let pendingForm = null;

    document.querySelectorAll("form[data-confirm]").forEach(form => {
        form.addEventListener("submit", event => {
            if (form.dataset.confirmed === "true") {
                return;
            }
            event.preventDefault();
            pendingForm = form;
            deleteMessage.textContent = form.dataset.confirm || "Вы уверены?";
            deleteDialog.showModal();
        });
    });

    if (deleteDialog) {
        deleteCancel.addEventListener("click", () => {
            pendingForm = null;
            deleteDialog.close();
        });

        deleteConfirm.addEventListener("click", () => {
            const form = pendingForm;
            pendingForm = null;
            deleteDialog.close();
            if (form) {
                form.dataset.confirmed = "true";
                form.requestSubmit();
            }
        });

        deleteDialog.addEventListener("close", () => {
            pendingForm = null;
        });

        deleteDialog.addEventListener("click", event => {
            if (event.target === deleteDialog) {
                pendingForm = null;
                deleteDialog.close();
            }
        });
    }

    // Выбор даты и времени через диалог с кнопками ОК / Отмена
    const datetimeDialog = document.getElementById("datetime-dialog");
    const datetimeForm = document.getElementById("datetime-form");
    const dateInput = document.getElementById("datetime-date");
    const timeInput = document.getElementById("datetime-time");
    const datetimeCancel = document.getElementById("datetime-cancel");
    let activeField = null;

    function formatDateTimeDisplay(value) {
        const match = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})/.exec(value || "");
        if (!match) {
            return "";
        }
        return `${match[3]}.${match[2]}.${match[1]} ${match[4]}:${match[5]}`;
    }

    function initDateTimeField(field) {
        const displayInput = field.querySelector("[data-datetime-display]");
        const valueInput = field.querySelector("[data-datetime-value]");
        if (!displayInput || !valueInput) {
            return;
        }

        displayInput.value = formatDateTimeDisplay(valueInput.value);

        const open = () => {
            if (!datetimeDialog) {
                return;
            }
            activeField = field;
            const match = /^(\d{4}-\d{2}-\d{2})T(\d{2}:\d{2})/.exec(valueInput.value || "");
            dateInput.value = match ? match[1] : "";
            timeInput.value = match ? match[2] : "";
            datetimeDialog.showModal();
        };

        displayInput.addEventListener("click", open);
        displayInput.addEventListener("keydown", event => {
            if (event.key === "Enter" || event.key === " ") {
                event.preventDefault();
                open();
            }
        });
    }

    document.querySelectorAll("[data-datetime-field]").forEach(initDateTimeField);

    if (datetimeDialog) {
        datetimeCancel.addEventListener("click", () => {
            activeField = null;
            datetimeDialog.close();
        });

        datetimeDialog.addEventListener("click", event => {
            if (event.target === datetimeDialog) {
                activeField = null;
                datetimeDialog.close();
            }
        });

        datetimeDialog.addEventListener("close", () => {
            activeField = null;
        });

        datetimeForm.addEventListener("submit", event => {
            event.preventDefault();
            if (!activeField) {
                datetimeDialog.close();
                return;
            }
            if (!dateInput.value || !timeInput.value) {
                return;
            }

            const value = `${dateInput.value}T${timeInput.value.slice(0, 5)}`;
            const displayInput = activeField.querySelector("[data-datetime-display]");
            const valueInput = activeField.querySelector("[data-datetime-value]");

            valueInput.value = value;
            displayInput.value = formatDateTimeDisplay(value);
            valueInput.dispatchEvent(new Event("change", { bubbles: true }));

            activeField = null;
            datetimeDialog.close();
        });
    }
})();
