document.addEventListener("DOMContentLoaded", function () {

    const formatter = new Intl.DateTimeFormat("ru-RU", {
        day: "2-digit",
        month: "2-digit",
        year: "numeric",
        hour: "2-digit",
        minute: "2-digit",
        hourCycle: "h23"
    });

    document.querySelectorAll("[data-datetime]").forEach(element => {

        const date = new Date(element.dataset.datetime);

        if (Number.isNaN(date.getTime())) {
            return;
        }

        element.textContent = formatter.format(date).replace(",", "");
        element.title = Intl.DateTimeFormat().resolvedOptions().timeZone;
    });
});