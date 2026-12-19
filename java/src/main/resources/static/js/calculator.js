document.addEventListener("DOMContentLoaded", function () {

    const inputText = document.getElementById("inputText");
    const inputPdf = document.getElementById("inputPdf");

    const textBlock = document.getElementById("textBlock");
    const pdfBlock = document.getElementById("pdfBlock");

    const textField = document.getElementById("text");
    const fileField = document.getElementById("file");

    function updateInputType() {

        const isPdf = inputPdf.checked;

        textBlock.classList.toggle("d-none", isPdf);
        pdfBlock.classList.toggle("d-none", !isPdf);

        textField.required = !isPdf;
        fileField.required = isPdf;

        textField.disabled = isPdf;
        fileField.disabled = !isPdf;
    }

    inputText.addEventListener("change", updateInputType);
    inputPdf.addEventListener("change", updateInputType);

    fileField.addEventListener("change", function () {

        const file = fileField.files[0];

        if (file && file.size > 10 * 1024 * 1024) {

            fileField.setCustomValidity(
                "Размер файла превышает 10 МБ"
            );

            fileField.reportValidity();

        } else {

            fileField.setCustomValidity("");
        }
    });

    updateInputType();
});
