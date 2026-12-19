document.addEventListener("DOMContentLoaded", function () {

    const container = document.getElementById("languagePairs");
    const template = document.getElementById("languagePairTemplate");
    const addButton = document.getElementById("addLanguagePair");

    const maxPairs = 56;

    if (!container || !template || !addButton) {
        return;
    }

    function updateIndexes() {

        const rows = container.querySelectorAll(".language-pair");

        rows.forEach(function (row, index) {

            const source = row.querySelector(".source-language");
            const target = row.querySelector(".target-language");
            const removeButton = row.querySelector(".remove-pair");

            source.name = `languagePairs[${index}].sourceLanguageId`;
            target.name = `languagePairs[${index}].targetLanguageId`;

            source.id = `sourceLanguage${index}`;
            target.id = `targetLanguage${index}`;

            const labels = row.querySelectorAll("label");

            labels[0].htmlFor = source.id;
            labels[1].htmlFor = target.id;

            removeButton.disabled = rows.length <= 1;
        });

        addButton.disabled = rows.length >= maxPairs;
    }

    function addPair() {

        const count =
            container.querySelectorAll(".language-pair").length;

        if (count >= maxPairs) {
            return;
        }

        const newRow = template.content.cloneNode(true);

        container.appendChild(newRow);

        updateIndexes();
    }

    addButton.addEventListener("click", addPair);

    container.addEventListener("click", function (event) {

        const button = event.target.closest(".remove-pair");

        if (!button) {
            return;
        }

        const rows = container.querySelectorAll(".language-pair");

        if (rows.length <= 1) {
            return;
        }

        button.closest(".language-pair").remove();

        updateIndexes();
    });

    if (!container.querySelector(".language-pair")) {
        addPair();
    }

    updateIndexes();
});
