document.addEventListener("DOMContentLoaded", function () {

    const individual = document.getElementById("individual");
    const legalEntity = document.getElementById("legalEntity");

    const organizationFields =
        document.getElementById("organizationFields");

    const organizationName =
        document.getElementById("organizationName");

    const inn = document.getElementById("inn");

    function updateClientType() {

        const isLegalEntity = legalEntity.checked;

        organizationFields.hidden = !isLegalEntity;

        organizationName.required = isLegalEntity;

        organizationName.disabled = !isLegalEntity;
        inn.disabled = !isLegalEntity;
    }

    individual.addEventListener("change", updateClientType);
    legalEntity.addEventListener("change", updateClientType);

    updateClientType();
});
