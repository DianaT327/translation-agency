document.addEventListener("DOMContentLoaded", function () {

    const periodSelect = document.getElementById("period");
    const startDateBlock = document.getElementById("startDateBlock");
    const endDateBlock = document.getElementById("endDateBlock");
    const startDate = document.getElementById("startDate");
    const endDate = document.getElementById("endDate");

    function updatePeriodFields() {

        const isCustom = periodSelect.value === "CUSTOM";

        startDateBlock.classList.toggle("d-none", !isCustom);
        endDateBlock.classList.toggle("d-none", !isCustom);

        startDate.disabled = !isCustom;
        endDate.disabled = !isCustom;

        startDate.required = isCustom;
        endDate.required = isCustom;
    }

    periodSelect.addEventListener("change", updatePeriodFields);

    updatePeriodFields();

    const data = window.analyticsData;

    if (!data) {
        return;
    }

    if (typeof Chart === "undefined") {

        document.querySelectorAll("canvas").forEach(function (canvas) {

            const message = document.createElement("p");

            message.className = "text-muted text-center mt-4";
            message.textContent =
                "Не удалось загрузить библиотеку графиков.";

            canvas.replaceWith(message);
        });

        return;
    }

    const statusLabels = {
        NEW: "Новый",
        AWAITING_APPROVAL: "Ожидает согласования",
        APPROVED: "Условия согласованы",
        AWAITING_TRANSLATOR: "Ожидает переводчика",
        IN_PROGRESS: "В работе",
        UNDER_REVIEW: "На проверке",
        REVISION_REQUIRED: "На доработке",
        AWAITING_PAYMENT: "Ожидает оплаты",
        READY_FOR_DOWNLOAD: "Готов к скачиванию",
        COMPLETED: "Выполнен",
        CANCELLED: "Отменён"
    };

    const statusColors = {
        NEW: "#60a5fa",
        AWAITING_APPROVAL: "#eab308",
        APPROVED: "#06b6d4",
        AWAITING_TRANSLATOR: "#8b5cf6",
        IN_PROGRESS: "#2563eb",
        UNDER_REVIEW: "#6366f1",
        REVISION_REQUIRED: "#f97316",
        AWAITING_PAYMENT: "#d97706",
        READY_FOR_DOWNLOAD: "#14b8a6",
        COMPLETED: "#16a34a",
        CANCELLED: "#94a3b8"
    };

    const moneyFormatter = new Intl.NumberFormat("ru-RU", {
        style: "currency",
        currency: "RUB",
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });

    const monthFormatter = new Intl.DateTimeFormat("ru-RU", {
        month: "long",
        year: "numeric"
    });

    Chart.defaults.font.family = "Segoe UI, Arial, sans-serif";
    Chart.defaults.font.size = 12;
    Chart.defaults.color = "#64748b";

    function formatMonth(value) {

        const parts = String(value).split("-");

        if (parts.length !== 2) {
            return value;
        }

        const year = Number(parts[0]);
        const month = Number(parts[1]);

        if (!Number.isInteger(year)
                || !Number.isInteger(month)
                || month < 1
                || month > 12) {

            return value;
        }

        return monthFormatter.format(
            new Date(year, month - 1, 1)
        );
    }

    function createRevenueChart() {

        const canvas = document.getElementById("revenueChart");

        if (!canvas || !data.monthlyRevenue.length) {
            return;
        }

        new Chart(canvas, {

            type: "bar",

            data: {

                labels: data.monthlyRevenue.map(
                    item => formatMonth(item.month)
                ),

                datasets: [{
                    label: "Выручка",
                    data: data.monthlyRevenue.map(
                        item => Number(item.revenue)
                    ),
                    backgroundColor: "#2563eb",
                    hoverBackgroundColor: "#1d4ed8",
                    borderRadius: 6,
                    maxBarThickness: 80
                }]
            },

            options: {

                responsive: true,
                maintainAspectRatio: false,

                plugins: {

                    legend: {
                        display: false
                    },

                    tooltip: {
                        callbacks: {
                            label: context =>
                                "Выручка: " +
                                moneyFormatter.format(context.raw)
                        }
                    }
                },

                scales: {

                    x: {
                        grid: {
                            display: false
                        }
                    },

                    y: {

                        beginAtZero: true,

                        ticks: {
                            callback: value =>
                                moneyFormatter.format(value)
                        },

                        grid: {
                            color: "#e2e8f0"
                        }
                    }
                }
            }
        });
    }

    function createStatusChart() {

        const canvas = document.getElementById("statusChart");

        if (!canvas || !data.statusDistribution.length) {
            return;
        }

        new Chart(canvas, {

            type: "doughnut",

            data: {

                labels: data.statusDistribution.map(
                    item => statusLabels[item.name] || item.name
                ),

                datasets: [{

                    data: data.statusDistribution.map(
                        item => Number(item.count)
                    ),

                    backgroundColor: data.statusDistribution.map(
                        item => statusColors[item.name] || "#64748b"
                    ),

                    borderColor: "#ffffff",
                    borderWidth: 3,
                    hoverOffset: 6
                }]
            },

            options: {

                responsive: true,
                maintainAspectRatio: false,
                cutout: "65%",

                plugins: {

                    legend: {

                        position: "bottom",

                        labels: {
                            usePointStyle: true,
                            padding: 14,
                            boxWidth: 10
                        }
                    },

                    tooltip: {
                        callbacks: {
                            label: context =>
                                context.label + ": " + context.raw
                        }
                    }
                }
            }
        });
    }

    function createDistributionChart(
        canvasId,
        containerId,
        items,
        color
    ) {

        const canvas = document.getElementById(canvasId);
        const container = document.getElementById(containerId);

        if (!canvas || !container || !items.length) {
            return;
        }

        container.style.height =
            Math.max(320, items.length * 45 + 60) + "px";

        new Chart(canvas, {

            type: "bar",

            data: {

                labels: items.map(item => item.name),

                datasets: [{

                    label: "Количество заказов",

                    data: items.map(
                        item => Number(item.count)
                    ),

                    backgroundColor: color,
                    borderRadius: 5,
                    maxBarThickness: 30
                }]
            },

            options: {

                indexAxis: "y",
                responsive: true,
                maintainAspectRatio: false,

                plugins: {

                    legend: {
                        display: false
                    },

                    tooltip: {
                        callbacks: {
                            label: context =>
                                "Количество заказов: " + context.raw
                        }
                    }
                },

                scales: {

                    x: {

                        beginAtZero: true,

                        ticks: {
                            precision: 0
                        },

                        grid: {
                            color: "#e2e8f0"
                        }
                    },

                    y: {

                        grid: {
                            display: false
                        },

                        ticks: {
                            autoSkip: false
                        }
                    }
                }
            }
        });
    }

    createRevenueChart();

    createStatusChart();

    createDistributionChart(
        "languageChart",
        "languageChartContainer",
        data.languagePairDistribution,
        "#2563eb"
    );

    createDistributionChart(
        "specializationChart",
        "specializationChartContainer",
        data.specializationDistribution,
        "#6366f1"
    );
});